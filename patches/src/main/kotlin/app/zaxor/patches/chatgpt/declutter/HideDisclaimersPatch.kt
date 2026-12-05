// patches/src/main/kotlin/app/zaxor/patches/chatgpt/declutter/HideDisclaimersPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Hide repetitive chat, memory, finance & legal disclaimers

package app.zaxor.patches.chatgpt.declutter

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.hideComposablesByTagsSoft
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

private val DISCLAIMER_TAGS = setOf(
    "ContentDisclaimerMessage",
    "ContentDisclaimerMessages",
    "DisclaimerContent",
    "LegalDisclaimers",
    "MemoryDisclaimer",
    "FinanceDisclaimer",
    "InlineRegulatedDisclaimer",
    "SharedMemoryDisclaimer",
)

@Suppress("unused")
val hideDisclaimersPatch = patch(
    name = "Hide chat & legal disclaimers",
    description = "Hides repetitive bottom and inline disclaimer notices (AI mistakes, memory, finance, regulated disclaimers) for a cleaner reading flow. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_DECLUTTER)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.HIDE_DISCLAIMERS)
        val hooked = hideComposablesByTagsSoft(ChatGptFeatureId.HIDE_DISCLAIMERS, DISCLAIMER_TAGS)
        if (hooked == 0) {
            throw PatchException("ChatGPT: Hide chat & legal disclaimers matched 0 Compose SentryTags.")
        }
    }
}
