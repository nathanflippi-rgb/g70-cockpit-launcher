package com.nathan.g70home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

final class Ui {
    static final int BG = 0xFF07080C;
    static final int CARD = 0xE00A0C10;
    static final int CARD_STROKE = 0x55CBD5E1;
    static final int COPPER = 0xFFD98A4E;
    static final int BLUE = 0xFF38BDF8;
    static final int ORANGE = 0xFFF97316;
    static final int TEXT = 0xFFF8FAFC;
    static final int MUTED = 0xFF94A3B8;
    static final int DIM = 0xFF1C2230;
    static final int RED = 0xFFEF4444;

    static final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final RectF r = new RectF();
    static final HashMap<String, Bitmap> icons = new HashMap<String, Bitmap>();
    static final HashMap<String, Bitmap> walls = new HashMap<String, Bitmap>();

    static {
        stroke.setStyle(Paint.Style.STROKE);
        text.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        text.setColor(TEXT);
    }

    static void card(Canvas c, float l, float t, float rr, float b, float rad) {
        r.set(l, t, rr, b);
        fill.setColor(CARD);
        c.drawRoundRect(r, rad, rad, fill);
        stroke.setColor(CARD_STROKE);
        stroke.setStrokeWidth(2f);
        c.drawRoundRect(r, rad, rad, stroke);
    }

    static void tile(Canvas c, float l, float t, float rr, float b, float rad, boolean active) {
        r.set(l, t, rr, b);
        fill.setColor(active ? 0xE0281C12 : CARD);
        c.drawRoundRect(r, rad, rad, fill);
        stroke.setColor(active ? COPPER : CARD_STROKE);
        stroke.setStrokeWidth(active ? 3f : 2f);
        c.drawRoundRect(r, rad, rad, stroke);
    }

    static void label(Canvas c, String s, float x, float y, float size, int color, Paint.Align a, boolean bold) {
        text.setTextSize(size);
        text.setColor(color);
        text.setTextAlign(a);
        text.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
        c.drawText(s == null ? "" : s, x, y, text);
    }

    static Bitmap icon(Context ctx, String name) {
        Bitmap b = icons.get(name);
        if (b != null) return b;
        try {
            int id = ctx.getResources().getIdentifier("ic_" + name, "drawable", ctx.getPackageName());
            if (id != 0) {
                b = BitmapFactory.decodeResource(ctx.getResources(), id);
                if (b != null) icons.put(name, b);
            }
        } catch (Throwable ignored) {}
        return b;
    }

    static void drawIcon(Canvas c, Context ctx, String name, float cx, float cy, float size) {
        Bitmap b = icon(ctx, name);
        if (b == null) return;
        float s = size / 2f;
        r.set(cx - s, cy - s, cx + s, cy + s);
        c.drawBitmap(b, null, r, fill);
    }

    static Bitmap wallpaper(Context ctx) {
        String asset = Prefs.wallpaperAsset();
        Bitmap b = walls.get(asset);
        if (b != null) return b;
        InputStream in = null;
        try {
            in = ctx.getAssets().open(asset);
            b = BitmapFactory.decodeStream(in);
            if (b != null) walls.put(asset, b);
        } catch (Throwable ignored) {
        } finally {
            if (in != null) try { in.close(); } catch (Throwable ignored) {}
        }
        return b;
    }

    static void drawWallpaper(Canvas c, Context ctx, int w, int h) {
        Bitmap b = wallpaper(ctx);
        if (b != null) {
            r.set(0, 0, w, h);
            c.drawBitmap(b, null, r, fill);
            // subtle dark wash so tiles stay readable
            fill.setColor(0x66000000);
            c.drawRect(0, 0, w, h, fill);
        } else {
            fill.setColor(BG);
            c.drawRect(0, 0, w, h, fill);
        }
    }

    static String clock() {
        return new SimpleDateFormat("h:mm a", Locale.US).format(new Date()).replace("AM", "AM").replace("PM", "PM");
    }

    static String clockShort() {
        return new SimpleDateFormat("h:mm a", Locale.US).format(new Date());
    }

    static String dateLong() {
        return new SimpleDateFormat("EEEE, MMMM d", Locale.US).format(new Date());
    }

    static String dateShort() {
        return new SimpleDateFormat("EEE, MMM d", Locale.US).format(new Date());
    }

    static String greeting(String name) {
        int hour = Integer.parseInt(new SimpleDateFormat("H", Locale.US).format(new Date()));
        String g = hour < 12 ? "Good morning" : (hour < 17 ? "Good afternoon" : "Good evening");
        return g + ", " + name;
    }

    static boolean hit(float x, float y, float l, float t, float rr, float b) {
        return x >= l && x <= rr && y >= t && y <= b;
    }
}
