// patches/src/main/kotlin/app/zaxor/patches/instagram/shared/InstagramConstants.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Instagram X0R compatibility metadata & 101 feature IDs

package app.zaxor.patches.instagram.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor

object InstagramConstants {
    const val PACKAGE_NAME = "com.instagram.android"
    const val EXTENSION_FILE = "extensions/instagram.mpe"

    const val CATEGORY_SETUP = "Setup & Coexistence"
    const val CATEGORY_SETTINGS = "Settings & Power Tools"
    const val CATEGORY_PRIVACY = "Privacy & Ghost Mode"
    const val CATEGORY_ADS_AI = "Ads & Meta AI"
    const val CATEGORY_FEED = "Feed & Distraction-Free"
    const val CATEGORY_REELS = "Reels Controls"
    const val CATEGORY_STORIES = "Stories Controls"
    const val CATEGORY_DM = "Direct Messages"
    const val CATEGORY_MEDIA = "Media, Instants & Creation"
    const val CATEGORY_APPEARANCE = "Appearance & Display"
    const val CATEGORY_TRACKING = "Telemetry & System"

    const val EXTENSION_PREFIX = "Lapp/zaxor/extension/instagram/"
    const val RUNTIME_CLASS = "${EXTENSION_PREFIX}InstagramRuntime;"
    const val SETTINGS_CLASS = "${EXTENSION_PREFIX}InstagramSettings;"
    const val SIGNATURE_CLASS = "${EXTENSION_PREFIX}InstagramSignature;"
    const val NETWORK_FEED_CLASS = "${EXTENSION_PREFIX}InstagramNetworkAndFeedHelpers;"
    const val PRIVACY_DM_CLASS = "${EXTENSION_PREFIX}InstagramPrivacyAndDmHelpers;"
    const val MEDIA_CLASS = "${EXTENSION_PREFIX}InstagramMediaAndCreationHelpers;"
    const val APPEARANCE_CLASS = "${EXTENSION_PREFIX}InstagramAppearanceAndSystemHelpers;"
    const val INTERACTION_GUARDS_CLASS = "${EXTENSION_PREFIX}InstagramInteractionGuards;"
    const val SUPERSET_HOOKS_CLASS = "${EXTENSION_PREFIX}InstagramSupersetHooks;"
    const val WAVE_O_DM_PROFILE_CLASS = "${EXTENSION_PREFIX}InstagramWaveODmProfileHelpers;"
    const val WAVE_O_FEED_COMMENTS_CLASS = "${EXTENSION_PREFIX}InstagramWaveOFeedCommentsHelpers;"
    const val WAVE_O_PLAYBACK_STORIES_CLASS = "${EXTENSION_PREFIX}InstagramWaveOPlaybackStoriesHelpers;"
    const val WAVE_O_SYSTEM_INNOVATIONS_CLASS = "${EXTENSION_PREFIX}InstagramWaveOSystemInnovationsHelpers;"
    const val WAVE_V_HELPERS_CLASS = "${EXTENSION_PREFIX}InstagramWaveVHelpers;"

    const val SETTINGS_ACTIVITY_NAME = "app.zaxor.extension.instagram.InstagramSettingsActivity"

    const val APP_CLASS = "Lcom/instagram/app/InstagramAppShell;"
    const val COMPONENT_FACTORY_CLASS = "Lcom/instagram/process/instagram/Ig4aAppComponentFactory;"
    const val MAIN_ACTIVITY_CLASS = "Lcom/instagram/mainactivity/InstagramMainActivity;"
    const val TIGON_SERVICE_LAYER = "Lcom/instagram/api/tigon/TigonServiceLayer;"
    const val USER_SESSION = "Lcom/instagram/common/session/UserSession;"
    const val MEDIA_CLASS_IG = "Lcom/instagram/feed/media/Media;"
    const val USER_CLASS_IG = "Lcom/instagram/user/model/User;"
    const val MEDIA_OPTION = "Lcom/instagram/feed/media/mediaoption/MediaOption\$Option;"
    const val FRAGMENT_ACTIVITY = "Landroidx/fragment/app/FragmentActivity;"
    const val BASE_PRISM_COLORS = "Lcom/instagram/compose/core/theme/BasePrismColors;"
    const val BASE_PRISM_COLORS_V2 = "Lcom/instagram/compose/core/theme/BasePrismColorsV2;"
    const val LIVE_TREE_JNI = "Lcom/instagram/pando/livetree/LiveTreeJNI;"

