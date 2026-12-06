// patches/src/main/kotlin/app/zaxor/patches/chatgpt/declutter/HideFollowUpsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Hide suggested follow-up prompts & FAB
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.declutter

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.composableFingerprint
import app.zaxor.patches.chatgpt.shared.hideComposables
import app.zaxor.patches.chatgpt.shared.hideValdiComponents
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

@Suppress("unused")
val hideFollowUpsPatch = patch(
    name = "Hide follow-up suggestions",
    description = "Hides suggested next questions below answers, writing-block follow-ups, and the floating follow-up button. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_DECLUTTER)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.HIDE_FOLLOW_UPS)

        hideValdiComponents(ChatGptFeatureId.HIDE_FOLLOW_UPS, "FollowUpFloatingActionButton")

        hideComposables(
            ChatGptFeatureId.HIDE_FOLLOW_UPS,
            composableFingerprint("FollowupPromptsContent", 8),
            composableFingerprint("FollowupPromptsContent", 6),
            composableFingerprint("NativeSuggestedFollowups", 5),
            composableFingerprint("ValdiSuggestedFollowups", 5),
        )
    }
}
