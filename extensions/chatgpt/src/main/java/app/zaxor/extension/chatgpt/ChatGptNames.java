// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptNames.java
// Java / Android API 26+ / Patch-time shape-resolved ChatGPT R8 symbol table
// Concept derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Holds obfuscated ChatGPT class, method, and field names resolved by bytecode shape at patch time
 * and baked into {@link #table()}.
 */
public final class ChatGptNames {

    private static volatile Map<String, String> cache;

    private ChatGptNames() {
    }

    /**
     * Placeholder string replaced at patch time with {@code "key=value;key=value;..."}.
     * Intentionally not {@code static final} so javac emits a {@code const-string} instruction.
     */
    public static String table() {
        String table = "ZAXOR_CHATGPT_NAMES";
        return table;
    }

    public static Map<String, String> all() {
        Map<String, String> existing = cache;
        if (existing != null) {
            return existing;
        }
        Map<String, String> parsed = parse(table());
        cache = parsed;
        return parsed;
    }

    static Map<String, String> parse(String raw) {
        if (raw == null || raw.isEmpty() || "ZAXOR_CHATGPT_NAMES".equals(raw)) {
            return Collections.emptyMap();
        }
        Map<String, String> map = new HashMap<>();
        for (String entry : raw.split(";")) {
            int eq = entry.indexOf('=');
            if (eq > 0 && eq < entry.length() - 1) {
                map.put(entry.substring(0, eq), entry.substring(eq + 1));
            }
        }
        return Collections.unmodifiableMap(map);
    }

    public static String get(String key) {
        String value = all().get(key);
        if (value == null) {
            throw new IllegalStateException("ChatGPT symbol not baked for key: " + key);
        }
        return value;
    }

    public static String getOrNull(String key) {
        return all().get(key);
    }

    public static Class<?> loadClass(String key, boolean initialize, ClassLoader loader)
            throws ClassNotFoundException {
        return Class.forName(get(key), initialize, loader);
    }

    /** Package-private test helper. */
    static void resetCacheForTest() {
        cache = null;
    }
}
