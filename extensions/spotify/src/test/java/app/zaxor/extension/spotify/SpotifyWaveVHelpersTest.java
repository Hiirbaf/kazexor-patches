// extensions/spotify/src/test/java/app/zaxor/extension/spotify/SpotifyWaveVHelpersTest.java
// Java / JUnit 4 / ON/OFF verification tests for all 6 policy-clean Spotify Wave V patches

package app.zaxor.extension.spotify;

import android.graphics.BitmapFactory;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import app.zaxor.extension.spotify.playback.SpotifyEsperanto;
import app.zaxor.extension.spotify.ui.SpotifyHomeListBridge;
import app.zaxor.extension.spotify.ui.SpotifyPlayerTheme;
import app.zaxor.extension.spotify.ui.SpotifyWaveVHelpers;

import static org.junit.Assert.*;

public class SpotifyWaveVHelpersTest {

    @Before
    public void setUp() {
        SpotifySettings.clearForTests();
        SpotifyWaveVHelpers.clearForTests();
        SpotifyLogger.clear();
    }

    @After
    public void tearDown() {
        SpotifyWaveVHelpers.clearForTests();
        SpotifySettings.clearForTests();
        SpotifyLogger.clear();
    }

    private static void enableFeature(SpotifyPatchFeature f) {
        SpotifySettings.markApplied(f.id);
        SpotifySettings.setFeatureEnabled(f, true);
    }

    public static final class ProtoListStub<E> extends ArrayList<E> {
        public ProtoListStub(List<E> items) {
            super(items);
        }

        public ProtoListStub<E> mutableCopyWithCapacity(int cap) {
            if (cap < size()) throw new IllegalArgumentException("cap < size");
            return new ProtoListStub<>(this);
        }
    }

