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
import app.zaxor.patches.messenger.appearance.allowLandscapePatch
import app.zaxor.patches.messenger.appearance.amoledDarkThemePatch
import app.zaxor.patches.messenger.appearance.blurBehindMenusPatch
import app.zaxor.patches.messenger.appearance.customAppNamePatch
import app.zaxor.patches.messenger.appearance.customHomeHeaderPatch
import app.zaxor.patches.messenger.appearance.customLauncherIconPatch
import app.zaxor.patches.messenger.appearance.enableChatHeadsAndSplitScreenPatch
import app.zaxor.patches.messenger.appearance.hideStoriesTabPatch
import app.zaxor.patches.messenger.appearance.hideTabBadgesPatch
import app.zaxor.patches.messenger.appearance.hideTabLabelsPatch
import app.zaxor.patches.messenger.appearance.keepScreenAwakePatch
import app.zaxor.patches.messenger.appearance.liquidGlassTabBarPatch
import app.zaxor.patches.messenger.appearance.screenRefreshRatePatch
import app.zaxor.patches.messenger.appearance.showHiddenTabsPatch
import app.zaxor.patches.messenger.appearance.slideChatTransitionsPatch
import app.zaxor.patches.messenger.appearance.thinStoryRingsPatch
import app.zaxor.patches.messenger.appearance.useSystemEmojiPatch
import app.zaxor.patches.messenger.conversations.autoReplyPatch
import app.zaxor.patches.messenger.conversations.boldItalicTextPatch
import app.zaxor.patches.messenger.conversations.chatPreviewLongPressPatch
import app.zaxor.patches.messenger.conversations.disableDisappearingSwipePatch
import app.zaxor.patches.messenger.conversations.hideYourStoryOnSharePatch
import app.zaxor.patches.messenger.conversations.holdStoryAtEndPatch
import app.zaxor.patches.messenger.conversations.openLinksExternallyPatch
import app.zaxor.patches.messenger.conversations.playSoundInOpenChatPatch
import app.zaxor.patches.messenger.conversations.quicksnapSelectAllPatch
import app.zaxor.patches.messenger.conversations.typingInChatListPatch
import app.zaxor.patches.messenger.conversations.writeLongerNotesPatch
import app.zaxor.patches.messenger.declutter.hideAvatarStickersPatch
import app.zaxor.patches.messenger.declutter.hideCallGamesPatch
import app.zaxor.patches.messenger.declutter.hideChatMenuClutterPatch
import app.zaxor.patches.messenger.declutter.hideCreateStoryTilePatch
import app.zaxor.patches.messenger.declutter.hideFacebookButtonsPatch
import app.zaxor.patches.messenger.declutter.hideInboxSubtabsPatch
import app.zaxor.patches.messenger.declutter.hideInstantsButtonPatch
import app.zaxor.patches.messenger.declutter.hideMomentsReelsPatch
import app.zaxor.patches.messenger.declutter.hideNewMessageButtonPatch
import app.zaxor.patches.messenger.declutter.hideNotificationsTabPatch
import app.zaxor.patches.messenger.declutter.hidePeopleTabPatch
import app.zaxor.patches.messenger.declutter.hidePymkPatch
import app.zaxor.patches.messenger.declutter.hideRecentPhotoCardPatch
import app.zaxor.patches.messenger.declutter.hideSearchClutterPatch
import app.zaxor.patches.messenger.declutter.hideStoriesTrayPatch
import app.zaxor.patches.messenger.declutter.hideViewProfileButtonPatch
import app.zaxor.patches.messenger.declutter.keepSearchBarPatch
import app.zaxor.patches.messenger.declutter.restoreOldEmojiDrawerPatch
import app.zaxor.patches.messenger.media.changePhotosPickerPackagePatch
import app.zaxor.patches.messenger.media.customChatSoundsPatch
import app.zaxor.patches.messenger.media.fixChatHeadVideoPatch
import app.zaxor.patches.messenger.media.fixPhotosPickerPatch
import app.zaxor.patches.messenger.media.fixXheAudioVideoPatch
import app.zaxor.patches.messenger.media.offerViewOnceEverywherePatch
import app.zaxor.patches.messenger.media.originalPhotoQualityPatch
import app.zaxor.patches.messenger.media.originalVideoPassthroughPatch
import app.zaxor.patches.messenger.media.pastePhotoToComposerPatch
import app.zaxor.patches.messenger.media.saveAnyStoryPatch
import app.zaxor.patches.messenger.media.saveQuicksnapViewOncePatch
import app.zaxor.patches.messenger.media.saveVoiceMessagesPatch
import app.zaxor.patches.messenger.privacy.allowScreenshotsPatch
import app.zaxor.patches.messenger.privacy.anonymousStoriesPatch
import app.zaxor.patches.messenger.privacy.appearOfflinePatch
import app.zaxor.patches.messenger.privacy.blockMetaAiChatsPatch
import app.zaxor.patches.messenger.privacy.confirmBeforeCallPatch
import app.zaxor.patches.messenger.privacy.confirmBeforeStrangersPatch
import app.zaxor.patches.messenger.privacy.hideBlockedPicturesPatch
import app.zaxor.patches.messenger.privacy.hideCallButtonsPatch
import app.zaxor.patches.messenger.privacy.hideDeliveryReceiptsPatch
import app.zaxor.patches.messenger.privacy.hideKeywordMessagesPatch
import app.zaxor.patches.messenger.privacy.hideReadReceiptsPatch
import app.zaxor.patches.messenger.privacy.hideTypingIndicatorPatch
import app.zaxor.patches.messenger.privacy.keepUnsentMessagesPatch
import app.zaxor.patches.messenger.privacy.localReadStatePatch
import app.zaxor.patches.messenger.privacy.messageLogPatch
import app.zaxor.patches.messenger.privacy.notifyRestrictedChatsPatch
import app.zaxor.patches.messenger.privacy.quicksnapViewOnceReplayPatch
import app.zaxor.patches.messenger.privacy.quietIncomingCallsPatch
import app.zaxor.patches.messenger.privacy.secureChatPatch
import app.zaxor.patches.messenger.privacy.showRecoveryCodePatch
import app.zaxor.patches.messenger.privacy.stopNearbyScansPatch
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.setup.cloneCompatPatch
import app.zaxor.patches.messenger.setup.installBesideMetaAppsPatch
import app.zaxor.patches.messenger.setup.keepChatPopupsPatch
import app.zaxor.patches.messenger.setup.restoreTrustPatch
import app.zaxor.patches.messenger.setup.skipPasskeyLoginPatch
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
        skipPasskeyLoginPatch,
        keepChatPopupsPatch,
        cloneCompatPatch,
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
        blockMetaAiChatsPatch,
        stopNearbyScansPatch,
        quietIncomingCallsPatch,
        notifyRestrictedChatsPatch,
        hideBlockedPicturesPatch,
        showRecoveryCodePatch,
        hideKeywordMessagesPatch,
        confirmBeforeStrangersPatch,
        hideCallButtonsPatch,
        confirmBeforeCallPatch,
        localReadStatePatch,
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
        hideRecentPhotoCardPatch,
        hideInstantsButtonPatch,
        hideCreateStoryTilePatch,
        hideCallGamesPatch,
        hideNewMessageButtonPatch,
        hideViewProfileButtonPatch,
        hideSearchClutterPatch,
        keepSearchBarPatch,
        restoreOldEmojiDrawerPatch,
        originalPhotoQualityPatch,
        originalVideoPassthroughPatch,
        fixXheAudioVideoPatch,
        fixChatHeadVideoPatch,
        changePhotosPickerPackagePatch,
        fixPhotosPickerPatch,
        saveQuicksnapViewOncePatch,
        saveAnyStoryPatch,
        saveVoiceMessagesPatch,
        offerViewOnceEverywherePatch,
        pastePhotoToComposerPatch,
        customChatSoundsPatch,
        openLinksExternallyPatch,
        disableDisappearingSwipePatch,
        writeLongerNotesPatch,
        holdStoryAtEndPatch,
        playSoundInOpenChatPatch,
        quicksnapSelectAllPatch,
        typingInChatListPatch,
        chatPreviewLongPressPatch,
        boldItalicTextPatch,
        autoReplyPatch,
        hideYourStoryOnSharePatch,
        amoledDarkThemePatch,
        liquidGlassTabBarPatch,
        enableChatHeadsAndSplitScreenPatch,
        keepScreenAwakePatch,
        customAppNamePatch,
        hideStoriesTabPatch,
        showHiddenTabsPatch,
        hideTabLabelsPatch,
        hideTabBadgesPatch,
        useSystemEmojiPatch,
        allowLandscapePatch,
        screenRefreshRatePatch,
        blurBehindMenusPatch,
        slideChatTransitionsPatch,
        thinStoryRingsPatch,
        customHomeHeaderPatch,
        customLauncherIconPatch,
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
    fun `all 96 Messenger patches have unique names and target com_facebook_orca`() {
        assertEquals(96, allPatches.size)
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
            MessengerFeatureId.SKIP_PASSKEY_LOGIN,
            MessengerFeatureId.KEEP_CHAT_POPUPS,
            MessengerFeatureId.CLONE_COMPAT,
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
            MessengerFeatureId.BLOCK_META_AI_CHATS,
            MessengerFeatureId.STOP_NEARBY_SCANS,
            MessengerFeatureId.QUIET_INCOMING_CALLS,
            MessengerFeatureId.NOTIFY_RESTRICTED_CHATS,
            MessengerFeatureId.HIDE_BLOCKED_PICTURES,
            MessengerFeatureId.SHOW_RECOVERY_CODE,
            MessengerFeatureId.HIDE_KEYWORD_MESSAGES,
            MessengerFeatureId.CONFIRM_BEFORE_STRANGERS,
            MessengerFeatureId.HIDE_CALL_BUTTONS,
            MessengerFeatureId.CONFIRM_BEFORE_CALL,
            MessengerFeatureId.LOCAL_READ_STATE,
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
            MessengerFeatureId.HIDE_RECENT_PHOTO_CARD,
            MessengerFeatureId.HIDE_INSTANTS_BUTTON,
            MessengerFeatureId.HIDE_CREATE_STORY_TILE,
            MessengerFeatureId.HIDE_CALL_GAMES,
            MessengerFeatureId.HIDE_NEW_MESSAGE_BUTTON,
            MessengerFeatureId.HIDE_VIEW_PROFILE_BUTTON,
            MessengerFeatureId.HIDE_SEARCH_CLUTTER,
            MessengerFeatureId.KEEP_SEARCH_BAR,
            MessengerFeatureId.RESTORE_OLD_EMOJI_DRAWER,
            MessengerFeatureId.ORIGINAL_PHOTO_QUALITY,
            MessengerFeatureId.ORIGINAL_VIDEO_PASSTHROUGH,
            MessengerFeatureId.FIX_XHE_AUDIO_VIDEO,
            MessengerFeatureId.FIX_CHAT_HEAD_VIDEO,
            MessengerFeatureId.CHANGE_PHOTOS_PICKER_PACKAGE,
            MessengerFeatureId.FIX_PHOTOS_PICKER,
            MessengerFeatureId.SAVE_QUICKSNAP_VIEWONCE,
            MessengerFeatureId.SAVE_ANY_STORY,
            MessengerFeatureId.SAVE_VOICE_MESSAGES,
            MessengerFeatureId.OFFER_VIEW_ONCE_EVERYWHERE,
            MessengerFeatureId.PASTE_PHOTO_TO_COMPOSER,
            MessengerFeatureId.CUSTOM_CHAT_SOUNDS,
            MessengerFeatureId.OPEN_LINKS_EXTERNALLY,
            MessengerFeatureId.DISABLE_DISAPPEARING_SWIPE,
            MessengerFeatureId.WRITE_LONGER_NOTES,
            MessengerFeatureId.HOLD_STORY_AT_END,
            MessengerFeatureId.OPEN_CHAT_SOUND,
            MessengerFeatureId.QUICKSNAP_SELECT_ALL,
            MessengerFeatureId.TYPING_IN_CHAT_LIST,
            MessengerFeatureId.CHAT_PREVIEW_LONG_PRESS,
            MessengerFeatureId.BOLD_ITALIC_TEXT,
            MessengerFeatureId.AUTO_REPLY,
            MessengerFeatureId.HIDE_YOUR_STORY_ON_SHARE,
            MessengerFeatureId.AMOLED_DARK_THEME,
            MessengerFeatureId.LIQUID_GLASS_TAB_BAR,
            MessengerFeatureId.ENABLE_CHAT_HEADS_SPLIT,
            MessengerFeatureId.KEEP_SCREEN_AWAKE,
            MessengerFeatureId.CUSTOM_APP_NAME,
            MessengerFeatureId.HIDE_STORIES_TAB,
            MessengerFeatureId.SHOW_HIDDEN_TABS,
            MessengerFeatureId.HIDE_TAB_LABELS,
            MessengerFeatureId.HIDE_TAB_BADGES,
            MessengerFeatureId.USE_SYSTEM_EMOJI,
            MessengerFeatureId.ALLOW_LANDSCAPE,
            MessengerFeatureId.SCREEN_REFRESH_RATE,
            MessengerFeatureId.BLUR_BEHIND_MENUS,
            MessengerFeatureId.SLIDE_CHAT_TRANSITIONS,
            MessengerFeatureId.THIN_STORY_RINGS,
            MessengerFeatureId.CUSTOM_HOME_HEADER,
            MessengerFeatureId.CUSTOM_LAUNCHER_ICON,
            MessengerFeatureId.BLOCK_ANALYTICS,
            MessengerFeatureId.BLOCK_AD_DWELL_TRACKING,
            MessengerFeatureId.BLOCK_MQTT_PHONEID,
            MessengerFeatureId.SPOOF_PACKAGE_VERSION,
        )
        assertEquals(95, kotlinIds.size)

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
            "MessengerCloneCompat.java",
            "MessengerVoiceAndStoryHelpers.java",
            "MessengerPrivacySafetyHelpers.java",
            "MessengerAppearanceNavHelpers.java",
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

        val voiceText = File(javaDir, "MessengerVoiceAndStoryHelpers.java").readText()
        listOf(
            "isSaveAnyStoryEnabled",
            "shouldOfferViewOnce",
            "shouldKeepShareStory",
            "filterStorySection",
            "shouldEnableStoryShareTarget",
            "shouldHideRecentMedia",
            "onVoicePlayed",
            "onChatViewCreated",
            "onPhotoPasted",
            "openRawSound",
            "shouldForceChatHeadsOnly",
            "overrideNativeBubbleRollout",
            "adjustBubbleScreenHeight",
        ).forEach { assertTrue(voiceText.contains(it), "MessengerVoiceAndStoryHelpers missing $it") }

        val privText = File(javaDir, "MessengerPrivacySafetyHelpers.java").readText()
        listOf(
            "shouldSkipPasskeyLogin",
            "shouldStopNearbyScans",
            "filterWifiSsid",
            "filterWifiBssid",
            "shouldKeepChatsChannel",
            "shouldRaiseChatsChannel",
            "shouldShowRecoveryCodeRow",
            "remapNotificationFolder",
            "shouldQuietIncomingCalls",
            "filterAllowCallAlert",
            "quietCallNotification",
            "filterBlockedListPicture",
            "filterAiSearchHint",
            "shouldHideAiMentionsOrCommands",
            "filterAiMentionState",
            "shouldBlockAiChat",
            "maskHiddenWords",
            "onIncomingNotificationMessage",
            "shouldDropNotification",
            "holdStrangerSend",
            "filterCallButtonsFromList",
            "wrapCallButtonConfirm",
            "clearThreadLocallyRead",
            "overrideThreadUnread",
            "interceptMarkThreads",
            "adjustUnreadBadgeCount",
        ).forEach { assertTrue(privText.contains(it), "MessengerPrivacySafetyHelpers missing $it") }

        val appNavText = File(javaDir, "MessengerAppearanceNavHelpers.java").readText()
        listOf(
            "filterAndInjectTabs",
            "shouldShowMenuTab",
            "filterTabLabel",
            "shouldHideTabBadge",
            "filterFacebookTabBadge",
            "recordMetaEmojiFontFile",
            "resolveEmojiTypeface",
            "filterEmojiSnippet",
            "filterPortraitLock",
            "filterMediaOrientation",
            "applyRefreshRate",
            "onDialogStarted",
            "onReactionsBarCreated",
            "createSlideAnimation",
            "registerStoryRingDrawable",
            "drawStoryRingArc",
            "dressHomeHeaderDrawable",
            "overrideTypingInChatList",
            "overrideChatPreviewFlag",
            "overrideChatPreviewColdFlag",
            "previewHeight",
            "previewLeast",
            "attachPreviewScrollForwarder",
            "onTextFieldSelected",
            "shouldHideInstantsButton",
            "filterCreateStoryTile",
            "shouldHideCallGames",
            "shouldKeepSearchBar",
            "filterRedesignedEmojiDrawer",
            "filterEmojiSearchMode",
            "filterViewProfileAction",
            "filterSearchSectionItems",
            "filterPymkSearchList",
        ).forEach { assertTrue(appNavText.contains(it), "MessengerAppearanceNavHelpers missing $it") }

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
        assertTrue(allSources.size >= 100, "Expected >= 100 Messenger source files, found ${allSources.size}")
        for (file in allSources) {
            val contentLower = file.readText().lowercase()
            for (token in forbiddenTokens) {
                assertFalse(contentLower.contains(token.lowercase()), "Forbidden root/hook token '$token' found in ${file.name}")
            }
        }
    }
}
