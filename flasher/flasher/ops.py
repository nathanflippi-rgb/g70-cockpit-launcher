"""High-level operations: info, DTCs, read flash, write flash."""

from __future__ import annotations

import hashlib
import logging
import time
import zlib
from pathlib import Path
from typing import Callable

from .profile import Profile, Region
from .uds import DID_NAMES, NegativeResponse, UdsClient, UdsError, format_dtc, format_status

log = logging.getLogger(__name__)
Progress = Callable[[str, int, int], None]


def _noop(stage: str, done: int, total: int) -> None:
    pass


class SafetyError(Exception):
    """A precondition failed; nothing was written to the ECU."""


# -- info / DTC ----------------------------------------------------------------
def ecu_info(c: UdsClient) -> dict[str, str]:
    out: dict[str, str] = {}
    for did, name in DID_NAMES.items():
        try:
            raw = c.read_did(did)
        except NegativeResponse:
            continue
        txt = raw.rstrip(b"\x00\xff ").decode("ascii", errors="replace")
        printable = txt and all(32 <= ord(ch) < 127 for ch in txt)
        out[name] = txt if printable else raw.hex()
    return out


def read_dtcs(c: UdsClient) -> list[tuple[str, str]]:
    return [(format_dtc(code), format_status(st)) for code, st in c.read_dtcs()]


def clear_dtcs(c: UdsClient) -> None:
    c.clear_dtcs()


# -- helpers --------------------------------------------------------------------
def check_voltage(c: UdsClient, minimum: float) -> float | None:
    v = c.t.read_vbatt()
    if v is None:
        log.warning("interface cannot report battery voltage; make sure a charger is connected")
        return None
    if v < minimum:
        raise SafetyError(f"battery voltage {v:.2f} V is below {minimum:.2f} V; connect a charger")
    return v


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


# -- read -----------------------------------------------------------------------
def read_flash(c: UdsClient, p: Profile, out_path: Path, progress: Progress = _noop) -> bytes:
    image = bytearray(b"\xff" * p.image_size)
    total = sum(r.size for r in p.regions)
    done = 0
    c.session(0x03)
    c.start_tester_present()
    try:
        if p.read_security_level is not None:
            c.security_access(p.read_security_level, p.key_fn())
        for r in p.regions:
            for chunk_addr, data in _read_region(c, p, r):
                off = r.file_offset + (chunk_addr - r.address)
                image[off:off + len(data)] = data
                done += len(data)
                progress(f"read {r.name}", done, total)
    finally:
        c.stop_tester_present()
        try:
            c.session(0x01)
        except UdsError:
            pass
    out_path.write_bytes(image)
    out_path.with_suffix(out_path.suffix + ".sha256").write_text(f"{sha256(image)}  {out_path.name}\n")
    return bytes(image)


def _read_region(c: UdsClient, p: Profile, r: Region):
    if p.read_method == "upload":
        block = c.request_upload(r.address, r.size, p.alfid)
        payload = max(1, block - 2)
        addr, counter = r.address, 1
        while addr < r.address + r.size:
            data = c.transfer_data(counter)
            if not data:
                raise UdsError("empty TransferData during upload")
            data = data[: r.address + r.size - addr]
            yield addr, data
            addr += len(data)
            counter = (counter + 1) & 0xFF
            if len(data) > payload:
                raise UdsError("ECU sent more than maxNumberOfBlockLength")
        c.transfer_exit()
    else:
        addr = r.address
        end = r.address + r.size
        while addr < end:
            n = min(p.read_chunk, end - addr)
            data = c.read_memory(addr, n, p.alfid)
            if len(data) != n:
                raise UdsError(f"short read at 0x{addr:08X}: {len(data)} of {n}")
            yield addr, data
            addr += n


