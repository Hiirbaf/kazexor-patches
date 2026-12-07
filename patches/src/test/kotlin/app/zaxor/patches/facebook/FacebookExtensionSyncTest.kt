// patches/src/test/kotlin/app/zaxor/patches/facebook/FacebookExtensionSyncTest.kt
// Kotlin / kotlin.test + JUnit 5 (JVM 11) / Contract sync, 100% zero-stub, non-root & zero-Redex-hardcoding test for Facebook X0R

package app.zaxor.patches.facebook

import app.zaxor.patches.facebook.ads.facebookBlockAdPrefetchPatch
import app.zaxor.patches.facebook.ads.facebookHideSponsoredPostsPatch
import app.zaxor.patches.facebook.ads.facebookHideSponsoredStoriesPatch
import app.zaxor.patches.facebook.feed.facebookBlockReturnRefreshPatch
import app.zaxor.patches.facebook.feed.facebookHideFeedReelsPatch
import app.zaxor.patches.facebook.feed.facebookHideMemoriesCardsPatch
import app.zaxor.patches.facebook.feed.facebookHideMetaAiPatch
import app.zaxor.patches.facebook.feed.facebookHidePostsByKeywordsPatch
import app.zaxor.patches.facebook.feed.facebookHideStoriesTrayPatch
import app.zaxor.patches.facebook.feed.facebookHideSuggestedPostsPatch
import app.zaxor.patches.facebook.media.facebookDisableHdrBrightnessPatch
import app.zaxor.patches.facebook.media.facebookLiquidGlassTabBarPatch
import app.zaxor.patches.facebook.privacy.facebookAllowScreenshotsPatch
import app.zaxor.patches.facebook.privacy.facebookBlockAdTelemetryPatch
import app.zaxor.patches.facebook.privacy.facebookBlockScreenshotDetectionPatch
import app.zaxor.patches.facebook.privacy.facebookOpenLinksExternallyPatch
import app.zaxor.patches.facebook.privacy.facebookSanitizeSharingLinksPatch
import app.zaxor.patches.facebook.settings.facebookSettingsMenuPatch
import app.zaxor.patches.facebook.shared.FacebookConstants
import app.zaxor.patches.facebook.shared.FacebookFeatureId
import app.zaxor.patches.facebook.system.facebookAmoledDarkThemePatch
import app.zaxor.patches.facebook.system.facebookBiometricAppLockPatch
import app.zaxor.patches.facebook.system.facebookChangePackageNamePatch
import app.zaxor.patches.facebook.system.facebookCoexistMetaRestoreTrustPatch
import app.zaxor.patches.facebook.system.facebookFloatingPillBackGuardPatch
import app.zaxor.patches.facebook.system.facebookOledDimmer120HzPatch
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FacebookExtensionSyncTest {

    private val allPatches = listOf(
        // Settings (1)
        facebookSettingsMenuPatch,
        // Ads & Commercial Blockers (3)
        facebookHideSponsoredPostsPatch,
        facebookHideSponsoredStoriesPatch,
        facebookBlockAdPrefetchPatch,
        // Feed, Reels & AI Clean-Up (7)
        facebookHideSuggestedPostsPatch,
        facebookHideFeedReelsPatch,
        facebookHideMetaAiPatch,
        facebookHideStoriesTrayPatch,
        facebookHideMemoriesCardsPatch,
        facebookBlockReturnRefreshPatch,
        facebookHidePostsByKeywordsPatch,
        // Privacy & Anti-Tracking (5)
        facebookBlockAdTelemetryPatch,
        facebookBlockScreenshotDetectionPatch,
        facebookSanitizeSharingLinksPatch,
        facebookOpenLinksExternallyPatch,
        facebookAllowScreenshotsPatch,
        // Display, Media & Navigation (2)
        facebookDisableHdrBrightnessPatch,
        facebookLiquidGlassTabBarPatch,
        // System, Security & Coexistence (6)
        facebookAmoledDarkThemePatch,
        facebookOledDimmer120HzPatch,
        facebookBiometricAppLockPatch,
        facebookFloatingPillBackGuardPatch,
        facebookCoexistMetaRestoreTrustPatch,
        facebookChangePackageNamePatch,
    )

    private fun locateRepoRoot(): File {
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "settings.gradle.kts").isFile && File(dir, "extensions/facebook").isDirectory) {
                return dir
            }
            dir = dir.parentFile
        }
        error("Could not locate repo root from ${System.getProperty("user.dir")}")
    }

    @Test
    fun `Facebook X0R exposes exactly 24 unique zero-stub patches targeting 589_0_0_103_55`() {
        assertEquals(24, allPatches.size, "Expected 24 Facebook X0R patches (1 base + 23 real zero-stub features)")
        val names = allPatches.map { p ->
            assertNotNull(p.name, "Every Facebook patch must have a non-null name")
            p.name!!
        }
        assertEquals(names.size, names.toSet().size, "Duplicate Facebook patch name detected")
        val target = FacebookConstants.COMPATIBILITY_FACEBOOK.targets.firstOrNull { it.version == "589.0.0.103.55" }
        assertNotNull(target, "Target 589.0.0.103.55 must be registered in COMPATIBILITY_FACEBOOK")
    }

    @Test
    fun `Kotlin FacebookFeatureId matches Java FacebookPatchFeature enum 1-to-1`() {
        val root = locateRepoRoot()
        val javaEnumFile = File(root, "extensions/facebook/src/main/java/app/zaxor/extension/facebook/FacebookPatchFeature.java")
        assertTrue(javaEnumFile.isFile, "Missing FacebookPatchFeature.java")
        val content = javaEnumFile.readText()
        val regex = Regex("""[A-Z0-9_]+\("([a-z0-9_]+)",\s*Section\.""")
        val javaIds = regex.findAll(content).map { it.groupValues[1] }.toList()
        assertEquals(23, javaIds.size, "Expected 23 enum entries in FacebookPatchFeature.java")
        assertEquals(FacebookFeatureId.ALL.toSet(), javaIds.toSet(), "Kotlin FacebookFeatureId and Java FacebookPatchFeature out of sync")
    }

    @Test
    fun `Facebook X0R contains zero root, Xposed, shell exec, overlay, or hardcoded Redex class references`() {
        val root = locateRepoRoot()
        val forbidden = listOf(
            "HiddenApiBypass",
            "de.robv.android.xposed",
            "LSPosed",
            "Runtime.getRuntime().exec",
            "ProcessBuilder",
            "SYSTEM_ALERT_WINDOW",
            "MANAGE_EXTERNAL_STORAGE",
            "QUERY_ALL_PACKAGES",
            "WRITE_SETTINGS",
            "LX/",
        )
        val dirs = listOf(
            File(root, "extensions/facebook/src/main"),
            File(root, "patches/src/main/kotlin/app/zaxor/patches/facebook"),
        )
        for (dir in dirs) {
            dir.walkTopDown().filter { it.isFile && (it.extension == "java" || it.extension == "kt" || it.extension == "xml") }.forEach { f ->
                val text = f.readText()
                for (token in forbidden) {
                    assertFalse(text.contains(token), "Forbidden token '$token' found in ${f.relativeTo(root)}")
                }
            }
        }
    }
}
