// patches/src/main/kotlin/app/zaxor/patches/chatgpt/declutter/HideUiClutterPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Verified SentryTag UI clutter, promo & survey hider

package app.zaxor.patches.chatgpt.declutter

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.hideComposablesByTagsSoft
import app.zaxor.patches.chatgpt.shared.hideValdiComponents
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

/** Verified real Jetpack Compose SentryTags from ChatGPT 1.2026.335+. */
private val CLUTTER_COMPOSABLE_TAGS = setOf(
    "DisclaimerBanner",
    "AppsFeaturePromotions",
    "ComposerEyebrowBanner",
    "BazaarInlineAdSurvey",
    "BeaconBanner",
    "BeaconUpdatedBanner",
    "ImageGenerationPlusPreviewBranding",
    "AdsOnboardingSheet",
    "AdsOnboardingPageContent",
    "ExploreSuggestionRow",
)

private val CLUTTER_VALDI_COMPONENTS = arrayOf(
    "SurveyBottomSheet",
    "FeaturePromoBanner",
    "NuxTooltipOverlay",
    "VoiceOnboardingSheet",
    "FeedbackPromptSheet",
)

@Suppress("unused")
val hideUiClutterPatch = patch(
    name = "Hide UI clutter & tooltips",
    description = "Hides non-essential disclaimer banners, inline ad surveys, beacon/onboarding banners, promo cards, and preview branding using verified Compose SentryTags. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_DECLUTTER)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.HIDE_UI_CLUTTER)
        hideValdiComponents(ChatGptFeatureId.HIDE_UI_CLUTTER, *CLUTTER_VALDI_COMPONENTS, optional = true)
        val hooked = hideComposablesByTagsSoft(ChatGptFeatureId.HIDE_UI_CLUTTER, CLUTTER_COMPOSABLE_TAGS)
        if (hooked == 0) {
            throw PatchException("ChatGPT: Hide UI clutter matched 0 real Compose SentryTags.")
        }
    }
}
