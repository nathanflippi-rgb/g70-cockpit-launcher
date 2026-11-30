"""Minimal SAE J2534-1 (v04.04) pass-thru wrapper using ctypes.

Windows only. Most vendor DLLs are 32-bit, so run the app with a 32-bit
Python unless your device ships a 64-bit DLL (`list_devices()` reports the
DLL path; a "%1 is not a valid Win32 application" error means a bitness
mismatch).
"""

from __future__ import annotations

import ctypes
import sys
from ctypes import POINTER, Structure, byref, c_char, c_char_p, c_ubyte, c_ulong, c_void_p
from dataclasses import dataclass

# Protocol IDs
CAN = 5
ISO15765 = 6

# Filter types
PASS_FILTER = 1
BLOCK_FILTER = 2
FLOW_CONTROL_FILTER = 3

# Ioctl IDs
GET_CONFIG = 0x01
SET_CONFIG = 0x02
READ_VBATT = 0x03
CLEAR_TX_BUFFER = 0x07
CLEAR_RX_BUFFER = 0x08

# Config parameters
DATA_RATE = 0x01
LOOPBACK = 0x03
ISO15765_BS = 0x1E
ISO15765_STMIN = 0x1F

# TxFlags
ISO15765_FRAME_PAD = 0x40

# RxStatus bits
TX_MSG_TYPE = 0x01          # loopback echo of our own frame
START_OF_MESSAGE = 0x02     # ISO15765 first-frame indication
TX_DONE = 0x08              # ISO15765 transmit-complete indication

# Status codes
STATUS_NOERROR = 0x00
ERR_TIMEOUT = 0x09
ERR_BUFFER_EMPTY = 0x10

MAX_DATA = 4128


class PassThruMsg(Structure):
    _fields_ = [
        ("ProtocolID", c_ulong),
        ("RxStatus", c_ulong),
        ("TxFlags", c_ulong),
        ("Timestamp", c_ulong),
        ("DataSize", c_ulong),
        ("ExtraDataIndex", c_ulong),
        ("Data", c_ubyte * MAX_DATA),
    ]


class SConfig(Structure):
    _fields_ = [("Parameter", c_ulong), ("Value", c_ulong)]


class SConfigList(Structure):
    _fields_ = [("NumOfParams", c_ulong), ("ConfigPtr", POINTER(SConfig))]


class J2534Error(Exception):
    def __init__(self, func: str, code: int, detail: str = ""):
        super().__init__(f"{func} failed: 0x{code:02X} {detail}".strip())
        self.code = code


@dataclass
class DeviceInfo:
    name: str
    vendor: str
    dll_path: str


def list_devices() -> list[DeviceInfo]:
    """Enumerate J2534 v04.04 devices registered in the Windows registry."""
    if sys.platform != "win32":
        return []
    import winreg

    found: list[DeviceInfo] = []
    for root_path in (r"SOFTWARE\PassThruSupport.04.04", r"SOFTWARE\WOW6432Node\PassThruSupport.04.04"):
        try:
            root = winreg.OpenKey(winreg.HKEY_LOCAL_MACHINE, root_path)
        except OSError:
            continue
        i = 0
        while True:
            try:
                sub = winreg.EnumKey(root, i)
            except OSError:
                break
            i += 1
            try:
                k = winreg.OpenKey(root, sub)
                dll = winreg.QueryValueEx(k, "FunctionLibrary")[0]
                name = _reg_str(winreg, k, "Name") or sub
                vendor = _reg_str(winreg, k, "Vendor") or ""
                if not any(d.dll_path.lower() == dll.lower() for d in found):
                    found.append(DeviceInfo(name, vendor, dll))
            except OSError:
                continue
    return found


def _reg_str(winreg, key, name):
    try:
        return winreg.QueryValueEx(key, name)[0]
    except OSError:
        return None


