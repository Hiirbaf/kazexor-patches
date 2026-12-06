// patches/src/main/kotlin/app/zaxor/patches/chatgpt/privacy/RemoveLocationContactsPhonePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Manifest removal of location, contacts, phone & SMS permissions
// Derived from ineednotitle/Proteus-Patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.privacy

import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_PRIVACY
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import org.w3c.dom.Element

private val PERSONAL_DATA_PERMISSIONS = setOf(
    "android.permission.ACCESS_COARSE_LOCATION",
    "android.permission.ACCESS_FINE_LOCATION",
    "android.permission.READ_CONTACTS",
    "android.permission.READ_BASIC_PHONE_STATE",
    "android.permission.READ_PHONE_STATE",
    "android.permission.CALL_PHONE",
    "android.permission.READ_SMS",
    "android.permission.SEND_SMS",
)

@Suppress("unused")
val removeLocationContactsPhonePatch = patch(
    name = "Remove location, contacts & phone permissions",
    description = "Strips location, contacts, phone-state, and SMS permissions from AndroidManifest.xml while preserving chat, files, voice framework, and push notifications. [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_PRIVACY)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.REMOVE_LOCATION_CONTACTS_PHONE)
        document("AndroidManifest.xml").use { doc ->
            val manifest = doc.documentElement
            listOf("uses-permission", "uses-permission-sdk-23").forEach { tag ->
                val nodes = doc.getElementsByTagName(tag)
                for (i in nodes.length - 1 downTo 0) {
                    val el = nodes.item(i) as Element
                    if (el.getAttribute("android:name") in PERSONAL_DATA_PERMISSIONS) {
                        manifest.removeChild(el)
                    }
                }
            }
        }
    }
}
