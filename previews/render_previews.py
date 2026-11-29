#!/usr/bin/env python3
"""1920x720 previews of G70 Home screens, matching the in-app layout."""
import os, subprocess
from pathlib import Path
from urllib.parse import quote

ROOT = Path("/workspace/g70-cockpit-launcher")
OUT = ROOT / "previews"
ASSETS = ROOT / "assets"
DRAW = ROOT / "res/drawable"
WALL = (ASSETS / "wall_nebula.png").as_uri()

def ic(name):
    p = DRAW / f"ic_{name}.png"
    return p.as_uri() if p.exists() else ""

CSS = f"""
* {{ box-sizing: border-box; }}
html, body {{
  margin: 0; padding: 0; width: 1920px; height: 720px; overflow: hidden;
  font-family: "Segoe UI", "Helvetica Neue", Arial, sans-serif;
  color: #F8FAFC; background: #07080C;
}}
.screen {{
  width: 1920px; height: 720px; position: relative; overflow: hidden;
  background: #07080C url('{WALL}') center / cover no-repeat;
}}
.screen::before {{
  content: ""; position: absolute; inset: 0; background: rgba(0,0,0,0.40);
}}
.screen > * {{ position: relative; z-index: 1; }}
.card {{
  background: rgba(10,12,16,0.88);
  border: 1.5px solid rgba(203,213,225,0.33);
  border-radius: 28px;
}}
.tile {{
  background: rgba(10,12,16,0.88);
  border: 1.5px solid rgba(203,213,225,0.33);
  border-radius: 22px;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
}}
.tile.active {{ border-color: #D98A4E; background: rgba(40,28,18,0.88); }}
.label {{ font-size: 22px; font-weight: 600; }}
.muted {{ color: #94A3B8; }}
.copper {{ color: #D98A4E; }}
.header-date {{ position: absolute; top: 28px; left: 36px; font-size: 24px; color: #94A3B8; }}
.header-title {{ position: absolute; top: 18px; left: 0; right: 0; text-align: center; font-size: 36px; font-weight: 700; }}
.header-right {{ position: absolute; top: 22px; right: 36px; display: flex; align-items: center; gap: 10px; font-size: 26px; font-weight: 600; }}
.header-right img {{ width: 36px; height: 36px; }}
.footer {{ position: absolute; left: 24px; bottom: 16px; display: flex; gap: 24px; align-items: center; }}
.footer img {{ width: 40px; height: 40px; }}
.dots {{ position: absolute; left: 0; right: 0; bottom: 78px; display: flex; justify-content: center; gap: 16px; }}
.dot {{ width: 8px; height: 8px; border-radius: 50%; background: rgba(255,255,255,0.4); }}
.dot.on {{ background: #D98A4E; width: 12px; height: 12px; }}
.apps-btn {{ position: absolute; left: 50%; bottom: 14px; transform: translateX(-50%); width: 44px; height: 44px; }}
.cell {{
  background: rgba(10,12,16,0.88);
  border: 1.5px solid rgba(203,213,225,0.33);
  border-radius: 22px;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
}}
.cell k {{ font-size: 18px; letter-spacing: 0.12em; color: #94A3B8; font-weight: 700; }}
.cell v {{ font-size: 56px; font-weight: 700; margin-top: 8px; }}
.cell s {{ font-size: 20px; color: #D98A4E; margin-top: 6px; }}
"""

def chrome_head():
    return f"<!doctype html><html><head><meta charset='utf-8'><style>{CSS}</style></head><body>"

def chrome_hdr(title=None, date_left=True):
    date = "Sunday, November 29"
    clock = '<div class="header-right"><img src="%s"><span style="color:#D98A4E;font-size:18px">BT</span><span>3:06 PM</span></div>' % ic("bt")
    parts = [clock]
    if title:
        parts.append(f'<div class="header-title">{title}</div>')
        parts.append(f'<div class="header-date">{date}</div>')
    else:
        parts.append(f'<div class="header-title muted" style="font-size:26px;font-weight:500">{date}</div>')
    return "".join(parts)

def footer():
    return f'<div class="footer"><img src="{ic("back")}"><img src="{ic("home")}"></div>'

def page_dots(active, n=5):
    dots = "".join(f'<div class="dot {"on" if i==active else ""}"></div>' for i in range(n))
    return f'<div class="dots">{dots}</div><img class="apps-btn" src="{ic("apps")}">'

# ---- screens ----

