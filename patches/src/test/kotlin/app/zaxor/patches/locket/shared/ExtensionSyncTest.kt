// patches/src/test/kotlin/app/zaxor/patches/locket/shared/ExtensionSyncTest.kt
// Kotlin / kotlin.test + JUnit (JVM 11) / Cross-check contract tests between Kotlin patches and Java LocketPatchFeature registry

package app.zaxor.patches.locket.shared

import app.zaxor.patches.locket.ads.removeAdsPatch
import app.zaxor.patches.locket.camera.cameraBrightnessBoostPatch
import app.zaxor.patches.locket.camera.cameraGridOverlayPatch
import app.zaxor.patches.locket.camera.cameraOrientationRotationPatch
import app.zaxor.patches.locket.camera.cameraRollHomePreviewPatch
import app.zaxor.patches.locket.camera.defaultBackCameraPatch
import app.zaxor.patches.locket.camera.extraCaptionPresetsPatch
import app.zaxor.patches.locket.camera.fasterCameraShutterPatch
import app.zaxor.patches.locket.camera.fixWeatherLocationOverlaysPatch
import app.zaxor.patches.locket.camera.forceSilentShutterPatch
import app.zaxor.patches.locket.camera.highQualityMediaPatch
import app.zaxor.patches.locket.camera.microphoneTogglePatch
import app.zaxor.patches.locket.camera.preventDoubleShutterPatch
import app.zaxor.patches.locket.camera.smoothCameraRenderPatch
import app.zaxor.patches.locket.camera.unlimitedCaptionsPatch
import app.zaxor.patches.locket.camera.unlockOverlaysPatch
import app.zaxor.patches.locket.camera.unlockQrCodePatch
import app.zaxor.patches.locket.camera.unmirrorSelfiePatch
import app.zaxor.patches.locket.camera.videoPassthroughPatch
import app.zaxor.patches.locket.camera.videoUploadPatch
import app.zaxor.patches.locket.camera.volumeZoomAndTimerPatch
import app.zaxor.patches.locket.camera.zoomTapStopsPatch
import app.zaxor.patches.locket.gold.locketGoldRingPatch
import app.zaxor.patches.locket.gold.unlockGoldPatch
import app.zaxor.patches.locket.history.customQuickReactionsPatch
import app.zaxor.patches.locket.history.exactTimestampsPatch
import app.zaxor.patches.locket.history.fixHistoryReactionsPatch
import app.zaxor.patches.locket.history.hideHistoryFriendCardPatch
import app.zaxor.patches.locket.history.iosSmoothHistoryBoostPatch
import app.zaxor.patches.locket.history.unlockCatchUpPatch
import app.zaxor.patches.locket.misc.keepScreenAwakePatch
import app.zaxor.patches.locket.misc.remoteConfigExplorerPatch
import app.zaxor.patches.locket.misc.streakNudgeSilencerPatch
import app.zaxor.patches.locket.misc.uploadSizeDebugPatch
import app.zaxor.patches.locket.network.bypassSslPinningPatch
import app.zaxor.patches.locket.network.spoofFirebaseCertPatch
import app.zaxor.patches.locket.privacy.accountExportAndLinkPatch
import app.zaxor.patches.locket.privacy.antiUnsendPatch
import app.zaxor.patches.locket.privacy.chatGhostModePatch
import app.zaxor.patches.locket.privacy.disableTrackingPatch
import app.zaxor.patches.locket.privacy.ghostModePatch
import app.zaxor.patches.locket.privacy.screenshotPrivacyPatch
import app.zaxor.patches.locket.privacy.unsendDeletePatch
import app.zaxor.patches.locket.privacy.usernameInFriendListsPatch
import app.zaxor.patches.locket.settings.locketSettingsMenuPatch
import app.zaxor.patches.locket.share.removeShareWatermarksPatch
import app.zaxor.patches.locket.share.saveMomentsPatch
import app.zaxor.patches.locket.ui.backgroundBlurPatch
import app.zaxor.patches.locket.ui.copyTextPatch
import app.zaxor.patches.locket.ui.customAppNamePatch
import app.zaxor.patches.locket.ui.disableHapticsPatch
import app.zaxor.patches.locket.ui.flashListGalleryPatch
import app.zaxor.patches.locket.ui.fullResAvatarSavePatch
import app.zaxor.patches.locket.ui.hideRollcallBannersPatch
import app.zaxor.patches.locket.ui.hideUpgradePromptsPatch
import app.zaxor.patches.locket.updates.bypassForcedUpdatesPatch
import app.zaxor.patches.locket.widget.widgetControlPatch
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExtensionSyncTest {

    private val allPatches = listOf(
        locketSettingsMenuPatch,
        unlockGoldPatch,
        locketGoldRingPatch,
        backgroundBlurPatch,
        disableHapticsPatch,
        fasterCameraShutterPatch,
        removeShareWatermarksPatch,
        videoUploadPatch,
        defaultBackCameraPatch,
        highQualityMediaPatch,
        unlockOverlaysPatch,
        unlockQrCodePatch,
        videoPassthroughPatch,
        smoothCameraRenderPatch,
        preventDoubleShutterPatch,
        cameraGridOverlayPatch,
        zoomTapStopsPatch,
        volumeZoomAndTimerPatch,
        forceSilentShutterPatch,
        saveMomentsPatch,
        unlimitedCaptionsPatch,
        unmirrorSelfiePatch,
        unlockCatchUpPatch,
        customQuickReactionsPatch,
        exactTimestampsPatch,
        ghostModePatch,
        chatGhostModePatch,
        unsendDeletePatch,
        antiUnsendPatch,
        copyTextPatch,
        fullResAvatarSavePatch,
        screenshotPrivacyPatch,
        accountExportAndLinkPatch,
        removeAdsPatch,
        hideUpgradePromptsPatch,
        bypassForcedUpdatesPatch,
        disableTrackingPatch,
        fixHistoryReactionsPatch,
        remoteConfigExplorerPatch,
        widgetControlPatch,
        streakNudgeSilencerPatch,
        spoofFirebaseCertPatch,
        microphoneTogglePatch,
        extraCaptionPresetsPatch,
        usernameInFriendListsPatch,
        bypassSslPinningPatch,
        uploadSizeDebugPatch,
        cameraRollHomePreviewPatch,
        flashListGalleryPatch,
        hideHistoryFriendCardPatch,
        hideRollcallBannersPatch,
        cameraOrientationRotationPatch,
        keepScreenAwakePatch,
        cameraBrightnessBoostPatch,
        customAppNamePatch,
        fixWeatherLocationOverlaysPatch,
        iosSmoothHistoryBoostPatch,
    )

    private val optInPatches = setOf(
        bypassSslPinningPatch,
        uploadSizeDebugPatch,
        customAppNamePatch,
    )

    @Test
    fun `every patch declares a non-blank category, enabled default, and Locket compatibility`() {
        val allowedCategories = setOf(
            Constants.CATEGORY_SETTINGS,
            Constants.CATEGORY_GOLD_APPEARANCE,
            Constants.CATEGORY_CAMERA_MEDIA,
            Constants.CATEGORY_FEED_PRIVACY,
            Constants.CATEGORY_SYSTEM_TOOLS,
        )
        assertEquals(57, allPatches.size)
        for (patch in allPatches) {
            assertFalse(patch.name.isNullOrBlank(), "Patch name must not be blank.")
            assertFalse(patch.description.isNullOrBlank(), "Patch ${patch.name} missing description.")
            if (patch in optInPatches) {
                assertFalse(patch.default, "Opt-in patch ${patch.name} must default to OFF.")
            } else {
                assertTrue(patch.default, "Patch ${patch.name} must be enabled by default.")
            }
            assertTrue(
                patch.category in allowedCategories,
                "Patch ${patch.name} has unexpected category: ${patch.category}",
            )
            assertEquals(
                "com.locket.Locket",
                patch.compatibility?.singleOrNull()?.packageName,
                "Patch ${patch.name} compatibility mismatch.",
            )
        }
    }

    @Test
    fun `patch feature IDs, runtime config keys, and DEX hooks stay 1-to-1 with LocketPatchFeature`() {
        val repoRoot = checkNotNull(locateRepoRoot()) {
            "Could not locate repository root from user.dir=${System.getProperty("user.dir")}"
        }
        val patchesRoot = File(repoRoot, "patches/src/main/kotlin/app/zaxor/patches/locket")
        val extRoot = File(repoRoot, "extensions/locket/src/main/java/app/zaxor/extension/locket")

        val featureJava = File(extRoot, "LocketPatchFeature.java").readText()
        val optionJava = File(extRoot, "LocketPatchOption.java").readText()
        val settingsJava = File(extRoot, "LocketPatchesSettings.java").readText()
        val runtimeJava = File(extRoot, "LocketPatchesRuntime.java").readText()

        val patchSources = patchesRoot.walkTopDown()
            .filter {
                it.isFile &&
                    it.extension == "kt" &&
                    !it.relativeTo(patchesRoot).path.startsWith("shared${File.separator}")
            }
            .map { it.name to it.readText() }
            .toList()
        assertEquals(57, patchSources.size, "Expected 57 Kotlin Locket patch files.")

        // 1. Parse all enum feature IDs and runtimeConfigKeys from LocketPatchFeature.java.
        val enumEntryRegex = Regex(
            """[A-Z0-9_]+\(\s*"([^"]+)",\s*"([^"]+)",\s*(?:"([^"]+)"|null),\s*(?:"([^"]+)"|null),\s*(true|false)""",
            RegexOption.DOT_MATCHES_ALL,
        )
        val javaFeatureEntries = enumEntryRegex.findAll(featureJava).toList()
        val javaFeatureIds = javaFeatureEntries.map { it.groupValues[1] }.toSet()
        val javaConfigKeys = javaFeatureEntries.mapNotNull { it.groupValues[4].takeIf(String::isNotEmpty) }.toSet()
        assertEquals(56, javaFeatureIds.size, "Expected 56 feature entries in LocketPatchFeature.java.")

        // 2. Every PatchFeatureId.* constant matches a LocketPatchFeature.id 1-to-1.
        val kotlinFeatureIds = setOf(
            PatchFeatureId.UNLOCK_GOLD,
            PatchFeatureId.GOLD_RING,
            PatchFeatureId.GOLD_BADGE,
            PatchFeatureId.BACKGROUND_BLUR,
            PatchFeatureId.DISABLE_HAPTICS,
            PatchFeatureId.FAST_CAMERA,
            PatchFeatureId.REMOVE_WATERMARKS,
            PatchFeatureId.VIDEO_UPLOAD,
            PatchFeatureId.DEFAULT_BACK_CAMERA,
            PatchFeatureId.HIGH_QUALITY_MEDIA,
            PatchFeatureId.UNLOCK_OVERLAYS,
            PatchFeatureId.UNLOCK_QR_CODE,
            PatchFeatureId.VIDEO_PASSTHROUGH,
            PatchFeatureId.SMOOTH_CAMERA_RENDER,
            PatchFeatureId.PREVENT_DOUBLE_SHUTTER,
            PatchFeatureId.CAMERA_GRID_OVERLAY,
            PatchFeatureId.ZOOM_TAP_STOPS,
            PatchFeatureId.VOLUME_ZOOM_AND_TIMER,
            PatchFeatureId.FORCE_SILENT_SHUTTER,
            PatchFeatureId.SAVE_MOMENTS,
            PatchFeatureId.UNLIMITED_CAPTIONS,
            PatchFeatureId.UNMIRROR_SELFIE,
            PatchFeatureId.UNLOCK_CATCH_UP,
            PatchFeatureId.CUSTOM_QUICK_REACTIONS,
            PatchFeatureId.EXACT_TIMESTAMPS,
            PatchFeatureId.GHOST_MODE,
            PatchFeatureId.CHAT_GHOST_MODE,
            PatchFeatureId.UNSEND_DELETE,
            PatchFeatureId.ANTI_UNSEND,
            PatchFeatureId.COPY_TEXT,
            PatchFeatureId.FULL_RES_AVATAR_SAVE,
            PatchFeatureId.SCREENSHOT_PRIVACY,
            PatchFeatureId.ACCOUNT_EXPORT_LINK,
            PatchFeatureId.REMOVE_ADS,
            PatchFeatureId.HIDE_UPSELLS,
            PatchFeatureId.BYPASS_UPDATES,
            PatchFeatureId.DISABLE_TRACKING,
            PatchFeatureId.FIX_HISTORY_REACTIONS,
            PatchFeatureId.REMOTE_CONFIG_EXPLORER,
            PatchFeatureId.WIDGET_CONTROL,
            PatchFeatureId.STREAK_NUDGE_SILENCER,
            PatchFeatureId.MICROPHONE_AUDIO,
            PatchFeatureId.SHOW_USERNAMES,
            PatchFeatureId.EXTRA_CAPTION_PRESETS,
            PatchFeatureId.BYPASS_SSL_PINNING,
            PatchFeatureId.UPLOAD_SIZE_DEBUG,
            PatchFeatureId.CAMERA_ROLL_HOME_PREVIEW,
            PatchFeatureId.FLASHLIST_GALLERY,
            PatchFeatureId.HIDE_HISTORY_FRIEND_CARD,
            PatchFeatureId.HIDE_ROLLCALL_BANNERS,
            PatchFeatureId.CAMERA_ORIENTATION_ROTATION,
            PatchFeatureId.KEEP_SCREEN_AWAKE,
            PatchFeatureId.CAMERA_BRIGHTNESS_BOOST,
            PatchFeatureId.CUSTOM_APP_NAME,
            PatchFeatureId.FIX_WEATHER_LOCATION_OVERLAYS,
            PatchFeatureId.IOS_SMOOTH_HISTORY_BOOST,
        )
        assertEquals(javaFeatureIds, kotlinFeatureIds, "Kotlin PatchFeatureId must match Java LocketPatchFeature 1-to-1.")

        // 3. Every feature ID is marked applied in some Kotlin patch.
        val markedConsts = Regex("""markFeatureAppliedInMainApplication\(PatchFeatureId\.([A-Z0-9_]+)\)""")
            .findAll(patchSources.joinToString("\n") { it.second })
            .map { it.groupValues[1] }
            .toSet()
        assertEquals(56, markedConsts.size, "All 56 PatchFeatureId constants must be marked applied by patches.")

        // 4. Every configKey used in runtime-guarded Hermes mutations is declared in LocketPatchFeature or LocketPatchOption.
        val optionEntryRegex = Regex(
            """[A-Z0-9_]+\(\s*"([^"]+)",\s*LocketPatchFeature\.[A-Z0-9_]+,\s*"([^"]+)",\s*(?:"([^"]+)"|null)""",
            RegexOption.DOT_MATCHES_ALL,
        )
        val javaOptionEntries = optionEntryRegex.findAll(optionJava).toList()
        val javaOptionIds = javaOptionEntries.map { it.groupValues[1] }.toSet()
        val javaOptionPrefKeys = javaOptionEntries.map { it.groupValues[2] }.toSet()
        val javaOptionValueKeysList = javaOptionEntries.mapNotNull { it.groupValues[3].takeIf(String::isNotEmpty) }
        val javaOptionValueKeys = javaOptionValueKeysList.toSet()
        assertEquals(30, javaOptionIds.size, "Expected 30 option entries in LocketPatchOption.java.")
        assertEquals(30, javaOptionPrefKeys.size, "Option SharedPreferences keys must be unique.")
        assertEquals(javaOptionValueKeysList.size, javaOptionValueKeys.size, "Option RNFBConfigModule valueKeys must be unique.")
        assertEquals(20, javaOptionValueKeys.size, "Expected 20 Hermes-wired option valueKeys (10 native-only options have null valueKey).")
        assertTrue(
            (javaConfigKeys intersect javaOptionValueKeys).isEmpty(),
            "Option valueKeys must not collide with LocketPatchFeature runtimeConfigKeys: ${javaConfigKeys intersect javaOptionValueKeys}",
        )

        val kotlinOptionIds = setOf(
            PatchOptionId.HQ_IMAGE_SIZE_PX,
            PatchOptionId.HQ_IMAGE_QUALITY_PCT,
            PatchOptionId.HQ_VIDEO_RESOLUTION_PX,
            PatchOptionId.HQ_MAX_RECORDING_SEC,
            PatchOptionId.VIDEO_MAX_SIZE_MIB,
            PatchOptionId.CAPTIONS_MAX_LINES,
            PatchOptionId.CAPTIONS_MAX_MULTILINE_CHARS,
            PatchOptionId.CAPTIONS_MAX_SINGLE_LINE_CHARS,
            PatchOptionId.CAPTIONS_UNCAP_HISTORY,
            PatchOptionId.QUICK_REACTIONS_EMOJIS,
            PatchOptionId.QUICK_REACTIONS_PIN_ORDER,
            PatchOptionId.CATCH_UP_ALWAYS_OPEN,
            PatchOptionId.UNSEND_SKIP_CONFIRMATION,
            PatchOptionId.GRID_STYLE,
            PatchOptionId.GRID_OPACITY_PCT,
            PatchOptionId.GRID_QUICK_TOGGLE,
            PatchOptionId.ZOOM_TAP_STOPS_LIST,
            PatchOptionId.TIMESTAMPS_24_HOUR,
            PatchOptionId.TIMESTAMPS_ALWAYS_IN_CHAT,
            PatchOptionId.WIDGET_REFRESH_MINUTES,
            PatchOptionId.ANTI_UNSEND_MODE,
            PatchOptionId.ANTI_UNSEND_RETENTION_HOURS,
            PatchOptionId.ANTI_UNSEND_SHOW_BADGE,
            PatchOptionId.VOLUME_KEY_ACTION,
            PatchOptionId.CAMERA_SELF_TIMER_SEC,
            PatchOptionId.TIMER_QUICK_TOGGLE,
            PatchOptionId.SILENCE_DAILY_STREAK_REMINDERS,
            PatchOptionId.SILENCE_ROLLCALL_PROMPTS,
            PatchOptionId.HIDE_STREAK_COUNTERS_UI,
            PatchOptionId.WIDGET_STEALTH_OPEN,
        )
        assertEquals(javaOptionIds, kotlinOptionIds, "Kotlin PatchOptionId must match Java LocketPatchOption 1-to-1.")

        val appliedDefaultConsts = Regex("""applyPatchDefaultInMainApplication\(\s*PatchOptionId\.([A-Z0-9_]+),""")
            .findAll(patchSources.joinToString("\n") { it.second })
            .map { it.groupValues[1] }
            .toSet()
        assertEquals(30, appliedDefaultConsts.size, "All 30 PatchOptionId constants must register defaults in patches.")

        val guardKeyRegex = Regex(
            """(?:GuardWithRNFBConfig|GuardIntWithRNFBConfig|GuardDoubleWithRNFBConfig|UpgradeCameraQualityAndVideoConfig|UnlockAllCaptionOverlays|UnlockQrCode|UnlockMomentSavingAndSharing|CustomQuickReactions|GuardChatReadReceipts|GhostMomentManualView|UnlockUnsendAndDelete|UnlockUnlimitedCaptions|UnmirrorFrontCameraSelfie|ForceGoldAvatarRing|ForceSelfGoldBadge|BypassCaptureMethodTakePhoto|GuardInitialCameraFacing|FilterSnapshotFallbackCatch|UnlockCatchUpPreview|ZoomTapStops|ExactTimestamps|AntiUnsend|CopyText|StreakNudgeSilencer)\([^)]*configKey\s*=\s*"([^"]+)"""",
            RegexOption.DOT_MATCHES_ALL,
        )
        val usedConfigKeys = patchSources.flatMap { (_, text) ->
            guardKeyRegex.findAll(text).map { it.groupValues[1] }
        }.toSet()
        val expectedUsedKeys = javaConfigKeys + "android_catch_up_debug_always_open"
        assertEquals(expectedUsedKeys, usedConfigKeys, "Hermes runtime config keys must match LocketPatchFeature + option trigger keys 1-to-1.")

        // 5. Verify unified DEX bridge methods exist on LocketPatchesSettings and LocketPatchesRuntime.
        assertTrue(settingsJava.contains("public static void markApplied(String featureId)"))
        assertTrue(settingsJava.contains("public static void applyPatchDefault(String idEqValue)"))
        assertTrue(settingsJava.contains("public static void setDefaultLogMode(String modeId)"))
        assertTrue(settingsJava.contains("public static boolean isActive(String featureId)"))
        assertTrue(runtimeJava.contains("public static void addConfigConstants(Map values)"))

        // 6. Verify default-OFF / default-ON settings contract across opt-in and always-on features.
        val defaultsById = javaFeatureEntries.associate { it.groupValues[1] to (it.groupValues[5] == "true") }
        assertEquals(false, defaultsById["gold_badge"], "Gold heart badge must default OFF in Settings.")
        assertEquals(false, defaultsById["ghost_mode"], "Ghost mode must default OFF in Settings.")
        assertEquals(false, defaultsById["disable_haptics"], "Disable haptic feedback must default OFF in Settings.")
        assertEquals(false, defaultsById["chat_ghost_mode"], "Chat ghost mode must default OFF in Settings.")
        assertEquals(false, defaultsById["unmirror_selfie"], "Unmirror front camera must default OFF in Settings.")
        assertEquals(false, defaultsById["custom_quick_reactions"], "Custom quick reactions must default OFF in Settings.")
        assertEquals(false, defaultsById["camera_grid_overlay"], "Camera grid overlay must default OFF in Settings.")
        assertEquals(true, defaultsById["gold_ring"], "Gold avatar ring must default ON in Settings.")
        assertEquals(true, defaultsById["unlock_gold"], "Unlock Gold must default ON in Settings.")
        assertEquals(true, defaultsById["high_quality_media"], "High-quality media must default ON in Settings.")
        assertEquals(true, defaultsById["unlock_overlays"], "Unlock overlays must default ON in Settings.")
        assertEquals(true, defaultsById["unlock_qr_code"], "Unlock QR code must default ON in Settings.")
        assertEquals(true, defaultsById["default_back_camera"], "Default back camera must default ON in Settings.")
        assertEquals(true, defaultsById["video_passthrough"], "Lossless square video passthrough must default ON in Settings.")
        assertEquals(true, defaultsById["smooth_camera_render"], "Smooth camera UI render must default ON in Settings.")
        assertEquals(true, defaultsById["prevent_double_shutter"], "Prevent double shutter firing must default ON in Settings.")
        assertEquals(true, defaultsById["save_moments"], "Save & share any moment must default ON in Settings.")
        assertEquals(true, defaultsById["unlimited_captions"], "Unlimited captions must default ON in Settings.")
        assertEquals(true, defaultsById["unlock_catch_up"], "Unlock Catch Up must default ON in Settings.")
        assertEquals(true, defaultsById["unsend_delete"], "Unsend & delete must default ON in Settings.")
        assertEquals(true, defaultsById["screenshot_privacy"], "Screenshot privacy must default ON in Settings.")
        assertEquals(true, defaultsById["account_export_link"], "Account export & copy link must default ON in Settings.")
        assertEquals(true, defaultsById["zoom_tap_stops"], "Extended zoom tap stops must default ON in Settings.")
        assertEquals(true, defaultsById["exact_timestamps"], "Exact timestamps must default ON in Settings.")
        assertEquals(true, defaultsById["remote_config_explorer"], "Remote Config explorer must default ON in Settings.")
        assertEquals(true, defaultsById["widget_control"], "Widget refresh control must default ON in Settings.")
        assertEquals(true, defaultsById["anti_unsend"], "Anti-unsend must default ON in Settings.")
        assertEquals(true, defaultsById["copy_text"], "Long-press copy captions must default ON in Settings.")
        assertEquals(true, defaultsById["full_res_avatar_save"], "Full-res avatar viewer & save must default ON in Settings.")
        assertEquals(true, defaultsById["volume_zoom_and_timer"], "Volume zoom & self-timer must default ON in Settings.")
        assertEquals(true, defaultsById["force_silent_shutter"], "Force-silent shutter must default ON in Settings.")
        assertEquals(true, defaultsById["streak_nudge_silencer"], "Streak & nudge silencer must default ON in Settings.")
        assertEquals(true, defaultsById["fix_weather_location_overlays"], "Fix Weather & Location overlays must default ON in Settings.")
        assertEquals(true, defaultsById["ios_smooth_history_boost"], "iOS-smooth History boost must default ON in Settings.")
    }

    private fun locateRepoRoot(): File? {
        var dir: File? = File(System.getProperty("user.dir")).canonicalFile
        repeat(4) {
            if (dir != null) {
                if (File(dir, "extensions/locket/src/main/java").isDirectory) {
                    return dir
                }
                for (candidate in listOf("kazexor-patches", "zaxor-patches")) {
                    val nested = File(dir, candidate)
                    if (File(nested, "extensions/locket/src/main/java").isDirectory) {
                        return nested
                    }
                }
            }
            dir = dir?.parentFile
        }
        return null
    }
}
