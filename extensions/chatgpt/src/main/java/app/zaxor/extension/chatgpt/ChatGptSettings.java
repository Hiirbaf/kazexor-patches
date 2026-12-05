// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptSettings.java
// Java / Android API 26+ / SharedPreferences store, Master Pause, sub-options & JSON backup/restore

package app.zaxor.extension.chatgpt;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central state manager for Zaxor ChatGPT patches. Works safely even before {@link #init(Context)}
 * completes (falling back to patch-time defaults) and supports pure-JVM unit testing.
 */
@SuppressWarnings("unused")
public final class ChatGptSettings {

    public static final String PREFS_NAME = "zaxor_chatgpt_patches";

    public static final String KEY_PAUSED = "cg_master_paused";
    public static final String KEY_LANGUAGE = "cg_language";
    public static final String KEY_COPY_MODE = "cg_copy_mode";
    public static final String KEY_EXPORT_FORMAT = "cg_export_format";
    public static final String KEY_EXPORT_SHARE_AFTER = "cg_export_share_after";
    public static final String KEY_EXPORT_INCLUDE_META = "cg_export_include_meta";
    public static final String KEY_SPEAKER_RESPECT_EXTERNAL = "cg_speaker_respect_external";
    public static final String KEY_SCREEN_CAPTURE_MODE = "cg_screen_capture_mode";
    public static final String KEY_AMOLED_ELEVATED = "cg_amoled_elevated";
    public static final String KEY_AMOLED_PRESET = "cg_amoled_preset";
    public static final String KEY_FONT_SCALE_PERCENT = "cg_font_scale_percent";
    public static final String KEY_ORIENTATION_MODE = "cg_orientation_mode";
    public static final String KEY_REGION_COUNTRY = "cg_region_country";
    public static final String KEY_REGION_KEEP_LANG = "cg_region_keep_lang";
    public static final String KEY_REGION_TIMEZONE = "cg_region_timezone";
    public static final String KEY_STATSIG_OVERRIDES_JSON = "cg_statsig_overrides_json";
    public static final String KEY_LOCK_TIMEOUT_SEC = "cg_lock_timeout_sec";
    public static final String KEY_CUSTOM_PROMPTS_JSON = "cg_custom_prompts_json";

    public static final String AMOLED_PRESET_PURE_BLACK = "pure_black";
    public static final String AMOLED_PRESET_MIDNIGHT = "midnight";
    public static final String AMOLED_PRESET_OBSIDIAN = "obsidian";

    public static final String ORIENTATION_SYSTEM = "system";
    public static final String ORIENTATION_AUTO = "auto";
    public static final String ORIENTATION_PORTRAIT = "portrait";
    public static final String ORIENTATION_LANDSCAPE = "landscape";

    public static final String COPY_MODE_PLAIN = "plain";
    public static final String COPY_MODE_STRIP_CITATIONS = "strip_citations";
    public static final String COPY_MODE_PLAIN_CLEAN_LINKS = "plain_clean_links";

    public static final String EXPORT_FORMAT_ASK = "ask";
    public static final String EXPORT_FORMAT_MD = "md";
    public static final String EXPORT_FORMAT_HTML = "html";
    public static final String EXPORT_FORMAT_JSON = "json";
    public static final String EXPORT_FORMAT_TXT = "txt";

    public static final String CAPTURE_MODE_BLOCK = "block";
    public static final String CAPTURE_MODE_ALLOW = "allow";

    private static final Set<String> APPLIED_FEATURES = Collections.synchronizedSet(new HashSet<>());
    private static final Map<String, String> PATCH_DEFAULTS = new ConcurrentHashMap<>();
    private static final Map<String, Object> MEMORY_PREFS = new ConcurrentHashMap<>();

    private static volatile Context appContext;
    private static volatile SharedPreferences prefs;

    private ChatGptSettings() {
    }

    public static void init(Context context) {
        if (context == null) {
            return;
        }
        Context app = context.getApplicationContext();
        if (app == null) {
            app = context;
        }
        appContext = app;
        if (prefs == null) {
            prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        }
    }

    public static Context getAppContext() {
        Context ctx = appContext;
        if (ctx != null) {
            return ctx;
        }
        try {
            ctx = (Context) Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication").invoke(null);
            if (ctx != null) {
                init(ctx);
            }
        } catch (Throwable ignored) {
        }
        return appContext;
    }

    private static SharedPreferences ensurePrefs() {
        SharedPreferences p = prefs;
        if (p != null) {
            return p;
        }
        getAppContext();
        return prefs;
    }

    /** Called from patched {@code MainApplication.onCreate()} for each applied patch. */
    public static void markApplied(String featureId) {
        if (featureId != null && !featureId.isEmpty()) {
            APPLIED_FEATURES.add(featureId);
        }
    }

    /** Called from patched {@code MainApplication.onCreate()} as {@code "key=value"}. */
    public static void applyPatchDefault(String keyEqValue) {
        if (keyEqValue == null) {
            return;
        }
        int eq = keyEqValue.indexOf('=');
        if (eq > 0) {
            PATCH_DEFAULTS.put(keyEqValue.substring(0, eq), keyEqValue.substring(eq + 1));
        }
    }

    public static boolean isApplied(ChatGptPatchFeature feature) {
        return feature != null && APPLIED_FEATURES.contains(feature.id);
    }

    public static boolean isApplied(String featureId) {
        return featureId != null && APPLIED_FEATURES.contains(featureId);
    }

    public static int getAppliedCount() {
        return APPLIED_FEATURES.size();
    }

    public static boolean isPaused() {
        return getBoolean(KEY_PAUSED, false);
    }

    public static void setPaused(boolean paused) {
        putBoolean(KEY_PAUSED, paused);
    }

    /**
     * Primary runtime gate invoked by bytecode hooks. Returns {@code true} only when the feature
     * is enabled by the user (or its default) and Master Pause is OFF.
     */
    public static boolean isActive(String featureId) {
        if (featureId == null || isPaused()) {
            return false;
        }
        ChatGptPatchFeature feature = ChatGptPatchFeature.byId(featureId);
        if (feature == null) {
            return false;
        }
        if (!feature.isToggleable()) {
            return true;
        }
        boolean def = feature.defaultEnabled;
        String override = PATCH_DEFAULTS.get(feature.id);
        if ("true".equalsIgnoreCase(override)) {
            def = true;
        } else if ("false".equalsIgnoreCase(override)) {
            def = false;
        }
        return getBoolean(feature.prefKey, def);
    }

    public static boolean isActive(ChatGptPatchFeature feature) {
        return feature != null && isActive(feature.id);
    }

    /**
     * Returns the user's saved toggle state ignoring Master Pause so Settings switches keep their
     * true configured state while paused.
     */
    public static boolean isFeatureEnabled(ChatGptPatchFeature feature) {
        if (feature == null) {
            return false;
        }
        if (!feature.isToggleable()) {
            return true;
        }
        boolean def = feature.defaultEnabled;
        String override = PATCH_DEFAULTS.get(feature.id);
        if ("true".equalsIgnoreCase(override)) {
            def = true;
        } else if ("false".equalsIgnoreCase(override)) {
            def = false;
        }
        return getBoolean(feature.prefKey, def);
    }

    public static void setFeatureEnabled(ChatGptPatchFeature feature, boolean enabled) {
        if (feature != null && feature.prefKey != null) {
            putBoolean(feature.prefKey, enabled);
        }
    }

    public static String getLanguage() {
        return getString(KEY_LANGUAGE, defaultString(KEY_LANGUAGE, ChatGptI18n.LANG_AUTO));
    }

    public static void setLanguage(String lang) {
        putString(KEY_LANGUAGE, lang == null ? ChatGptI18n.LANG_AUTO : lang);
    }

    public static String getCopyMode() {
        return getString(KEY_COPY_MODE, defaultString(KEY_COPY_MODE, COPY_MODE_PLAIN_CLEAN_LINKS));
    }

    public static void setCopyMode(String mode) {
        putString(KEY_COPY_MODE, mode == null ? COPY_MODE_PLAIN_CLEAN_LINKS : mode);
    }

    public static String getExportFormat() {
        return getString(KEY_EXPORT_FORMAT, defaultString(KEY_EXPORT_FORMAT, EXPORT_FORMAT_ASK));
    }

    public static void setExportFormat(String format) {
        putString(KEY_EXPORT_FORMAT, format == null ? EXPORT_FORMAT_ASK : format);
    }

    public static boolean isExportShareAfter() {
        return getBoolean(KEY_EXPORT_SHARE_AFTER, defaultBoolean(KEY_EXPORT_SHARE_AFTER, true));
    }

    public static void setExportShareAfter(boolean share) {
        putBoolean(KEY_EXPORT_SHARE_AFTER, share);
    }

    public static boolean isExportIncludeMeta() {
        return getBoolean(KEY_EXPORT_INCLUDE_META, defaultBoolean(KEY_EXPORT_INCLUDE_META, true));
    }

    public static void setExportIncludeMeta(boolean include) {
        putBoolean(KEY_EXPORT_INCLUDE_META, include);
    }

    public static boolean isSpeakerRespectExternal() {
        return getBoolean(KEY_SPEAKER_RESPECT_EXTERNAL, defaultBoolean(KEY_SPEAKER_RESPECT_EXTERNAL, true));
    }

    public static void setSpeakerRespectExternal(boolean respect) {
        putBoolean(KEY_SPEAKER_RESPECT_EXTERNAL, respect);
    }

    public static String getScreenCaptureMode() {
        return getString(KEY_SCREEN_CAPTURE_MODE, defaultString(KEY_SCREEN_CAPTURE_MODE, CAPTURE_MODE_BLOCK));
    }

    public static void setScreenCaptureMode(String mode) {
        putString(KEY_SCREEN_CAPTURE_MODE, mode == null ? CAPTURE_MODE_BLOCK : mode);
    }

    public static boolean isAmoledElevated() {
        return getBoolean(KEY_AMOLED_ELEVATED, defaultBoolean(KEY_AMOLED_ELEVATED, true));
    }

    public static void setAmoledElevated(boolean elevated) {
        putBoolean(KEY_AMOLED_ELEVATED, elevated);
    }

    public static String getAmoledPreset() {
        return getString(KEY_AMOLED_PRESET, defaultString(KEY_AMOLED_PRESET, AMOLED_PRESET_PURE_BLACK));
    }

    public static void setAmoledPreset(String preset) {
        putString(KEY_AMOLED_PRESET, preset == null ? AMOLED_PRESET_PURE_BLACK : preset);
    }

    public static int getFontScalePercent() {
        String raw = getString(KEY_FONT_SCALE_PERCENT, defaultString(KEY_FONT_SCALE_PERCENT, "100"));
        try {
            int val = Integer.parseInt(raw.trim());
            return Math.max(80, Math.min(140, val));
        } catch (Throwable ignored) {
            return 100;
        }
    }

    public static void setFontScalePercent(int percent) {
        int clamped = Math.max(80, Math.min(140, percent));
        putString(KEY_FONT_SCALE_PERCENT, Integer.toString(clamped));
    }

    public static String getOrientationMode() {
        return getString(KEY_ORIENTATION_MODE, defaultString(KEY_ORIENTATION_MODE, ORIENTATION_AUTO));
    }

    public static void setOrientationMode(String mode) {
        putString(KEY_ORIENTATION_MODE, mode == null ? ORIENTATION_AUTO : mode);
    }

    public static String getRegionCountry() {
        return getString(KEY_REGION_COUNTRY, defaultString(KEY_REGION_COUNTRY, "US"));
    }

    public static void setRegionCountry(String country) {
        putString(KEY_REGION_COUNTRY, country == null ? "US" : country.trim().toUpperCase(java.util.Locale.ROOT));
    }

    public static boolean isRegionKeepLanguage() {
        return getBoolean(KEY_REGION_KEEP_LANG, defaultBoolean(KEY_REGION_KEEP_LANG, true));
    }

    public static void setRegionKeepLanguage(boolean keep) {
        putBoolean(KEY_REGION_KEEP_LANG, keep);
    }

    public static String getRegionTimeZone() {
        return getString(KEY_REGION_TIMEZONE, defaultString(KEY_REGION_TIMEZONE, ""));
    }

    public static void setRegionTimeZone(String tz) {
        putString(KEY_REGION_TIMEZONE, tz == null ? "" : tz.trim());
    }

    public static String getStatsigOverridesJson() {
        return getString(KEY_STATSIG_OVERRIDES_JSON, "");
    }

    public static void setStatsigOverridesJson(String json) {
        putString(KEY_STATSIG_OVERRIDES_JSON, json == null ? "" : json);
        ChatGptStatsig.invalidateCache();
    }

    public static int getLockTimeoutSec() {
        String raw = getString(KEY_LOCK_TIMEOUT_SEC, defaultString(KEY_LOCK_TIMEOUT_SEC, "60"));
        try {
            int val = Integer.parseInt(raw.trim());
            return Math.max(0, Math.min(3600, val));
        } catch (Throwable ignored) {
            return 60;
        }
    }

    public static void setLockTimeoutSec(int seconds) {
        int clamped = Math.max(0, Math.min(3600, seconds));
        putString(KEY_LOCK_TIMEOUT_SEC, Integer.toString(clamped));
    }

    public static String getCustomPromptsJson() {
        return getString(KEY_CUSTOM_PROMPTS_JSON, "");
    }

    public static void setCustomPromptsJson(String json) {
        putString(KEY_CUSTOM_PROMPTS_JSON, json == null ? "" : json);
    }

    /** Exports all Zaxor ChatGPT preferences to a portable JSON backup string. */
    public static String exportSettingsJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("schema", "zaxor-chatgpt-settings-v1");
            root.put("paused", isPaused());
            root.put("language", getLanguage());
            root.put("copy_mode", getCopyMode());
            root.put("export_format", getExportFormat());
            root.put("export_share_after", isExportShareAfter());
            root.put("export_include_meta", isExportIncludeMeta());
            root.put("speaker_respect_external", isSpeakerRespectExternal());
            root.put("screen_capture_mode", getScreenCaptureMode());
            root.put("amoled_elevated", isAmoledElevated());
            root.put("amoled_preset", getAmoledPreset());
            root.put("font_scale_percent", getFontScalePercent());
            root.put("orientation_mode", getOrientationMode());
            root.put("region_country", getRegionCountry());
            root.put("region_keep_lang", isRegionKeepLanguage());
            root.put("region_timezone", getRegionTimeZone());
            root.put("lock_timeout_sec", getLockTimeoutSec());
            String statsigJson = getStatsigOverridesJson();
            if (!statsigJson.isEmpty()) {
                root.put("statsig_overrides", statsigJson);
            }
            JSONObject toggles = new JSONObject();
            for (ChatGptPatchFeature f : ChatGptPatchFeature.values()) {
                if (f.isToggleable()) {
                    toggles.put(f.id, getBoolean(f.prefKey, f.defaultEnabled));
                }
            }
            root.put("features", toggles);
            String prompts = getCustomPromptsJson();
            if (!prompts.isEmpty()) {
                root.put("custom_prompts", prompts);
            }
            return root.toString(2);
        } catch (Throwable t) {
            ChatGptLogger.error("Settings", "Export JSON failed", t);
            return "{}";
        }
    }

    /** Imports preferences from a JSON string created by {@link #exportSettingsJson()}. */
    public static int importSettingsJson(String rawJson) {
        if (rawJson == null || rawJson.trim().isEmpty()) {
            return 0;
        }
        try {
            JSONObject root = new JSONObject(rawJson);
            int applied = 0;
            if (root.has("paused")) {
                setPaused(root.optBoolean("paused", false));
                applied++;
            }
            if (root.has("language")) {
                setLanguage(root.optString("language", ChatGptI18n.LANG_AUTO));
                applied++;
            }
            if (root.has("copy_mode")) {
                setCopyMode(root.optString("copy_mode", COPY_MODE_PLAIN_CLEAN_LINKS));
                applied++;
            }
            if (root.has("export_format")) {
                setExportFormat(root.optString("export_format", EXPORT_FORMAT_ASK));
                applied++;
            }
            if (root.has("export_share_after")) {
                setExportShareAfter(root.optBoolean("export_share_after", true));
                applied++;
            }
            if (root.has("export_include_meta")) {
                setExportIncludeMeta(root.optBoolean("export_include_meta", true));
                applied++;
            }
            if (root.has("speaker_respect_external")) {
                setSpeakerRespectExternal(root.optBoolean("speaker_respect_external", true));
                applied++;
            }
            if (root.has("screen_capture_mode")) {
                setScreenCaptureMode(root.optString("screen_capture_mode", CAPTURE_MODE_BLOCK));
                applied++;
            }
            if (root.has("amoled_elevated")) {
                setAmoledElevated(root.optBoolean("amoled_elevated", true));
                applied++;
            }
            if (root.has("amoled_preset")) {
                setAmoledPreset(root.optString("amoled_preset", AMOLED_PRESET_PURE_BLACK));
                applied++;
            }
            if (root.has("font_scale_percent")) {
                setFontScalePercent(root.optInt("font_scale_percent", 100));
                applied++;
            }
            if (root.has("orientation_mode")) {
                setOrientationMode(root.optString("orientation_mode", ORIENTATION_AUTO));
                applied++;
            }
            if (root.has("region_country")) {
                setRegionCountry(root.optString("region_country", "US"));
                applied++;
            }
            if (root.has("region_keep_lang")) {
                setRegionKeepLanguage(root.optBoolean("region_keep_lang", true));
                applied++;
            }
            if (root.has("region_timezone")) {
                setRegionTimeZone(root.optString("region_timezone", ""));
                applied++;
            }
            if (root.has("lock_timeout_sec")) {
                setLockTimeoutSec(root.optInt("lock_timeout_sec", 60));
                applied++;
            }
            if (root.has("statsig_overrides")) {
                setStatsigOverridesJson(root.optString("statsig_overrides", ""));
                applied++;
            }
            JSONObject toggles = root.optJSONObject("features");
            if (toggles != null) {
                Iterator<String> keys = toggles.keys();
                while (keys.hasNext()) {
                    String id = keys.next();
                    ChatGptPatchFeature f = ChatGptPatchFeature.byId(id);
                    if (f != null && f.isToggleable()) {
                        setFeatureEnabled(f, toggles.optBoolean(id, f.defaultEnabled));
                        applied++;
                    }
                }
            }
            if (root.has("custom_prompts")) {
                setCustomPromptsJson(root.optString("custom_prompts", ""));
                applied++;
            }
            return applied;
        } catch (Throwable t) {
            ChatGptLogger.error("Settings", "Import JSON failed", t);
            return -1;
        }
    }

    public static void resetAll() {
        SharedPreferences p = ensurePrefs();
        if (p != null) {
            p.edit().clear().apply();
        }
        MEMORY_PREFS.clear();
        ChatGptStatsig.invalidateCache();
    }

    private static String defaultString(String key, String fallback) {
        String val = PATCH_DEFAULTS.get(key);
        return val == null || val.isEmpty() ? fallback : val;
    }

    private static boolean defaultBoolean(String key, boolean fallback) {
        String val = PATCH_DEFAULTS.get(key);
        if ("true".equalsIgnoreCase(val)) {
            return true;
        }
        if ("false".equalsIgnoreCase(val)) {
            return false;
        }
        return fallback;
    }

    static boolean getBoolean(String key, boolean defaultValue) {
        SharedPreferences p = ensurePrefs();
        if (p != null) {
            return p.getBoolean(key, defaultValue);
        }
        Object v = MEMORY_PREFS.get(key);
        return v instanceof Boolean ? (Boolean) v : defaultValue;
    }

    static void putBoolean(String key, boolean value) {
        SharedPreferences p = ensurePrefs();
        if (p != null) {
            p.edit().putBoolean(key, value).apply();
        }
        MEMORY_PREFS.put(key, value);
    }

    static String getString(String key, String defaultValue) {
        SharedPreferences p = ensurePrefs();
        if (p != null) {
            return p.getString(key, defaultValue);
        }
        Object v = MEMORY_PREFS.get(key);
        return v instanceof String ? (String) v : defaultValue;
    }

    static void putString(String key, String value) {
        SharedPreferences p = ensurePrefs();
        if (p != null) {
            p.edit().putString(key, value).apply();
        }
        MEMORY_PREFS.put(key, value);
    }

    /** Test-only reset. */
    static void resetForTest() {
        APPLIED_FEATURES.clear();
        PATCH_DEFAULTS.clear();
        MEMORY_PREFS.clear();
        prefs = null;
        appContext = null;
    }
}
