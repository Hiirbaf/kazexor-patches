// patches/src/main/kotlin/app/zaxor/patches/chatgpt/chats/CleanTrackingUrlsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Strip utm_source=chatgpt.com & tracking query params

package app.zaxor.patches.chatgpt.chats

import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_CHATS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.ensureClipboardInterceptHooked
import app.zaxor.patches.chatgpt.shared.ensureCustomTabsHooked
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

@Suppress("unused")
val cleanTrackingUrlsPatch = patch(
    name = "Clean tracking URLs",
    description = "Automatically strips utm_source=chatgpt.com, utm_*, fbclid, gclid, and referral tracking parameters from every link opened or copied from ChatGPT. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_CHATS)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.CLEAN_TRACKING_URLS)
        ensureClipboardInterceptHooked()
        ensureCustomTabsHooked()
    }
}