    // Verified official Meta signing certificates for com.instagram.android (apksigner verify --print-certs)
    const val IG_CERT_SHA256_ROTATED =
        "3a10c50c18ba937506c2875e9047be74f8fd8b86fae2ff9feaa50a81fcb4c014"
    const val IG_CERT_SHA256_LEGACY =
        "5f3e50f435583c9ae626302a71f7340044087a7e2c60adacfc254205a993e305"

    val COMPATIBILITY_INSTAGRAM = Compatibility(
        name = "Instagram",
        packageName = PACKAGE_NAME,
        description = "Instagram X0R — 264 non-root modular patches: Full Ghost Mode & Action Guard, Per-Chat Lock & Glass Chat, Chat Bubbles & Call Blocker, Verified MediaStore HD & Non-Ephemeral DM Media/Voice Downloads, Background Play & PiP, ABR Quality & Data Saver, Full-Quality & HDR Uploads, Full-Res Photo Loader, Chronological Following & Feed Type Pills, Reels Seek/Skip/Speed/Auto-Scroll/Scroll-Resume/Origin-Finder/Quick-Interest/Swipe-Profile/Letterbox-Blur, Ambient Backdrop, Non-Personalized Explore, Stories Seek/Speed/Priority/iOS Cards/Stable Bottom Bar, Chat Media Gallery & Hidden Requests Hider, Three-Dot Menu Customizer, Profile Count Hider, Immersive Bars, Custom Fonts/Emoji, Phone Layout, Meta AI Removal, Offline Bookmark Vault, OLED HUD Guard, Scheduled Quiet Hours, and Aurora X0R Global Control Hub.",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0xE1306C,
        formFactor = FormFactor.MOBILE,
        signatures = setOf(IG_CERT_SHA256_ROTATED, IG_CERT_SHA256_LEGACY),
        targets = listOf(
            AppTarget(version = "457.0.0.55.73", minSdk = 28),
            AppTarget(version = null, isExperimental = true, minSdk = 28),
        ),
    )
}

/**
 * All 263 Feature IDs synced 1:1 with Java {@code InstagramPatchFeature}
 * (enforced strictly by {@code InstagramExtensionSyncTest}).
 */
internal object InstagramFeatureId {
    // 1. Setup, Coexistence & Integrity (7)
    const val RESTORE_TRUST = "restore_trust"
    const val INSTALL_BESIDE_META_APPS = "install_beside_meta_apps"
    const val REMOVE_BUILD_EXPIRED_POPUP = "remove_build_expired_popup"
    const val DISABLE_PLAY_AUTO_UPDATES = "disable_play_auto_updates"
    const val CLONE_INSTAGRAM = "clone_instagram"
    const val GMSCORE_SUPPORT = "gmscore_support"
    const val CUSTOM_APP_NAME = "custom_app_name"
    const val TRANSLATED_START_X86 = "translated_start_x86"

    // 2. Power Tools & Diagnostics (4)
    const val UNLOCK_DEVELOPER_OPTIONS = "unlock_developer_options"
    const val MOBILECONFIG_OVERRIDE_ENGINE = "mobileconfig_override_engine"
    const val CLEAR_MEDIA_CACHE_TOOL = "clear_media_cache_tool"
    const val OFFLINE_USAGE_INSIGHTS = "offline_usage_insights"

    // 3. Privacy & Ghost Mode (16)
    const val GHOST_STORIES = "ghost_stories"
    const val GHOST_LIVE = "ghost_live"
    const val GHOST_DM_SEEN = "ghost_dm_seen"
    const val MARK_READ_AFTER_REPLY = "mark_read_after_reply"
    const val GHOST_TYPING = "ghost_typing"
    const val GHOST_ONLINE_STATUS = "ghost_online_status"
    const val GHOST_INSTANTS = "ghost_instants"
    const val GHOST_DM_VISUAL_MEDIA = "ghost_dm_visual_media"
    const val GHOST_FEED_HISTORY = "ghost_feed_history"
    const val BLOCK_SCREENSHOT_DETECTION = "block_screenshot_detection"
    const val ALLOW_SCREENSHOTS = "allow_screenshots"
    const val SANITIZE_SHARE_LINKS = "sanitize_share_links"
    const val CUSTOM_SHARING_DOMAIN = "custom_sharing_domain"
    const val OPEN_LINKS_EXTERNALLY = "open_links_externally"
    const val APP_BIOMETRIC_LOCK = "app_biometric_lock"
    const val APP_PROXY_ROUTER = "app_proxy_router"
    const val CONFIRM_BEFORE_FOLLOW = "confirm_before_follow"
    const val DONT_SAVE_RECENT_SEARCHES = "dont_save_recent_searches"
    const val HIDE_GALLERY_LOCATIONS = "hide_gallery_locations"
    const val GHOST_BLEND_VISITS = "ghost_blend_visits"

