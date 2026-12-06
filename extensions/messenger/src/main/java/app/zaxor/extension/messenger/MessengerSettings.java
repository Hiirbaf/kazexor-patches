package app.zaxor.extension.messenger;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lock-free cached settings store for Messenger X0R.
 *
 * <p>All hot-path feature queries read from in-memory volatile/ConcurrentHashMap caches rather than
 * hitting SharedPreferences on render or IPC threads, eliminating the CPU spin bug seen in legacy
 * Messenger patch suites.
 */
public final class MessengerSettings {
    private static final String PREFS_NAME = "zaxor_messenger_patches";
    private static final int BACKUP_SCHEMA_VERSION = 1;
    private static final int MAX_BACKUP_JSON_CHARS = 65_536;

    public static final String KEY_PAUSED = "msg_master_paused";
    public static final String KEY_LANGUAGE = "msg_language";
    public static final String KEY_QUICK_PILL = "msg_show_quick_pill";
    public static final String KEY_NOTE_LIMIT = "msg_note_char_limit";
    public static final String KEY_QUICKSNAP_AUTOSAVE = "msg_quicksnap_autosave";
    public static final String KEY_BUBBLES_MODE = "msg_bubbles_mode";
    public static final String KEY_REFRESH_RATE_HZ = "msg_refresh_rate_hz";
    public static final String KEY_STORY_RING_PCT = "msg_story_ring_pct";
    public static final String KEY_HOME_HEADER_TEXT = "msg_home_header_text";
    public static final String KEY_HOME_HEADER_CENTER = "msg_home_header_center";
    public static final String KEY_HIDDEN_WORDS = "msg_hidden_words";
    public static final String KEY_AUTO_REPLY_KEYWORDS = "msg_auto_reply_keywords";
    public static final String KEY_AUTO_REPLY_TEXT = "msg_auto_reply_text";
    public static final String KEY_AUTO_REPLY_COOLDOWN_SEC = "msg_auto_reply_cooldown_sec";
    public static final String KEY_SHOW_TAB_MENU = "msg_show_tab_menu";
    public static final String KEY_SHOW_TAB_SETTINGS = "msg_show_tab_settings";
    public static final String KEY_SHOW_TAB_INSTANTS = "msg_show_tab_instants";
    public static final String KEY_SHOW_TAB_PEOPLE = "msg_show_tab_people";

    private static final Set<String> APPLIED_FEATURES = ConcurrentHashMap.newKeySet();
    private static final ConcurrentHashMap<String, String> PATCH_DEFAULTS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Object> CACHE = new ConcurrentHashMap<>();

    private static volatile Context appContext;
    private static volatile SharedPreferences prefs;
    private static volatile boolean cacheHydrated;
    private static volatile boolean cachedPaused;

    private MessengerSettings() {}

    public static synchronized void init(Context context) {
        if (context != null) {
            Context app = context.getApplicationContext();
            appContext = app != null ? app : context;
        }
        if (appContext == null) {
            appContext = tryActivityThreadApplication();
        }
        if (appContext != null && prefs == null) {
            try {
                prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                reloadCacheFromPrefs();
            } catch (Throwable t) {
                MessengerLogger.w("SharedPreferences init deferred: " + t.getMessage());
            }
        }
    }

    public static Context getAppContext() {
        if (appContext == null) {
            appContext = tryActivityThreadApplication();
        }
        return appContext;
    }