def dock():
    items = [("phone","Phone"),("media","Media"),("apps","All Apps"),("nemesis","NEMESIS")]
    cells = []
    slot = 1920/4
    for i,(icon,lab) in enumerate(items):
        cells.append(f'<div style="position:absolute;left:{i*slot}px;bottom:0;width:{slot}px;height:72px;display:flex;flex-direction:column;align-items:center;justify-content:center;background:rgba(7,8,12,0.80)"><img src="{ic(icon)}" style="width:36px;height:36px"><div class="muted" style="font-size:14px;margin-top:2px">{lab}</div></div>')
    return "".join(cells)

def start():
    cards = """
    <div style="position:absolute;left:820px;top:90px;right:48px;bottom:120px;border-radius:28px"
         class="card">
      <div style="height:100%;display:flex;flex-direction:column;align-items:center;justify-content:center;padding-bottom:30px">
        <img src="{wico}" style="width:96px;height:96px">
        <div style="font-size:72px;font-weight:700;margin-top:8px">50°F</div>
        <div style="font-size:32px;margin-top:8px">Clear</div>
        <div class="muted" style="font-size:24px;margin-top:8px">Winfield, AL</div>
      </div>
      <div style="position:absolute;left:0;right:0;bottom:20px;display:flex;justify-content:center;gap:14px">
        <div class="dot on"></div><div class="dot"></div><div class="dot"></div><div class="dot"></div><div class="dot"></div>
      </div>
    </div>
    """.format(wico=ic("weather"))
    return f"""
    {chrome_head()}<div class="screen">
      <div style="position:absolute;left:72px;top:168px;font-size:42px;font-weight:400">Good afternoon, Nathan</div>
      <div style="position:absolute;left:72px;top:248px;font-size:120px;font-weight:700;letter-spacing:-2px">3:06 PM</div>
      <div class="muted" style="position:absolute;left:72px;top:400px;font-size:34px">Sunday, November 29</div>
      {cards}
      {page_dots(0)}
      {dock()}
    </div></body></html>
    """

def grid_page(title, cells, active, tiles=None):
    # cells: list of (k,v,s) in 4x2
    html_cells = []
    xs = [48, 504, 960, 1416]
    for i, (k, v, s) in enumerate(cells[:4]):
        html_cells.append(f'<div class="cell" style="position:absolute;left:{xs[i]}px;top:90px;width:432px;height:250px"><k>{k}</k><v>{v}</v><s>{s}</s></div>')
    second = cells[4:8] if len(cells) > 4 else tiles
    top2 = 360 if not tiles else 370
    h2 = 230 if not tiles else 210
    if second and not tiles:
        for i, (k, v, s) in enumerate(second):
            html_cells.append(f'<div class="cell" style="position:absolute;left:{xs[i]}px;top:{top2}px;width:432px;height:{h2}px"><k>{k}</k><v>{v}</v><s>{s}</s></div>')
    if tiles:
        for i, (icon, lab) in enumerate(tiles):
            html_cells.append(
                f'<div class="tile" style="position:absolute;left:{xs[i]}px;top:{top2}px;width:432px;height:{h2}px">'
                f'<img src="{ic(icon)}" style="width:72px;height:72px"><div class="label" style="margin-top:12px">{lab}</div></div>'
            )
    return f"""
    {chrome_head()}<div class="screen">
      <div style="position:absolute;left:56px;top:24px;font-size:36px;font-weight:700">{title}</div>
      <div class="muted" style="position:absolute;right:56px;top:32px;font-size:24px">Sun, Nov 29 &nbsp; 3:06 PM</div>
      {''.join(html_cells)}
      {page_dots(active)}
    </div></body></html>
    """

