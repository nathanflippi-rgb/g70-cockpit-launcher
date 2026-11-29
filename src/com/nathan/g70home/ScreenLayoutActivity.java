package com.nathan.g70home;

import android.app.Activity;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import java.util.ArrayList;

/**
 * Screen Layout: Theme (including Auto day 7:00-19:00), Accent, and Screen Saver.
 * Theme Store is omitted. Accent colours are ours; Theme default is the G70 copper.
 */
public class ScreenLayoutActivity extends Activity {
    static final String[] ACCENT_NAMES = {
            "Theme default", "Cyan", "Sky", "Green", "Amber", "Coral", "Red", "Violet", "Silver"
    };
    static final int[] ACCENT_COLORS = {
            0, 0xFF22D3EE, 0xFF38BDF8, 0xFF34D399, 0xFFF5B942, 0xFFF07167, 0xFFF87171, 0xFFA78BFA, 0xFFE2E8F0
    };
    static final String[] SAVER_IDS = { Prefs.SAVER_NONE, Prefs.SAVER_DIGITAL, Prefs.SAVER_ANALOG, Prefs.SAVER_FRAME };
    static final String[] SAVER_NAMES = { "None", "Digital Clock", "Analog Clock", "Digital Picture Frame" };
    static final int[] SAVER_STOCK = {
            SmartCtl.SAVER_NONE, SmartCtl.SAVER_DIGITAL, SmartCtl.SAVER_ANALOG, SmartCtl.SAVER_FRAME
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        SmartCtl.get(this);
        setContentView(new SettingsScreen(this, "Screen Layout", new SettingsScreen.Model() {
            @Override public void build(ArrayList<SettingsScreen.Row> rows) {
                rows.add(SettingsScreen.Row.heading("Theme"));
                for (int i = 0; i < Prefs.THEME_IDS.length; i++) {
                    final String id = Prefs.THEME_IDS[i];
                    rows.add(SettingsScreen.Row.radio(Prefs.THEME_NAMES[i], id.equals(Prefs.themeId()), new Runnable() {
                        @Override public void run() {
                            Prefs.setThemeId(id);
                            if (!Prefs.THEME_AUTO.equals(id)) Prefs.setWallpaper(id);
                            Ui.clearCaches();
                        }
                    }));
                }
                rows.add(SettingsScreen.Row.note("Auto uses Aurora from 7:00 to 19:00, and Nebula at night."));

                rows.add(SettingsScreen.Row.heading("Accent Colour"));
                int cur = Prefs.accentRaw();
                for (int i = 0; i < ACCENT_NAMES.length; i++) {
                    final int col = ACCENT_COLORS[i];
                    boolean on = cur == col || (col == 0 && cur == 0);
                    rows.add(SettingsScreen.Row.swatch(ACCENT_NAMES[i], col == 0 ? Ui.COPPER : col, on, new Runnable() {
                        @Override public void run() { Prefs.setAccentRaw(col); Ui.clearCaches(); }
                    }));
                }

                rows.add(SettingsScreen.Row.heading("Screen Saver"));
                String sv = Prefs.saver();
                for (int i = 0; i < SAVER_IDS.length; i++) {
                    final String id = SAVER_IDS[i];
                    final int stock = SAVER_STOCK[i];
                    rows.add(SettingsScreen.Row.radio(SAVER_NAMES[i], id.equals(sv), new Runnable() {
                        @Override public void run() {
                            Prefs.setSaver(id);
                            SmartCtl.get(ScreenLayoutActivity.this).setSaver(stock);
                        }
                    }));
                }
                rows.add(SettingsScreen.Row.note("When this launcher is Home, the chosen saver also runs after a short idle. The same choice is sent to the unit's screen-saver setting when that hook answers."));
                rows.add(SettingsScreen.Row.action("Stock Screen Layout", "Open the factory theme settings", new Runnable() {
                    @Override public void run() { Stock.openOrToast(ScreenLayoutActivity.this, Stock.SCREEN_LAYOUT, "Screen Layout"); }
                }));
            }
        }));
    }
}
