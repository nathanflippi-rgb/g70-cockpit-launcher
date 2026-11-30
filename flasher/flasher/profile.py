"""ECU profiles (JSON) and user plugins (seed/key, checksums).

A profile describes *where* things are for one ECU/software family; the
flasher logic stays generic. Integers may be written as numbers or as hex
strings ("0x7E0").
"""

from __future__ import annotations

import importlib.util
import json
from dataclasses import dataclass, field
from pathlib import Path
from types import ModuleType
from typing import Any, Callable


def _int(v: Any) -> int:
    return int(v, 0) if isinstance(v, str) else int(v)


def _opt_int(v: Any) -> int | None:
    return None if v is None else _int(v)


@dataclass
class Region:
    name: str
    address: int        # ECU address
    size: int
    file_offset: int    # offset of this region inside a full-flash image
    writable: bool = True
    erase_address: int | None = None  # some bootloaders erase by logical block id instead


@dataclass
class Profile:
    name: str
    path: Path
    tx_id: int
    rx_id: int
    baud: int = 500000
    alfid: int = 0x44
    read_method: str = "read_memory"     # "read_memory" (0x23) or "upload" (0x35/0x36)
    read_chunk: int = 0x800
    image_size: int = 0
    regions: list[Region] = field(default_factory=list)
    read_security_level: int | None = None
    program_security_level: int = 0x01
    programming_session: int = 0x02
    session_switch_delay_ms: int = 500
    min_voltage: float = 12.5
    use_comm_control: bool = True
    pre_routines: list[tuple[int, bytes]] = field(default_factory=list)
    erase_routine: int | None = 0xFF00
    check_memory_routine: int | None = None
    dependencies_routine: int | None = 0xFF01
    security_plugin: ModuleType | None = None
    checksum_plugin: ModuleType | None = None

    # -- plugin helpers ------------------------------------------------------
    def key_fn(self) -> Callable[[bytes, int], bytes]:
        mod = self.security_plugin
        if mod is None or not hasattr(mod, "compute_key"):
            raise RuntimeError(
                f"profile '{self.name}' has no security plugin with compute_key(seed, level); "
                "the ECU will refuse writes without it")
        return mod.compute_key

    def verify_checksums(self, image: bytes) -> list[str]:
        """Returns a list of problems (empty = OK or no plugin)."""
        mod = self.checksum_plugin
        if mod is None or not hasattr(mod, "verify"):
            return []
        return list(mod.verify(image, self))

    def fix_checksums(self, image: bytearray) -> list[str]:
        mod = self.checksum_plugin
        if mod is None or not hasattr(mod, "fix"):
            return []
        return list(mod.fix(image, self))

    @property
    def has_checksum_plugin(self) -> bool:
        return self.checksum_plugin is not None


def _load_plugin(base: Path, rel: str | None) -> ModuleType | None:
    if not rel:
        return None
    p = (base / rel).resolve()
    spec = importlib.util.spec_from_file_location(f"flasher_plugin_{p.stem}", p)
    if spec is None or spec.loader is None:
        raise RuntimeError(f"cannot load plugin {p}")
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def load_profile(path: str | Path) -> Profile:
    path = Path(path)
    d = json.loads(path.read_text())
    base = path.parent
    regions = [Region(name=r["name"], address=_int(r["address"]), size=_int(r["size"]),
                      file_offset=_int(r.get("file_offset", 0)), writable=bool(r.get("writable", True)),
                      erase_address=_opt_int(r.get("erase_address")))
               for r in d.get("regions", [])]
    sec = d.get("security", {})
    prog = d.get("programming", {})
    image_size = _int(d.get("image_size", 0)) or max((r.file_offset + r.size for r in regions), default=0)
    return Profile(
        name=d["name"], path=path, tx_id=_int(d["tx_id"]), rx_id=_int(d["rx_id"]),
        baud=_int(d.get("baud", 500000)), alfid=_int(d.get("alfid", 0x44)),
        read_method=d.get("read_method", "read_memory"), read_chunk=_int(d.get("read_chunk", 0x800)),
        image_size=image_size, regions=regions,
        read_security_level=_opt_int(sec.get("read_level")),
        program_security_level=_int(sec.get("program_level", 0x01)),
        programming_session=_int(prog.get("session", 0x02)),
        session_switch_delay_ms=_int(prog.get("session_switch_delay_ms", 500)),
        min_voltage=float(prog.get("min_voltage", 12.5)),
        use_comm_control=bool(prog.get("comm_control", True)),
        pre_routines=[(_int(r["id"]), bytes.fromhex(r.get("data", ""))) for r in prog.get("pre_routines", [])],
        erase_routine=_opt_int(prog.get("erase_routine", 0xFF00)),
        check_memory_routine=_opt_int(prog.get("check_memory_routine")),
        dependencies_routine=_opt_int(prog.get("dependencies_routine", 0xFF01)),
        security_plugin=_load_plugin(base, sec.get("plugin")),
        checksum_plugin=_load_plugin(base, d.get("checksum", {}).get("plugin")),
    )