def cockpit():
    xs = [48, 504, 960, 1416]
    cells = []
    for i, (k, v, s) in enumerate([("SPEED","0","mph"),("GEAR","P","COMFORT"),("THROTTLE","0%",""),("BRAKE","0%","")]):
        sub = f'<s>{s}</s>' if s else ""
        cells.append(f'<div class="cell" style="position:absolute;left:{xs[i]}px;top:80px;width:432px;height:168px"><k>{k}</k><v style="font-size:52px">{v}</v>{sub}</div>')
    slim = []
    for i,(k,v) in enumerate([("12V","12.6 V"),("ODO","—"),("OUT","50°F"),("STEER","0°")]):
        slim.append(f'<div style="display:flex;justify-content:space-between;align-items:center;padding:0 24px;width:25%"><span class="muted" style="font-size:16px;font-weight:700;letter-spacing:0.08em">{k}</span><span style="font-size:20px;font-weight:600">{v}</span></div>')
    # G-ball SVG
    gball = """
      <svg width="168" height="168" viewBox="0 0 168 168" style="display:block">
        <circle cx="84" cy="84" r="80" fill="none" stroke="rgba(203,213,225,0.28)" stroke-width="2"/>
        <circle cx="84" cy="84" r="40" fill="none" stroke="rgba(203,213,225,0.20)" stroke-width="2"/>
        <line x1="4" y1="84" x2="164" y2="84" stroke="rgba(203,213,225,0.20)" stroke-width="2"/>
        <line x1="84" y1="4" x2="84" y2="164" stroke="rgba(203,213,225,0.20)" stroke-width="2"/>
        <circle cx="84" cy="84" r="4" fill="rgba(255,255,255,0.4)"/>
        <circle cx="84" cy="84" r="10" fill="#D98A4E"/>
      </svg>
    """
    return f"""
    {chrome_head()}<div class="screen">
      <div style="position:absolute;left:56px;top:24px;font-size:36px;font-weight:700">Cockpit</div>
      <div class="muted" style="position:absolute;right:56px;top:32px;font-size:24px">Sun, Nov 29 &nbsp; 3:06 PM</div>
      {''.join(cells)}
      <div class="card" style="position:absolute;left:48px;top:260px;right:48px;height:48px;border-radius:14px;display:flex;align-items:center;">
        {''.join(slim)}
      </div>
      <div class="card" style="position:absolute;left:48px;top:324px;width:924px;height:294px;padding:22px 24px 16px">
        <div class="muted" style="text-align:center;letter-spacing:0.12em;font-weight:700;font-size:18px">0–60</div>
        <div style="text-align:center;font-size:64px;font-weight:700;margin-top:12px">0.00</div>
        <div class="muted" style="text-align:center;font-size:18px;margin-top:2px">ARMED  ·  s</div>
        <div style="display:flex;justify-content:center;gap:80px;margin-top:22px;font-size:20px">
          <span>Last  — s</span>
          <span class="copper">Best  — s</span>
        </div>
        <div class="muted" style="text-align:center;font-size:18px;margin-top:14px">60–130  — s    Best  — s</div>
        <div class="muted" style="position:absolute;left:24px;bottom:18px;font-size:16px">HU speed, est.</div>
        <div class="tile" style="position:absolute;right:16px;bottom:12px;width:124px;height:40px;border-radius:12px;font-size:16px">Reset</div>
      </div>
      <div class="card" style="position:absolute;left:996px;top:324px;right:48px;height:294px">
        <div class="muted" style="text-align:center;letter-spacing:0.12em;font-weight:700;font-size:18px;margin-top:22px">G-FORCE EST</div>
        <div style="display:flex;align-items:center;justify-content:center;gap:48px;margin-top:8px">
          {gball}
          <div style="width:200px">
            <div style="display:flex;justify-content:space-between;margin:8px 0"><span class="muted" style="font-size:16px;font-weight:700">ACC</span><span style="font-size:24px">+0.00</span></div>
            <div style="display:flex;justify-content:space-between;margin:8px 0"><span class="muted" style="font-size:16px;font-weight:700">BRK</span><span style="font-size:24px">0.00</span></div>
            <div style="display:flex;justify-content:space-between;margin:8px 0"><span class="muted" style="font-size:16px;font-weight:700">LAT</span><span style="font-size:24px">0.00</span></div>
          </div>
        </div>
        <div class="muted" style="position:absolute;left:24px;bottom:18px;font-size:16px">EST · speed &amp; steering</div>
        <div class="tile" style="position:absolute;right:16px;bottom:12px;width:124px;height:40px;border-radius:12px;font-size:16px">Reset</div>
      </div>
      {page_dots(1)}
      {dock()}
    </div></body></html>
    """

def cabin():
    return grid_page("Cabin & Body", [
        ("DRIVER TEMP", "71°", "AUTO"),
        ("PASSENGER", "71°", "SYNC"),
        ("FAN", "3", "A/C"),
        ("CLIMATE", "ON", ""),
    ], 2, tiles=[("climate","Climate"),("seat","Seats"),("vehicle","Vehicle"),("settings","Setup")])

