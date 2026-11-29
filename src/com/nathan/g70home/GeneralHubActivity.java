package com.nathan.g70home;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.view.Window;
import android.view.WindowManager;
import java.util.ArrayList;

/** General: Software Info, System Info, and a Date & Time shortcut. */
public class GeneralHubActivity extends Activity {
    int page = 0; // 0 hub, 1 software, 2 system

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        show();
    }

    void show() { setContentView(page()); }

    SettingsScreen page() {
        final GeneralHubActivity self = this;
        String title = page == 1 ? "Software Info" : page == 2 ? "System Info" : "General";
        return new SettingsScreen(this, title, new SettingsScreen.Model() {
            @Override public void build(ArrayList<SettingsScreen.Row> rows) {
                if (page == 0) {
                    rows.add(SettingsScreen.Row.action("Software Info", "Firmware, Android, and launcher version", new Runnable() {
                        @Override public void run() { page = 1; self.show(); }
                    }));
                    rows.add(SettingsScreen.Row.action("System Info", "Storage and unit identifiers", new Runnable() {
                        @Override public void run() { page = 2; self.show(); }
                    }));
                    rows.add(SettingsScreen.Row.action("Date & Time", "Open the unit's date and time settings", new Runnable() {
                        @Override public void run() { Stock.openDateTime(self); }
                    }));
                    rows.add(SettingsScreen.Row.action("Stock General Settings", null, new Runnable() {
                        @Override public void run() { Stock.openOrToast(self, Stock.GENERAL, "General"); }
                    }));
                    return;
                }
                if (page == 1) {
                    String fw = firstProp("ro.build.display.id", "ro.build.product2", "ro.bootimage.build.fingerprint");
                    if (fw.length() == 0) fw = Build.DISPLAY;
                    String sw = firstProp("ro.build.product2");
                    if (sw.length() == 0) sw = Build.DISPLAY;
                    rows.add(SettingsScreen.Row.info("Software Version", sw));
                    rows.add(SettingsScreen.Row.info("Firmware Version", fw));
                    rows.add(SettingsScreen.Row.info("Android", Build.VERSION.RELEASE + "  (" + Build.ID + ")"));
                    String ver = "?";
                    try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Throwable ignored) {}
                    rows.add(SettingsScreen.Row.info("G70 Cockpit", ver));
                    rows.add(SettingsScreen.Row.note("System updates come from the unit's own updater (USB or over the air). They cannot be started from this launcher."));
                    rows.add(SettingsScreen.Row.action("Back", null, new Runnable() { @Override public void run() { page = 0; self.show(); } }));
                    return;
                }
                rows.add(SettingsScreen.Row.info("Model", Build.MODEL));
                rows.add(SettingsScreen.Row.info("Device", Build.MANUFACTURER + "  " + Build.DEVICE));
                rows.add(SettingsScreen.Row.info("Build", Build.DISPLAY));
                rows.add(SettingsScreen.Row.info("Storage", storageLine()));
                String extra = firstProp("ro.hardware", "ro.board.platform");
                if (extra.length() > 0) rows.add(SettingsScreen.Row.info("Hardware", extra));
                rows.add(SettingsScreen.Row.action("Stock System Info", "Open factory General settings", new Runnable() {
                    @Override public void run() { Stock.openOrToast(self, Stock.GENERAL, "General"); }
                }));
                rows.add(SettingsScreen.Row.action("Back", null, new Runnable() { @Override public void run() { page = 0; self.show(); } }));
            }
        });
    }

    static String firstProp(String... keys) {
        for (int i = 0; i < keys.length; i++) {
            String v = Hu.prop(keys[i]);
            if (v != null && v.length() > 0) return v;
        }
        return "";
    }

    static String storageLine() {
        try {
            StatFs s = new StatFs(Environment.getDataDirectory().getPath());
            long bs = (long) s.getBlockSize();
            long total = bs * s.getBlockCount();
            long avail = bs * s.getAvailableBlocks();
            return fmt(avail) + " free of " + fmt(total);
        } catch (Throwable t) {
            return "Unavailable";
        }
    }

    static String fmt(long n) {
        if (n >= 1L << 30) return String.format("%.1f GB", n / 1073741824.0);
        if (n >= 1L << 20) return String.format("%.0f MB", n / 1048576.0);
        return n + " B";
    }
}
