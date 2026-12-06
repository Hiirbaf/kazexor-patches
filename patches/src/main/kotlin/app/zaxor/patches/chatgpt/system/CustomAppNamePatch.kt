// patches/src/main/kotlin/app/zaxor/patches/chatgpt/system/CustomAppNamePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Opt-in custom launcher app label for ChatGPT

package app.zaxor.patches.chatgpt.system

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import org.w3c.dom.Element

private val customAppNameOption = stringOption(
    key = "appName",
    default = "ChatGPT X0R",
    title = "Launcher app name",
    description = "Custom display name shown under the ChatGPT icon on your home screen.",
    required = true,
) { value -> !value.isNullOrBlank() && value.trim().length <= 40 && value.none(Char::isISOControl) }

@Suppress("unused")
val customChatGptAppNamePatch = patch(
    name = "Custom app name",
    description = "Changes ChatGPT's home-screen launcher name (for example 'ChatGPT X0R') without modifying the package ID. [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)
    customAppNameOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.CUSTOM_APP_NAME)
        val resolved = customAppNameOption.value?.trim()
            ?.takeIf { it.isNotEmpty() && it.length <= 40 }
            ?: throw PatchException("App name must be between 1 and 40 characters.")

        document("AndroidManifest.xml").use { doc ->
            val application = doc.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("ChatGPT: AndroidManifest.xml missing <application>.")
            application.setAttribute("android:label", resolved)
        }
    }
}
