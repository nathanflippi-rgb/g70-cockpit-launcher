package com.nathan.g70home;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

public class MediaActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(new MediaView(this));
    }

    static final class MediaView extends View {
        final MediaActivity act;
        final Handler h = new Handler();
        static final String[] LABELS = { "Radio", "USB Music", "Bluetooth Audio", "Apple CarPlay", "Android Auto" };
        static final String[] ICONS = { "radio", "usb", "bt", "carplay", "aa" };
        static final String[][] TARGETS = { Stock.RADIO, Stock.USB_MUSIC, Stock.BT_AUDIO, Stock.CARPLAY, Stock.ANDROID_AUTO };

        MediaView(MediaActivity a) {
            super(a);
            act = a;
            h.post(new Runnable() { public void run() { invalidate(); h.postDelayed(this, 250); } });
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            Ui.drawWallpaper(c, getContext(), w, h);
            Chrome.header(c, getContext(), w, "Media", true);
            Chrome.footerBackHome(c, getContext(), w, h);
            Live live = Live.get();
            // Left now-playing card
            float l = 48, t = 100, r = 900, b = h - 110;
            Ui.card(c, l, t, r, b, 28);
            Ui.drawIcon(c, getContext(), "media", (l + r) / 2f, t + 160, 120);
            String title = live == null || !live.now.available ? "Nothing playing" : live.now.title;
            String artist = live == null ? "" : live.now.artist;
            Ui.label(c, title, (l + r) / 2f, t + 320, 36, Ui.TEXT, Paint.Align.CENTER, true);
            if (artist != null && artist.length() > 0)
                Ui.label(c, artist, (l + r) / 2f, t + 370, 24, Ui.MUTED, Paint.Align.CENTER, false);
            if (live == null || !live.now.available)
                Ui.label(c, "Now-playing metadata is unavailable on API 19", (l + r) / 2f, b - 48, 18, Ui.MUTED, Paint.Align.CENTER, false);

            // Right tiles
            float tl = 940, tw = w - 48 - 940, th = (b - t - 16 * 4) / 5f;
            for (int i = 0; i < 5; i++) {
                float tt = t + i * (th + 16);
                Ui.tile(c, tl, tt, tl + tw, tt + th, 22, false);
                Ui.drawIcon(c, getContext(), ICONS[i], tl + 56, tt + th / 2f, 48);
                Ui.label(c, LABELS[i], tl + 110, tt + th / 2f + 10, 28, Ui.TEXT, Paint.Align.LEFT, true);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
            int w = getWidth(), h = getHeight();
            int f = Chrome.hitFooter(e.getX(), e.getY(), w, h);
            if (f == 1 || f == 2) { act.finish(); return true; }
            float t = 100, b = h - 110, tl = 940, tw = w - 48 - 940, th = (b - t - 16 * 4) / 5f;
            if (e.getX() > tl && e.getY() > t && e.getY() < b) {
                int i = (int) ((e.getY() - t) / (th + 16));
                if (i >= 0 && i < 5) Stock.openOrToast(getContext(), TARGETS[i], LABELS[i]);
            } else if (e.getX() < 900) {
                if (!Stock.open(getContext(), Stock.MEDIA_GATE))
                    Stock.openOrToast(getContext(), Stock.CARPLAY, "Media");
            }
            return true;
        }
    }
}