    // 4. Ads, Sponsorships & Meta AI (10)
    const val HIDE_FEED_ADS = "hide_feed_ads"
    const val HIDE_REELS_STORIES_ADS = "hide_reels_stories_ads"
    const val HIDE_SUGGESTED_POSTS = "hide_suggested_posts"
    const val HIDE_PAID_PARTNERSHIPS = "hide_paid_partnerships"
    const val HIDE_META_AI = "hide_meta_ai"
    const val HIDE_AI_LABELED_CONTENT = "hide_ai_labeled_content"
    const val HIDE_MADE_WITH_EDITS = "hide_made_with_edits"
    const val HIDE_AD_DATA_REMINDERS = "hide_ad_data_reminders"
    const val HIDE_SHOPPING_AND_PROMOS = "hide_shopping_and_promos"
    const val HIDE_NOTIFICATION_PROMPTS = "hide_notification_prompts"

    // 5. Feed, Home & Distraction-Free (8)
    const val LIMIT_FEED_TO_FOLLOWING = "limit_feed_to_following"
    const val HIDE_HOME_FEED = "hide_home_feed"
    const val HIDE_REELS_IN_FEED = "hide_reels_in_feed"
    const val HIDE_EXPLORE_GRID = "hide_explore_grid"
    const val HIDE_STORIES_TRAY = "hide_stories_tray"
    const val HIDE_SUGGESTED_STORIES = "hide_suggested_stories"
    const val HIDE_COMMENTS_EVERYWHERE = "hide_comments_everywhere"
    const val HIDE_LIKE_COUNTS = "hide_like_counts"
    const val DISABLE_DOUBLE_TAP_LIKE = "disable_double_tap_like"
    const val CONFIRM_BEFORE_LIKE = "confirm_before_like"
    const val STOP_SWIPE_TO_CREATE = "stop_swipe_to_create"
    const val HIDE_PROFILE_SUGGESTED_ACCOUNTS = "hide_profile_suggested_accounts"
    const val SKIP_COLLECTIONS_TRAY = "skip_collections_tray"
    const val KEEP_HOME_SCROLL_PLACE = "keep_home_scroll_place"

    // 6. Reels Controls (4)
    const val DISABLE_REELS_COMPLETELY = "disable_reels_completely"
    const val DISABLE_ENDLESS_REELS_SCROLL = "disable_endless_reels_scroll"
    const val KEEP_SCREEN_ON_VIDEO = "keep_screen_on_video"
    const val CONSCIOUS_SCROLL_GATE = "conscious_scroll_gate"
    const val STOP_VIDEO_LOOPING = "stop_video_looping"
    const val DISABLE_VIDEO_AUTOPLAY = "disable_video_autoplay"
    const val START_MEDIA_WITH_SOUND = "start_media_with_sound"

    // 7. Stories Controls (3)
    const val DISABLE_STORY_SWIPE_UP = "disable_story_swipe_up"
    const val STORY_MENTION_INDICATOR = "story_mention_indicator"
    const val DISABLE_HIGHLIGHTS = "disable_highlights"
    const val STOP_STORY_AUTO_ADVANCE = "stop_story_auto_advance"
    const val KEEP_STORIES_PLAYING_ON_ZOOM = "keep_stories_playing_on_zoom"

    // 8. Direct Messages & Chat (6)
    const val KEEP_DM_SCROLL_POSITION = "keep_dm_scroll_position"
    const val HIDE_NOTES_TRAY = "hide_notes_tray"
    const val DISABLE_DISAPPEARING_SWIPE = "disable_disappearing_swipe"
    const val MAKE_EPHEMERAL_PERMANENT = "make_ephemeral_permanent"
    const val HIDE_DM_SUGGESTED_ACCOUNTS = "hide_dm_suggested_accounts"
    const val CHAT_ONLY_MODE = "chat_only_mode"
    const val CONFIRM_BEFORE_CALL = "confirm_before_call"

