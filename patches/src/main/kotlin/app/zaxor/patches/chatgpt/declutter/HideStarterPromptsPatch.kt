// patches/src/main/kotlin/app/zaxor/patches/chatgpt/declutter/HideStarterPromptsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Hide new-chat starter prompts & empty-state cards

package app.zaxor.patches.chatgpt.declutter

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.hideComposablesByTagsSoft
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

private val STARTER_PROMPT_TAGS = setOf(
    "InputStarterPrompts",
    "NullStateSuggestionsContent",
    "ScrollableNullStateSuggestionsContent",
    "SimpleStarterPromptsContent",
)

@Suppress("unused")
val hideStarterPromptsPatch = patch(
    name = "Hide starter prompts",
    description = "Hides suggested starter prompt chips and empty-state suggestion cards on the New Chat screen for a clean minimal canvas. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_DECLUTTER)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.HIDE_STARTER_PROMPTS)
        val hooked = hideComposablesByTagsSoft(ChatGptFeatureId.HIDE_STARTER_PROMPTS, STARTER_PROMPT_TAGS)
        if (hooked == 0) {
            throw PatchException("ChatGPT: Hide starter prompts matched 0 Compose SentryTags.")
        }
    }
}
