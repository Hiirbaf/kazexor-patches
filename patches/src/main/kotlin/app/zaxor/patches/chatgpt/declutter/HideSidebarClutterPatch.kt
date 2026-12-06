// patches/src/main/kotlin/app/zaxor/patches/chatgpt/declutter/HideSidebarClutterPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Hide secondary & promotional sidebar rows

package app.zaxor.patches.chatgpt.declutter

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.hideComposablesByTagsSoft
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied

private val SIDEBAR_CLUTTER_TAGS = setOf(
    "GizmoListItem",
    "PluginEntrypointSidebarItem",
    "SitesSidebarItemContent",
    "DotsCustomizeSidebarItemContent",
    "VoicePlaceholderSidebarItem",
    "RoomSidebarItem",
)

@Suppress("unused")
val hideSidebarClutterPatch = patch(
    name = "Hide sidebar extra sections",
    description = "Hides secondary and promotional sidebar items (GPTs, plugins, sites, voice placeholders, rooms) to keep your navigation drawer focused strictly on chats. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_DECLUTTER)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.HIDE_SIDEBAR_CLUTTER)
        val hooked = hideComposablesByTagsSoft(ChatGptFeatureId.HIDE_SIDEBAR_CLUTTER, SIDEBAR_CLUTTER_TAGS)
        if (hooked == 0) {
            throw PatchException("ChatGPT: Hide sidebar extra sections matched 0 Compose SentryTags.")
        }
    }
}
