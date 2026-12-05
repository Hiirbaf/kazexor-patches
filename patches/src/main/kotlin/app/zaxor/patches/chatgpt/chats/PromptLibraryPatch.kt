// patches/src/main/kotlin/app/zaxor/patches/chatgpt/chats/PromptLibraryPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Built-in VI/EN Pro Prompt Library & Custom Templates

package app.zaxor.patches.chatgpt.chats

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_CHATS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

@Suppress("unused")
val promptLibraryPatch = patch(
    name = "Prompt library & quick templates",
    description = "Adds a curated bilingual (Vietnamese/English) Pro Prompt Library plus unlimited personal custom prompt templates with 1-tap copy inside Zaxor ChatGPT Settings. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_CHATS)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.PROMPT_LIBRARY)
    }
}
