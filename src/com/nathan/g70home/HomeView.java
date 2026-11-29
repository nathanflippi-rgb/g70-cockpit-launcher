package com.nathan.g70home;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

final class HomeView extends View {
    static final String[] PAGES = { "Start", "Cockpit", "Cabin & Body", "Performance", "Custom" };
    static final int N = 5;
    static final int CARDS = 5;
    static final String[] CARD_NAMES = { "Weather", "Phone", "Now Playing", "Gauges", "Shortcuts" };

    private final Context ctx;
    private final Handler h = new Handler();
    private final RectF rf = new RectF();
    private int page;
    private float dragX, startX, startY;
    private boolean dragging, cardDrag, drawer;
    private int card;
    private float cardDragX;
    private int drawerPage;
    private long downAt, lastTap;
    private float downX, downY;
    private final List<AppEntry> apps = new ArrayList<AppEntry>();
    private long lapStart, lapAcc, lastLap;
    private boolean lapRun;
    private int laps;
    private final SprintTimer sprint = new SprintTimer();
    private final GEst gest = new GEst();
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cockpitTimer = new RectF();
    private final RectF cockpitTimerReset = new RectF();
    private final RectF cockpitG = new RectF();
    private final RectF cockpitGReset = new RectF();
    private long lastTouch = SystemClock.elapsedRealtime();
    private static final long SAVER_IDLE_MS = 90_000L;

    static final class AppEntry {
        String label, icon, pkg, cls;
        boolean pinned;
        AppEntry(String l, String i, String p, String c, boolean pin) {
            label = l; icon = i; pkg = p; cls = c; pinned = pin;
        }
    }

    HomeView(Context c) { this(c, null); }
    HomeView(Context c, AttributeSet a) {
        super(c, a);
        ctx = c;
        setFocusable(true);
        setClickable(true);
        buildApps();
        sprint.load();
        h.post(pulse);
    }

    private final Runnable pulse = new Runnable() {
        public void run() {
            updateG();
            invalidate();
            h.postDelayed(this, 80);
        }
    };

    void setPage(int p, boolean anim) {
        page = Math.max(0, Math.min(N - 1, p));
        invalidate();
    }

    void refresh() { buildApps(); invalidate(); }
    boolean drawerOpen() { return drawer; }
    void closeDrawer() { drawer = false; invalidate(); }
    void openDrawer() { drawer = true; invalidate(); }
    void bumpTouch() { lastTouch = SystemClock.elapsedRealtime(); if (saverOn()) invalidate(); }


    boolean saverOn() {
        if (Prefs.SAVER_NONE.equals(Prefs.saver())) return false;
        return SystemClock.elapsedRealtime() - lastTouch > SAVER_IDLE_MS;
    }

    private void drawSaver(Canvas c, int w, int h) {
        tickPaint.setColor(0xF007080C);
        c.drawRect(0, 0, w, h, tickPaint);
        String mode = Prefs.saver();
        if (Prefs.SAVER_FRAME.equals(mode)) {
            // Cycle our theme art every 15s.
            String[] ids = { Prefs.WALL_NEBULA, Prefs.WALL_AURORA, Prefs.WALL_MIDNIGHT, Prefs.WALL_COPPER };
            int i = (int) ((SystemClock.elapsedRealtime() / 15000L) % ids.length);
            // Temporarily draw that asset: reuse wallpaper decoder by id
            android.graphics.Bitmap b = frameWall(ids[i]);
            if (b != null) {
                tickPaint.setStyle(android.graphics.Paint.Style.FILL);
                tickPaint.setColor(0xFFFFFFFF);
                rf.set(0, 0, w, h);
                c.drawBitmap(b, null, rf, tickPaint);
                tickPaint.setColor(0x66000000);
                c.drawRect(0, 0, w, h, tickPaint);
            }
            Ui.label(c, Ui.clock(), w / 2f, h - 48, 36, Ui.TEXT, android.graphics.Paint.Align.CENTER, true);
            return;
        }
        if (Prefs.SAVER_ANALOG.equals(mode)) {
            drawAnalog(c, w / 2f, h / 2f, Math.min(w, h) * 0.32f);
            Ui.label(c, Ui.dateLong(), w / 2f, h / 2f + Math.min(w, h) * 0.32f + 48, 28, Ui.MUTED, android.graphics.Paint.Align.CENTER, false);
            return;
        }
        // digital
        Ui.label(c, Ui.clock(), w / 2f, h / 2f + 20, 140, Ui.TEXT, android.graphics.Paint.Align.CENTER, true);
        Ui.label(c, Ui.dateLong(), w / 2f, h / 2f + 110, 32, Ui.MUTED, android.graphics.Paint.Align.CENTER, false);
        Ui.label(c, Prefs.name(), w / 2f, h / 2f - 120, 28, Ui.accent(), android.graphics.Paint.Align.CENTER, false);
    }

    private android.graphics.Bitmap frameWall(String id) {
        String asset = "wall_nebula.png";
        if (Prefs.WALL_AURORA.equals(id)) asset = "wall_aurora.png";
        else if (Prefs.WALL_MIDNIGHT.equals(id)) asset = "wall_midnight.png";
        else if (Prefs.WALL_COPPER.equals(id)) asset = "wall_copper.png";
        android.graphics.Bitmap b = Ui.walls.get("frame:" + asset);
        if (b != null) return b;
        java.io.InputStream in = null;
        try {
            in = ctx.getAssets().open(asset);
            b = android.graphics.BitmapFactory.decodeStream(in);
            if (b != null) Ui.walls.put("frame:" + asset, b);
        } catch (Throwable ignored) {
        } finally {
            if (in != null) try { in.close(); } catch (Throwable ignored) {}
        }
        return b;
    }

