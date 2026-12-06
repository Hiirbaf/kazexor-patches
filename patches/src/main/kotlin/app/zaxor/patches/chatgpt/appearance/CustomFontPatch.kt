// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/CustomFontPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Custom UI font with Variable Font & OpenType feature support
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
import app.zaxor.patches.chatgpt.shared.normalizeFontFeatureSettings
import app.zaxor.patches.chatgpt.shared.patchComposeDesignTypeface
import app.zaxor.patches.chatgpt.shared.patchFontFeatureCalls

private val customFontFileOption = stringOption(
    key = "customFontFile",
    default = null,
    title = "Custom UI font (.ttf / .otf)",
    description = "File path to a TrueType or OpenType font. A variable font (wght/ital axes) is recommended so headings and body text preserve weights.",
    required = true,
)

private val fontFeatureSettingsOption = stringOption(
    key = "fontFeatureSettings",
    default = null,
    title = "OpenType font feature settings",
    description = "Optional OpenType features such as 'ss01' 1, 'tnum' 1 or a CSS declaration like font-feature-settings: \"ss01\" 1;.",
    required = false,
)

@Suppress("unused")
val customFontChatGptPatch = patch(
    name = "Custom font",
    description = "Replaces ChatGPT's Compose, Design System, Valdi, and Spaces UI fonts with your own TTF/OTF font (supports variable weights and OpenType features). [Toggle in Settings: Restart, opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch, chatGptFontBaseHooksPatch)
    customFontFileOption()
    fontFeatureSettingsOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.CUSTOM_FONT)
        val features = normalizeFontFeatureSettings(fontFeatureSettingsOption.value)
        installChatGptFontAsset(ChatGptFontSlot.UI, customFontFileOption.value, features)
        patchComposeDesignTypeface()
        if (features != null) {
            patchFontFeatureCalls()
        }
    }
}
