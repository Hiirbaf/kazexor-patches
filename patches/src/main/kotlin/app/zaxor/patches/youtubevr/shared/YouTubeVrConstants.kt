// patches/src/main/kotlin/app/zaxor/patches/youtubevr/shared/YouTubeVrConstants.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Constants for YouTube VR X0R

package app.zaxor.patches.youtubevr.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object YouTubeVrConstants {
    const val PACKAGE_NAME = "com.google.android.apps.youtube.vr.oculus"
    const val EXTENSION_FILE = "extensions/youtubevr.mpe"
    const val EXTENSION_PREFIX = "Lapp/zaxor/extension/youtubevr/"
    const val CORE_CLASS = "${EXTENSION_PREFIX}YouTubeVrCore;"
    const val SETTINGS_ACTIVITY_CLASS = "app.zaxor.extension.youtubevr.YouTubeVrSettingsActivity"
    const val SUPPORTED_APP_VERSION = "1.92.11"
    const val VERSION_NAME_OVERRIDE_KEY = "pref_override_build_version_name"

    const val CATEGORY_SETTINGS = "YouTube VR X0R · Settings"
    const val CATEGORY_PLAYBACK = "YouTube VR X0R · Ads & Playback"
    const val CATEGORY_NETWORK = "YouTube VR X0R · Network & System"

    val COMPATIBILITY_YOUTUBE_VR = Compatibility(
        name = "YouTube VR",
        packageName = PACKAGE_NAME,
        description = "Meta Quest build of YouTube VR with ad-free playback, SponsorBlock, 8K quality, QUIC control & side-by-side clone.",
        apkFileType = ApkFileType.APK,
        appIconColor = 0xFF0000,
        targets = listOf(
            AppTarget(version = "1.92.11", minSdk = 26),
            AppTarget(version = "1.91.10", minSdk = 26),
            AppTarget(version = null, isExperimental = true),
        ),
    )
}

object YouTubeVrFeatureId {
    const val HIDE_ADS = "hide_ads"
    const val SPONSORBLOCK = "sponsorblock"
    const val DEFAULT_VIDEO_QUALITY = "default_video_quality"
    const val QUIC_HTTP3 = "quic_http3"
    const val VIEWER_DISCRETION = "viewer_discretion"
    const val SPOOF_APP_VERSION = "spoof_app_version"
    const val SPOOF_UA_PACKAGE = "spoof_ua_package"
    const val PATCH_SETTINGS_HUB = "patch_settings_hub"
    const val APP_NAME = "app_name"
    const val INSTALL_AS_CLONE = "install_as_clone"

    val ALL_IDS: Set<String> = setOf(
        HIDE_ADS,
        SPONSORBLOCK,
        DEFAULT_VIDEO_QUALITY,
        QUIC_HTTP3,
        VIEWER_DISCRETION,
        SPOOF_APP_VERSION,
        SPOOF_UA_PACKAGE,
        PATCH_SETTINGS_HUB,
        APP_NAME,
        INSTALL_AS_CLONE,
    )
}
