package com.nathan.g70home;

import java.util.Locale;

/**
 * Standing-start 0–60 mph timer (optional 60–130 split) using HU vehicle speed.
 * Arms at speed &le; 1 mph, starts on first movement past that, stops at 60.
 * Crossing times are interpolated between samples because HU speed is lower-rate
 * than GPS — the UI must stay labeled "HU speed, est."
 */
final class SprintTimer {
    static final double ARM_MPH = 1.0;
    static final double T60 = 60.0;
    static final double T130 = 130.0;

    static final int NO_SPEED = 0, ARMED = 1, RUN60 = 2, RUN130 = 3, DONE = 4;

    int state = NO_SPEED;
    long startNs;
    long start130Ns;
    long last60 = -1, best60 = -1, last130 = -1, best130 = -1;
    long live60, live130;
    private double prevMph = Double.NaN;
    private long prevNs;

    void load() {
        if (Prefs.raw() == null) return;
        best60 = Prefs.raw().getLong("sprint_best_60", -1);
        best130 = Prefs.raw().getLong("sprint_best_130", -1);
    }

    private void saveBest() {
        if (Prefs.raw() == null) return;
        Prefs.raw().edit().putLong("sprint_best_60", best60).putLong("sprint_best_130", best130).apply();
    }

    /** Clears the current run, last times, and best times. */
    void reset() {
        last60 = last130 = -1;
        best60 = best130 = -1;
        live60 = live130 = 0;
        startNs = start130Ns = 0;
        saveBest();
        if (!Double.isNaN(prevMph) && prevMph <= ARM_MPH) state = ARMED;
        else if (!Double.isNaN(prevMph)) state = DONE; // rolling; will re-arm at a stop
        else state = NO_SPEED;
    }

    void tick(double mph, long nowNs) {
        if (Double.isNaN(mph)) {
            // Hold state — do not treat a dropped sample as 0 mph.
            if (state == RUN60 && startNs > 0) live60 = nowNs - startNs;
            else if (state == RUN130 && start130Ns > 0) live130 = nowNs - start130Ns;
            return;
        }

        if (mph <= ARM_MPH) {
            if (state == RUN60) live60 = 0; // aborted, do not save
            state = ARMED;
            live60 = 0;
            // keep last/best from prior completed runs
            prevMph = mph;
            prevNs = nowNs;
            return;
        }

        if (state == ARMED) {
            startNs = interpolate(prevMph, prevNs, mph, nowNs, ARM_MPH);
            start130Ns = 0;
            live130 = 0;
            state = RUN60;
        }

        if (state == RUN60) {
            if (mph >= T60) {
                long t60 = interpolate(prevMph, prevNs, mph, nowNs, T60);
                last60 = Math.max(0L, t60 - startNs);
                live60 = last60;
                if (best60 < 0 || last60 < best60) {
                    best60 = last60;
                    saveBest();
                }
                start130Ns = t60;
                if (mph >= T130) {
                    finish130(prevMph, prevNs, mph, nowNs);
                } else {
                    state = RUN130;
                    live130 = Math.max(0L, nowNs - start130Ns);
                }
            } else {
                live60 = Math.max(0L, nowNs - startNs);
            }
        } else if (state == RUN130) {
            live60 = last60;
            if (mph >= T130) {
                finish130(prevMph, prevNs, mph, nowNs);
            } else {
                live130 = Math.max(0L, nowNs - start130Ns);
            }
        }

        prevMph = mph;
        prevNs = nowNs;
    }

    private void finish130(double pMph, long pNs, double mph, long nowNs) {
        long t130 = interpolate(pMph, pNs, mph, nowNs, T130);
        last130 = Math.max(0L, t130 - start130Ns);
        live130 = last130;
        if (best130 < 0 || last130 < best130) {
            best130 = last130;
            saveBest();
        }
        state = DONE;
    }

    /** Time at which speed crossed {@code thresh}, interpolated between two samples. */
    static long interpolate(double pMph, long pNs, double cMph, long cNs, double thresh) {
        if (pNs <= 0 || Double.isNaN(pMph) || cNs <= pNs) return cNs;
        if (pMph >= thresh) return pNs;
        if (cMph <= pMph) return cNs;
        double frac = (thresh - pMph) / (cMph - pMph);
        if (frac < 0) frac = 0;
        if (frac > 1) frac = 1;
        return pNs + (long) (frac * (cNs - pNs));
    }

    static String fmt(long ns) {
        if (ns < 0) return "—";
        return String.format(Locale.US, "%.2f", ns / 1e9);
    }

    String statusLabel() {
        switch (state) {
            case ARMED: return "ARMED";
            case RUN60: return "0–60";
            case RUN130: return "60–130";
            case DONE: return "DONE";
            default: return "UNAVAILABLE";
        }
    }

    /** Large readout: live 0–60 while running, else last 0–60, else 0.00 when armed. */
    String mainLabel() {
        if (state == RUN60) return fmt(live60);
        if (state == RUN130 || state == DONE) return fmt(last60);
        if (state == ARMED) return "0.00";
        return "—";
    }
}
