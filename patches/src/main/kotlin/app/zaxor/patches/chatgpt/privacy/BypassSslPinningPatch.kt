// patches/src/main/kotlin/app/zaxor/patches/chatgpt/privacy/BypassSslPinningPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Opt-in User CA trust & OkHttp SSL pinning bypass

package app.zaxor.patches.chatgpt.privacy

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.util.returnEarly
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_PRIVACY
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.paramTypeStrings
import app.zaxor.patches.chatgpt.shared.stringConstants
import org.w3c.dom.Element

@Suppress("unused")
val bypassSslPinningPatch = patch(
    name = "Bypass SSL pinning",
    description = "Trusts user-installed CA certificates via network_security_config (preserving TLS hostname verification) and neutralizes OkHttp CertificatePinner for HTTPS debugging proxies (mitmproxy, Charles, HTTP Toolkit). [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_PRIVACY)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.BYPASS_SSL_PINNING)

        document("AndroidManifest.xml").use { doc ->
            val application = doc.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("ChatGPT: AndroidManifest.xml missing <application>.")
            application.setAttribute("android:networkSecurityConfig", "@xml/zaxor_network_security_config")
        }

        resourceFile("res/xml").mkdirs()
        resourceFile("res/xml/zaxor_network_security_config.xml").writeText(
            """
            <?xml version="1.0" encoding="utf-8"?>
            <network-security-config>
                <base-config cleartextTrafficPermitted="false">
                    <trust-anchors>
                        <certificates src="system" />
                        <certificates src="user" overridePins="true" />
                    </trust-anchors>
                </base-config>
            </network-security-config>
            """.trimIndent() + "\n",
        )

        // Shape-based OkHttp CertificatePinner.check(...) neutralization (preserves standard HostnameVerifier!).
        val pinnerOwners = mutableListOf<String>()
        classDefForEach { def ->
            if (def.methods.any { m ->
                    m.implementation != null &&
                        m.returnType == "V" &&
                        "Certificate pinning failure!" in m.stringConstants()
                }
            ) {
                pinnerOwners += def.type
            }
        }

        for (owner in pinnerOwners) {
            mutableClassDefBy(owner).methods.filter { m ->
                m.implementation != null &&
                    m.returnType == "V" &&
                    "Certificate pinning failure!" in m.stringConstants()
            }.forEach { it.returnEarly() }
        }
    }
}
