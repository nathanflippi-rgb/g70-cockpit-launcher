package com.nathan.g70home;

import android.content.Context;
import android.media.AudioManager;

/**
 * Now-playing on API 19. MediaSession is API 21 and is not used.
 * Best-effort: AudioManager parameters / IMicomAudioService. Mark unavailable if nothing readable.
 */
final class NowPlaying {
    volatile boolean available;
    volatile String title = "Nothing playing";
    volatile String artist = "";
    volatile String source = "unavailable";

    void poll(Context c) {
        try {
            AudioManager am = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) { available = false; return; }
            String meta = tryParam(am, "metadata");
            if (meta == null) meta = tryParam(am, "track");
            String src = tryParam(am, "audio_source");
            if (src == null) src = tryParam(am, "av_source");
            if ((meta == null || meta.length() == 0) && (src == null || src.length() == 0)) {
                boolean music = false;
                try { music = am.isMusicActive(); } catch (Throwable ignored) {}
                if (music) {
                    available = true;
                    title = "Playing";
                    artist = "";
                    source = "AudioManager.isMusicActive (no metadata on API 19)";
                } else {
                    available = false;
                    title = "Nothing playing";
                    artist = "";
                    source = "no MediaSession (API 19)";
                }
                return;
            }
            available = true;
            if (meta != null && meta.length() > 0) title = meta;
            else title = src != null ? src : "Playing";
            artist = src == null ? "" : src;
            source = "AudioManager parameters";
        } catch (Throwable t) {
            available = false;
            title = "Unavailable";
            source = "error";
        }
    }

    private static String tryParam(AudioManager am, String key) {
        try {
            String v = am.getParameters(key);
            if (v == null || v.length() == 0 || "null".equalsIgnoreCase(v)) return null;
            return v;
        } catch (Throwable t) {
            return null;
        }
    }
}
