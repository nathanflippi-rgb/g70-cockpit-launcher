"""Checksum scheme for the SIMULATOR profile: the last 4 bytes of the 'cal'
region hold a big-endian CRC32 of the rest of that region."""

import zlib


def _cal(profile):
    return next(r for r in profile.regions if r.name == "cal")


def verify(image: bytes, profile):
    r = _cal(profile)
    body = image[r.file_offset:r.file_offset + r.size - 4]
    stored = image[r.file_offset + r.size - 4:r.file_offset + r.size]
    if zlib.crc32(body).to_bytes(4, "big") != stored:
        yield f"cal CRC32 mismatch (stored {stored.hex()})"


def fix(image: bytearray, profile):
    r = _cal(profile)
    end = r.file_offset + r.size
    crc = zlib.crc32(image[r.file_offset:end - 4]).to_bytes(4, "big")
    if image[end - 4:end] != crc:
        image[end - 4:end] = crc
        yield f"cal CRC32 updated to {crc.hex()}"
