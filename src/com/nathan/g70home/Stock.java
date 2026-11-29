package com.nathan.g70home;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import android.widget.Toast;

/**
 * Stock HU activity targets from Gen5WLauncher StockMenuCatalog / AppCatalogOverrides
 * and the HU self-test export list. Confidence is noted on each constant.
 */
final class Stock {
    // --- Media (confirmed) ---
    static final String[] RADIO = {
            "com.hkmc.av.app.radiona/com.hkmc.av.app.radiona.RadioMainActivity",
            "com.hkmc.av.app.radiodrm/com.hkmc.av.app.radiodrm.RadioMainActivity",
            "com.hkmc.av.app.radioge/com.hkmc.av.app.radioge.RadioMainActivity"
    };
    static final String[] USB_MUSIC = { "com.daudio.av.app.usbmusic/com.daudio.av.app.usbmusic.ui.MusicActivity" };
    static final String[] BT_AUDIO = { "com.daudio.av.app.btaudio.ui/com.daudio.av.app.btaudio.ui.BtMusicMainActivity" };
    static final String[] CARPLAY = { "com.daudio.app.dipo/com.daudio.app.dipo.ui.DipoActivity" };
    static final String[] ANDROID_AUTO = { "com.google.android.projection.sink/com.google.android.projection.sink.ui.MainActivity" };
    static final String[] MEDIA_GATE = { "com.hkmc.av.app.mediagate/com.hkmc.av.app.mediagate.MediaGateActivity" };

    // --- Phone ---
    static final String[] DIALER = { "com.hkmc.bluetooth/com.android.contacts.DialtactsActivity" }; // confirmed
    static final String[] VOICE_DIALER = { "com.android.voicedialer/com.android.voicedialer.VoiceDialerActivity" };
    // Recents / contacts / messages: no dedicated catalog activities; guessed Dialtacts extras + packages.
    static final String[] CONTACTS = { "com.hkmc.bluetooth/com.android.contacts.activities.PeopleActivity" };
    static final String[] RECENTS = { "com.hkmc.bluetooth/com.android.contacts.activities.DialtactsActivity" };
    static final String[] MESSAGES = {
            "com.hkmc.bluetooth/com.android.mms.ui.ConversationList",
            "com.android.mms/com.android.mms.ui.ConversationList"
    };

    // --- Climate / Nav ---
    static final String[] CLIMATE_STOCK = {
            "com.hkmc.telematics.service.apps.climate/com.hkmc.telematics.service.apps.climate.activities.InteriorClimateNew",
            "com.hkmc.telematics.service.apps.climate/com.hkmc.telematics.service.apps.climate.activities.InteriorClimate"
    };
    static final String[] NAVI = { "com.mnsoft.navi/com.mnsoft.navi.NaviApp" };
    static final String[] MAP = { "com.mnsoft.navi/com.mnsoft.navi.MapApp" };
    // No dedicated Navigation Settings activity in the catalog. Try likely names, then NaviApp.
    static final String[] NAVI_SETTINGS = {
            "com.mnsoft.navi/com.mnsoft.navi.settings.SettingsActivity",
            "com.mnsoft.navi/com.mnsoft.navi.SettingsActivity",
            "com.mnsoft.navi/com.mnsoft.navi.NaviSettings",
            "com.mnsoft.navi/com.mnsoft.navi.NaviApp"
    };

