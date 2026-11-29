#!/system/bin/sh
# Shared by the G70 Cockpit NEMESIS hooks. KitKat toolbox: prefer builtins.
export PATH=/data/nemesis/bin:/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
umask 022

ID=nathan.g70-cockpit-launcher
PKG=com.nathan.g70home
APK=files/g70-cockpit-launcher.apk
TMP_APK=/data/local/tmp/g70-cockpit-launcher.apk
STOCK_HOME=com.android.launcher3/com.android.launcher3.view.Launcher
OUR_HOME=com.nathan.g70home/.MainActivity

log() { echo "G70 Cockpit: $1"; }

toast() {
    [ "$(getprop sys.boot_completed)" = 1 ] || return 0
    am broadcast -a com.hkmc.intent.action.TOAST -e com.hkmc.intent.extra.TOAST_MESSAGE "$1" \
        --ez com.hkmc.intent.extra.TOAST_POPUPSHOWING true >/dev/null 2>&1
}

wait_android() {
    n=0
    while [ "$(getprop sys.boot_completed)" != 1 ]; do
        n=$((n + 1))
        [ $n -gt 90 ] && return 1
        sleep 2
    done
    return 0
}

installed() {
    pm path "$PKG" 2>/dev/null | grep -q "^package:"
}

# This unit only accepts OEM-allowlisted signers while sys.boot_completed=1,
# so drop it to 0 for the pm call only (as NEMESIS itself does), then restore it.
pm_install() {
    cp "$APK" "$TMP_APK" || return 1
    chmod 644 "$TMP_APK"
    setprop sys.boot_completed 0
    r=$(pm install -r "$TMP_APK" 2>&1)
    setprop sys.boot_completed 1
    rm -f "$TMP_APK"
    echo "$r"
    case $r in *Success*) return 0 ;; esac
    return 1
}

start_stock_home() {
    am start -n "$STOCK_HOME" >/dev/null 2>&1 && return 0
    am start -a android.intent.action.MAIN -c android.intent.category.HOME >/dev/null 2>&1
}
