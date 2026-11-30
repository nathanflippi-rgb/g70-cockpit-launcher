import zlib
from pathlib import Path

import pytest

from flasher import ops
from flasher.profile import load_profile
from flasher.sim import SimEcu, SimTransport
from flasher.uds import NegativeResponse, UdsClient, UdsTimeout, format_dtc

ROOT = Path(__file__).resolve().parents[1]
SIM_PROFILE = ROOT / "profiles" / "sim.json"


@pytest.fixture
def rig():
    ecu = SimEcu()
    client = UdsClient(SimTransport(ecu))
    return ecu, client, load_profile(SIM_PROFILE)


def test_info_and_dtcs(rig):
    ecu, c, _ = rig
    info = ops.ecu_info(c)
    assert info["VIN"] == "SIMVIN00000000000"
    codes = ops.read_dtcs(c)
    assert codes[0][0] == "P0300-00"
    ops.clear_dtcs(c)  # exercises 0x78 responsePending
    assert ops.read_dtcs(c) == []


def test_format_dtc():
    assert format_dtc(0xC12100) == "U0121-00"
    assert format_dtc(0x420113) == "C0201-13"


def test_read_matches_memory(rig, tmp_path):
    ecu, c, p = rig
    out = tmp_path / "backup.bin"
    img = ops.read_flash(c, p, out)
    assert img == bytes(ecu.mem)
    assert out.read_bytes() == img
    assert (tmp_path / "backup.bin.sha256").exists()


def test_upload_read_method(rig, tmp_path):
    ecu, c, p = rig
    p.read_method = "upload"
    assert ops.read_flash(c, p, tmp_path / "b.bin") == bytes(ecu.mem)


def _modified_image(ecu, p, tmp_path):
    img = bytearray(ecu.mem)
    cal = next(r for r in p.regions if r.name == "cal")
    img[cal.file_offset + 0x100:cal.file_offset + 0x104] = b"\x12\x34\x56\x78"
    path = tmp_path / "mod.bin"
    path.write_bytes(img)
    return path


def test_bad_checksum_refused_then_fixed(rig, tmp_path):
    ecu, c, p = rig
    path = _modified_image(ecu, p, tmp_path)
    with pytest.raises(ops.SafetyError, match="CRC32"):
        ops.prepare_image(p, path, fix_checksums=False, allow_no_checksum_plugin=False)
    img = ops.prepare_image(p, path, fix_checksums=True, allow_no_checksum_plugin=False)
    ops.write_flash(c, p, img)
    assert bytes(ecu.mem) == img
    assert ecu.session == 0x01  # reset after programming


def test_boot_region_not_written(rig, tmp_path):
    ecu, c, p = rig
    boot_before = bytes(ecu.mem[:0x8000])
    img = ops.prepare_image(p, _modified_image(ecu, p, tmp_path), True, False)
    img = b"\x00" * 0x8000 + img[0x8000:]
    ops.write_flash(c, p, img)
    assert bytes(ecu.mem[:0x8000]) == boot_before


def test_low_voltage_refused(rig, tmp_path):
    ecu, c, p = rig
    ecu.vbatt = 11.8
    img = ops.prepare_image(p, _modified_image(ecu, p, tmp_path), True, False)
    original = bytes(ecu.mem)
    with pytest.raises(ops.SafetyError, match="voltage"):
        ops.write_flash(c, p, img)
    assert bytes(ecu.mem) == original


def test_interrupted_write_then_recover(rig, tmp_path):
    ecu, c, p = rig
    img = ops.prepare_image(p, _modified_image(ecu, p, tmp_path), True, False)
    ecu.fail_at_block = 20
    with pytest.raises(UdsTimeout):
        ops.write_flash(c, p, img)
    assert bytes(ecu.mem) != img  # partially written
    ops.write_flash(c, p, img, recover=True)
    assert bytes(ecu.mem) == img


def test_missing_checksum_plugin_refused(rig, tmp_path):
    ecu, c, p = rig
    p.checksum_plugin = None
    with pytest.raises(ops.SafetyError, match="no checksum plugin"):
        ops.prepare_image(p, _modified_image(ecu, p, tmp_path), False, False)


def test_wrong_key_rejected(rig):
    ecu, c, p = rig
    c.session(0x02)
    with pytest.raises(NegativeResponse) as e:
        c.security_access(0x01, lambda seed, lvl: b"\x00\x00\x00\x00")
    assert e.value.nrc == 0x35


def test_template_profile_refuses_write(tmp_path):
    p = load_profile(ROOT / "profiles" / "template_ecu.json")
    f = tmp_path / "x.bin"
    f.write_bytes(b"\xff" * 16)
    with pytest.raises(ops.SafetyError, match="incomplete"):
        ops.prepare_image(p, f, False, False)
    c = UdsClient(SimTransport(SimEcu()))
    with pytest.raises(ops.SafetyError, match="no writable regions"):
        ops.write_flash(c, p, b"")


def test_check_memory_crc_detects_corruption(rig, tmp_path):
    ecu, c, p = rig
    img = ops.prepare_image(p, _modified_image(ecu, p, tmp_path), True, False)
    orig = ecu._s36

    def corrupt(req):
        r = orig(req)
        if ecu.active == "dl" and req[1] == 3:
            ecu.mem[ecu._off(ecu.dl["addr"], 1)] ^= 0xFF
        return r

    ecu._s36 = corrupt
    from flasher.uds import UdsError
    with pytest.raises(UdsError, match="memory check"):
        ops.write_flash(c, p, img)
