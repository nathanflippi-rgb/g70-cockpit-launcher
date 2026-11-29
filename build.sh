#!/bin/bash
# Builds the G70 Cockpit APK (API 19) + NEMESIS store zip + USB installer.
# Signing material is read from the environment. Never commit a keystore.
set -euo pipefail
cd "$(dirname "$0")"

if [ -z "${G70_COCKPIT_KEYSTORE:-}" ] && [ -f /workspace/secrets/g70-cockpit-launcher.env ]; then
  # Optional machine-local env file, outside this repository.
  # shellcheck disable=SC1091
  . /workspace/secrets/g70-cockpit-launcher.env
fi

: "${G70_COCKPIT_KEYSTORE:?Set G70_COCKPIT_KEYSTORE to the release keystore path}"
: "${G70_COCKPIT_STOREPASS:?Set G70_COCKPIT_STOREPASS}"
: "${G70_COCKPIT_KEYPASS:?Set G70_COCKPIT_KEYPASS}"
G70_COCKPIT_KEY_ALIAS="${G70_COCKPIT_KEY_ALIAS:-g70cockpit}"
if [ ! -f "$G70_COCKPIT_KEYSTORE" ]; then
  echo "missing keystore: $G70_COCKPIT_KEYSTORE" >&2
  exit 1
fi

export JAVA_HOME="${JAVA_HOME:-/workspace/sdk-tools/jdk}"
export PATH="$JAVA_HOME/bin:$PATH"
BT="${ANDROID_BUILD_TOOLS:-/workspace/android-sdk/build-tools/34.0.0}"
AJ="${ANDROID_JAR:-/workspace/android-sdk/platforms/android-34/android.jar}"
OUT="${G70_COCKPIT_OUT:-/workspace/g70-cockpit-launcher-out}"
NEM="${NEMESIS_PACKAGER:-/workspace/hmg_nemesis/NEMESIS Source/tools/make_nemesis_package.py}"
# Prefer a packager that understands favicon= (descriptor 1.2)
if [ -f /tmp/make_nemesis_upstream.py ]; then
  NEM=/tmp/make_nemesis_upstream.py
fi
VER=$(sed -n 's/.*versionName="\([^"]*\)".*/\1/p' AndroidManifest.xml | head -1)
PKG_ID=nathan.g70-cockpit-launcher

rm -rf build-tmp && mkdir -p build-tmp/classes build-tmp/gen "$OUT"
"$BT/aapt" package -f -M AndroidManifest.xml -S res -A assets -I "$AJ" \
  -F build-tmp/res.apk -J build-tmp/gen --custom-package com.nathan.g70home \
  --min-sdk-version 19 --target-sdk-version 19
javac -source 8 -target 8 -Xlint:-options -bootclasspath "$AJ" \
  -d build-tmp/classes build-tmp/gen/R.java $(find src -name '*.java')
"$BT/d8" --min-api 19 --release --lib "$AJ" --output build-tmp \
  $(find build-tmp/classes -name '*.class')
cp build-tmp/res.apk build-tmp/unsigned.apk
python3 -c "import zipfile;z=zipfile.ZipFile('build-tmp/unsigned.apk','a',zipfile.ZIP_DEFLATED);z.write('build-tmp/classes.dex','classes.dex');z.close()"
"$BT/zipalign" -f 4 build-tmp/unsigned.apk build-tmp/aligned.apk
"$BT/apksigner" sign \
  --ks "$G70_COCKPIT_KEYSTORE" \
  --ks-pass "pass:$G70_COCKPIT_STOREPASS" \
  --ks-key-alias "$G70_COCKPIT_KEY_ALIAS" \
  --key-pass "pass:$G70_COCKPIT_KEYPASS" \
  --min-sdk-version 19 \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --out build-tmp/G70Cockpit.apk build-tmp/aligned.apk

mkdir -p pkg/files
cp build-tmp/G70Cockpit.apk "pkg/files/g70-cockpit-launcher.apk"
cp res/drawable/ic_favicon.png pkg/favicon.png
chmod 755 pkg/scripts/*.sh pkg/bin/*.sh

python3 "$NEM" pkg -o "$OUT/${PKG_ID}-${VER}.zip"
cp build-tmp/G70Cockpit.apk "$OUT/G70Cockpit-${VER}.apk"

rm -rf build-tmp/usb && mkdir -p build-tmp/usb/packages
cp "$OUT/${PKG_ID}-${VER}.zip" build-tmp/usb/packages/
cp usb/NEMESIS.data build-tmp/usb/NEMESIS.data
rm -f "$OUT/G70-Cockpit-USB-${VER}.zip"
python3 -c "import shutil,sys;shutil.make_archive(sys.argv[1],'zip','build-tmp/usb')" \
  "$OUT/G70-Cockpit-USB-${VER}"
# Keep APK out of the source tree after packaging
rm -f pkg/files/g70-cockpit-launcher.apk
ls -l "$OUT"
