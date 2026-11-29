package com.nathan.g70home;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.ContactsContract;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

public class PhoneActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(new PhoneView(this));
    }

    static final class PhoneView extends View {
        final PhoneActivity act;
        final Handler h = new Handler();
        static final String[] LABELS = { "Dialer", "Contacts", "Recents", "Messages", "Voice Dialer" };
        static final String[] ICONS = { "phone", "contacts", "recents", "messages", "voice" };

        PhoneView(PhoneActivity a) {
            super(a);
            act = a;
            h.post(new Runnable() { public void run() { invalidate(); h.postDelayed(this, 400); } });
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            Ui.drawWallpaper(c, getContext(), w, h);
            Chrome.header(c, getContext(), w, "Phone", true);
            Chrome.footerBackHome(c, getContext(), w, h);
            Live live = Live.get();
            float l = 48, t = 110, r = 760, b = h - 110;
            Ui.card(c, l, t, r, b, 28);
            Ui.drawIcon(c, getContext(), "phone", (l + r) / 2f, (t + b) / 2f - 40, 120);
            String n = live == null ? "—" : live.bt.name;
            Ui.label(c, n, (l + r) / 2f, (t + b) / 2f + 80, 32, Ui.TEXT, Paint.Align.CENTER, true);
            Ui.label(c, live != null && live.bt.connected ? "Connected" : "Not connected",
                    (l + r) / 2f, (t + b) / 2f + 120, 22, Ui.MUTED, Paint.Align.CENTER, false);

            float tl = 800, tw = w - 48 - 800, th = (b - t - 16 * 4) / 5f;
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
            float t = 110, b = h - 110, tl = 800, th = (b - t - 16 * 4) / 5f;
            if (e.getX() > tl && e.getY() > t && e.getY() < b) {
                int i = (int) ((e.getY() - t) / (th + 16));
                if (i == 0) {
                    if (!Stock.open(getContext(), Stock.DIALER)) {
                        try { getContext().startActivity(new Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                        catch (Throwable ex) { Stock.openOrToast(getContext(), Stock.DIALER, "Dialer"); }
                    }
                } else if (i == 1) {
                    if (!Stock.open(getContext(), Stock.CONTACTS)) {
                        try { getContext().startActivity(new Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
                        catch (Throwable ex) { Stock.openOrToast(getContext(), Stock.DIALER, "Contacts"); }
                    }
                } else if (i == 2) {
                    if (!Stock.open(getContext(), Stock.RECENTS) && !Stock.open(getContext(), Stock.DIALER))
                        Stock.openOrToast(getContext(), Stock.DIALER, "Recents");
                } else if (i == 3) {
                    if (!Stock.open(getContext(), Stock.MESSAGES)) {
                        try {
                            Intent in = new Intent(Intent.ACTION_VIEW);
                            in.setData(Uri.parse("sms:"));
                            in.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            getContext().startActivity(in);
                        } catch (Throwable ex) { Stock.openOrToast(getContext(), Stock.MESSAGES, "Messages"); }
                    }
                } else if (i == 4) {
                    Stock.openOrToast(getContext(), Stock.VOICE_DIALER, "Voice Dialer");
                }
            }
            return true;
        }
    }
}
