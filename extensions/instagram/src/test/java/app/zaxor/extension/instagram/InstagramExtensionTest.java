package app.zaxor.extension.instagram;

import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.*;

public class InstagramExtensionTest {

    @Before
    public void setUp() {
        InstagramSettings.resetForTests();
        InstagramLogger.resetForTest();
        InstagramSignature.setOwnSha256HashesForTest(Collections.<String>emptySet());
        for (InstagramPatchFeature f : InstagramPatchFeature.values()) {
            InstagramSettings.markApplied(f.id);
        }
    }

    @Test
    public void i18nFoldHandlesVietnameseDiacriticsAndDBar() {
        assertEquals("chan quang cao", InstagramI18n.fold("Chặn quảng cáo"));
        assertEquals("thuoc phim an danh", InstagramI18n.fold("Thước phim ẩn danh"));
        assertEquals("dat lai mac dinh", InstagramI18n.fold("Đặt lại mặc định"));
        assertTrue(InstagramI18n.containsFolded("Đổi tên miền liên kết chia sẻ", "doi ten mien"));
    }

    @Test
    public void localizationPurityZeroLeaksAcrossAll79Features() {
        assertEquals(79, InstagramPatchFeature.values().length);
        Set<String> ids = new HashSet<>();
        Set<String> prefKeys = new HashSet<>();
        for (InstagramPatchFeature f : InstagramPatchFeature.values()) {
            assertTrue("Duplicate id: " + f.id, ids.add(f.id));
            if (f.prefKey != null) {
                assertTrue("Duplicate prefKey: " + f.prefKey, prefKeys.add(f.prefKey));
            }
            assertNotNull(f.titleVi);
            assertNotNull(f.titleEn);
            assertNotNull(f.descVi);
            assertNotNull(f.descEn);
            assertFalse("Blank VI title: " + f.id, f.titleVi.trim().isEmpty());
            assertFalse("Blank EN title: " + f.id, f.titleEn.trim().isEmpty());
            assertNotEquals("VI/EN identical: " + f.id, f.titleVi, f.titleEn);
            assertEquals("VN diacritic leaked into EN title: " + f.titleEn,
                    f.titleEn.toLowerCase(Locale.US), InstagramI18n.fold(f.titleEn));
            assertEquals("VN diacritic leaked into EN desc: " + f.descEn,
                    f.descEn.toLowerCase(Locale.US), InstagramI18n.fold(f.descEn));
        }
    }

    @Test
    public void masterPauseCrashGuardAndLockProtectionWork() {
        assertTrue(InstagramSettings.isActive(InstagramPatchFeature.HIDE_FEED_ADS));
        assertTrue(InstagramSettings.setMasterPaused(true));
        assertFalse(InstagramSettings.isActive(InstagramPatchFeature.HIDE_FEED_ADS));
        assertTrue("Build-time restore_trust stays active while paused",
                InstagramSettings.isActive(InstagramPatchFeature.RESTORE_TRUST));
        assertTrue(InstagramSettings.setMasterPaused(false));
        assertTrue(InstagramSettings.isActive(InstagramPatchFeature.HIDE_FEED_ADS));

        // CrashGuard Safe Mode pauses all optional toggleable hooks
        InstagramLogger.setSafeModeForTest(true);
        assertTrue(InstagramSettings.isMasterPaused());
        assertFalse(InstagramSettings.isActive(InstagramPatchFeature.HIDE_FEED_ADS));
        InstagramLogger.clearSafeMode();
        assertTrue(InstagramSettings.isActive(InstagramPatchFeature.HIDE_FEED_ADS));
    }

    @Test
    public void pbkdf2PinAppLockVerificationLockoutAndMasterPauseGuardWork() {
        assertFalse(InstagramSettings.setPin("12")); // too short
        assertTrue(InstagramSettings.setPin("258099"));
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.APP_BIOMETRIC_LOCK, true);
        assertTrue(InstagramSettings.isAppLockEnforced());
        assertTrue(InstagramSettings.isCurrentlyUnlocked());

        // Master Pause must be refused while App Lock is enforced
        assertFalse(InstagramSettings.setMasterPaused(true));