    @SuppressLint("PrivateApi")
    private static Context tryActivityThreadApplication() {
        try {
            return (Context) Class.forName("android.app.ActivityThread")
                    .getMethod("currentApplication")
                    .invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void reloadCacheFromPrefs() {
        SharedPreferences sp = prefs;
        if (sp == null) return;
        Map<String, ?> all = sp.getAll();
        CACHE.clear();
        if (all != null) {
            for (Map.Entry<String, ?> e : all.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    CACHE.put(e.getKey(), e.getValue());
                }
            }
        }
        cacheHydrated = true;
        cachedPaused = getBooleanRaw(KEY_PAUSED, false);
    }

    public static void markApplied(String featureId) {
        if (featureId != null && !featureId.isEmpty()) {
            APPLIED_FEATURES.add(featureId);
        }
    }

    public static boolean isApplied(MessengerPatchFeature feature) {
        return feature != null && APPLIED_FEATURES.contains(feature.id);
    }

    public static boolean isApplied(String featureId) {
        return featureId != null && APPLIED_FEATURES.contains(featureId);
    }

    public static int getAppliedCount() {
        return APPLIED_FEATURES.size();
    }

    public static Set<String> getAppliedFeatureIds() {
        return Collections.unmodifiableSet(APPLIED_FEATURES);
    }

    public static void applyPatchDefault(String keyValue) {
        if (keyValue == null) return;
        int eq = keyValue.indexOf('=');
        if (eq <= 0) return;
        String key = keyValue.substring(0, eq).trim();
        String val = keyValue.substring(eq + 1).trim();
        if (!key.isEmpty()) {
            PATCH_DEFAULTS.put(key, val);
        }
    }

    public static boolean isPaused() {
        return cachedPaused || MessengerLogger.isSafeMode();
    }

    public static boolean isMasterPausedFlag() {
        return cachedPaused;
    }

    public static void setPaused(boolean paused) {
        cachedPaused = paused;
        putBoolean(KEY_PAUSED, paused);
        MessengerLogger.i("Master Pause -> " + paused);
    }

    public static String getLanguage() {
        return getString(KEY_LANGUAGE, patchDefaultString(KEY_LANGUAGE, "auto"));
    }

    public static void setLanguage(String lang) {
        String clean = ("vi".equalsIgnoreCase(lang) || "en".equalsIgnoreCase(lang))
                ? lang.toLowerCase(Locale.ROOT)
                : "auto";
        putString(KEY_LANGUAGE, clean);
    }

    public static boolean isQuickPillEnabled() {
        return getBooleanRaw(KEY_QUICK_PILL, patchDefaultBoolean(KEY_QUICK_PILL, true));
    }

    public static void setQuickPillEnabled(boolean enabled) {
        putBoolean(KEY_QUICK_PILL, enabled);
    }

    public static int getNoteCharLimit() {
        int val = getInt(KEY_NOTE_LIMIT, patchDefaultInt(KEY_NOTE_LIMIT, 250));
        if (val < 60) return 60;
        if (val > 500) return 500;
        return val;
    }

    public static void setNoteCharLimit(int limit) {
        int clamped = Math.max(60, Math.min(500, limit));
        putInt(KEY_NOTE_LIMIT, clamped);
    }

    public static boolean isQuicksnapAutoSaveEnabled() {
        return getBooleanRaw(KEY_QUICKSNAP_AUTOSAVE, patchDefaultBoolean(KEY_QUICKSNAP_AUTOSAVE, false));
    }

    public static void setQuicksnapAutoSaveEnabled(boolean enabled) {
        putBoolean(KEY_QUICKSNAP_AUTOSAVE, enabled);
    }

    /** "chat_heads" (default when enabled), "bubbles" (Android 11+ native), or "stock". */
    public static String getBubblesMode() {
        String raw = getString(KEY_BUBBLES_MODE, patchDefaultString(KEY_BUBBLES_MODE, "chat_heads"));
        if ("bubbles".equals(raw) || "stock".equals(raw) || "chat_heads".equals(raw)) return raw;
        return "chat_heads";
    }

    public static void setBubblesMode(String mode) {
        String clean = ("bubbles".equals(mode) || "stock".equals(mode)) ? mode : "chat_heads";
        putString(KEY_BUBBLES_MODE, clean);
    }

    /** 0 = system default, -1 = max supported Hz, or 60 / 90 / 120. */
    public static int getRefreshRateHz() {
        int hz = getInt(KEY_REFRESH_RATE_HZ, patchDefaultInt(KEY_REFRESH_RATE_HZ, -1));
        if (hz == -1 || hz == 0 || hz == 60 || hz == 90 || hz == 120 || hz == 144) return hz;
        return -1;
    }

    public static void setRefreshRateHz(int hz) {
        int clean = (hz == -1 || hz == 0 || hz == 60 || hz == 90 || hz == 120 || hz == 144) ? hz : -1;
        putInt(KEY_REFRESH_RATE_HZ, clean);
    }

    /** Story ring stroke percentage: 40..100 (default 55). */
    public static int getStoryRingPct() {
        int pct = getInt(KEY_STORY_RING_PCT, patchDefaultInt(KEY_STORY_RING_PCT, 55));
        return Math.max(30, Math.min(100, pct));
    }

    public static void setStoryRingPct(int pct) {
        putInt(KEY_STORY_RING_PCT, Math.max(30, Math.min(100, pct)));
    }

    public static String getHomeHeaderText() {
        return getString(KEY_HOME_HEADER_TEXT, "");
    }

    public static void setHomeHeaderText(String text) {
        String clean = text == null ? "" : text.trim();
        if (clean.length() > 40) clean = clean.substring(0, 40);
        putString(KEY_HOME_HEADER_TEXT, clean);
    }

    public static boolean isHomeHeaderCentered() {
        return getBooleanRaw(KEY_HOME_HEADER_CENTER, false);
    }

    public static void setHomeHeaderCentered(boolean centered) {
        putBoolean(KEY_HOME_HEADER_CENTER, centered);
    }

    public static String getHiddenWordsCsv() {
        return getString(KEY_HIDDEN_WORDS, "");
    }

    public static void setHiddenWordsCsv(String csv) {
        String clean = csv == null ? "" : csv.trim();
        if (clean.length() > 1000) clean = clean.substring(0, 1000);
        putString(KEY_HIDDEN_WORDS, clean);
    }

    public static String getAutoReplyKeywordsCsv() {
        return getString(KEY_AUTO_REPLY_KEYWORDS, "");
    }

    public static void setAutoReplyKeywordsCsv(String csv) {
        String clean = csv == null ? "" : csv.trim();
        if (clean.length() > 500) clean = clean.substring(0, 500);
        putString(KEY_AUTO_REPLY_KEYWORDS, clean);
    }

    public static String getAutoReplyText() {
        return getString(KEY_AUTO_REPLY_TEXT, "");
    }

    public static void setAutoReplyText(String text) {
        String clean = text == null ? "" : text.trim();
        if (clean.length() > 500) clean = clean.substring(0, 500);
        putString(KEY_AUTO_REPLY_TEXT, clean);
    }

    public static int getAutoReplyCooldownSec() {
        int sec = getInt(KEY_AUTO_REPLY_COOLDOWN_SEC, 300);
        return Math.max(5, Math.min(86400, sec));
    }

    public static void setAutoReplyCooldownSec(int sec) {
        putInt(KEY_AUTO_REPLY_COOLDOWN_SEC, Math.max(5, Math.min(86400, sec)));
    }

    public static boolean isShowTabMenu() { return getBooleanRaw(KEY_SHOW_TAB_MENU, true); }
    public static void setShowTabMenu(boolean v) { putBoolean(KEY_SHOW_TAB_MENU, v); }
    public static boolean isShowTabSettings() { return getBooleanRaw(KEY_SHOW_TAB_SETTINGS, false); }
    public static void setShowTabSettings(boolean v) { putBoolean(KEY_SHOW_TAB_SETTINGS, v); }
    public static boolean isShowTabInstants() { return getBooleanRaw(KEY_SHOW_TAB_INSTANTS, false); }
    public static void setShowTabInstants(boolean v) { putBoolean(KEY_SHOW_TAB_INSTANTS, v); }
    public static boolean isShowTabPeople() { return getBooleanRaw(KEY_SHOW_TAB_PEOPLE, false); }
    public static void setShowTabPeople(boolean v) { putBoolean(KEY_SHOW_TAB_PEOPLE, v); }

    /**
     * Hot-path feature check: O(1) lock-free lookup respecting Master Pause, CrashGuard safe mode,
     * applied patch set, and mutual-exclusion conflict guards.
     */
    public static boolean isActive(MessengerPatchFeature feature) {
        if (feature == null) return false;
        if (isPaused()) return false;
        if (!APPLIED_FEATURES.contains(feature.id)) return false;
        if (!feature.isToggleable()) return true;
        return getFeatureEnabled(feature);
    }

    public static boolean isActiveById(String featureId) {
        MessengerPatchFeature feature = MessengerPatchFeature.byId(featureId);
        return isActive(feature);
    }

    public static boolean getFeatureEnabled(MessengerPatchFeature feature) {
        if (feature == null) return false;
        if (!feature.isToggleable()) return true;
        boolean def = patchDefaultBoolean(feature.prefKey, feature.defaultEnabled);
        return getBooleanRaw(feature.prefKey, def);
    }

    public static void setFeatureEnabled(MessengerPatchFeature feature, boolean enabled) {
        if (feature == null || !feature.isToggleable()) return;
        putBoolean(feature.prefKey, enabled);
        // Conflict guard: Allow screenshots and Secure chat (FLAG_SECURE) are mutually exclusive.
        if (enabled && feature == MessengerPatchFeature.SECURE_CHAT
                && getFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS)) {
            putBoolean(MessengerPatchFeature.ALLOW_SCREENSHOTS.prefKey, false);
            MessengerLogger.i("Conflict guard: disabled allow_screenshots because secure_chat was enabled.");
        } else if (enabled && feature == MessengerPatchFeature.ALLOW_SCREENSHOTS
                && getFeatureEnabled(MessengerPatchFeature.SECURE_CHAT)) {
            putBoolean(MessengerPatchFeature.SECURE_CHAT.prefKey, false);
            MessengerLogger.i("Conflict guard: disabled secure_chat because allow_screenshots was enabled.");
        }
    }

