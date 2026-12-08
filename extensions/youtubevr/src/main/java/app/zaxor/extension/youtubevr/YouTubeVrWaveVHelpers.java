// extensions/youtubevr/src/main/java/app/zaxor/extension/youtubevr/YouTubeVrWaveVHelpers.java
// Java / Android API 26+ / 6 Wave V VR Comfort, Thermal Pacing, Anti-Halation A11y, Ear Safety & Local Bookmark Engines

package app.zaxor.extension.youtubevr;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

@SuppressWarnings("unused")
public final class YouTubeVrWaveVHelpers {

    private static final String PREFS_NAME = "zaxor_youtubevr_wavev";
    private static final String KEY_VIGNETTE_MAX_ALPHA = "ytvr_vignette_max_pct";
    private static final String KEY_AUDIO_CEILING_PCT = "ytvr_audio_ceiling_pct";
    private static final String KEY_EYE_BREAK_MIN = "ytvr_eye_break_min";
    private static final String KEY_BOOKMARKS_JSON = "ytvr_bookmarks_json";

    private static final int DEFAULT_VIGNETTE_MAX_PCT = 55;
    private static final int DEFAULT_AUDIO_CEILING_PCT = 75;
    private static final int DEFAULT_EYE_BREAK_MIN = 30;
    private static final int MAX_BOOKMARKS = 80;
    private static final int MAX_JSON_BYTES = 32 * 1024;
    private static final float COMFORT_ANGULAR_THRESHOLD_DPS = 45.0f;

    private static volatile SharedPreferences prefs;
    private static volatile long vrSessionStartMs = 0L;

    private YouTubeVrWaveVHelpers() {
    }

    public static void init(Context ctx) {
        if (ctx == null) return;
        Context app = ctx.getApplicationContext();
        Context target = app != null ? app : ctx;
        if (prefs == null) {
            synchronized (YouTubeVrWaveVHelpers.class) {
                if (prefs == null) prefs = target.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            }
        }
    }

    static void initForTests(SharedPreferences p) {
        prefs = p;
    }

    static void clearForTests() {
        prefs = null;
        vrSessionStartMs = 0L;
    }

    public static void onActivityResumed(Activity a) {
        if (a == null || a instanceof YouTubeVrSettingsActivity) return;
        enforceHeadsetVolumeCeiling(a);
        long now = System.currentTimeMillis();
        if (isEyeBreakDue(now)) {
            acknowledgeEyeBreak(now);
            try {
                Toast.makeText(a,
                        YouTubeVrCore.t("VR eye rest reminder: take a 2-minute break", "Nhắc nghỉ mắt VR: hãy thư giãn mắt 2 phút nhé"),
                        Toast.LENGTH_LONG).show();
            } catch (Throwable ignored) {
            }
        }
    }

    // 1. COMFORT_VIGNETTE_MOTION_GUARD
    public static int getVignetteMaxPercent() {
        SharedPreferences p = prefs;
        return p == null ? DEFAULT_VIGNETTE_MAX_PCT : Math.max(20, Math.min(80, p.getInt(KEY_VIGNETTE_MAX_ALPHA, DEFAULT_VIGNETTE_MAX_PCT)));
    }

    public static void setVignetteMaxPercent(int pct) {
        SharedPreferences p = prefs;
        if (p != null) p.edit().putInt(KEY_VIGNETTE_MAX_ALPHA, Math.max(20, Math.min(80, pct))).commit();
    }

