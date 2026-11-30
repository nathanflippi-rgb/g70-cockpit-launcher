"""ISO 14229 (UDS) client on top of a Transport."""

from __future__ import annotations

import logging
import threading
import time
from typing import Callable

from .transport import Transport

log = logging.getLogger(__name__)

NRC_NAMES = {
    0x10: "generalReject", 0x11: "serviceNotSupported", 0x12: "subFunctionNotSupported",
    0x13: "incorrectMessageLengthOrInvalidFormat", 0x14: "responseTooLong", 0x21: "busyRepeatRequest",
    0x22: "conditionsNotCorrect", 0x24: "requestSequenceError", 0x31: "requestOutOfRange",
    0x33: "securityAccessDenied", 0x35: "invalidKey", 0x36: "exceededNumberOfAttempts",
    0x37: "requiredTimeDelayNotExpired", 0x70: "uploadDownloadNotAccepted", 0x71: "transferDataSuspended",
    0x72: "generalProgrammingFailure", 0x73: "wrongBlockSequenceCounter", 0x78: "responsePending",
    0x7E: "subFunctionNotSupportedInActiveSession", 0x7F: "serviceNotSupportedInActiveSession",
    0x92: "voltageTooHigh", 0x93: "voltageTooLow",
}

# Common ISO 14229 / ISO 26021 identifiers
DID_NAMES = {
    0xF187: "Spare part number", 0xF188: "ECU software number", 0xF189: "ECU software version",
    0xF18A: "System supplier ID", 0xF18C: "ECU serial number", 0xF190: "VIN",
    0xF191: "ECU hardware number", 0xF192: "Supplier HW number", 0xF193: "Supplier HW version",
    0xF194: "Supplier SW number", 0xF195: "Supplier SW version", 0xF197: "System name",
}


class UdsError(Exception):
    pass


class NegativeResponse(UdsError):
    def __init__(self, sid: int, nrc: int):
        self.sid, self.nrc = sid, nrc
        super().__init__(f"service 0x{sid:02X} rejected: NRC 0x{nrc:02X} {NRC_NAMES.get(nrc, '')}".rstrip())


class UdsTimeout(UdsError):
    pass


