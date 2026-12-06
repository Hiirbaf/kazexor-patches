package app.zaxor.extension.chess.x0r;

import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;

import app.zaxor.extension.chess.Features;

/**
 * Strict allowlist/redaction JSON configuration exporter & importer for Chess X0R.
 * Guarantees sensitive secrets (Discord OAuth tokens, Lichess cookies, sf-bridge auth tokens,
 * PIN hashes/salts) are NEVER exported or overwritten from untrusted JSON.
 */
public final class BackupManager {
    private static final String[] SECRET_KEYWORDS = {
        "token", "secret", "cookie", "password", "pin_hash", "pin_salt", "oauth", "session", "auth", "key", "verifier"
    };

    private static final String[] PROTECTED_PREFIXES = {
        "bridge_host", "bridge_port", "bridge_saved", "bridge_auto_scan",
        "biometric_lock", "x0r_lock_", "x0r_recents_shield", "x0r_master_pause",
        "discord_", "lichess_"
    };

    private BackupManager() {}

    public static boolean isSensitiveKey(String key) {
        if (key == null || key.isEmpty()) return true;
        String lower = key.toLowerCase(Locale.ROOT);
        for (String kw : SECRET_KEYWORDS) {
            if (lower.contains(kw)) return true;
        }
        for (String prefix : PROTECTED_PREFIXES) {
            if (lower.startsWith(prefix)) return true;
        }
        return false;
    }

    public static String exportJson() {
        SharedPreferences prefs = Features.preferences();
        if (prefs == null) return "{}";
        return exportMapToJson(prefs.getAll());
    }

    public static String exportMapToJson(Map<String, ?> all) {
        try {
            JSONObject root = new JSONObject();
            root.put("_schema", "zaxor-chess-x0r-v1");
            JSONObject data = new JSONObject();
            if (all != null) {
                for (Map.Entry<String, ?> e : all.entrySet()) {
                    String k = e.getKey();
                    Object v = e.getValue();
                    if (isSensitiveKey(k) || v == null) continue;
                    if (v instanceof Boolean || v instanceof Integer || v instanceof Long || v instanceof Float || v instanceof String) {
                        data.put(k, v);
                    }
                }
            }
            root.put("settings", data);
            return root.toString(2);
        } catch (Throwable t) {
            return "{}";
        }
    }

    public static Map<String, Object> parseBackupJson(String json) throws Exception {
        Map<String, Object> out = new HashMap<>();
        JSONObject root = new JSONObject(json);
        JSONObject data = root.has("settings") ? root.getJSONObject("settings") : root;
        Iterator<String> keys = data.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            if (k.startsWith("_") || isSensitiveKey(k)) continue;
            Object val = data.get(k);
            if (val instanceof Boolean || val instanceof Integer || val instanceof Long || val instanceof String || val instanceof Double) {
                out.put(k, val);
            }
        }
        return out;
    }

    public static int importJson(String json) throws Exception {
        SharedPreferences prefs = Features.preferences();
        if (prefs == null) return 0;
        Map<String, Object> parsed = parseBackupJson(json);
        SharedPreferences.Editor ed = prefs.edit();
        int count = 0;
        for (Map.Entry<String, Object> e : parsed.entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if (v instanceof Boolean) { ed.putBoolean(k, (Boolean) v); count++; }
            else if (v instanceof Integer) { ed.putInt(k, (Integer) v); count++; }
            else if (v instanceof Long) { ed.putLong(k, (Long) v); count++; }
            else if (v instanceof Double) { ed.putFloat(k, ((Double) v).floatValue()); count++; }
            else if (v instanceof String) { ed.putString(k, (String) v); count++; }
        }
        ed.apply();
        return count;
    }

    public static void resetSafeDefaults() {
        SharedPreferences prefs = Features.preferences();
        if (prefs == null) return;
        SharedPreferences.Editor ed = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (!isSensitiveKey(key)) ed.remove(key);
        }
        ed.apply();
    }
}
