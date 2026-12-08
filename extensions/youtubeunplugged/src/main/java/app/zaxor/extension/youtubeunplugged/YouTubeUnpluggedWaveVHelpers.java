// extensions/youtubeunplugged/src/main/java/app/zaxor/extension/youtubeunplugged/YouTubeUnpluggedWaveVHelpers.java
// Java / Android API 26+ / 6 Wave V Mobile Live TV Data Guard, A11y, Sleep Timer, Audio, Thermal & Notes Engines

package app.zaxor.extension.youtubeunplugged;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.PowerManager;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

@SuppressWarnings("unused")
public final class YouTubeUnpluggedWaveVHelpers {

    private static final String PREFS_NAME = "zaxor_youtubeunplugged_wavev";
    private static final String KEY_CELLULAR_CAP_KBPS = "ytu_cellular_cap_kbps";
    private static final String KEY_VOLUME_STEP_PCT = "ytu_vol_step_pct";
    private static final String KEY_CHANNEL_NOTES_JSON = "ytu_channel_notes_json";

    private static final int DEFAULT_CELLULAR_CAP_KBPS = 2500;
    private static final int DEFAULT_VOLUME_STEP_PCT = 3;
    private static final int MAX_NOTES = 60;
    private static final int MAX_JSON_BYTES = 32 * 1024;

    private static volatile SharedPreferences prefs;
    private static volatile long sleepDeadlineMs = 0L;

    private YouTubeUnpluggedWaveVHelpers() {
    }

    public static void init(Context ctx) {
        if (ctx == null) return;
        Context app = ctx.getApplicationContext();
        Context target = app != null ? app : ctx;
        if (prefs == null) {
            synchronized (YouTubeUnpluggedWaveVHelpers.class) {
                if (prefs == null) prefs = target.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            }
        }
    }

    static void initForTests(SharedPreferences p) {
        prefs = p;
    }

    static void clearForTests() {
        prefs = null;
        sleepDeadlineMs = 0L;
    }