def perf():
    return f"""
    {chrome_head()}<div class="screen">
      <div style="position:absolute;left:56px;top:24px;font-size:36px;font-weight:700">Performance</div>
      <div class="copper" style="position:absolute;right:56px;top:32px;font-size:24px;font-weight:700">SPORT</div>
      <div class="tile" style="position:absolute;left:48px;top:90px;width:584px;height:250px">
        <div class="muted" style="letter-spacing:0.12em;font-weight:700;font-size:18px">LAUNCH READY</div>
        <div class="copper" style="font-size:52px;font-weight:700;margin-top:12px">READY</div>
        <div class="muted" style="font-size:20px;margin-top:8px">READY — confirm TCS is off</div>
        <div class="muted" style="font-size:16px;margin-top:16px">No Activate — G70 LC is brake + throttle in Sport</div>
      </div>
      <div class="card" style="position:absolute;left:656px;top:90px;width:584px;height:250px;display:flex;flex-direction:column;align-items:center;padding-top:36px">
        <div class="muted" style="letter-spacing:0.12em;font-weight:700;font-size:18px">LAP TIMER</div>
        <div style="font-size:56px;font-weight:700;margin-top:10px">0:00:00</div>
        <div style="display:flex;gap:16px;margin-top:18px">
          {"".join(f'<div class="tile" style="width:120px;height:54px;border-radius:12px;font-size:18px">{s}</div>' for s in ("Start","Lap","Stop","Reset"))}
        </div>
      </div>
      <div class="card" style="position:absolute;left:1264px;top:90px;width:608px;height:250px;display:flex;flex-direction:column;align-items:center;justify-content:center">
        <div class="muted" style="letter-spacing:0.12em;font-weight:700;font-size:18px">G-FORCE EST</div>
        <div style="font-size:40px;font-weight:700;margin-top:16px">+0.00 / +0.00 g</div>
        <div class="muted" style="font-size:16px;margin-top:16px">Estimated from speed &amp; steering</div>
      </div>
      {"".join(f'''<div class="card" style="position:absolute;left:{x}px;top:364px;width:456px;height:256px;display:flex;flex-direction:column;align-items:center;justify-content:center">
        <div class="muted" style="letter-spacing:0.12em;font-weight:700;font-size:18px">{k}</div>
        <div class="muted" style="font-size:28px;font-weight:700;margin-top:12px">UNAVAILABLE</div>
        <div class="muted" style="font-size:16px;margin-top:10px;opacity:0.7">Not on this HU bus</div>
      </div>''' for x,k in ((48,"OIL TEMP"),(528,"COOLANT"),(1008,"RPM")))}
      <div class="tile" style="position:absolute;left:1488px;top:364px;width:384px;height:256px">
        <img src="{ic("gauges")}" style="width:72px;height:72px">
        <div class="label" style="margin-top:12px">HU Gauges</div>
      </div>
      {page_dots(3)}
      {dock()}
    </div></body></html>
    """

def custom():
    tiles = [("gauges","HU Gauges"),("vehicle","Vehicle Settings"),("media","Media"),("climate","Climate"),
             ("phone","Phone"),("navi","Navigation"),("settings","Setup"),("stock","Stock Home")]
    pad, gap, tw, th, y0 = 36, 24, (1920-72-72)/4, 230, 110
    items = []
    for i,(icon,lab) in enumerate(tiles):
        col, row = i%4, i//4
        l = pad + col*(tw+gap); t = y0 + row*(th+gap)
        items.append(f'<div class="tile" style="position:absolute;left:{l}px;top:{t}px;width:{tw}px;height:{th}px"><img src="{ic(icon)}" style="width:72px;height:72px"><div class="label" style="margin-top:14px">{lab}</div></div>')
    return f"""
    {chrome_head()}<div class="screen">
      <div style="position:absolute;left:56px;top:24px;font-size:36px;font-weight:700">Custom</div>
      <div class="muted" style="position:absolute;right:56px;top:32px;font-size:24px">Shortcuts</div>
      {''.join(items)}
      {page_dots(4)}
      {dock()}
    </div></body></html>
    """

