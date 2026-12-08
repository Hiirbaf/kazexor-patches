// extensions/whatsapp/src/test/java/app/zaxor/extension/whatsapp/WhatsAppWaveVLogicTest.java
// JUnit 4 ON/OFF verification tests for all 12 WhatsApp Wave V features

package app.zaxor.extension.whatsapp;

import android.content.SharedPreferences;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class WhatsAppWaveVLogicTest {

    private MemPrefs settingsPrefs;
    private MemPrefs waveVPrefs;

    @Before
    public void setUp() {
        WhatsAppSettings.clearForTests();
        WhatsAppHooks.resetStatsForTests();
        WhatsAppWaveVHelpers.clearForTests();
        WhatsAppLogger.setSafeModeForTests(false);
        settingsPrefs = new MemPrefs();
        waveVPrefs = new MemPrefs();
        WhatsAppSettings.initForTests(settingsPrefs);
        WhatsAppWaveVHelpers.initForTests(waveVPrefs);
        for (WhatsAppPatchFeature f : WhatsAppPatchFeature.values()) {
            WhatsAppSettings.markApplied(f.featureId);
        }
    }

    @After
    public void tearDown() {
        WhatsAppWaveVHelpers.clearForTests();
        WhatsAppSettings.clearForTests();
    }

    @Test
    public void featureCountIs35() {
        assertEquals(35, WhatsAppPatchFeature.values().length);
    }

    @Test
    public void confirmVoiceVideoCallGuardOnAndOff() {
        // ON: first tap intercepted, second tap within 4s allowed
        assertTrue(WhatsAppWaveVHelpers.shouldConfirmOutgoingCall("voice", 10_000L));
        assertFalse(WhatsAppWaveVHelpers.shouldConfirmOutgoingCall("voice", 11_500L));
        // After window expires, requires confirmation again
        assertTrue(WhatsAppWaveVHelpers.shouldConfirmOutgoingCall("video", 20_000L));

        // OFF: passes straight through
        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.CONFIRM_VOICE_VIDEO_CALL, false);
        assertFalse(WhatsAppWaveVHelpers.shouldConfirmOutgoingCall("voice", 30_000L));
    }

    @Test
    public void confirmStatusPostGuardOnAndOff() {
        assertTrue(WhatsAppWaveVHelpers.shouldConfirmStatusPost(1_000L));
        assertFalse(WhatsAppWaveVHelpers.shouldConfirmStatusPost(2_500L));

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.CONFIRM_STATUS_POST, false);
        assertFalse(WhatsAppWaveVHelpers.shouldConfirmStatusPost(10_000L));
    }

    @Test
    public void hideChannelsClutterAndMetaAiEntryOnAndOff() {
        assertTrue(WhatsAppWaveVHelpers.isHideChannelsClutterActive());
        assertTrue(WhatsAppWaveVHelpers.isChannelsPromoText("Find channels to follow"));
        assertFalse(WhatsAppWaveVHelpers.isChannelsPromoText("Mom: dinner at 7"));

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.HIDE_CHANNELS_CLUTTER, false);
        assertFalse(WhatsAppWaveVHelpers.isHideChannelsClutterActive());
        assertFalse(WhatsAppWaveVHelpers.isChannelsPromoText("Find channels to follow"));

        assertTrue(WhatsAppWaveVHelpers.isHideMetaAiEntryActive());
        assertTrue(WhatsAppWaveVHelpers.isMetaAiEntryText("Ask Meta AI or Search"));
        assertFalse(WhatsAppWaveVHelpers.isMetaAiEntryText("Search chats"));

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.HIDE_META_AI_ENTRY, false);
        assertFalse(WhatsAppWaveVHelpers.isHideMetaAiEntryActive());
        assertFalse(WhatsAppWaveVHelpers.isMetaAiEntryText("Ask Meta AI or Search"));
    }

    @Test
    public void cleanSharedUrlsUnwrapsRedirectorAndStripsTrackersOnAndOff() {
        String wrapped = "https://l.facebook.com/l.php?u=https%3A%2F%2Fnews.example.com%2Fstory%3Fid%3D9%26utm_source%3Dwa%26fbclid%3Dabc%26si%3Dxyz&h=AT0";
        assertEquals("https://news.example.com/story?id=9", WhatsAppWaveVHelpers.cleanSharedUrl(wrapped));

        String msg = "Check this: https://site.test/p?a=1&utm_campaign=promo&gclid=zzz#sec";
        assertEquals("Check this: https://site.test/p?a=1#sec", WhatsAppWaveVHelpers.cleanSharedText(msg));

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.CLEAN_SHARED_URLS, false);
        assertEquals(wrapped, WhatsAppWaveVHelpers.cleanSharedUrl(wrapped));
        assertEquals(msg, WhatsAppWaveVHelpers.cleanSharedText(msg));
    }

    @Test
    public void highContrastTimestampsMeetsWcagAaOnAndOff() {
        // Low-contrast gray on dark surface (#111B21) gets upgraded to >= 4.5:1
        int lowDarkGray = 0xFF4A555C;
        int upgradedDark = WhatsAppWaveVHelpers.resolveHighContrastTimestampColor(lowDarkGray, true);
        assertNotEquals(lowDarkGray, upgradedDark);
        assertTrue(WhatsAppWaveVHelpers.computeContrastRatio(upgradedDark, 0x111B21) >= 4.5);

        // Low-contrast light gray on white surface gets upgraded to >= 4.5:1
        int lowLightGray = 0xFFB0BEC5;
        int upgradedLight = WhatsAppWaveVHelpers.resolveHighContrastTimestampColor(lowLightGray, false);
        assertNotEquals(lowLightGray, upgradedLight);
        assertTrue(WhatsAppWaveVHelpers.computeContrastRatio(upgradedLight, 0xFFFFFF) >= 4.5);

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.HIGH_CONTRAST_TIMESTAMPS, false);
        assertEquals(lowDarkGray, WhatsAppWaveVHelpers.resolveHighContrastTimestampColor(lowDarkGray, true));
    }

    @Test
    public void keepScreenOnCallsDetectsCallActivitiesAndToggles() {
        assertTrue(WhatsAppWaveVHelpers.isKeepScreenOnCallsActive());
        assertTrue(WhatsAppWaveVHelpers.isCallActivityName("com.whatsapp.voipcalling.VoipActivityV2"));
        assertFalse(WhatsAppWaveVHelpers.isCallActivityName("com.whatsapp.home.ui.HomeActivity"));

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.KEEP_SCREEN_ON_CALLS, false);
        assertFalse(WhatsAppWaveVHelpers.isKeepScreenOnCallsActive());
    }

    @Test
    public void headphoneUnplugAutopauseTriggersPauseOnNoisyEventOnAndOff() {
        AtomicBoolean paused = new AtomicBoolean(false);
        WhatsAppWaveVHelpers.registerVoiceNotePauseAction(() -> paused.set(true));
        assertTrue(WhatsAppWaveVHelpers.onAudioBecomingNoisy());
        assertTrue(paused.get());

        paused.set(false);
        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.HEADPHONE_UNPLUG_AUTOPAUSE, false);
        WhatsAppWaveVHelpers.registerVoiceNotePauseAction(() -> paused.set(true));
        assertFalse(WhatsAppWaveVHelpers.onAudioBecomingNoisy());
        assertFalse(paused.get());
    }

    @Test
    public void stripUploadExifRemovesApp1AndComSegmentsWhilePreservingImageDataOnAndOff() {
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        // SOI
        jpeg.write(0xFF); jpeg.write(0xD8);
        // APP0 JFIF (len=6: 2 length bytes + 4 payload bytes) -> MUST KEEP
        jpeg.write(0xFF); jpeg.write(0xE0); jpeg.write(0x00); jpeg.write(0x06);
        jpeg.write('J'); jpeg.write('F'); jpeg.write('I'); jpeg.write('F');
        // APP1 EXIF/GPS (len=8) -> MUST STRIP
        jpeg.write(0xFF); jpeg.write(0xE1); jpeg.write(0x00); jpeg.write(0x08);
        jpeg.write('E'); jpeg.write('x'); jpeg.write('i'); jpeg.write('f'); jpeg.write(0x00); jpeg.write(0x00);
        // COM comment (len=5) -> MUST STRIP
        jpeg.write(0xFF); jpeg.write(0xFE); jpeg.write(0x00); jpeg.write(0x05);
        jpeg.write('G'); jpeg.write('P'); jpeg.write('S');
        // SOS + dummy scan data + EOI -> MUST KEEP
        jpeg.write(0xFF); jpeg.write(0xDA); jpeg.write(0x01); jpeg.write(0x02);
        jpeg.write(0xFF); jpeg.write(0xD9);

        byte[] raw = jpeg.toByteArray();
        byte[] stripped = WhatsAppWaveVHelpers.stripJpegExifAndGps(raw);
        assertTrue("Stripped JPEG should be smaller", stripped.length < raw.length);
        // Verify SOI, APP0 preserved, APP1 removed, EOI preserved
        assertEquals((byte) 0xFF, stripped[0]);
        assertEquals((byte) 0xD8, stripped[1]);
        assertEquals((byte) 0xFF, stripped[2]);
        assertEquals((byte) 0xE0, stripped[3]);
        assertEquals((byte) 0xFF, stripped[stripped.length - 2]);
        assertEquals((byte) 0xD9, stripped[stripped.length - 1]);

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.STRIP_UPLOAD_EXIF, false);
        assertArrayEquals(raw, WhatsAppWaveVHelpers.stripJpegExifAndGps(raw));
    }

    @Test
    public void localQuickReplyTemplatesExpandAndRoundTripJsonOnAndOff() {
        assertTrue(WhatsAppWaveVHelpers.addSlashTemplate("/meet", "Joining at {time} on {date}"));
        String expanded = WhatsAppWaveVHelpers.expandQuickReplyCommand("/meet", 0L);
        assertTrue(expanded.startsWith("Joining at "));
        assertFalse(expanded.contains("{time}"));
        assertFalse(expanded.contains("{date}"));

        String json = WhatsAppWaveVHelpers.exportSlashTemplatesJson();
        assertTrue(json.contains("zaxor-whatsapp-templates-v1"));
        assertTrue(WhatsAppWaveVHelpers.removeSlashTemplate("/meet"));
        assertTrue(WhatsAppWaveVHelpers.importSlashTemplatesJson(json));
        assertTrue(WhatsAppWaveVHelpers.getSlashTemplates().containsKey("/meet"));

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.LOCAL_QUICK_REPLY_TEMPLATES, false);
        assertEquals("/omw", WhatsAppWaveVHelpers.expandQuickReplyCommand("/omw", 0L));
    }

    @Test
    public void doubleBackExitGuardAndThermalScrollGovernorOnAndOff() {
        WhatsAppWaveVHelpers.setDoubleBackGuardWindowMs(2500);
        assertEquals(2500, WhatsAppWaveVHelpers.getDoubleBackGuardWindowMs());
        assertTrue(WhatsAppWaveVHelpers.evaluateAccidentalExitBack("Conversation", 10_000L));
        assertFalse(WhatsAppWaveVHelpers.evaluateAccidentalExitBack("Conversation", 11_500L));
        // Different screen has independent guard
        assertTrue(WhatsAppWaveVHelpers.evaluateAccidentalExitBack("StatusComposer", 11_600L));

        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.DOUBLE_BACK_EXIT_GUARD, false);
        assertFalse(WhatsAppWaveVHelpers.evaluateAccidentalExitBack("Conversation", 20_000L));

        // Thermal governor ON
        assertEquals(120, WhatsAppWaveVHelpers.computeRecommendedRefreshCapHz(0, 80, false));
        assertEquals(90, WhatsAppWaveVHelpers.computeRecommendedRefreshCapHz(2, 80, false));
        assertEquals(60, WhatsAppWaveVHelpers.computeRecommendedRefreshCapHz(3, 80, false));
        assertEquals(60, WhatsAppWaveVHelpers.computeRecommendedRefreshCapHz(0, 12, false));
        assertEquals(0.75f, WhatsAppWaveVHelpers.computeRecommendedFlingScale(3, 50, false), 0.01f);

        // Thermal governor OFF
        WhatsAppSettings.setFeatureEnabled(WhatsAppPatchFeature.THERMAL_SCROLL_GOVERNOR, false);
        assertEquals(0, WhatsAppWaveVHelpers.computeRecommendedRefreshCapHz(3, 10, true));
        assertEquals(1.0f, WhatsAppWaveVHelpers.computeRecommendedFlingScale(3, 10, true), 0.01f);
    }

    private static final class MemPrefs implements SharedPreferences {
        private final Map<String, Object> map = new HashMap<>();
        @Override public Map<String, ?> getAll() { return new HashMap<>(map); }
        @Override public String getString(String k, String d) { return map.containsKey(k) ? (String) map.get(k) : d; }
        @Override @SuppressWarnings("unchecked") public Set<String> getStringSet(String k, Set<String> d) { return map.containsKey(k) ? (Set<String>) map.get(k) : d; }
        @Override public int getInt(String k, int d) { return map.containsKey(k) ? (Integer) map.get(k) : d; }
        @Override public long getLong(String k, long d) { return map.containsKey(k) ? (Long) map.get(k) : d; }
        @Override public float getFloat(String k, float d) { return map.containsKey(k) ? (Float) map.get(k) : d; }
        @Override public boolean getBoolean(String k, boolean d) { return map.containsKey(k) ? (Boolean) map.get(k) : d; }
        @Override public boolean contains(String k) { return map.containsKey(k); }
        @Override public Editor edit() { return new MemEditor(); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        private final class MemEditor implements Editor {
            private final Map<String, Object> pending = new HashMap<>();
            private boolean clear;
            @Override public Editor putString(String k, String v) { pending.put(k, v); return this; }
            @Override public Editor putStringSet(String k, Set<String> v) { pending.put(k, v); return this; }
            @Override public Editor putInt(String k, int v) { pending.put(k, v); return this; }
            @Override public Editor putLong(String k, long v) { pending.put(k, v); return this; }
            @Override public Editor putFloat(String k, float v) { pending.put(k, v); return this; }
            @Override public Editor putBoolean(String k, boolean v) { pending.put(k, v); return this; }
            @Override public Editor remove(String k) { pending.put(k, Collections.emptyMap()); return this; }
            @Override public Editor clear() { clear = true; return this; }
            @Override public boolean commit() {
                if (clear) map.clear();
                for (Map.Entry<String, Object> e : pending.entrySet()) {
                    if (e.getValue() == Collections.emptyMap()) map.remove(e.getKey());
                    else map.put(e.getKey(), e.getValue());
                }
                return true;
            }
            @Override public void apply() { commit(); }
        }
    }
}
