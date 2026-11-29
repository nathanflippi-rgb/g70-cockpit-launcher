package com.nathan.g70home;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class LauncherSettingsActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        Prefs.init(this);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF07080C);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(36), dp(24), dp(36), dp(36));
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        Button back = pill(this, "Back");
        back.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { finish(); }
        });
        top.addView(back, lp(dp(140), dp(56)));
        TextView title = tv("Launcher Settings", 32, true);
        LinearLayout.LayoutParams tlp = lp(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.weight = 1;
        tlp.leftMargin = dp(24);
        top.addView(title, tlp);
        root.addView(top);

        root.addView(space(20));
        root.addView(tv("Greeting name", 18, false));
        final EditText name = new EditText(this);
        name.setText(Prefs.name());
        name.setTextColor(0xFFF8FAFC);
        name.setHint("Nathan");
        name.setHintTextColor(0xFF94A3B8);
        name.setBackgroundColor(0xFF1C2230);
        name.setPadding(dp(16), dp(12), dp(16), dp(12));
        name.setSingleLine(true);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        name.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        name.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) {}
            public void afterTextChanged(Editable s) { Prefs.setName(s.toString()); }
        });
        root.addView(name, lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(64)));

        root.addView(space(20));
        root.addView(tv("Wallpaper", 18, false));
        LinearLayout walls = new LinearLayout(this);
        walls.setOrientation(LinearLayout.HORIZONTAL);
        String[][] opts = {
                { Prefs.WALL_NEBULA, "Nebula" },
                { Prefs.WALL_AURORA, "Aurora" },
                { Prefs.WALL_MIDNIGHT, "Midnight" },
                { Prefs.WALL_COPPER, "Copper" }
        };
        for (int i = 0; i < opts.length; i++) {
            final String key = opts[i][0];
            Button btn = pill(this, opts[i][1]);
            if (key.equals(Prefs.wallpaper())) btn.setTextColor(0xFFD98A4E);
            btn.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { Prefs.setWallpaper(key); recreateSafe(); }
            });
            LinearLayout.LayoutParams bp = lp(0, dp(56));
            bp.weight = 1;
            bp.rightMargin = dp(12);
            walls.addView(btn, bp);
        }
        root.addView(walls);

        root.addView(space(20));
        root.addView(tv("Units", 18, false));
        LinearLayout units = new LinearLayout(this);
        addToggle(units, "mph", Prefs.useMph(), new Runnable() { public void run() { Prefs.setUseMph(true); } });
        addToggle(units, "km/h", !Prefs.useMph(), new Runnable() { public void run() { Prefs.setUseMph(false); } });
        addToggle(units, "°F", Prefs.useFahrenheit(), new Runnable() { public void run() { Prefs.setUseFahrenheit(true); } });
        addToggle(units, "°C", !Prefs.useFahrenheit(), new Runnable() { public void run() { Prefs.setUseFahrenheit(false); } });
        root.addView(units);

        root.addView(space(20));
        root.addView(tv("Default home page", 18, false));
        LinearLayout pages = new LinearLayout(this);
        String[] names = { "Start", "Cockpit", "Cabin", "Performance", "Custom" };
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            addToggle(pages, names[i], Prefs.defaultPage() == i, new Runnable() {
                public void run() { Prefs.setDefaultPage(idx); }
            });
        }
        root.addView(pages);

        root.addView(space(28));
        Button homeSet = pill(this, "Change default Home app…");
        homeSet.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Stock.openDefaultHomeSettings(LauncherSettingsActivity.this); }
        });
        root.addView(homeSet, lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(64)));

        Button stock = pill(this, "Open stock launcher");
        stock.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { Stock.openStockHome(LauncherSettingsActivity.this); }
        });
        LinearLayout.LayoutParams slp = lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(64));
        slp.topMargin = dp(12);
        root.addView(stock, slp);

        setContentView(scroll);
    }

    void addToggle(LinearLayout row, String label, boolean on, final Runnable r) {
        Button b = pill(this, label);
        if (on) b.setTextColor(0xFFD98A4E);
        b.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { r.run(); recreateSafe(); }
        });
        LinearLayout.LayoutParams p = lp(0, dp(56));
        p.weight = 1;
        p.rightMargin = dp(12);
        row.addView(b, p);
    }

    void recreateSafe() {
        finish();
        startActivity(getIntent());
    }

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    TextView tv(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(bold ? 0xFFF8FAFC : 0xFF94A3B8);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(Typeface.create(Typeface.SANS_SERIF, bold ? Typeface.BOLD : Typeface.NORMAL));
        t.setPadding(0, 0, 0, dp(8));
        return t;
    }

    View space(int d) {
        View v = new View(this);
        v.setLayoutParams(lp(LinearLayout.LayoutParams.MATCH_PARENT, dp(d)));
        return v;
    }

    static Button pill(Context c, String s) {
        Button b = new Button(c);
        b.setText(s);
        b.setTextColor(0xFFF8FAFC);
        b.setBackgroundColor(0xFF1C2230);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        b.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL));
        return b;
    }
}