    // 9. Media Download, Instants & Creation (7)
    const val DOWNLOAD_MEDIA_HD = "download_media_hd"
    const val SAVE_PROFILE_PICTURE = "save_profile_picture"
    const val SAVE_INSTANTS_MEDIA = "save_instants_media"
    const val EXTERNAL_DOWNLOADER_HANDOFF = "external_downloader_handoff"
    const val FULL_RESOLUTION_UPLOADS = "full_resolution_uploads"
    const val PRESERVE_POST_CAPTION = "preserve_post_caption"
    const val PASSIVE_FOLLOWER_TRACKER = "passive_follower_tracker"
    const val DOWNLOAD_DM_VOICE_AND_MEDIA = "download_dm_voice_and_media"
    const val STRIP_UPLOAD_EXIF_GPS = "strip_upload_exif_gps"
    const val PREFER_VP9_OVER_AV1 = "prefer_vp9_over_av1"

    // 10. Navigation, Appearance & Display (9)
    const val AMOLED_PURE_BLACK = "amoled_pure_black"
    const val ACCENT_COLOR_STUDIO = "accent_color_studio"
    const val LIQUID_GLASS_TAB_BAR = "liquid_glass_tab_bar"
    const val CUSTOMIZE_NAV_TABS = "customize_nav_tabs"
    const val FORCE_SDR_DISPLAY = "force_sdr_display"
    const val SCREEN_REFRESH_RATE = "screen_refresh_rate"
    const val AMOLED_NIGHT_DIMMER = "amoled_night_dimmer"
    const val CUSTOM_HOME_HEADER = "custom_home_header"
    const val HIDE_INSTAGRAM_POPUPS = "hide_instagram_popups"
    const val HIDE_PROFILE_THREADS_BUTTON = "hide_profile_threads_button"
    const val ALLOW_LANDSCAPE_SPLIT_SCREEN = "allow_landscape_split_screen"
    const val SHOW_FOLLOWS_YOU_BADGE = "show_follows_you_badge"
    const val VIDEO_TEXTURE_GLASS = "video_texture_glass"
    const val REMOVE_BOTTOM_SPACE = "remove_bottom_space"

    // 11. Telemetry, Notifications & System (5)
    const val BLOCK_TELEMETRY_TRACKERS = "block_telemetry_trackers"
    const val BLOCK_CRASH_DIAGNOSTICS = "block_crash_diagnostics"
    const val FORCE_NOTIFICATION_GROUPING = "force_notification_grouping"
    const val STOP_BACKGROUND_WAKEUPS = "stop_background_wakeups"
    const val HIDE_CLUTTER_UFI_BUTTONS = "hide_clutter_ufi_buttons"
    const val DISABLE_HAPTICS = "disable_haptics"
    const val DOUBLE_BACK_EXIT = "double_back_exit"
    const val FIX_NOTIFICATION_REGISTRATION_CRASH = "fix_notification_registration_crash"

    // 12. Wave M Superset Expansion (20)
    const val HIDE_INSTANTS = "hide_instants"
    const val INBOX_TABS = "inbox_tabs"
    const val SPLIT_NOTES_ROW = "split_notes_row"
    const val HIDE_KINDNESS_REMINDER = "hide_kindness_reminder"
    const val HIDE_PLUS_UPSELL = "hide_plus_upsell"
    const val SKIP_SETUP_POPUPS = "skip_setup_popups"
    const val LOOP_STORY = "loop_story"
    const val SMOOTH_STORY_OPEN = "smooth_story_open"
    const val SHOW_STORY_EXACT_TIME = "show_story_exact_time"
    const val PINCH_ZOOM_REELS = "pinch_zoom_reels"
    const val KEEP_REELS_TOP_BAR = "keep_reels_top_bar"
    const val HIDE_REEL_FAST_PLAY_LABEL = "hide_reel_fast_play_label"
    const val HIDE_ACTIVITY_BUBBLES = "hide_activity_bubbles"
    const val HIDE_PROFILE_NOTES = "hide_profile_notes"
    const val STOP_TAB_SWIPING = "stop_tab_swiping"
    const val OPEN_COMMENTS_NO_KEYBOARD = "open_comments_no_keyboard"
    const val KEEP_HOME_TOP_BAR = "keep_home_top_bar"
    const val BACK_LEAVES_HOME = "back_leaves_home"
    const val HIDE_FEED_AUDIO_ICON = "hide_feed_audio_icon"
    const val HIDE_COMMENT_EMOJI_ROW = "hide_comment_emoji_row"

