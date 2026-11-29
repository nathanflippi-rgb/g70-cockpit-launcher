#!/system/bin/sh
# Restore the stock launcher, then remove this app.
# On an update, NEMESIS stages the new tree in /data/local/tmp/nemesis/stage/<id>
# and runs this first: keep the app so the new postinstall can pm install -r.
. ./scripts/common.sh

STAGE=/data/local/tmp/nemesis/stage/$ID
caller=$(cat /proc/$PPID/cmdline 2>/dev/null)
case $caller in
    *uninstall*) ;;
    *)
        if grep -q "^id=$ID\$" "$STAGE/NEMESIS.data" 2>/dev/null; then
            log "update: keeping the app, the new package updates it"
            exit 0
        fi ;;
esac

start_stock_home
if ! installed; then
    log "app not installed: nothing to remove"
    exit 0
fi
r=$(pm uninstall "$PKG" 2>&1)
echo "$r"
case $r in
    *Success*)
        start_stock_home
        log "removed; stock launcher restored"
        toast "G70 Cockpit removed — stock home restored"
        exit 0 ;;
esac
log "FAIL: pm uninstall didn't succeed (output above): the package stays"
exit 1
