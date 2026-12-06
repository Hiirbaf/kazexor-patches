// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/ConfirmExitPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Double-tap Back to exit ChatGPT guard

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.ensureMainActivityFinishGuard
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

@Suppress("unused")
val confirmExitPatch = patch(
    name = "Double-tap Back to exit",
    description = "Requires pressing Back twice within 2 seconds on the root screen before closing ChatGPT to prevent accidental exits. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.CONFIRM_EXIT)
        ensureMainActivityFinishGuard()
    }
}
