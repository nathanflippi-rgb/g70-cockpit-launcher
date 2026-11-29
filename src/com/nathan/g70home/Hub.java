package com.nathan.g70home;
import android.content.Context;
import android.content.SharedPreferences;
/** Compatibility shim so the copied VehicleSource can read calibration prefs. */
public final class Hub {
    private Hub() {}
    public static SharedPreferences prefs;
    public static void init(Context c) {
        if (prefs == null) prefs = c.getApplicationContext().getSharedPreferences("g70home", Context.MODE_PRIVATE);
    }
}
