// patches/src/main/kotlin/app/zaxor/patches/chatgpt/declutter/HideAdsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Hide ChatGPT sponsored ad cards & search ads
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.declutter

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.composableFingerprint
import app.zaxor.patches.chatgpt.shared.hideComposables
import app.zaxor.patches.chatgpt.shared.hideComposablesByTagsSoft
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

private val EXTRA_AD_TAGS = setOf(
    "SponsoredResultCard",
    "InlineAdBanner",
    "AdCarousel",
    "SearchSponsoredCard",
)

@Suppress("unused")
val hideAdsPatch = patch(
    name = "Hide ads",
    description = "Hides sponsored ad cards below answers, horizontal ad carousels, and sponsored search overlays on the Free and Go plans without altering responses. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_DECLUTTER)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.HIDE_ADS)

        hideComposables(
            ChatGptFeatureId.HIDE_ADS,
            composableFingerprint("AdCard", 13),
            composableFingerprint("AdHeader", 12),
            composableFingerprint("AdDisclosureBadge", 7),
            composableFingerprint("HorizontalAdCardSurface", 7),
            composableFingerprint("AdFollowUpQuestion", 6),
            composableFingerprint("SearchAdsContent", 16),
            composableFingerprint("SearchAdsOverlayContent", 5, static = false),
        )
        hideComposablesByTagsSoft(ChatGptFeatureId.HIDE_ADS, EXTRA_AD_TAGS)
    }
}
