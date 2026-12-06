// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/HighRefreshRatePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Request maximum display refresh rate (120Hz/144Hz)

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

@Suppress("unused")
val highRefreshRatePatch = patch(
    name = "Force high refresh rate (120Hz+)",
    description = "Requests the display's maximum supported refresh rate mode (90Hz / 120Hz / 144Hz) on ChatGPT's window for silky-smooth scrolling without root. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.HIGH_REFRESH_RATE)
    }
}
