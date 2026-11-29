package com.nathan.g70home;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Handles launcher-only shortcut actions written to the physical keys. */
public class KeyReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (i == null) return;
        KeyActions.dispatch(c, i.getAction());
    }
}
