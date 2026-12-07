// extensions/facebook/src/test/java/app/zaxor/extension/facebook/FacebookExtensionLogicTest.java
// Java / JUnit 4 / Hardened unit tests for Facebook X0R registry, FeedFilter, LinkCleaner, Logger redaction, UID scope & PIN crypto

package app.zaxor.extension.facebook;

import android.content.pm.PackageInfo;
import android.view.WindowManager;

import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FacebookExtensionLogicTest {

    @Before
    public void setUp() {
        FacebookSettings.resetForTests();
        FacebookHooks.setRunningPackage("com.facebook.katana");
    }

    @Test
    public void testCanonical23ZeroStubFeatureRegistry() {
        FacebookPatchFeature[] all = FacebookPatchFeature.values();
        assertEquals(23, all.length);
        Set<String> ids = new HashSet<>();
        for (FacebookPatchFeature f : all) {
            assertTrue("Duplicate feature id: " + f.id, ids.add(f.id));
            assertFalse(f.titleVi.isEmpty());
            assertFalse(f.titleEn.isEmpty());
            assertFalse(f.descVi.isEmpty());
            assertFalse(f.descEn.isEmpty());
            assertEquals(f, FacebookPatchFeature.fromId(f.id));
        }
    }

    @Test
    public void testFeedFilterBlocksExactCategoriesAndAllowsOrganic() {
        FacebookSettings.markApplied(FacebookPatchFeature.HIDE_SPONSORED_POSTS.id);
        FacebookSettings.markApplied(FacebookPatchFeature.HIDE_SUGGESTED_POSTS.id);
        FacebookSettings.markApplied(FacebookPatchFeature.HIDE_FEED_REELS.id);

        assertTrue(FacebookHooks.hideFeedEdge("SPONSORED", null));
        assertTrue(FacebookHooks.hideFeedEdge("PROMOTION", null));
        assertTrue(FacebookHooks.hideFeedEdge("ENGAGEMENT_QP", null));
        assertTrue(FacebookHooks.hideFeedEdge("FB_SHORTS", null));
        assertFalse("Unrelated enum containing AD_ substring must not match", FacebookHooks.hideFeedEdge("THREAD_POST", null));
        assertFalse(FacebookHooks.hideFeedEdge("ORGANIC", "Normal friend photo post"));
    }

    @Test
    public void testSharedPermissionRenaming() {
        assertEquals(
                "app.zaxor.facebook.permission.prod.FB_APP_COMMUNICATION",
                FacebookHooks.renameSharedPermission("com.facebook.permission.prod.FB_APP_COMMUNICATION")
        );
        assertEquals(
                "app.zaxor.facebook.receiver.permission.ACCESS",
                FacebookHooks.renameSharedPermission("com.facebook.receiver.permission.ACCESS")
        );
        assertEquals(
                "android.permission.INTERNET",
                FacebookHooks.renameSharedPermission("android.permission.INTERNET")
        );
    }

    @Test
    public void testLinkSanitizerPreservesNullAndStripsTrackers() {
        assertNull(FacebookHooks.sanitizeSharedUrl(null));
        assertEquals("", FacebookHooks.sanitizeSharedUrl(""));

        String share = "https://www.facebook.com/share/p/12345/?mibextid=wwXIfr&sfnsn=mo&utm_source=fb&keep=1";
        assertEquals("https://www.facebook.com/share/p/12345/?keep=1", FacebookHooks.sanitizeUrlAlways(share));
    }

    @Test
    public void testLoggerRedactsAllMetaTokensJsonSecretsAndAuthHeadersSeparately() {
        String eaa = FacebookLogger.redact("tok=EAAGm0PX4ZCpsBA1234567890abcdef");
        assertFalse(eaa.contains("EAAGm0PX4"));
        assertTrue(eaa.contains("[REDACTED]"));

        String jsonSec = FacebookLogger.redact("{\"access_token\": \"top_secret_xyz\", \"fb_dtsg\": \"AQH123\"}");
        assertFalse(jsonSec.contains("top_secret_xyz"));
        assertFalse(jsonSec.contains("AQH123"));

        String basic = FacebookLogger.redact("Authorization: Basic dXNlcjpwYXNz");
        assertFalse(basic.contains("dXNlcjpwYXNz"));

        String urlCred = FacebookLogger.redact("https://alice:hunter2@example.com/path");
        assertFalse(urlCred.contains("hunter2"));

        String cookie = FacebookLogger.redact("Cookie: c_user=100012345; xs=99%3Asecret");
        assertFalse(cookie.contains("100012345"));
    }

    @Test
    public void testPinPbkdf2RoundTripAndStrictBounds() {
        String hash = FacebookAppLock.hashPin("482910");
        assertNotNull(hash);
        assertTrue(hash.startsWith("pbkdf2_v1$100000$"));
        assertTrue(FacebookAppLock.verifyStoredHash(hash, "482910"));
        assertFalse(FacebookAppLock.verifyStoredHash(hash, "000000"));
        assertFalse(FacebookAppLock.verifyStoredHash("pbkdf2_v1$100000$AA==$AA==", "482910"));
    }

    @Test
    public void testAllowScreenshotsYieldsToRecentsShield() {
        FacebookSettings.markApplied(FacebookPatchFeature.ALLOW_SCREENSHOTS.id);
        FacebookSettings.setBuildDefault("feat_" + FacebookPatchFeature.ALLOW_SCREENSHOTS.id, "true");
        int stripped = FacebookHooks.filterSecureFlags(WindowManager.LayoutParams.FLAG_SECURE | 0x4);
        assertEquals(0x4, stripped);

        // Once AppLock (with Recents Shield default true) is active, FLAG_SECURE MUST be preserved!
        FacebookSettings.markApplied(FacebookPatchFeature.BIOMETRIC_APP_LOCK.id);
        FacebookSettings.setBuildDefault("feat_" + FacebookPatchFeature.BIOMETRIC_APP_LOCK.id, "true");
        int preserved = FacebookHooks.filterSecureFlags(WindowManager.LayoutParams.FLAG_SECURE | 0x4);
        assertEquals(WindowManager.LayoutParams.FLAG_SECURE | 0x4, preserved);
    }

    @Test
    public void testCloneAuthorityRemapAndStrictOwnPackageScope() {
        FacebookSettings.setBuildDefault(FacebookSettings.BUILD_KEY_CLONE_PACKAGE, "com.facebook.katana.x0r");
        FacebookHooks.setRunningPackage("com.facebook.katana.x0r");
        assertEquals(
                "content://com.facebook.katana.x0r.ClientMessagePushDedupInfoProvider/mutestatus",
                FacebookHooks.remapOwnAuthority("content://com.facebook.katana.ClientMessagePushDedupInfoProvider/mutestatus")
        );

        // When running as clone, foreign com.facebook.katana MUST NOT be treated as own package!
        PackageInfo foreign = new PackageInfo();
        foreign.packageName = "com.facebook.katana";
        assertFalse(FacebookHooks.isOwnPackage(foreign));

        PackageInfo own = new PackageInfo();
        own.packageName = "com.facebook.katana.x0r";
        assertTrue(FacebookHooks.isOwnPackage(own));

        assertTrue(FacebookHooks.isTranslatedArmOnX86(new String[]{"x86_64", "x86", "arm64-v8a"}));
        assertFalse(FacebookHooks.isTranslatedArmOnX86(new String[]{"arm64-v8a", "armeabi-v7a"}));
    }
}
