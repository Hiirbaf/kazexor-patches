// patches/src/main/kotlin/app/zaxor/patches/netflix/privacy/BlockTelemetryPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Disable telemetry, AD_ID & analytics

package app.zaxor.patches.netflix.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.netflix.settings.netflixSettingsMenuPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_PRIVACY
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_PREFIX
import app.zaxor.patches.netflix.shared.NetflixConstants.RUNTIME_CLASS
import app.zaxor.patches.netflix.shared.NetflixFeatureId
import app.zaxor.patches.netflix.shared.applyNetflixDefault
import app.zaxor.patches.netflix.shared.markNetflixFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import org.w3c.dom.Element

@Suppress("unused")
val blockTelemetryPatch = patch(
    name = "Block telemetry & analytics",
    description = "Strips Advertising ID / Install Referrer permissions, disables Firebase Analytics collection, and suppresses non-essential CL/Bugsnag telemetry uploads. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_PRIVACY)
    compatibleWith(COMPATIBILITY_NETFLIX)
    dependsOn(netflixSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    val stripAdId by booleanOption(
        key = "stripAdId",
        default = true,
        title = "Strip AD_ID & Install Referrer permissions",
        description = "Removes com.google.android.gms.permission.AD_ID and Play Install Referrer permissions from AndroidManifest.xml.",
        required = true,
    )

    execute {
        markNetflixFeatureApplied(NetflixFeatureId.BLOCK_TELEMETRY)
        applyNetflixDefault("nf_block_telemetry_strict", (stripAdId == true).toString())

        document("AndroidManifest.xml").use { manifest ->
            val root = manifest.documentElement
            val application = manifest.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("Netflix: AndroidManifest.xml missing <application> element.")

            if (stripAdId == true) {
                val perms = root.getElementsByTagName("uses-permission")
                val toRemove = mutableListOf<Element>()
                for (i in 0 until perms.length) {
                    val el = perms.item(i) as? Element ?: continue
                    val name = el.getAttribute("android:name")
                    if (name == "com.google.android.gms.permission.AD_ID" ||
                        name == "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE"
                    ) {
                        toRemove += el
                    }
                }
                toRemove.forEach { it.parentNode?.removeChild(it) }
            }

            fun upsertMetaData(name: String, value: String) {
                val metas = application.getElementsByTagName("meta-data")
                for (i in 0 until metas.length) {
                    val el = metas.item(i) as? Element ?: continue
                    if (el.getAttribute("android:name") == name) {
                        el.setAttribute("android:value", value)
                        return
                    }
                }
                application.appendChild(
                    manifest.createElement("meta-data").apply {
                        setAttribute("android:name", name)
                        setAttribute("android:value", value)
                    },
                )
            }

            upsertMetaData("firebase_analytics_collection_deactivated", "true")
            upsertMetaData("google_analytics_adid_collection_enabled", "false")
        }

        // Guard Netflix CL Logger void methods (logEvent / flush) cleanly when telemetry blocking is enabled.
        val clLogger = classDefByOrNull("Lcom/netflix/cl/Logger;")
        if (clLogger != null) {
            val mutableLogger = mutableClassDefBy(clLogger)
            for (method in mutableLogger.methods) {
                if (method.returnType != "V" || method.implementation == null) continue
                if (method.name != "logEvent" && method.name != "flush") continue
                val insns = method.implementation!!.instructions.toList()
                val returnVoidIdx = insns.indexOfLast { it.opcode == Opcode.RETURN_VOID }
                if (returnVoidIdx <= 0) continue
                if (method.implementation!!.registerCount <= method.parameterTypes.size + 1) continue

                method.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static {}, $RUNTIME_CLASS->shouldBlockTelemetry()Z
                        move-result v0
                        if-eqz v0, :zaxor_allow_cl
                        goto :zaxor_skip_cl
                        :zaxor_allow_cl
                        nop
                    """.trimIndent(),
                    ExternalLabel("zaxor_skip_cl", method.getInstruction(returnVoidIdx)),
                )
            }
        }

        // Also guard MonitoringLogger logException / logError static/instance void helpers if present.
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            if (!cls.type.startsWith("Lcom/netflix/mediaclient/log/")) return@classDefForEach
            val hasVoidLogger = cls.methods.any {
                it.returnType == "V" && (it.name == "logException" || it.name == "logError") && it.implementation != null
            }
            if (!hasVoidLogger) return@classDefForEach
            val mutableCls = mutableClassDefBy(cls)
            for (method in mutableCls.methods) {
                if (method.returnType != "V" || (method.name != "logException" && method.name != "logError")) continue
                val impl = method.implementation ?: continue
                val returnVoidIdx = impl.instructions.indexOfLast { it.opcode == Opcode.RETURN_VOID }
                if (returnVoidIdx <= 0 || impl.registerCount <= method.parameterTypes.size + 1) continue
                method.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static {}, $RUNTIME_CLASS->shouldBlockTelemetry()Z
                        move-result v0
                        if-eqz v0, :zaxor_allow_mon
                        goto :zaxor_skip_mon
                        :zaxor_allow_mon
                        nop
                    """.trimIndent(),
                    ExternalLabel("zaxor_skip_mon", method.getInstruction(returnVoidIdx)),
                )
            }
        }
    }
}
