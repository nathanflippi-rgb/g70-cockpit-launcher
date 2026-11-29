package com.nathan.g70home;

import android.app.Activity;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;
import java.util.ArrayList;

/**
 * Sound hub: a G70-styled shortcut into the stock sound settings,
 * which hold Premium Sound, Position, Tone, Guidance, and Reset.
 */
public class SoundHubActivity extends Activity {
    static final String[] TILES = { "Premium Sound", "Position", "Tone", "Guidance", "Reset" };
    static final String[] ICONS = { "sound", "sound", "sound", "voice", "sync" };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(new SettingsScreen(this, "Sound", new SettingsScreen.Model() {
            @Override public void build(ArrayList<SettingsScreen.Row> rows) {
                rows.add(SettingsScreen.Row.note("These open the unit's stock sound settings, where Premium Sound, Position, Tone, Guidance, and Reset live."));
                for (int i = 0; i < TILES.length; i++) {
                    final String lab = TILES[i];
                    rows.add(SettingsScreen.Row.action(lab, "Stock sound settings", new Runnable() {
                        @Override public void run() { Stock.openOrToast(SoundHubActivity.this, Stock.SOUND, lab); }
                    }));
                }
            }
        }));
    }
}
