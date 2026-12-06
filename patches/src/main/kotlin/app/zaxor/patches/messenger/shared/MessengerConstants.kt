// patches/src/main/kotlin/app/zaxor/patches/messenger/shared/MessengerConstants.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Messenger compatibility metadata & feature IDs

package app.zaxor.patches.messenger.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor

object MessengerConstants {
    const val PACKAGE_NAME = "com.facebook.orca"
    const val EXTENSION_FILE = "extensions/messenger.mpe"

    const val CATEGORY_SETUP = "Setup & Coexistence"
    const val CATEGORY_SETTINGS = "Settings"
    const val CATEGORY_PRIVACY = "Privacy & Ghost Mode"
    const val CATEGORY_ADS_AI = "Ads & Meta AI"
    const val CATEGORY_DECLUTTER = "Inbox & Tab Declutter"
    const val CATEGORY_MEDIA = "Media & Picker"
    const val CATEGORY_CONVERSATIONS = "Conversations & UX"
    const val CATEGORY_APPEARANCE = "Appearance & UX"
    const val CATEGORY_TRACKING = "Tracking & System"

    const val EXTENSION_PREFIX = "Lapp/zaxor/extension/messenger/"
    const val RUNTIME_CLASS = "${EXTENSION_PREFIX}MessengerRuntime;"
    const val SETTINGS_CLASS = "${EXTENSION_PREFIX}MessengerSettings;"
    const val SIGNATURE_CLASS = "${EXTENSION_PREFIX}MessengerSignature;"
    const val MESSAGE_LOG_CLASS = "${EXTENSION_PREFIX}MessengerMessageLog;"
    const val MEDIA_CLASS = "${EXTENSION_PREFIX}MessengerMediaHelpers;"
    const val QUICKSNAP_CLASS = "${EXTENSION_PREFIX}MessengerQuicksnapHelpers;"
    const val CLONE_COMPAT_CLASS = "${EXTENSION_PREFIX}MessengerCloneCompat;"
    const val VOICE_STORY_CLASS = "${EXTENSION_PREFIX}MessengerVoiceAndStoryHelpers;"
    const val PRIVACY_SAFETY_CLASS = "${EXTENSION_PREFIX}MessengerPrivacySafetyHelpers;"
    const val APPEARANCE_NAV_CLASS = "${EXTENSION_PREFIX}MessengerAppearanceNavHelpers;"
    const val SETTINGS_ACTIVITY_NAME = "app.zaxor.extension.messenger.MessengerSettingsActivity"

    const val APP_CLASS = "Lcom/facebook/messenger/app/MessengerApplication;"
    const val COMPONENT_FACTORY_CLASS = "Lcom/facebook/common/appcomponentfactory/m4a/M4aAppComponentFactory;"
    const val MAIN_ACTIVITY_CLASS = "Lcom/facebook/messenger/neue/MainActivity;"
    const val SETTINGS_HOST_ACTIVITY_CLASS = "Lcom/facebook/messaging/settings/mesettings/surface/MessengerMePreferenceActivity;"
    const val MEDIA_VIEW_FRAGMENT_CLASS = "Lcom/facebook/messaging/media/viewer/fragment/mediaview/MediaViewFragment;"
    const val QUICKSNAP_VIEWER_FRAGMENT_CLASS = "Lcom/facebook/messaging/quicksnap/consumption/viewer/MsgrQuicksnapViewerFragment;"
    const val EPHEMERAL_VIEWER_FRAGMENT_CLASS = "Lcom/facebook/messaging/media/ephemeralmedia/viewer/EphemeralMediaViewerFragment;"
    const val QUICKSNAP_AUDIENCE_PICKER_CLASS = "Lcom/facebook/messaging/quicksnap/creation/audience/ui/fragment/MsgrQuicksnapAudiencePickerFragment;"
    const val QUICKSNAP_LIST_EDITOR_CLASS = "Lcom/facebook/messaging/quicksnap/creation/audiencedial/listeditor/ui/MsgrQuicksnapListEditorFragment;"
    const val QUICKSNAP_CONSUMPTION_REPO_CLASS = "Lcom/facebook/messaging/quicksnap/repository/consumption/MsgrQuicksnapConsumptionRepositoryImpl;"
    const val FB_USER_SESSION = "Lcom/facebook/auth/usersession/FbUserSession;"
    const val THREAD_KEY_TYPE = "Lcom/facebook/messaging/model/threadkey/ThreadKey;"
    const val THREAD_SUMMARY_TYPE = "Lcom/facebook/messaging/model/threads/ThreadSummary;"
    const val MESSAGE_TYPE = "Lcom/facebook/messaging/model/messages/Message;"
    const val SECRET_STRING_TYPE = "Lcom/facebook/secure/secrettypes/SecretString;"
    const val IMMUTABLE_LIST = "Lcom/google/common/collect/ImmutableList;"
    const val MEDIA_TRANSCODER = "Lcom/facebook/msys/mci/transcoder/DefaultMediaTranscoder;"

