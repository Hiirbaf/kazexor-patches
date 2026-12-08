// extensions/netflix/src/test/java/app/zaxor/extension/netflix/NetflixWaveVTest.java
// Java / Pure JVM JUnit 4 / ON & OFF behavioral unit tests for all 5 Netflix Wave V patches

package app.zaxor.extension.netflix;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public final class NetflixWaveVTest {

    @Before
    public void setUp() {
        NetflixSettings.clearTestState();
        NetflixWaveVController.resetForTesting();
        NetflixSettings.markApplied(NetflixPatchFeature.NF_NIGHT_DIALOGUE_LEVELER.id);
        NetflixSettings.markApplied(NetflixPatchFeature.NF_BINGE_SESSION_BREAK_GUARD.id);
        NetflixSettings.markApplied(NetflixPatchFeature.NF_HIGH_CONTRAST_SUBTITLE_BOX.id);
        NetflixSettings.markApplied(NetflixPatchFeature.NF_THERMAL_PLAYBACK_GOVERNOR.id);
        NetflixSettings.markApplied(NetflixPatchFeature.NF_LOCAL_WATCH_NOTES_VAULT.id);
    }

    @After
    public void tearDown() {
        NetflixWaveVController.resetForTesting();
        NetflixSettings.clearTestState();
    }

    @Test
    public void nightDialogueLeveler_activatesNightDrcWhenOnAndYieldsWhenOff() {
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_NIGHT_DIALOGUE_LEVELER, false);
        assertEquals(NetflixAudioDsp.PRESET_OFF, NetflixWaveVController.resolveNightDialoguePreset(NetflixAudioDsp.PRESET_OFF));
        assertEquals(NetflixAudioDsp.PRESET_OFF, NetflixAudioDsp.getEffectiveDspPreset());

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_NIGHT_DIALOGUE_LEVELER, true);
        assertEquals(NetflixAudioDsp.PRESET_NIGHT_DRC, NetflixWaveVController.resolveNightDialoguePreset(NetflixAudioDsp.PRESET_OFF));
        assertEquals(NetflixAudioDsp.PRESET_NIGHT_DRC, NetflixAudioDsp.getEffectiveDspPreset());
    }

    @Test
    public void bingeSessionBreakGuard_triggersAtLimitWithCooldownAndOffSuppresses() {
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_BINGE_SESSION_BREAK_GUARD, false);
        assertFalse(NetflixWaveVController.isEyeBreakDue(60 * 60_000L, 45, 5_000_000L, 0L));

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_BINGE_SESSION_BREAK_GUARD, true);
        assertFalse(NetflixWaveVController.isEyeBreakDue(44 * 60_000L, 45, 5_000_000L, 0L));
        assertTrue(NetflixWaveVController.isEyeBreakDue(45 * 60_000L, 45, 5_000_000L, 0L));
        assertFalse(NetflixWaveVController.isEyeBreakDue(50 * 60_000L, 45, 5_100_000L, 5_000_000L));
        assertTrue(NetflixWaveVController.isEyeBreakDue(65 * 60_000L, 45, 6_000_000L, 5_000_000L));
    }

    @Test
    public void highContrastSubtitleBox_wcagRatioAndOnOffToggle() {
        double ratio = NetflixWaveVController.computeContrastRatio(
                NetflixWaveVController.SUBTITLE_HC_TEXT_ARGB,
                NetflixWaveVController.SUBTITLE_HC_BG_ARGB);
        assertTrue("Expected WCAG AAA contrast >= 10.0, got " + ratio, ratio >= 10.0);
        assertTrue(NetflixWaveVController.isSubtitleViewCandidate("com.netflix.SubtitleView", ""));
        assertFalse(NetflixWaveVController.isSubtitleViewCandidate("android.widget.Button", "play_btn"));

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_HIGH_CONTRAST_SUBTITLE_BOX, false);
        assertEquals(0, NetflixWaveVController.resolveSubtitleBackdropColor());

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_HIGH_CONTRAST_SUBTITLE_BOX, true);
        assertEquals(NetflixWaveVController.SUBTITLE_HC_BG_ARGB, NetflixWaveVController.resolveSubtitleBackdropColor());
    }

    @Test
    public void thermalPlaybackGovernor_capsPlayerUnderModerateThermalAndRestoresWhenOffOrCool() {
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_THERMAL_PLAYBACK_GOVERNOR, true);
        assertTrue(NetflixWaveVController.shouldCapRefreshTo60Hz(true, 2));
        assertTrue(NetflixWaveVController.shouldCapRefreshTo60Hz(true, 3));
        assertFalse(NetflixWaveVController.shouldCapRefreshTo60Hz(true, 0));
        assertFalse(NetflixWaveVController.shouldCapRefreshTo60Hz(false, 3));

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_THERMAL_PLAYBACK_GOVERNOR, false);
        assertFalse(NetflixWaveVController.shouldCapRefreshTo60Hz(true, 3));
    }

    @Test
    public void localWatchNotesVault_formatsTimecodesRoundTripsJsonAndRespectsOff() {
        assertEquals("05:12", NetflixWaveVController.formatTimecode(312_000L));
        assertEquals("01:02:05", NetflixWaveVController.formatTimecode(3_725_000L));

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_LOCAL_WATCH_NOTES_VAULT, false);
        assertTrue(NetflixWaveVController.addWatchNote(Collections.emptyList(), "Dark", "S1E1", 60_000L, "Clue", 1000L).isEmpty());
        assertEquals("", NetflixWaveVController.exportWatchNotesJson(Collections.emptyList()));

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.NF_LOCAL_WATCH_NOTES_VAULT, true);
        List<NetflixWaveVController.WatchTimecodeNote> notes = NetflixWaveVController.addWatchNote(
                Collections.emptyList(), "Dark\u202E", "S1E1", 312_000L, "Cave\u0007 map clue", 1000L);
        assertEquals(1, notes.size());
        assertEquals("Dark", notes.get(0).showTitle);
        assertEquals("Cave map clue", notes.get(0).noteText);

        String json = NetflixWaveVController.exportWatchNotesJson(notes);
        assertTrue(json.contains("zaxor-nf-watch-notes-v1"));
        List<NetflixWaveVController.WatchTimecodeNote> reparsed = NetflixWaveVController.parseWatchNotesJson(json);
        assertEquals(1, reparsed.size());
        assertEquals(312_000L, reparsed.get(0).timecodeMs);
    }
}
