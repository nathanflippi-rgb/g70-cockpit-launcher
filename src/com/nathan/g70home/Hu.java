package com.nathan.g70home;

import android.content.Context;
import android.util.Log;
import java.lang.reflect.Method;

/** Reflection into Gen5W framework managers and system properties. Never throws. */
final class Hu {
    private static final String TAG = "G70Hu";

    private Hu() {}

    /** new cls(Context); null when the class is not on this unit. */
    static Object manager(Context c, String cls) {
        try {
            return Class.forName(cls).getConstructor(Context.class).newInstance(c.getApplicationContext());
        } catch (Throwable t) {
            Log.i(TAG, cls + " unavailable: " + t);
            return null;
        }
    }

    static Object call(Object o, String name, Class<?>[] types, Object... args) {
        if (o == null) return null;
        try {
            Method m = o.getClass().getMethod(name, types);
            return m.invoke(o, args);
        } catch (Throwable t) {
            Log.w(TAG, (o.getClass().getSimpleName()) + "." + name + " failed: " + t);
            return null;
        }
    }

    static boolean hasMethod(Object o, String name) {
        if (o == null) return false;
        try {
            Method[] ms = o.getClass().getMethods();
            for (int i = 0; i < ms.length; i++) if (ms[i].getName().equals(name)) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    static String prop(String key) {
        try {
            Object v = Class.forName("android.os.SystemProperties")
                    .getMethod("get", String.class, String.class)
                    .invoke(null, key, "");
            return v == null ? "" : v.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    static Object modeManager(Context c) {
        return manager(c, "com.hkmc.mode.ModeManager");
    }

    /** Returns true when the invoke itself succeeded (void methods included). */
    static boolean invoke(Object o, String name, Class<?>[] types, Object... args) {
        if (o == null) return false;
        try {
            o.getClass().getMethod(name, types).invoke(o, args);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, o.getClass().getSimpleName() + "." + name + " failed: " + t);
            return false;
        }
    }

    /** Custom Button ☆ — same call the stock Button settings make. */
    static boolean setBezelKey(Context c, String action) {
        return invoke(modeManager(c), "setCustomKey", new Class[] { String.class }, action);
    }

    /** Custom Button ★ on the steering wheel: ModeManager.setKey(5, action). */
    static boolean setWheelKey(Context c, String action) {
        return invoke(modeManager(c), "setKey", new Class[] { int.class, String.class }, 5, action);
    }

    /** Static cls.method(Context) / cls.method(Context,int) on a stock settings app. */
    static int stockGetInt(Context c, String pkg, String cls, int def) {
        try {
            Context pc = pkgContext(c, pkg);
            if (pc == null) return def;
            Object v = pc.getClassLoader().loadClass(cls).getMethod("get", Context.class).invoke(null, pc);
            return v instanceof Number ? ((Number) v).intValue() : def;
        } catch (Throwable t) {
            Log.w(TAG, cls + ".get failed: " + t);
            return def;
        }
    }

    static boolean stockSetInt(Context c, String pkg, String cls, int v) {
        try {
            Context pc = pkgContext(c, pkg);
            if (pc == null) return false;
            pc.getClassLoader().loadClass(cls).getMethod("set", Context.class, int.class).invoke(null, pc, v);
            return true;
        } catch (Throwable t) {
            Log.w(TAG, cls + ".set failed: " + t);
            return false;
        }
    }

    static String bezelKey() { return prop("persist.sys.key.custom"); }
    static String wheelKey() { return prop("persist.sys.key.swrccustom"); }

    static Context pkgContext(Context c, String pkg) {
        try {
            return c.createPackageContext(pkg, Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY);
        } catch (Throwable t) {
            return null;
        }
    }
}
