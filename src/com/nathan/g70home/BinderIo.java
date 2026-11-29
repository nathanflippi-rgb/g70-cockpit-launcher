package com.nathan.g70home;

import android.os.IBinder;
import android.os.Parcel;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Binder helpers ported from Gen5WLauncher DirectCarServiceBridge (getBinder/resolveTx/DATC writes). */
final class BinderIo {
    private BinderIo() {}

    static IBinder getBinder(String name) {
        if (name == null) return null;
        try {
            Class<?> sm = Class.forName("android.os.ServiceManager");
            Method m = sm.getMethod("getService", String.class);
            Object b = m.invoke(null, name);
            return b instanceof IBinder ? (IBinder) b : null;
        } catch (Throwable t) {
            return null;
        }
    }

    static Integer resolveTx(String iface, String method) {
        if (iface == null || method == null) return null;
        String[] stubs = { iface + "$Stub", iface };
        String field = "TRANSACTION_" + method;
        for (String c : stubs) {
            try {
                Class<?> cls = Class.forName(c);
                Field f = cls.getDeclaredField(field);
                f.setAccessible(true);
                return f.getInt(null);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    static boolean callIntWrite1(String svc, String iface, String method, int a) {
        IBinder b = getBinder(svc);
        Integer tx = resolveTx(iface, method);
        if (b == null || tx == null) return false;
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(iface);
            data.writeInt(a);
            b.transact(tx, data, reply, 0);
            reply.readException();
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    static boolean callDatcSetVr(int a, int bArg, int c) {
        IBinder b = getBinder(CarCmd.SVC_DATC);
        Integer tx = resolveTx(CarCmd.IFACE_DATC, "setVRClimateStatus");
        if (b == null || tx == null) return false;
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CarCmd.IFACE_DATC);
            data.writeInt(a);
            data.writeInt(bArg);
            data.writeInt(c);
            b.transact(tx, data, reply, 0);
            reply.readException();
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    static boolean callDatcSetFront(int a, int bArg) {
        IBinder b = getBinder(CarCmd.SVC_DATC);
        Integer tx = resolveTx(CarCmd.IFACE_DATC, "setFrontClimateControl");
        if (b == null || tx == null) return false;
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CarCmd.IFACE_DATC);
            data.writeInt(a);
            data.writeInt(bArg);
            b.transact(tx, data, reply, 0);
            reply.readException();
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    /** getVRClimateStatus(flag) returns a float field from DATC. */
    static Float callDatcStatus(int flag) {
        IBinder b = getBinder(CarCmd.SVC_DATC);
        Integer tx = resolveTx(CarCmd.IFACE_DATC, "getVRClimateStatus");
        if (b == null || tx == null) return null;
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CarCmd.IFACE_DATC);
            data.writeInt(flag);
            b.transact(tx, data, reply, 0);
            reply.readException();
            return Float.valueOf(reply.readFloat());
        } catch (Throwable t) {
            return null;
        } finally {
            data.recycle();
            reply.recycle();
        }
    }
}
