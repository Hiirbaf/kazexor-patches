// extensions/youtubetvunplugged/src/test/java/app/zaxor/extension/youtubetvunplugged/YouTubeTvUnpluggedExtensionLogicTest.java
package app.zaxor.extension.youtubetvunplugged;

import android.content.SharedPreferences;
import android.view.KeyEvent;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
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

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Before public void setUp() {
        YouTubeTvUnpluggedCore.clearForTests();
        YouTubeTvUnpluggedWaveVHelpers.clearForTests();
        YouTubeTvUnpluggedCore.initForTests(new InMemoryPrefs());
        YouTubeTvUnpluggedWaveVHelpers.initForTests(new InMemoryPrefs());
    }
    @After public void tearDown() { YouTubeTvUnpluggedWaveVHelpers.clearForTests(); YouTubeTvUnpluggedCore.clearForTests(); }

    @Test
    public void featuresScriptAndJsonRoundTrip() {
        assertEquals(13, YouTubeTvUnpluggedCore.Feature.values().length);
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

    @Test
    public void waveVFeaturesToggleOnAndOffCleanly() throws Exception {
        for (YouTubeTvUnpluggedCore.Feature f : YouTubeTvUnpluggedCore.Feature.values()) {
            YouTubeTvUnpluggedCore.markApplied(f.featureId);
        }

        // 1. OLED burn-in channel bug dimmer ON / OFF
        assertEquals(0.35f, YouTubeTvUnpluggedWaveVHelpers.computeChannelBugDimOpacity(), 0.01f);
        assertTrue(YouTubeTvUnpluggedCore.buildInjectedScript().contains("bugDim:true"));
        YouTubeTvUnpluggedCore.setEnabled(YouTubeTvUnpluggedCore.Feature.OLED_BURNIN_CHANNEL_BUG_DIM, false);
        assertEquals(0.0f, YouTubeTvUnpluggedWaveVHelpers.computeChannelBugDimOpacity(), 0.01f);

        // 2. D-pad channel surf debounce ON / OFF
        YouTubeTvUnpluggedWaveVHelpers.setSurfDebounceMs(300);
        assertFalse(YouTubeTvUnpluggedWaveVHelpers.shouldDebounceChannelKey(KeyEvent.KEYCODE_CHANNEL_UP, 1_000L));
        assertTrue(YouTubeTvUnpluggedWaveVHelpers.shouldDebounceChannelKey(KeyEvent.KEYCODE_CHANNEL_UP, 1_150L));
        assertFalse(YouTubeTvUnpluggedWaveVHelpers.shouldDebounceChannelKey(KeyEvent.KEYCODE_CHANNEL_UP, 1_350L));
        YouTubeTvUnpluggedCore.setEnabled(YouTubeTvUnpluggedCore.Feature.DPAD_CHANNEL_SURF_DEBOUNCE, false);
        assertFalse(YouTubeTvUnpluggedWaveVHelpers.shouldDebounceChannelKey(KeyEvent.KEYCODE_CHANNEL_UP, 1_400L));

        // 3. Night mode volume leveler ON / OFF
        assertTrue(YouTubeTvUnpluggedWaveVHelpers.computeLeveledVolume(1.0f) < 0.75f);
        YouTubeTvUnpluggedCore.setEnabled(YouTubeTvUnpluggedCore.Feature.NIGHT_MODE_VOLUME_LEVELER, false);
        assertEquals(1.0f, YouTubeTvUnpluggedWaveVHelpers.computeLeveledVolume(1.0f), 0.001f);

        // 4. High contrast EPG text ON / OFF
        assertTrue(YouTubeTvUnpluggedWaveVHelpers.getHighContrastEpgCss().contains("#FFEA00"));
        YouTubeTvUnpluggedCore.setEnabled(YouTubeTvUnpluggedCore.Feature.HIGH_CONTRAST_EPG_TEXT, false);
        assertEquals("", YouTubeTvUnpluggedWaveVHelpers.getHighContrastEpgCss());

        // 5. Sleep timer Android TV shutdown ON / OFF
        YouTubeTvUnpluggedWaveVHelpers.armSleepTimerMinutes(10, 50_000L);
        assertEquals(1.0f, YouTubeTvUnpluggedWaveVHelpers.computeSleepFadeFactor(100_000L), 0.01f);
        assertEquals(0.5f, YouTubeTvUnpluggedWaveVHelpers.computeSleepFadeFactor(620_000L), 0.02f);
        assertTrue(YouTubeTvUnpluggedWaveVHelpers.isSleepTimerExpired(650_000L));
        YouTubeTvUnpluggedCore.setEnabled(YouTubeTvUnpluggedCore.Feature.SLEEP_TIMER_ATV_SHUTDOWN, false);
        assertEquals(1.0f, YouTubeTvUnpluggedWaveVHelpers.computeSleepFadeFactor(650_000L), 0.01f);
        assertFalse(YouTubeTvUnpluggedWaveVHelpers.isSleepTimerExpired(650_000L));

        // 6. Low-RAM ATV cache trim ON / OFF
        File dir = tmp.newFolder("tvu_cache");
        File f1 = new File(dir, "old.dat");
        File f2 = new File(dir, "new.dat");
        try (FileOutputStream fos = new FileOutputStream(f1)) { fos.write(new byte[4096]); }
        assertTrue(f1.setLastModified(1_000_000L));
        try (FileOutputStream fos = new FileOutputStream(f2)) { fos.write(new byte[4096]); }
        assertTrue(f2.setLastModified(2_000_000L));
        assertEquals(4096L, YouTubeTvUnpluggedWaveVHelpers.enforceLowRamCacheCapBytes(dir, 5000L));
        YouTubeTvUnpluggedCore.setEnabled(YouTubeTvUnpluggedCore.Feature.LOW_RAM_ATV_CACHE_TRIM, false);
        assertEquals(0L, YouTubeTvUnpluggedWaveVHelpers.enforceLowRamCacheCapBytes(dir, 100L));
    }
}
