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
    /** Live accent: theme default is copper, otherwise the colour the user picked. */
    static int accent() {
        int v = Prefs.accentRaw();
        return v == 0 ? COPPER : v;
    }
    static void clearCaches() { icons.clear(); walls.clear(); }

    static final int TEXT = 0xFFF8FAFC;
    static final int MUTED = 0xFF94A3B8;
    static final int DIM = 0xFF1C2230;
    /** @deprecated one-accent family — use COPPER or MUTED. Kept so older call sites cannot introduce a second brand color. */
    static final int BLUE = COPPER;
    static final int ORANGE = COPPER;
    static final int RED = COPPER;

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
        stroke.setColor(active ? accent() : CARD_STROKE);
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
        int acc = accent();
        String key = name + "#" + Integer.toHexString(acc);
        Bitmap b = icons.get(key);
        if (b != null) return b;
        Bitmap src = null;
        try {
            int id = ctx.getResources().getIdentifier("ic_" + name, "drawable", ctx.getPackageName());
            if (id != 0) src = BitmapFactory.decodeResource(ctx.getResources(), id);
        } catch (Throwable ignored) {}
        if (src == null) return null;
        if (acc == COPPER) {
            icons.put(key, src);
            return src;
        }
        b = recolorCopper(src, acc);
        icons.put(key, b);
        return b;
    }

    /** Remap copper ink in a line icon to the current accent; white strokes stay white. */
    static Bitmap recolorCopper(Bitmap src, int acc) {
        Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
        if (out == null) return src;
        int n = out.getWidth() * out.getHeight();
        int[] px = new int[n];
        out.getPixels(px, 0, out.getWidth(), 0, 0, out.getWidth(), out.getHeight());
        int ar = (acc >> 16) & 0xFF, ag = (acc >> 8) & 0xFF, ab = acc & 0xFF;
        for (int i = 0; i < n; i++) {
            int a = (px[i] >>> 24) & 0xFF;
            if (a == 0) continue;
            int r = (px[i] >> 16) & 0xFF, g = (px[i] >> 8) & 0xFF, bl = px[i] & 0xFF;
            int dr = r - 0xD9, dg = g - 0x8A, db = bl - 0x4E;
            if (dr * dr + dg * dg + db * db < 90 * 90) {
                // preserve brightness relative to copper
                px[i] = (a << 24) | (ar << 16) | (ag << 8) | ab;
            }
        }
        out.setPixels(px, 0, out.getWidth(), 0, 0, out.getWidth(), out.getHeight());
        return out;
    }

    static void drawIcon(Canvas c, Context ctx, String name, float cx, float cy, float size) {
        Bitmap b = icon(ctx, name);
        if (b == null) return;
        float s = size / 2f;
        r.set(cx - s, cy - s, cx + s, cy + s);
        fill.setColor(0xFFFFFFFF);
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
