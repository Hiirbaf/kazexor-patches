// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/FontScalePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Independent in-app font scale (80%-140%)

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.ensureMainActivityAttachBaseContext
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

private val fontScaleOption = stringOption(
    key = "fontScalePercent",
    default = "100",
    values = mapOf(
        "80% (Compact)" to "80",
        "90% (Small)" to "90",
        "95%" to "95",
        "100% (Default)" to "100",
        "110% (Large)" to "110",
        "120% (Extra Large)" to "120",
        "130%" to "130",
        "140% (Maximum)" to "140",
    ),
    title = "Default font scale (%)",
    description = "Initial in-app font scale percentage when the Font Scale toggle is turned ON in ChatGPT X0R Settings.",
    required = true,
) { it != null && it.toIntOrNull() in 80..140 }

@Suppress("unused")
val fontScalePatch = patch(
    name = "In-app font scale",
    description = "Scales ChatGPT's text size independently of system settings (80% – 140%) via MainActivity.attachBaseContext. [Toggle in Settings: Restart, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)
    fontScaleOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.FONT_SCALE)
        applyChatGptDefault("cg_font_scale_percent", fontScaleOption.value ?: "100")
        ensureMainActivityAttachBaseContext()
    }
}