    private void drawAnalog(Canvas c, float cx, float cy, float r) {
        tickPaint.setStyle(android.graphics.Paint.Style.STROKE);
        tickPaint.setStrokeWidth(6);
        tickPaint.setColor(0x55FFFFFF);
        c.drawCircle(cx, cy, r, tickPaint);
        tickPaint.setColor(Ui.accent());
        tickPaint.setStrokeWidth(8);
        c.drawCircle(cx, cy, r, tickPaint);
        java.util.Calendar cal = java.util.Calendar.getInstance();
        float sec = cal.get(java.util.Calendar.SECOND);
        float min = cal.get(java.util.Calendar.MINUTE) + sec / 60f;
        float hour = (cal.get(java.util.Calendar.HOUR) % 12) + min / 60f;
        tickPaint.setStyle(android.graphics.Paint.Style.STROKE);
        tickPaint.setStrokeWidth(10);
        tickPaint.setColor(Ui.TEXT);
        hand(c, cx, cy, hour / 12f * 360f - 90, r * 0.5f);
        tickPaint.setStrokeWidth(7);
        hand(c, cx, cy, min / 60f * 360f - 90, r * 0.72f);
        tickPaint.setStrokeWidth(3);
        tickPaint.setColor(Ui.accent());
        hand(c, cx, cy, sec / 60f * 360f - 90, r * 0.82f);
        tickPaint.setStyle(android.graphics.Paint.Style.FILL);
        c.drawCircle(cx, cy, 10, tickPaint);
        tickPaint.setStyle(android.graphics.Paint.Style.FILL);
    }

    private void hand(Canvas c, float cx, float cy, float deg, float len) {
        double a = Math.toRadians(deg);
        c.drawLine(cx, cy, (float) (cx + Math.cos(a) * len), (float) (cy + Math.sin(a) * len), tickPaint);
    }

    boolean onBack() {
        if (drawer) { closeDrawer(); return true; }
        if (page != 0) { setPage(0, true); return true; }
        return false;
    }