# -- write ----------------------------------------------------------------------
def prepare_image(p: Profile, image_path: Path, fix_checksums: bool, allow_no_checksum_plugin: bool) -> bytes:
    """Load and validate an image before touching the ECU. Raises SafetyError."""
    image = bytearray(image_path.read_bytes())
    if p.image_size and len(image) != p.image_size:
        raise SafetyError(f"image is {len(image):#x} bytes, profile expects {p.image_size:#x}")
    if not p.has_checksum_plugin and not allow_no_checksum_plugin:
        raise SafetyError("profile has no checksum plugin, so a modified image cannot be validated. "
                          "Write an unmodified backup only, or pass --no-checksum-plugin-ok if you "
                          "corrected checksums yourself.")
    try:
        if fix_checksums:
            for msg in p.fix_checksums(image):
                log.info("checksum: %s", msg)
        problems = p.verify_checksums(bytes(image))
    except NotImplementedError as e:
        raise SafetyError(f"checksum plugin incomplete: {e}") from e
    if problems:
        raise SafetyError("checksum verification failed:\n  " + "\n  ".join(problems))
    return bytes(image)


def write_flash(c: UdsClient, p: Profile, image: bytes, progress: Progress = _noop,
                recover: bool = False, only: list[str] | None = None) -> None:
    """Program the writable regions of `image`.

    recover=True skips the application-side steps (extended session,
    preconditions, comm control) and goes straight to the programming
    session, for an ECU left in its bootloader by an interrupted write.
    """
    regions = [r for r in p.regions if r.writable and (not only or r.name in only)]
    if not regions:
        raise SafetyError("no writable regions selected")
    key_fn = p.key_fn()  # fail before touching the ECU if missing
    check_voltage(c, p.min_voltage)

    if not recover:
        c.session(0x03)
        for rid, data in p.pre_routines:
            res = c.routine(rid, data)
            if res and res[0] != 0x00:
                raise SafetyError(f"precondition routine 0x{rid:04X} reported {res.hex()}")
        _best_effort(c.control_dtc_setting, False)
        if p.use_comm_control:
            _best_effort(c.communication_control, False)

    c.session(p.programming_session)
    time.sleep(p.session_switch_delay_ms / 1000)
    c.start_tester_present()
    try:
        c.security_access(p.program_security_level, key_fn)
        total = sum(r.size for r in regions)
        done = 0
        for r in regions:
            data = image[r.file_offset:r.file_offset + r.size]
            done = _program_region(c, p, r, data, progress, done, total)
        if p.dependencies_routine is not None:
            res = c.routine(p.dependencies_routine)
            if res and res[0] != 0x00:
                raise UdsError(f"check programming dependencies failed: {res.hex()}")
    except Exception:
        log.error("WRITE INTERRUPTED. Do not turn the ignition off. Keep the battery charged and "
                  "run the write again with --recover using the same image.")
        raise
    finally:
        c.stop_tester_present()
    c.ecu_reset(0x01)
    progress("done", 1, 1)


def _program_region(c, p: Profile, r: Region, data: bytes, progress: Progress, done: int, total: int) -> int:
    a, l = p.alfid & 0x0F, p.alfid >> 4
    if p.erase_routine is not None:
        progress(f"erase {r.name}", done, total)
        erase_at = r.erase_address if r.erase_address is not None else r.address
        res = c.routine(p.erase_routine, erase_at.to_bytes(a, "big") + r.size.to_bytes(l, "big"),
                        timeout_ms=max(c.p2_star_ms, 30000))
        if res and res[0] != 0x00:
            raise UdsError(f"erase of {r.name} failed: {res.hex()}")
    block = c.request_download(r.address, r.size, p.alfid)
    step = block - 2
    if step <= 0:
        raise UdsError(f"ECU reported unusable block length {block}")
    counter = 1
    for off in range(0, len(data), step):
        c.transfer_data(counter, data[off:off + step])
        counter = (counter + 1) & 0xFF
        done += min(step, len(data) - off)
        progress(f"write {r.name}", done, total)
    c.transfer_exit()
    if p.check_memory_routine is not None:
        crc = zlib.crc32(data).to_bytes(4, "big")
        res = c.routine(p.check_memory_routine, crc)
        if res and res[0] != 0x00:
            raise UdsError(f"memory check of {r.name} failed: {res.hex()}")
    return done


def _best_effort(fn, *args):
    try:
        fn(*args)
    except NegativeResponse as e:
        log.info("optional step skipped: %s", e)
