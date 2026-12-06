// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/KeepScreenAwakePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Live toggle to keep screen awake during long chats & Voice

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

@Suppress("unused")
val keepScreenAwakePatch = patch(
    name = "Keep screen awake",
    description = "Applies FLAG_KEEP_SCREEN_ON while ChatGPT is open so your display never dims during Deep Research, long code generations, or Voice Mode. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.KEEP_SCREEN_AWAKE)
    }
}