    private void buildApps() {
        apps.clear();
        // Pinned first, custom G70 icons. EV only if the package is present.
        pin("Media", "media", null, null);
        pin("Radio", "radio", Stock.RADIO[0], null);
        pin("Navigation", "navi", Stock.NAVI[0], null);
        pin("Phone", "phone", null, null);
        pin("Climate", "climate", null, null);
        pin("Settings", "settings", null, null);
        pin("NEMESIS", "nemesis", Stock.NEMESIS[0], null);
        pin("Profile", "profile", Stock.USER_PROFILE[0], null);
        pin("Weather", "weather", Stock.WEATHER[0], null);
        pin("Voice Memo", "memo", Stock.VOICE_MEMO[0], null);
        if (pkgInstalled("com.hkmc.daudio.app.ev3")) pin("EV", "ev", Stock.EV[0], null);
        pin("Stock Home", "stock", Stock.STOCK_HOME[0], null);
        if (pkgInstalled("com.nathan.hugauges")) pin("HU Gauges", "gauges", Stock.HU_GAUGES[0], null);

        PackageManager pm = ctx.getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN);
        main.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list;
        try { list = pm.queryIntentActivities(main, 0); }
        catch (Throwable t) { list = Collections.emptyList(); }
        ArrayList<AppEntry> extra = new ArrayList<AppEntry>();
        for (int i = 0; i < list.size(); i++) {
            ResolveInfo ri = list.get(i);
            String pkg = ri.activityInfo.packageName;
            String cls = ri.activityInfo.name;
            if ("com.nathan.g70home".equals(pkg)) continue;
            if (alreadyPinned(pkg, cls)) continue;
            CharSequence lab = ri.loadLabel(pm);
            extra.add(new AppEntry(lab == null ? pkg : lab.toString(), "apps", pkg, cls, false));
        }
        Collections.sort(extra, new Comparator<AppEntry>() {
            public int compare(AppEntry a, AppEntry b) { return a.label.compareToIgnoreCase(b.label); }
        });
        apps.addAll(extra);
    }

    private void pin(String label, String icon, String slash, String ignored) {
        String pkg = null, cls = null;
        if (slash != null) {
            int s = slash.indexOf('/');
            pkg = slash.substring(0, s);
            cls = slash.substring(s + 1);
        }
        apps.add(new AppEntry(label, icon, pkg, cls, true));
    }

    private boolean alreadyPinned(String pkg, String cls) {
        for (int i = 0; i < apps.size(); i++) {
            AppEntry e = apps.get(i);
            if (!e.pinned) continue;
            if (pkg != null && pkg.equals(e.pkg)) return true;
        }
        return false;
    }

    private boolean pkgInstalled(String pkg) {
        try { ctx.getPackageManager().getPackageInfo(pkg, 0); return true; }
        catch (Throwable t) { return false; }
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0) return;
        Ui.drawWallpaper(c, ctx, w, h);
        if (drawer) { drawDrawer(c, w, h); return; }
        switch (page) {
            case 0: drawStart(c, w, h); break;
            case 1: drawCockpit(c, w, h); break;
            case 2: drawCabin(c, w, h); break;
            case 3: drawPerf(c, w, h); break;
            default: drawCustom(c, w, h); break;
        }
        drawPageDots(c, w, h);
        drawDock(c, w, h);
    }

    private void drawPageDots(Canvas c, int w, int h) {
        float cx = w / 2f, y = h - 96;
        for (int i = 0; i < N; i++) {
            tickPaint.setColor(i == page ? Ui.accent() : 0x66FFFFFF);
            c.drawCircle(cx + (i - 2) * 22, y, i == page ? 6 : 4, tickPaint);
        }
    }

    /** Persistent dock: Phone, Media, All Apps, NEMESIS Manager. */
    static final String[] DOCK_ICONS = { "phone", "media", "apps", "nemesis" };
    static final String[] DOCK_LABELS = { "Phone", "Media", "All Apps", "NEMESIS" };

    private void drawDock(Canvas c, int w, int h) {
        float top = h - 72;
        float slot = w / 4f;
        tickPaint.setColor(0xCC07080C);
        c.drawRect(0, top, w, h, tickPaint);
        for (int i = 0; i < 4; i++) {
            float cx = slot * i + slot / 2f;
            Ui.drawIcon(c, ctx, DOCK_ICONS[i], cx, top + 24, 36);
            Ui.label(c, DOCK_LABELS[i], cx, h - 8, 14, Ui.MUTED, Paint.Align.CENTER, false);
        }
    }

    /** @return true if the tap was on the dock. */
    private boolean tapDock(float x, float y, int w, int h) {
        if (y < h - 76) return false;
        int i = (int) (x / (w / 4f));
        if (i < 0) i = 0;
        if (i > 3) i = 3;
        if (i == 0) {
            // Stock Bluetooth phone (DialtactsActivity on com.hkmc.bluetooth)
            Stock.openOrToast(ctx, Stock.DIALER, "Phone");
        } else if (i == 1) {
            // Stock media-source gate (MediaGateActivity)
            if (!Stock.open(ctx, Stock.MEDIA_GATE))
                Stock.openOrToast(ctx, Stock.RADIO, "Media");
        } else if (i == 2) {
            drawer = true;
            invalidate();
        } else {
            Stock.openOrToast(ctx, Stock.NEMESIS, "NEMESIS Manager");
        }
        return true;
    }

    // ---------------- Start ----------------
    private void drawStart(Canvas c, int w, int h) {
        Live live = Live.get();
        Ui.label(c, Ui.greeting(Prefs.name()), 72, 200, 42, Ui.TEXT, Paint.Align.LEFT, false);
        Ui.label(c, Ui.clock(), 72, 360, 120, Ui.TEXT, Paint.Align.LEFT, true);
        Ui.label(c, Ui.dateLong(), 72, 430, 34, Ui.MUTED, Paint.Align.LEFT, false);

        float l = 820, t = 90, r = w - 48, b = h - 120;
        Ui.card(c, l, t, r, b, 28);
        drawCard(c, live, l, t, r, b);
        // card dots
        float ccx = (l + r) / 2f, cy = b - 28;
        for (int i = 0; i < CARDS; i++) {
            tickPaint.setColor(i == card ? Ui.accent() : 0x55FFFFFF);
            c.drawCircle(ccx + (i - 2) * 18, cy, i == card ? 5 : 3.5f, tickPaint);
        }
    }

    private void drawCard(Canvas c, Live live, float l, float t, float r, float b) {
        float cx = (l + r) / 2f;
        float midY = (t + b) / 2f - 10;
        if (card == 0) {
            Ui.drawIcon(c, ctx, "weather", cx, midY - 110, 96);
            String temp = live == null ? "—" : live.weather.tempLabel(Prefs.useFahrenheit());
            String cond = live == null || !live.weather.available ? "Unavailable" : live.weather.condition;
            String place = live == null ? "—" : live.weather.place;
            Ui.label(c, temp, cx, midY + 10, 72, Ui.TEXT, Paint.Align.CENTER, true);
            Ui.label(c, cond, cx, midY + 70, 32, Ui.TEXT, Paint.Align.CENTER, false);
            Ui.label(c, place, cx, midY + 114, 24, Ui.MUTED, Paint.Align.CENTER, false);
            if (live != null && !live.weather.available) {
                Ui.label(c, "Weather unavailable", cx, midY + 150, 18, Ui.MUTED, Paint.Align.CENTER, false);
            }
        } else if (card == 1) {
            Ui.drawIcon(c, ctx, "carplay", cx, midY - 110, 96);
            String n = live == null ? "—" : live.bt.name;
            Ui.label(c, n, cx, midY + 10, 36, Ui.TEXT, Paint.Align.CENTER, true);
            Ui.label(c, live != null && live.bt.connected ? "Connected — tap for CarPlay / AA" : "Tap for CarPlay or Android Auto",
                    cx, midY + 70, 22, Ui.MUTED, Paint.Align.CENTER, false);
        } else if (card == 2) {
            Ui.drawIcon(c, ctx, "media", cx, midY - 110, 96);
            String title = live == null || !live.now.available ? "Nothing playing" : live.now.title;
            String artist = live == null ? "" : live.now.artist;
            Ui.label(c, title, cx, midY + 10, 34, Ui.TEXT, Paint.Align.CENTER, true);
            if (artist.length() > 0) Ui.label(c, artist, cx, midY + 56, 22, Ui.MUTED, Paint.Align.CENTER, false);
            if (live == null || !live.now.available) {
                Ui.label(c, "Metadata unavailable on this HU (API 19)", cx, midY + 110, 18, Ui.MUTED, Paint.Align.CENTER, false);
            }
        } else if (card == 3) {
            if (live == null) {
                Ui.label(c, "Gauges unavailable", cx, midY, 28, Ui.MUTED, Paint.Align.CENTER, false);
                return;
            }
            Ui.label(c, live.speedLabel(), cx, midY - 20, 92, Ui.TEXT, Paint.Align.CENTER, true);
            Ui.label(c, live.speedUnit(), cx, midY + 30, 24, Ui.MUTED, Paint.Align.CENTER, false);
            Ui.label(c, "Gear  " + live.gearLabel() + "    Throttle  " + live.throttleLabel(),
                    cx, midY + 100, 28, Ui.TEXT, Paint.Align.CENTER, false);
        } else {
            // Shortcuts to Performance / Custom
            float tw = (r - l - 80) / 2f;
            float tl = l + 30, tt = t + 80, tb = b - 80;
            Ui.tile(c, tl, tt, tl + tw, tb, 22, false);
            Ui.drawIcon(c, ctx, "perf", tl + tw / 2f, (tt + tb) / 2f - 24, 72);
            Ui.label(c, "Performance", tl + tw / 2f, (tt + tb) / 2f + 50, 26, Ui.TEXT, Paint.Align.CENTER, true);
            float tl2 = r - 30 - tw;
            Ui.tile(c, tl2, tt, tl2 + tw, tb, 22, false);
            Ui.drawIcon(c, ctx, "button", tl2 + tw / 2f, (tt + tb) / 2f - 24, 72);
            Ui.label(c, "Custom", tl2 + tw / 2f, (tt + tb) / 2f + 50, 26, Ui.TEXT, Paint.Align.CENTER, true);
        }
    }

    // ---------------- Cockpit ----------------
    private void drawCockpit(Canvas c, int w, int h) {
        Live live = Live.get();
        Ui.label(c, "Cockpit", 56, 56, 36, Ui.TEXT, Paint.Align.LEFT, true);
        Ui.label(c, Ui.dateShort() + "   " + Ui.clockShort(), w - 56, 56, 24, Ui.MUTED, Paint.Align.RIGHT, false);
        String spd = live == null ? "—" : live.speedLabel();
        String unit = live == null ? "" : live.speedUnit();
        String gear = live == null ? "—" : live.gearLabel();
        String mode = live == null ? "—" : live.driveMode();
        String thr = live == null ? "—" : live.throttleLabel();
        String brk = "—";
        if (live != null && !Double.isNaN(live.sample.v(Sig.BRAKE))) brk = Math.round(live.sample.v(Sig.BRAKE)) + "%";
        float[] xs = { 48, 504, 960, 1416 };
        float top = 80, th = 168, tw = 432;
        cell(c, xs[0], top, xs[0] + tw, top + th, "SPEED", spd, unit);
        cell(c, xs[1], top, xs[1] + tw, top + th, "GEAR", gear, mode);
        cell(c, xs[2], top, xs[2] + tw, top + th, "THROTTLE", thr, "");
        cell(c, xs[3], top, xs[3] + tw, top + th, "BRAKE", brk, "");

        // Slim metrics strip — keeps 12V / odo / outside / steer without crowding the timers
        float barT = 260, barB = 308;
        Ui.card(c, 48, barT, w - 48, barB, 14);
        String bat = dash(live, Sig.BAT12, "V", 1);
        String odo = dash(live, Sig.ODO, "mi", 0);
        String out = live == null || Double.isNaN(live.sample.v(Sig.OUTTEMP)) ? "—"
                : (Prefs.useFahrenheit() ? Math.round(live.sample.v(Sig.OUTTEMP)) + "°F"
                : Math.round((live.sample.v(Sig.OUTTEMP) - 32) * 5 / 9) + "°C");
        String st = dash(live, Sig.STEER, "°", 0);
        float midY = (barT + barB) / 2f + 7;
        float colW = (w - 96) / 4f;
        slim(c, 48 + colW * 0, midY, colW, "12V", bat);
        slim(c, 48 + colW * 1, midY, colW, "ODO", odo);
        slim(c, 48 + colW * 2, midY, colW, "OUT", out);
        slim(c, 48 + colW * 3, midY, colW, "STEER", st);

        float cardT = 324, cardB = h - 120;
        float mid = w / 2f;
        cockpitTimer.set(48, cardT, mid - 12, cardB);
        cockpitG.set(mid + 12, cardT, w - 48, cardB);
        drawSprintCard(c, cockpitTimer);
        drawGBall(c, cockpitG);
    }

    private void slim(Canvas c, float x, float y, float w, String k, String v) {
        Ui.label(c, k, x + 24, y, 16, Ui.MUTED, Paint.Align.LEFT, true);
        Ui.label(c, v, x + w - 24, y, 20, Ui.TEXT, Paint.Align.RIGHT, true);
    }

    private void drawSprintCard(Canvas c, RectF box) {
        Ui.card(c, box.left, box.top, box.right, box.bottom, 22);
        float cx = box.centerX();
        Ui.label(c, "0–60", cx, box.top + 36, 18, Ui.MUTED, Paint.Align.CENTER, true);
        String main = sprint.mainLabel();
        int mainColor = sprint.state == SprintTimer.RUN60 || sprint.state == SprintTimer.RUN130 ? Ui.accent() : Ui.TEXT;
        Ui.label(c, main, cx, box.top + 118, 64, mainColor, Paint.Align.CENTER, true);
        String unit = sprint.state == SprintTimer.NO_SPEED ? "" : "s";
        String status = sprint.statusLabel();
        Ui.label(c, (unit.length() == 0 ? status : status + "  ·  " + unit), cx, box.top + 152, 18, Ui.MUTED, Paint.Align.CENTER, false);

        float y = box.top + 196;
        Ui.label(c, "Last  " + SprintTimer.fmt(sprint.last60) + " s", cx - 160, y, 20, Ui.TEXT, Paint.Align.CENTER, false);
        Ui.label(c, "Best  " + SprintTimer.fmt(sprint.best60) + " s", cx + 160, y, 20, Ui.accent(), Paint.Align.CENTER, false);
        y += 32;
        Ui.label(c, "60–130  " + SprintTimer.fmt(sprint.state == SprintTimer.RUN130 ? sprint.live130 : sprint.last130)
                + " s    Best  " + SprintTimer.fmt(sprint.best130) + " s",
                cx, y, 18, Ui.MUTED, Paint.Align.CENTER, false);

        Ui.label(c, "HU speed, est.", box.left + 24, box.bottom - 22, 16, Ui.MUTED, Paint.Align.LEFT, false);
        cockpitTimerReset.set(box.right - 140, box.bottom - 52, box.right - 16, box.bottom - 12);
        Ui.tile(c, cockpitTimerReset.left, cockpitTimerReset.top, cockpitTimerReset.right, cockpitTimerReset.bottom, 12, false);
        Ui.label(c, "Reset", cockpitTimerReset.centerX(), cockpitTimerReset.centerY() + 7, 16, Ui.TEXT, Paint.Align.CENTER, true);
    }

    private void drawGBall(Canvas c, RectF box) {
        Ui.card(c, box.left, box.top, box.right, box.bottom, 22);
        Ui.label(c, "G-FORCE EST", box.centerX(), box.top + 36, 18, Ui.MUTED, Paint.Align.CENTER, true);

        float cy = box.top + 36 + (box.height() - 36 - 52) / 2f;
        float R = Math.min(84, (box.height() - 120) / 2f);
        float cx = box.left + 36 + R + 20;
        // 1.0 g circle, 0.5 g inner, crosshairs. Scale is 1.0 g = R.
        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeWidth(2f);
        tickPaint.setColor(0x44CBD5E1);
        c.drawCircle(cx, cy, R, tickPaint);
        tickPaint.setColor(0x33CBD5E1);
        c.drawCircle(cx, cy, R * 0.5f, tickPaint);
        c.drawLine(cx - R, cy, cx + R, cy, tickPaint);
        c.drawLine(cx, cy - R, cx, cy + R, tickPaint);
        tickPaint.setStyle(Paint.Style.FILL);
        tickPaint.setColor(0x66FFFFFF);
        c.drawCircle(cx, cy, 4, tickPaint);

        if (gest.ok) {
            // +long (accel) is up, −long (brake) is down, +lat is right
            float scale = 1.0f;
            float dx = (float) (gest.latSm / scale) * R;
            float dy = (float) (-gest.longSm / scale) * R;
            float dist = (float) Math.hypot(dx, dy);
            if (dist > R && dist > 0) { dx *= R / dist; dy *= R / dist; }
            tickPaint.setColor(Ui.accent());
            c.drawCircle(cx + dx, cy + dy, 10, tickPaint);
        } else {
            Ui.label(c, "—", cx, cy + 8, 22, Ui.MUTED, Paint.Align.CENTER, false);
        }

        float tx = cx + R + 48;
        float ty = cy - 46;
        peakLine(c, tx, ty, "ACC", gest.ok ? String.format(java.util.Locale.US, "+%.2f", gest.peakAccel) : "—");
        peakLine(c, tx, ty + 36, "BRK", gest.ok ? String.format(java.util.Locale.US, "%.2f", gest.peakBrake) : "—");
        peakLine(c, tx, ty + 72, "LAT", gest.ok ? String.format(java.util.Locale.US, "%.2f", gest.peakLat) : "—");

        Ui.label(c, "EST · speed & steering", box.left + 24, box.bottom - 22, 16, Ui.MUTED, Paint.Align.LEFT, false);
        cockpitGReset.set(box.right - 140, box.bottom - 52, box.right - 16, box.bottom - 12);
        Ui.tile(c, cockpitGReset.left, cockpitGReset.top, cockpitGReset.right, cockpitGReset.bottom, 12, false);
        Ui.label(c, "Reset", cockpitGReset.centerX(), cockpitGReset.centerY() + 7, 16, Ui.TEXT, Paint.Align.CENTER, true);
    }

    private void peakLine(Canvas c, float x, float y, String k, String v) {
        Ui.label(c, k, x, y, 16, Ui.MUTED, Paint.Align.LEFT, true);
        Ui.label(c, v, x + 170, y, 24, Ui.TEXT, Paint.Align.RIGHT, true);
    }

    private String dash(Live live, int sig, String unit, int dec) {
        if (live == null) return "—";
        double v = live.sample.v(sig);
        if (Double.isNaN(v)) return "—";
        if (dec == 0) return Math.round(v) + (unit.length() == 0 ? "" : " " + unit);
        return String.format(java.util.Locale.US, "%." + dec + "f %s", v, unit);
    }

    private void cell(Canvas c, float l, float t, float r, float b, String k, String v, String sub) {
        Ui.card(c, l, t, r, b, 22);
        Ui.label(c, k, (l + r) / 2f, t + 48, 18, Ui.MUTED, Paint.Align.CENTER, true);
        Ui.label(c, v, (l + r) / 2f, t + ((b - t) / 2f) + 20, 56, Ui.TEXT, Paint.Align.CENTER, true);
        if (sub != null && sub.length() > 0)
            Ui.label(c, sub, (l + r) / 2f, b - 28, 20, Ui.accent(), Paint.Align.CENTER, false);
    }

    // ---------------- Cabin ----------------
    private void drawCabin(Canvas c, int w, int h) {
        Live live = Live.get();
        Ui.label(c, "Cabin & Body", 56, 56, 36, Ui.TEXT, Paint.Align.LEFT, true);
        Ui.label(c, Ui.clockShort(), w - 56, 56, 24, Ui.MUTED, Paint.Align.RIGHT, false);
        ClimateState cl = live == null ? null : live.climate;
        String d = cl == null ? "—" : cl.driverLabel() + "°";
        String p = cl == null ? "—" : cl.passLabel() + "°";
        String fan = cl == null ? "—" : cl.fanLabel();
        String auto = cl != null && cl.auto ? "AUTO" : "MANUAL";
        float[] xs = { 48, 504, 960, 1416 };
        float top = 90, th = 250, tw = 432;
        cell(c, xs[0], top, xs[0] + tw, top + th, "DRIVER TEMP", d, auto);
        cell(c, xs[1], top, xs[1] + tw, top + th, "PASSENGER", p, cl != null && cl.sync ? "SYNC" : "");
        cell(c, xs[2], top, xs[2] + tw, top + th, "FAN", fan, cl != null && cl.ac ? "A/C" : "");
        cell(c, xs[3], top, xs[3] + tw, top + th, "CLIMATE", cl != null && cl.on ? "ON" : (cl != null && cl.available ? "OFF" : "—"), "");
        // shortcut tiles
        float top2 = 370, tw2 = 432, th2 = 210;
        cabinTile(c, xs[0], top2, xs[0] + tw2, top2 + th2, "climate", "Climate");
        cabinTile(c, xs[1], top2, xs[1] + tw2, top2 + th2, "seat", "Seats");
        cabinTile(c, xs[2], top2, xs[2] + tw2, top2 + th2, "vehicle", "Vehicle");
        cabinTile(c, xs[3], top2, xs[3] + tw2, top2 + th2, "settings", "Setup");
    }

    private void cabinTile(Canvas c, float l, float t, float r, float b, String icon, String label) {
        Ui.tile(c, l, t, r, b, 22, false);
        Ui.drawIcon(c, ctx, icon, (l + r) / 2f, (t + b) / 2f - 16, 72);
        Ui.label(c, label, (l + r) / 2f, b - 28, 24, Ui.TEXT, Paint.Align.CENTER, true);
    }

    // ---------------- Performance ----------------
    private void drawPerf(Canvas c, int w, int h) {
        Live live = Live.get();
        Ui.label(c, "Performance", 56, 56, 36, Ui.TEXT, Paint.Align.LEFT, true);
        Ui.label(c, live == null ? "" : live.driveMode(), w - 56, 56, 24, Ui.accent(), Paint.Align.RIGHT, true);
        boolean ready = live != null && live.launchReady();
        String lr = live == null ? "Unavailable" : live.launchStatus();
        float l = 48, t = 90, r = 632, b = 340;
        Ui.tile(c, l, t, r, b, 22, ready);
        Ui.label(c, "LAUNCH READY", (l + r) / 2f, t + 48, 18, Ui.MUTED, Paint.Align.CENTER, true);
        Ui.label(c, ready ? "READY" : "STANDBY", (l + r) / 2f, t + 130, 52, ready ? Ui.accent() : Ui.TEXT, Paint.Align.CENTER, true);
        Ui.label(c, lr, (l + r) / 2f, t + 180, 20, Ui.MUTED, Paint.Align.CENTER, false);
        Ui.label(c, "No Activate — G70 LC is brake + throttle in Sport", (l + r) / 2f, b - 28, 16, Ui.MUTED, Paint.Align.CENTER, false);

        float l2 = 656;
        Ui.card(c, l2, t, 1240, b, 22);
        Ui.label(c, "LAP TIMER", 948, t + 48, 18, Ui.MUTED, Paint.Align.CENTER, true);
        Ui.label(c, lapText(), 948, t + 130, 56, Ui.TEXT, Paint.Align.CENTER, true);
        Ui.label(c, laps == 0 ? "Start  •  Lap  •  Stop  •  Reset" : ("Laps " + laps + "   last " + fmt(lastLap)),
                948, t + 200, 18, Ui.MUTED, Paint.Align.CENTER, false);
        // buttons
        drawMini(c, 680, 268, 800, 322, "Start");
        drawMini(c, 820, 268, 940, 322, "Lap");
        drawMini(c, 960, 268, 1080, 322, "Stop");
        drawMini(c, 1100, 268, 1220, 322, "Reset");

        float l3 = 1264;
        Ui.card(c, l3, t, w - 48, b, 22);
        Ui.label(c, "G-FORCE EST", (l3 + w - 48) / 2f, t + 48, 18, Ui.MUTED, Paint.Align.CENTER, true);
        String gtxt = gest.ok
                ? String.format(java.util.Locale.US, "%+.2f / %+.2f g", gest.longSm, gest.latSm)
                : "—";
        Ui.label(c, gtxt,
                (l3 + w - 48) / 2f, t + 140, 40, Ui.TEXT, Paint.Align.CENTER, true);
        Ui.label(c, "Estimated from speed & steering", (l3 + w - 48) / 2f, b - 32, 16, Ui.MUTED, Paint.Align.CENTER, false);

        float top2 = 364;
        unavail(c, 48, top2, 504, 620, "OIL TEMP", "UNAVAILABLE");
        unavail(c, 528, top2, 984, 620, "COOLANT", "UNAVAILABLE");
        unavail(c, 1008, top2, 1464, 620, "RPM", "UNAVAILABLE");
        cabinTile(c, 1488, top2, w - 48, 620, "gauges", "HU Gauges");
    }

    private void unavail(Canvas c, float l, float t, float r, float b, String k, String v) {
        Ui.card(c, l, t, r, b, 22);
        Ui.label(c, k, (l + r) / 2f, t + 48, 18, Ui.MUTED, Paint.Align.CENTER, true);
        Ui.label(c, v, (l + r) / 2f, (t + b) / 2f + 16, 28, Ui.MUTED, Paint.Align.CENTER, true);
        Ui.label(c, "Not on this HU bus", (l + r) / 2f, b - 28, 16, 0x88FFFFFF, Paint.Align.CENTER, false);
    }

    private void drawMini(Canvas c, float l, float t, float r, float b, String s) {
        Ui.tile(c, l, t, r, b, 12, false);
        Ui.label(c, s, (l + r) / 2f, (t + b) / 2f + 8, 18, Ui.TEXT, Paint.Align.CENTER, true);
    }

    private String lapText() {
        long ms = lapAcc;
        if (lapRun) ms += SystemClock.elapsedRealtime() - lapStart;
        return fmt(ms);
    }

    private static String fmt(long ms) {
        if (ms < 0) ms = 0;
        int cs = (int) ((ms / 10) % 100);
        int s = (int) ((ms / 1000) % 60);
        int m = (int) (ms / 60000);
        return String.format(java.util.Locale.US, "%d:%02d:%02d", m, s, cs);
    }

    private void updateG() {
        Live live = Live.get();
        long now = SystemClock.elapsedRealtimeNanos();
        double mph = live == null ? Double.NaN : live.sample.v(Sig.SPEED);
        double steer = live == null ? Double.NaN : live.sample.v(Sig.STEER);
        double wb = live == null ? 2.835 : live.calib.wheelbaseM;
        double ratio = live == null ? 12.9f : live.calib.steerRatio;
        // Timer always uses HU vehicle speed (Sig.SPEED), never GPS.
        sprint.tick(mph, now);
        gest.tick(mph, steer, wb, ratio, now);
    }

    // ---------------- Custom ----------------
    private void drawCustom(Canvas c, int w, int h) {
        Ui.label(c, "Custom", 56, 56, 36, Ui.TEXT, Paint.Align.LEFT, true);
        Ui.label(c, "Shortcuts", w - 56, 56, 24, Ui.MUTED, Paint.Align.RIGHT, false);
        String[][] tiles = {
                { "gauges", "HU Gauges" },
                { "vehicle", "Vehicle Settings" },
                { "media", "Media" },
                { "climate", "Climate" },
                { "phone", "Phone" },
                { "navi", "Navigation" },
                { "settings", "Setup" },
                { "stock", "Stock Home" }
        };
        float pad = 36, gap = 24;
        float tw = (w - pad * 2 - gap * 3) / 4f;
        float th = 230;
        float y0 = 110;
        for (int i = 0; i < 8; i++) {
            int col = i % 4, row = i / 4;
            float l = pad + col * (tw + gap);
            float t = y0 + row * (th + gap);
            Ui.tile(c, l, t, l + tw, t + th, 22, false);
            Ui.drawIcon(c, ctx, tiles[i][0], l + tw / 2f, t + th / 2f - 16, 72);
            Ui.label(c, tiles[i][1], l + tw / 2f, t + th - 32, 22, Ui.TEXT, Paint.Align.CENTER, true);
        }
    }

    // ---------------- Drawer ----------------
    private void drawDrawer(Canvas c, int w, int h) {
        tickPaint.setColor(0xCC07080C);
        c.drawRect(0, 0, w, h, tickPaint);
        Ui.label(c, "Apps", 56, 56, 36, Ui.TEXT, Paint.Align.LEFT, true);
        Ui.drawIcon(c, ctx, "back", w - 56, 44, 44); // close X uses back-style; also a literal close
        Ui.label(c, "✕", w - 56, 56, 36, Ui.TEXT, Paint.Align.CENTER, true);

        int per = 8;
        int pages = Math.max(1, (apps.size() + per - 1) / per);
        if (drawerPage >= pages) drawerPage = pages - 1;
        int start = drawerPage * per;
        float padX = 80, padY = 100, gapX = 36, gapY = 28;
        float tw = (w - padX * 2 - gapX * 3) / 4f;
        float th = (h - padY - 90 - gapY) / 2f;
        for (int i = 0; i < per; i++) {
            int idx = start + i;
            if (idx >= apps.size()) break;
            AppEntry e = apps.get(idx);
            int col = i % 4, row = i / 4;
            float l = padX + col * (tw + gapX);
            float t = padY + row * (th + gapY);
            Ui.tile(c, l, t, l + tw, t + th, 24, false);
            Ui.drawIcon(c, ctx, e.icon, l + tw / 2f, t + th / 2f - 18, 80);
            Ui.label(c, e.label, l + tw / 2f, t + th - 28, 22, Ui.TEXT, Paint.Align.CENTER, true);
        }
        float cx = w / 2f, y = h - 36;
        for (int i = 0; i < pages; i++) {
            tickPaint.setColor(i == drawerPage ? Ui.accent() : 0x66FFFFFF);
            c.drawCircle(cx + (i - (pages - 1) / 2f) * 18, y, i == drawerPage ? 5 : 3.5f, tickPaint);
        }
    }

    // ---------------- Touch ----------------
    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        int w = getWidth(), h = getHeight();
        int act = e.getActionMasked();
        if (act == MotionEvent.ACTION_DOWN) {
            lastTouch = SystemClock.elapsedRealtime();
            dragging = false; cardDrag = false;
            startX = downX = x; startY = downY = y; downAt = SystemClock.elapsedRealtime();
            if (saverOn()) { invalidate(); return true; }
            return true;
        }
        if (act == MotionEvent.ACTION_MOVE) {
            float dx = x - startX, dy = y - startY;
            if (!dragging && Math.hypot(dx, dy) > 24) {
                dragging = true;
                if (!drawer && page == 0 && downX > 800 && downY > 80 && downY < h - 120 && Math.abs(dx) > Math.abs(dy))
                    cardDrag = true;
            }
            return true;
        }
        if (act != MotionEvent.ACTION_UP && act != MotionEvent.ACTION_CANCEL) return true;
        float dx = x - startX, dy = y - startY;
        long held = SystemClock.elapsedRealtime() - downAt;
        if (held > 900 && Math.hypot(dx, dy) < 24) {
            // Long-press fallback: stock home
            Stock.openStockHome(ctx);
            return true;
        }
        if (dragging) {
            if (drawer) {
                if (dx < -80) drawerPage++;
                else if (dx > 80) drawerPage = Math.max(0, drawerPage - 1);
                if (dy > 80) closeDrawer();
                invalidate();
                return true;
            }
            if (cardDrag) {
                if (dx < -60) card = Math.min(CARDS - 1, card + 1);
                else if (dx > 60) card = Math.max(0, card - 1);
                invalidate();
                return true;
            }
            if (dy < -80 && y < 200 || (startY > h - 90 && dy < -50)) {
                drawer = true; invalidate(); return true;
            }
            if (dx < -80) setPage(page + 1, true);
            else if (dx > 80) setPage(page - 1, true);
            return true;
        }
        // tap
        if (drawer) {
            if (y < 80 && x > w - 110) { closeDrawer(); return true; }
            tapDrawer(x, y, w, h);
            return true;
        }
        if (tapDock(x, y, w, h)) return true;
        if (page == 0) tapStart(x, y, w, h);
        else if (page == 1) tapCockpit(x, y);
        else if (page == 2) tapCabin(x, y, w, h);
        else if (page == 3) tapPerf(x, y, w, h);
        else if (page == 4) tapCustom(x, y, w, h);
        return true;
    }

    private void tapCockpit(float x, float y) {
        if (cockpitTimerReset.contains(x, y)) { sprint.reset(); invalidate(); return; }
        if (cockpitGReset.contains(x, y)) { gest.resetPeaks(); invalidate(); }
    }

    private void tapStart(float x, float y, int w, int h) {
        if (x > 820 && y > 90 && y < h - 120) {
            if (card == 0) Stock.openOrToast(ctx, Stock.WEATHER, "Weather");
            else if (card == 1) {
                if (!Stock.open(ctx, Stock.CARPLAY)) Stock.openOrToast(ctx, Stock.ANDROID_AUTO, "CarPlay / Android Auto");
            } else if (card == 2) ctx.startActivity(new Intent(ctx, MediaActivity.class));
            else if (card == 4) {
                float mid = (820 + w - 48) / 2f;
                setPage(x < mid ? 3 : 4, true);
            }
        }
    }

    private void tapCabin(float x, float y, int w, int h) {
        if (y < 370) {
            ctx.startActivity(new Intent(ctx, ClimateActivity.class));
            return;
        }
        int col = (int) ((x - 48) / 456);
        if (col <= 0 || col == 1) ctx.startActivity(new Intent(ctx, ClimateActivity.class));
        else if (col == 2) Stock.openOrToast(ctx, Stock.VEHICLE, "Vehicle Settings");
        else ctx.startActivity(new Intent(ctx, SetupActivity.class));
    }

    private void tapPerf(float x, float y, int w, int h) {
        // lap buttons
        if (y > 268 && y < 322 && x > 680 && x < 1220) {
            if (x < 800) { if (!lapRun) { lapRun = true; lapStart = SystemClock.elapsedRealtime(); } }
            else if (x < 940) { if (lapRun) { lastLap = SystemClock.elapsedRealtime() - lapStart; lapAcc += lastLap; lapStart = SystemClock.elapsedRealtime(); laps++; } }
            else if (x < 1080) { if (lapRun) { lapAcc += SystemClock.elapsedRealtime() - lapStart; lapRun = false; } }
            else { lapRun = false; lapAcc = 0; lastLap = 0; laps = 0; }
            invalidate();
            return;
        }
        if (x > 1488 && y > 364) Stock.openOrToast(ctx, Stock.HU_GAUGES, "HU Gauges");
    }

    private void tapCustom(float x, float y, int w, int h) {
        float pad = 36, gap = 24;
        float tw = (w - pad * 2 - gap * 3) / 4f;
        float th = 230, y0 = 110;
        if (y < y0) return;
        int col = (int) ((x - pad) / (tw + gap));
        int row = (int) ((y - y0) / (th + gap));
        int i = row * 4 + col;
        if (col < 0 || col > 3 || row < 0 || row > 1) return;
        switch (i) {
            case 0: Stock.openOrToast(ctx, Stock.HU_GAUGES, "HU Gauges"); break;
            case 1: Stock.openOrToast(ctx, Stock.VEHICLE, "Vehicle Settings"); break;
            case 2: ctx.startActivity(new Intent(ctx, MediaActivity.class)); break;
            case 3: ctx.startActivity(new Intent(ctx, ClimateActivity.class)); break;
            case 4: ctx.startActivity(new Intent(ctx, PhoneActivity.class)); break;
            case 5: ctx.startActivity(new Intent(ctx, NavActivity.class)); break;
            case 6: ctx.startActivity(new Intent(ctx, SetupActivity.class)); break;
            case 7: Stock.openStockHome(ctx); break;
        }
    }

    private void tapDrawer(float x, float y, int w, int h) {
        int per = 8;
        int start = drawerPage * per;
        float padX = 80, padY = 100, gapX = 36, gapY = 28;
        float tw = (w - padX * 2 - gapX * 3) / 4f;
        float th = (h - padY - 90 - gapY) / 2f;
        if (y < padY) return;
        int col = (int) ((x - padX) / (tw + gapX));
        int row = (int) ((y - padY) / (th + gapY));
        if (col < 0 || col > 3 || row < 0 || row > 1) return;
        int idx = start + row * 4 + col;
        if (idx >= apps.size()) return;
        launchApp(apps.get(idx));
    }

    private void launchApp(AppEntry e) {
        if ("Media".equals(e.label)) { ctx.startActivity(new Intent(ctx, MediaActivity.class)); return; }
        if ("Phone".equals(e.label)) { ctx.startActivity(new Intent(ctx, PhoneActivity.class)); return; }
        if ("Climate".equals(e.label)) { ctx.startActivity(new Intent(ctx, ClimateActivity.class)); return; }
        if ("Settings".equals(e.label)) { ctx.startActivity(new Intent(ctx, SetupActivity.class)); return; }
        if ("NEMESIS".equals(e.label)) { Stock.openOrToast(ctx, Stock.NEMESIS, "NEMESIS Manager"); return; }
        if ("Navigation".equals(e.label)) { ctx.startActivity(new Intent(ctx, NavActivity.class)); return; }
        if ("Stock Home".equals(e.label)) { Stock.openStockHome(ctx); return; }
        if (e.pkg != null && e.cls != null) {
            if (Stock.openOne(ctx, e.pkg + "/" + e.cls)) return;
        }
        if (e.pkg != null) { Stock.openPackage(ctx, e.pkg); return; }
        Toast.makeText(ctx, e.label + " is not available", Toast.LENGTH_SHORT).show();
    }
}
