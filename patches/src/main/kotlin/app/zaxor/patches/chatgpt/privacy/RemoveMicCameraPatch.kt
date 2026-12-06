// patches/src/main/kotlin/app/zaxor/patches/chatgpt/privacy/RemoveMicCameraPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Manifest removal of microphone & camera permissions + features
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

private val MIC_CAMERA_PERMISSIONS = setOf(
    "android.permission.RECORD_AUDIO",
    "android.permission.CAMERA",
    "android.permission.FOREGROUND_SERVICE_MICROPHONE",
)

private val MIC_CAMERA_FEATURE_PREFIXES = listOf(
    "android.hardware.camera",
    "android.hardware.microphone",
)

@Suppress("unused")
val removeMicCameraPatch = patch(
    name = "Remove microphone & camera permissions",
    description = "Removes RECORD_AUDIO, CAMERA, FOREGROUND_SERVICE_MICROPHONE, and camera/mic uses-feature entries from AndroidManifest.xml so OS access cannot be granted. Voice Mode and in-app camera capture will be disabled; file picker & notifications keep working. [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_PRIVACY)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.REMOVE_MIC_CAMERA)
        document("AndroidManifest.xml").use { doc ->
            val manifest = doc.documentElement
            listOf("uses-permission", "uses-permission-sdk-23").forEach { tag ->
                val nodes = doc.getElementsByTagName(tag)
                for (i in nodes.length - 1 downTo 0) {
                    val el = nodes.item(i) as Element
                    if (el.getAttribute("android:name") in MIC_CAMERA_PERMISSIONS) {
                        manifest.removeChild(el)
                    }
                }
            }
            val features = doc.getElementsByTagName("uses-feature")
            for (i in features.length - 1 downTo 0) {
                val el = features.item(i) as Element
                val name = el.getAttribute("android:name")
                if (name != null && MIC_CAMERA_FEATURE_PREFIXES.any { name.startsWith(it) }) {
                    manifest.removeChild(el)
                }
            }
        }
    }
}
