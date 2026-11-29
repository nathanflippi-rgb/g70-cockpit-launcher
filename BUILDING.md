# Building G70 Cockpit Launcher

Target: Android 4.4 / API 19, 1920×720 landscape, signed with **v1** (and v2) APK signatures.

## Signing

Passwords and the keystore path come from the environment. They are never stored in this repository.

```sh
export G70_COCKPIT_KEYSTORE=/path/to/g70-cockpit-launcher.jks
export G70_COCKPIT_KEY_ALIAS=g70cockpit
export G70_COCKPIT_STOREPASS='...'
export G70_COCKPIT_KEYPASS='...'
```

The keystore distinguished name used for release builds is:

```
CN=G70 Cockpit Launcher, O=Nathan Flippo
```

To create a new keystore (do this once, outside the repo):

```sh
keytool -genkeypair -keystore "$G70_COCKPIT_KEYSTORE" -alias "$G70_COCKPIT_KEY_ALIAS" \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -storepass "$G70_COCKPIT_STOREPASS" -keypass "$G70_COCKPIT_KEYPASS" \
  -dname "CN=G70 Cockpit Launcher, O=Nathan Flippo"
```

## Build

Requires an Android SDK `build-tools` with `aapt`, `d8`, `zipalign`, and `apksigner`, plus a JDK 8-capable `javac`, and the NEMESIS packager (`make_nemesis_package.py`).

```sh
./build.sh
```

Outputs (outside the source tree by default, or under `build-tmp/`):

- signed APK
- `nathan.g70-cockpit-launcher-1.0.zip` (NEMESIS store package; must pass `validate()`)
- USB installer zip (`NEMESIS.data` at the stick root, package under `packages/`)
