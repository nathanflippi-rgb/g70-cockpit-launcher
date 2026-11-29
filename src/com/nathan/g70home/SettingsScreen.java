package com.nathan.g70home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;

/** Shared G70-styled scrollable settings list (heading, radio, swatch, info, note, action). */
final class SettingsScreen extends View {
    static final class Row {
        static final int HEADING = 0, RADIO = 1, SWATCH = 2, INFO = 3, NOTE = 4, ACTION = 5, TOGGLE = 6;
        final int kind;
        final String title, sub;
        final int color;
        boolean on;
        final Runnable tap;
        float y, b;

        Row(int kind, String title, String sub, int color, boolean on, Runnable tap) {
            this.kind = kind; this.title = title; this.sub = sub; this.color = color; this.on = on; this.tap = tap;
        }
        static Row heading(String t) { return new Row(HEADING, t, null, 0, false, null); }
        static Row radio(String t, boolean on, Runnable tap) { return new Row(RADIO, t, null, 0, on, tap); }
        static Row swatch(String t, int color, boolean on, Runnable tap) { return new Row(SWATCH, t, null, color, on, tap); }
        static Row info(String t, String v) { return new Row(INFO, t, v, 0, false, null); }
        static Row note(String t) { return new Row(NOTE, t, null, 0, false, null); }
        static Row action(String t, String sub, Runnable tap) { return new Row(ACTION, t, sub, 0, false, tap); }
        static Row toggle(String t, boolean on, Runnable tap) { return new Row(TOGGLE, t, null, 0, on, tap); }
    }

    interface Model { void build(ArrayList<Row> rows); }

    final ArrayList<Row> rows = new ArrayList<Row>();
    final Model model;
    final String title;
    float scroll, lastY;
    boolean dragging;
    final android.app.Activity act;

    SettingsScreen(android.app.Activity a, String title, Model model) {
        super(a);
        this.act = a;
        this.title = title;
        this.model = model;
        rebuild();
    }

    void rebuild() {
        rows.clear();
        model.build(rows);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        Ui.drawWallpaper(c, getContext(), w, h);
        Chrome.header(c, getContext(), w, title, true);
        Chrome.footerBackHome(c, getContext(), w, h);
        c.save();
        c.clipRect(0, Chrome.HEADER_H, w, h - Chrome.FOOTER_H);
        float y = Chrome.HEADER_H + 8 - scroll;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            float rh = heightOf(r);
            r.y = y; r.b = y + rh;
            if (r.b > Chrome.HEADER_H && y < h - Chrome.FOOTER_H) drawRow(c, r, 48, y, w - 48, y + rh);
            y += rh;
        }
        c.restore();
    }

    float heightOf(Row r) {
        if (r.kind == Row.HEADING) return 56;
        if (r.kind == Row.NOTE) return 72;
        if (r.kind == Row.INFO) return 70;
        return 76;
    }

    void drawRow(Canvas c, Row r, float l, float t, float rr, float b) {
        if (r.kind == Row.HEADING) {
            Ui.label(c, r.title, l, t + 40, 20, Ui.accent(), Paint.Align.LEFT, true);
            return;
        }
        if (r.kind == Row.NOTE) {
            Ui.label(c, r.title, l, t + 36, 18, Ui.MUTED, Paint.Align.LEFT, false);
            return;
        }
        Ui.tile(c, l, t + 6, rr, b - 6, 16, r.on && (r.kind == Row.RADIO || r.kind == Row.SWATCH || r.kind == Row.TOGGLE));
        if (r.kind == Row.SWATCH) {
            Ui.fill.setColor(r.color == 0 ? Ui.COPPER : r.color);
            c.drawCircle(l + 40, (t + b) / 2f, 16, Ui.fill);
            Ui.label(c, r.title, l + 72, (t + b) / 2f + 8, 22, Ui.TEXT, Paint.Align.LEFT, true);
        } else if (r.kind == Row.INFO) {
            Ui.label(c, r.title, l + 24, t + 32, 16, Ui.MUTED, Paint.Align.LEFT, false);
            Ui.label(c, r.sub == null ? "" : r.sub, l + 24, b - 18, 22, Ui.TEXT, Paint.Align.LEFT, true);
        } else if (r.kind == Row.ACTION) {
            Ui.label(c, r.title, l + 24, (t + b) / 2f + (r.sub == null ? 8 : -2), 22, Ui.TEXT, Paint.Align.LEFT, true);
            if (r.sub != null) Ui.label(c, r.sub, l + 24, (t + b) / 2f + 24, 16, Ui.MUTED, Paint.Align.LEFT, false);
            Ui.label(c, ">", rr - 24, (t + b) / 2f + 8, 24, Ui.MUTED, Paint.Align.RIGHT, true);
        } else {
            Ui.label(c, r.title, l + 24, (t + b) / 2f + 8, 22, Ui.TEXT, Paint.Align.LEFT, true);
            if (r.on) Ui.label(c, "●", rr - 28, (t + b) / 2f + 10, 22, Ui.accent(), Paint.Align.RIGHT, true);
            else if (r.kind == Row.RADIO || r.kind == Row.TOGGLE)
                Ui.label(c, "○", rr - 28, (t + b) / 2f + 10, 22, Ui.MUTED, Paint.Align.RIGHT, true);
        }
    }

    float contentH() {
        float h = 16;
        for (int i = 0; i < rows.size(); i++) h += heightOf(rows.get(i));
        return h;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int w = getWidth(), h = getHeight();
        float x = e.getX(), y = e.getY();
        int ac = e.getActionMasked();
        if (ac == MotionEvent.ACTION_DOWN) { lastY = y; dragging = false; return true; }
        if (ac == MotionEvent.ACTION_MOVE) {
            float dy = lastY - y;
            if (Math.abs(dy) > 6) dragging = true;
            if (dragging) {
                float max = Math.max(0, contentH() - (h - Chrome.HEADER_H - Chrome.FOOTER_H));
                scroll = Math.max(0, Math.min(max, scroll + dy));
                lastY = y;
                invalidate();
            }
            return true;
        }
        if (ac != MotionEvent.ACTION_UP) return true;
        int f = Chrome.hitFooter(x, y, w, h);
        if (f == 1 || f == 2) { act.finish(); return true; }
        if (dragging) return true;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            if (r.tap != null && y >= r.y && y <= r.b && x >= 48 && x <= w - 48) {
                r.tap.run();
                rebuild();
                return true;
            }
        }
        return true;
    }
}
