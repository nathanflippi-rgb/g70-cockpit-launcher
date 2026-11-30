"""Seed/key for the built-in SIMULATOR only. Not a real manufacturer algorithm."""


def compute_key(seed: bytes, level: int) -> bytes:
    return bytes((b ^ 0x5A ^ level) for b in seed)
