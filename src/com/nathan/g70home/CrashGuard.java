package com.nathan.g70home;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Process;
import android.util.Log;

/**
 * Boot-loop guard. If the HOME activity crashes repeatedly in a short window,
 * the next start opens stock home instead of staying stuck on a broken launcher.
 */
final class CrashGuard {
    private static final String TAG = "G70Home";
    private static final int MAX = 3;
    private static final long WINDOW_MS = 60_000L;
    private static Thread.UncaughtExceptionHandler prev;

    static void install(final Context c) {
        final SharedPreferences p = c.getSharedPreferences("g70home_guard", Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        long first = p.getLong("first", 0);
        int n = p.getInt("count", 0);
        if (now - first > WINDOW_MS) { n = 0; first = now; }
        n++;
        p.edit().putLong("first", first).putInt("count", n).apply();
        if (n >= MAX) {
            Log.e(TAG, "crash loop detected, handing off to stock home");
            p.edit().putInt("count", 0).apply();
            try { Stock.openStockHome(c); } catch (Throwable ignored) {}
        }
        prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable e) {
                Log.e(TAG, "uncaught", e);
                try {
                    SharedPreferences gp = c.getSharedPreferences("g70home_guard", Context.MODE_PRIVATE);
                    gp.edit().putInt("count", gp.getInt("count", 0) + 1).apply();
                } catch (Throwable ignored) {}
                if (prev != null) prev.uncaughtException(t, e);
                else Process.killProcess(Process.myPid());
            }
        });
    }

    static void markHealthy(Context c) {
        c.getSharedPreferences("g70home_guard", Context.MODE_PRIVATE).edit().putInt("count", 0).apply();
    }
}
