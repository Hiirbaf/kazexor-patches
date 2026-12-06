// patches/src/main/kotlin/app/zaxor/patches/chatgpt/chats/ExternalBrowserPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Open links in default external browser
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.chats

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_CHATS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.ensureCustomTabsHooked
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

@Suppress("unused")
val externalBrowserPatch = patch(
    name = "Open links in external browser",
    description = "Opens web citations and links directly in your system default browser instead of ChatGPT's in-app Custom Tab. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_CHATS)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.EXTERNAL_BROWSER)
        ensureCustomTabsHooked()
    }
}
