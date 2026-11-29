package com.nathan.g70home;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

/** Single poller for telemetry, climate, weather, BT, and now-playing. */
final class Live {
    private static Live INST;
    final ClimateState climate = new ClimateState();
    final Weather weather = new Weather();
    final BtDevice bt = new BtDevice();
    final NowPlaying now = new NowPlaying();
    final Calib calib = new Calib();
    volatile Sample sample = new Sample();
    volatile boolean vehicleOk;
    volatile String vehicleErr = "";

    private VehicleSource vehicle;
    private Context app;
    private final Handler main = new Handler(Looper.getMainLooper());
    private int ticks;

    static synchronized void start(Context c) {
        if (INST != null) return;
        INST = new Live();
        INST.app = c.getApplicationContext();
        INST.calib.load(Prefs.raw());
        GpsSpeed.start(INST.app);
        try {
            INST.vehicle = new VehicleSource(INST.app);
            INST.vehicleOk = INST.vehicle != null;
        } catch (Throwable t) {
            INST.vehicleOk = false;
            INST.vehicleErr = t.getClass().getSimpleName();
        }
        new Thread(INST.loop, "g70-live").start();
    }

    static Live get() { return INST; }

    private final Runnable loop = new Runnable() {
        public void run() {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
            while (true) {
                try {
                    tick();
                } catch (Throwable ignored) {}
                try { Thread.sleep(200); } catch (InterruptedException e) { return; }
            }
        }
    };

    private void tick() {
        ticks++;
        if (vehicle != null) {
            try {
                Sample s = new Sample();
                vehicle.poll(s, calib);
                sample = s;
                vehicleOk = true;
            } catch (Throwable t) {
                vehicleErr = t.getClass().getSimpleName();
            }
        }
        if (ticks % 2 == 0) {
            try { climate.poll(); } catch (Throwable ignored) {}
        }
        if (ticks % 5 == 0) {
            try { bt.poll(); } catch (Throwable ignored) {}
            try { now.poll(app); } catch (Throwable ignored) {}
        }
        if (ticks % 150 == 1) { // ~30s
            try { weather.poll(app, sample); } catch (Throwable ignored) {}
        }
        // GpsSpeed updates itself via LocationListener
    }

    String gearLabel() {
        double g = sample.v(Sig.GEAR);
        if (Double.isNaN(g)) return "—";
        int n = (int) Math.round(g);
        if (n == Sig.GEAR_P) return "P";
        if (n == Sig.GEAR_R) return "R";
        if (n == Sig.GEAR_N) return "N";
        if (n == Sig.GEAR_D) return "D";
        return "—";
    }

    String speedLabel() {
        double v = sample.v(Sig.SPEED);
        if (Double.isNaN(v)) return "—";
        if (Prefs.useMph()) return String.valueOf(Math.round(v));
        return String.valueOf(Math.round(v * 1.60934));
    }

    String speedUnit() { return Prefs.useMph() ? "mph" : "km/h"; }

    String throttleLabel() {
        double v = sample.v(Sig.PEDAL);
        if (Double.isNaN(v)) return "—";
        return Math.round(v) + "%";
    }

    String driveMode() {
        double v = sample.v(Sig.DMODE);
        if (Double.isNaN(v)) return "—";
        int n = (int) Math.round(v);
        if (n == 1) return "COMFORT";
        if (n == 2) return "SPORT";
        if (n == 3) return "ECO";
        if (n == 4) return "SNOW";
        if (n == 0) return "SMART";
        return "—";
    }

    boolean launchReady() {
        // READY only if Sport + speed ≤ 1 mph + brake ≥ 25 (same rule as HU Gauges).
        double mode = sample.v(Sig.DMODE);
        double spd = sample.v(Sig.SPEED);
        double brk = sample.v(Sig.BRAKE);
        if (Double.isNaN(mode) || Double.isNaN(spd) || Double.isNaN(brk)) return false;
        return Math.round(mode) == 2 && spd <= 1.0 && brk >= 25;
    }

    String launchStatus() {
        if (launchReady()) return "READY — confirm TCS is off";
        if (Double.isNaN(sample.v(Sig.DMODE))) return "Unavailable";
        return "Not ready";
    }
}