    // 13. Wave O Direct Messages & Privacy Superset (15)
    const val CHAT_BUBBLES = "chat_bubbles"
    const val CALL_BLOCKER = "call_blocker"
    const val COPY_CHAT_BUTTON_LINKS = "copy_chat_button_links"
    const val BLOCK_GHOST_ACTIONS = "block_ghost_actions"
    const val GLASS_CHAT_AND_WALLPAPER = "glass_chat_and_wallpaper"
    const val CENTER_CHAT_HEADER = "center_chat_header"
    const val CHAT_HISTORY_TOOLS = "chat_history_tools"
    const val PER_CHAT_LOCK_AND_VAULT = "per_chat_lock_and_vault"
    const val SWIPE_CHAT_REELS = "swipe_chat_reels"
    const val PREVIEW_CHATS = "preview_chats"
    const val CUSTOMIZE_CHAT_COMPOSER = "customize_chat_composer"
    const val HIDE_INBOX_SEARCH_AND_COMPOSE = "hide_inbox_search_and_compose"
    const val MARK_VIEW_ONCE_MEDIA = "mark_view_once_media"
    const val SEND_KEYBOARD_GIFS = "send_keyboard_gifs"
    const val MANUAL_READ_AND_INBOX_TOOLS = "manual_read_and_inbox_tools"

    // 14. Wave O Feed, Explore & Comments Superset (25)
    const val START_HOME_ON_FOLLOWING = "start_home_on_following"
    const val FEED_VIDEO_SEEK_BAR = "feed_video_seek_bar"
    const val START_FEED_VIDEOS_WITH_SOUND = "start_feed_videos_with_sound"
    const val TAP_FEED_VIDEO_TO_PAUSE = "tap_feed_video_to_pause"
    const val HOLD_FEED_VIDEO_2X = "hold_feed_video_2x"
    const val WATCH_AGAIN_IN_FEED = "watch_again_in_feed"
    const val HOME_REELS_BELOW_NAME = "home_reels_below_name"
    const val FEED_AUTO_SCROLL = "feed_auto_scroll"
    const val LONG_PRESS_ZOOM = "long_press_zoom"
    const val CAROUSEL_ARROWS = "carousel_arrows"
    const val EXPAND_CAPTIONS = "expand_captions"
    const val HIDE_CAPTIONS = "hide_captions"
    const val SHOW_POST_EXACT_TIME = "show_post_exact_time"
    const val ROUNDED_POST_CORNERS = "rounded_post_corners"
    const val ASK_BEFORE_REFRESH = "ask_before_refresh"
    const val HIDE_BLOCKED_POSTS_NOW = "hide_blocked_posts_now"
    const val HIDE_FEED_FOLLOW_BUTTON = "hide_feed_follow_button"
    const val HIDE_HEADER_SUBTITLE_LINE = "hide_header_subtitle_line"
    const val GRANULAR_UFI_BUTTON_HIDER = "granular_ufi_button_hider"
    const val EXPLORE_AND_SEARCH_TOOLS = "explore_and_search_tools"
    const val COPY_AND_SAVE_COMMENTS = "copy_and_save_comments"
    const val AUTO_TRANSLATE_COMMENTS = "auto_translate_comments"
    const val HIDE_COMMENT_GIFS_AND_CLUTTER = "hide_comment_gifs_and_clutter"
    const val DISABLE_COMMENT_TAP_REPLY = "disable_comment_tap_reply"
    const val COMMENT_MEDIA_ZOOM_AND_BACK = "comment_media_zoom_and_back"

