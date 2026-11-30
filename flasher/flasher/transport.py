"""Transport abstraction: anything that moves whole ISO-TP payloads."""

from __future__ import annotations

from typing import Protocol


class Transport(Protocol):
    def send(self, payload: bytes) -> None: ...
    def recv(self, timeout_ms: int) -> bytes | None: ...
    def clear_rx(self) -> None: ...
    def read_vbatt(self) -> float | None: ...
    def close(self) -> None: ...


class J2534Transport:
    """Opens a J2534 device and an ISO 15765 channel to one ECU."""

    def __init__(self, dll_path: str, tx_id: int, rx_id: int, baud: int = 500000):
        from .j2534 import J2534Device

        self._dev = J2534Device(dll_path).open()
        try:
            self._ch = self._dev.connect_iso15765(tx_id, rx_id, baud)
        except Exception:
            self._dev.close()
            raise

    def send(self, payload: bytes) -> None:
        self._ch.send(payload)

    def recv(self, timeout_ms: int) -> bytes | None:
        return self._ch.recv(timeout_ms)

    def clear_rx(self) -> None:
        self._ch.clear_rx()

    def read_vbatt(self) -> float | None:
        return self._dev.read_vbatt()

    def close(self) -> None:
        try:
            self._ch.close()
        finally:
            self._dev.close()
