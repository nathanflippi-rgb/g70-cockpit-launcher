#!/system/bin/sh
# NEMESIS Manager Launch ([app.0]). No package=/component= in NEMESIS.data
# so NEMESIS does not pm uninstall the app on an update.
export PATH=/sbin:/vendor/bin:/system/sbin:/system/bin:/system/xbin
if ! pm path com.nathan.g70home 2>/dev/null | grep -q "^package:"; then
    echo "G70 Cockpit isn't installed: reinstall the package"
    exit 1
fi
am start -n com.nathan.g70home/.MainActivity >/dev/null 2>&1 || { echo "couldn't open G70 Cockpit"; exit 1; }
exit 0
