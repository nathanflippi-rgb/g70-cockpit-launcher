"""Template security-access plugin.

Implement compute_key for your ECU. The algorithm is ECU-specific and must
come from your own research or a licensed source. Until it is implemented,
the flasher refuses to start a write (it fails before touching the ECU).
"""


def compute_key(seed: bytes, level: int) -> bytes:
    raise NotImplementedError("seed/key algorithm for this ECU is not implemented")