    const val META_CERT_SHA256_API33 =
        "911d604446084ca7f4760b775bfc160fa8702441240a7258645d7a72c4312d27"
    const val META_CERT_SHA256_LEGACY =
        "e3f9e1e0cf99d0e56a055ba65e241b3399f7cea524326b0cdd6ec1327ed0fdc1"

    val COMPATIBILITY_MESSENGER = Compatibility(
        name = "Messenger",
        packageName = PACKAGE_NAME,
        description = "Meta Messenger with Zaxor X0R non-root privacy, ad/Meta AI removal, media quality, declutter, tracking blockers, and bilingual control hub.",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x0A66FF,
        formFactor = FormFactor.MOBILE,
        signatures = setOf(META_CERT_SHA256_API33, META_CERT_SHA256_LEGACY),
        targets = listOf(
            AppTarget(version = "589.0.0.118.98", minSdk = 28),
            AppTarget(version = "588.1.0.66.98", minSdk = 28),
            AppTarget(version = null, isExperimental = true, minSdk = 28),
        ),
    )
}

/**
 * Feature IDs synced 1:1 with Java {@code MessengerPatchFeature} (enforced by {@code MessengerExtensionSyncTest}).
 */
internal object MessengerFeatureId {
    const val INSTALL_BESIDE_META_APPS = "install_beside_meta_apps"
    const val RESTORE_TRUST = "restore_trust"
    const val SKIP_PASSKEY_LOGIN = "skip_passkey_login"
    const val KEEP_CHAT_POPUPS = "keep_chat_popups"
    const val CLONE_COMPAT = "clone_compat"

    const val HIDE_READ_RECEIPTS = "hide_read_receipts"
    const val HIDE_DELIVERY_RECEIPTS = "hide_delivery_receipts"
    const val HIDE_TYPING_INDICATOR = "hide_typing_indicator"
    const val APPEAR_OFFLINE = "appear_offline"
    const val ANONYMOUS_STORIES = "anonymous_stories"
    const val QUICKSNAP_VIEWONCE_REPLAY = "quicksnap_viewonce_replay"
    const val KEEP_UNSENT_MESSAGES = "keep_unsent_messages"
    const val MESSAGE_LOG = "message_log"
    const val ALLOW_SCREENSHOTS = "allow_screenshots"
    const val SECURE_CHAT = "secure_chat"
    const val BLOCK_META_AI_CHATS = "block_meta_ai_chats"
    const val STOP_NEARBY_SCANS = "stop_nearby_scans"
    const val QUIET_INCOMING_CALLS = "quiet_incoming_calls"
    const val NOTIFY_RESTRICTED_CHATS = "notify_restricted_chats"
    const val HIDE_BLOCKED_PICTURES = "hide_blocked_pictures"
    const val SHOW_RECOVERY_CODE = "show_recovery_code"
    const val HIDE_KEYWORD_MESSAGES = "hide_keyword_messages"
    const val CONFIRM_BEFORE_STRANGERS = "confirm_before_strangers"
    const val HIDE_CALL_BUTTONS = "hide_call_buttons"
    const val CONFIRM_BEFORE_CALL = "confirm_before_call"
    const val LOCAL_READ_STATE = "local_read_state"

    const val HIDE_INBOX_ADS = "hide_inbox_ads"
    const val REMOVE_META_AI = "remove_meta_ai"
    const val HIDE_AI_SUMMARIES = "hide_ai_summaries"
    const val HIDE_AI_STICKERS = "hide_ai_stickers"
    const val HIDE_PROMOTIONS = "hide_promotions"
    const val HIDE_BUSINESS_PROMPTS = "hide_business_prompts"
    const val HIDE_GROWTH_PROMPTS = "hide_growth_prompts"

