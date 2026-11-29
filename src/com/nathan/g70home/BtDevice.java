package com.nathan.g70home;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import java.util.List;
import java.util.Set;

/** Best-effort connected phone name for the CarPlay / device card. */
final class BtDevice {
    volatile boolean available;
    volatile boolean connected;
    volatile String name = "No phone";

    void poll() {
        try {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            if (ad == null || !ad.isEnabled()) {
                available = ad != null;
                connected = false;
                name = "Bluetooth off";
                return;
            }
            available = true;
            String found = firstConnected(ad, BluetoothProfile.A2DP);
            if (found == null) found = firstConnected(ad, BluetoothProfile.HEADSET);
            if (found == null) {
                // Bonded devices — we cannot reliably know which is in CarPlay without a profile.
                Set<BluetoothDevice> bonded = ad.getBondedDevices();
                if (bonded != null && !bonded.isEmpty()) {
                    BluetoothDevice d = bonded.iterator().next();
                    name = safeName(d);
                    connected = false;
                } else {
                    name = "No phone";
                    connected = false;
                }
            } else {
                name = found;
                connected = true;
            }
        } catch (Throwable t) {
            available = false;
            name = "Unavailable";
        }
    }

    @SuppressWarnings("unchecked")
    private static String firstConnected(BluetoothAdapter ad, int profile) {
        try {
            // getProfileProxy is async; use reflection on getConnectedDevices if the profile is already proxied.
            java.lang.reflect.Method m = BluetoothAdapter.class.getMethod("getProfileProxy",
                    android.content.Context.class, BluetoothProfile.ServiceListener.class, int.class);
            // Skip async proxy here; fall back to bonded + isConnected if hidden method exists.
            Set<BluetoothDevice> bonded = ad.getBondedDevices();
            if (bonded == null) return null;
            for (BluetoothDevice d : bonded) {
                try {
                    java.lang.reflect.Method ic = d.getClass().getMethod("isConnected");
                    Object r = ic.invoke(d);
                    if (r instanceof Boolean && ((Boolean) r).booleanValue()) return safeName(d);
                } catch (Throwable ignored) {}
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private static String safeName(BluetoothDevice d) {
        try {
            String n = d.getName();
            if (n != null && n.length() > 0) return n;
        } catch (Throwable ignored) {}
        return "Phone";
    }
}
