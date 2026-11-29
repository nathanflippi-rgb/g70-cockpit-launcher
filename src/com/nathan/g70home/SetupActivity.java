package com.nathan.g70home;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/**
 * G70-styled Setup hub: staggered rounded dark tiles,
 * each deep-linking to the matching stock settings activity.
 */
public class SetupActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(new SetupView(this));
    }

    static final class Tile {
        final String label, icon;
        final String[] target; // null = launcher settings
        Tile(String l, String i, String[] t) { label = l; icon = i; target = t; }
    }

    static final Tile[] TILES = {
            new Tile("Vehicle", "vehicle", Stock.VEHICLE),
            new Tile("Navigation", "navi", Stock.NAVI_SETTINGS),
            new Tile("Sound", "sound", Stock.SOUND),
            new Tile("Device Connections", "link", Stock.DEVICE_CONNECTIONS),
            new Tile("User Profile", "profile", Stock.USER_PROFILE),
            new Tile("Voice Recognition", "voice", Stock.VOICE_RECOG),
            new Tile("Screen Layout", "layout", Stock.SCREEN_LAYOUT),
            new Tile("Display", "display", Stock.DISPLAY),
            new Tile("Button", "button", Stock.BUTTON),
            new Tile("Connected Services", "services", Stock.CONNECTED_SERVICES),
            new Tile("General", "general", Stock.GENERAL),
            new Tile("Stock Launcher", "stock", Stock.STOCK_HOME),
            new Tile("Launcher Settings", "settings", null)
    };

    static final class SetupView extends View {
        final SetupActivity act;
        final Handler h = new Handler();
        final float[][] boxes = new float[TILES.length][4];

        SetupView(SetupActivity a) {
            super(a);
            act = a;
            h.post(new Runnable() { public void run() { invalidate(); h.postDelayed(this, 400); } });
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            Ui.drawWallpaper(c, getContext(), w, h);
            Chrome.header(c, getContext(), w, "Setup", true);
            Chrome.footerBackHome(c, getContext(), w, h);

            // 5 columns × 3 rows, last row has 3 tiles centered. Stagger even columns down.
            int cols = 5;
            float padX = 48, padTop = 100, padBot = 110, gapX = 22, gapY = 20;
            float tw = (w - padX * 2 - gapX * (cols - 1)) / cols;
            float th = 150;
            float gridW = cols * tw + (cols - 1) * gapX;
            for (int i = 0; i < TILES.length; i++) {
                int col = i % cols;
                int row = i / cols;
                int rowCount = Math.min(cols, TILES.length - row * cols);
                float rowLeft = padX;
                if (rowCount < cols) rowLeft = (w - (rowCount * tw + (rowCount - 1) * gapX)) / 2f;
                float l = rowLeft + col * (tw + gapX);
                float stagger = (col % 2 == 1) ? 18 : 0;
                float t = padTop + row * (th + gapY) + stagger;
                float r = l + tw, b = t + th;
                boxes[i][0] = l; boxes[i][1] = t; boxes[i][2] = r; boxes[i][3] = b;
                Ui.tile(c, l, t, r, b, 22, false);
                Ui.drawIcon(c, getContext(), TILES[i].icon, (l + r) / 2f, t + 58, 52);
                Ui.label(c, TILES[i].label, (l + r) / 2f, b - 22, 18, Ui.TEXT, Paint.Align.CENTER, true);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
            int w = getWidth(), h = getHeight();
            int f = Chrome.hitFooter(e.getX(), e.getY(), w, h);
            if (f == 1 || f == 2) { act.finish(); return true; }
            float x = e.getX(), y = e.getY();
            for (int i = 0; i < TILES.length; i++) {
                if (Ui.hit(x, y, boxes[i][0], boxes[i][1], boxes[i][2], boxes[i][3])) {
                    Tile t = TILES[i];
                    if (t.target == null) {
                        getContext().startActivity(new Intent(getContext(), LauncherSettingsActivity.class));
                    } else if ("Stock Launcher".equals(t.label)) {
                        Stock.openStockHome(getContext());
                    } else if ("Screen Layout".equals(t.label)) {
                        getContext().startActivity(new Intent(getContext(), ScreenLayoutActivity.class));
                    } else if ("Button".equals(t.label)) {
                        getContext().startActivity(new Intent(getContext(), ButtonSetupActivity.class));
                    } else if ("General".equals(t.label)) {
                        getContext().startActivity(new Intent(getContext(), GeneralHubActivity.class));
                    } else if ("Sound".equals(t.label)) {
                        getContext().startActivity(new Intent(getContext(), SoundHubActivity.class));
                    } else {
                        Stock.openOrToast(getContext(), t.target, t.label);
                    }
                    return true;
                }
            }
            return true;
        }
    }
}
