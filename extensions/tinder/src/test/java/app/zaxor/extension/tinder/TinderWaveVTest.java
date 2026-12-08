// extensions/tinder/src/test/java/app/zaxor/extension/tinder/TinderWaveVTest.java
// Java / JUnit 4 / ON & OFF unit tests for all 5 Tinder X0R Wave V non-root innovations

package app.zaxor.extension.tinder;

import android.content.SharedPreferences;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class TinderWaveVTest {

    private FakeSharedPreferences settingsPrefs;
    private FakeSharedPreferences safetyPrefs;

    @Before
    public void setUp() {
        TinderSettings.clearForTests();
        TinderWaveVController.resetRuntimeStateForTests();
        settingsPrefs = new FakeSharedPreferences();
        safetyPrefs = new FakeSharedPreferences();
        TinderSettings.initForTests(settingsPrefs);
        TinderWaveVController.initSafetyVaultForTests(safetyPrefs);
    }

    @After
    public void tearDown() {
        TinderSettings.clearForTests();
        TinderWaveVController.resetRuntimeStateForTests();
    }

    private static final class FakeSharedPreferences implements SharedPreferences {
        private final Map<String, Object> data = new HashMap<>();

        @Override public Map<String, ?> getAll() { return new HashMap<>(data); }
        @Override public String getString(String key, String defValue) {
            Object v = data.get(key); return v instanceof String ? (String) v : defValue;
        }
        @Override @SuppressWarnings("unchecked")
        public Set<String> getStringSet(String key, Set<String> defValues) {
            Object v = data.get(key); return v instanceof Set ? new HashSet<>((Set<String>) v) : defValues;
        }
        @Override public int getInt(String key, int defValue) {
            Object v = data.get(key); return v instanceof Integer ? (Integer) v : defValue;
        }
        @Override public long getLong(String key, long defValue) {
            Object v = data.get(key); return v instanceof Long ? (Long) v : defValue;
        }
        @Override public float getFloat(String key, float defValue) {
            Object v = data.get(key); return v instanceof Float ? (Float) v : defValue;
        }
        @Override public boolean getBoolean(String key, boolean defValue) {
            Object v = data.get(key); return v instanceof Boolean ? (Boolean) v : defValue;
        }
        @Override public boolean contains(String key) { return data.containsKey(key); }
        @Override public Editor edit() { return new FakeEditor(); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}

        private final class FakeEditor implements Editor {
            private final Map<String, Object> pending = new HashMap<>();
            private final Set<String> removals = new HashSet<>();
            private boolean clearAll;

            @Override public Editor putString(String k, String v) { pending.put(k, v); return this; }
            @Override public Editor putStringSet(String k, Set<String> v) { pending.put(k, v == null ? null : new HashSet<>(v)); return this; }
            @Override public Editor putInt(String k, int v) { pending.put(k, v); return this; }
            @Override public Editor putLong(String k, long v) { pending.put(k, v); return this; }
            @Override public Editor putFloat(String k, float v) { pending.put(k, v); return this; }
            @Override public Editor putBoolean(String k, boolean v) { pending.put(k, v); return this; }
            @Override public Editor remove(String k) { removals.add(k); return this; }
            @Override public Editor clear() { clearAll = true; return this; }
            @Override public boolean commit() { apply(); return true; }
            @Override public void apply() {
                if (clearAll) data.clear();
                for (String r : removals) data.remove(r);
                for (Map.Entry<String, Object> e : pending.entrySet()) {
                    if (e.getValue() == null) data.remove(e.getKey());
                    else data.put(e.getKey(), e.getValue());
                }
            }
        }
    }

    @Test
    public void accidentalSuperLikeGuardInterceptsWhenOnAndPassesThroughWhenOff() {
        TinderSettings.markApplied(TinderPatchFeature.TINDER_ACCIDENTAL_SUPERLIKE_GUARD.featureId);

        // Default OFF -> never intercepts taps or swipe-ups
        assertFalse(TinderWaveVController.isAccidentalSuperLikeGuardActive());
        assertFalse(TinderWaveVController.shouldInterceptSuperLikeAction(false, 0f, 0f));
        assertFalse(TinderWaveVController.shouldInterceptSuperLikeAction(true, 96f, 1200f));
        assertFalse(TinderWaveVController.isAccidentalSwipeUpGesture(200f, 600f, 205f, 300f, 2f));

        // Toggle ON -> intercepts button taps & deliberate upward swipe-ups, ignores sideways drags
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_ACCIDENTAL_SUPERLIKE_GUARD, true);
        assertTrue(TinderWaveVController.isAccidentalSuperLikeGuardActive());
        assertTrue(TinderWaveVController.shouldInterceptSuperLikeAction(false, 0f, 0f));
        assertTrue(TinderWaveVController.shouldInterceptSuperLikeAction(true, 72f, 200f));
        assertTrue(TinderWaveVController.shouldInterceptSuperLikeAction(true, 10f, 900f));
        assertFalse(TinderWaveVController.shouldInterceptSuperLikeAction(true, 12f, 100f));
        assertTrue(TinderWaveVController.isAccidentalSwipeUpGesture(200f, 600f, 210f, 400f, 2f));
        assertFalse(TinderWaveVController.isAccidentalSwipeUpGesture(200f, 600f, 460f, 560f, 2f));

        // One-shot confirmation bypass permits exactly one follow-up action
        TinderWaveVController.armOneShotSuperLikeConfirm();
        assertFalse(TinderWaveVController.shouldInterceptSuperLikeAction(false, 0f, 0f));
        assertTrue(TinderWaveVController.shouldInterceptSuperLikeAction(false, 0f, 0f));

        // Toggle back OFF -> cleanly restored to non-intercepting pass-through
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_ACCIDENTAL_SUPERLIKE_GUARD, false);
        assertFalse(TinderWaveVController.shouldInterceptSuperLikeAction(false, 0f, 0f));
        assertFalse(TinderWaveVController.isAccidentalSwipeUpGesture(200f, 600f, 210f, 400f, 2f));
    }

    @Test
    public void sessionSwipeBudgetTracksMilestonesWhenOnAndDisablesCleanlyWhenOff() {
        TinderSettings.markApplied(TinderPatchFeature.TINDER_SESSION_SWIPE_BUDGET.featureId);

        // Default OFF -> returns DISABLED and does not increment counter
        assertEquals(TinderWaveVController.SessionBudgetDecision.DISABLED,
                TinderWaveVController.recordSessionSwipe(null));
        assertEquals(0, TinderWaveVController.getCurrentSessionSwipeCount());
        assertEquals(Integer.MAX_VALUE, TinderWaveVController.getRemainingSessionSwipes());

        // Toggle ON with clamped cap = 10
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_SESSION_SWIPE_BUDGET, true);
        TinderWaveVController.setSessionSwipeBudget(4); // clamps to MIN = 10
        assertEquals(TinderWaveVController.MIN_SESSION_SWIPE_BUDGET, TinderWaveVController.getSessionSwipeBudget());

        for (int i = 1; i <= 7; i++) {
            assertEquals(TinderWaveVController.SessionBudgetDecision.ALLOWED,
                    TinderWaveVController.recordSessionSwipe(null));
        }
        // 8/10 = 80% >= 75% -> WARNING_75 once
        assertEquals(TinderWaveVController.SessionBudgetDecision.WARNING_75,
                TinderWaveVController.recordSessionSwipe(null));
        assertEquals(TinderWaveVController.SessionBudgetDecision.ALLOWED,
                TinderWaveVController.recordSessionSwipe(null));
        // 10/10 = 100% -> LIMIT_REACHED
        assertEquals(TinderWaveVController.SessionBudgetDecision.LIMIT_REACHED,
                TinderWaveVController.recordSessionSwipe(null));
        assertEquals(0, TinderWaveVController.getRemainingSessionSwipes());

        // Extend by +10 -> 10 remaining again
        assertEquals(20, TinderWaveVController.extendSessionSwipeBudget(10));
        assertEquals(10, TinderWaveVController.getRemainingSessionSwipes());

        // Toggle OFF -> cleanly disables and restores pass-through
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_SESSION_SWIPE_BUDGET, false);
        assertEquals(TinderWaveVController.SessionBudgetDecision.DISABLED,
                TinderWaveVController.recordSessionSwipe(null));
        assertEquals(Integer.MAX_VALUE, TinderWaveVController.getRemainingSessionSwipes());
    }

    @Test
    public void highContrastBioScrimMeetsWcagAaAndRestoresWhenOff() {
        TinderSettings.markApplied(TinderPatchFeature.TINDER_HIGH_CONTRAST_BIO_TEXT.featureId);

        // Default OFF -> returns [0, 0]
        assertFalse(TinderWaveVController.isHighContrastBioActive());
        assertArrayEquals(new int[]{0, 0}, TinderWaveVController.resolveBioScrimColors());

        // Toggle ON -> returns WCAG AAA contrast palette (#FFFFFF on #101218)
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_HIGH_CONTRAST_BIO_TEXT, true);
        assertTrue(TinderWaveVController.isHighContrastBioActive());
        int[] colors = TinderWaveVController.resolveBioScrimColors();
        assertEquals(TinderWaveVController.BIO_SCRIM_FG_ARGB, colors[0]);
        assertEquals(TinderWaveVController.BIO_SCRIM_BG_ARGB, colors[1]);
        double contrast = TinderWaveVController.computeWcagContrastRatio(colors[0], colors[1]);
        assertTrue("Expected WCAG AAA contrast >= 7.0, got " + contrast, contrast >= 7.0);

        // Toggle OFF -> cleanly returns [0, 0]
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_HIGH_CONTRAST_BIO_TEXT, false);
        assertArrayEquals(new int[]{0, 0}, TinderWaveVController.resolveBioScrimColors());
    }

    @Test
    public void preUploadExifStripperRemovesExifGpsAndPreservesJfifIccWhenOnAndPassthroughWhenOff() throws Exception {
        TinderSettings.markApplied(TinderPatchFeature.TINDER_PRE_UPLOAD_EXIF_STRIP.featureId);

        byte[] sampleJpeg = buildSyntheticJpegWithExifGpsAndIcc();
        TinderWaveVController.ExifAuditResult audit = TinderWaveVController.inspectJpegMetadata(sampleJpeg);
        assertTrue(audit.validJpeg);
        assertTrue(audit.hasExifApp1);
        assertTrue(audit.hasGpsTag);
        assertTrue(audit.hasComment);
        assertTrue(audit.hasTrailingPayload);
        assertTrue(audit.hasPrivacyMetadata());
        assertTrue(audit.strippedBytes < audit.originalBytes);

        // Default ON -> strips EXIF/GPS/COM/trailing bytes while preserving APP0 (JFIF), APP2 (ICC), SOS, EOI
        assertTrue(TinderWaveVController.isPreUploadExifStripActive());
        byte[] stripped = TinderWaveVController.stripJpegExifIfEnabled(sampleJpeg);
        assertNotNull(stripped);
        assertTrue(stripped.length < sampleJpeg.length);
        assertEquals(0xFF, stripped[0] & 0xFF);
        assertEquals(0xD8, stripped[1] & 0xFF);
        assertEquals(0xFF, stripped[stripped.length - 2] & 0xFF);
        assertEquals(0xD9, stripped[stripped.length - 1] & 0xFF);
        TinderWaveVController.ExifAuditResult postAudit = TinderWaveVController.inspectJpegMetadata(stripped);
        assertTrue(postAudit.validJpeg);
        assertFalse(postAudit.hasExifApp1);
        assertFalse(postAudit.hasGpsTag);
        assertFalse(postAudit.hasComment);
        assertFalse(postAudit.hasTrailingPayload);
        assertFalse(postAudit.hasPrivacyMetadata());
        String strippedAscii = new String(stripped, StandardCharsets.ISO_8859_1);
        assertTrue("JFIF header must remain intact", strippedAscii.contains("JFIF"));
        assertTrue("ICC profile must remain intact", strippedAscii.contains("ICC_PROFILE"));

        // Toggle OFF -> returns exact original byte array untouched
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_PRE_UPLOAD_EXIF_STRIP, false);
        assertFalse(TinderWaveVController.isPreUploadExifStripActive());
        byte[] untouched = TinderWaveVController.stripJpegExifIfEnabled(sampleJpeg);
        assertSame(sampleJpeg, untouched);
    }

    @Test
    public void offlineSafetyChecklistSupportsBilingualTipsCrudAndRespectsOffToggle() {
        TinderSettings.markApplied(TinderPatchFeature.TINDER_OFFLINE_SAFETY_CHECKLIST.featureId);

        // Bilingual built-in safety tips
        assertFalse(TinderWaveVController.getBuiltInSafetyTips(false).isEmpty());
        assertFalse(TinderWaveVController.getBuiltInSafetyTips(true).isEmpty());

        // Default ON -> add with BiDi sanitization, toggle checked, delete, and verify excluded from settings export
        assertTrue(TinderWaveVController.isSafetyChecklistActive());
        assertFalse(TinderWaveVController.addSafetyItem("   ", "ignored"));
        assertTrue(TinderWaveVController.addSafetyItem("Meet at \u202EHighlands Cafe\u0007", "Check-in with Minh at 20:00"));
        List<TinderWaveVController.SafetyChecklistItem> list = TinderWaveVController.getSafetyChecklist();
        assertEquals(1, list.size());
        assertEquals("Meet at Highlands Cafe", list.get(0).title);
        assertEquals("Check-in with Minh at 20:00", list.get(0).note);
        assertFalse(list.get(0).checked);

        String itemId = list.get(0).id;
        assertTrue(TinderWaveVController.toggleSafetyItemChecked(itemId));
        assertTrue(TinderWaveVController.getSafetyChecklist().get(0).checked);

        // Personal safety meeting notes live in isolated SharedPreferences and must NOT leak into settings JSON export
        String exportedSettings = TinderSettings.exportJson();
        assertFalse(exportedSettings.contains("Highlands Cafe"));

        // Toggle OFF -> reads empty & blocks writes cleanly without deleting stored items
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_OFFLINE_SAFETY_CHECKLIST, false);
        assertFalse(TinderWaveVController.isSafetyChecklistActive());
        assertTrue(TinderWaveVController.getSafetyChecklist().isEmpty());
        assertFalse(TinderWaveVController.addSafetyItem("Blocked while OFF", "note"));

        // Re-enable ON -> previous item still safely intact and deletable
        TinderSettings.setFeatureEnabled(TinderPatchFeature.TINDER_OFFLINE_SAFETY_CHECKLIST, true);
        assertEquals(1, TinderWaveVController.getSafetyChecklist().size());
        assertTrue(TinderWaveVController.deleteSafetyItem(itemId));
        assertTrue(TinderWaveVController.getSafetyChecklist().isEmpty());
    }

    private static byte[] buildSyntheticJpegWithExifGpsAndIcc() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        // SOI
        out.write(new byte[]{(byte) 0xFF, (byte) 0xD8});
        // APP0 JFIF (preserved)
        writeSegment(out, 0xE0, "JFIF\0\u0001\u0001\0\0\u0001\0\u0001\0\0".getBytes(StandardCharsets.ISO_8859_1));
        // APP1 EXIF + GPS IFD tag 0x8825 (must be stripped)
        ByteArrayOutputStream exif = new ByteArrayOutputStream();
        exif.write("Exif\0\0MM\0*".getBytes(StandardCharsets.ISO_8859_1));
        exif.write(new byte[]{(byte) 0x88, 0x25, 'G', 'P', 'S', 0x01, 0x02});
        writeSegment(out, 0xE1, exif.toByteArray());
        // APP2 ICC_PROFILE (preserved)
        writeSegment(out, 0xE2, "ICC_PROFILE\0\u0001\u0001sRGB".getBytes(StandardCharsets.ISO_8859_1));
        // COM comment (must be stripped)
        writeSegment(out, 0xFE, "Shot on Pixel with home GPS".getBytes(StandardCharsets.ISO_8859_1));
        // SOS + dummy entropy data + EOI
        writeSegment(out, 0xDA, new byte[]{0x01, 0x01, 0x00, 0x00, 0x3F, 0x00});
        out.write(new byte[]{0x12, 0x34, 0x56, 0x78});
        out.write(new byte[]{(byte) 0xFF, (byte) 0xD9});
        // Trailing motion-photo payload after EOI (must be stripped)
        out.write("ftypmp42motionphoto".getBytes(StandardCharsets.US_ASCII));
        return out.toByteArray();
    }

    private static void writeSegment(ByteArrayOutputStream out, int marker, byte[] payload) throws Exception {
        out.write(0xFF);
        out.write(marker);
        int len = payload.length + 2;
        out.write((len >>> 8) & 0xFF);
        out.write(len & 0xFF);
        out.write(payload);
    }
}
