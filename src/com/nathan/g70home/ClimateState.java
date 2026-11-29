package com.nathan.g70home;

/** Live DATC snapshot via getVRClimateStatus field ids used by DirectCarServiceBridge. */
final class ClimateState {
    boolean available;
    boolean on, auto, ac, sync, frontDefrost, recirc;
    int fan;           // 0–8
    int ventMode;      // 1 face … 5 defrost
    int driverF = Integer.MIN_VALUE;
    int passF = Integer.MIN_VALUE;
    int driverHeat, driverVent, passHeat, passVent;
    long updatedAt;

    void poll() {
        Float onF = BinderIo.callDatcStatus(12);
        if (onF == null) {
            available = false;
            return;
        }
        available = true;
        on = onF.floatValue() >= 0.5f;
        auto = truth(BinderIo.callDatcStatus(8));
        ac = truth(BinderIo.callDatcStatus(9));
        frontDefrost = truth(BinderIo.callDatcStatus(10));
        recirc = truth(BinderIo.callDatcStatus(11));
        sync = truth(BinderIo.callDatcStatus(22));
        Float fFan = BinderIo.callDatcStatus(5);
        if (fFan != null) fan = Math.max(0, Math.min(8, Math.round(fFan.floatValue())));
        Float fMode = BinderIo.callDatcStatus(6);
        if (fMode != null) ventMode = Math.max(0, Math.round(fMode.floatValue()));
        Float fDrv = BinderIo.callDatcStatus(2);
        if (fDrv != null) {
            float v = fDrv.floatValue();
            driverF = v > 40 ? Math.round(v) : Math.round(v * 1.8f + 32f);
        }
        Float fPassF = BinderIo.callDatcStatus(31);
        Float fPassC = BinderIo.callDatcStatus(29);
        if (fPassF != null && fPassF.floatValue() > 40) passF = Math.round(fPassF.floatValue());
        else if (fPassC != null) passF = Math.round(fPassC.floatValue() * 1.8f + 32f);
        // Seat levels are not in the proven DATC field map; leave 0 until a getter is confirmed.
        updatedAt = System.currentTimeMillis();
    }

    private static boolean truth(Float f) {
        return f != null && f.floatValue() >= 0.5f;
    }

    String driverLabel() { return driverF == Integer.MIN_VALUE ? "—" : String.valueOf(driverF); }
    String passLabel() { return passF == Integer.MIN_VALUE ? "—" : String.valueOf(passF); }
    String fanLabel() { return available ? String.valueOf(fan) : "—"; }
}