    const val HIDE_STORIES_TRAY = "hide_stories_tray"
    const val HIDE_INBOX_SUBTABS = "hide_inbox_subtabs"
    const val HIDE_PYMK = "hide_pymk"
    const val HIDE_FACEBOOK_BUTTONS = "hide_facebook_buttons"
    const val HIDE_PEOPLE_TAB = "hide_people_tab"
    const val HIDE_NOTIFICATIONS_TAB = "hide_notifications_tab"
    const val HIDE_MOMENTS_REELS = "hide_moments_reels"
    const val HIDE_AVATAR_STICKERS = "hide_avatar_stickers"
    const val HIDE_CHAT_MENU_CLUTTER = "hide_chat_menu_clutter"
    const val HIDE_RECENT_PHOTO_CARD = "hide_recent_photo_card"
    const val HIDE_INSTANTS_BUTTON = "hide_instants_button"
    const val HIDE_CREATE_STORY_TILE = "hide_create_story_tile"
    const val HIDE_CALL_GAMES = "hide_call_games"
    const val HIDE_NEW_MESSAGE_BUTTON = "hide_new_message_button"
    const val HIDE_VIEW_PROFILE_BUTTON = "hide_view_profile_button"
    const val HIDE_SEARCH_CLUTTER = "hide_search_clutter"
    const val KEEP_SEARCH_BAR = "keep_search_bar"
    const val RESTORE_OLD_EMOJI_DRAWER = "restore_old_emoji_drawer"

    const val ORIGINAL_PHOTO_QUALITY = "original_photo_quality"
    const val ORIGINAL_VIDEO_PASSTHROUGH = "original_video_passthrough"
    const val FIX_XHE_AUDIO_VIDEO = "fix_xhe_audio_video"
    const val FIX_CHAT_HEAD_VIDEO = "fix_chat_head_video"
    const val CHANGE_PHOTOS_PICKER_PACKAGE = "change_photos_picker_package"
    const val FIX_PHOTOS_PICKER = "fix_photos_picker"
    const val SAVE_QUICKSNAP_VIEWONCE = "save_quicksnap_viewonce"
    const val SAVE_ANY_STORY = "save_any_story"
    const val SAVE_VOICE_MESSAGES = "save_voice_messages"
    const val OFFER_VIEW_ONCE_EVERYWHERE = "offer_view_once_everywhere"
    const val PASTE_PHOTO_TO_COMPOSER = "paste_photo_to_composer"
    const val CUSTOM_CHAT_SOUNDS = "custom_chat_sounds"

    const val OPEN_LINKS_EXTERNALLY = "open_links_externally"
    const val DISABLE_DISAPPEARING_SWIPE = "disable_disappearing_swipe"
    const val WRITE_LONGER_NOTES = "write_longer_notes"
    const val HOLD_STORY_AT_END = "hold_story_at_end"
    const val OPEN_CHAT_SOUND = "open_chat_sound"
    const val QUICKSNAP_SELECT_ALL = "quicksnap_select_all"
    const val TYPING_IN_CHAT_LIST = "typing_in_chat_list"
    const val CHAT_PREVIEW_LONG_PRESS = "chat_preview_long_press"
    const val BOLD_ITALIC_TEXT = "bold_italic_text"
    const val AUTO_REPLY = "auto_reply"
    const val HIDE_YOUR_STORY_ON_SHARE = "hide_your_story_on_share"

    const val AMOLED_DARK_THEME = "amoled_dark_theme"
    const val LIQUID_GLASS_TAB_BAR = "liquid_glass_tab_bar"
    const val ENABLE_CHAT_HEADS_SPLIT = "enable_chat_heads_split"
    const val KEEP_SCREEN_AWAKE = "keep_screen_awake"
    const val CUSTOM_APP_NAME = "custom_app_name"
    const val HIDE_STORIES_TAB = "hide_stories_tab"
    const val SHOW_HIDDEN_TABS = "show_hidden_tabs"
    const val HIDE_TAB_LABELS = "hide_tab_labels"
    const val HIDE_TAB_BADGES = "hide_tab_badges"
    const val USE_SYSTEM_EMOJI = "use_system_emoji"
    const val ALLOW_LANDSCAPE = "allow_landscape"
    const val SCREEN_REFRESH_RATE = "screen_refresh_rate"
    const val BLUR_BEHIND_MENUS = "blur_behind_menus"
    const val SLIDE_CHAT_TRANSITIONS = "slide_chat_transitions"
    const val THIN_STORY_RINGS = "thin_story_rings"
    const val CUSTOM_HOME_HEADER = "custom_home_header"
    const val CUSTOM_LAUNCHER_ICON = "custom_launcher_icon"

    const val BLOCK_ANALYTICS = "block_analytics"
    const val BLOCK_AD_DWELL_TRACKING = "block_ad_dwell_tracking"
    const val BLOCK_MQTT_PHONEID = "block_mqtt_phoneid"
    const val SPOOF_PACKAGE_VERSION = "spoof_package_version"
}
