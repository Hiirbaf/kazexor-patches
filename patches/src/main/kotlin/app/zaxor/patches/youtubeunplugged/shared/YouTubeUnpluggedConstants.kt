// patches/src/main/kotlin/app/zaxor/patches/youtubeunplugged/shared/YouTubeUnpluggedConstants.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Constants for YouTube TV Mobile X0R

package app.zaxor.patches.youtubeunplugged.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object YouTubeUnpluggedConstants {
    const val PACKAGE_NAME = "com.google.android.apps.youtube.unplugged"
    const val EXTENSION_FILE = "extensions/youtubeunplugged.mpe"
    const val EXTENSION_PREFIX = "Lapp/zaxor/extension/youtubeunplugged/"
    const val CORE_CLASS = "${EXTENSION_PREFIX}YouTubeUnpluggedCore;"
    const val SETTINGS_ACTIVITY_CLASS = "app.zaxor.extension.youtubeunplugged.YouTubeUnpluggedSettingsActivity"

    const val CATEGORY_SETTINGS = "YouTube TV Mobile X0R · Settings"
    const val CATEGORY_ADS = "YouTube TV Mobile X0R · Ads & Privacy"
    const val CATEGORY_PLAYER = "YouTube TV Mobile X0R · Player & UI"
    const val CATEGORY_SYSTEM = "YouTube TV Mobile X0R · System"

    val COMPATIBILITY_YOUTUBE_UNPLUGGED = Compatibility(
        name = "YouTube TV",
        packageName = PACKAGE_NAME,
        description = "YouTube TV phone/tablet app (com.google.android.apps.youtube.unplugged).",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0xFF0000,
        targets = listOf(
            AppTarget(version = "10.49.0", versionCode = 210490010, minSdk = 26),
            AppTarget(version = "10.47.0", versionCode = 210470010, minSdk = 26),
            AppTarget(version = "10.46.0", minSdk = 26),
            AppTarget(version = null, isExperimental = true),
        ),
    )
}

object YouTubeUnpluggedFeatureId {
    const val SKIP_ADS = "skip_ads"
    const val MASK_LIVE_ADS = "mask_live_ads"
    const val BLOCK_TELEMETRY = "block_telemetry"
    const val FIX_PIP = "fix_pip"
    const val HIDE_RATING_PROMPT = "hide_rating_prompt"
    const val HIDE_PROMPTS_PROMOS = "hide_prompts_promos"
    const val HIDE_MEMBERSHIP_UPSELL = "hide_membership_upsell"
    const val DISABLE_LIVE_PREVIEWS = "disable_live_previews"
    const val CHANGE_SKIP_INTERVAL = "change_skip_interval"
    const val SET_PLAYBACK_SPEED = "set_playback_speed"
    const val PRESS_HOLD_SPEED = "press_hold_speed"
    const val START_HIGH_QUALITY = "start_high_quality"
    const val GESTURE_SLIDERS = "gesture_sliders"
    const val GMSCORE_SUPPORT = "gmscore_support"
    const val CHANGE_APP_NAME = "change_app_name"

    val ALL_IDS: Set<String> = setOf(
        SKIP_ADS,
        MASK_LIVE_ADS,
        BLOCK_TELEMETRY,
        FIX_PIP,
        HIDE_RATING_PROMPT,
        HIDE_PROMPTS_PROMOS,
        HIDE_MEMBERSHIP_UPSELL,
        DISABLE_LIVE_PREVIEWS,
        CHANGE_SKIP_INTERVAL,
        SET_PLAYBACK_SPEED,
        PRESS_HOLD_SPEED,
        START_HIGH_QUALITY,
        GESTURE_SLIDERS,
        GMSCORE_SUPPORT,
        CHANGE_APP_NAME,
    )
}
