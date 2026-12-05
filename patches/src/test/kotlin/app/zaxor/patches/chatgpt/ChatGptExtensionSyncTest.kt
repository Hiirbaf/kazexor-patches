// patches/src/test/kotlin/app/zaxor/patches/chatgpt/ChatGptExtensionSyncTest.kt
// Kotlin / kotlin.test + JUnit 5 (JVM 11) / Contract sync & font-engine tests for ChatGPT patch suite

package app.zaxor.patches.chatgpt

import app.zaxor.patches.chatgpt.appearance.amoledDarkThemePatch
import app.zaxor.patches.chatgpt.appearance.confirmExitPatch
import app.zaxor.patches.chatgpt.appearance.customFontChatGptPatch
import app.zaxor.patches.chatgpt.appearance.customMonospaceFontChatGptPatch
import app.zaxor.patches.chatgpt.appearance.disableHapticsPatch
import app.zaxor.patches.chatgpt.appearance.fontScalePatch
import app.zaxor.patches.chatgpt.appearance.highRefreshRatePatch
import app.zaxor.patches.chatgpt.appearance.immersiveFullscreenPatch
import app.zaxor.patches.chatgpt.appearance.keepScreenAwakePatch
import app.zaxor.patches.chatgpt.appearance.orientationControlPatch
import app.zaxor.patches.chatgpt.chats.cleanTrackingUrlsPatch
import app.zaxor.patches.chatgpt.chats.developerSettingsPatch
import app.zaxor.patches.chatgpt.chats.exportChatsPatch
import app.zaxor.patches.chatgpt.chats.externalBrowserPatch
import app.zaxor.patches.chatgpt.chats.plainTextCopyPatch
import app.zaxor.patches.chatgpt.chats.promptLibraryPatch
import app.zaxor.patches.chatgpt.chats.voiceMediaSpeakerPatch
import app.zaxor.patches.chatgpt.declutter.blockUpdatesReviewsPatch
import app.zaxor.patches.chatgpt.declutter.hideAdsPatch
import app.zaxor.patches.chatgpt.declutter.hideDisclaimersPatch
import app.zaxor.patches.chatgpt.declutter.hideFollowUpsPatch
import app.zaxor.patches.chatgpt.declutter.hideSidebarClutterPatch
import app.zaxor.patches.chatgpt.declutter.hideStarterPromptsPatch
import app.zaxor.patches.chatgpt.declutter.hideUiClutterPatch
import app.zaxor.patches.chatgpt.declutter.hideUpgradePromptsPatch
import app.zaxor.patches.chatgpt.privacy.biometricLockPatch
import app.zaxor.patches.chatgpt.privacy.bypassSslPinningPatch
import app.zaxor.patches.chatgpt.privacy.removeLocationContactsPhonePatch
import app.zaxor.patches.chatgpt.privacy.removeMicCameraPatch
import app.zaxor.patches.chatgpt.privacy.removeTelemetryPatch
import app.zaxor.patches.chatgpt.privacy.screenCaptureControlPatch
import app.zaxor.patches.chatgpt.privacy.temporaryByDefaultPatch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.detectFontAxes
import app.zaxor.patches.chatgpt.shared.normalizeFontFeatureSettings
import app.zaxor.patches.chatgpt.system.cloneChatGptPackagePatch
import app.zaxor.patches.chatgpt.system.customChatGptAppNamePatch
import app.zaxor.patches.chatgpt.system.gmsCoreSupportPatch
import app.zaxor.patches.chatgpt.system.lowerMinSdkPatch
import app.zaxor.patches.chatgpt.system.spoofAppSignaturePatch
import app.zaxor.patches.chatgpt.system.spoofInstallSourcePatch
import app.zaxor.patches.chatgpt.system.spoofRegionPatch
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChatGptExtensionSyncTest {

    private val allPatches = listOf(
        chatGptSettingsMenuPatch,
        hideAdsPatch,
        hideUpgradePromptsPatch,
        hideFollowUpsPatch,
        hideStarterPromptsPatch,
        hideSidebarClutterPatch,
        hideDisclaimersPatch,
        hideUiClutterPatch,
        blockUpdatesReviewsPatch,
        exportChatsPatch,
        plainTextCopyPatch,
        externalBrowserPatch,
        cleanTrackingUrlsPatch,
        promptLibraryPatch,
        voiceMediaSpeakerPatch,
        developerSettingsPatch,
        removeTelemetryPatch,
        temporaryByDefaultPatch,
        screenCaptureControlPatch,
        biometricLockPatch,
        removeLocationContactsPhonePatch,
        removeMicCameraPatch,
        bypassSslPinningPatch,
        customFontChatGptPatch,
        customMonospaceFontChatGptPatch,
        amoledDarkThemePatch,
        fontScalePatch,
        disableHapticsPatch,
        keepScreenAwakePatch,
        confirmExitPatch,
        orientationControlPatch,
        highRefreshRatePatch,
        immersiveFullscreenPatch,
        gmsCoreSupportPatch,
        spoofAppSignaturePatch,
        spoofInstallSourcePatch,
        spoofRegionPatch,
        lowerMinSdkPatch,
        cloneChatGptPackagePatch,
        customChatGptAppNamePatch,
    )

    private val optInPatches = setOf(
        removeLocationContactsPhonePatch,
        removeMicCameraPatch,
        bypassSslPinningPatch,
        customFontChatGptPatch,
        customMonospaceFontChatGptPatch,
        amoledDarkThemePatch,
        gmsCoreSupportPatch,
        spoofAppSignaturePatch,
        spoofInstallSourcePatch,
        lowerMinSdkPatch,
        cloneChatGptPackagePatch,
        customChatGptAppNamePatch,
    )

    @Test
    fun `every ChatGPT patch has valid metadata, category, defaults, and compatibility`() {
        val allowedCategories = setOf(
            ChatGptConstants.CATEGORY_SETTINGS,
            ChatGptConstants.CATEGORY_DECLUTTER,
            ChatGptConstants.CATEGORY_CHATS,
            ChatGptConstants.CATEGORY_PRIVACY,
            ChatGptConstants.CATEGORY_APPEARANCE,
        )
        assertEquals(40, allPatches.size)
        val names = allPatches.mapNotNull { it.name }
        assertEquals(40, names.toSet().size, "All ChatGPT patch names must be unique.")

        for (patch in allPatches) {
            assertFalse(patch.name.isNullOrBlank(), "Patch name must not be blank.")
            assertFalse(patch.description.isNullOrBlank(), "Patch ${patch.name} missing description.")
            assertTrue(
                patch.category in allowedCategories,
                "Patch ${patch.name} has unexpected category: ${patch.category}",
            )
            if (patch in optInPatches) {
                assertFalse(patch.default, "Opt-in patch ${patch.name} must default to OFF.")
            } else {
                assertTrue(patch.default, "Core patch ${patch.name} must default to ON.")
            }
            val compat = patch.compatibility?.singleOrNull()
            assertNotNull(compat, "Patch ${patch.name} must declare ChatGPT compatibility.")
            assertEquals(ChatGptConstants.PACKAGE_NAME, compat.packageName)
            assertTrue(
                compat.signatures?.contains(ChatGptConstants.OPENAI_SIGNATURE_SHA256) == true,
                "Patch ${patch.name} must include verified OpenAI SHA-256 signature.",
            )
        }
    }

    @Test
    fun `Kotlin ChatGptFeatureId and patches stay 1-to-1 with Java ChatGptPatchFeature`() {
        val repoRoot = checkNotNull(locateRepoRoot()) {
            "Could not locate repository root from user.dir=${System.getProperty("user.dir")}"
        }
        val patchesRoot = File(repoRoot, "patches/src/main/kotlin/app/zaxor/patches/chatgpt")
        val extRoot = File(repoRoot, "extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt")

        val featureJava = File(extRoot, "ChatGptPatchFeature.java").readText()
        val settingsJava = File(extRoot, "ChatGptSettings.java").readText()
        val runtimeJava = File(extRoot, "ChatGptRuntime.java").readText()
        val exporterJava = File(extRoot, "ChatGptExporter.java").readText()
        val fontJava = File(extRoot, "ChatGptCustomFont.java").readText()
        val namesJava = File(extRoot, "ChatGptNames.java").readText()
        val safeVibJava = File(extRoot, "ChatGptSafeVibrator.java").readText()
        val regionJava = File(extRoot, "ChatGptRegionSpoof.java").readText()
        val microgJava = File(extRoot, "ChatGptMicroG.java").readText()
        val statsigJava = File(extRoot, "ChatGptStatsig.java").readText()

        val patchSources = patchesRoot.walkTopDown()
            .filter {
                it.isFile &&
                    it.extension == "kt" &&
                    !it.relativeTo(patchesRoot).path.startsWith("shared${File.separator}")
            }
            .map { it.name to it.readText() }
            .toList()
        assertEquals(40, patchSources.size, "Expected 40 Kotlin ChatGPT patch files.")

        val enumEntryRegex = Regex(
            """[A-Z0-9_]+\(\s*"([^"]+)",\s*(?:"([^"]+)"|null),\s*(true|false),\s*Section\.""",
            RegexOption.DOT_MATCHES_ALL,
        )
        val javaFeatureIds = enumEntryRegex.findAll(featureJava).map { it.groupValues[1] }.toSet()
        assertEquals(39, javaFeatureIds.size, "Expected 39 enum entries in ChatGptPatchFeature.java.")

        val kotlinFeatureIds = setOf(
            ChatGptFeatureId.HIDE_ADS,
            ChatGptFeatureId.HIDE_UPGRADE_PROMPTS,
            ChatGptFeatureId.HIDE_FOLLOW_UPS,
            ChatGptFeatureId.HIDE_STARTER_PROMPTS,
            ChatGptFeatureId.HIDE_SIDEBAR_CLUTTER,
            ChatGptFeatureId.HIDE_DISCLAIMERS,
            ChatGptFeatureId.HIDE_UI_CLUTTER,
            ChatGptFeatureId.BLOCK_UPDATES_REVIEWS,
            ChatGptFeatureId.EXPORT_CHATS,
            ChatGptFeatureId.PLAIN_TEXT_COPY,
            ChatGptFeatureId.EXTERNAL_BROWSER,
            ChatGptFeatureId.CLEAN_TRACKING_URLS,
            ChatGptFeatureId.PROMPT_LIBRARY,
            ChatGptFeatureId.VOICE_MEDIA_SPEAKER,
            ChatGptFeatureId.DEVELOPER_SETTINGS,
            ChatGptFeatureId.REMOVE_TELEMETRY,
            ChatGptFeatureId.TEMPORARY_BY_DEFAULT,
            ChatGptFeatureId.SCREEN_CAPTURE_CONTROL,
            ChatGptFeatureId.BIOMETRIC_APP_LOCK,
            ChatGptFeatureId.REMOVE_LOCATION_CONTACTS_PHONE,
            ChatGptFeatureId.REMOVE_MIC_CAMERA,
            ChatGptFeatureId.BYPASS_SSL_PINNING,
            ChatGptFeatureId.CUSTOM_FONT,
            ChatGptFeatureId.CUSTOM_MONOSPACE_FONT,
            ChatGptFeatureId.AMOLED_DARK_THEME,
            ChatGptFeatureId.FONT_SCALE,
            ChatGptFeatureId.DISABLE_HAPTICS,
            ChatGptFeatureId.KEEP_SCREEN_AWAKE,
            ChatGptFeatureId.CONFIRM_EXIT,
            ChatGptFeatureId.ORIENTATION_CONTROL,
            ChatGptFeatureId.HIGH_REFRESH_RATE,
            ChatGptFeatureId.IMMERSIVE_FULLSCREEN,
            ChatGptFeatureId.GMSCORE_SUPPORT,
            ChatGptFeatureId.SPOOF_SIGNATURE,
            ChatGptFeatureId.SPOOF_INSTALL_SOURCE,
            ChatGptFeatureId.SPOOF_REGION,
            ChatGptFeatureId.LOWER_MIN_SDK,
            ChatGptFeatureId.CLONE_PACKAGE,
            ChatGptFeatureId.CUSTOM_APP_NAME,
        )
        assertEquals(javaFeatureIds, kotlinFeatureIds, "Kotlin ChatGptFeatureId must match Java ChatGptPatchFeature 1:1.")

        val markedConsts = Regex("""markChatGptFeatureApplied\(ChatGptFeatureId\.([A-Z0-9_]+)\)""")
            .findAll(patchSources.joinToString("\n") { it.second })
            .map { it.groupValues[1] }
            .toSet()
        assertEquals(39, markedConsts.size, "All 39 feature IDs must be marked applied by patches.")

        // Verify key DEX bridge methods exist on extension classes.
        assertTrue(settingsJava.contains("public static void markApplied(String featureId)"))
        assertTrue(settingsJava.contains("public static void applyPatchDefault(String keyEqValue)"))
        assertTrue(settingsJava.contains("public static boolean isActive(String featureId)"))
        assertTrue(runtimeJava.contains("public static void onApplicationCreate(Context context)"))
        assertTrue(runtimeJava.contains("public static void onActivityResume(Activity activity)"))
        assertTrue(runtimeJava.contains("public static void onActivityNewIntent(Activity activity, Intent intent)"))
        assertTrue(runtimeJava.contains("public static void settingsSection(List<Object> sections)"))
        assertTrue(runtimeJava.contains("public static boolean settingsAction(Object action)"))
        assertTrue(runtimeJava.contains("public static boolean shouldHide(String featureId)"))
        assertTrue(runtimeJava.contains("public static Object filterPlayCoreService(Object service)"))
        assertTrue(runtimeJava.contains("public static String filterTelemetryUrl(String address)"))
        assertTrue(runtimeJava.contains("public static void interceptClipboard(ClipboardManager clipboard, ClipData clip)"))
        assertTrue(runtimeJava.contains("public static void openInExternalBrowser(Object customTabsLauncher)"))
        assertTrue(runtimeJava.contains("public static void setAudioMode(AudioManager manager, int mode)"))
        assertTrue(runtimeJava.contains("public static void setViewBackgroundColor(View view, int color)"))
        assertTrue(runtimeJava.contains("public static Object transformComposeTheme(Object themeObj)"))
        assertTrue(runtimeJava.contains("public static Context wrapContextWithFontScale(Context base)"))
        assertTrue(runtimeJava.contains("public static boolean shouldBlockBackExit(Activity activity)"))
        assertTrue(runtimeJava.contains("public static void interceptRequestedOrientation(Activity activity, int requestedOrientation)"))
        assertTrue(runtimeJava.contains("public static boolean performHapticFeedback(View view, int feedbackConstant)"))
        assertTrue(exporterJava.contains("public static void injectMenuItem(Object source, Object builder)"))
        assertTrue(fontJava.contains("public static void initialize(Context context)"))
        assertTrue(namesJava.contains("ZAXOR_CHATGPT_NAMES"))
        assertTrue(safeVibJava.contains("public static void vibrate(Vibrator vibrator, VibrationEffect vibe)"))
        assertTrue(regionJava.contains("public static Locale getDefault()"))
        assertTrue(microgJava.contains("public static int availability(Context context)"))
        assertTrue(statsigJava.contains("public static boolean shouldShowDevSettings(boolean original)"))
        assertTrue(statsigJava.contains("public static boolean interceptCheckGate(String gateName, boolean originalValue)"))
    }

    @Test
    fun `font feature settings normalizer accepts CSS and native OpenType syntax`() {
        assertNull(normalizeFontFeatureSettings(null))
        assertNull(normalizeFontFeatureSettings("   "))
        assertEquals("'ss01' 1", normalizeFontFeatureSettings("'ss01' 1"))
        assertEquals("'ss01' 1, 'tnum' 1", normalizeFontFeatureSettings("font-feature-settings: \"ss01\" 1, tnum;"))
        assertEquals("'cv05' 0", normalizeFontFeatureSettings("cv05 0"))
        assertFailsWith<Exception> { normalizeFontFeatureSettings("invalid_tag 1") }
    }

    @Test
    fun `variable font axis detector parses TrueType fvar table`() {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            // SFNT header: scalerType(4), numTables=1(2), searchRange(2), entrySelector(2), rangeShift(2)
            out.writeInt(0x00010000)
            out.writeShort(1)
            out.writeShort(16)
            out.writeShort(0)
            out.writeShort(0)
            // Table directory record (16 bytes): tag="fvar", checksum, offset=28, length=56
            out.writeBytes("fvar")
            out.writeInt(0)
            out.writeInt(28)
            out.writeInt(56)
            // fvar header at offset 28: version(4), axesArrayOffset=16(2), reserved=2(2), axisCount=2(2), axisSize=20(2), instanceCount(2), instanceSize(2)
            out.writeInt(0x00010000)
            out.writeShort(16)
            out.writeShort(2)
            out.writeShort(2)
            out.writeShort(20)
            out.writeShort(0)
            out.writeShort(0)
            // Axis 1: wght (20 bytes)
            out.writeBytes("wght")
            out.write(ByteArray(16))
            // Axis 2: ital (20 bytes)
            out.writeBytes("ital")
            out.write(ByteArray(16))
        }
        val axes = detectFontAxes(baos.toByteArray())
        assertNotNull(axes)
        assertTrue(axes.hasWeight)
        assertTrue(axes.hasItalic)
        assertNull(detectFontAxes(ByteArray(8)))
    }

    private fun locateRepoRoot(): File? {
        var dir: File? = File(System.getProperty("user.dir")).canonicalFile
        repeat(4) {
            if (dir != null) {
                if (File(dir, "extensions/chatgpt/src/main/java").isDirectory) return dir
                for (candidate in listOf("kazexor-patches", "zaxor-patches")) {
                    val nested = File(dir, candidate)
                    if (File(nested, "extensions/chatgpt/src/main/java").isDirectory) return nested
                }
            }
            dir = dir?.parentFile
        }
        return null
    }
}
