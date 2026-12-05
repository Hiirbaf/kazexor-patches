// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/ImmersiveFullscreenPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Immersive fullscreen distraction-free reading mode

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

@Suppress("unused")
val immersiveFullscreenPatch = patch(
    name = "Immersive fullscreen mode",
    description = "Hides status and navigation bars via standard Android WindowInsetsController for maximum reading space; swipe from any edge to temporarily reveal bars. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.IMMERSIVE_FULLSCREEN)
    }
}
