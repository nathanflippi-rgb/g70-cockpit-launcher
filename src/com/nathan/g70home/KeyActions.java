package com.nathan.g70home;

import android.content.Context;
import android.content.Intent;

/**
 * Physical-key actions for the nav-bezel ☆, steering-wheel ★, MODE, and tune/up-down controls.
 * Stock actions are the same intent strings the unit already broadcasts.
 * Launcher-only actions use com.nathan.g70home.action.* and are handled by KeyReceiver.
 */
final class KeyActions {
    static final String ACT_HOME = "gohome";
    static final String ACT_DISPLAY = "com.hkmc.intent.action.DISP_SHORTCUT";
    static final String ACT_BLUELINK = "com.hkmc.intent.action.BLUELINK_SHORTCUT";
    static final String ACT_BT_AUDIO = "com.mobis.intent.action.BTAUDIOKEY_SHORTCUT";
    static final String ACT_PHONE = "com.hkmc.intent.action.PHONE_SHORTCUT";
    static final String ACT_RADIO = "com.hkmc.intent.action.RADIO_SHORTCUT";
    static final String ACT_SETUP = "com.hkmc.intent.action.SETUP_SHORTCUT";
    static final String ACT_MAP = "com.hkmc.intent.action.MAP_SHORTCUT";
    static final String ACT_NONE = "com.mobis.intent.action.CUSTOM_SHORTCUT";
    static final String ACT_NEMESIS = "com.nathan.g70home.action.NEMESIS";
    static final String ACT_GAUGES = "com.nathan.g70home.action.HU_GAUGES";
    static final String ACT_APPS = "com.nathan.g70home.action.ALL_APPS";
    static final String ACT_AUDIO = "com.nathan.g70home.action.AUDIO";
    static final String ACT_COCKPIT = "com.nathan.g70home.action.COCKPIT";

    /** id, label. */
    static final String[][] ALL = {
            { ACT_HOME, "Home" },
            { ACT_DISPLAY, "Display On/Off" },
            { ACT_BLUELINK, "Bluelink" },
            { ACT_BT_AUDIO, "Bluetooth Audio" },
            { ACT_PHONE, "Phone" },
            { ACT_AUDIO, "Audio" },
            { ACT_RADIO, "Radio" },
            { ACT_NEMESIS, "NEMESIS" },
            { ACT_GAUGES, "HU Gauges" },
            { ACT_APPS, "All Apps" },
            { ACT_COCKPIT, "Cockpit" },
            { ACT_SETUP, "Setup" },
            { ACT_MAP, "Map" },
            { ACT_NONE, "None" }
    };

    static String labelOf(String action) {
        if (action == null || action.length() == 0) return "Not set";
        for (int i = 0; i < ALL.length; i++) if (ALL[i][0].equals(action)) return ALL[i][1];
        return action;
    }

    static void dispatch(Context c, String action) {
        if (action == null) return;
        if (ACT_NEMESIS.equals(action)) { Stock.openOrToast(c, Stock.NEMESIS, "NEMESIS"); return; }
        if (ACT_GAUGES.equals(action)) { Stock.openOrToast(c, Stock.HU_GAUGES, "HU Gauges"); return; }
        if (ACT_AUDIO.equals(action)) {
            if (!Stock.open(c, Stock.MEDIA_GATE)) Stock.openOrToast(c, Stock.RADIO, "Audio");
            return;
        }
        if (ACT_APPS.equals(action) || ACT_COCKPIT.equals(action) || ACT_HOME.equals(action)) {
            Intent in = new Intent(c, MainActivity.class);
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            if (ACT_APPS.equals(action)) in.putExtra("open_drawer", true);
            if (ACT_COCKPIT.equals(action)) in.putExtra("open_page", Prefs.PAGE_COCKPIT);
            c.startActivity(in);
            return;
        }
        try {
            Intent i = new Intent(action);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.sendBroadcast(i);
        } catch (Throwable ignored) {}
    }

    private KeyActions() {}
}