    @Test
    public void pinHomeShortcuts_reordersSafelyPreservesAdsAndSubtypes_onAndOff() {
        ProtoListStub<String> home = new ProtoListStub<>(Arrays.asList(
                "recent_mix_1",
                "brand_ad_sponsored_card",
                "spotify:playlist:fav1",
                "Chill Focus Mix"
        ));

        // OFF: rejects pinning and preserves exact order
        assertFalse(SpotifyWaveVHelpers.pinHomeShortcut("spotify:playlist:fav1", "Favorites"));
        assertSame(home, SpotifyHomeListBridge.applyPinnedShortcuts(home));

        // ON: pins Chill Focus Mix & fav1 in pin order, preserves ProtoListStub subtype, never suppresses ads
        enableFeature(SpotifyPatchFeature.PIN_HOME_SHORTCUTS);
        assertTrue(SpotifyWaveVHelpers.pinHomeShortcut("spotify:playlist:fav1", "Favorites"));
        assertTrue(SpotifyWaveVHelpers.pinHomeShortcut("chill focus", "Chill Focus Mix"));

        List<?> reordered = SpotifyHomeListBridge.applyPinnedShortcuts(home);
        assertTrue("Must preserve ProtoListStub concrete subtype", reordered instanceof ProtoListStub);
        assertEquals(Arrays.asList(
                "Chill Focus Mix",
                "spotify:playlist:fav1",
                "recent_mix_1",
                "brand_ad_sponsored_card"
        ), reordered);

        // Even if someone tries to pin an ad keyword, strict ad guard keeps ads untouched
        assertTrue(SpotifyWaveVHelpers.pinHomeShortcut("brand_ad", "Ad"));
        List<?> stillSafe = SpotifyHomeListBridge.applyPinnedShortcuts(home);
        assertEquals("brand_ad_sponsored_card", stillSafe.get(stillSafe.size() - 1));

        // OFF restores original order untouched
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.PIN_HOME_SHORTCUTS, false);
        assertSame(home, SpotifyHomeListBridge.applyPinnedShortcuts(home));
    }

    @Test
    public void meteredDataArtworkGuard_throttlesOnlyOnMeteredCellular_onAndOff() {
        SpotifyWaveVHelpers.setMeteredOverrideForTests(Boolean.TRUE);
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 1;

        // OFF: allows Canvas & full-res decode even on metered data
        assertFalse(SpotifyWaveVHelpers.shouldThrottleArtworkOnMetered(null));
        assertTrue(SpotifyRuntime.shouldAllowCanvasVideo(true));
        assertFalse(SpotifyWaveVHelpers.applyMeteredDecodeOptions(opts, null));
        assertEquals(1, opts.inSampleSize);

        // ON + Unmetered (Wi-Fi): allows Canvas & full-res decode
        enableFeature(SpotifyPatchFeature.METERED_DATA_ARTWORK_GUARD);
        SpotifyWaveVHelpers.setMeteredOverrideForTests(Boolean.FALSE);
        assertFalse(SpotifyWaveVHelpers.shouldThrottleArtworkOnMetered(null));
        assertTrue(SpotifyRuntime.shouldAllowCanvasVideo(true));
        assertFalse(SpotifyWaveVHelpers.applyMeteredDecodeOptions(opts, null));

        // ON + Metered (Cellular): blocks Canvas and downsamples artwork cleanly
        SpotifyWaveVHelpers.setMeteredOverrideForTests(Boolean.TRUE);
        assertTrue(SpotifyWaveVHelpers.shouldThrottleArtworkOnMetered(null));
        assertFalse(SpotifyRuntime.shouldAllowCanvasVideo(true));
        assertTrue(SpotifyWaveVHelpers.applyMeteredDecodeOptions(opts, null));
        assertEquals(2, opts.inSampleSize);

        // inJustDecodeBounds probes are never mutated
        BitmapFactory.Options boundsProbe = new BitmapFactory.Options();
        boundsProbe.inJustDecodeBounds = true;
        boundsProbe.inSampleSize = 1;
        assertFalse(SpotifyWaveVHelpers.applyMeteredDecodeOptions(boundsProbe, null));
        assertEquals(1, boundsProbe.inSampleSize);

        // Toggled OFF restores full artwork & Canvas
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.METERED_DATA_ARTWORK_GUARD, false);
        assertTrue(SpotifyRuntime.shouldAllowCanvasVideo(true));
        assertNull(SpotifyWaveVHelpers.buildMeteredOptionsIfNeeded(null));
    }

    @Test
    public void sleepTimerGentleFadeout_cosineCurveAndLinearFallback_onAndOff() {
        // OFF: falls back to legacy 30s linear fade
        SpotifySettings.markApplied(SpotifyPatchFeature.SLEEP_TIMER_GENTLE_FADEOUT.id);
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.SLEEP_TIMER_GENTLE_FADEOUT, false);
        assertEquals(30_000L, SpotifyWaveVHelpers.getEffectiveFadeWindowMs());
        assertEquals(0.5f, SpotifyWaveVHelpers.computeGentleCosineGain(15_000L), 0.001f);

        // ON: smooth 15-second cosine ramp 1.0 -> 0.5 -> 0.0
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.SLEEP_TIMER_GENTLE_FADEOUT, true);
        assertEquals(15_000L, SpotifyWaveVHelpers.getEffectiveFadeWindowMs());
        assertEquals(1.0f, SpotifyWaveVHelpers.computeGentleCosineGain(15_000L), 0.001f);
        assertEquals(0.5f, SpotifyWaveVHelpers.computeGentleCosineGain(7_500L), 0.001f);
        assertTrue("Cosine at 75% remaining must stay > 0.75 (gentle start)",
                SpotifyWaveVHelpers.computeGentleCosineGain(11_250L) > 0.80f);
        assertTrue("Cosine at 25% remaining must drop < 0.20 (gentle tail)",
                SpotifyWaveVHelpers.computeGentleCosineGain(3_750L) < 0.20f);
        assertEquals(0.0f, SpotifyWaveVHelpers.computeGentleCosineGain(0L), 0.001f);
        assertEquals(8, SpotifyWaveVHelpers.computeFadeTargetVolume(15, 7_500L));
        assertEquals(0, SpotifyWaveVHelpers.computeFadeTargetVolume(15, 0L));
    }

    @Test
    public void queueSnapshotExport_capturesSanitizedJsonAndText_onAndOff() {
        SpotifyEsperanto.PlayerState st = new SpotifyEsperanto.PlayerState();
        st.trackUri = "spotify:track:abc123";
        st.trackUid = "uid-1";
        st.trackTitle = "Starlight\nInject";
        st.artistName = "Muse";
        st.durationMs = 240_000L;
        SpotifyEsperanto.QueuedTrack q1 = new SpotifyEsperanto.QueuedTrack();
        q1.uri = "spotify:track:next1";
        q1.durationMs = 185_000L;
        SpotifyEsperanto.QueuedTrack ad = new SpotifyEsperanto.QueuedTrack();
        ad.uri = "spotify:ad:skipme";
        SpotifyEsperanto.QueuedTrack delim = new SpotifyEsperanto.QueuedTrack();
        delim.uri = "spotify:delimiter";
        st.next.add(q1);
        st.next.add(ad);
        st.next.add(delim);

        // OFF: captures nothing and exports empty strings
        SpotifySettings.markApplied(SpotifyPatchFeature.QUEUE_SNAPSHOT_EXPORT.id);
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.QUEUE_SNAPSHOT_EXPORT, false);
        assertEquals(0, SpotifyWaveVHelpers.recordPlayerStateForSnapshot(st));
        assertEquals("", SpotifyWaveVHelpers.exportQueueSnapshotJson());
        assertEquals("", SpotifyWaveVHelpers.exportQueueSnapshotText());

        // ON: captures current track + non-ad queue up to delimiter, sanitizing control chars
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.QUEUE_SNAPSHOT_EXPORT, true);
        assertEquals(2, SpotifyWaveVHelpers.recordPlayerStateForSnapshot(st));
        String json = SpotifyWaveVHelpers.exportQueueSnapshotJson();
        assertTrue(json.contains("zaxor-spotify-queue-snapshot-v1"));
        assertTrue(json.contains("Starlight Inject"));
        assertTrue(json.contains("spotify:track:next1"));
        assertFalse(json.contains("spotify:ad:skipme"));

        String txt = SpotifyWaveVHelpers.exportQueueSnapshotText();
        assertTrue(txt.contains("Starlight Inject — Muse (4:00)"));
        assertTrue(txt.contains("spotify:track:next1 (3:05)"));

        // Toggled OFF stops export
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.QUEUE_SNAPSHOT_EXPORT, false);
        assertEquals("", SpotifyWaveVHelpers.exportQueueSnapshotJson());
    }

    @Test
    public void highContrastNowPlaying_guaranteesWcagAaContrast_onAndOff() {
        int brightArt = 0xFFF5F5DC; // beige/white bright cover
        int darkArt = 0xFF101814;
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.DARK_AMOLED_PLAYER, false);

        // OFF: leaves colors untouched
        assertEquals(brightArt, SpotifyWaveVHelpers.ensureWcagAaBackdropColor(brightArt));
        assertEquals(brightArt, SpotifyPlayerTheme.transformPlayerColor(brightArt));

        // ON: darkens bright backdrops to >= 4.5:1 WCAG AA while preserving already-dark colors
        enableFeature(SpotifyPatchFeature.HIGH_CONTRAST_NOW_PLAYING);
        int adjusted = SpotifyWaveVHelpers.ensureWcagAaBackdropColor(brightArt);
        assertNotEquals(brightArt, adjusted);
        assertTrue("White controls must achieve >= 4.5:1 WCAG AA contrast",
                SpotifyWaveVHelpers.contrastRatio(0xFFFFFFFF, adjusted) >= 4.5);
        assertEquals("Already dark backdrop stays unchanged",
                darkArt, SpotifyWaveVHelpers.ensureWcagAaBackdropColor(darkArt));
        assertEquals(adjusted, SpotifyPlayerTheme.transformPlayerColor(brightArt));

        // Toggled OFF restores stock bright backdrop cleanly
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.HIGH_CONTRAST_NOW_PLAYING, false);
        assertEquals(brightArt, SpotifyPlayerTheme.transformPlayerColor(brightArt));
    }

    @Test
    public void bluetoothAutoResumeGuard_suppressesBurstAndHonorsUserPlay_onAndOff() {
        // OFF: never arms or suppresses
        assertFalse(SpotifyWaveVHelpers.onBluetoothDeviceConnected(10_000L));
        assertFalse(SpotifyWaveVHelpers.isBluetoothGuardArmed(11_000L));
        assertFalse(SpotifyWaveVHelpers.shouldSuppressBluetoothResumeKeyCode(
                KeyEvent.KEYCODE_MEDIA_PLAY, 7, 11_000L));

        // ON: arms 6s guard window on BT reconnect while idle/paused
        enableFeature(SpotifyPatchFeature.BLUETOOTH_AUTO_RESUME_GUARD);
        assertTrue(SpotifyWaveVHelpers.onBluetoothDeviceConnected(10_000L));
        assertTrue(SpotifyWaveVHelpers.isBluetoothGuardArmed(12_000L));
        assertTrue("Hardware BT MEDIA_PLAY burst must be suppressed",
                SpotifyWaveVHelpers.shouldSuppressBluetoothResumeKeyCode(
                        KeyEvent.KEYCODE_MEDIA_PLAY, 7, 12_000L));
        assertFalse("After 6s guard window expires, play passes normally",
                SpotifyWaveVHelpers.shouldSuppressBluetoothResumeKeyCode(
                        KeyEvent.KEYCODE_MEDIA_PLAY, 7, 16_500L));

        // Explicit virtual/user play clears guard immediately
        assertTrue(SpotifyWaveVHelpers.onBluetoothDeviceConnected(20_000L));
        assertFalse("Virtual keyboard play clears guard",
                SpotifyWaveVHelpers.shouldSuppressBluetoothResumeKeyCode(
                        KeyEvent.KEYCODE_MEDIA_PLAY, KeyCharacterMap.VIRTUAL_KEYBOARD, 21_000L));
        assertFalse(SpotifyWaveVHelpers.isBluetoothGuardArmed(21_000L));

        // Unsolicited playing state during guard triggers pause and disarms guard
        assertTrue(SpotifyWaveVHelpers.onBluetoothDeviceConnected(30_000L));
        SpotifyEsperanto.PlayerState playing = new SpotifyEsperanto.PlayerState();
        playing.paused = false;
        playing.advertisement = false;
        assertTrue(SpotifyWaveVHelpers.onPlayerStateForBluetoothGuard(playing, 31_000L));
        assertFalse("Guard disarms after handling burst so user can press Play next",
                SpotifyWaveVHelpers.isBluetoothGuardArmed(31_500L));

        // OFF immediately disarms
        assertTrue(SpotifyWaveVHelpers.onBluetoothDeviceConnected(40_000L));
        SpotifySettings.setFeatureEnabled(SpotifyPatchFeature.BLUETOOTH_AUTO_RESUME_GUARD, false);
        assertFalse(SpotifyWaveVHelpers.isBluetoothGuardArmed(41_000L));
    }
}