class UdsClient:
    def __init__(self, transport: Transport, p2_ms: int = 150, p2_star_ms: int = 5000):
        self.t = transport
        self.p2_ms = p2_ms
        self.p2_star_ms = p2_star_ms
        self._lock = threading.RLock()
        self._last_tx = 0.0
        self._tp_thread: threading.Thread | None = None
        self._tp_stop = threading.Event()

    # -- core ------------------------------------------------------------
    def request(self, payload: bytes, timeout_ms: int | None = None, expect_response: bool = True) -> bytes:
        sid = payload[0]
        with self._lock:
            self.t.clear_rx()
            log.debug("TX %s", payload[:32].hex())
            self.t.send(payload)
            self._last_tx = time.monotonic()
            if not expect_response:
                return b""
            wait = timeout_ms or self.p2_ms
            while True:
                rsp = self.t.recv(wait)
                if rsp is None:
                    raise UdsTimeout(f"no response to service 0x{sid:02X}")
                log.debug("RX %s", rsp[:32].hex())
                if rsp[0] == 0x7F and len(rsp) >= 3 and rsp[1] == sid:
                    if rsp[2] == 0x78:
                        wait = self.p2_star_ms
                        continue
                    raise NegativeResponse(sid, rsp[2])
                if rsp[0] == sid + 0x40:
                    return rsp
                log.debug("ignoring unrelated frame %s", rsp[:8].hex())

    # -- tester present -----------------------------------------------------
    def start_tester_present(self, interval_s: float = 2.0):
        """Keep a non-default session alive while the client is idle."""
        if self._tp_thread:
            return
        self._tp_stop.clear()

        def loop():
            while not self._tp_stop.wait(0.25):
                if time.monotonic() - self._last_tx >= interval_s:
                    try:
                        self.request(b"\x3E\x80", expect_response=False)  # suppressPosRsp
                    except Exception as e:  # pragma: no cover
                        log.warning("tester present failed: %s", e)

        self._tp_thread = threading.Thread(target=loop, name="tester-present", daemon=True)
        self._tp_thread.start()

    def stop_tester_present(self):
        if self._tp_thread:
            self._tp_stop.set()
            self._tp_thread.join()
            self._tp_thread = None

    # -- services ------------------------------------------------------------
    def session(self, level: int) -> bytes:
        return self.request(bytes([0x10, level]))

    def ecu_reset(self, kind: int = 0x01):
        return self.request(bytes([0x11, kind]))

    def security_access(self, level: int, key_fn: Callable[[bytes, int], bytes]) -> None:
        """level must be the odd requestSeed sub-function."""
        if level % 2 == 0:
            raise ValueError("security level must be the odd (requestSeed) value")
        seed = self.request(bytes([0x27, level]))[2:]
        if not any(seed):
            log.info("security level 0x%02X already unlocked", level)
            return
        key = key_fn(seed, level)
        self.request(bytes([0x27, level + 1]) + key)

    def read_did(self, did: int) -> bytes:
        rsp = self.request(b"\x22" + did.to_bytes(2, "big"))
        if int.from_bytes(rsp[1:3], "big") != did:
            raise UdsError(f"DID echo mismatch for 0x{did:04X}")
        return rsp[3:]

    def read_dtcs(self, status_mask: int = 0xFF) -> list[tuple[int, int]]:
        rsp = self.request(bytes([0x19, 0x02, status_mask]))
        body = rsp[3:]
        return [(int.from_bytes(body[i:i + 3], "big"), body[i + 3]) for i in range(0, len(body) - 3, 4)]

    def clear_dtcs(self, group: int = 0xFFFFFF):
        self.request(b"\x14" + group.to_bytes(3, "big"), timeout_ms=self.p2_star_ms)

    def control_dtc_setting(self, on: bool):
        self.request(bytes([0x85, 0x01 if on else 0x02]))

    def communication_control(self, enable: bool):
        self.request(bytes([0x28, 0x00 if enable else 0x03, 0x01]))

    def routine(self, rid: int, data: bytes = b"", sub: int = 0x01, timeout_ms: int | None = None) -> bytes:
        rsp = self.request(bytes([0x31, sub]) + rid.to_bytes(2, "big") + data,
                           timeout_ms=timeout_ms or self.p2_star_ms)
        return rsp[4:]

    def read_memory(self, addr: int, size: int, alfid: int = 0x44) -> bytes:
        a, l = alfid & 0x0F, alfid >> 4
        rsp = self.request(bytes([0x23, alfid]) + addr.to_bytes(a, "big") + size.to_bytes(l, "big"))
        return rsp[1:]

    def request_download(self, addr: int, size: int, alfid: int = 0x44, dfi: int = 0x00) -> int:
        return self._request_xfer(0x34, addr, size, alfid, dfi)

    def request_upload(self, addr: int, size: int, alfid: int = 0x44, dfi: int = 0x00) -> int:
        return self._request_xfer(0x35, addr, size, alfid, dfi)

    def _request_xfer(self, sid, addr, size, alfid, dfi) -> int:
        a, l = alfid & 0x0F, alfid >> 4
        rsp = self.request(bytes([sid, dfi, alfid]) + addr.to_bytes(a, "big") + size.to_bytes(l, "big"),
                           timeout_ms=self.p2_star_ms)
        n = rsp[1] >> 4
        return int.from_bytes(rsp[2:2 + n], "big")  # maxNumberOfBlockLength (includes SID + counter)

    def transfer_data(self, counter: int, data: bytes = b"") -> bytes:
        rsp = self.request(bytes([0x36, counter & 0xFF]) + data, timeout_ms=self.p2_star_ms)
        if rsp[1] != counter & 0xFF:
            raise UdsError(f"block counter echo {rsp[1]:#04x} != {counter & 0xFF:#04x}")
        return rsp[2:]

    def transfer_exit(self, data: bytes = b"") -> bytes:
        return self.request(b"\x37" + data, timeout_ms=self.p2_star_ms)[1:]


def format_dtc(code: int) -> str:
    """0x012345 -> 'P0123-45' (SAE J2012 letter + 4 digits, plus failure type byte)."""
    letter = "PCBU"[(code >> 22) & 0x3]
    return f"{letter}{(code >> 20) & 0x3}{(code >> 8) & 0xFFF:03X}-{code & 0xFF:02X}"


DTC_STATUS_BITS = ["testFailed", "failedThisCycle", "pending", "confirmed",
                   "notCompletedSinceClear", "failedSinceClear", "notCompletedThisCycle", "MIL"]


def format_status(status: int) -> str:
    return ",".join(n for i, n in enumerate(DTC_STATUS_BITS) if status & (1 << i)) or "-"
