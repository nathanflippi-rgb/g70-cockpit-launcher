# flasher

A from-scratch ECU diagnostic and flashing tool built on public standards:
ISO 14229 (UDS), ISO 15765 (CAN transport) and SAE J2534 (pass-thru adapters).

It reads ECU info, reads and clears DTCs, reads full flash, and writes flash
with recovery. A built-in simulated ECU lets you develop and test without a
car.

## Quick start (no hardware)

```bash
cd flasher
python -m flasher -p profiles/sim.json --sim info
python -m flasher -p profiles/sim.json --sim dtc
python -m flasher -p profiles/sim.json --sim read backup.bin
python -m flasher -p profiles/sim.json --sim write backup.bin --fix-checksums
python -m pytest -q
```

## With a J2534 adapter (Windows)

```bash
python -m flasher devices
python -m flasher -p profiles/my_ecu.json -d openport info
```

Most J2534 DLLs are **32-bit**, so use a 32-bit Python unless your vendor
ships a 64-bit DLL.

## Layout

| File | Purpose |
|---|---|
| `flasher/j2534.py` | ctypes wrapper for the J2534 v04.04 API (open, ISO 15765 channel, flow-control filter, battery voltage) |
| `flasher/transport.py` | Transport interface + J2534 implementation |
| `flasher/uds.py` | UDS client: sessions, tester present, security access, DIDs, DTCs, memory read, download/upload, routines, NRC 0x78 handling |
| `flasher/profile.py` | Loads ECU profiles (JSON) and plugins |
| `flasher/ops.py` | info / DTC / read / write flows with safety checks |
| `flasher/sim.py` | Simulated ECU for development and tests |
| `profiles/` | `sim.json` (works with `--sim`) and `template_ecu.json` |
| `plugins/` | Seed/key and checksum plugins (demo + templates) |

## Adding a real ECU

Copy `profiles/template_ecu.json`, then fill in the following from your own
research on that exact ECU and software number:

- **CAN IDs** (`tx_id` / `rx_id`; engine ECUs are usually 0x7E0 / 0x7E8).
- **Regions**: address, size and position in the image. Mark bootloader areas `"writable": false`.
- **Read method**: `read_memory` (0x23) or `upload` (0x35). Many ECUs allow neither from the application and need a bootloader-level read.
- **Programming routines**: erase, check-memory and dependency-check IDs and data formats. The defaults are the ISO 14229 suggestions; OEMs vary.
- **Security plugin**: `compute_key(seed, level)`. It's ECU-specific and isn't included.
- **Checksum plugin**: `verify` / `fix`. Without a working `verify`, writes of modified images are refused.

Many newer ECUs also check that calibration data is cryptographically signed.
On those, a modified image is rejected at the dependency check even with the
correct key and checksums.

## Safety behaviour

- Writes are refused (before contacting the ECU) when the image size is wrong,
  checksums fail, there's no checksum plugin, no seed/key plugin, no writable
  regions, or battery voltage is below `min_voltage`.
- Regions marked non-writable (bootloader) are never erased.
- If a write is interrupted, the ECU stays in its bootloader. Keep power on and
  run `write <same image> --recover`.
- Every UDS frame is logged to `flasher.log`.
- Always keep a verified original backup (`read` writes a `.sha256` next to it).
