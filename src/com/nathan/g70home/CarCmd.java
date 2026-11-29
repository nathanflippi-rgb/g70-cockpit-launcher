package com.nathan.g70home;

/**
 * Proven DATC / USM climate and seat setters copied from
 * Gen5WLauncher DirectCarServiceBridge. Call only from an explicit user tap.
 */
final class CarCmd {
    static final String SVC_DATC = "datc";
    static final String IFACE_DATC = "com.hkmc.service.IDATCService";
    static final String SVC_USM = "usm";
    static final String IFACE_USM = "com.hkmc.service.IUSMService";

    private CarCmd() {}

    /** Climate on/off is implemented as fan restore / fan-0, matching the proven bridge. */
    static boolean climateOn(int lastFan) {
        int fanRaw = Math.max(1, Math.min(8, lastFan <= 0 ? 3 : lastFan)) + 1;
        return BinderIo.callDatcSetVr(5, fanRaw, 0);
    }

    static boolean climateOff() {
        return BinderIo.callDatcSetFront(51, 0) || BinderIo.callDatcSetVr(5, 0, 0);
    }

    static boolean climateToggle(boolean currentlyOn, int lastFan) {
        return currentlyOn ? climateOff() : climateOn(lastFan);
    }

    static boolean autoSet(int level) {
        int n = Math.max(0, Math.min(3, level));
        return BinderIo.callDatcSetVr(8, n, 0) || BinderIo.callDatcSetFront(8, n);
    }

    static boolean autoToggle(boolean currentlyOn) {
        return autoSet(currentlyOn ? 0 : 1);
    }

    static boolean acSet(boolean on) {
        int v = on ? 1 : 0;
        return BinderIo.callDatcSetVr(9, v, 0) || BinderIo.callDatcSetFront(9, v);
    }

    static boolean acToggle(boolean currentlyOn) { return acSet(!currentlyOn); }

    static boolean syncSet(boolean on) {
        // SyncDispMode: ON = 1, OFF = 2
        int v = on ? 1 : 2;
        return BinderIo.callDatcSetVr(22, v, 0) || BinderIo.callDatcSetFront(22, v);
    }

    static boolean syncToggle(boolean currentlyOn) { return syncSet(!currentlyOn); }

    static boolean frontDefrostSet(boolean on) {
        return BinderIo.callDatcSetVr(10, on ? 1 : 0, 0);
    }

    static boolean frontDefrostToggle(boolean currentlyOn) { return frontDefrostSet(!currentlyOn); }

    static boolean fanSet(int level) {
        int target = Math.max(0, Math.min(8, level));
        if (target == 0) return BinderIo.callDatcSetVr(5, 0, 0) || BinderIo.callDatcSetFront(51, 0);
        return BinderIo.callDatcSetVr(5, target + 1, 0);
    }

    static boolean fanUp(int cur) { return fanSet(Math.min(8, Math.max(1, cur + 1))); }
    static boolean fanDown(int cur) { return fanSet(Math.max(0, cur - 1)); }

    static boolean ventSet(int mode) {
        int m = Math.max(1, Math.min(5, mode));
        return BinderIo.callDatcSetVr(6, m, 0) || BinderIo.callDatcSetFront(6, m);
    }

    static boolean ventCycle(int cur) {
        int next = cur == 1 ? 2 : (cur == 2 ? 3 : (cur == 3 ? 4 : (cur == 4 ? 5 : 1)));
        return ventSet(next);
    }

    /** Step driver/passenger temp. Prefer proven front-control bump, then exact set. */
    static boolean tempStep(boolean driver, boolean up, int curF) {
        boolean okStep = BinderIo.callDatcSetFront(driver ? 50 : 49, up ? 1 : 2);
        int cur = curF < 62 ? 72 : (curF > 90 ? 90 : curF);
        int next = Math.max(62, Math.min(90, cur + (up ? 1 : -1)));
        return okStep || applyTempF(driver, next);
    }

    static boolean applyTempF(boolean driver, int f) {
        int clampedF = Math.max(62, Math.min(90, f));
        int rawF = Math.max(6, Math.min(34, clampedF - 56));
        if (BinderIo.callDatcSetFront(driver ? 30 : 31, rawF)) return true;
        return driver && BinderIo.callDatcSetVr(2, clampedF, 2);
    }

    /**
     * Seat heat/vent via USM setFrontSeatHeatDrvStep / setFrontSeatHeatAstStep.
     * Codes from the proven bridge: off=2; vent 1/2/3 → 3/4/5; heat 1/2/3 → 6/7/8.
     */
    static boolean seatSet(boolean driver, boolean heat, int level) {
        int clamped = Math.max(0, Math.min(3, level));
        int usmCode = clamped == 0 ? 2 : (heat ? (clamped + 5) : (clamped + 2));
        String method = driver ? "setFrontSeatHeatDrvStep" : "setFrontSeatHeatAstStep";
        return BinderIo.callIntWrite1(SVC_USM, IFACE_USM, method, usmCode);
    }

    static boolean seatCycle(boolean driver, boolean heat, int current) {
        int next = current <= 0 ? 3 : current - 1;
        return seatSet(driver, heat, next);
    }
}