    public static float computeVignetteOpacity(float angularVelocityDegPerSec) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.COMFORT_VIGNETTE_MOTION_GUARD)) {
            return 0.0f;
        }
        float absVel = Math.abs(angularVelocityDegPerSec);
        if (absVel <= COMFORT_ANGULAR_THRESHOLD_DPS) {
            return 0.0f;
        }
        float norm = Math.min(1.0f, (absVel - COMFORT_ANGULAR_THRESHOLD_DPS) / 135.0f);
        float maxOpacity = getVignetteMaxPercent() / 100.0f;
        YouTubeVrCore.hit(YouTubeVrCore.Feature.COMFORT_VIGNETTE_MOTION_GUARD.featureId);
        return norm * maxOpacity;
    }

    // 2. THERMAL_FRAME_PACING_GUARD
    public static int computeThermalQualityCapHeight(int preferredHeight, int thermalStatus) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.THERMAL_FRAME_PACING_GUARD)) {
            return preferredHeight;
        }
        int base = preferredHeight <= 0 ? 4320 : preferredHeight;
        if (thermalStatus >= 3) {
            YouTubeVrCore.hit(YouTubeVrCore.Feature.THERMAL_FRAME_PACING_GUARD.featureId);
            return Math.min(base, 1440);
        }
        if (thermalStatus >= 2) {
            YouTubeVrCore.hit(YouTubeVrCore.Feature.THERMAL_FRAME_PACING_GUARD.featureId);
            return Math.min(base, 2160);
        }
        return preferredHeight;
    }

    public static int computeTargetVrRefreshHz(int thermalStatus) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.THERMAL_FRAME_PACING_GUARD)) {
            return 90;
        }
        if (thermalStatus >= 3) {
            YouTubeVrCore.hit(YouTubeVrCore.Feature.THERMAL_FRAME_PACING_GUARD.featureId);
            return 60;
        }
        if (thermalStatus >= 2) {
            YouTubeVrCore.hit(YouTubeVrCore.Feature.THERMAL_FRAME_PACING_GUARD.featureId);
            return 72;
        }
        return 90;
    }

    // 3. HIGH_CONTRAST_VR_SUBTITLES (anti-halation warm-white on dark translucent backdrop)
    public static int resolveVrSubtitleTextColor(int stockColor) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.HIGH_CONTRAST_VR_SUBTITLES)) return stockColor;
        YouTubeVrCore.hit(YouTubeVrCore.Feature.HIGH_CONTRAST_VR_SUBTITLES.featureId);
        return 0xFFF5F3EA;
    }

    public static int resolveVrSubtitleBgColor(int stockBg) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.HIGH_CONTRAST_VR_SUBTITLES)) return stockBg;
        return 0xD9000000;
    }

    public static float resolveVrSubtitleScale(float stockScale) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.HIGH_CONTRAST_VR_SUBTITLES)) return stockScale;
        return Math.max(stockScale, 1.15f);
    }

    // 4. SPATIAL_AUDIO_VOLUME_CEILING
    public static int getAudioCeilingPercent() {
        SharedPreferences p = prefs;
        return p == null ? DEFAULT_AUDIO_CEILING_PCT : Math.max(50, Math.min(90, p.getInt(KEY_AUDIO_CEILING_PCT, DEFAULT_AUDIO_CEILING_PCT)));
    }

    public static void setAudioCeilingPercent(int pct) {
        SharedPreferences p = prefs;
        if (p != null) p.edit().putInt(KEY_AUDIO_CEILING_PCT, Math.max(50, Math.min(90, pct))).commit();
    }

    public static int computeSafeHeadsetVolumeIndex(int currentIndex, int maxIndex) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.SPATIAL_AUDIO_VOLUME_CEILING) || maxIndex <= 0) {
            return currentIndex;
        }
        int cap = Math.max(1, Math.round((getAudioCeilingPercent() / 100f) * maxIndex));
        if (currentIndex > cap) {
            YouTubeVrCore.hit(YouTubeVrCore.Feature.SPATIAL_AUDIO_VOLUME_CEILING.featureId);
            return cap;
        }
        return currentIndex;
    }

    public static void enforceHeadsetVolumeCeiling(Context ctx) {
        if (ctx == null || !YouTubeVrCore.isActive(YouTubeVrCore.Feature.SPATIAL_AUDIO_VOLUME_CEILING)) return;
        try {
            AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
            if (am == null) return;
            int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC);
            int cur = am.getStreamVolume(AudioManager.STREAM_MUSIC);
            int safe = computeSafeHeadsetVolumeIndex(cur, max);
            if (safe < cur) am.setStreamVolume(AudioManager.STREAM_MUSIC, safe, 0);
        } catch (Throwable ignored) {
        }
    }

    // 5. SESSION_EYE_BREAK_REMINDER
    public static int getEyeBreakIntervalMinutes() {
        SharedPreferences p = prefs;
        return p == null ? DEFAULT_EYE_BREAK_MIN : Math.max(15, Math.min(90, p.getInt(KEY_EYE_BREAK_MIN, DEFAULT_EYE_BREAK_MIN)));
    }

    public static void setEyeBreakIntervalMinutes(int minutes) {
        SharedPreferences p = prefs;
        if (p != null) p.edit().putInt(KEY_EYE_BREAK_MIN, Math.max(15, Math.min(90, minutes))).commit();
    }

    public static void startVrSessionAt(long startMs) {
        vrSessionStartMs = startMs;
    }

    public static boolean isEyeBreakDue(long nowMs) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.SESSION_EYE_BREAK_REMINDER)) {
            return false;
        }
        if (vrSessionStartMs <= 0L) {
            vrSessionStartMs = nowMs;
            return false;
        }
        boolean due = nowMs >= vrSessionStartMs + getEyeBreakIntervalMinutes() * 60_000L;
        if (due) YouTubeVrCore.hit(YouTubeVrCore.Feature.SESSION_EYE_BREAK_REMINDER.featureId);
        return due;
    }

    public static void acknowledgeEyeBreak(long nowMs) {
        vrSessionStartMs = nowMs;
    }

    // 6. LOCAL_VR_BOOKMARK_NOTES
    public static Map<String, String> getBookmarks() {
        Map<String, String> out = new LinkedHashMap<>();
        SharedPreferences p = prefs;
        if (p == null) return out;
        try {
            JSONObject obj = new JSONObject(p.getString(KEY_BOOKMARKS_JSON, "{}"));
            Iterator<String> it = obj.keys();
            while (it.hasNext() && out.size() < MAX_BOOKMARKS) {
                String k = it.next();
                String v = obj.optString(k, "").trim();
                if (k != null && !k.trim().isEmpty() && !v.isEmpty()) out.put(k.trim(), v);
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static boolean addBookmark(String videoId, int timestampSec, String note) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.LOCAL_VR_BOOKMARK_NOTES)) return false;
        SharedPreferences p = prefs;
        if (p == null || videoId == null || note == null) return false;
        String key = videoId.trim() + "@" + Math.max(0, timestampSec) + "s";
        String val = note.trim();
        if (videoId.trim().isEmpty() || val.isEmpty() || val.length() > 300) return false;
        try {
            JSONObject obj = new JSONObject(p.getString(KEY_BOOKMARKS_JSON, "{}"));
            if (!obj.has(key) && obj.length() >= MAX_BOOKMARKS) return false;
            obj.put(key, val);
            YouTubeVrCore.hit(YouTubeVrCore.Feature.LOCAL_VR_BOOKMARK_NOTES.featureId);
            return p.edit().putString(KEY_BOOKMARKS_JSON, obj.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean removeBookmark(String bookmarkKey) {
        SharedPreferences p = prefs;
        if (p == null || bookmarkKey == null) return false;
        try {
            JSONObject obj = new JSONObject(p.getString(KEY_BOOKMARKS_JSON, "{}"));
            if (!obj.has(bookmarkKey.trim())) return false;
            obj.remove(bookmarkKey.trim());
            return p.edit().putString(KEY_BOOKMARKS_JSON, obj.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }

    public static String exportBookmarksJson() {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.LOCAL_VR_BOOKMARK_NOTES)) return "{}";
        try {
            JSONObject root = new JSONObject();
            root.put("schema", "zaxor-youtubevr-bookmarks-v1");
            JSONObject items = new JSONObject();
            for (Map.Entry<String, String> e : getBookmarks().entrySet()) items.put(e.getKey(), e.getValue());
            root.put("bookmarks", items);
            return root.toString(2);
        } catch (Throwable e) {
            return "{}";
        }
    }

    public static boolean importBookmarksJson(String json) {
        if (!YouTubeVrCore.isActive(YouTubeVrCore.Feature.LOCAL_VR_BOOKMARK_NOTES)) return false;
        if (json == null || json.length() > MAX_JSON_BYTES || json.trim().isEmpty()) return false;
        SharedPreferences p = prefs;
        if (p == null) return false;
        try {
            JSONObject root = new JSONObject(json);
            if (!"zaxor-youtubevr-bookmarks-v1".equals(root.optString("schema"))) return false;
            JSONObject items = root.optJSONObject("bookmarks");
            if (items == null) return false;
            JSONObject clean = new JSONObject();
            Iterator<String> it = items.keys();
            int count = 0;
            while (it.hasNext() && count < MAX_BOOKMARKS) {
                String k = it.next();
                String v = items.optString(k, "").trim();
                if (k != null && !k.trim().isEmpty() && !v.isEmpty() && v.length() <= 300) {
                    clean.put(k.trim(), v);
                    count++;
                }
            }
            return p.edit().putString(KEY_BOOKMARKS_JSON, clean.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }
}