def drawer():
    tiles = [("media","Media"),("radio","Radio"),("navi","Navigation"),("phone","Phone"),
             ("climate","Climate"),("settings","Settings"),("profile","Profile"),("weather","Weather")]
    items = []
    padX, padY, gapX, gapY = 80, 100, 36, 28
    tw = (1920 - 160 - 108)/4
    th = (720 - 100 - 90 - 28)/2
    for i,(icon,lab) in enumerate(tiles):
        col, row = i%4, i//4
        l = padX + col*(tw+gapX); t = padY + row*(th+gapY)
        items.append(f'<div class="tile" style="position:absolute;left:{l}px;top:{t}px;width:{tw}px;height:{th}px;border-radius:24px"><img src="{ic(icon)}" style="width:80px;height:80px"><div class="label" style="margin-top:16px">{lab}</div></div>')
    return f"""
    {chrome_head()}<div class="screen">
      <div style="position:absolute;inset:0;background:rgba(7,8,12,0.80)"></div>
      <div style="position:absolute;left:56px;top:24px;font-size:36px;font-weight:700">Apps</div>
      <div style="position:absolute;right:44px;top:18px;font-size:36px">✕</div>
      {''.join(items)}
      <div style="position:absolute;left:0;right:0;bottom:28px;display:flex;justify-content:center;gap:14px">
        <div class="dot on"></div><div class="dot"></div><div class="dot"></div>
      </div>
    </div></body></html>
    """

def media():
    rows = [("radio","Radio"),("usb","USB Music"),("bt","Bluetooth Audio"),("carplay","Apple CarPlay"),("aa","Android Auto")]
    tiles = []
    t, b, tl, tw = 100, 610, 940, 932
    th = (b-t-64)/5
    for i,(icon,lab) in enumerate(rows):
        tt = t + i*(th+16)
        tiles.append(f'<div class="tile" style="position:absolute;left:{tl}px;top:{tt}px;width:{tw}px;height:{th}px;flex-direction:row;justify-content:flex-start;padding-left:28px;border-radius:22px"><img src="{ic(icon)}" style="width:48px;height:48px;margin-right:24px"><div style="font-size:28px;font-weight:600">{lab}</div></div>')
    return f"""
    {chrome_head()}<div class="screen">
      {chrome_hdr("Media")}
      <div class="card" style="position:absolute;left:48px;top:100px;width:852px;height:510px;display:flex;flex-direction:column;align-items:center;justify-content:center">
        <img src="{ic("media")}" style="width:120px;height:120px">
        <div style="font-size:36px;font-weight:700;margin-top:28px">Nothing playing</div>
        <div class="muted" style="font-size:18px;margin-top:40px">Now-playing metadata is unavailable on API 19</div>
      </div>
      {''.join(tiles)}
      {footer()}
    </div></body></html>
    """

def climate():
    def zone(x, name, val):
        return f'''
        <div style="position:absolute;left:{x}px;top:200px;width:280px;height:360px;text-align:center">
          <div class="muted" style="letter-spacing:0.12em;font-weight:700;font-size:20px">{name}</div>
          <div style="width:0;height:0;border-left:28px solid transparent;border-right:28px solid transparent;border-bottom:36px solid #D98A4E;margin:16px auto 0"></div>
          <div style="font-size:84px;font-weight:700;margin:24px 0">{val}</div>
          <div style="width:0;height:0;border-left:28px solid transparent;border-right:28px solid transparent;border-top:36px solid #94A3B8;margin:0 auto"></div>
        </div>'''
    bar = []
    labs = [("", "back"), ("AUTO","auto"), ("OFF","fan"), ("MODE","seat"), ("DEFROST","defrost"), ("A/C","ac"), ("SYNC","sync")]
    active = {1, 5, 6}
    gap, n, bw, bx, by = 16, 7, (1920-48-16*6)/7, 24, 628
    for i,(lab,icon) in enumerate(labs):
        l = bx + i*(bw+gap)
        cls = "tile active" if i in active else "tile"
        inner = f'<img src="{ic(icon)}" style="width:28px;height:28px;margin-right:8px"><span style="font-size:18px;font-weight:700{"color:#D98A4E" if i in active else ""}">{lab}</span>' if lab else f'<img src="{ic("back")}" style="width:36px;height:36px">'
        # fix style typo
        color = "color:#D98A4E;" if i in active else ""
        if lab:
            inner = f'<img src="{ic(icon)}" style="width:28px;height:28px;margin-right:8px"><span style="font-size:18px;font-weight:700;{color}">{lab}</span>'
        bar.append(f'<div class="{cls}" style="position:absolute;left:{l}px;top:{by}px;width:{bw}px;height:70px;border-radius:16px;flex-direction:row">{inner}</div>')
    return f"""
    {chrome_head()}<div class="screen">
      <img src="{ic("home")}" style="position:absolute;left:28px;top:18px;width:40px;height:40px">
      {chrome_hdr(None)}
      <div class="card" style="position:absolute;left:790px;top:78px;width:340px;height:64px;border-radius:32px;display:flex;align-items:center;justify-content:space-around;padding:0 16px">
        <img src="{ic("fan")}" style="width:36px;height:36px">
        <span style="font-size:32px;font-weight:700">−</span>
        <span style="font-size:32px;font-weight:700">3</span>
        <span style="font-size:32px;font-weight:700">+</span>
      </div>
      {zone(80,"DRIVER","71")}
      {zone(1580-80,"PASSENGER","71")}
      <div style="position:absolute;left:50%;top:300px;transform:translateX(-50%);text-align:center">
        <img src="{ic("seat")}" style="width:180px;height:180px">
        <div class="muted" style="font-size:22px;margin-top:8px">Face</div>
      </div>
      <div class="tile" style="position:absolute;left:20px;top:220px;width:50px;height:140px"><div class="muted" style="font-size:12px">HEAT</div><img src="{ic("seat")}" style="width:32px;height:32px;margin-top:8px"></div>
      <div class="tile" style="position:absolute;left:20px;top:378px;width:50px;height:140px"><div class="muted" style="font-size:12px">VENT</div><img src="{ic("fan")}" style="width:32px;height:32px;margin-top:8px"></div>
      <div class="tile" style="position:absolute;left:1850px;top:220px;width:50px;height:140px"><div class="muted" style="font-size:12px">HEAT</div><img src="{ic("seat")}" style="width:32px;height:32px;margin-top:8px"></div>
      <div class="tile" style="position:absolute;left:1850px;top:378px;width:50px;height:140px"><div class="muted" style="font-size:12px">VENT</div><img src="{ic("fan")}" style="width:32px;height:32px;margin-top:8px"></div>
      {''.join(bar)}
    </div></body></html>
    """

