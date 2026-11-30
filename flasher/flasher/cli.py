"""Command-line front end.

    python -m flasher devices
    python -m flasher -p profiles/sim.json --sim info
    python -m flasher -p profiles/sim.json --sim dtc [--clear]
    python -m flasher -p profiles/sim.json --sim read backup.bin
    python -m flasher -p profiles/sim.json --sim write modified.bin [--recover]
"""

from __future__ import annotations

import argparse
import logging
import sys
import time
from datetime import datetime
from pathlib import Path

from . import ops
from .profile import Profile, load_profile
from .uds import UdsClient


def _progress():
    state = {"stage": None, "t": 0.0}

    def cb(stage: str, done: int, total: int):
        now = time.monotonic()
        if state["stage"] is not None and stage != state["stage"] and state.get("open"):
            sys.stderr.write("\n")
        state["open"] = done < total
        if stage != state["stage"] or now - state["t"] > 0.2 or done >= total:
            pct = 100 * done // total if total else 100
            sys.stderr.write(f"\r{stage:<24} {pct:3d}%  {done:#x}/{total:#x}   ")
            state.update(stage=stage, t=now)
            if done >= total:
                sys.stderr.write("\n")
    return cb


def _resolve_dll(device: str | None) -> str:
    from .j2534 import list_devices

    devs = list_devices()
    if device and (device.lower().endswith(".dll")):
        return device
    if device:
        for d in devs:
            if device.lower() in d.name.lower():
                return d.dll_path
        raise SystemExit(f"no J2534 device matching '{device}'. Run 'devices' to list them.")
    if len(devs) == 1:
        return devs[0].dll_path
    if not devs:
        raise SystemExit("no J2534 devices registered (Windows only). Use --sim to try the simulator.")
    raise SystemExit("several J2534 devices found; pick one with --device")


def _open(args, p: Profile) -> UdsClient:
    if args.sim:
        from .sim import SimEcu, SimTransport

        t = SimTransport(SimEcu())
    else:
        from .transport import J2534Transport

        t = J2534Transport(_resolve_dll(args.device), p.tx_id, p.rx_id, p.baud)
    return UdsClient(t)


def _confirm(msg: str, assume_yes: bool) -> None:
    if assume_yes:
        return
    if input(f"{msg}\nType YES to continue: ").strip() != "YES":
        raise SystemExit("aborted")


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(prog="flasher", description="UDS/J2534 ECU tool")
    ap.add_argument("-p", "--profile", help="ECU profile JSON")
    ap.add_argument("-d", "--device", help="J2534 device name (substring) or DLL path")
    ap.add_argument("--sim", action="store_true", help="talk to the built-in simulated ECU")
    ap.add_argument("-v", "--verbose", action="store_true", help="log every UDS frame")
    ap.add_argument("--log", default="flasher.log", help="log file (default: flasher.log)")
    sub = ap.add_subparsers(dest="cmd", required=True)

    sub.add_parser("devices", help="list registered J2534 devices")
    sub.add_parser("info", help="read ECU identification")
    d = sub.add_parser("dtc", help="read (or clear) trouble codes")
    d.add_argument("--clear", action="store_true")
    r = sub.add_parser("read", help="read full flash to a file")
    r.add_argument("out", nargs="?", help="output file (default: <VIN>_<date>.bin)")
    w = sub.add_parser("write", help="program an image")
    w.add_argument("image")
    w.add_argument("--region", action="append", help="only write this region (repeatable)")
    w.add_argument("--fix-checksums", action="store_true", help="let the checksum plugin correct the image")
    w.add_argument("--no-checksum-plugin-ok", action="store_true",
                   help="allow writing when the profile has no checksum plugin")
    w.add_argument("--recover", action="store_true", help="resume after an interrupted write (bootloader)")
    w.add_argument("--yes", action="store_true", help="skip the confirmation prompt")

    args = ap.parse_args(argv)
    handlers = [logging.FileHandler(args.log), logging.StreamHandler()]
    handlers[1].setLevel(logging.DEBUG if args.verbose else logging.INFO)
    logging.basicConfig(level=logging.DEBUG, handlers=handlers,
                        format="%(asctime)s %(levelname)s %(name)s: %(message)s")

    if args.cmd == "devices":
        from .j2534 import list_devices

        devs = list_devices()
        for dv in devs:
            print(f"{dv.name}  ({dv.vendor})  {dv.dll_path}")
        if not devs:
            print("no J2534 devices found (Windows registry PassThruSupport.04.04)")
        return 0

    if not args.profile:
        ap.error("--profile is required for this command")
    p = load_profile(args.profile)
    c = _open(args, p)
    try:
        if args.cmd == "info":
            for k, v in ops.ecu_info(c).items():
                print(f"{k:<22} {v}")
            v = c.t.read_vbatt()
            if v is not None:
                print(f"{'Battery':<22} {v:.2f} V")
        elif args.cmd == "dtc":
            if args.clear:
                ops.clear_dtcs(c)
                print("DTCs cleared")
            codes = ops.read_dtcs(c)
            for code, st in codes:
                print(f"{code}  {st}")
            if not codes:
                print("no DTCs")
        elif args.cmd == "read":
            out = Path(args.out) if args.out else None
            if out is None:
                vin = ops.ecu_info(c).get("VIN", "ECU")
                out = Path(f"{vin}_{datetime.now():%Y%m%d_%H%M%S}.bin")
            img = ops.read_flash(c, p, out, _progress())
            print(f"saved {out} ({len(img):#x} bytes) sha256 {ops.sha256(img)}")
        elif args.cmd == "write":
            img = ops.prepare_image(p, Path(args.image), args.fix_checksums, args.no_checksum_plugin_ok)
            regions = [r.name for r in p.regions if r.writable and (not args.region or r.name in args.region)]
            _confirm(f"About to {'RECOVER' if args.recover else 'write'} {', '.join(regions)} on '{p.name}'.\n"
                     f"Image sha256 {ops.sha256(img)}.\n"
                     "Keep a charger connected, ignition ON / engine OFF, and do not unplug anything.",
                     args.yes)
            ops.write_flash(c, p, img, _progress(), recover=args.recover, only=args.region)
            print("write complete; cycle the ignition, then run 'dtc' to check for codes")
    except ops.SafetyError as e:
        print(f"refused: {e}", file=sys.stderr)
        return 2
    finally:
        c.t.close()
    return 0
