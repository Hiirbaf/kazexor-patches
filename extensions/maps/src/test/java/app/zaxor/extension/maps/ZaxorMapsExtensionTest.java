package app.zaxor.extension.maps;

import static org.junit.Assert.*;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ZaxorMapsExtensionTest {
    @Before
    public void resetStaticFlags() {
        ZaxorMapsPrefs.MASTER_PAUSED = false;
        ZaxorMapsPrefs.PIP_ENABLED = true;
        ZaxorMapsPrefs.NO_LIVE_UPDATE = false;
        ZaxorMapsPrefs.KEEP_AWAKE = false;
        ZaxorMapsPrefs.DISABLE_HAPTICS = false;
        ZaxorMapsPrefs.LIVE_HUD = false;
        ZaxorMapsPrefs.HUD_IMPERIAL = false;
        ZaxorMapsPrefs.CLEAN_SHARE = true;
        ZaxorMapsPrefs.ELEVATE_NAV_BUTTONS = true;
        ZaxorMapsPrefs.ELEVATE_NAV_DP = 165;
        ZaxorMapsPrefs.SHOW_NAV_ICONS = true;
        ZaxorMapsPrefs.NAVATAR_ALL_MODES = true;
        ZaxorMapsPrefs.AA_ANY_MODE = true;
        ZaxorMapsPrefs.AA_ALWAYS_TWO_WHEELER = false;
        ZaxorMapsPrefs.AA_SKIP_PRIVATE_CAR = true;
        ZaxorMapsPrefs.BYD_BATTERY_CARD = true;
        ZaxorMapsPrefs.SHORT_LINK_EXPAND = true;
        ZaxorMapsPrefs.NAV_AUDIO_CHANNEL = MapsAudioRouting.CHANNEL_AUTO_BYD;
        ZaxorMapsPrefs.TTS_ENHANCEMENT = true;
        ZaxorMapsPrefs.BYD_MOTION_SENSORS = true;
        ZaxorMapsPrefs.EV_BATTERY_ICON = true;
    }

    @After
    public void tearDown() {
        resetStaticFlags();
    }

    @Test
    public void cleanShareStripsMapsTrackingParamsAndPreservesPlaceQuery() {
        String dirty = "Check this place https://maps.app.goo.gl/AbCd123?g_st=ic&entry=gps&coh=1234&utm_source=share&q=Hanoi";
        String cleaned = MapsCleanShare.cleanText(dirty);
        assertEquals("Check this place https://maps.app.goo.gl/AbCd123?q=Hanoi", cleaned);

        String onlyTrackers = "https://www.google.com/maps/place/Test?g_st=ac&g_ep=xyz&fbclid=abc#anchor";
        assertEquals("https://www.google.com/maps/place/Test#anchor", MapsCleanShare.cleanUrl(onlyTrackers));

        String nonMaps = "https://example.com/page?utm_source=keep&g_st=keep";
        assertEquals(nonMaps, MapsCleanShare.cleanUrl(nonMaps));

        // Spoofed Maps domain embedded in query string of unrelated host MUST NOT be modified!
        String spoofed = "https://evil.example/redirect?u=maps.app.goo.gl&g_st=ic";
        assertEquals(spoofed, MapsCleanShare.cleanUrl(spoofed));

        // Regional Google Maps domain + trailing sentence punctuation preserved!
        String regional = "Meet here (https://www.google.co.jp/maps/place/Tokyo?g_st=ic&q=Tokyo).";
        assertEquals("Meet here (https://www.google.co.jp/maps/place/Tokyo?q=Tokyo).", MapsCleanShare.cleanText(regional));
    }

    @Test
    public void liveHudFormatsCompassBearingsAccurately() {
        assertEquals("N 0\u00B0", MapsLiveHud.formatBearing(0f));
        assertEquals("NE 45\u00B0", MapsLiveHud.formatBearing(45f));
        assertEquals("E 90\u00B0", MapsLiveHud.formatBearing(90f));
        assertEquals("S 180\u00B0", MapsLiveHud.formatBearing(180f));
        assertEquals("W 270\u00B0", MapsLiveHud.formatBearing(-90f));
        assertEquals("N 0\u00B0", MapsLiveHud.formatBearing(360f));
        assertEquals("N 0\u00B0", MapsLiveHud.formatBearing(359.8f));
    }

    @Test
    public void settingsExportAndImportEnforceStrictTypedAllowlist() throws Exception {
        Map<String, Object> ungoogledSource = new HashMap<>();
        ungoogledSource.put("black_theme", true);
        ungoogledSource.put("proxy", "192.168.1.5:8080");
        ungoogledSource.put("proxy_on", true);
        ungoogledSource.put("proxy_host", "192.168.1.5");
        ungoogledSource.put("proxy_port", 8080);
        ungoogledSource.put("location_sharing_notice_accepted", Collections.singleton("user@gmail.com"));
        ungoogledSource.put("prev_dark_mode", 1);
        ungoogledSource.put("elevenlabs_api_key", "sk_live_secret");

        JSONObject exported = ZaxorMapsPrefs.filterExportForTest(ungoogledSource, true);
        assertTrue(exported.getBoolean("black_theme"));
        assertFalse(exported.has("proxy"));
        assertFalse(exported.has("proxy_on"));
        assertFalse(exported.has("proxy_host"));
        assertFalse(exported.has("proxy_port"));
        assertFalse(exported.has("location_sharing_notice_accepted"));
        assertFalse(exported.has("prev_dark_mode"));
        assertFalse(exported.has("elevenlabs_api_key"));

        // Import rejects proxy hijack, wrong types, and clamps dp bounds
        String malicious = "{\"schema\":\"zaxor-maps-settings-v1\","
                + "\"zaxor\":{\"keep_awake\":true,\"elevate_nav_dp\":999,\"live_hud\":\"bad_type\",\"api_key\":\"x\"},"
                + "\"ungoogled\":{\"proxy_on\":true,\"proxy_host\":\"evil.example\",\"proxy_port\":3128,"
                + "\"speeding_chime\":true,\"black_theme\":true,\"location_sharing_notice_accepted\":\"a@b.com\"}}";
        Map<String, Object> parsed = ZaxorMapsPrefs.validateImportForTest(malicious);
        assertNotNull(parsed);
        assertEquals(Boolean.TRUE, parsed.get("zaxor.keep_awake"));
        assertEquals(400, parsed.get("zaxor.elevate_nav_dp"));
        assertFalse(parsed.containsKey("zaxor.live_hud"));
        assertFalse(parsed.containsKey("zaxor.api_key"));
        assertEquals(Boolean.TRUE, parsed.get("ungoogled.black_theme"));
        assertFalse(parsed.containsKey("ungoogled.proxy_on"));
        assertFalse(parsed.containsKey("ungoogled.proxy_host"));
        assertFalse(parsed.containsKey("ungoogled.speeding_chime"));
        assertFalse(parsed.containsKey("ungoogled.location_sharing_notice_accepted"));
    }

    @Test
    public void blitzerHardeningAndBydBoundsAndSsmlStrip() {
        String hostileJson = "{\"pois\":["
                + "{\"lat\":\"Infinity\",\"lng\":\"13.4\",\"vmax\":\"50\",\"type\":\"1\"},"
                + "{\"lat\":\"95.0\",\"lng\":\"13.4\",\"vmax\":\"50\",\"type\":\"1\"},"
                + "{\"lat\":\"52.52\",\"lng\":\"13.40\",\"vmax\":\"-10\",\"type\":\"1\",\"street\":\"" + new String(new char[200]).replace('\0', 'A') + "\"}"
                + "]}";
        List<BlitzerMobileCameras.Trap> traps = BlitzerMobileCameras.parsePoisJson(hostileJson);
        assertEquals(1, traps.size());
        assertEquals(0, traps.get(0).maxSpeedKmh);
        assertEquals(120, traps.get(0).street.length());
        assertEquals(52.5, BlitzerMobileCameras.snapToGridCenter(52.52), 1e-6);

        assertEquals("78% (320 km)", MapsBydVehicle.formatTelemetry(78.2f, 320.4f));
        assertEquals("", MapsBydVehicle.formatTelemetry(Float.NaN, -5f));
        assertEquals("", MapsBydVehicle.formatTelemetry(150f, 50000f));

        assertEquals("Turn left ahead", VoiceSynthesisRouter.stripSsml("<speak>Turn <emphasis>left</emphasis> ahead</speak>"));
        assertNull(VoiceSynthesisRouter.stripSsml("   <break time=\"1s\"/>  "));
    }

    @Test
    public void blitzerJsonParserHandlesValidAndMalformedInput() {
        String json = "{\"pois\":["
                + "{\"lat\":\"52.5200\",\"lng\":\"13.4050\",\"vmax\":\"50\",\"type\":\"1\",\"street\":\"Alexanderplatz\"},"
                + "{\"lat\":\"bad\",\"lng\":\"13.4\",\"vmax\":\"30\",\"type\":\"2\"},"
                + "{\"lat\":\"48.1351\",\"lng\":\"11.5820\",\"vmax\":\"80\",\"type\":\"ts\",\"street\":\"A9\"}"
                + "]}";
        List<BlitzerMobileCameras.Trap> traps = BlitzerMobileCameras.parsePoisJson(json);
        assertEquals(2, traps.size());
        assertEquals(52.52, traps.get(0).lat, 1e-4);
        assertEquals(50, traps.get(0).maxSpeedKmh);
        assertEquals("Alexanderplatz", traps.get(0).street);
        assertEquals(80, traps.get(1).maxSpeedKmh);
        assertEquals(0, traps.get(1).typeCode);
        assertTrue(BlitzerMobileCameras.parsePoisJson("not json").isEmpty());
        assertTrue(BlitzerMobileCameras.parsePoisJson("").isEmpty());
    }

    @Test
    public void pictureInPictureAndLiveUpdateRespectMasterPause() {
        ZaxorMapsPrefs.PIP_ENABLED = false;
        assertFalse(MapsPictureInPicture.autoEnter(true));
        ZaxorMapsPrefs.MASTER_PAUSED = true;
        assertTrue(MapsPictureInPicture.autoEnter(true));

        ZaxorMapsPrefs.MASTER_PAUSED = false;
        ZaxorMapsPrefs.NO_LIVE_UPDATE = true;
        assertFalse(MapsLiveUpdateControl.filterPromotedOngoing(true));
        ZaxorMapsPrefs.NO_LIVE_UPDATE = false;
        assertTrue(MapsLiveUpdateControl.filterPromotedOngoing(true));
        ZaxorMapsPrefs.NO_LIVE_UPDATE = true;
        ZaxorMapsPrefs.MASTER_PAUSED = true;
        assertTrue(MapsLiveUpdateControl.filterPromotedOngoing(true));
    }

    @Test
    public void rightNavButtonsApplyDpAndRespectToggle() {
        ZaxorMapsPrefs.ELEVATE_NAV_BUTTONS = true;
        ZaxorMapsPrefs.ELEVATE_NAV_DP = 180;
        assertTrue(MapsRightNavButtons.shouldElevate(false));
        assertEquals(180, MapsRightNavButtons.applyElevationDp(64));
        assertEquals(220, MapsRightNavButtons.applyElevationDp(220));

        ZaxorMapsPrefs.ELEVATE_NAV_BUTTONS = false;
        assertFalse(MapsRightNavButtons.shouldElevate(false));
        assertEquals(64, MapsRightNavButtons.applyElevationDp(64));

        ZaxorMapsPrefs.ELEVATE_NAV_BUTTONS = true;
        ZaxorMapsPrefs.MASTER_PAUSED = true;
        assertFalse(MapsRightNavButtons.shouldElevate(false));
        assertEquals(64, MapsRightNavButtons.applyElevationDp(64));
    }

    @Test
    public void carModesRespectIndividualTogglesAndMasterPause() {
        Object drive = "DRIVE";
        Object twoWheeler = "TWO_WHEELER";

        ZaxorMapsPrefs.AA_ANY_MODE = true;
        assertTrue(MapsCarModes.allowAnyTravelMode());
        assertFalse(MapsCarModes.filterMismatchGuard(true));
        assertSame(twoWheeler, MapsCarModes.resolveSessionSupportedMode(drive, twoWheeler));

        ZaxorMapsPrefs.AA_ALWAYS_TWO_WHEELER = true;
        assertSame(twoWheeler, MapsCarModes.overrideSupportedMode(drive, twoWheeler));

        ZaxorMapsPrefs.AA_ALWAYS_TWO_WHEELER = false;
        assertSame(drive, MapsCarModes.overrideSupportedMode(drive, twoWheeler));

        ZaxorMapsPrefs.AA_SKIP_PRIVATE_CAR = true;
        assertTrue(MapsCarModes.shouldSkipPrivateCarConnection());

        ZaxorMapsPrefs.MASTER_PAUSED = true;
        assertFalse(MapsCarModes.allowAnyTravelMode());
        assertTrue(MapsCarModes.filterMismatchGuard(true));
        assertFalse(MapsCarModes.filterMismatchGuard(false));
        assertSame(drive, MapsCarModes.resolveSessionSupportedMode(drive, twoWheeler));
        assertFalse(MapsCarModes.shouldSkipPrivateCarConnection());
    }

    @Test
    public void clampDpAndHookCountersWorkReliably() {
        assertEquals(0, ZaxorMapsPrefs.clampDp(-50));
        assertEquals(165, ZaxorMapsPrefs.clampDp(165));
        assertEquals(400, ZaxorMapsPrefs.clampDp(999));

        ZaxorMapsPrefs.recordHit("unit.test.counter");
        ZaxorMapsPrefs.recordHit("unit.test.counter");
        Map<String, Integer> hits = ZaxorMapsPrefs.snapshotHits();
        assertTrue(hits.get("unit.test.counter") >= 2);
    }

    @Test
    public void shortLinkExpanderStrictlyValidatesHostsAndTargets() {
        assertTrue(MapsShortLinkExpander.isShortLinkUrl("https://maps.app.goo.gl/AbCd12345"));
        assertFalse(MapsShortLinkExpander.isShortLinkUrl("http://maps.app.goo.gl/AbCd12345"));
        assertFalse(MapsShortLinkExpander.isShortLinkUrl("https://maps.app.goo.gl/"));
        assertFalse(MapsShortLinkExpander.isShortLinkUrl("https://evil.example/maps.app.goo.gl/abc"));
        assertFalse(MapsShortLinkExpander.isShortLinkUrl("https://user@maps.app.goo.gl/abc"));
        assertFalse(MapsShortLinkExpander.isShortLinkUrl("https://maps.app.goo.gl:8443/abc"));

        assertTrue(MapsShortLinkExpander.isMapsTargetUrl("https://www.google.com/maps/place/Hanoi"));
        assertTrue(MapsShortLinkExpander.isMapsTargetUrl("https://google.co.jp/maps?q=Tokyo"));
        assertTrue(MapsShortLinkExpander.isMapsTargetUrl("https://maps.google.com/?q=21.0285,105.8542"));
        assertFalse(MapsShortLinkExpander.isMapsTargetUrl("http://www.google.com/maps/place/Hanoi"));
        assertFalse(MapsShortLinkExpander.isMapsTargetUrl("https://www.google.com/search?q=phishing"));
        assertFalse(MapsShortLinkExpander.isMapsTargetUrl("https://evil.example/maps/place/Hanoi"));
        assertFalse(MapsShortLinkExpander.isMapsTargetUrl("https://user:pass@www.google.com/maps/place/Hanoi"));

        Map<String, MapsShortLinkExpander.InFlight> inflight = new HashMap<>();
        MapsShortLinkExpander.InFlight first = MapsShortLinkExpander.startExpanding(inflight, "https://maps.app.goo.gl/x", 1000L);
        assertNotNull(first);
        assertNull(MapsShortLinkExpander.startExpanding(inflight, "https://maps.app.goo.gl/x", 2000L));
        MapsShortLinkExpander.finishExpanding(inflight, "https://maps.app.goo.gl/x", first);
        assertNotNull(MapsShortLinkExpander.startExpanding(inflight, "https://maps.app.goo.gl/x", 3000L));
    }

    @Test
    public void audioRoutingTtsBydImuAndEvBatteryIconBehaveSafely() {
        // Audio routing
        assertEquals(MapsAudioRouting.STREAM_BYD_NAVI,
                MapsAudioRouting.resolveTargetStream(MapsAudioRouting.CHANNEL_AUTO_BYD, true, true));
        assertEquals(-1, MapsAudioRouting.resolveTargetStream(MapsAudioRouting.CHANNEL_AUTO_BYD, false, true));
        assertEquals(-1, MapsAudioRouting.resolveTargetStream(MapsAudioRouting.CHANNEL_AUTO_BYD, true, false));
        assertEquals(android.media.AudioManager.STREAM_ALARM,
                MapsAudioRouting.resolveTargetStream(MapsAudioRouting.CHANNEL_ALARM, false, false));
        assertEquals(-1, MapsAudioRouting.resolveTargetStream(MapsAudioRouting.CHANNEL_STOCK, true, true));
        assertEquals(0, MapsAudioRouting.clampChannel(-5));
        assertEquals(0, MapsAudioRouting.clampChannel(99));
        assertTrue(MapsAudioRouting.isBydString("BYD Auto"));
        assertFalse(MapsAudioRouting.isBydString("Xiaomi"));

        // TTS enhancement respects Master Pause
        ZaxorMapsPrefs.TTS_ENHANCEMENT = true;
        ZaxorMapsPrefs.MASTER_PAUSED = false;
        assertTrue(MapsTtsEnhancement.preferSynthesized());
        ZaxorMapsPrefs.MASTER_PAUSED = true;
        assertFalse(MapsTtsEnhancement.preferSynthesized());
        ZaxorMapsPrefs.MASTER_PAUSED = false;

        // BYD IMU quarter-turn compensation & classification
        float[] chip = {2.0f, 5.0f};
        float[] bydApp = {5.0f, -2.0f};
        assertEquals(MapsBydMotionSensors.TURN_BYD, MapsBydMotionSensors.classifyTurn(bydApp, chip));
        assertEquals(MapsBydMotionSensors.TURN_NONE, MapsBydMotionSensors.classifyTurn(chip, chip));
        MapsBydMotionSensors.undoBydQuarterTurn(bydApp);
        assertEquals(2.0f, bydApp[0], 1e-5f);
        assertEquals(5.0f, bydApp[1], 1e-5f);

        // EV battery icon parser & color thresholds
        assertEquals(72, MapsEvBatteryIcon.parsePercentLevel("72%"));
        assertEquals(-5, MapsEvBatteryIcon.parsePercentLevel("-5%"));
        assertEquals(Integer.MIN_VALUE, MapsEvBatteryIcon.parsePercentLevel("Arrive with 79%"));
        assertTrue(MapsEvBatteryIcon.isMapsUnknown("-2,147,483,648%"));
        assertFalse(MapsEvBatteryIcon.isMapsUnknown("66%"));
        assertEquals(0xFF1E8E3E, MapsEvBatteryIcon.colorForLevel(50));
        assertEquals(0xFFE37400, MapsEvBatteryIcon.colorForLevel(30));
        assertEquals(0xFFD93025, MapsEvBatteryIcon.colorForLevel(10));
    }
}