    public static boolean getBooleanRaw(String key, boolean defaultValue) {
        Object cached = CACHE.get(key);
        if (cached instanceof Boolean) {
            return (Boolean) cached;
        }
        if (cacheHydrated) {
            return defaultValue;
        }
        SharedPreferences sp = ensurePrefs();
        if (sp != null) {
            if (cacheHydrated) {
                Object retry = CACHE.get(key);
                return retry instanceof Boolean ? (Boolean) retry : defaultValue;
            }
            if (sp.contains(key)) {
                try {
                    boolean v = sp.getBoolean(key, defaultValue);
                    CACHE.put(key, v);
                    return v;
                } catch (ClassCastException ignored) {}
            }
        }
        return defaultValue;
    }

    public static void putBoolean(String key, boolean value) {
        CACHE.put(key, value);
        if (KEY_PAUSED.equals(key)) cachedPaused = value;
        SharedPreferences sp = ensurePrefs();
        if (sp != null) {
            sp.edit().putBoolean(key, value).apply();
        }
    }

    public static int getInt(String key, int defaultValue) {
        Object cached = CACHE.get(key);
        if (cached instanceof Number) {
            return ((Number) cached).intValue();
        }
        if (cacheHydrated) {
            return defaultValue;
        }
        SharedPreferences sp = ensurePrefs();
        if (sp != null) {
            if (cacheHydrated) {
                Object retry = CACHE.get(key);
                return retry instanceof Number ? ((Number) retry).intValue() : defaultValue;
            }
            if (sp.contains(key)) {
                try {
                    int v = sp.getInt(key, defaultValue);
                    CACHE.put(key, v);
                    return v;
                } catch (ClassCastException ignored) {}
            }
        }
        return defaultValue;
    }

