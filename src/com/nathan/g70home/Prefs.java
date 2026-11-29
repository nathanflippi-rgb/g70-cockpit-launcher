package com.nathan.g70home;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Calendar;

final class Prefs {
    static final String WALL_NEBULA = "nebula";
    static final String WALL_AURORA = "aurora";
    static final String WALL_MIDNIGHT = "midnight";
    static final String WALL_COPPER = "copper";

    static final int PAGE_START = 0, PAGE_COCKPIT = 1, PAGE_CABIN = 2, PAGE_PERF = 3, PAGE_CUSTOM = 4;

    private static SharedPreferences p;

    static void init(Context c) {
        if (p == null) p = c.getApplicationContext().getSharedPreferences("g70home", Context.MODE_PRIVATE);
        Hub.init(c);
    }

    static SharedPreferences raw() { return p; }

    static String name() { return p.getString("greeting_name", "Nathan"); }
    static void setName(String n) { p.edit().putString("greeting_name", n == null || n.trim().length() == 0 ? "Nathan" : n.trim()).apply(); }

    static String wallpaper() { return p.getString("wallpaper", WALL_NEBULA); }
    static void setWallpaper(String w) { p.edit().putString("wallpaper", w).apply(); }
    static String wallpaperAsset() {
        String w = resolvedTheme();
        if (WALL_AURORA.equals(w)) return "wall_aurora.png";
        if (WALL_MIDNIGHT.equals(w)) return "wall_midnight.png";
        if (WALL_COPPER.equals(w)) return "wall_copper.png";
        return "wall_nebula.png";
    }

    static boolean useMph() { return p.getBoolean("units_mph", true); }
    static void setUseMph(boolean v) { p.edit().putBoolean("units_mph", v).apply(); }

    static boolean useFahrenheit() { return p.getBoolean("units_f", true); }
    static void setUseFahrenheit(boolean v) { p.edit().putBoolean("units_f", v).apply(); }

    static int defaultPage() { return p.getInt("default_page", PAGE_START); }
    static void setDefaultPage(int v) { p.edit().putInt("default_page", Math.max(0, Math.min(4, v))).apply(); }


    static final String THEME_AUTO = "auto";
    static final String SAVER_NONE = "none", SAVER_DIGITAL = "digital", SAVER_ANALOG = "analog", SAVER_FRAME = "frame";
    static final int ACCENT_DEFAULT = 0;

    static final String[] THEME_IDS = { THEME_AUTO, WALL_AURORA, WALL_NEBULA, WALL_MIDNIGHT, WALL_COPPER };
    static final String[] THEME_NAMES = { "Auto (Day 7:00-19:00)", "Aurora", "Nebula", "Midnight", "Copper" };

    static String themeId() {
        String id = p.getString("theme", THEME_AUTO);
        return id == null || id.length() == 0 ? THEME_AUTO : id;
    }
    static void setThemeId(String id) { p.edit().putString("theme", id).apply(); }

    static String dayTheme() { return p.getString("theme_day", WALL_AURORA); }
    static void setDayTheme(String id) { p.edit().putString("theme_day", id).apply(); }
    static String nightTheme() { return p.getString("theme_night", WALL_NEBULA); }
    static void setNightTheme(String id) { p.edit().putString("theme_night", id).apply(); }

    /** Resolved wallpaper id after Auto day/night. */
    static String resolvedTheme() {
        if (THEME_AUTO.equals(themeId())) {
            int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            return (h >= 7 && h < 19) ? dayTheme() : nightTheme();
        }
        return themeId();
    }

    /** 0 = theme default (copper). Otherwise an ARGB color. */
    static int accentRaw() { return p.getInt("accent", ACCENT_DEFAULT); }
    static void setAccentRaw(int v) { p.edit().putInt("accent", v).apply(); }

    static String saver() { return p.getString("saver", SAVER_NONE); }
    static void setSaver(String v) { p.edit().putString("saver", v).apply(); }

    static double fallbackLat() { return Double.longBitsToDouble(p.getLong("lat", Double.doubleToLongBits(33.9290))); }
    static double fallbackLon() { return Double.longBitsToDouble(p.getLong("lon", Double.doubleToLongBits(-87.8075))); }
    static String fallbackPlace() { return p.getString("place", "Winfield, AL"); }
}
