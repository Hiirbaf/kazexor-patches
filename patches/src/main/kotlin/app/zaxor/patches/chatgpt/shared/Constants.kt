// patches/src/main/kotlin/app/zaxor/patches/chatgpt/shared/Constants.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / ChatGPT compatibility metadata & feature IDs

package app.zaxor.patches.chatgpt.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor

object ChatGptConstants {
    const val PACKAGE_NAME = "com.openai.chatgpt"
    const val EXTENSION_FILE = "extensions/chatgpt.mpe"

    const val CATEGORY_SETTINGS = "Settings"
    const val CATEGORY_DECLUTTER = "Declutter"
    const val CATEGORY_CHATS = "Chats & Productivity"
    const val CATEGORY_PRIVACY = "Privacy & Security"
    const val CATEGORY_APPEARANCE = "Appearance & System"

    const val EXTENSION_PREFIX = "Lapp/zaxor/extension/chatgpt/"
    const val SETTINGS_CLASS = "${EXTENSION_PREFIX}ChatGptSettings;"
    const val RUNTIME_CLASS = "${EXTENSION_PREFIX}ChatGptRuntime;"
    const val EXPORTER_CLASS = "${EXTENSION_PREFIX}ChatGptExporter;"
    const val NAMES_CLASS = "${EXTENSION_PREFIX}ChatGptNames;"
    const val CUSTOM_FONT_CLASS = "${EXTENSION_PREFIX}ChatGptCustomFont;"
    const val SIGNATURE_SPOOF_CLASS = "${EXTENSION_PREFIX}ChatGptSignatureSpoof;"
    const val INSTALL_SOURCE_CLASS = "${EXTENSION_PREFIX}ChatGptInstallSource;"
    const val SAFE_VIBRATOR_CLASS = "${EXTENSION_PREFIX}ChatGptSafeVibrator;"
    const val REGION_SPOOF_CLASS = "${EXTENSION_PREFIX}ChatGptRegionSpoof;"
    const val MICROG_CLASS = "${EXTENSION_PREFIX}ChatGptMicroG;"
    const val STATSIG_CLASS = "${EXTENSION_PREFIX}ChatGptStatsig;"
    const val SETTINGS_ACTIVITY_NAME = "app.zaxor.extension.chatgpt.ChatGptSettingsActivity"
    const val LOCK_ACTIVITY_NAME = "app.zaxor.extension.chatgpt.ChatGptLockActivity"

    const val MAIN_APPLICATION_CLASS = "Lcom/openai/chatgpt/app/MainApplication;"
    const val MAIN_ACTIVITY_CLASS = "Lcom/openai/chatgpt/MainActivity;"

    /** Official OpenAI signing certificate SHA-256 verified across 1.2026.328 and 1.2026.335. */
    const val OPENAI_SIGNATURE_SHA256 =
        "b24f4bfbb3cf293f938703b9d87027c1102cc36dc4fa206910e08927db40473c"

    val COMPATIBILITY_CHATGPT = Compatibility(
        name = "ChatGPT",
        packageName = PACKAGE_NAME,
        description = "Your AI assistant for writing, research, coding, voice conversations, and image generation.",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x10A37F,
        formFactor = FormFactor.MOBILE,
        signatures = setOf(OPENAI_SIGNATURE_SHA256),
        targets = listOf(
            AppTarget(version = "1.2026.335", minSdk = 29),
            AppTarget(version = "1.2026.328", minSdk = 29),
            AppTarget(version = null, isExperimental = true, minSdk = 29),
        ),
    )
}

/**
 * Feature IDs synced 1:1 with `ChatGptPatchFeature.java` (enforced by `ChatGptExtensionSyncTest`).
 */
internal object ChatGptFeatureId {
    const val HIDE_ADS = "hide_ads"
    const val HIDE_UPGRADE_PROMPTS = "hide_upgrade_prompts"
    const val HIDE_FOLLOW_UPS = "hide_follow_ups"
    const val HIDE_STARTER_PROMPTS = "hide_starter_prompts"
    const val HIDE_SIDEBAR_CLUTTER = "hide_sidebar_clutter"
    const val HIDE_DISCLAIMERS = "hide_disclaimers"
    const val HIDE_UI_CLUTTER = "hide_ui_clutter"
    const val BLOCK_UPDATES_REVIEWS = "block_updates_reviews"
    const val EXPORT_CHATS = "export_chats"
    const val PLAIN_TEXT_COPY = "plain_text_copy"
    const val EXTERNAL_BROWSER = "external_browser"
    const val CLEAN_TRACKING_URLS = "clean_tracking_urls"
    const val PROMPT_LIBRARY = "prompt_library"
    const val VOICE_MEDIA_SPEAKER = "voice_media_speaker"
    const val DEVELOPER_SETTINGS = "developer_settings"
    const val REMOVE_TELEMETRY = "remove_telemetry"
    const val TEMPORARY_BY_DEFAULT = "temporary_by_default"
    const val SCREEN_CAPTURE_CONTROL = "screen_capture_control"
    const val BIOMETRIC_APP_LOCK = "biometric_app_lock"
    const val REMOVE_LOCATION_CONTACTS_PHONE = "remove_location_contacts_phone"
    const val REMOVE_MIC_CAMERA = "remove_mic_camera"
    const val BYPASS_SSL_PINNING = "bypass_ssl_pinning"
    const val CUSTOM_FONT = "custom_font"
    const val CUSTOM_MONOSPACE_FONT = "custom_monospace_font"
    const val AMOLED_DARK_THEME = "amoled_dark_theme"
    const val FONT_SCALE = "font_scale"
    const val DISABLE_HAPTICS = "disable_haptics"
    const val KEEP_SCREEN_AWAKE = "keep_screen_awake"
    const val CONFIRM_EXIT = "confirm_exit"
    const val ORIENTATION_CONTROL = "orientation_control"
    const val HIGH_REFRESH_RATE = "high_refresh_rate"
    const val IMMERSIVE_FULLSCREEN = "immersive_fullscreen"
    const val GMSCORE_SUPPORT = "gmscore_support"
    const val SPOOF_SIGNATURE = "spoof_signature"
    const val SPOOF_INSTALL_SOURCE = "spoof_install_source"
    const val SPOOF_REGION = "spoof_region"
    const val LOWER_MIN_SDK = "lower_min_sdk"
    const val CLONE_PACKAGE = "clone_package"
    const val CUSTOM_APP_NAME = "custom_app_name"
}
