// patches/src/test/kotlin/app/zaxor/patches/messenger/MessengerExtensionSyncTest.kt
// Kotlin / kotlin.test + JUnit 5 (JVM 11) / Strict contract & non-root hygiene tests for Messenger X0R suite

package app.zaxor.patches.messenger

import app.zaxor.patches.messenger.ads.hideAiStickersPatch
import app.zaxor.patches.messenger.ads.hideAiSummariesPatch
import app.zaxor.patches.messenger.ads.hideBusinessPromptsPatch
import app.zaxor.patches.messenger.ads.hideGrowthPromptsPatch
import app.zaxor.patches.messenger.ads.hideInboxAdsPatch
import app.zaxor.patches.messenger.ads.hidePromotionsPatch
import app.zaxor.patches.messenger.ads.removeMetaAiPatch
import app.zaxor.patches.messenger.appearance.amoledDarkThemePatch
import app.zaxor.patches.messenger.appearance.customAppNamePatch
import app.zaxor.patches.messenger.appearance.enableChatHeadsAndSplitScreenPatch
import app.zaxor.patches.messenger.appearance.keepScreenAwakePatch
import app.zaxor.patches.messenger.appearance.liquidGlassTabBarPatch
import app.zaxor.patches.messenger.conversations.disableDisappearingSwipePatch
import app.zaxor.patches.messenger.conversations.holdStoryAtEndPatch
import app.zaxor.patches.messenger.conversations.openLinksExternallyPatch
import app.zaxor.patches.messenger.conversations.playSoundInOpenChatPatch
import app.zaxor.patches.messenger.conversations.quicksnapSelectAllPatch
import app.zaxor.patches.messenger.conversations.writeLongerNotesPatch
import app.zaxor.patches.messenger.declutter.hideAvatarStickersPatch
import app.zaxor.patches.messenger.declutter.hideChatMenuClutterPatch
import app.zaxor.patches.messenger.declutter.hideFacebookButtonsPatch
import app.zaxor.patches.messenger.declutter.hideInboxSubtabsPatch
import app.zaxor.patches.messenger.declutter.hideMomentsReelsPatch
import app.zaxor.patches.messenger.declutter.hideNotificationsTabPatch
import app.zaxor.patches.messenger.declutter.hidePeopleTabPatch
import app.zaxor.patches.messenger.declutter.hidePymkPatch
import app.zaxor.patches.messenger.declutter.hideStoriesTrayPatch
import app.zaxor.patches.messenger.media.changePhotosPickerPackagePatch
import app.zaxor.patches.messenger.media.fixChatHeadVideoPatch
import app.zaxor.patches.messenger.media.fixPhotosPickerPatch
import app.zaxor.patches.messenger.media.fixXheAudioVideoPatch
import app.zaxor.patches.messenger.media.originalPhotoQualityPatch
import app.zaxor.patches.messenger.media.originalVideoPassthroughPatch
import app.zaxor.patches.messenger.media.saveQuicksnapViewOncePatch
import app.zaxor.patches.messenger.privacy.allowScreenshotsPatch
import app.zaxor.patches.messenger.privacy.anonymousStoriesPatch
import app.zaxor.patches.messenger.privacy.appearOfflinePatch
import app.zaxor.patches.messenger.privacy.hideDeliveryReceiptsPatch
import app.zaxor.patches.messenger.privacy.hideReadReceiptsPatch
import app.zaxor.patches.messenger.privacy.hideTypingIndicatorPatch
import app.zaxor.patches.messenger.privacy.keepUnsentMessagesPatch
import app.zaxor.patches.messenger.privacy.messageLogPatch
import app.zaxor.patches.messenger.privacy.quicksnapViewOnceReplayPatch
import app.zaxor.patches.messenger.privacy.secureChatPatch
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.setup.installBesideMetaAppsPatch
import app.zaxor.patches.messenger.setup.restoreTrustPatch
import app.zaxor.patches.messenger.shared.MessengerConstants
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.tracking.blockAdDwellTrackingPatch
import app.zaxor.patches.messenger.tracking.blockAnalyticsUploadsPatch
import app.zaxor.patches.messenger.tracking.blockMqttPhoneIdPatch
import app.zaxor.patches.messenger.tracking.spoofPackageVersionPatch
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MessengerExtensionSyncTest {

    private val allPatches = listOf(
        installBesideMetaAppsPatch,
        restoreTrustPatch,
        messengerSettingsMenuPatch,
        hideReadReceiptsPatch,
        hideDeliveryReceiptsPatch,
        hideTypingIndicatorPatch,
        appearOfflinePatch,
        anonymousStoriesPatch,
        quicksnapViewOnceReplayPatch,
        keepUnsentMessagesPatch,
        messageLogPatch,
        allowScreenshotsPatch,
        secureChatPatch,
        hideInboxAdsPatch,
        removeMetaAiPatch,
        hideAiSummariesPatch,
        hideAiStickersPatch,
        hidePromotionsPatch,
        hideBusinessPromptsPatch,
        hideGrowthPromptsPatch,
        hideStoriesTrayPatch,
        hideInboxSubtabsPatch,
        hidePymkPatch,
        hideFacebookButtonsPatch,
        hidePeopleTabPatch,
        hideNotificationsTabPatch,
        hideMomentsReelsPatch,
        hideAvatarStickersPatch,
        hideChatMenuClutterPatch,
        originalPhotoQualityPatch,
        originalVideoPassthroughPatch,
        fixXheAudioVideoPatch,
        fixChatHeadVideoPatch,
        changePhotosPickerPackagePatch,
        fixPhotosPickerPatch,
        saveQuicksnapViewOncePatch,
        openLinksExternallyPatch,
        disableDisappearingSwipePatch,
        writeLongerNotesPatch,
        holdStoryAtEndPatch,
        playSoundInOpenChatPatch,
        quicksnapSelectAllPatch,
        amoledDarkThemePatch,
        liquidGlassTabBarPatch,
        enableChatHeadsAndSplitScreenPatch,
        keepScreenAwakePatch,
        customAppNamePatch,
        blockAnalyticsUploadsPatch,
        blockAdDwellTrackingPatch,
        blockMqttPhoneIdPatch,
        spoofPackageVersionPatch,
    )

    private fun resolveRepoRoot(): File {
        var dir = File(System.getProperty("user.dir")).canonicalFile
        repeat(5) {
            if (File(dir, "extensions/messenger").exists()) return dir
            dir = dir.parentFile ?: return dir
        }
        return File(System.getProperty("user.dir")).canonicalFile
    }

    @Test
    fun `all 51 Messenger patches have unique names and target com_facebook_orca`() {
        assertEquals(51, allPatches.size)
        val names = allPatches.mapNotNull { it.name }
        assertEquals(allPatches.size, names.size)
        assertEquals(allPatches.size, names.toSet().size)
        allPatches.forEach { p ->
            assertTrue(!p.description.isNullOrBlank(), "Missing description for ${p.name}")
            val compat = p.compatibility?.singleOrNull()
            assertEquals(MessengerConstants.PACKAGE_NAME, compat?.packageName, "${p.name} missing Messenger compatibility")
            val sigs = compat?.signatures.orEmpty()
            assertTrue(
                MessengerConstants.META_CERT_SHA256_API33 in sigs &&
                    MessengerConstants.META_CERT_SHA256_LEGACY in sigs,
                "${p.name} missing verified Meta signatures",
            )
        }
    }

    @Test
    fun `MessengerFeatureId constants match Java MessengerPatchFeature enum 1-to-1`() {
        val kotlinIds = setOf(
            MessengerFeatureId.INSTALL_BESIDE_META_APPS,
            MessengerFeatureId.RESTORE_TRUST,
            MessengerFeatureId.HIDE_READ_RECEIPTS,
            MessengerFeatureId.HIDE_DELIVERY_RECEIPTS,
            MessengerFeatureId.HIDE_TYPING_INDICATOR,
            MessengerFeatureId.APPEAR_OFFLINE,
            MessengerFeatureId.ANONYMOUS_STORIES,
            MessengerFeatureId.QUICKSNAP_VIEWONCE_REPLAY,
            MessengerFeatureId.KEEP_UNSENT_MESSAGES,
            MessengerFeatureId.MESSAGE_LOG,
            MessengerFeatureId.ALLOW_SCREENSHOTS,
            MessengerFeatureId.SECURE_CHAT,
            MessengerFeatureId.HIDE_INBOX_ADS,
            MessengerFeatureId.REMOVE_META_AI,
            MessengerFeatureId.HIDE_AI_SUMMARIES,
            MessengerFeatureId.HIDE_AI_STICKERS,
            MessengerFeatureId.HIDE_PROMOTIONS,
            MessengerFeatureId.HIDE_BUSINESS_PROMPTS,
            MessengerFeatureId.HIDE_GROWTH_PROMPTS,
            MessengerFeatureId.HIDE_STORIES_TRAY,
            MessengerFeatureId.HIDE_INBOX_SUBTABS,
            MessengerFeatureId.HIDE_PYMK,
            MessengerFeatureId.HIDE_FACEBOOK_BUTTONS,
            MessengerFeatureId.HIDE_PEOPLE_TAB,
            MessengerFeatureId.HIDE_NOTIFICATIONS_TAB,
            MessengerFeatureId.HIDE_MOMENTS_REELS,
            MessengerFeatureId.HIDE_AVATAR_STICKERS,
            MessengerFeatureId.HIDE_CHAT_MENU_CLUTTER,
            MessengerFeatureId.ORIGINAL_PHOTO_QUALITY,
            MessengerFeatureId.ORIGINAL_VIDEO_PASSTHROUGH,
            MessengerFeatureId.FIX_XHE_AUDIO_VIDEO,
            MessengerFeatureId.FIX_CHAT_HEAD_VIDEO,
            MessengerFeatureId.CHANGE_PHOTOS_PICKER_PACKAGE,
            MessengerFeatureId.FIX_PHOTOS_PICKER,
            MessengerFeatureId.SAVE_QUICKSNAP_VIEWONCE,
            MessengerFeatureId.OPEN_LINKS_EXTERNALLY,
            MessengerFeatureId.DISABLE_DISAPPEARING_SWIPE,
            MessengerFeatureId.WRITE_LONGER_NOTES,
            MessengerFeatureId.HOLD_STORY_AT_END,
            MessengerFeatureId.OPEN_CHAT_SOUND,
            MessengerFeatureId.QUICKSNAP_SELECT_ALL,
            MessengerFeatureId.AMOLED_DARK_THEME,
            MessengerFeatureId.LIQUID_GLASS_TAB_BAR,
            MessengerFeatureId.ENABLE_CHAT_HEADS_SPLIT,
            MessengerFeatureId.KEEP_SCREEN_AWAKE,
            MessengerFeatureId.CUSTOM_APP_NAME,
            MessengerFeatureId.BLOCK_ANALYTICS,
            MessengerFeatureId.BLOCK_AD_DWELL_TRACKING,
            MessengerFeatureId.BLOCK_MQTT_PHONEID,
            MessengerFeatureId.SPOOF_PACKAGE_VERSION,
        )
        assertEquals(50, kotlinIds.size)

        val root = resolveRepoRoot()
        val featureFile = File(root, "extensions/messenger/src/main/java/app/zaxor/extension/messenger/MessengerPatchFeature.java")
        assertTrue(featureFile.isFile, "Missing ${featureFile.absolutePath}")
        val src = featureFile.readText()
        val javaIds = Regex("""\b[A-Z0-9_]+\(\s*"([a-z0-9_]+)",""").findAll(src).map { it.groupValues[1] }.toSet()
        assertEquals(kotlinIds, javaIds, "Mismatch between MessengerFeatureId and MessengerPatchFeature.java")
    }

    @Test
    fun `required extension classes and DEX bridge methods exist with zero root dependencies`() {
        val root = resolveRepoRoot()
        val javaDir = File(root, "extensions/messenger/src/main/java/app/zaxor/extension/messenger")
        val requiredJava = listOf(
            "MessengerI18n.java",
            "MessengerLogger.java",
            "MessengerPatchFeature.java",
            "MessengerSettings.java",
            "MessengerSignature.java",
            "MessengerMessageLog.java",
            "MessengerMediaHelpers.java",
            "MessengerQuicksnapHelpers.java",
            "MessengerGlassTabBar.java",
            "MessengerRuntime.java",
            "MessengerSettingsDialog.java",
            "MessengerSettingsActivity.java",
        )
        requiredJava.forEach { file ->
            assertTrue(File(javaDir, file).isFile, "Missing $file")
        }

        val runtimeText = File(javaDir, "MessengerRuntime.java").readText()
        listOf(
            "onApplicationCreate",
            "tryInstantiateExtensionActivity",
            "markApplied",
            "applyPatchDefault",
            "attachSettingsBanner",
            "attachQuickPill",
            "onMainActivityCreate",
            "isFeatureEnabled",
            "shouldHideReadReceipts",
            "shouldHideTyping",
            "outgoingTyping",
            "availableToOthers",
            "presenceToOthers",
            "shouldHideStorySeen",
            "shouldKeepUnsent",
            "recordUnsentMessageId",
            "isMessageLogActive",
            "shouldAllowScreenshots",
            "filterWindowFlags",
            "addWindowFlags",
            "setWindowFlags",
            "refreshLocalizedUi",
            "registerScreenCaptureCallback",
            "addScreenRecordingCallback",
            "filterInboxItems",
            "setMetaAiFlagPrefix",
            "overrideMetaAiFlag",
            "shouldRemoveMetaAi",
            "shouldHideAiSummaries",
            "shouldHideStoriesTray",
            "inboxSubtabsEnabled",
            "shouldHideGrowthPrompts",
            "shouldOpenLinksExternally",
            "shouldBlockDisappearingSwipe",
            "shouldHoldStoryAtEnd",
            "shouldEnableChatHeads",
            "shouldBlockAnalytics",
            "shouldBlockAdEvents",
            "dwellLogged",
            "shouldDropMqttTopic",
            "mqttHealthKeepalive",
            "shouldBlockPhoneIdSync",
        ).forEach { methodName ->
            assertTrue(runtimeText.contains(methodName), "MessengerRuntime missing $methodName")
        }

        val quicksnapText = File(javaDir, "MessengerQuicksnapHelpers.java").readText()
        listOf(
            "shouldKeepQuicksnapAndViewOnce",
            "shouldBlockEphemeralAction",
            "onMediaViewFragmentCreated",
            "attachQuicksnapSaveOverlay",
            "attachEphemeralSaveOverlay",
            "registerAudienceRowMetaPacked",
            "bindAudiencePicker",
            "bindAudienceLoadMore",
            "attachSelectAllOverlay",
        ).forEach { methodName ->
            assertTrue(quicksnapText.contains(methodName), "MessengerQuicksnapHelpers missing $methodName")
        }

        // Strict static non-root hygiene check across ALL Messenger extension Java + patch Kotlin files
        val forbiddenTokens = listOf(
            "su -c",
            "/system/bin/su",
            "/sbin/su",
            "Runtime.getRuntime().exec",
            "ProcessBuilder",
            "de.robv.android",
            "lsposed",
            "magisk",
            "kernelsu",
        )
        val ktDir = File(root, "patches/src/main/kotlin/app/zaxor/patches/messenger")
        val allSources = javaDir.walkTopDown().filter { it.extension == "java" }.toList() +
            ktDir.walkTopDown().filter { it.extension == "kt" }.toList()
        assertTrue(allSources.size >= 50, "Expected >= 50 Messenger source files, found ${allSources.size}")
        for (file in allSources) {
            val contentLower = file.readText().lowercase()
            for (token in forbiddenTokens) {
                assertFalse(contentLower.contains(token.lowercase()), "Forbidden root/hook token '$token' found in ${file.name}")
            }
        }
    }
}