    // --- Setup (confirmed unless noted) ---
    static final String[] VEHICLE = { "com.android.vehiclesettings/com.android.vehiclesettings.VehicleSetting" };
    static final String[] SOUND = { "com.android.soundsettings/com.android.soundsettings.SoundSetting" };
    static final String[] DEVICE_CONNECTIONS = {
            "com.daudio.app.phoneprojection/com.daudio.app.phoneprojection.settings.ui.DeviceConnectionSettings",
            "com.android.btsettings/com.android.settings2.bluetooth.BluetoothSettings"
    };
    static final String[] USER_PROFILE = { "com.hkmc.system.app.userprofile/com.hkmc.system.app.userprofile.UserProfileMainActivity" };
    static final String[] VOICE_RECOG = {
            "com.mobis.voicehandler/com.mobis.voicehandler.MainActivity",
            "com.android.voicedialer/com.android.voicedialer.VoiceDialerActivity"
    };
    static final String[] SCREEN_LAYOUT = {
            "com.android.themesettings/com.android.themesettings.MainActivity",
            "com.hkmc.system.app.homesetting/com.hkmc.system.app.homesetting.MainListActivity"
    };
    static final String[] DISPLAY = { "com.android.displaysettings/com.android.displaysettings.DisplaySetting" };
    static final String[] BUTTON = { "com.android.buttonsettings/com.android.buttonsettings.ButtonSettings" };
    static final String[] CONNECTED_SERVICES = {
            "com.hkmc.telematics.apps.Vrm.main/com.hkmc.telematics.apps.Vrm.main.BluelinkUvoMenu",
            "com.hkmc.telematics.apps.Vrm.main/com.hkmc.telematics.apps.Vrm.main.BluelinkUvoSettingsMenu"
    };
    static final String[] GENERAL = { "com.android.generalsettings/com.android.generalsettings.GeneralSettings" };
    static final String[] SYSTEM_SETUP = { "com.android.settings/com.android.settings.Settings" };
    static final String[] WIFI = { "com.hkmc.wifisettings/com.hkmc.wifisettings.settings.ui.NetworkConnectionSettings" };
    static final String[] DATE_TIME = {
            "com.android.generalsettings/com.android.generalsettings.ClockSetting",
            "com.android.generalsettings/com.android.generalsettings.DateTimeSetting",
            "com.android.settings/com.android.settings.DateTimeSettings"
    };

    static final String[] STOCK_HOME = { "com.android.launcher3/com.android.launcher3.view.Launcher" };

    static final String[] WEATHER = { "com.hkmc.av.app.hddata/com.hkmc.av.app.hddata.DopplerRadarActivity" };
    static final String[] VOICE_MEMO = { "com.daudio.app.voicememo/com.daudio.app.voicememo.MainActivity" };
    static final String[] EV = { "com.hkmc.daudio.app.ev3/com.hkmc.daudio.app.ev3.MainActivity" };
    static final String[] HU_GAUGES = { "com.nathan.hugauges/com.nathan.hugauges.MainActivity" };
    /** NEMESIS Manager on the head unit. */
    static final String[] NEMESIS = { "com.nemesis.manager/com.nemesis.manager.MainActivity" };

    private Stock() {}

    static boolean open(Context c, String[] comps) {
        if (comps == null) return false;
        for (int i = 0; i < comps.length; i++) {
            if (openOne(c, comps[i])) return true;
        }
        return false;
    }

    static boolean openOne(Context c, String slash) {
        try {
            int s = slash.indexOf('/');
            if (s <= 0) return false;
            String pkg = slash.substring(0, s);
            String cls = slash.substring(s + 1);
            if (cls.startsWith(".")) cls = pkg + cls;
            Intent in = new Intent(Intent.ACTION_MAIN);
            in.setComponent(new ComponentName(pkg, cls));
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(in);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    static void openOrToast(Context c, String[] comps, String label) {
        if (!open(c, comps)) {
            Toast.makeText(c, label + " is not installed on this head unit", Toast.LENGTH_SHORT).show();
        }
    }

    static void openStockHome(Context c) {
        if (open(c, STOCK_HOME)) return;
        try {
            Intent in = new Intent(Settings.ACTION_HOME_SETTINGS);
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(in);
        } catch (Throwable t) {
            try {
                Intent in = new Intent(Settings.ACTION_SETTINGS);
                in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(in);
            } catch (Throwable t2) {
                Toast.makeText(c, "Could not open stock home", Toast.LENGTH_SHORT).show();
            }
        }
    }

    static void openDefaultHomeSettings(Context c) {
        try {
            Intent in = new Intent(Settings.ACTION_HOME_SETTINGS);
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(in);
            return;
        } catch (Throwable ignored) {}
        // Fallback: general settings so the user can clear the HOME default.
        openOrToast(c, SYSTEM_SETUP, "System Settings");
    }

    static void openDateTime(Context c) {
        if (open(c, DATE_TIME)) return;
        try {
            Intent in = new Intent(Settings.ACTION_DATE_SETTINGS);
            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(in);
            return;
        } catch (Throwable ignored) {}
        openOrToast(c, GENERAL, "Date & Time");
    }

    static void openPackage(Context c, String pkg) {
        try {
            Intent in = c.getPackageManager().getLaunchIntentForPackage(pkg);
            if (in != null) {
                in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(in);
            }
        } catch (Throwable ignored) {}
    }
}
