"""Template checksum plugin.

verify(image, profile) -> iterable of problem strings (empty = OK)
fix(image: bytearray, profile) -> iterable of messages describing changes

Until verify() actually checks something, a modified image is NOT
protected. Leave verify unimplemented (raise) so writes are refused.
"""


def verify(image: bytes, profile):
    raise NotImplementedError("checksum verification for this ECU is not implemented")


def fix(image: bytearray, profile):
    raise NotImplementedError("checksum correction for this ECU is not implemented")
