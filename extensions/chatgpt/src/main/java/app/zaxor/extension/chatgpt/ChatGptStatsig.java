// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptStatsig.java
// Java / Android API 26+ / Live Statsig Feature Gate Explorer, Local Overrides & Native Dev Settings Unlock

package app.zaxor.extension.chatgpt;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks every Statsig feature gate evaluated at runtime by ChatGPT and allows users to inspect
 * and apply local boolean overrides from the Zaxor ChatGPT Feature Flag Explorer. Also gates
 * ChatGPT's built-in Debug / Developer Settings &amp; Experiment Overrides section.
 */
@SuppressWarnings("unused")
public final class ChatGptStatsig {

    private static final int MAX_OBSERVED = 600;
    private static final Map<String, Boolean> OBSERVED_GATES = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> OVERRIDES = new ConcurrentHashMap<>();
    private static volatile boolean loadedOverrides;

    public static final class GateEntry implements Comparable<GateEntry> {
        public final String name;
        public final boolean serverValue;
        public final Boolean overrideValue;

        public GateEntry(String name, boolean serverValue, Boolean overrideValue) {
            this.name = name;
            this.serverValue = serverValue;
            this.overrideValue = overrideValue;
        }

        public boolean effectiveValue() {
            return overrideValue != null ? overrideValue : serverValue;
        }

        @Override
        public int compareTo(GateEntry o) {
            if (overrideValue != null && o.overrideValue == null) return -1;
            if (overrideValue == null && o.overrideValue != null) return 1;
            return name.compareToIgnoreCase(o.name);
        }
    }

    private ChatGptStatsig() {
    }

    private static void ensureLoaded() {
        if (loadedOverrides) {
            return;
        }
        synchronized (OVERRIDES) {
            if (loadedOverrides) {
                return;
            }
            OVERRIDES.clear();
            String raw = ChatGptSettings.getStatsigOverridesJson();
            if (raw != null && !raw.trim().isEmpty()) {
                try {
                    JSONObject obj = new JSONObject(raw);
                    Iterator<String> it = obj.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        if (k != null && !k.isEmpty()) {
                            OVERRIDES.put(k, obj.optBoolean(k, false));
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
            loadedOverrides = true;
        }
    }

    private static void persist() {
        try {
            JSONObject obj = new JSONObject();
            for (Map.Entry<String, Boolean> e : new TreeMap<>(OVERRIDES).entrySet()) {
                obj.put(e.getKey(), e.getValue());
            }
            ChatGptSettings.setStatsigOverridesJson(obj.toString());
        } catch (Throwable t) {
            ChatGptLogger.error("Statsig", "Failed saving overrides", t);
        }
    }

    /**
     * Hooked into ChatGPT's Settings {@code debug_section} builder ({@code experiment_overrides}
     * and {@code developer_settings}). Returns {@code true} when unlocked, else original value.
     */
    public static boolean shouldShowDevSettings(boolean original) {
        if (original) {
            return true;
        }
        return ChatGptSettings.isActive(ChatGptPatchFeature.DEVELOPER_SETTINGS);
    }

    /**
     * Hooked into {@code StatsigClient.checkGate(String, CheckGateOptions)Z}.
     * Always observes gate names cleanly and applies user overrides when Developer Settings &amp;
     * Feature Flags is active.
     */
    public static boolean interceptCheckGate(String gateName, boolean originalValue) {
        if (gateName == null || gateName.isEmpty()) {
            return originalValue;
        }
        if (OBSERVED_GATES.size() < MAX_OBSERVED || OBSERVED_GATES.containsKey(gateName)) {
            OBSERVED_GATES.put(gateName, originalValue);
        }
        if (!ChatGptSettings.isActive(ChatGptPatchFeature.DEVELOPER_SETTINGS)) {
            return originalValue;
        }
        ensureLoaded();
        Boolean forced = OVERRIDES.get(gateName);
        return forced != null ? forced : originalValue;
    }

    public static void setOverride(String gateName, Boolean forcedValue) {
        if (gateName == null || gateName.trim().isEmpty()) {
            return;
        }
        ensureLoaded();
        String key = gateName.trim();
        if (forcedValue == null) {
            OVERRIDES.remove(key);
        } else {
            OVERRIDES.put(key, forcedValue);
        }
        persist();
    }

    public static void clearOverrides() {
        ensureLoaded();
        OVERRIDES.clear();
        persist();
    }

    public static int getObservedCount() {
        return OBSERVED_GATES.size();
    }

    public static int getOverrideCount() {
        ensureLoaded();
        return OVERRIDES.size();
    }

    public static List<GateEntry> listGates(String query) {
        ensureLoaded();
        String needle = query == null ? "" : query.trim().toLowerCase(java.util.Locale.ROOT);
        Map<String, Boolean> allNames = new TreeMap<>(OBSERVED_GATES);
        for (String k : OVERRIDES.keySet()) {
            allNames.putIfAbsent(k, false);
        }
        List<GateEntry> result = new ArrayList<>();
        for (Map.Entry<String, Boolean> e : allNames.entrySet()) {
            if (!needle.isEmpty() && !e.getKey().toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                continue;
            }
            result.add(new GateEntry(e.getKey(), e.getValue(), OVERRIDES.get(e.getKey())));
        }
        Collections.sort(result);
        return result;
    }

    public static void invalidateCache() {
        synchronized (OVERRIDES) {
            loadedOverrides = false;
        }
    }

    /** Test-only reset. */
    static void resetForTest() {
        OBSERVED_GATES.clear();
        OVERRIDES.clear();
        loadedOverrides = false;
    }
}