    public static void putInt(String key, int value) {
        CACHE.put(key, value);
        SharedPreferences sp = ensurePrefs();
        if (sp != null) {
            sp.edit().putInt(key, value).apply();
        }
    }

    public static String getString(String key, String defaultValue) {
        Object cached = CACHE.get(key);
        if (cached instanceof String) {
            return (String) cached;
        }
        if (cacheHydrated) {
            return defaultValue;
        }
        SharedPreferences sp = ensurePrefs();
        if (sp != null) {
            if (cacheHydrated) {
                Object retry = CACHE.get(key);
                return retry instanceof String ? (String) retry : defaultValue;
            }
            if (sp.contains(key)) {
                try {
                    String v = sp.getString(key, defaultValue);
                    if (v != null) {
                        CACHE.put(key, v);
                        return v;
                    }
                } catch (ClassCastException ignored) {}
            }
        }
        return defaultValue;
    }

    public static void putString(String key, String value) {
        if (value == null) {
            CACHE.remove(key);
        } else {
            CACHE.put(key, value);
        }
        SharedPreferences sp = ensurePrefs();
        if (sp != null) {
            sp.edit().putString(key, value).apply();
        }
    }

    private static SharedPreferences ensurePrefs() {
        if (prefs == null) {
            init(null);
        }
        return prefs;
    }

    private static boolean patchDefaultBoolean(String key, boolean fallback) {
        String raw = PATCH_DEFAULTS.get(key);
        if ("true".equalsIgnoreCase(raw)) return true;
        if ("false".equalsIgnoreCase(raw)) return false;
        return fallback;
    }