    // 15. Wave O Reels Superset (17)
    const val CLEAN_UP_REELS = "clean_up_reels"
    const val REEL_SEEK_BAR_ALWAYS = "reel_seek_bar_always"
    const val DOUBLE_TAP_SKIP_REELS = "double_tap_skip_reels"
    const val REEL_TAP_AND_VOLUME = "reel_tap_and_volume"
    const val KEEP_REEL_SPEED = "keep_reel_speed"
    const val KEEP_REELS_AUTO_SCROLL = "keep_reels_auto_scroll"
    const val CONTROL_REEL_ABOVE_COMMENTS = "control_reel_above_comments"
    const val SHOW_REEL_EXACT_TIME = "show_reel_exact_time"
    const val FILTER_BY_CAPTION_WORDS = "filter_by_caption_words"
    const val FILTER_REELS_BY_METRICS = "filter_reels_by_metrics"
    const val HIDE_LIVE_REELS = "hide_live_reels"
    const val HIDE_REELS_SUGGESTIONS = "hide_reels_suggestions"
    const val HIDE_SEEN_REELS = "hide_seen_reels"
    const val OPEN_REEL_LINKS_DIRECTLY = "open_reel_links_directly"
    const val KEEP_TAB_BAR_ON_REEL_NAV = "keep_tab_bar_on_reel_nav"
    const val REEL_SCREEN_SLEEP_ON_PAUSE = "reel_screen_sleep_on_pause"
    const val PAUSE_REELS_WATCH_HISTORY = "pause_reels_watch_history"

    // 16. Wave O Stories Superset (9)
    const val STORY_SEEK_BAR = "story_seek_bar"
    const val STORY_PLAYBACK_SPEED = "story_playback_speed"
    const val STORIES_PRIORITY = "stories_priority"
    const val FILTER_STORIES_BY_CATEGORY = "filter_stories_by_category"
    const val CUSTOMIZE_STORY_RINGS_AND_BAR = "customize_story_rings_and_bar"
    const val HIDE_STORY_FOLLOW_AND_REPLY_BOX = "hide_story_follow_and_reply_box"
    const val SAVED_POSTS_STORY_RINGS = "saved_posts_story_rings"
    const val IOS_SHARED_POST_STORY_CARD = "ios_shared_post_story_card"
    const val ARCHIVE_OWN_STORY_VIEWERS = "archive_own_story_viewers"

    // 17. Wave O Media, Playback & Profile Superset (16)
    const val BACKGROUND_PLAY_AND_PIP = "background_play_and_pip"
    const val DEFAULT_PLAYBACK_QUALITY = "default_playback_quality"
    const val MEDIA_DATA_SAVER = "media_data_saver"
    const val RESUME_LONG_VIDEOS = "resume_long_videos"
    const val UPLOAD_FULL_QUALITY_VIDEO = "upload_full_quality_video"
    const val KEEP_HDR_UPLOADS = "keep_hdr_uploads"
    const val FULL_RES_PHOTO_LOADER = "full_res_photo_loader"
    const val PROFILE_VIEWER_AND_COPY_TOOLS = "profile_viewer_and_copy_tools"
    const val PROFILE_GRID_JUMP_TO_DATE = "profile_grid_jump_to_date"
    const val PROFILE_POSTS_AS_LIST = "profile_posts_as_list"
    const val SORT_PROFILE_REELS = "sort_profile_reels"
    const val SAVED_TAB_AND_FAST_SCROLL = "saved_tab_and_fast_scroll"
    const val HIDE_PROFILE_CLUTTER = "hide_profile_clutter"
    const val SENT_FOLLOW_REQUESTS_TRACKER = "sent_follow_requests_tracker"
    const val SEARCH_BLOCKED_ACCOUNTS = "search_blocked_accounts"
    const val ACTIVITY_SELECT_ALL = "activity_select_all"

    // 18. Wave O Appearance, Meta AI & System Superset (16)
    const val FULL_SCREEN_IMMERSIVE_BARS = "full_screen_immersive_bars"
    const val TAB_BAR_LAYOUT_SWITCHER = "tab_bar_layout_switcher"
    const val CUSTOM_APP_FONT = "custom_app_font"
    const val CUSTOM_EMOJI_STYLE = "custom_emoji_style"
    const val FORCE_PHONE_LAYOUT = "force_phone_layout"
    const val HIDE_INSTAGRAM_SETTINGS_ROWS = "hide_instagram_settings_rows"
    const val HIDE_SHARE_SHEET_GROUPS_AND_CLUTTER = "hide_share_sheet_groups_and_clutter"
    const val HIDDEN_HOME_BACK_EXIT = "hidden_home_back_exit"
    const val STOP_OS_BACKGROUND_WAKEUPS = "stop_os_background_wakeups"
    const val AUTO_PRUNE_MEDIA_CACHE = "auto_prune_media_cache"
    const val SPOOF_LOCATION = "spoof_location"
    const val HIDE_APP_RATING_PROMPT = "hide_app_rating_prompt"
    const val STRIP_UNUSED_PERMISSIONS = "strip_unused_permissions"
    const val OPTIONAL_AR_SLIMMER = "optional_ar_slimmer"
    const val HIDE_META_AI_EXPANDED = "hide_meta_ai_expanded"
    const val RECOMMENDED_MC_PRESETS = "recommended_mc_presets"