    public static void onActivityResumed(Activity a) {
        if (a == null || a instanceof YouTubeUnpluggedSettingsActivity) return;
        if (isSleepTimerExpired(System.currentTimeMillis())) {
            sleepDeadlineMs = 0L;
            try {
                Toast.makeText(a,
                        YouTubeUnpluggedCore.t("Live TV sleep timer finished", "Đã hết thời gian hẹn giờ ngủ Live TV"),
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }

    // 1. METERED_CELLULAR_BITRATE_GUARD
    public static int getCellularBitrateCapKbps() {
        SharedPreferences p = prefs;
        return p == null ? DEFAULT_CELLULAR_CAP_KBPS : Math.max(800, Math.min(8000, p.getInt(KEY_CELLULAR_CAP_KBPS, DEFAULT_CELLULAR_CAP_KBPS)));
    }

    public static void setCellularBitrateCapKbps(int kbps) {
        SharedPreferences p = prefs;
        if (p != null) p.edit().putInt(KEY_CELLULAR_CAP_KBPS, Math.max(800, Math.min(8000, kbps))).commit();
    }

    public static int resolveMaxBitrateKbps(int requestedKbps, boolean isMetered) {
        if (!isMetered || !YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.METERED_CELLULAR_BITRATE_GUARD)) {
            return requestedKbps;
        }
        int cap = getCellularBitrateCapKbps();
        if (requestedKbps > cap) {
            YouTubeUnpluggedCore.hit(YouTubeUnpluggedCore.Feature.METERED_CELLULAR_BITRATE_GUARD.featureId);
            return cap;
        }
        return requestedKbps;
    }

    public static boolean isActiveNetworkMetered(Context ctx) {
        if (ctx == null) return false;
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.isActiveNetworkMetered();
        } catch (Throwable ignored) {
            return false;
        }
    }

    // 2. HIGH_CONTRAST_LIVE_CAPTIONS
    public static int resolveLiveCaptionTextColor(int stockColor) {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.HIGH_CONTRAST_LIVE_CAPTIONS)) return stockColor;
        YouTubeUnpluggedCore.hit(YouTubeUnpluggedCore.Feature.HIGH_CONTRAST_LIVE_CAPTIONS.featureId);
        return 0xFFFFFFFF;
    }

    public static int resolveLiveCaptionBgColor(int stockBg) {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.HIGH_CONTRAST_LIVE_CAPTIONS)) return stockBg;
        return 0xEB000000;
    }

    public static float resolveLiveCaptionScale(float stockScale) {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.HIGH_CONTRAST_LIVE_CAPTIONS)) return stockScale;
        return Math.max(stockScale, 1.15f);
    }

    // 3. SLEEP_TIMER_LIVE_TV
    public static void armSleepTimerMinutes(int minutes, long nowMs) {
        if (minutes <= 0) {
            sleepDeadlineMs = 0L;
            return;
        }
        int clamped = Math.max(15, Math.min(180, minutes));
        sleepDeadlineMs = nowMs + clamped * 60_000L;
    }

    public static long getSleepRemainingSeconds(long nowMs) {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.SLEEP_TIMER_LIVE_TV) || sleepDeadlineMs <= 0L) {
            return 0L;
        }
        return Math.max(0L, (sleepDeadlineMs - nowMs) / 1000L);
    }

    public static boolean isSleepTimerExpired(long nowMs) {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.SLEEP_TIMER_LIVE_TV) || sleepDeadlineMs <= 0L) {
            return false;
        }
        boolean expired = nowMs >= sleepDeadlineMs;
        if (expired) YouTubeUnpluggedCore.hit(YouTubeUnpluggedCore.Feature.SLEEP_TIMER_LIVE_TV.featureId);
        return expired;
    }

    // 4. VOLUME_KEY_FINE_STEP
    public static int getVolumeStepPercent() {
        SharedPreferences p = prefs;
        return p == null ? DEFAULT_VOLUME_STEP_PCT : Math.max(1, Math.min(10, p.getInt(KEY_VOLUME_STEP_PCT, DEFAULT_VOLUME_STEP_PCT)));
    }

    public static void setVolumeStepPercent(int pct) {
        SharedPreferences p = prefs;
        if (p != null) p.edit().putInt(KEY_VOLUME_STEP_PCT, Math.max(1, Math.min(10, pct))).commit();
    }

    public static int computeNextVolumePercent(int currentPct, boolean increase) {
        int clamped = Math.max(0, Math.min(100, currentPct));
        int step = YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.VOLUME_KEY_FINE_STEP)
                ? getVolumeStepPercent()
                : 7;
        if (YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.VOLUME_KEY_FINE_STEP)) {
            YouTubeUnpluggedCore.hit(YouTubeUnpluggedCore.Feature.VOLUME_KEY_FINE_STEP.featureId);
        }
        return Math.max(0, Math.min(100, increase ? clamped + step : clamped - step));
    }

    // 5. THERMAL_STREAM_GOVERNOR
    public static int computeThermalMaxHeightPx(int thermalStatus, int batteryPct) {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.THERMAL_STREAM_GOVERNOR)) {
            return 2160;
        }
        if (thermalStatus >= 3 || (batteryPct >= 0 && batteryPct <= 10)) {
            YouTubeUnpluggedCore.hit(YouTubeUnpluggedCore.Feature.THERMAL_STREAM_GOVERNOR.featureId);
            return 480;
        }
        if (thermalStatus >= 2 || (batteryPct >= 0 && batteryPct <= 20)) {
            YouTubeUnpluggedCore.hit(YouTubeUnpluggedCore.Feature.THERMAL_STREAM_GOVERNOR.featureId);
            return 720;
        }
        return 1080;
    }

    public static int readDeviceThermalStatus(Context ctx) {
        if (ctx == null || Build.VERSION.SDK_INT < 29) return 0;
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            return pm != null ? pm.getCurrentThermalStatus() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    // 6. LOCAL_CHANNEL_FAVORITES_NOTES
    public static Map<String, String> getChannelNotes() {
        Map<String, String> out = new LinkedHashMap<>();
        SharedPreferences p = prefs;
        if (p == null) return out;
        try {
            JSONObject obj = new JSONObject(p.getString(KEY_CHANNEL_NOTES_JSON, "{}"));
            Iterator<String> it = obj.keys();
            while (it.hasNext() && out.size() < MAX_NOTES) {
                String k = it.next();
                String v = obj.optString(k, "").trim();
                if (k != null && !k.trim().isEmpty() && !v.isEmpty()) out.put(k.trim(), v);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static boolean addChannelNote(String channel, String note) {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.LOCAL_CHANNEL_FAVORITES_NOTES)) return false;
        SharedPreferences p = prefs;
        if (p == null || channel == null || note == null) return false;
        String ch = channel.trim();
        String n = note.trim();
        if (ch.isEmpty() || ch.length() > 40 || n.isEmpty() || n.length() > 300) return false;
        try {
            JSONObject obj = new JSONObject(p.getString(KEY_CHANNEL_NOTES_JSON, "{}"));
            if (!obj.has(ch) && obj.length() >= MAX_NOTES) return false;
            obj.put(ch, n);
            YouTubeUnpluggedCore.hit(YouTubeUnpluggedCore.Feature.LOCAL_CHANNEL_FAVORITES_NOTES.featureId);
            return p.edit().putString(KEY_CHANNEL_NOTES_JSON, obj.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean removeChannelNote(String channel) {
        SharedPreferences p = prefs;
        if (p == null || channel == null) return false;
        try {
            JSONObject obj = new JSONObject(p.getString(KEY_CHANNEL_NOTES_JSON, "{}"));
            if (!obj.has(channel.trim())) return false;
            obj.remove(channel.trim());
            return p.edit().putString(KEY_CHANNEL_NOTES_JSON, obj.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }

    public static String exportNotesJson() {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.LOCAL_CHANNEL_FAVORITES_NOTES)) return "{}";
        try {
            JSONObject root = new JSONObject();
            root.put("schema", "zaxor-youtubeunplugged-notes-v1");
            JSONObject items = new JSONObject();
            for (Map.Entry<String, String> e : getChannelNotes().entrySet()) items.put(e.getKey(), e.getValue());
            root.put("notes", items);
            return root.toString(2);
        } catch (Throwable e) {
            return "{}";
        }
    }

    public static boolean importNotesJson(String json) {
        if (!YouTubeUnpluggedCore.isActive(YouTubeUnpluggedCore.Feature.LOCAL_CHANNEL_FAVORITES_NOTES)) return false;
        if (json == null || json.length() > MAX_JSON_BYTES || json.trim().isEmpty()) return false;
        SharedPreferences p = prefs;
        if (p == null) return false;
        try {
            JSONObject root = new JSONObject(json);
            if (!"zaxor-youtubeunplugged-notes-v1".equals(root.optString("schema"))) return false;
            JSONObject items = root.optJSONObject("notes");
            if (items == null) return false;
            JSONObject clean = new JSONObject();
            Iterator<String> it = items.keys();
            int count = 0;
            while (it.hasNext() && count < MAX_NOTES) {
                String k = it.next();
                String v = items.optString(k, "").trim();
                if (k != null && !k.trim().isEmpty() && k.trim().length() <= 40 && !v.isEmpty() && v.length() <= 300) {
                    clean.put(k.trim(), v);
                    count++;
                }
            }
            return p.edit().putString(KEY_CHANNEL_NOTES_JSON, clean.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }
}
