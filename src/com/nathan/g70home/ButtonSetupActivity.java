package com.nathan.g70home;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;

/**
 * Button mapping for the nav-bezel ☆, steering-wheel ★, MODE, and steering up/down keys.
 * Writes use the same ModeManager / stock ButtonSettings interfaces the factory app uses.
 */
public class ButtonSetupActivity extends Activity {
    static final String BTN_PKG = "com.android.buttonsettings";
    static final String UPDN_CLS = "com.android.buttonsettings.SwrcUnDnBtnActivity$SwrcUpDnBtn";
    static final String[] UPDN_NAMES = { "Change preset station", "Change station / frequency" };

    int picking = -1; // 0 bezel, 1 wheel, -1 main
    final Handler h = new Handler();

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(page());
    }

    SettingsScreen page() {
        final ButtonSetupActivity self = this;
        return new SettingsScreen(this, "Button", new SettingsScreen.Model() {
            @Override public void build(ArrayList<SettingsScreen.Row> rows) {
                if (picking == 0 || picking == 1) {
                    final boolean wheel = picking == 1;
                    rows.add(SettingsScreen.Row.heading(wheel ? "Steering Wheel Star" : "Nav Bezel Star"));
                    String cur = wheel ? Hu.wheelKey() : Hu.bezelKey();
                    for (int i = 0; i < KeyActions.ALL.length; i++) {
                        final String act = KeyActions.ALL[i][0];
                        String lab = KeyActions.ALL[i][1];
                        if (KeyActions.ACT_AUDIO.equals(act) || KeyActions.ACT_NEMESIS.equals(act)
                                || KeyActions.ACT_GAUGES.equals(act) || KeyActions.ACT_APPS.equals(act)
                                || KeyActions.ACT_COCKPIT.equals(act)) {
                            lab = lab + "  (launcher)";
                        }
                        rows.add(SettingsScreen.Row.radio(lab, act.equals(cur), new Runnable() {
                            @Override public void run() {
                                boolean ok = wheel ? Hu.setWheelKey(self, act) : Hu.setBezelKey(self, act);
                                if (!ok) {
                                    Toast.makeText(self, "The unit did not accept that key write (ModeManager).", Toast.LENGTH_LONG).show();
                                }
                                picking = -1;
                                self.setContentView(self.page());
                            }
                        }));
                    }
                    rows.add(SettingsScreen.Row.action("Back", null, new Runnable() {
                        @Override public void run() { picking = -1; self.setContentView(self.page()); }
                    }));
                    return;
                }

                rows.add(SettingsScreen.Row.heading("Custom Buttons"));
                rows.add(SettingsScreen.Row.action("Nav Bezel Star", KeyActions.labelOf(Hu.bezelKey()), new Runnable() {
                    @Override public void run() { picking = 0; self.setContentView(self.page()); }
                }));
                rows.add(SettingsScreen.Row.action("Steering Wheel Star", KeyActions.labelOf(Hu.wheelKey()), new Runnable() {
                    @Override public void run() { picking = 1; self.setContentView(self.page()); }
                }));

                rows.add(SettingsScreen.Row.heading("Mode Button"));
                addModeRows(rows);

                rows.add(SettingsScreen.Row.heading("Up / Down"));
                int updn = Hu.stockGetInt(self, BTN_PKG, UPDN_CLS, -1);
                if (updn < 0) {
                    rows.add(SettingsScreen.Row.note("The up/down hook was not reachable. Open stock Button settings to change it."));
                } else {
                    for (int i = 0; i < UPDN_NAMES.length; i++) {
                        final int v = i;
                        rows.add(SettingsScreen.Row.radio(UPDN_NAMES[i], updn == i, new Runnable() {
                            @Override public void run() {
                                if (!Hu.stockSetInt(self, BTN_PKG, UPDN_CLS, v)) {
                                    Toast.makeText(self, "The unit did not accept the up/down change.", Toast.LENGTH_LONG).show();
                                }
                            }
                        }));
                    }
                }
                rows.add(SettingsScreen.Row.note("Star-button writes use ModeManager (persist.sys.key.custom / swrccustom). Launcher-only actions (NEMESIS, HU Gauges, All Apps, Audio, Cockpit) are broadcast back to this app; they work if the unit forwards an unlisted action. Stock actions (Home, Phone, Display On/Off, Bluelink, Radio, ...) use the factory broadcasts."));
                rows.add(SettingsScreen.Row.action("Stock Button Settings", "Open the factory button app", new Runnable() {
                    @Override public void run() { Stock.openOrToast(self, Stock.BUTTON, "Button"); }
                }));
            }
        });
    }

    void rebuild() { setContentView(page()); }

    void addModeRows(ArrayList<SettingsScreen.Row> rows) {
        try {
            android.content.Context pc = Hu.pkgContext(this, BTN_PKG);
            if (pc == null) throw new IllegalStateException("no buttonsettings");
            ClassLoader cl = pc.getClassLoader();
            Class<?> mode = cl.loadClass("com.android.buttonsettings.SteeringModeButtonSetting$MODE");
            Class<?> itf = cl.loadClass("com.android.buttonsettings.SteeringModeButtonSetting$Interface");
            List<?> supported = (List<?>) mode.getMethod("makeSupportedList").invoke(null);
            if (supported == null || supported.isEmpty()) throw new IllegalStateException("empty");
            List<?> selected;
            try {
                selected = (List<?>) itf.getMethod("get", android.content.Context.class).invoke(null, pc);
            } catch (Throwable t) { selected = java.util.Collections.emptyList(); }
            if (selected == null) selected = java.util.Collections.emptyList();
            for (int i = 0; i < supported.size(); i++) {
                final Object m = supported.get(i);
                String label = String.valueOf(m);
                try {
                    // rscID is a stock string resource; if unreadable, use the enum name.
                    int id = mode.getField("rscID").getInt(m);
                    String s = pc.getString(id);
                    if (s != null && s.length() > 0) label = s;
                } catch (Throwable ignored) {}
                final boolean on = selected.contains(m);
                final List<?> all = supported;
                final Class<?> itfF = itf;
                final android.content.Context pcF = pc;
                rows.add(SettingsScreen.Row.toggle(label, on, new Runnable() {
                    @Override public void run() {
                        try {
                            List<Object> now = new ArrayList<Object>();
                            List<?> cur = (List<?>) itfF.getMethod("get", android.content.Context.class).invoke(null, pcF);
                            if (cur != null) now.addAll(cur);
                            if (now.contains(m)) {
                                if (now.size() <= 1) return;
                                now.remove(m);
                            } else now.add(m);
                            List<Object> ordered = new ArrayList<Object>();
                            for (int k = 0; k < all.size(); k++) if (now.contains(all.get(k))) ordered.add(all.get(k));
                            itfF.getMethod("set", android.content.Context.class, List.class).invoke(null, pcF, ordered);
                        } catch (Throwable t) {
                            Toast.makeText(ButtonSetupActivity.this, "MODE change was not accepted.", Toast.LENGTH_LONG).show();
                        }
                    }
                }));
            }
        } catch (Throwable t) {
            rows.add(SettingsScreen.Row.note("MODE sources could not be read from the unit. Use stock Button settings to change them."));
        }
    }
}
