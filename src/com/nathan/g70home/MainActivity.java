package com.nathan.g70home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.Window;
import android.view.WindowManager;

public class MainActivity extends Activity {
    HomeView home;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        Prefs.init(this);
        home = new HomeView(this);
        if (saved == null) home.setPage(Prefs.defaultPage(), false);
        setContentView(home);
        home.postDelayed(new Runnable() {
            public void run() { CrashGuard.markHealthy(MainActivity.this); }
        }, 3000);
    }

    @Override public void onBackPressed() {
        if (home != null && home.onBack()) return;
        // Stay on the home page rather than leaving HOME.
        home.setPage(0, true);
    }

    @Override protected void onResume() {
        super.onResume();
        if (home != null) home.refresh();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (home != null && home.drawerOpen()) home.closeDrawer();
    }
}
