# G70 Cockpit Launcher

A standalone **HOME** launcher for the Genesis G70 Gen5W head unit (Android 4.4 / API 19, 1920×720). It is installed as its own NEMESIS package — the same kind of package as other tools in NEMESIS Manager — and does **not** depend on Gen5WLauncher or a theme pack.

Icons, wallpapers, the store favicon, and the cockpit look are original to this project (clean line icons with copper sport accents). They are not taken from any other launcher.

## What you get

- **Start** page: time-of-day greeting, clock, date, and swipeable cards (weather, connected phone, now playing, quick gauges, shortcuts).
- **Cockpit**, **Cabin & Body**, **Performance**, and **Custom** pages, including a 0–60 mph timer (HU speed, estimated) and a G-force estimate on Cockpit.
- A bottom dock on every home page:
  - **Phone** — stock Bluetooth phone app
  - **Media** — stock media-source / audio app
  - **All Apps** — the in-launcher app drawer (4×2 pages, plus other installed apps)
  - **NEMESIS** — NEMESIS Manager
- In-launcher hubs for Media, Phone, Navigation, Climate (live DATC, proven commands on explicit taps only), and Setup.
- **HU Gauges** opens `com.nathan.hugauges` when that app is installed.
- **Stock Launcher** in Setup (and a long-press on the home pages) returns to the factory home.
- Setup also includes G70-styled **Screen Layout** (themes including Auto day 7:00-19:00, accent colour, screen saver), **Button** mapping for the nav-bezel star, steering-wheel star, MODE, and up/down keys, **General** (software/system info and a Date & Time shortcut), and **Sound** (shortcut into the stock sound settings).

### Dock targets

| Button | Component | Notes |
|---|---|---|
| Phone | `com.hkmc.bluetooth/com.android.contacts.DialtactsActivity` | Stock Bluetooth phone / dialer |
| Media | `com.hkmc.av.app.mediagate/com.hkmc.av.app.mediagate.MediaGateActivity` | Stock media-source gate (radio, USB, BT audio, projection). Falls back to `com.hkmc.av.app.radiona/.RadioMainActivity` if Media Gate is missing. |
| All Apps | in-launcher drawer | Does not leave the app |
| NEMESIS | `com.nemesis.manager/com.nemesis.manager.MainActivity` | NEMESIS Manager |

## Install (NEMESIS or USB)

The package id is `nathan.g70-cockpit-launcher`.

**From a USB stick (Option 2 style):** unzip `G70-Cockpit-USB-1.0.zip` so `NEMESIS.data` is at the **root** of an exFAT/FAT32 stick and `packages/nathan.g70-cockpit-launcher-1.0.zip` sits next to it. Insert the stick and confirm the install in NEMESIS.

**From NEMESIS Manager:** install the store zip `nathan.g70-cockpit-launcher-1.0.zip` (once it is listed, or from the USB package tab).

The APK declares `HOME` + `DEFAULT`. This unit has no `pm set-home-activity` (API 19). After install, press **Home** and choose **G70 Cockpit**, then **Always**. The stock launcher stays installed.

## Uninstall

Uninstall the package from NEMESIS Manager. The pre-uninstall hook starts the stock home (`com.android.launcher3/.view.Launcher`) first, then `pm uninstall`s this app. Android drops the preferred HOME entry with the package, so the unit returns to the factory launcher. You can also use Setup → Stock Launcher, or long-press the home screen, before uninstalling.

An *update* of the same package id keeps the app in place and runs `pm install -r`, so your settings survive.

## License

[GPL-3.0](LICENSE). See [NOTICE](NOTICE) for third-party attributions. See [BUILDING.md](BUILDING.md) to build from source.

The Android application id is `com.nathan.g70home`.
