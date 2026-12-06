// extensions/netflix/src/test/java/app/zaxor/extension/netflix/NetflixExtensionTest.java
package app.zaxor.extension.netflix;

import android.content.pm.ActivityInfo;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

public class NetflixExtensionTest {

    @Before
    public void setUp() {
        NetflixSettings.clearTestState();
    }

    @After
    public void tearDown() {
        NetflixSettings.clearTestState();
    }

    @Test
    public void testMasterPauseOverridesRuntimeGates() {
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.AUTO_SKIP, true);
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.SKIP_ADS, true);
        assertTrue(NetflixSettings.isActive(NetflixPatchFeature.AUTO_SKIP));
        assertTrue(NetflixSettings.isActive(NetflixPatchFeature.SKIP_ADS));

        NetflixSettings.setPaused(true);
        assertFalse(NetflixSettings.isActive(NetflixPatchFeature.AUTO_SKIP));
        assertFalse(NetflixSettings.isActive(NetflixPatchFeature.SKIP_ADS));

        NetflixSettings.setPaused(false);
        assertTrue(NetflixSettings.isActive(NetflixPatchFeature.AUTO_SKIP));
        assertTrue(NetflixSettings.isActive(NetflixPatchFeature.SKIP_ADS));
    }

    @Test
    public void testHoldSpeedAndSeekStepBounds() {
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.CUSTOM_HOLD_SPEED, true);
        NetflixSettings.setHoldSpeedX10(25);
        assertEquals(2.5f, NetflixRuntime.getHoldPlaybackSpeed(1.5f), 0.001f);
        assertEquals(2.5f, NetflixRuntime.getMaxPlaybackSpeedCap(2.0f), 0.001f);

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.CUSTOM_HOLD_SPEED, false);
        assertEquals(1.5f, NetflixRuntime.getHoldPlaybackSpeed(1.5f), 0.001f);
        assertEquals(2.0f, NetflixRuntime.getMaxPlaybackSpeedCap(2.0f), 0.001f);

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.CUSTOM_SEEK_STEP, true);
        NetflixSettings.setSeekStepSeconds(20);
        assertEquals(20, NetflixRuntime.getSeekStepSeconds(10));

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.CUSTOM_SEEK_STEP, false);
        assertEquals(10, NetflixRuntime.getSeekStepSeconds(10));
    }

    @Test
    public void testAdBreaksAndHomeGamesRowFiltering() {
        List<String> ads = Arrays.asList("ad1", "ad2");
        assertEquals(ads, NetflixRuntime.filterAdBreaks(ads));
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.SKIP_ADS, true);
        assertEquals(Collections.emptyList(), NetflixRuntime.filterAdBreaks(ads));

        List<Object> rows = Arrays.<Object>asList("Row(billboard)", "Row(gamesBillboard)", "Row(popularGames)", "Row(trendingNow)");
        assertEquals(4, NetflixRuntime.filterHomeRows(rows).size());
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.HIDE_GAMES_ROWS, true);
        List filtered = NetflixRuntime.filterHomeRows(rows);
        assertEquals(2, filtered.size());
        assertEquals("Row(billboard)", filtered.get(0));
        assertEquals("Row(trendingNow)", filtered.get(1));
    }

    @Test
    public void testAmoledColorRemappingAndJsonRoundTrip() {
        assertEquals(0xFF000000, NetflixRuntime.remapAmoledColor(0xFF141414));
        assertEquals(0xFF0E0E0E, NetflixRuntime.remapAmoledColor(0xFF222222));
        NetflixSettings.setAmoledElevated(false);
        assertEquals(0xFF000000, NetflixRuntime.remapAmoledColor(0xFF222222));

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.AUTO_SKIP, true);
        NetflixSettings.setHoldSpeedX10(30);
        NetflixSettings.setSeekStepSeconds(5);
        String json = NetflixSettings.exportJson();

        NetflixSettings.resetAllToDefaults();
        assertFalse(NetflixSettings.isActive(NetflixPatchFeature.AUTO_SKIP));

        int imported = NetflixSettings.importJson(json);
        assertTrue(imported >= 3);
        assertTrue(NetflixSettings.isActive(NetflixPatchFeature.AUTO_SKIP));
        assertEquals(30, NetflixSettings.getHoldSpeedX10());
        assertEquals(5, NetflixSettings.getSeekStepSeconds());
    }

    @Test
    public void testRotationLockMappingAndI18nFold() {
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE,
                NetflixRotationLock.userOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE));
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT,
                NetflixRotationLock.userOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT));
        assertEquals("tieng viet", NetflixI18n.fold("Tiếng Việt"));
    }
}
