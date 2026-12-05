// patches/src/main/kotlin/app/zaxor/patches/chatgpt/privacy/ScreenCaptureControlPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Live FLAG_SECURE screen-capture shield or allow toggle

package app.zaxor.patches.chatgpt.privacy

import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_PRIVACY
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

private val captureModeOption = stringOption(
    key = "screenCaptureMode",
    default = "block",
    values = mapOf(
        "Block screenshots & Recents preview (FLAG_SECURE)" to "block",
        "Explicitly allow screenshots (clear FLAG_SECURE)" to "allow",
    ),
    title = "Default screen capture mode",
    description = "Choose whether the toggle hides ChatGPT from screenshots/Recents or clears FLAG_SECURE (changeable live in Settings).",
    required = true,
) { it in setOf("block", "allow") }

@Suppress("unused")
val screenCaptureControlPatch = patch(
    name = "Screen capture protection",
    description = "Adds a live FLAG_SECURE privacy shield to hide sensitive ChatGPT conversations from screenshots, screen recording, and the Recent Apps switcher (or explicitly allow capture). [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_PRIVACY)
    dependsOn(chatGptSettingsMenuPatch)
    captureModeOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.SCREEN_CAPTURE_CONTROL)
        applyChatGptDefault("cg_screen_capture_mode", captureModeOption.value ?: "block")
    }
}