def setup():
    tiles = [
        ("vehicle","Vehicle"),("navi","Navigation"),("sound","Sound"),("link","Device Connections"),
        ("profile","User Profile"),("voice","Voice Recognition"),("layout","Screen Layout"),("display","Display"),
        ("button","Button"),("services","Connected Services"),("general","General"),("stock","Stock Launcher"),
        ("settings","Launcher Settings"),
    ]
    cols = 5
    padX, padTop, gapX, gapY, tw, th = 48, 100, 22, 20, None, 150
    tw = (1920 - 96 - gapX*4)/5
    items = []
    for i,(icon,lab) in enumerate(tiles):
        col, row = i%cols, i//cols
        rowCount = min(cols, len(tiles)-row*cols)
        rowLeft = padX
        if rowCount < cols:
            rowLeft = (1920 - (rowCount*tw + (rowCount-1)*gapX))/2
        l = rowLeft + col*(tw+gapX)
        stagger = 18 if col%2==1 else 0
        t = padTop + row*(th+gapY) + stagger
        items.append(
            f'<div class="tile" style="position:absolute;left:{l}px;top:{t}px;width:{tw}px;height:{th}px;border-radius:22px">'
            f'<img src="{ic(icon)}" style="width:52px;height:52px"><div class="label" style="margin-top:10px;font-size:18px;text-align:center;padding:0 8px">{lab}</div></div>'
        )
    return f"""
    {chrome_head()}<div class="screen">
      {chrome_hdr("Setup")}
      {''.join(items)}
      {footer()}
    </div></body></html>
    """

SCREENS = {
    "start.png": start,
    "cockpit.png": cockpit,
    "cabin.png": cabin,
    "performance.png": perf,
    "custom.png": custom,
    "drawer.png": drawer,
    "media.png": media,
    "climate.png": climate,
    "setup.png": setup,
}

def screenshot(html_path, png_path):
    env = os.environ.copy()
    env["HOME"] = "/tmp/chrome-home-g70home"
    os.makedirs(env["HOME"], exist_ok=True)
    r = subprocess.run([
        "google-chrome",
        "--headless=new",
        "--disable-gpu",
        "--hide-scrollbars",
        "--no-sandbox",
        "--force-device-scale-factor=1",
        "--window-size=1920,720",
        f"--screenshot={png_path}",
        f"file://{html_path}",
    ], env=env, capture_output=True)
    if r.returncode != 0:
        raise SystemExit(f"chrome failed rc={r.returncode}\n{r.stderr.decode()[-2000:]}")

def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, fn in SCREENS.items():
        hp = OUT / ("_" + name.replace(".png", ".html"))
        hp.write_text(fn(), encoding="utf-8")
        png = OUT / name
        screenshot(str(hp), str(png))
        print("wrote", png, png.stat().st_size)
    print("done")

if __name__ == "__main__":
    main()
