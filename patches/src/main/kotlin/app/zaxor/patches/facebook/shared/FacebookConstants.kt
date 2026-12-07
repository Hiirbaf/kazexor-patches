// patches/src/main/kotlin/app/zaxor/patches/facebook/shared/FacebookConstants.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Canonical Facebook X0R constants & 23 Zero-Stub Feature IDs

package app.zaxor.patches.facebook.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor
import app.morphe.patcher.patch.SupportedAbi

internal object FacebookConstants {
    const val PACKAGE_NAME = "com.facebook.katana"
    const val EXTENSION_FILE = "extensions/facebook.mpe"
    const val EXTENSION_PREFIX = "Lapp/zaxor/extension/facebook/"

    /** Excludes ALL Zaxor classes (both extension & shared-ui AuroraComponents) from host bytecode rewrites! */
    const val ZAXOR_EXTENSION_ROOT = "Lapp/zaxor/"

    /** Verified official Meta Platforms V3 (minSdk 33) & Facebook Corp V2/V3 signing certificates on 589.0.0.103.55. */
    const val FACEBOOK_CERT_V3_SHA256 =
        "911d604446084ca7f4760b775bfc160fa8702441240a7258645d7a72c4312d27"
    const val FACEBOOK_CERT_LEGACY_SHA256 =
        "e3f9e1e0cf99d0e56a055ba65e241b3399f7cea524326b0cdd6ec1327ed0fdc1"

    const val RUNTIME_CLASS = "Lapp/zaxor/extension/facebook/FacebookRuntime;"
    const val SETTINGS_CLASS = "Lapp/zaxor/extension/facebook/FacebookSettings;"
    const val HOOKS_CLASS = "Lapp/zaxor/extension/facebook/FacebookHooks;"
    const val WINDOW_CONTROLLER_CLASS = "Lapp/zaxor/extension/facebook/FacebookWindowController;"
    const val SETTINGS_ACTIVITY_NAME = "app.zaxor.extension.facebook.FacebookSettingsActivity"

    const val FACEBOOK_APPLICATION_DESC = "Lcom/facebook/katana/app/FacebookApplication;"
    const val MAIN_TAB_ACTIVITY_DESC = "Lcom/facebook/katana/activity/FbMainTabActivity;"
    const val FEED_UNIT_EDGE_DESC = "Lcom/facebook/graphql/model/GraphQLFeedUnitEdge;"
    const val FEED_STORY_CATEGORY_DESC = "Lcom/crossapp/graphql/facebook/enums/GraphQLFeedStoryCategory;"
    const val IMMUTABLE_LIST_DESC = "Lcom/google/common/collect/ImmutableList;"
    const val IMMUTABLE_LIST_BUILDER_DESC = "Lcom/google/common/collect/ImmutableList\$Builder;"
    const val BROWSER_LITE_DI_DESC = "Lcom/facebook/browser/litev2/lite/BrowserLiteDIActivity;"
    const val BROWSER_LITE_ORIG_DESC = "Lcom/facebook/browser/lite/BrowserLiteActivity;"
    const val ATTRIBUTION_PROVIDER_DESC = "Lcom/facebook/katana/provider/AttributionIdProvider\$Impl;"
    const val SCREENSHOT_OBSERVER_DESC = "Lcom/facebook/screenshot/ScreenshotContentObserver;"
    const val LIVE_SHARE_DIALOG_MODEL_DESC =
        "Lcom/facebook/facecast/display/sharedialog/utils/LiveStreamingShareDialogModel;"

    const val ORIG_META_PREFIX = "com.facebook."
    const val RENAMED_META_PREFIX = "app.zaxor.facebook."
    const val PERM_APP_COMM = "com.facebook.permission.prod.FB_APP_COMMUNICATION"
    const val PERM_RECEIVER_ACCESS = "com.facebook.receiver.permission.ACCESS"
    const val PERM_APP_COMM_FMT = "com.facebook.permission.%s.FB_APP_COMMUNICATION"

    const val CATEGORY_SETTINGS = "Settings"
    const val CATEGORY_ADS = "Ads & Commercial Blockers"
    const val CATEGORY_FEED_AI = "Feed, Reels & AI Clean-Up"
    const val CATEGORY_PRIVACY = "Privacy & Anti-Tracking"
    const val CATEGORY_MEDIA_NAV = "Display, Media & Navigation"
    const val CATEGORY_SYSTEM = "System, Security & Coexistence"