    private static int patchDefaultInt(String key, int fallback) {
        String raw = PATCH_DEFAULTS.get(key);
        if (raw == null) return fallback;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private static String patchDefaultString(String key, String fallback) {
        String raw = PATCH_DEFAULTS.get(key);
        return (raw == null || raw.isEmpty()) ? fallback : raw;
    }

    private static boolean isAllowedBackupKey(String key) {
        if (key == null || !key.startsWith("msg_")) return false;
        if (KEY_PAUSED.equals(key) || KEY_LANGUAGE.equals(key)
                || KEY_QUICK_PILL.equals(key) || KEY_NOTE_LIMIT.equals(key)
                || KEY_QUICKSNAP_AUTOSAVE.equals(key)
                || KEY_BUBBLES_MODE.equals(key) || KEY_REFRESH_RATE_HZ.equals(key)
                || KEY_STORY_RING_PCT.equals(key) || KEY_HOME_HEADER_TEXT.equals(key)
                || KEY_HOME_HEADER_CENTER.equals(key) || KEY_HIDDEN_WORDS.equals(key)
                || KEY_AUTO_REPLY_KEYWORDS.equals(key) || KEY_AUTO_REPLY_TEXT.equals(key)
                || KEY_AUTO_REPLY_COOLDOWN_SEC.equals(key)
                || KEY_SHOW_TAB_MENU.equals(key) || KEY_SHOW_TAB_SETTINGS.equals(key)
                || KEY_SHOW_TAB_INSTANTS.equals(key) || KEY_SHOW_TAB_PEOPLE.equals(key)) {
            return true;
        }
        for (MessengerPatchFeature f : MessengerPatchFeature.values()) {
            if (key.equals(f.prefKey)) return true;
        }
        return false;
    }

    /**
     * Exports strictly allowlisted non-sensitive settings to JSON (fixes HushMessenger #318).
     */
    public static String exportJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("schema", "zaxor-messenger-settings");
            root.put("version", BACKUP_SCHEMA_VERSION);
            JSONObject settings = new JSONObject();
            settings.put(KEY_PAUSED, cachedPaused);
            settings.put(KEY_LANGUAGE, getLanguage());
            settings.put(KEY_QUICK_PILL, isQuickPillEnabled());
            settings.put(KEY_NOTE_LIMIT, getNoteCharLimit());
            settings.put(KEY_QUICKSNAP_AUTOSAVE, isQuicksnapAutoSaveEnabled());
            settings.put(KEY_BUBBLES_MODE, getBubblesMode());
            settings.put(KEY_REFRESH_RATE_HZ, getRefreshRateHz());
            settings.put(KEY_STORY_RING_PCT, getStoryRingPct());
            settings.put(KEY_HOME_HEADER_TEXT, getHomeHeaderText());
            settings.put(KEY_HOME_HEADER_CENTER, isHomeHeaderCentered());
            settings.put(KEY_HIDDEN_WORDS, getHiddenWordsCsv());
            settings.put(KEY_AUTO_REPLY_KEYWORDS, getAutoReplyKeywordsCsv());
            settings.put(KEY_AUTO_REPLY_TEXT, getAutoReplyText());
            settings.put(KEY_AUTO_REPLY_COOLDOWN_SEC, getAutoReplyCooldownSec());
            settings.put(KEY_SHOW_TAB_MENU, isShowTabMenu());
            settings.put(KEY_SHOW_TAB_SETTINGS, isShowTabSettings());
            settings.put(KEY_SHOW_TAB_INSTANTS, isShowTabInstants());
            settings.put(KEY_SHOW_TAB_PEOPLE, isShowTabPeople());
            for (MessengerPatchFeature f : MessengerPatchFeature.values()) {
                if (f.isToggleable()) {
                    settings.put(f.prefKey, getFeatureEnabled(f));
                }
            }
            root.put("settings", settings);
            return root.toString(2);
        } catch (Throwable t) {
            MessengerLogger.e("exportJson failed", t);
            return "{}";
        }
    }

    /**
     * Imports allowlisted settings from JSON; rejects malformed schemas safely.
     *
     * @return number of settings applied, or -1 if invalid JSON/schema.
     */
    public static int importJson(String json) {
        if (json == null || json.length() > MAX_BACKUP_JSON_CHARS || json.trim().isEmpty()) return -1;
        try {
            JSONObject root = new JSONObject(json);
            if (!"zaxor-messenger-settings".equals(root.optString("schema"))) {
                return -1;
            }
            int version = root.optInt("version", -1);
            if (version != BACKUP_SCHEMA_VERSION) {
                return -1;
            }
            JSONObject settings = root.optJSONObject("settings");
            if (settings == null) return -1;

            int applied = 0;
            Map<String, Object> staged = new HashMap<>();
            Iterator<String> keys = settings.keys();
            while (keys.hasNext()) {
                String k = keys.next();
                if (!isAllowedBackupKey(k)) continue;
                Object v = settings.opt(k);
                if (KEY_LANGUAGE.equals(k) || KEY_BUBBLES_MODE.equals(k)
                        || KEY_HOME_HEADER_TEXT.equals(k) || KEY_HIDDEN_WORDS.equals(k)
                        || KEY_AUTO_REPLY_KEYWORDS.equals(k) || KEY_AUTO_REPLY_TEXT.equals(k)) {
                    if (v instanceof String) {
                        staged.put(k, v);
                        applied++;
                    }
                } else if (KEY_NOTE_LIMIT.equals(k) || KEY_REFRESH_RATE_HZ.equals(k)
                        || KEY_STORY_RING_PCT.equals(k) || KEY_AUTO_REPLY_COOLDOWN_SEC.equals(k)) {
                    if (v instanceof Number) {
                        staged.put(k, ((Number) v).intValue());
                        applied++;
                    }
                } else if (v instanceof Boolean) {
                    staged.put(k, v);
                    applied++;
                }
            }

            for (Map.Entry<String, Object> e : staged.entrySet()) {
                String k = e.getKey();
                Object v = e.getValue();
                if (KEY_LANGUAGE.equals(k)) {
                    setLanguage((String) v);
                } else if (KEY_BUBBLES_MODE.equals(k)) {
                    setBubblesMode((String) v);
                } else if (KEY_HOME_HEADER_TEXT.equals(k)) {
                    setHomeHeaderText((String) v);
                } else if (KEY_HIDDEN_WORDS.equals(k)) {
                    setHiddenWordsCsv((String) v);
                } else if (KEY_AUTO_REPLY_KEYWORDS.equals(k)) {
                    setAutoReplyKeywordsCsv((String) v);
                } else if (KEY_AUTO_REPLY_TEXT.equals(k)) {
                    setAutoReplyText((String) v);
                } else if (KEY_NOTE_LIMIT.equals(k)) {
                    setNoteCharLimit((Integer) v);
                } else if (KEY_REFRESH_RATE_HZ.equals(k)) {
                    setRefreshRateHz((Integer) v);
                } else if (KEY_STORY_RING_PCT.equals(k)) {
                    setStoryRingPct((Integer) v);
                } else if (KEY_AUTO_REPLY_COOLDOWN_SEC.equals(k)) {
                    setAutoReplyCooldownSec((Integer) v);
                } else if (v instanceof Boolean) {
                    putBoolean(k, (Boolean) v);
                }
            }
            // Enforce mutual exclusion after bulk import
            if (getFeatureEnabled(MessengerPatchFeature.SECURE_CHAT)
                    && getFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS)) {
                putBoolean(MessengerPatchFeature.SECURE_CHAT.prefKey, false);
            }
            MessengerLogger.i("Imported " + applied + " Messenger X0R settings from JSON.");
            return applied;
        } catch (Throwable t) {
            MessengerLogger.w("importJson rejected invalid payload: " + t.getMessage());
            return -1;
        }
    }

    public static void resetAllToDefaults() {
        CACHE.clear();
        cachedPaused = false;
        SharedPreferences sp = ensurePrefs();
        if (sp != null) {
            sp.edit().clear().apply();
        }
        MessengerLogger.i("Reset all Messenger X0R settings to defaults.");
    }

    static void clearTestState() {
        APPLIED_FEATURES.clear();
        PATCH_DEFAULTS.clear();
        CACHE.clear();
        cachedPaused = false;
        prefs = null;
        appContext = null;
        cacheHydrated = false;
        MessengerLogger.resetForTest();
    }
}
