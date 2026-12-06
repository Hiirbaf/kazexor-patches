// patches/src/main/kotlin/app/zaxor/patches/chatgpt/chats/PlainTextCopyPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Smart plain-text & citation-free copy
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.chats

import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_CHATS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.ensureClipboardInterceptHooked
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

private val copyModeOption = stringOption(
    key = "copyMode",
    default = "plain_clean_links",
    values = mapOf(
        "Plain Text + Clean Links (Recommended)" to "plain_clean_links",
        "Plain Text Only" to "plain",
        "Keep Markdown (Strip Citations Only)" to "strip_citations",
    ),
    title = "Default copy sanitizer mode",
    description = "Controls how copied ChatGPT answers are cleaned (changeable live in Zaxor ChatGPT Settings).",
    required = true,
) { it in setOf("plain_clean_links", "plain", "strip_citations") }

@Suppress("unused")
val plainTextCopyPatch = patch(
    name = "Copy answers as plain text",
    description = "Copies ChatGPT responses as clean plain text (no ** stars, # headings, or private citation tokens) while preserving code blocks, or keeps Markdown with citations stripped. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_CHATS)
    dependsOn(chatGptSettingsMenuPatch)
    copyModeOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.PLAIN_TEXT_COPY)
        applyChatGptDefault("cg_copy_mode", copyModeOption.value ?: "plain_clean_links")
        ensureClipboardInterceptHooked()
    }
}
