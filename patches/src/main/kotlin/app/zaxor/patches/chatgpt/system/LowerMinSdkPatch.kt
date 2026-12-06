// patches/src/main/kotlin/app/zaxor/patches/chatgpt/system/LowerMinSdkPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Lower Android minSdkVersion for Android 10-11 compatibility
// Portions derived from nguoimegame/ApkPatches (GPL-3.0). Modified 2026-12-06 by KazeXor.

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

private val targetMinSdkOption = stringOption(
    key = "targetMinSdk",
    default = "30",
    values = mapOf(
        "Android 11 (API 30 — Recommended)" to "30",
        "Android 10 (API 29)" to "29",
        "Android 12 (API 31)" to "31",
        "Android 9 (API 28 — Experimental)" to "28",
    ),
    title = "Target minSdkVersion",
    description = "Minimum Android API level written into AndroidManifest.xml so newer ChatGPT builds can install on Android 10/11 devices.",
    required = true,
) { it in setOf("28", "29", "30", "31") }

@Suppress("unused")
val lowerMinSdkPatch = patch(
    name = "Lower minSdkVersion (Android 10/11)",
    description = "Lowers ChatGPT's AndroidManifest.xml minSdkVersion from API 32 (Android 12L) to API 30 (Android 11) or API 29 (Android 10) for older devices. [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)
    targetMinSdkOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.LOWER_MIN_SDK)
        val targetSdk = (targetMinSdkOption.value ?: "30").toIntOrNull()
            ?: throw PatchException("Invalid targetMinSdk value.")

        document("AndroidManifest.xml").use { doc ->
            val manifest = doc.documentElement
            val usesSdkNodes = doc.getElementsByTagName("uses-sdk")
            val usesSdk = if (usesSdkNodes.length > 0) {
                usesSdkNodes.item(0) as Element
            } else {
                doc.createElement("uses-sdk").also {
                    manifest.insertBefore(it, manifest.firstChild)
                }
            }
            val currentMin = usesSdk.getAttribute("android:minSdkVersion").toIntOrNull()
            if (currentMin == null || currentMin > targetSdk) {
                usesSdk.setAttribute("android:minSdkVersion", targetSdk.toString())
            }
        }
    }
}
