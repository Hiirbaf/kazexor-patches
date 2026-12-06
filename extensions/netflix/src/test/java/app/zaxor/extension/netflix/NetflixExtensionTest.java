// extensions/netflix/src/test/java/app/zaxor/extension/netflix/NetflixExtensionTest.java
package app.zaxor.extension.netflix;

import android.content.pm.ActivityInfo;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;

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

    @Test
    public void testWave2CodecsOfflineAndHomeDeclutter() {
        assertFalse(NetflixRuntime.shouldEnableAv1(false));
        assertFalse(NetflixRuntime.shouldEnableHdr10(false));
        assertFalse(NetflixRuntime.shouldEnableDolbyVision(false));
        assertFalse(NetflixRuntime.shouldEnableAv1Hdr10Plus(false));

        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.UNLOCK_CODECS_HDR, true);
        assertTrue(NetflixRuntime.shouldEnableAv1(false));
        assertTrue(NetflixRuntime.shouldEnableHdr10(false));
        assertTrue(NetflixRuntime.shouldEnableDolbyVision(false));
        assertFalse(NetflixRuntime.shouldEnableAv1Hdr10Plus(false)); // default false
        NetflixSettings.setForceAv1Hdr10Plus(true);
        assertTrue(NetflixRuntime.shouldEnableAv1Hdr10Plus(false));

        assertFalse(NetflixRuntime.shouldEnableMultiChannelOffline(false));
        assertTrue(NetflixRuntime.shouldDisableOfflineFeature(true));
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.OFFLINE_DOWNLOAD_TWEAKS, true);
        assertTrue(NetflixRuntime.shouldEnableMultiChannelOffline(false));
        assertFalse(NetflixRuntime.shouldDisableOfflineFeature(true));

        List<Object> rows = Arrays.<Object>asList(
                "Row(continueWatching)",
                "Row(type=billboard)",
                "Row(comingSoon)",
                "Row(mostWatched)",
                "Row(verticalClipSingleModule)");
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.DECLUTTER_HOME_FEED, true);
        // Defaults: comingSoon=true, trendingClips=true, billboard=false, topTen=false
        List filtered = NetflixRuntime.filterHomeRows(rows);
        assertEquals(3, filtered.size());
        NetflixSettings.setHideBillboard(true);
        NetflixSettings.setHideTopTen(true);
        List filteredAll = NetflixRuntime.filterHomeRows(rows);
        assertEquals(1, filteredAll.size());
        assertEquals("Row(continueWatching)", filteredAll.get(0));
    }

    @Test
    public void testCatalogLanguageLocaleOverrideAndManifestMerge() throws Exception {
        Map<String, String> headers = new LinkedHashMap<>();
        headers.put("x-netflix.context.locales", "vi");
        headers.put("x-netflix.request.client.languages", "vi");
        headers.put("languages", "vi");
        headers.put("x-netflix.client.current-profile-guid", "PROFILE_TU_123");

        // Disabled by default: only profile GUID is captured, headers untouched
        NetflixRuntime.overrideCatalogLocaleMap(headers);
        assertEquals("PROFILE_TU_123", NetflixRuntime.getActiveProfileGuid());
        assertEquals("vi", headers.get("x-netflix.context.locales"));
        assertEquals("vi", headers.get("x-netflix.request.client.languages"));
        assertEquals("vi", headers.get("languages"));

        // Enabled with default en-US
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.UNLOCK_CATALOG_LANGUAGES, true);
        NetflixRuntime.overrideCatalogLocaleMap(headers);
        assertEquals("en-US", headers.get("x-netflix.context.locales"));
        assertEquals("en-US", headers.get("x-netflix.request.client.languages"));
        assertEquals("en-US", headers.get("languages"));

        // Custom ja locale + manifest track merge
        NetflixSettings.setCatalogLocale("ja");
        JSONObject manifest = new JSONObject();
        manifest.put("languages", new JSONArray(Arrays.asList("vi")));
        NetflixRuntime.overrideManifestLanguages(manifest);
        JSONArray langs = manifest.getJSONArray("languages");
        assertEquals(2, langs.length());
        assertEquals("ja", langs.getString(0));
        assertEquals("vi", langs.getString(1));

        // Merge disabled: only target locale requested
        NetflixSettings.setCatalogMergeTracks(false);
        JSONObject manifestNoMerge = new JSONObject();
        manifestNoMerge.put("languages", new JSONArray(Arrays.asList("vi")));
        NetflixRuntime.overrideManifestLanguages(manifestNoMerge);
        JSONArray langsNoMerge = manifestNoMerge.getJSONArray("languages");
        assertEquals(1, langsNoMerge.length());
        assertEquals("ja", langsNoMerge.getString(0));
    }

    private enum FakeLoMoType {
        BILLBOARD("billboard"),
        TOP_TEN("mostWatched"),
        GAME_BILLBOARD("gamesBillboard"),
        COMING_SOON("comingSoon"),
        POPULAR_GAMES("popularGames"),
        STANDARD("");

        final String L;
        FakeLoMoType(String l) { this.L = l; }
    }

    private static final class FakeGraphQLLomoOnDepp {
        private final FakeLoMoType t;
        FakeGraphQLLomoOnDepp(FakeLoMoType t) { this.t = t; }
        public FakeLoMoType getType() { return t; }
        @Override public String toString() { return "GraphQLLomoOnDepp@" + Integer.toHexString(hashCode()); }
    }

    private static final class FakeRowWrapper {
        final FakeGraphQLLomoOnDepp d;
        FakeRowWrapper(FakeLoMoType t) { this.d = new FakeGraphQLLomoOnDepp(t); }
        @Override public String toString() { return "FetchRowResponse(row=" + d + ")"; }
    }

    @Test
    public void testLoMoReflectionUnwrapFiltersRealObfuscatedRows() {
        List<Object> rows = Arrays.<Object>asList(
                new FakeRowWrapper(FakeLoMoType.BILLBOARD),
                new FakeRowWrapper(FakeLoMoType.GAME_BILLBOARD),
                new FakeRowWrapper(FakeLoMoType.TOP_TEN),
                new FakeRowWrapper(FakeLoMoType.COMING_SOON),
                new FakeRowWrapper(FakeLoMoType.STANDARD)
        );
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.HIDE_GAMES_ROWS, true);
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.DECLUTTER_HOME_FEED, true);
        NetflixSettings.setHideBillboard(true);
        NetflixSettings.setHideTopTen(true);
        NetflixSettings.setHideComingSoon(true);

        List filtered = NetflixRuntime.filterHomeRows(rows);
        assertEquals(1, filtered.size());
        assertEquals(FakeLoMoType.STANDARD, ((FakeRowWrapper) filtered.get(0)).d.getType());
        assertTrue(NetflixRuntime.shouldHideHomeRow(new FakeGraphQLLomoOnDepp(FakeLoMoType.BILLBOARD)));
        assertTrue(NetflixRuntime.shouldHideHomeRow(new FakeGraphQLLomoOnDepp(FakeLoMoType.POPULAR_GAMES)));
        assertTrue(NetflixRuntime.shouldHideHomeRow(new FakeGraphQLLomoOnDepp(FakeLoMoType.TOP_TEN)));
        assertFalse(NetflixRuntime.shouldHideHomeRow(new FakeGraphQLLomoOnDepp(FakeLoMoType.STANDARD)));
        assertFalse(NetflixRuntime.shouldShowBillboard(true));
        NetflixSettings.setHideBillboard(false);
        assertTrue(NetflixRuntime.shouldShowBillboard(true));
        assertFalse(NetflixRuntime.shouldHidePinotSection(null));
        assertFalse(NetflixRuntime.shouldHidePinotSection("PinotPageData(type=home)"));
        assertEquals(0xFF000000, NetflixRuntime.remapAmoledColor(0xFF1F1F1F));
    }

    public static final class FakeSubtitlePref {
        public final String json;
        public FakeSubtitlePref(String json) { this.json = json; }
    }

    private static final class FakeTextStyle {
        public Integer fontSize = 100;
    }

    private static final class FakePlaybackSession {
        private float speed = 1.0f;
        public float getSpeed() { return speed; }
        public void setSpeed(float s) { this.speed = s; }
    }

    private static final class FakeProfileItem {
        private final String repr;
        FakeProfileItem(String repr) { this.repr = repr; }
        @Override public String toString() { return repr; }
    }

    private static final class FakeProfileClickLambda {
        final FakeProfileItem model;
        final boolean editMode;
        FakeProfileClickLambda(FakeProfileItem m, boolean edit) { this.model = m; this.editMode = edit; }
        public Object invoke() { return null; }
    }

    private static final class FakeUmaAlert {
        private final boolean blocking;
        FakeUmaAlert(boolean blocking) { this.blocking = blocking; }
        @Override public String toString() { return "UmaAlert(blocking=" + blocking + ")"; }
    }

    @Test
    public void testWave3SubtitleSpeedAdvisoryUmaAndProfileLogic() {
        // 1. Custom subtitle styling override
        NetflixSettings.markApplied(NetflixPatchFeature.CUSTOM_SUBTITLE_STYLE.id);
        NetflixSettings.applyPatchDefault("nf_subtitle_pref_class=" + FakeSubtitlePref.class.getName());
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.CUSTOM_SUBTITLE_STYLE, true);
        NetflixSettings.setSubtitleColor("yellow");
        NetflixSettings.setSubtitleSizePercent(150);
        NetflixSettings.setSubtitleBgOpacity("NONE");
        NetflixSettings.setSubtitleEdgeStyle("DROP_SHADOW");

        Object overridden = NetflixRuntime.overrideSubtitlePref(null);
        assertTrue(overridden instanceof FakeSubtitlePref);
        String json = ((FakeSubtitlePref) overridden).json;
        assertTrue(json.contains("\"charColor\":\"yellow\""));
        assertTrue(json.contains("\"backgroundOpacity\":\"NONE\""));
        assertTrue(json.contains("\"charEdgeAttrs\":\"DROP_SHADOW\""));
        FakeTextStyle ts = new FakeTextStyle();
        NetflixRuntime.overrideSubtitleTextStyle(ts);
        assertEquals(Integer.valueOf(150), ts.fontSize);

        // 2. Expanded & persistent playback speed
        NetflixSettings.markApplied(NetflixPatchFeature.PERSISTENT_PLAYBACK_SPEED.id);
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.PERSISTENT_PLAYBACK_SPEED, true);
        NetflixSettings.setPersistentSpeedX100(200);
        NetflixSettings.setSpeedSliderMaxX10(30);
        assertEquals(3.0f, NetflixRuntime.getMaxPlaybackSpeedCap(2.0f), 0.01f);
        assertEquals(3.0f, NetflixRuntime.getSpeedSliderMax(1.5f), 0.01f);

        FakePlaybackSession session = new FakePlaybackSession();
        NetflixRuntime.applyPersistentSpeedIfNeeded(session, true, "setSpeed", "getSpeed");
        assertEquals(2.0f, session.getSpeed(), 0.01f);
        NetflixRuntime.onUserSelectedPlaybackSpeed(1.75f);
        assertEquals(175, NetflixSettings.getPersistentSpeedX100());

        // 3. Hide content advisory
        NetflixSettings.markApplied(NetflixPatchFeature.HIDE_CONTENT_ADVISORY.id);
        assertFalse(NetflixRuntime.shouldDisableContentAdvisory(false));
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.HIDE_CONTENT_ADVISORY, true);
        assertTrue(NetflixRuntime.shouldDisableContentAdvisory(false));

        // 4. Block UMA popups (soft vs blocking)
        NetflixSettings.markApplied(NetflixPatchFeature.BLOCK_UMA_POPUPS.id);
        NetflixSettings.setFeatureEnabled(NetflixPatchFeature.BLOCK_UMA_POPUPS, true);
        assertFalse(NetflixRuntime.shouldAllowUmaAlert(true, new FakeUmaAlert(false)));
        assertTrue(NetflixRuntime.shouldAllowUmaAlert(true, new FakeUmaAlert(true)));
        NetflixSettings.setBlockHardUma(true);
        assertFalse(NetflixRuntime.shouldAllowUmaAlert(true, new FakeUmaAlert(true)));

        // 5. Auto-select profile remembers clicked profile and ignores edit mode
        NetflixSettings.markApplied(NetflixPatchFeature.AUTO_SELECT_PROFILE.id);
        NetflixRuntime.resetProfileAutoStateForTest();
        FakeProfileItem tu = new FakeProfileItem("ProfileGridItemUiModel(name=Tú, locked=false, isKids=false, restricted=false, nonSelectable=false, profileGuid=GUID_TU, isCurrentProfile=true)");
        NetflixRuntime.onProfileTileClicked(new FakeProfileClickLambda(tu, true));
        assertEquals("", NetflixSettings.getDefaultProfileGuid());
        NetflixRuntime.onProfileTileClicked(new FakeProfileClickLambda(tu, false));
        assertEquals("GUID_TU", NetflixSettings.getDefaultProfileGuid());
        assertEquals("Tú", NetflixSettings.getDefaultProfileName());
    }
}
