package com.nathan.g70home;

/**
 * Estimated G from HU speed and steering, same method as HU Gauges:
 * longitudinal from d(speed)/dt, lateral from v²·tan(δ)/wheelbase.
 * Smoothed; peak-held accel / brake / lateral. Always labeled EST.
 */
final class GEst {
    private static final double G = 9.80665;
    private static final double ALPHA_LONG = 0.22;
    private static final double ALPHA_LAT = 0.30;
    private static final double PEAK_MIN = 0.06;

    double rawLong, rawLat;
    double longSm, latSm;
    double peakAccel, peakBrake, peakLat;
    boolean ok;

    private double lastMps = Double.NaN;
    private double lastMph = Double.NaN;
    private long lastNs;
    private long lastChangeNs;

    void resetPeaks() {
        peakAccel = peakBrake = peakLat = 0;
    }

    void tick(double mph, double steerDeg, double wheelbaseM, double steerRatio, long nowNs) {
        if (Double.isNaN(mph)) {
            ok = false;
            return;
        }
        ok = true;
        double mps = mph * 0.44704;

        // Only recompute long G when speed changes, or after a short hold treat as 0 g
        // (the pulse is 80 ms but HU speed updates more slowly).
        boolean changed = Double.isNaN(lastMph) || Math.abs(mph - lastMph) > 0.01;
        if (changed) lastChangeNs = nowNs;
        if (changed || (lastNs > 0 && nowNs - lastChangeNs > 250_000_000L)) {
            if (lastNs > 0 && !Double.isNaN(lastMps)) {
                double dt = (nowNs - lastNs) / 1e9;
                if (dt > 0.04 && dt < 1.5) {
                    rawLong = changed ? (mps - lastMps) / dt / G : 0;
                }
            }
            lastMps = mps;
            lastMph = mph;
            lastNs = nowNs;
        }

        if (!Double.isNaN(steerDeg)) {
            double L = wheelbaseM <= 0 ? 2.835 : wheelbaseM;
            double i = steerRatio <= 0 ? 12.9 : steerRatio;
            double delta = Math.toRadians(steerDeg / i);
            rawLat = (mps * mps * Math.tan(delta) / L) / G;
        }

        if (Double.isNaN(longSm)) longSm = rawLong;
        else longSm = longSm + ALPHA_LONG * (rawLong - longSm);
        if (Double.isNaN(latSm)) latSm = rawLat;
        else latSm = latSm + ALPHA_LAT * (rawLat - latSm);

        if (longSm > PEAK_MIN && longSm > peakAccel) peakAccel = longSm;
        if (longSm < -PEAK_MIN && -longSm > peakBrake) peakBrake = -longSm;
        double al = Math.abs(latSm);
        if (al > PEAK_MIN && al > peakLat) peakLat = al;
    }
}