    // 19. Wave O Original Innovations (14)
    const val ACCOUNT_WORKSPACES = "account_workspaces"
    const val FEED_TYPE_FILTER_PILLS = "feed_type_filter_pills"
    const val SCHEDULED_FOCUS_RULES = "scheduled_focus_rules"
    const val OLED_HUD_GUARD = "oled_hud_guard"
    const val CAROUSEL_GRID_AND_BATCH_SAVE = "carousel_grid_and_batch_save"
    const val REELS_GESTURE_STUDIO = "reels_gesture_studio"
    const val ACCESSIBILITY_ALT_TEXT_READER = "accessibility_alt_text_reader"
    const val OFFLINE_BOOKMARK_VAULT = "offline_bookmark_vault"
    const val OWN_STORY_LIKE_HISTORY = "own_story_like_history"
    const val DM_QUICK_TEMPLATES = "dm_quick_templates"
    const val STORAGE_BREAKDOWN_CLEANER = "storage_breakdown_cleaner"
    const val THERMAL_BATTERY_MEDIA_GUARD = "thermal_battery_media_guard"
    const val CAPTION_LINK_EXTRACTOR = "caption_link_extractor"
    const val HOOK_HEALTH_TELEMETRY_LOCAL = "hook_health_telemetry_local"

    // 20. Wave P Fresh Upstream Sync & Original Ergonomics (8)
    const val REELS_NO_LONG_PRESS_MENU = "reels_no_long_press_menu"
    const val REELS_START_ON_FOLLOWING = "reels_start_on_following"
    const val REELS_DONT_SUGGEST_ACCOUNT = "reels_dont_suggest_account"
    const val VIDEO_ENDED_REPLAY_BUTTON = "video_ended_replay_button"
    const val SEARCH_DATE_FILTER_BUTTON = "search_date_filter_button"
    const val HIDE_RECENT_STORIES_IN_SEARCH = "hide_recent_stories_in_search"
    const val REEL_ACCENT_CAPTION_TINT = "reel_accent_caption_tint"
    const val SAVE_DM_CHAT_MEDIA_GUARD = "save_dm_chat_media_guard"

    // 21. Wave V Upstream Reclamation & Ergonomics (16)
    const val AMBIENT_LIGHT_BACKDROP = "ambient_light_backdrop"
    const val BLUR_REELS_LETTERBOX_BARS = "blur_reels_letterbox_bars"
    const val HIDE_PROFILE_FOLLOWER_COUNTS = "hide_profile_follower_counts"
    const val HIDE_HIDDEN_DM_REQUESTS = "hide_hidden_dm_requests"
    const val HIDE_REEL_AUTHOR_COMMENTS = "hide_reel_author_comments"
    const val HIDE_REELS_COMMENT_BAR = "hide_reels_comment_bar"
    const val HIDE_REELS_FOLLOW_BUTTON = "hide_reels_follow_button"
    const val HIDE_SAVE_BUTTONS = "hide_save_buttons"
    const val RESUME_REELS_AFTER_SCROLL = "resume_reels_after_scroll"
    const val FIND_ORIGINATING_REEL = "find_originating_reel"
    const val EXPLORE_WITHOUT_PERSONALIZATION = "explore_without_personalization"
    const val KEEP_STORY_BUTTONS_BELOW = "keep_story_buttons_below"
    const val SWIPE_LEFT_OPEN_PROFILE = "swipe_left_open_profile"
    const val SWIPE_CHAT_MEDIA_GALLERY = "swipe_chat_media_gallery"
    const val CUSTOMIZE_THREE_DOT_MENU = "customize_three_dot_menu"
    const val REELS_QUICK_INTEREST_PILLS = "reels_quick_interest_pills"
}
