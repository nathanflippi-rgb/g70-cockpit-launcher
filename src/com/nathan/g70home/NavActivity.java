package com.nathan.g70home;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

public class NavActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(new NavView(this));
    }

    static final class NavView extends View {
        final NavActivity act;
        static final String[] LABELS = { "Navigation", "Map", "Weather Radar", "Nav Settings" };
        static final String[] ICONS = { "navi", "navi", "weather", "settings" };

        NavView(NavActivity a) { super(a); act = a; }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            Ui.drawWallpaper(c, getContext(), w, h);
            Chrome.header(c, getContext(), w, "Navigation", true);
            Chrome.footerBackHome(c, getContext(), w, h);
            float pad = 64, gap = 28;
            float tw = (w - pad * 2 - gap) / 2f;
            float th = (h - 200 - gap) / 2f;
            for (int i = 0; i < 4; i++) {
                int col = i % 2, row = i / 2;
                float l = pad + col * (tw + gap), t = 110 + row * (th + gap);
                Ui.tile(c, l, t, l + tw, t + th, 24, false);
                Ui.drawIcon(c, getContext(), ICONS[i], l + tw / 2f, t + th / 2f - 20, 84);
                Ui.label(c, LABELS[i], l + tw / 2f, t + th - 36, 28, Ui.TEXT, Paint.Align.CENTER, true);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
            int w = getWidth(), h = getHeight();
            int f = Chrome.hitFooter(e.getX(), e.getY(), w, h);
            if (f == 1 || f == 2) { act.finish(); return true; }
            float pad = 64, gap = 28;
            float tw = (w - pad * 2 - gap) / 2f;
            float th = (h - 200 - gap) / 2f;
            if (e.getY() < 110) return true;
            int col = (int) ((e.getX() - pad) / (tw + gap));
            int row = (int) ((e.getY() - 110) / (th + gap));
            int i = row * 2 + col;
            if (i == 0) Stock.openOrToast(getContext(), Stock.NAVI, "Navigation");
            else if (i == 1) Stock.openOrToast(getContext(), Stock.MAP, "Map");
            else if (i == 2) Stock.openOrToast(getContext(), Stock.WEATHER, "Weather Radar");
            else if (i == 3) Stock.openOrToast(getContext(), Stock.NAVI_SETTINGS, "Navigation Settings");
            return true;
        }
    }
}
