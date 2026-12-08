// extensions/youtubetvunplugged/src/test/java/app/zaxor/extension/youtubetvunplugged/YouTubeTvUnpluggedExtensionLogicTest.java
package app.zaxor.extension.youtubetvunplugged;

import android.content.SharedPreferences;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public final class YouTubeTvUnpluggedExtensionLogicTest {

    private static final class InMemoryPrefs implements SharedPreferences {
        private final Map<String, Object> data = new HashMap<>();
        @Override public Map<String, ?> getAll() { return new HashMap<>(data); }
        @Override public String getString(String k, String d) { return data.containsKey(k) ? (String) data.get(k) : d; }
        @Override @SuppressWarnings("unchecked") public Set<String> getStringSet(String k, Set<String> d) { return data.containsKey(k) ? (Set<String>) data.get(k) : d; }
        @Override public int getInt(String k, int d) { return data.containsKey(k) ? (Integer) data.get(k) : d; }
        @Override public long getLong(String k, long d) { return data.containsKey(k) ? (Long) data.get(k) : d; }
        @Override public float getFloat(String k, float d) { return data.containsKey(k) ? (Float) data.get(k) : d; }
        @Override public boolean getBoolean(String k, boolean d) { return data.containsKey(k) ? (Boolean) data.get(k) : d; }
        @Override public boolean contains(String k) { return data.containsKey(k); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public Editor edit() {
            return new Editor() {
                private final Map<String, Object> staged = new HashMap<>();
                @Override public Editor putString(String k, String v) { staged.put(k, v); return this; }
                @Override public Editor putStringSet(String k, Set<String> v) { staged.put(k, v); return this; }
                @Override public Editor putInt(String k, int v) { staged.put(k, v); return this; }
                @Override public Editor putLong(String k, long v) { staged.put(k, v); return this; }
                @Override public Editor putFloat(String k, float v) { staged.put(k, v); return this; }
                @Override public Editor putBoolean(String k, boolean v) { staged.put(k, v); return this; }
                @Override public Editor remove(String k) { data.remove(k); return this; }
                @Override public Editor clear() { data.clear(); return this; }
                @Override public boolean commit() { data.putAll(staged); return true; }
                @Override public void apply() { commit(); }
            };
        }
    }

    @Before public void setUp() { YouTubeTvUnpluggedCore.clearForTests(); YouTubeTvUnpluggedCore.initForTests(new InMemoryPrefs()); }
    @After public void tearDown() { YouTubeTvUnpluggedCore.clearForTests(); }

    @Test
    public void featuresScriptAndJsonRoundTrip() {
        assertEquals(7, YouTubeTvUnpluggedCore.Feature.values().length);
        YouTubeTvUnpluggedCore.markApplied(YouTubeTvUnpluggedCore.Feature.SKIP_ADS.featureId);
        YouTubeTvUnpluggedCore.markApplied(YouTubeTvUnpluggedCore.Feature.FIX_VOLUME_KEYS.featureId);
        assertTrue(YouTubeTvUnpluggedCore.shouldInterceptVolumeKey(0x18));
        assertTrue(YouTubeTvUnpluggedCore.buildInjectedScript().contains("ads:true"));

        YouTubeTvUnpluggedCore.setEnabled(YouTubeTvUnpluggedCore.Feature.SKIP_ADS, false);
        String exported = YouTubeTvUnpluggedCore.exportJson();
        YouTubeTvUnpluggedCore.setEnabled(YouTubeTvUnpluggedCore.Feature.SKIP_ADS, true);
        assertTrue(YouTubeTvUnpluggedCore.importJson(exported));
        assertFalse(YouTubeTvUnpluggedCore.isToggledOn(YouTubeTvUnpluggedCore.Feature.SKIP_ADS));
    }
}
