"""Simulated UDS ECU + in-memory transport, for development and tests.

The seed/key here is a deliberately trivial demo algorithm. It is NOT any
real manufacturer's algorithm.
"""

from __future__ import annotations

import collections
import os
import zlib


def demo_compute_key(seed: bytes, level: int) -> bytes:
    return bytes((b ^ 0x5A ^ level) for b in seed)


class SimEcu:
    def __init__(self, size: int = 0x40000, base: int = 0x80000000, vin: str = "SIMVIN00000000000"):
        self.base = base
        self.mem = bytearray(os.urandom(size))
        self.session = 0x01
        self.unlocked: int | None = None
        self.seed: bytes | None = None
        self.dtc_off = False
        self.dtcs = [(0x030000, 0x09), (0xC12100, 0x08)]  # P0300 misfire, U0121
        self.dids = {0xF190: vin.encode(), 0xF187: b"39101-2XXXX", 0xF189: b"SIM.V1.00",
                     0xF18C: b"SN0001", 0xF191: b"HW-SIM-01"}
        self.dl: dict | None = None
        self.ul: dict | None = None
        self.active: str | None = None
        self.erased: set[tuple[int, int]] = set()
        self.fail_at_block: int | None = None   # inject a dropout during TransferData
        self.vbatt = 13.2

    # -- helpers ------------------------------------------------------------
    def _nrc(self, sid, code):
        return bytes([0x7F, sid, code])

    def _addr_len(self, req: bytes, i: int):
        alfid = req[i]
        a, l = alfid & 0xF, alfid >> 4
        addr = int.from_bytes(req[i + 1:i + 1 + a], "big")
        size = int.from_bytes(req[i + 1 + a:i + 1 + a + l], "big")
        return addr, size

    def _off(self, addr: int, size: int) -> int | None:
        off = addr - self.base
        return off if 0 <= off and off + size <= len(self.mem) else None

    # -- dispatcher ---------------------------------------------------------
    def handle(self, req: bytes) -> list[bytes]:
        sid = req[0]
        h = getattr(self, f"_s{sid:02X}", None)
        if h is None:
            return [self._nrc(sid, 0x11)]
        r = h(req)
        return r if isinstance(r, list) else ([r] if r else [])

    def _s10(self, req):
        self.session = req[1]
        self.unlocked = None
        return bytes([0x50, req[1], 0x00, 0x32, 0x01, 0xF4])

    def _s11(self, req):
        self.session, self.unlocked = 0x01, None
        return bytes([0x51, req[1]])

    def _s3E(self, req):
        return None if req[1] & 0x80 else b"\x7E\x00"

    def _s27(self, req):
        lvl = req[1]
        if self.session == 0x01:
            return self._nrc(0x27, 0x7F)
        if lvl % 2:
            if self.unlocked == lvl:
                return bytes([0x67, lvl, 0, 0, 0, 0])
            self.seed = os.urandom(4)
            return bytes([0x67, lvl]) + self.seed
        if self.seed is None:
            return self._nrc(0x27, 0x24)
        if req[2:] != demo_compute_key(self.seed, lvl - 1):
            self.seed = None
            return self._nrc(0x27, 0x35)
        self.unlocked, self.seed = lvl - 1, None
        return bytes([0x67, lvl])

    def _s22(self, req):
        did = int.from_bytes(req[1:3], "big")
        if did not in self.dids:
            return self._nrc(0x22, 0x31)
        return b"\x62" + req[1:3] + self.dids[did]

    def _s19(self, req):
        if req[1] != 0x02:
            return self._nrc(0x19, 0x12)
        body = b"".join(c.to_bytes(3, "big") + bytes([s]) for c, s in self.dtcs if s & req[2])
        return bytes([0x59, 0x02, 0xFF]) + body

    def _s14(self, req):
        self.dtcs = []
        return [self._nrc(0x14, 0x78), b"\x54"]

    def _s85(self, req):
        self.dtc_off = req[1] == 0x02
        return bytes([0xC5, req[1]])

    def _s28(self, req):
        return bytes([0x68, req[1]])

    def _s23(self, req):
        addr, size = self._addr_len(req, 1)
        off = self._off(addr, size)
        if off is None or size > 0xFFE:
            return self._nrc(0x23, 0x31)
        return b"\x63" + bytes(self.mem[off:off + size])

    def _s31(self, req):
        sub, rid = req[1], int.from_bytes(req[2:4], "big")
        head = bytes([0x71, sub]) + req[2:4]
        if rid == 0xFF00:  # erase
            if self.session != 0x02 or self.unlocked is None:
                return self._nrc(0x31, 0x33)
            addr, size = self._addr_len(bytes([0x44]) + req[4:], 0)
            off = self._off(addr, size)
            if off is None:
                return self._nrc(0x31, 0x31)
            self.mem[off:off + size] = b"\xff" * size
            self.erased.add((addr, size))
            return [self._nrc(0x31, 0x78), head + b"\x00"]
        if rid == 0x0202:  # check memory: CRC32 of last download
            if not self.dl:
                return self._nrc(0x31, 0x24)
            off = self._off(self.dl["addr"], self.dl["size"])
            ok = zlib.crc32(self.mem[off:off + self.dl["size"]]).to_bytes(4, "big") == req[4:8]
            return head + (b"\x00" if ok else b"\x01")
        if rid == 0xFF01:
            return head + b"\x00"
        if rid == 0x0203:
            return head + b"\x00"
        return self._nrc(0x31, 0x31)

    def _s34(self, req):
        if self.session != 0x02 or self.unlocked is None:
            return self._nrc(0x34, 0x33)
        addr, size = self._addr_len(req, 2)
        if (addr, size) not in self.erased:
            return self._nrc(0x34, 0x70)
        self.dl = {"addr": addr, "size": size, "pos": 0, "counter": 1}
        self.active = "dl"
        return bytes([0x74, 0x20, 0x04, 0x02])  # maxNumberOfBlockLength = 0x402

    def _s35(self, req):
        addr, size = self._addr_len(req, 2)
        if self._off(addr, size) is None:
            return self._nrc(0x35, 0x31)
        self.ul = {"addr": addr, "size": size, "pos": 0, "counter": 1}
        self.active = "ul"
        return bytes([0x75, 0x20, 0x04, 0x02])

    def _s36(self, req):
        st = {"dl": self.dl, "ul": self.ul}.get(self.active or "")
        if not st:
            return self._nrc(0x36, 0x24)
        if req[1] != st["counter"]:
            return self._nrc(0x36, 0x73)
        if self.fail_at_block is not None and self.active == "dl" and st["counter"] == self.fail_at_block:
            self.fail_at_block = None
            return None  # simulated dropout: no response
        off = self._off(st["addr"], st["size"]) + st["pos"]
        if self.active == "dl":
            data = req[2:]
            self.mem[off:off + len(data)] = data
            st["pos"] += len(data)
            out = bytes([0x76, req[1]])
        else:
            n = min(0x400, st["size"] - st["pos"])
            out = bytes([0x76, req[1]]) + bytes(self.mem[off:off + n])
            st["pos"] += n
        st["counter"] = (st["counter"] + 1) & 0xFF
        return out

    def _s37(self, req):
        self.active = None
        return b"\x77"


class SimTransport:
    def __init__(self, ecu: SimEcu):
        self.ecu = ecu
        self.q: collections.deque[bytes] = collections.deque()

    def send(self, payload: bytes) -> None:
        self.q.extend(self.ecu.handle(payload))

    def recv(self, timeout_ms: int) -> bytes | None:
        return self.q.popleft() if self.q else None

    def clear_rx(self) -> None:
        self.q.clear()

    def read_vbatt(self) -> float | None:
        return self.ecu.vbatt

    def close(self) -> None:
        pass
