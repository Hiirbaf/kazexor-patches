// extensions/netflix/src/test/java/app/zaxor/extension/netflix/NetflixWaveGTest.java
package app.zaxor.extension.netflix;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class NetflixWaveGTest {

    @Before
    public void setUp() {
        NetflixSettings.clearTestState();
        NetflixSceneBookmarks.resetForTest();
        NetflixRuntime.cancelSleepTimer();
        NetflixRuntime.resetBackExitForTest();
        NetflixPlayerToolbox.resetForTest();
        NetflixDeviceAudioProfile.setActiveRouteForTest(NetflixDeviceAudioProfile.ROUTE_SPEAKER);
    }

    @Test
    public void deviceAudioProfileRoutesDefaultPresetsDeterministically() {
        assertEquals(NetflixAudioDsp.PRESET_DIALOGUE,
                NetflixSettings.getDeviceProfileDspPreset(NetflixDeviceAudioProfile.ROUTE_SPEAKER));
        assertEquals(NetflixAudioDsp.PRESET_OFF,
                NetflixSettings.getDeviceProfileDspPreset(NetflixDeviceAudioProfile.ROUTE_BLUETOOTH));
        assertEquals(NetflixAudioDsp.PRESET_OFF,
                NetflixSettings.getDeviceProfileDspPreset(NetflixDeviceAudioProfile.ROUTE_WIRED));
        NetflixDeviceAudioProfile.setActiveRouteForTest(NetflixDeviceAudioProfile.ROUTE_BLUETOOTH);
        assertEquals(NetflixDeviceAudioProfile.ROUTE_BLUETOOTH, NetflixDeviceAudioProfile.getActiveRoute());
    }

    @Test
    public void sceneBookmarksSanitizesBoundsAndRemovesCleanly() {
        assertNull(NetflixSceneBookmarks.add(-5L, "invalid"));

        NetflixSceneBookmarks.Bookmark b1 = NetflixSceneBookmarks.add(95_000L, "  Boss\u0007\nFight\u202E  ");
        assertNotNull(b1);
        assertEquals("BossFight", b1.label);
        assertEquals(95_000L, b1.positionMs);

        NetflixSceneBookmarks.Bookmark b2 = NetflixSceneBookmarks.add(12_000L, "   ");
        assertNotNull(b2);
        assertEquals("Scene @ 00:12", b2.label);

        List<NetflixSceneBookmarks.Bookmark> list = NetflixSceneBookmarks.list();
        assertEquals(2, list.size());
        assertEquals(b2.id, list.get(0).id);

        assertTrue(NetflixSceneBookmarks.remove(b1.id));
        assertFalse(NetflixSceneBookmarks.remove(999_999L));
        assertEquals(1, NetflixSceneBookmarks.list().size());

        for (int i = 0; i < 40; i++) {
            NetflixSceneBookmarks.add(i * 1000L, "Mark " + i);
        }
        assertEquals(NetflixSceneBookmarks.MAX_BOOKMARKS, NetflixSceneBookmarks.list().size());

        NetflixSceneBookmarks.clearAll();
        assertTrue(NetflixSceneBookmarks.list().isEmpty());
    }

    @Test
    public void sleepTimerSupportsMinutesExtendAndEndOfEpisodeBadge() {
        assertEquals("X0R", NetflixPlayerToolbox.getAbLoopBadgeText());

        NetflixRuntime.startSleepTimer(15);
        int rem = NetflixRuntime.getSleepTimerRemainingMinutes();
        assertTrue(rem >= 14 && rem <= 15);
        assertFalse(NetflixRuntime.isSleepAtEndOfEpisode());
        assertTrue(NetflixPlayerToolbox.getAbLoopBadgeText().startsWith("X0R · "));

        NetflixRuntime.extendSleepTimer(10);
        int ext = NetflixRuntime.getSleepTimerRemainingMinutes();
        assertTrue(ext >= 24 && ext <= 25);

        NetflixRuntime.startSleepAtEndOfEpisode();
        assertTrue(NetflixRuntime.isSleepAtEndOfEpisode());
        assertEquals(0, NetflixRuntime.getSleepTimerRemainingMinutes());
        assertEquals("X0R · EndEp", NetflixPlayerToolbox.getAbLoopBadgeText());

        assertTrue(NetflixRuntime.consumeEndOfEpisodeSleepTimer());
        assertFalse(NetflixRuntime.isSleepAtEndOfEpisode());
        assertFalse(NetflixRuntime.consumeEndOfEpisodeSleepTimer());
        assertEquals("X0R", NetflixPlayerToolbox.getAbLoopBadgeText());
    }

    @Test
    public void doubleBackExitRespectsNullAndDisabledState() {
        assertFalse(NetflixRuntime.shouldConsumeBackExit(null));
        assertFalse(NetflixRuntime.isBrowseExitCandidate(null));
        assertFalse(NetflixRuntime.hasOpenFragmentBackStack(null));
    }
}