class J2534Device:
    """One opened pass-thru device. Use as a context manager."""

    def __init__(self, dll_path: str):
        if sys.platform != "win32":
            raise RuntimeError("J2534 DLLs are only available on Windows; use --sim elsewhere")
        self._dll = ctypes.WinDLL(dll_path)  # J2534 uses __stdcall
        self._device_id = c_ulong(0)
        self._open = False

    # -- low level -------------------------------------------------------
    def _check(self, func: str, status: int, ok=(STATUS_NOERROR,)):
        if status in ok:
            return status
        buf = (c_char * 80)()
        try:
            self._dll.PassThruGetLastError(buf)
            detail = buf.value.decode(errors="replace")
        except Exception:
            detail = ""
        raise J2534Error(func, status, detail)

    def open(self) -> "J2534Device":
        self._check("PassThruOpen", self._dll.PassThruOpen(c_void_p(None), byref(self._device_id)))
        self._open = True
        return self

    def close(self):
        if self._open:
            self._dll.PassThruClose(self._device_id)
            self._open = False

    def __enter__(self):
        return self.open()

    def __exit__(self, *exc):
        self.close()

    def read_vbatt(self) -> float:
        """Battery voltage at the OBD port, in volts."""
        mv = c_ulong(0)
        self._check("READ_VBATT", self._dll.PassThruIoctl(self._device_id, READ_VBATT, None, byref(mv)))
        return mv.value / 1000.0

    def connect_iso15765(self, tx_id: int, rx_id: int, baud: int = 500000,
                         block_size: int = 0, st_min: int = 0) -> "IsoTpChannel":
        ch = c_ulong(0)
        self._check("PassThruConnect", self._dll.PassThruConnect(self._device_id, ISO15765, 0, baud, byref(ch)))
        chan = IsoTpChannel(self, ch, tx_id, rx_id)
        chan.set_config({ISO15765_BS: block_size, ISO15765_STMIN: st_min, LOOPBACK: 0})
        chan.install_flow_control_filter()
        return chan


class IsoTpChannel:
    """ISO 15765 channel. The device does segmentation/flow control."""

    def __init__(self, dev: J2534Device, channel_id: c_ulong, tx_id: int, rx_id: int):
        self._dev = dev
        self._dll = dev._dll
        self._ch = channel_id
        self.tx_id = tx_id
        self.rx_id = rx_id
        self._filter = c_ulong(0)

    def set_config(self, params: dict[int, int]):
        arr = (SConfig * len(params))(*[SConfig(k, v) for k, v in params.items()])
        lst = SConfigList(len(params), arr)
        self._dev._check("SET_CONFIG", self._dll.PassThruIoctl(self._ch, SET_CONFIG, byref(lst), None))

    def install_flow_control_filter(self):
        mask, pattern, fc = (self._msg(b"\xff\xff\xff\xff"), self._msg(self.rx_id.to_bytes(4, "big")),
                             self._msg(self.tx_id.to_bytes(4, "big")))
        self._dev._check("PassThruStartMsgFilter", self._dll.PassThruStartMsgFilter(
            self._ch, FLOW_CONTROL_FILTER, byref(mask), byref(pattern), byref(fc), byref(self._filter)))

    def _msg(self, data: bytes, tx_flags: int = ISO15765_FRAME_PAD) -> PassThruMsg:
        m = PassThruMsg()
        m.ProtocolID = ISO15765
        m.TxFlags = tx_flags
        m.DataSize = len(data)
        ctypes.memmove(m.Data, data, len(data))
        return m

    def clear_rx(self):
        self._dll.PassThruIoctl(self._ch, CLEAR_RX_BUFFER, None, None)

    def send(self, payload: bytes, timeout_ms: int = 1000):
        m = self._msg(self.tx_id.to_bytes(4, "big") + payload)
        n = c_ulong(1)
        self._dev._check("PassThruWriteMsgs", self._dll.PassThruWriteMsgs(self._ch, byref(m), byref(n), timeout_ms))

    def recv(self, timeout_ms: int) -> bytes | None:
        """Return the next complete ISO-TP payload from rx_id, or None on timeout."""
        import time

        deadline = time.monotonic() + timeout_ms / 1000.0
        while True:
            remaining = int((deadline - time.monotonic()) * 1000)
            if remaining <= 0:
                return None
            m = PassThruMsg()
            n = c_ulong(1)
            st = self._dll.PassThruReadMsgs(self._ch, byref(m), byref(n), min(remaining, 50))
            self._dev._check("PassThruReadMsgs", st, ok=(STATUS_NOERROR, ERR_TIMEOUT, ERR_BUFFER_EMPTY))
            if n.value == 0:
                continue
            if m.RxStatus & (TX_MSG_TYPE | START_OF_MESSAGE | TX_DONE) or m.DataSize <= 4:
                continue
            raw = bytes(m.Data[: m.DataSize])
            if int.from_bytes(raw[:4], "big") != self.rx_id:
                continue
            return raw[4:]

    def close(self):
        self._dll.PassThruDisconnect(self._ch)
