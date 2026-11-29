package com.nathan.g70home;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;

/**
 * Stock "smart control" broadcasts used by the unit's settings apps.
 * Theme type = 15. A negative statusValue means the unit rejected the key.
 * Writes go out only when the user picks a row.
 */
final class SmartCtl {
    static final String GET_REQ = "com.mobis.intent.action.SCONTROL_GET_REQ";
    static final String GET_RES = "com.mobis.intent.action.SCONTROL_GET_RES";
    static final String SET_REQ = "com.mobis.intent.action.SCONTROL_SET_REQ";
    static final String SET_RES = "com.mobis.intent.action.SCONTROL_SET_RES";

    static final int TYPE_THEME = 15;
    static final int KEY_SAVER = 12052;
    static final int SAVER_NONE = 21061;
    static final int SAVER_DIGITAL = 21062;
    static final int SAVER_ANALOG = 21063;
    static final int SAVER_FRAME = 21060;
    static final int UNKNOWN = -1000;

    private static SmartCtl inst;
    private final Context app;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private int saverValue = UNKNOWN;
    private boolean registered;
    private Runnable onChange;

    static synchronized SmartCtl get(Context c) {
        if (inst == null) inst = new SmartCtl(c.getApplicationContext());
        return inst;
    }

    private SmartCtl(Context app) {
        this.app = app;
        try {
            IntentFilter f = new IntentFilter(GET_RES);
            f.addAction(SET_RES);
            app.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    if (i.getIntExtra("type", -1) != TYPE_THEME) return;
                    int key = i.getIntExtra("keyID", -1);
                    if (key != KEY_SAVER) return;
                    if (SET_RES.equals(i.getAction())) {
                        askSaver();
                        return;
                    }
                    if (i.hasExtra("statusValue")) {
                        saverValue = i.getIntExtra("statusValue", UNKNOWN);
                        fire();
                    }
                }
            }, f);
            registered = true;
        } catch (Throwable ignored) {}
        askSaver();
    }

    int saver() { return saverValue; }

    void listen(Runnable r) { onChange = r; }

    void askSaver() {
        try {
            Intent i = new Intent(GET_REQ);
            i.putExtra("type", TYPE_THEME);
            i.putExtra("keyID", KEY_SAVER);
            i.setPackage("com.android.themesettings");
            app.sendBroadcast(i);
            // Also without a package, in case this firmware names the app differently.
            Intent j = new Intent(GET_REQ);
            j.putExtra("type", TYPE_THEME);
            j.putExtra("keyID", KEY_SAVER);
            app.sendBroadcast(j);
        } catch (Throwable ignored) {}
    }

    /** Apply a stock screen-saver option (21060–21063). */
    boolean setSaver(int optionId) {
        try {
            Intent i = new Intent(SET_REQ);
            i.putExtra("type", TYPE_THEME);
            i.putExtra("keyID", KEY_SAVER);
            i.putExtra("statusValue", optionId);
            i.setPackage("com.android.themesettings");
            app.sendBroadcast(i);
            Intent j = new Intent(SET_REQ);
            j.putExtra("type", TYPE_THEME);
            j.putExtra("keyID", KEY_SAVER);
            j.putExtra("statusValue", optionId);
            app.sendBroadcast(j);
            saverValue = optionId;
            fire();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private void fire() {
        final Runnable r = onChange;
        if (r != null) ui.post(r);
    }
}
