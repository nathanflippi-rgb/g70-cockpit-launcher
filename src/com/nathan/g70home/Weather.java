package com.nathan.g70home;

import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONObject;

/**
 * Weather: prefer HU Doppler / ambient, else GPS + Open-Meteo (no API key).
 * Last-resort coordinates are the configurable fallback (default Winfield, AL).
 */
final class Weather {
    volatile boolean available;
    volatile boolean offline;
    volatile String condition = "—";
    volatile String place = "—";
    volatile int tempF = Integer.MIN_VALUE;
    volatile String icon = "cloud";
    volatile long updatedAt;
    volatile String source = "unavailable";

    void poll(Context c, Sample telem) {
        // HU outside temp is always useful, even when forecast is pending.
        if (telem != null && !Double.isNaN(telem.v(Sig.OUTTEMP))) {
            tempF = (int) Math.round(telem.v(Sig.OUTTEMP));
        }
        double lat, lon;
        String placeGuess = Prefs.fallbackPlace();
        Location loc = lastLocation(c);
        if (loc != null) {
            lat = loc.getLatitude();
            lon = loc.getLongitude();
        } else {
            lat = Prefs.fallbackLat();
            lon = Prefs.fallbackLon();
        }
        try {
            String u = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                    + "&longitude=" + lon + "&current=temperature_2m,weather_code"
                    + "&temperature_unit=fahrenheit&timezone=auto";
            String body = httpGet(u, 4000);
            if (body == null) {
                offline = true;
                available = tempF != Integer.MIN_VALUE;
                if (available) { source = "HU outside temp (forecast offline)"; place = placeGuess; }
                else { condition = "Unavailable"; source = "offline"; }
                return;
            }
            JSONObject j = new JSONObject(body);
            JSONObject cur = j.getJSONObject("current");
            tempF = (int) Math.round(cur.getDouble("temperature_2m"));
            int code = cur.getInt("weather_code");
            condition = wmo(code);
            icon = wmoIcon(code);
            place = placeGuess;
            available = true;
            offline = false;
            source = loc != null ? "Open-Meteo + GPS" : "Open-Meteo (fallback location)";
            updatedAt = System.currentTimeMillis();
        } catch (Throwable t) {
            offline = true;
            available = tempF != Integer.MIN_VALUE;
            if (!available) { condition = "Unavailable"; source = "error"; }
        }
    }

    static Location lastLocation(Context c) {
        try {
            LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
            Location best = null;
            String[] ps = { LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER };
            for (int i = 0; i < ps.length; i++) {
                try {
                    Location l = lm.getLastKnownLocation(ps[i]);
                    if (l == null) continue;
                    if (best == null || l.getTime() > best.getTime()) best = l;
                } catch (Throwable ignored) {}
            }
            return best;
        } catch (Throwable t) {
            return null;
        }
    }

    static String httpGet(String url, int timeoutMs) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(timeoutMs);
            conn.setReadTimeout(timeoutMs);
            conn.setRequestMethod("GET");
            int code = conn.getResponseCode();
            if (code != 200) return null;
            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            return sb.toString();
        } catch (Throwable t) {
            return null;
        } finally {
            if (conn != null) try { conn.disconnect(); } catch (Throwable ignored) {}
        }
    }

    static String wmo(int c) {
        if (c == 0) return "Clear";
        if (c == 1 || c == 2) return "Partly Cloudy";
        if (c == 3) return "Cloudy";
        if (c == 45 || c == 48) return "Fog";
        if (c >= 51 && c <= 67) return "Rain";
        if (c >= 71 && c <= 77) return "Snow";
        if (c >= 80 && c <= 82) return "Showers";
        if (c >= 95) return "Thunderstorm";
        return "Cloudy";
    }

    static String wmoIcon(int c) {
        if (c == 0) return "sun";
        if (c == 1 || c == 2) return "partly";
        if (c >= 71 && c <= 77) return "snow";
        if (c >= 51) return "rain";
        return "cloud";
    }

    String tempLabel(boolean f) {
        if (tempF == Integer.MIN_VALUE) return "—";
        if (f) return tempF + "°F";
        return Math.round((tempF - 32) * 5f / 9f) + "°C";
    }
}
