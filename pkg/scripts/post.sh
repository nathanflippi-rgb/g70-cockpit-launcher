#!/system/bin/sh
# Installs the HOME app. Does not patch /system.
# KitKat has no `pm set-home-activity`. The APK declares HOME/DEFAULT; the
# first Home press shows the system chooser (Always / Just once). We start
# our activity so the new home is visible immediately.
. ./scripts/common.sh

log "postinstall"
if ! wait_android; then
    log "FAIL: Android didn't finish booting, so the app couldn't be installed. Install the package again once the home screen is up."
    exit 1
fi
if ! pm_install; then
    log "FAIL: pm install didn't succeed (output above). Nothing else changed."
    toast "G70 Cockpit couldn't be installed: see NEMESIS's log"
    exit 1
fi
am start -n "$OUR_HOME" >/dev/null 2>&1
log "installed. Press Home and choose G70 Cockpit, Always, to make it the default. Stock home stays installed."
toast "G70 Cockpit installed — press Home and choose Always"
exit 0