    val COMPATIBILITY_FACEBOOK = Compatibility(
        name = "Facebook",
        packageName = PACKAGE_NAME,
        description = "Customize Facebook with Facebook X0R (Aurora X0R v2, 24 zero-stub verified patches): Ad Blockers (Sponsored Posts, Sponsored Stories across all 4 bucket sources, 7 Background Ad Prefetch & ML Ranker Jobs), Feed & AI Clean-Up (Suggested/Groups/PYMK, Inline Reels, Meta AI, Stories Tray, Throwback Memories, Background-Return Refresh Guard, Custom Keyword Filter), Privacy (6 Ad-Telemetry Jobs + Null AttributionIdProvider, Screenshot/Recording Detection Block, Tracking Link Sanitizer, External Browser Redirect, Safe Allow Screenshots), Display & Media (HDR Brightness Clamp, Liquid Glass Floating Tab Bar, AMOLED Pure Black, OLED Night Dimmer + 120Hz), and System (Wave G Biometric/PIN App Lock + Recents Shield, Floating X0R Pill + Root Double-Back Guard, Meta Family Coexistence + Own-UID Trust Restoration + x86 Translated Start, Side-by-Side Clone). 100% non-root, zero hardcoded Redex names.",
        apkFileType = ApkFileType.XAPK,
        appIconColor = 0x0866FF,
        formFactor = FormFactor.MOBILE,
        signatures = setOf(FACEBOOK_CERT_V3_SHA256, FACEBOOK_CERT_LEGACY_SHA256),
        targets = listOf(
            AppTarget(
                version = "589.0.0.103.55",
                versionCodes = mapOf(
                    SupportedAbi.ARM64_V8A to 707827228,
                ),
                minSdk = 26,
            ),
            AppTarget(
                version = null,
                isExperimental = true,
                minSdk = 26,
            ),
        ),
    )
}

internal object FacebookFeatureId {
    // 1. Ads & Commercial Blockers (3)
    const val HIDE_SPONSORED_POSTS = "hide_sponsored_posts"
    const val HIDE_SPONSORED_STORIES = "hide_sponsored_stories"
    const val BLOCK_AD_PREFETCH = "block_ad_prefetch"

    // 2. Feed, Reels & AI Clean-Up (7)
    const val HIDE_SUGGESTED_POSTS = "hide_suggested_posts"
    const val HIDE_FEED_REELS = "hide_feed_reels"
    const val HIDE_META_AI = "hide_meta_ai"
    const val HIDE_STORIES_TRAY = "hide_stories_tray"
    const val HIDE_MEMORIES_CARDS = "hide_memories_cards"
    const val BLOCK_RETURN_REFRESH = "block_return_refresh"
    const val HIDE_POSTS_BY_KEYWORDS = "hide_posts_by_keywords"

    // 3. Privacy & Anti-Tracking (5)
    const val BLOCK_AD_TELEMETRY = "block_ad_telemetry"
    const val BLOCK_SCREENSHOT_DETECTION = "block_screenshot_detection"
    const val SANITIZE_SHARING_LINKS = "sanitize_sharing_links"
    const val OPEN_LINKS_EXTERNALLY = "open_links_externally"
    const val ALLOW_SCREENSHOTS = "allow_screenshots"

    // 4. Display, Media & Navigation (2)
    const val DISABLE_HDR_BRIGHTNESS = "disable_hdr_brightness"
    const val LIQUID_GLASS_TAB_BAR = "liquid_glass_tab_bar"

    // 5. System, Security & Coexistence (6)
    const val AMOLED_DARK_THEME = "amoled_dark_theme"
    const val OLED_DIMMER_120HZ = "oled_dimmer_120hz"
    const val BIOMETRIC_APP_LOCK = "biometric_app_lock"
    const val FLOATING_PILL_BACK_GUARD = "floating_pill_back_guard"
    const val COEXIST_META_RESTORE_TRUST = "coexist_meta_restore_trust"
    const val CHANGE_PACKAGE_NAME = "change_package_name"

    val ALL: List<String> = listOf(
        HIDE_SPONSORED_POSTS,
        HIDE_SPONSORED_STORIES,
        BLOCK_AD_PREFETCH,
        HIDE_SUGGESTED_POSTS,
        HIDE_FEED_REELS,
        HIDE_META_AI,
        HIDE_STORIES_TRAY,
        HIDE_MEMORIES_CARDS,
        BLOCK_RETURN_REFRESH,
        HIDE_POSTS_BY_KEYWORDS,
        BLOCK_AD_TELEMETRY,
        BLOCK_SCREENSHOT_DETECTION,
        SANITIZE_SHARING_LINKS,
        OPEN_LINKS_EXTERNALLY,
        ALLOW_SCREENSHOTS,
        DISABLE_HDR_BRIGHTNESS,
        LIQUID_GLASS_TAB_BAR,
        AMOLED_DARK_THEME,
        OLED_DIMMER_120HZ,
        BIOMETRIC_APP_LOCK,
        FLOATING_PILL_BACK_GUARD,
        COEXIST_META_RESTORE_TRUST,
        CHANGE_PACKAGE_NAME,
    )
}
