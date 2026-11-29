package com.nathan.g70home;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

public class ClimateActivity extends Activity {
    ClimateView view;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        view = new ClimateView(this);
        setContentView(view);
    }

    @Override public void onBackPressed() { finish(); }

    static final class ClimateView extends View {
        final ClimateActivity act;
        final Handler h = new Handler();
        final RectF rf = new RectF();
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        int lastFan = 3;

        ClimateView(ClimateActivity a) {
            super(a);
            act = a;
            h.post(new Runnable() {
                public void run() { invalidate(); h.postDelayed(this, 120); }
            });
        }

        ClimateState st() {
            Live l = Live.get();
            return l == null ? null : l.climate;
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            Ui.drawWallpaper(c, getContext(), w, h);
            Chrome.homeTopLeft(c, getContext());
            Chrome.header(c, getContext(), w, null, false);

            ClimateState s = st();
            if (s != null && s.fan > 0) lastFan = s.fan;
            boolean on = s != null && s.on;
            int fan = s == null ? 0 : s.fan;

            // Fan pill at top center
            float pw = 340, ph = 64, px = (w - pw) / 2f, py = 78;
            Ui.card(c, px, py, px + pw, py + ph, 32);
            Ui.drawIcon(c, getContext(), "fan", px + 50, py + 32, 36);
            Ui.label(c, "−", px + 110, py + 44, 32, Ui.TEXT, Paint.Align.CENTER, true);
            Ui.label(c, s == null || !s.available ? "—" : String.valueOf(fan), px + pw / 2f, py + 46, 32, Ui.TEXT, Paint.Align.CENTER, true);
            Ui.label(c, "+", px + pw - 60, py + 44, 32, Ui.TEXT, Paint.Align.CENTER, true);

            // Driver / passenger temps
            drawZone(c, 80, 200, 360, 560, "DRIVER", s == null ? "—" : s.driverLabel());
            drawZone(c, w - 360, 200, w - 80, 560, "PASSENGER", s == null ? "—" : s.passLabel());

            // Center seat + airflow arc
            float cx = w / 2f, cy = 380;
            Ui.drawIcon(c, getContext(), "seat", cx, cy, 180);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(8);
            p.setColor(Ui.accent());
            rf.set(cx - 160, cy - 180, cx + 160, cy + 40);
            int mode = s == null ? 0 : s.ventMode;
            // Sweep hints: face (top), bi, floor, mix, defrost
            c.drawArc(rf, 210, 120, false, p);
            Ui.label(c, ventName(mode), cx, cy + 130, 22, Ui.MUTED, Paint.Align.CENTER, false);
            if (s != null && !s.available) {
                Ui.label(c, "Climate telemetry unavailable", cx, cy + 160, 18, Ui.MUTED, Paint.Align.CENTER, false);
            }

            // Seat heat/vent left and right edges
            drawSeatCtrl(c, 20, 220, 70, 520, true, s);
            drawSeatCtrl(c, w - 70, 220, w - 20, 520, false, s);

            // Bottom bar: back, AUTO, OFF, airflow, defrost, A/C, SYNC
            float by = h - 92, bh = 70, gap = 16, n = 7;
            float bw = (w - 48 - gap * (n - 1)) / n;
            float bx = 24;
            String[] labs = { "", "AUTO", "OFF", "MODE", "DEFROST", "A/C", "SYNC" };
            String[] ic = { "back", "auto", "fan", "seat", "defrost", "ac", "sync" };
            boolean[] actv = {
                    false,
                    s != null && s.auto,
                    s != null && !s.on && s.available,
                    false,
                    s != null && s.frontDefrost,
                    s != null && s.ac,
                    s != null && s.sync
            };
            for (int i = 0; i < 7; i++) {
                float l = bx + i * (bw + gap);
                Ui.tile(c, l, by, l + bw, by + bh, 16, actv[i]);
                if (i == 0) Ui.drawIcon(c, getContext(), "back", l + bw / 2f, by + bh / 2f, 36);
                else {
                    Ui.drawIcon(c, getContext(), ic[i], l + 28, by + bh / 2f, 28);
                    Ui.label(c, labs[i], l + bw / 2f + 10, by + bh / 2f + 8, 18,
                            actv[i] ? Ui.accent() : Ui.TEXT, Paint.Align.CENTER, true);
                }
            }
        }

        private void drawZone(Canvas c, float l, float t, float r, float b, String name, String val) {
            Ui.label(c, name, (l + r) / 2f, t, 20, Ui.MUTED, Paint.Align.CENTER, true);
            // warmer / cooler chevrons (same copper family, no second accent)
            p.setStyle(Paint.Style.FILL);
            p.setColor(Ui.accent());
            Path up = new Path();
            float cx = (l + r) / 2f;
            up.moveTo(cx, t + 16);
            up.lineTo(cx - 28, t + 52);
            up.lineTo(cx + 28, t + 52);
            up.close();
            c.drawPath(up, p);
            Ui.label(c, val, cx, (t + b) / 2f + 24, 84, Ui.TEXT, Paint.Align.CENTER, true);
            p.setColor(Ui.MUTED);
            Path dn = new Path();
            dn.moveTo(cx, b - 16);
            dn.lineTo(cx - 28, b - 52);
            dn.lineTo(cx + 28, b - 52);
            dn.close();
            c.drawPath(dn, p);
        }

        private void drawSeatCtrl(Canvas c, float l, float t, float r, float b, boolean driver, ClimateState s) {
            float mid = (t + b) / 2f;
            Ui.tile(c, l, t, r, mid - 8, 12, s != null && s != null && (driver ? s.driverHeat : s.passHeat) > 0);
            Ui.label(c, "HEAT", (l + r) / 2f, t + 36, 12, Ui.MUTED, Paint.Align.CENTER, true);
            Ui.drawIcon(c, getContext(), "seat", (l + r) / 2f, mid - 50, 32);
            Ui.tile(c, l, mid + 8, r, b, 12, s != null && (driver ? s.driverVent : s.passVent) > 0);
            Ui.label(c, "VENT", (l + r) / 2f, mid + 40, 12, Ui.MUTED, Paint.Align.CENTER, true);
            Ui.drawIcon(c, getContext(), "fan", (l + r) / 2f, b - 50, 32);
        }

        static String ventName(int m) {
            if (m == 1) return "Face";
            if (m == 2) return "Bi-level";
            if (m == 3) return "Floor";
            if (m == 4) return "Floor + Defrost";
            if (m == 5) return "Defrost";
            return "Airflow";
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
            float x = e.getX(), y = e.getY();
            int w = getWidth(), h = getHeight();
            if (Chrome.hitHomeTop(x, y)) { act.finish(); return true; }
            ClimateState s = st();
            boolean on = s != null && s.on;
            int fan = s == null ? lastFan : s.fan;
            int drv = s == null || s.driverF == Integer.MIN_VALUE ? 72 : s.driverF;
            int pas = s == null || s.passF == Integer.MIN_VALUE ? 72 : s.passF;

            // Fan pill
            float pw = 340, px = (w - pw) / 2f, py = 78;
            if (y > py && y < py + 64 && x > px && x < px + pw) {
                if (x < px + pw / 2f) go(CarCmd.fanDown(fan), "Fan");
                else go(CarCmd.fanUp(fan), "Fan");
                return true;
            }
            // Zones
            if (x < 400 && y > 200 && y < 560) {
                if (y < 360) go(CarCmd.tempStep(true, true, drv), "Driver temp");
                else go(CarCmd.tempStep(true, false, drv), "Driver temp");
                return true;
            }
            if (x > w - 400 && y > 200 && y < 560) {
                if (y < 360) go(CarCmd.tempStep(false, true, pas), "Passenger temp");
                else go(CarCmd.tempStep(false, false, pas), "Passenger temp");
                return true;
            }
            // Seat edges
            if (x < 80 && y > 220 && y < 520) {
                boolean heat = y < 370;
                int cur = s == null ? 0 : (heat ? s.driverHeat : s.driverVent);
                go(CarCmd.seatCycle(true, heat, cur), heat ? "Driver heat" : "Driver vent");
                return true;
            }
            if (x > w - 80 && y > 220 && y < 520) {
                boolean heat = y < 370;
                int cur = s == null ? 0 : (heat ? s.passHeat : s.passVent);
                go(CarCmd.seatCycle(false, heat, cur), heat ? "Passenger heat" : "Passenger vent");
                return true;
            }
            // Bottom bar
            if (y > h - 100) {
                float gap = 16, n = 7, bw = (w - 48 - gap * (n - 1)) / n, bx = 24;
                int i = (int) ((x - bx) / (bw + gap));
                if (i < 0) i = 0;
                if (i > 6) i = 6;
                switch (i) {
                    case 0: act.finish(); break;
                    case 1: go(CarCmd.autoToggle(s != null && s.auto), "AUTO"); break;
                    case 2: go(CarCmd.climateOff(), "Climate off"); break;
                    case 3: go(CarCmd.ventCycle(s == null ? 1 : s.ventMode), "Airflow"); break;
                    case 4: go(CarCmd.frontDefrostToggle(s != null && s.frontDefrost), "Defrost"); break;
                    case 5: go(CarCmd.acToggle(s != null && s.ac), "A/C"); break;
                    case 6: go(CarCmd.syncToggle(s != null && s.sync), "SYNC"); break;
                }
                return true;
            }
            // Center seat graphic cycles airflow
            if (Math.abs(x - w / 2f) < 180 && y > 220 && y < 540) {
                go(CarCmd.ventCycle(s == null ? 1 : s.ventMode), "Airflow");
            }
            return true;
        }

        void go(boolean ok, String label) {
            if (!ok) Toast.makeText(getContext(), label + " command unavailable", Toast.LENGTH_SHORT).show();
            invalidate();
        }
    }
}
