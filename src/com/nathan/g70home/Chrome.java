package com.nathan.g70home;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;

/** Shared profile / title / date / BT / clock header and back / home footer used by hubs. */
final class Chrome {
    static final float HEADER_H = 72f;
    static final float FOOTER_H = 80f;

    static void header(Canvas c, Context ctx, int w, String title, boolean showTitleCentered) {
        Live live = Live.get();
        String date = Ui.dateLong();
        String profile = Prefs.name();
        if (title != null) {
            Ui.label(c, profile, 36, 48, 22, Ui.MUTED, Paint.Align.LEFT, false);
            if (showTitleCentered) {
                Ui.label(c, title, w / 2f, 48, 36, Ui.TEXT, Paint.Align.CENTER, true);
            } else {
                Ui.label(c, title, 36, 48, 36, Ui.TEXT, Paint.Align.LEFT, true);
            }
        } else if (showTitleCentered) {
            Ui.label(c, date, w / 2f, 48, 26, Ui.MUTED, Paint.Align.CENTER, false);
        } else {
            Ui.label(c, date, w / 2f, 48, 26, Ui.MUTED, Paint.Align.CENTER, false);
        }
        float clockX = w - 36;
        Ui.label(c, Ui.clockShort(), clockX, 48, 26, Ui.TEXT, Paint.Align.RIGHT, true);
        float btX = clockX - 200;
        Ui.drawIcon(c, ctx, "bt", btX, 38, 36);
        Ui.label(c, "BT", btX + 28, 48, 18,
                live != null && live.bt.connected ? Ui.accent() : Ui.MUTED, Paint.Align.LEFT, false);
        if (title != null) {
            // Date sits just left of the Bluetooth cluster.
            Ui.label(c, date, btX - 16, 48, 22, Ui.MUTED, Paint.Align.RIGHT, false);
        }
    }

    /** Home icon top-left (Climate layout). */
    static void homeTopLeft(Canvas c, Context ctx) {
        Ui.drawIcon(c, ctx, "home", 48, 38, 40);
    }

    static void footerBackHome(Canvas c, Context ctx, int w, int h) {
        Ui.drawIcon(c, ctx, "back", 48, h - 40, 40);
        Ui.drawIcon(c, ctx, "home", 120, h - 40, 40);
    }

    static int hitFooter(float x, float y, int w, int h) {
        if (y < h - 80) return 0;
        if (x < 88) return 1; // back
        if (x < 168) return 2; // home
        return 0;
    }

    static boolean hitHomeTop(float x, float y) {
        return x < 90 && y < 72;
    }
}
