// patches/src/main/kotlin/app/zaxor/patches/chatgpt/privacy/BiometricLockPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Non-root Biometric & Device Credential App Lock

package app.zaxor.patches.chatgpt.privacy

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_PRIVACY
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.LOCK_ACTIVITY_NAME
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import org.w3c.dom.Element

private val lockTimeoutOption = stringOption(
    key = "lockTimeoutSec",
    default = "60",
    values = mapOf(
        "Immediate (0s)" to "0",
        "30 seconds" to "30",
        "1 minute (Recommended)" to "60",
        "5 minutes" to "300",
        "15 minutes" to "900",
    ),
    title = "Default re-lock timeout",
    description = "Grace period after leaving ChatGPT before asking for fingerprint/face/PIN again (changeable live in Settings).",
    required = true,
) { it != null && it.toIntOrNull() in 0..3600 }

@Suppress("unused")
val biometricLockPatch = patch(
    name = "Biometric / PIN app lock",
    description = "Locks ChatGPT with Android's standard Fingerprint, Face, PIN, or Pattern screen lock on launch and resume after a configurable timeout. 100% non-root. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_PRIVACY)
    dependsOn(chatGptSettingsMenuPatch)
    lockTimeoutOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.BIOMETRIC_APP_LOCK)
        applyChatGptDefault("cg_lock_timeout_sec", lockTimeoutOption.value ?: "60")

        document("AndroidManifest.xml").use { doc ->
            val application = doc.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("ChatGPT: AndroidManifest.xml missing <application>.")
            val activities = application.getElementsByTagName("activity")
            val exists = (0 until activities.length).any {
                (activities.item(it) as? Element)?.getAttribute("android:name") == LOCK_ACTIVITY_NAME
            }
            if (!exists) {
                application.appendChild(
                    doc.createElement("activity").apply {
                        setAttribute("android:name", LOCK_ACTIVITY_NAME)
                        setAttribute("android:exported", "false")
                        setAttribute("android:excludeFromRecents", "true")
                        setAttribute("android:theme", "@android:style/Theme.Translucent.NoTitleBar")
                    },
                )
            }
        }
    }
}
