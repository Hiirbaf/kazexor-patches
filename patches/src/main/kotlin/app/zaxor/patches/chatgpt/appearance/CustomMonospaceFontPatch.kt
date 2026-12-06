// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/CustomMonospaceFontPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Custom monospace/code font for ChatGPT
// Derived from ch3thanhs/stylus (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.ChatGptFontSlot
import app.zaxor.patches.chatgpt.shared.chatGptFontBaseHooksPatch
import app.zaxor.patches.chatgpt.shared.installChatGptFontAsset
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.patchDirectMonospaceSpans

private val customMonospaceFontFileOption = stringOption(
    key = "customMonospaceFontFile",
    default = null,
    title = "Custom monospace font (.ttf / .otf)",
    description = "File path to your preferred code font (e.g. JetBrains Mono, Fira Code, Cascadia Code) in TTF or OTF format.",
    required = true,
)

@Suppress("unused")
val customMonospaceFontChatGptPatch = patch(
    name = "Custom monospace font",
    description = "Replaces ChatGPT's code-block and inline monospace fonts across Compose, Valdi, direct Typeface.MONOSPACE spans, and Spaces previews. [Toggle in Settings: Restart, opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch, chatGptFontBaseHooksPatch)
    customMonospaceFontFileOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.CUSTOM_MONOSPACE_FONT)
        installChatGptFontAsset(ChatGptFontSlot.MONOSPACE, customMonospaceFontFileOption.value)
        patchDirectMonospaceSpans()
    }
}
