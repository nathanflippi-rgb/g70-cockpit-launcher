#!/usr/bin/env python3
"""Draw the G70 Cockpit icon family as one consistent set.

All glyphs share the same canvas, padding, stroke weight, rounded caps,
white body color, and a single copper accent. No third brand colors.
"""
from __future__ import annotations

import math
from pathlib import Path

from PIL import Image, ImageDraw

# Draw large, then downsample so strokes stay smooth.
SRC = 256
OUT = 128
SW = 14          # body stroke at 256px (~7px at 128)
PAD = 46         # optical inset
WHITE = (248, 250, 252, 255)   # matches Ui.TEXT #F8FAFC
COPPER = (217, 138, 78, 255)   # Ui.COPPER #D98A4E
PLATE = (11, 13, 18, 255)      # dark plate for launcher / favicon only

ROOT = Path(__file__).resolve().parents[1]
DRAWABLE = ROOT / "res" / "drawable"
PKG = ROOT / "pkg"


def canvas():
    im = Image.new("RGBA", (SRC, SRC), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    return im, d


def down(im: Image.Image) -> Image.Image:
    return im.resize((OUT, OUT), Image.Resampling.LANCZOS)


def save(im: Image.Image, name: str, dest: Path = DRAWABLE):
    dest.mkdir(parents=True, exist_ok=True)
    down(im).save(dest / f"{name}.png")


def C(x, y):
    return (x, y)


def line(d, pts, fill=WHITE, w=SW):
    if len(pts) == 2:
        d.line(pts, fill=fill, width=w)
    else:
        d.line(pts, fill=fill, width=w, joint="curve")


def circle(d, c, r, outline=WHITE, fill=None, w=SW):
    x, y = c
    d.ellipse((x - r, y - r, x + r, y + r), outline=outline, fill=fill, width=w)


def arc(d, c, r, a0, a1, fill=WHITE, w=SW):
    x, y = c
    d.arc((x - r, y - r, x + r, y + r), a0, a1, fill=fill, width=w)


def rrect(d, box, rad, outline=WHITE, fill=None, w=SW):
    d.rounded_rectangle(box, radius=rad, outline=outline, fill=fill, width=w)


def dot(d, c, r, fill=COPPER):
    x, y = c
    d.ellipse((x - r, y - r, x + r, y + r), fill=fill)


def poly(d, pts, fill=None, outline=WHITE, w=SW):
    d.polygon(pts, fill=fill, outline=outline)
    if outline and w:
        # polygon outline is 1px; retrace with stroke for consistent weight
        closed = list(pts) + [pts[0]]
        d.line(closed, fill=outline, width=w, joint="curve")


def rot_paste(base, piece, angle, cx, cy):
    r = piece.rotate(angle, resample=Image.Resampling.BICUBIC, expand=True, fillcolor=(0, 0, 0, 0))
    base.alpha_composite(r, (int(cx - r.width / 2), int(cy - r.height / 2)))


# ---------------------------------------------------------------------------
# Glyphs
# ---------------------------------------------------------------------------

def ic_back():
    im, d = canvas()
    line(d, [(160, 70), (84, 128), (160, 186)])
    return im


def ic_home():
    im, d = canvas()
    line(d, [(128, 64), (58, 122), (58, 196), (198, 196), (198, 122), (128, 64)])
    # copper doorway
    rrect(d, (108, 140, 148, 196), 8, outline=COPPER, w=SW)
    return im


def ic_apps():
    im, d = canvas()
    gap, r = 52, 12
    cx, cy = 128, 128
    for i in range(3):
        for j in range(3):
            x = cx + (i - 1) * gap
            y = cy + (j - 1) * gap
            fill = COPPER if (i, j) == (0, 0) else WHITE
            dot(d, (x, y), r, fill=fill)
    return im


def ic_phone():
    im, d = canvas()
    rrect(d, (98, 50, 158, 206), 28, outline=WHITE, w=SW)
    dot(d, (128, 178), 8, fill=COPPER)
    return im


def ic_media():
    im, d = canvas()
    circle(d, (128, 128), 78, outline=WHITE, w=SW)
    # copper play triangle
    d.polygon([(118, 96), (118, 160), (174, 128)], fill=COPPER)
    return im


def ic_nemesis():
    im, d = canvas()
    circle(d, (128, 128), 82, outline=COPPER, w=SW)
    # three staggered white bars, tallest in copper
    bars = [(-36, 56, WHITE), (0, 78, WHITE), (36, 100, COPPER)]
    for dx, h, col in bars:
        x = 128 + dx
        y1 = 128 + 40
        rrect(d, (x - 10, y1 - h, x + 10, y1), 6, outline=col, fill=col, w=1)
    return im


def ic_navi():
    im, d = canvas()
    # north pointer: white body, copper leading half
    d.polygon([(128, 46), (196, 206), (128, 166), (60, 206)], fill=WHITE)
    d.polygon([(128, 46), (128, 166), (60, 206)], fill=(232, 236, 242, 255))
    d.polygon([(128, 46), (168, 130), (128, 118), (88, 130)], fill=COPPER)
    return im


def ic_bt():
    im, d = canvas()
    # Bluetooth rune, white; copper vertical spine
    line(d, [(128, 52), (128, 204)], fill=COPPER, w=SW)
    line(d, [(80, 88), (176, 168), (128, 204), (128, 52), (176, 88), (80, 168)], fill=WHITE, w=SW)
    return im


def ic_radio():
    im, d = canvas()
    rrect(d, (52, 86, 204, 188), 18, outline=WHITE, w=SW)
    line(d, [(86, 86), (110, 58)], fill=WHITE, w=SW)
    dot(d, (96, 137), 12, fill=COPPER)
    # speaker holes
    for x in (148, 176):
        circle(d, (x, 137), 8, outline=WHITE, w=8)
    return im


def ic_climate():
    im, d = canvas()
    # thermometer: white stem, copper bulb
    rrect(d, (112, 48, 144, 168), 16, outline=WHITE, w=SW)
    circle(d, (128, 186), 32, outline=WHITE, fill=None, w=SW)
    circle(d, (128, 186), 18, outline=COPPER, fill=COPPER, w=1)
    line(d, [(128, 80), (128, 170)], fill=COPPER, w=8)
    return im


def ic_settings():
    im, d = canvas()
    # ring + 8 rounded teeth (one consistent stroke) + copper hub
    circle(d, (128, 128), 58, outline=WHITE, w=SW)
    tooth = Image.new("RGBA", (SRC, SRC), (0, 0, 0, 0))
    td = ImageDraw.Draw(tooth)
    rrect(td, (118, 36, 138, 70), 6, outline=WHITE, fill=WHITE, w=1)
    for i in range(8):
        rot_paste(im, tooth, i * 45, 128, 128)
    circle(d, (128, 128), 22, outline=COPPER, fill=COPPER, w=1)
    return im


def ic_profile():
    im, d = canvas()
    # head + shoulders (arc centered below the head so it cannot read as an eye)
    circle(d, (128, 82), 32, outline=COPPER, w=SW)
    arc(d, (128, 208), 78, 180, 360, fill=WHITE, w=SW)
    return im


def ic_contacts():
    im, d = canvas()
    circle(d, (128, 82), 32, outline=WHITE, w=SW)
    arc(d, (128, 208), 78, 180, 360, fill=WHITE, w=SW)
    dot(d, (128, 82), 10, fill=COPPER)
    return im


def ic_weather():
    im, d = canvas()
    # copper sun
    circle(d, (168, 88), 22, outline=COPPER, fill=COPPER, w=1)
    for a in range(0, 360, 45):
        rad = math.radians(a)
        x0, y0 = 168 + math.cos(rad) * 34, 88 + math.sin(rad) * 34
        x1, y1 = 168 + math.cos(rad) * 48, 88 + math.sin(rad) * 48
        line(d, [(x0, y0), (x1, y1)], fill=COPPER, w=10)
    # white cloud
    circle(d, (92, 148), 28, outline=WHITE, w=SW)
    circle(d, (128, 138), 36, outline=WHITE, w=SW)
    circle(d, (164, 152), 24, outline=WHITE, w=SW)
    # cover inner seams with a fill body
    d.ellipse((68, 124, 116, 176), fill=(248, 250, 252, 255))
    d.ellipse((96, 106, 160, 174), fill=(248, 250, 252, 255))
    d.ellipse((144, 132, 188, 176), fill=(248, 250, 252, 255))
    d.rectangle((92, 148, 164, 176), fill=(248, 250, 252, 255))
    # redraw cloud outline on top of fill lower edge only — keep it simple
    return im


def ic_gauges():
    im, d = canvas()
    arc(d, (128, 148), 86, 200, 340, fill=WHITE, w=SW)
    # copper needle
    line(d, [(128, 148), (186, 86)], fill=COPPER, w=SW)
    dot(d, (128, 148), 12, fill=COPPER)
    return im


def ic_perf():
    im, d = canvas()
    # three rising bars, tallest copper
    rrect(d, (64, 140, 100, 200), 8, outline=WHITE, fill=WHITE, w=1)
    rrect(d, (110, 100, 146, 200), 8, outline=WHITE, fill=WHITE, w=1)
    rrect(d, (156, 60, 192, 200), 8, outline=COPPER, fill=COPPER, w=1)
    return im


def ic_ac():
    im, d = canvas()
    # six-arm snowflake, copper hub
    for a in range(0, 180, 30):
        rad = math.radians(a)
        x0 = 128 + math.cos(rad) * 78
        y0 = 128 + math.sin(rad) * 78
        x1 = 128 - math.cos(rad) * 78
        y1 = 128 - math.sin(rad) * 78
        line(d, [(x0, y0), (x1, y1)], fill=WHITE, w=SW)
    dot(d, (128, 128), 12, fill=COPPER)
    return im


def ic_auto():
    im, d = canvas()
    circle(d, (128, 128), 82, outline=WHITE, w=SW)
    # letter A in copper, geometric
    line(d, [(128, 78), (86, 178)], fill=COPPER, w=SW)
    line(d, [(128, 78), (170, 178)], fill=COPPER, w=SW)
    line(d, [(104, 140), (152, 140)], fill=COPPER, w=SW)
    return im


def ic_button():
    im, d = canvas()
    circle(d, (128, 128), 78, outline=WHITE, w=SW)
    dot(d, (128, 128), 22, fill=COPPER)
    return im


def ic_carplay():
    im, d = canvas()
    rrect(d, (96, 48, 160, 208), 28, outline=WHITE, w=SW)
    # copper projection mark
    line(d, [(188, 108), (214, 128), (188, 148)], fill=COPPER, w=SW)
    return im


def ic_aa():
    im, d = canvas()
    # projection screen, not a third-party mark
    rrect(d, (52, 72, 204, 168), 22, outline=WHITE, w=SW)
    line(d, [(108, 168), (88, 200)], fill=WHITE, w=SW)
    line(d, [(148, 168), (168, 200)], fill=WHITE, w=SW)
    line(d, [(80, 200), (176, 200)], fill=WHITE, w=SW)
    d.polygon([(116, 100), (116, 140), (156, 120)], fill=COPPER)
    return im


def ic_defrost():
    im, d = canvas()
    # windshield arc + copper heat strokes
    arc(d, (128, 200), 130, 210, 330, fill=WHITE, w=SW)
    line(d, [(70, 200), (186, 200)], fill=WHITE, w=SW)
    for x in (88, 128, 168):
        line(d, [(x, 92), (x, 148)], fill=COPPER, w=10)
    return im


def ic_display():
    im, d = canvas()
    rrect(d, (48, 64, 208, 168), 14, outline=WHITE, w=SW)
    line(d, [(128, 168), (128, 196)], fill=WHITE, w=SW)
    line(d, [(88, 196), (168, 196)], fill=WHITE, w=SW)
    # copper status pip
    dot(d, (72, 88), 7, fill=COPPER)
    return im


def ic_ev():
    im, d = canvas()
    d.polygon([(150, 48), (92, 140), (124, 140), (106, 208), (176, 116), (140, 116)], fill=COPPER)
    return im


def ic_fan():
    im, d = canvas()
    blade = Image.new("RGBA", (SRC, SRC), (0, 0, 0, 0))
    bd = ImageDraw.Draw(blade)
    # three propeller blades, same stroke as the rest of the set
    rrect(bd, (112, 40, 144, 126), 16, outline=WHITE, fill=None, w=SW)
    for i in range(3):
        rot_paste(im, blade, i * 120, 128, 128)
    d2 = ImageDraw.Draw(im)
    circle(d2, (128, 128), 20, outline=COPPER, fill=COPPER, w=1)
    return im


def ic_favicon():
    return crest()


def ic_launcher():
    return crest()


def crest():
    """Original sport crest: dark plate, copper ring, white double chevron."""
    im, d = canvas()
    rrect(d, (20, 20, 236, 236), 56, outline=COPPER, fill=PLATE, w=16)
    # double forward chevron
    def chevron(xoff, fill, w=18):
        line(d, [(86 + xoff, 80), (150 + xoff, 128), (86 + xoff, 176)], fill=fill, w=w)
    chevron(0, WHITE, 20)
    chevron(36, COPPER, 16)
    return im


def ic_general():
    im, d = canvas()
    rrect(d, (64, 64, 192, 192), 8, outline=WHITE, w=SW)
    line(d, [(128, 64), (128, 192)], fill=WHITE, w=SW)
    line(d, [(64, 128), (192, 128)], fill=WHITE, w=SW)
    # copper on one quadrant
    d.rectangle((132, 68, 188, 124), fill=COPPER)
    return im


def ic_layout():
    im, d = canvas()
    rrect(d, (48, 64, 208, 192), 10, outline=WHITE, w=SW)
    line(d, [(128, 64), (128, 192)], fill=WHITE, w=SW)
    rrect(d, (52, 68, 124, 188), 6, outline=COPPER, fill=COPPER, w=1)
    return im


def ic_link():
    im, d = canvas()
    # two chain loops, one copper
    # rotated ovals
    loop = Image.new("RGBA", (SRC, SRC), (0, 0, 0, 0))
    ld = ImageDraw.Draw(loop)
    ld.rounded_rectangle((78, 96, 178, 160), radius=32, outline=WHITE, width=SW)
    a = loop.rotate(40, resample=Image.Resampling.BICUBIC, expand=False)
    b = Image.new("RGBA", (SRC, SRC), (0, 0, 0, 0))
    bd = ImageDraw.Draw(b)
    bd.rounded_rectangle((78, 96, 178, 160), radius=32, outline=COPPER, width=SW)
    b = b.rotate(-40, resample=Image.Resampling.BICUBIC, expand=False)
    im.alpha_composite(a, (18, -8))
    im.alpha_composite(b, (-18, 8))
    return im


def ic_memo():
    im, d = canvas()
    # map pin
    circle(d, (128, 100), 36, outline=WHITE, w=SW)
    line(d, [(128, 136), (128, 208)], fill=WHITE, w=SW)
    dot(d, (128, 100), 12, fill=COPPER)
    return im


def ic_messages():
    im, d = canvas()
    rrect(d, (48, 60, 208, 176), 24, outline=WHITE, w=SW)
    line(d, [(96, 176), (72, 214), (128, 176)], fill=WHITE, w=SW)
    dot(d, (128, 118), 10, fill=COPPER)
    return im


def ic_seat():
    im, d = canvas()
    # side-view seat: reclined back + cushion + copper heat mark
    line(d, [(92, 56), (92, 168)], fill=WHITE, w=SW)
    arc(d, (92, 72), 20, 90, 270, fill=WHITE, w=SW)
    line(d, [(92, 168), (200, 168)], fill=WHITE, w=SW)
    line(d, [(200, 168), (200, 196)], fill=WHITE, w=SW)
    line(d, [(120, 136), (176, 136)], fill=COPPER, w=10)
    return im


def ic_services():
    im, d = canvas()
    # clean map pin: ring + two strokes to a point
    circle(d, (128, 96), 40, outline=WHITE, w=SW)
    line(d, [(98, 126), (128, 210)], fill=WHITE, w=SW)
    line(d, [(158, 126), (128, 210)], fill=WHITE, w=SW)
    dot(d, (128, 96), 12, fill=COPPER)
    return im


def ic_sound():
    im, d = canvas()
    d.polygon([(64, 100), (110, 100), (150, 64), (150, 192), (110, 156), (64, 156)], fill=None)
    line(d, [(64, 100), (110, 100), (150, 64), (150, 192), (110, 156), (64, 156), (64, 100)], fill=WHITE, w=SW)
    # copper wave
    arc(d, (150, 128), 36, 310, 50, fill=COPPER, w=SW)
    arc(d, (150, 128), 58, 310, 50, fill=WHITE, w=SW)
    return im


def ic_stock():
    im, d = canvas()
    rrect(d, (56, 96, 200, 200), 14, outline=WHITE, w=SW)
    rrect(d, (96, 64, 160, 110), 10, outline=WHITE, w=SW)
    line(d, [(56, 128), (200, 128)], fill=WHITE, w=SW)
    dot(d, (128, 160), 10, fill=COPPER)
    return im


def ic_sync():
    im, d = canvas()
    arc(d, (128, 128), 70, 40, 200, fill=WHITE, w=SW)
    arc(d, (128, 128), 70, 220, 20, fill=COPPER, w=SW)
    # arrow heads
    line(d, [(62, 86), (62, 54), (96, 64)], fill=WHITE, w=SW)
    line(d, [(194, 170), (194, 202), (160, 192)], fill=COPPER, w=SW)
    return im


def ic_usb():
    im, d = canvas()
    line(d, [(128, 52), (128, 200)], fill=WHITE, w=SW)
    line(d, [(128, 200), (92, 200), (92, 168)], fill=WHITE, w=SW)
    circle(d, (92, 152), 14, outline=WHITE, w=SW)
    line(d, [(128, 200), (164, 200), (164, 150)], fill=WHITE, w=SW)
    rrect(d, (150, 118, 178, 150), 4, outline=COPPER, fill=COPPER, w=1)
    rrect(d, (114, 40, 142, 70), 4, outline=WHITE, fill=WHITE, w=1)
    return im


def ic_vehicle():
    im, d = canvas()
    # simple coupe outline
    line(d, [(44, 148), (70, 148), (96, 100), (168, 100), (196, 148), (220, 148)], fill=WHITE, w=SW)
    line(d, [(44, 148), (44, 176), (220, 176), (220, 148)], fill=WHITE, w=SW)
    circle(d, (86, 176), 18, outline=WHITE, w=SW)
    circle(d, (178, 176), 18, outline=WHITE, w=SW)
    line(d, [(100, 118), (160, 118)], fill=COPPER, w=10)
    return im


def ic_voice():
    im, d = canvas()
    rrect(d, (108, 52, 148, 148), 20, outline=WHITE, w=SW)
    arc(d, (128, 140), 44, 10, 170, fill=WHITE, w=SW)
    line(d, [(128, 184), (128, 210)], fill=WHITE, w=SW)
    line(d, [(104, 210), (152, 210)], fill=WHITE, w=SW)
    # copper capsule fill
    rrect(d, (116, 68, 140, 132), 12, outline=COPPER, fill=COPPER, w=1)
    return im


def ic_fan_fix(im):
    return im


GLYPHS = {
    "ic_aa": ic_aa,
    "ic_ac": ic_ac,
    "ic_apps": ic_apps,
    "ic_auto": ic_auto,
    "ic_back": ic_back,
    "ic_bt": ic_bt,
    "ic_button": ic_button,
    "ic_carplay": ic_carplay,
    "ic_climate": ic_climate,
    "ic_contacts": ic_contacts,
    "ic_defrost": ic_defrost,
    "ic_display": ic_display,
    "ic_ev": ic_ev,
    "ic_fan": ic_fan,
    "ic_favicon": ic_favicon,
    "ic_gauges": ic_gauges,
    "ic_general": ic_general,
    "ic_home": ic_home,
    "ic_launcher": ic_launcher,
    "ic_layout": ic_layout,
    "ic_link": ic_link,
    "ic_media": ic_media,
    "ic_memo": ic_memo,
    "ic_messages": ic_messages,
    "ic_navi": ic_navi,
    "ic_nemesis": ic_nemesis,
    "ic_perf": ic_perf,
    "ic_phone": ic_phone,
    "ic_profile": ic_profile,
    "ic_radio": ic_radio,
    "ic_recents": None,  # filled below
    "ic_seat": ic_seat,
    "ic_services": ic_services,
    "ic_settings": ic_settings,
    "ic_sound": ic_sound,
    "ic_stock": ic_stock,
    "ic_sync": ic_sync,
    "ic_usb": ic_usb,
    "ic_vehicle": ic_vehicle,
    "ic_voice": ic_voice,
    "ic_weather": ic_weather,
}


def ic_recents():
    im, d = canvas()
    circle(d, (128, 128), 78, outline=WHITE, w=SW)
    line(d, [(128, 80), (128, 128), (168, 128)], fill=COPPER, w=SW)
    dot(d, (128, 128), 10, fill=COPPER)
    return im


GLYPHS["ic_recents"] = ic_recents


def main():
    for name, fn in GLYPHS.items():
        save(fn(), name)
    # store favicon is the same crest
    save(crest(), "favicon", PKG)
    print(f"wrote {len(GLYPHS)} icons + pkg/favicon.png")


if __name__ == "__main__":
    main()
