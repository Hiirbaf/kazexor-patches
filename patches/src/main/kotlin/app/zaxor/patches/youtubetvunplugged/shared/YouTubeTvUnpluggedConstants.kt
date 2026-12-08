// patches/src/main/kotlin/app/zaxor/patches/youtubetvunplugged/shared/YouTubeTvUnpluggedConstants.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Constants for YouTube TV (Android TV) X0R

package app.zaxor.patches.youtubetvunplugged.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object YouTubeTvUnpluggedConstants {
    const val PACKAGE_NAME = "com.google.android.youtube.tvunplugged"
    const val EXTENSION_FILE = "extensions/youtubetvunplugged.mpe"
    const val EXTENSION_PREFIX = "Lapp/zaxor/extension/youtubetvunplugged/"
    const val CORE_CLASS = "${EXTENSION_PREFIX}YouTubeTvUnpluggedCore;"
    const val SETTINGS_ACTIVITY_CLASS = "app.zaxor.extension.youtubetvunplugged.YouTubeTvUnpluggedSettingsActivity"

    const val CATEGORY_SETTINGS = "YouTube TV (Android TV) X0R · Settings"
    const val CATEGORY_ADS = "YouTube TV (Android TV) X0R · Ads & Privacy"
    const val CATEGORY_SYSTEM = "YouTube TV (Android TV) X0R · TV System"

    // Keep default MOBILE formFactor so morphe-desktop applies patches cleanly on Android TV APKs/XAPKs.
    val COMPATIBILITY_YOUTUBE_TV_UNPLUGGED = Compatibility(
        name = "YouTube TV (Android TV)",
        packageName = PACKAGE_NAME,
        description = "Official YouTube TV app for Android TV (4.01.03+ Chromium-Cobalt & 3.83.01 compatibility).",
        apkFileType = ApkFileType.APK,
        appIconColor = 0xD50000,
        targets = listOf(
            AppTarget(version = "4.01.03", minSdk = 31),
            AppTarget(version = "3.83.01", minSdk = 24),
            AppTarget(version = null, isExperimental = true),
        ),
    )
}

object YouTubeTvUnpluggedFeatureId {
    const val SKIP_ADS = "skip_ads"
    const val BLOCK_ANALYTICS = "block_analytics"
    const val FIX_VOLUME_KEYS = "fix_volume_keys"
    const val DISABLE_START_ON_BOOT = "disable_start_on_boot"
    const val GMSCORE_SUPPORT = "gmscore_support"
    const val CUSTOM_APP_NAME = "custom_app_name"
    const val CHANGE_PACKAGE_NAME = "change_package_name"

    val ALL_IDS: Set<String> = setOf(
        SKIP_ADS,
        BLOCK_ANALYTICS,
        FIX_VOLUME_KEYS,
        DISABLE_START_ON_BOOT,
        GMSCORE_SUPPORT,
        CUSTOM_APP_NAME,
        CHANGE_PACKAGE_NAME,
    )
}