        InstagramSettings.lockNow();
        assertFalse(InstagramSettings.isCurrentlyUnlocked());

        // 5 consecutive wrong PINs trigger exponential backoff lockout
        for (int i = 0; i < 5; i++) {
            assertFalse(InstagramSettings.verifyPin("000000"));
        }
        assertTrue("5 failures must activate lockout timer", InstagramSettings.getPinLockoutRemainingSeconds() > 0L);
        assertFalse("Even correct PIN is rejected during active lockout", InstagramSettings.verifyPin("258099"));

        // Fresh PIN setup resets lockout & verifies cleanly
        assertTrue(InstagramSettings.setPin("135790"));
        InstagramSettings.lockNow();
        assertTrue(InstagramSettings.verifyPin("135790"));
        assertTrue(InstagramSettings.isCurrentlyUnlocked());
    }

    @Test
    public void bidirectionalFlagSecureConflictGuardWorks() {
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.APP_BIOMETRIC_LOCK, true);
        InstagramSettings.setAppLockSecureShieldEnabled(true);
        assertTrue(InstagramSettings.isAppLockSecureShieldEnabled());
        assertFalse(InstagramSettings.isFeatureEnabled(InstagramPatchFeature.ALLOW_SCREENSHOTS));

        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.ALLOW_SCREENSHOTS, true);
        assertTrue(InstagramSettings.isFeatureEnabled(InstagramPatchFeature.ALLOW_SCREENSHOTS));
        assertFalse(InstagramSettings.isAppLockSecureShieldEnabled());
    }

    @Test
    public void jsonBackupRoundTripRedactsSecretsAndEnforcesStrictAllowlist() {
        InstagramSettings.setLanguage("vi");
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.GHOST_STORIES, true);
        InstagramSettings.setCustomShareDomain("ddinstagram.com");
        InstagramSettings.setProxyConfig("SOCKS5", "10.0.0.1", 1080);
        InstagramSettings.setPin("432199");

        String exported = InstagramSettings.exportJson();
        assertTrue(exported.contains("zaxor-instagram-settings"));
        assertFalse("Proxy host leaked!", exported.contains("10.0.0.1"));
        assertFalse("PIN salt/hash leaked!", exported.contains("ig_sensitive_"));
        assertFalse("Master pause must not be exported!", exported.contains(InstagramSettings.KEY_MASTER_PAUSE));

        InstagramSettings.clearPin();
        InstagramSettings.resetAllToDefaults();
        assertFalse(InstagramSettings.isFeatureEnabled(InstagramPatchFeature.GHOST_STORIES));
        assertTrue(InstagramSettings.importJson(exported));
        assertTrue(InstagramSettings.isFeatureEnabled(InstagramPatchFeature.GHOST_STORIES));
        assertEquals("ddinstagram.com", InstagramSettings.getCustomShareDomain());
        assertEquals("vi", InstagramSettings.getLanguage());

        // Reject malformed, wrong schema, invalid domain, oversized (>64KB) payloads
        assertFalse(InstagramSettings.importJson(null));
        assertFalse(InstagramSettings.importJson("{bad"));
        assertFalse(InstagramSettings.importJson("{\"schema\":\"wrong\",\"version\":1,\"settings\":{}}"));
        assertFalse(InstagramSettings.importJson("{\"schema\":\"zaxor-instagram-settings\",\"version\":99,\"settings\":{}}"));
        assertFalse(InstagramSettings.importJson("{\"schema\":\"zaxor-instagram-settings\",\"version\":1,\"settings\":{\"ig_share_domain_value\":\"javascript:alert(1)\"}}"));
        StringBuilder huge = new StringBuilder();
        for (int i = 0; i < 70_000; i++) huge.append('a');
        assertFalse(InstagramSettings.importJson(huge.toString()));
    }

    @Test
    public void linkSanitizerCustomDomainAndHardenedExternalUrlSecurity() {
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.SANITIZE_SHARE_LINKS, true);
        String raw = "Check https://www.instagram.com/reel/AbCd123/?igsh=TRACK1&utm_source=ig_web&img_index=2&fbclid=XYZ";
        String cleaned = InstagramPrivacyAndDmHelpers.cleanLinkText(raw);
        assertEquals("Check https://www.instagram.com/reel/AbCd123/?img_index=2", cleaned);

        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.CUSTOM_SHARING_DOMAIN, true);
        assertTrue(InstagramSettings.setCustomShareDomain("kkinstagram.com"));
        assertFalse(InstagramSettings.setCustomShareDomain("javascript:alert(1)"));
        String rewritten = InstagramPrivacyAndDmHelpers.cleanLinkText(raw);
        assertEquals("Check https://kkinstagram.com/reel/AbCd123/?img_index=2", rewritten);

        // External URL unwrapper blocks intent://, javascript:, control chars, and URL-confusion attacks!
        assertNull(InstagramPrivacyAndDmHelpers.unwrapAndValidateExternalUrl("intent://evil/#Intent;scheme=app;end"));
        assertNull(InstagramPrivacyAndDmHelpers.unwrapAndValidateExternalUrl("https://l.instagram.com/?u=javascript%3Aalert(1)"));
        assertNull(InstagramPrivacyAndDmHelpers.unwrapAndValidateExternalUrl("https://example.com/a\r\nb"));
        assertEquals("https://example.com/page",
                InstagramPrivacyAndDmHelpers.unwrapAndValidateExternalUrl(
                        "https://l.instagram.com/?u=https%3A%2F%2Fexample.com%2Fpage%3Ffbclid%3D12345&e=AT0"));
        // URL confusion PoC: non-Instagram host mentioning l.instagram.com in path & menu= param MUST NOT unwrap!
        String confusion = "https://trusted.example/docs/l.instagram.com?menu=https%3A%2F%2Fphish.example";
        assertEquals(confusion, InstagramPrivacyAndDmHelpers.unwrapAndValidateExternalUrl(confusion));
    }

    @Test
    public void networkFeedAndInPlaceFollowingHeaderWork() {
        assertEquals("zaxor_dropped_unit", InstagramNetworkAndFeedHelpers.replaceFeedItemType("ad4ad"));
        assertEquals("zaxor_dropped_unit", InstagramNetworkAndFeedHelpers.replaceFeedItemType("meta_ai_in_feed_unit"));
        assertEquals("zaxor_dropped_unit", InstagramNetworkAndFeedHelpers.replaceFeedItemType("stories_netego"));
        assertEquals("media_or_ad", InstagramNetworkAndFeedHelpers.replaceFeedItemType("media_or_ad"));

        Object dummyMedia = new Object();
        InstagramNetworkAndFeedHelpers.onMediaParseStart();
        InstagramNetworkAndFeedHelpers.onMediaField("injected");
        assertNull(InstagramNetworkAndFeedHelpers.onMediaParseEnd(dummyMedia));

        // Organic post with benign fields MUST NOT be dropped
        InstagramNetworkAndFeedHelpers.onMediaParseStart();
        InstagramNetworkAndFeedHelpers.onMediaField("caption");
        InstagramNetworkAndFeedHelpers.onMediaField("is_ai_generated");
        assertSame(dummyMedia, InstagramNetworkAndFeedHelpers.onMediaParseEnd(dummyMedia));

        assertTrue(InstagramNetworkAndFeedHelpers.shouldBlockUriPath("/api/v1/ads/inject/"));
        assertTrue(InstagramNetworkAndFeedHelpers.shouldBlockUriPath("/logging_client_events"));
        assertFalse(InstagramNetworkAndFeedHelpers.shouldBlockUriPath("/api/v1/direct_v2/inbox/"));

        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.LIMIT_FEED_TO_FOLLOWING, true);
        Map<String, String> headers = new HashMap<>();
        headers.put("pagination_source", "feed_recs");
        InstagramNetworkAndFeedHelpers.setFollowingHeader(headers);
        assertEquals("following", headers.get("pagination_source"));
    }

    @Test
    public void ownCertStrictSha256CdnAllowlistFilenameSanitizerAndJpegScrubberWork() {
        String validSha256Hex = "3a10c50c18ba937506c2875e9047be74f8fd8b86fae2ff9feaa50a81fcb4c014";
        String otherSha256Hex = "5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305";
        InstagramSignature.setOwnSha256HashesForTest(Collections.singleton(validSha256Hex));
        assertTrue(InstagramSignature.isOwnCertificate(validSha256Hex));
        assertFalse(InstagramSignature.isOwnCertificate(otherSha256Hex));
        assertTrue(InstagramSignature.areBothOwnCertificate(validSha256Hex, validSha256Hex));
        assertFalse(InstagramSignature.areBothOwnCertificate(validSha256Hex, otherSha256Hex));

        // Meta CDN allowlist prevents SSRF
        assertTrue(InstagramMediaAndCreationHelpers.isAllowedMetaCdnUrl("https://scontent.cdninstagram.com/v/t51.2885-15/abc.jpg"));
        assertTrue(InstagramMediaAndCreationHelpers.isAllowedMetaCdnUrl("https://video.fbcdn.net/v/video.mp4"));
        assertFalse(InstagramMediaAndCreationHelpers.isAllowedMetaCdnUrl("http://scontent.cdninstagram.com/cleartext.jpg"));
        assertFalse(InstagramMediaAndCreationHelpers.isAllowedMetaCdnUrl("https://attacker.tld/huge.mp4"));

        // Filename sanitizer blocks path traversal
        String sanitized = InstagramMediaAndCreationHelpers.sanitizeFileToken("../../etc/passwd");
        assertFalse(sanitized.contains("/"));
        assertFalse(sanitized.contains(".."));
        assertFalse(InstagramMediaAndCreationHelpers.sanitizeFileToken(".hidden").startsWith("."));

        // MobileConfig overrides
        assertTrue(InstagramSettings.setMobileConfigOverridesJson("{\"12345\":true,\"0xabc\":42,\"77\":3.5,\"99\":\"hello\"}"));
        assertTrue(InstagramMediaAndCreationHelpers.overrideBoolean(12345L, false));
        assertEquals(42L, InstagramMediaAndCreationHelpers.overrideLong(0xabcL, 1L));
        assertEquals(3.5, InstagramMediaAndCreationHelpers.overrideDouble(77L, 1.0), 0.0001);
        assertEquals("hello", InstagramMediaAndCreationHelpers.overrideString(99L, "orig"));

        // JPEG EXIF/COM scrubber handles ITU-T T.81 repeated 0xFF fill bytes
        byte[] jpegWithFillAndExif = new byte[]{
                (byte) 0xFF, (byte) 0xD8,
                (byte) 0xFF, (byte) 0xFF, (byte) 0xE1, 0x00, 0x06, 0x45, 0x78, 0x69, 0x66, // fill 0xFF + APP1
                (byte) 0xFF, (byte) 0xFE, 0x00, 0x04, 0x41, 0x42,                           // COM
                (byte) 0xFF, (byte) 0xDA, 0x01, 0x02, (byte) 0xFF, (byte) 0xD9
        };
        byte[] scrubbed = InstagramMediaAndCreationHelpers.scrubJpegExifGps(jpegWithFillAndExif);
        assertEquals(8, scrubbed.length);
        assertEquals((byte) 0xFF, scrubbed[0]);
        assertEquals((byte) 0xD8, scrubbed[1]);
        assertEquals((byte) 0xFF, scrubbed[2]);
        assertEquals((byte) 0xDA, scrubbed[3]);
    }

    @Test
    public void focusLockProtectsShieldsAndBlocksMasterPause() {
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.DISABLE_REELS_COMPLETELY, true);
        InstagramSettings.activateFocusLockHours(24);
        assertTrue(InstagramSettings.isFocusLockActive());
        assertFalse(InstagramSettings.setFeatureEnabled(InstagramPatchFeature.DISABLE_REELS_COMPLETELY, false));
        assertFalse("Master Pause must be refused during Focus Lock", InstagramSettings.setMasterPaused(true));
        assertFalse("Reset must be refused during Focus Lock", InstagramSettings.resetAllToDefaults());
        assertTrue(InstagramSettings.isFeatureEnabled(InstagramPatchFeature.DISABLE_REELS_COMPLETELY));
    }
}
