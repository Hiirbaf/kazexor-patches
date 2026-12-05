// patches/src/main/kotlin/app/zaxor/patches/chatgpt/privacy/RemoveTelemetryPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Unified Loki + Proteus telemetry & tracker elimination
// Portions derived from lokesh-sparrow/loki-patches and ineednotitle/Proteus-Patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_PRIVACY
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.ensureMinimumLocals
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.paramTypeStrings
import app.zaxor.patches.chatgpt.shared.stringConstantOrNull
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import org.w3c.dom.Element

private val TELEMETRY_DOMAINS = listOf(
    "ingest.sentry.io",
    "browser-intake-datadoghq.com",
    "datadoghq.com",
    "datadoghq.eu",
    "api.segment.io",
    "cdn-settings.segment.com",
    "bzr.openai.com",
    "android.chat.openai.com/ces/",
    "events.statsigapi.net",
    "statsigapi.net/v1/rgstr",
    "api.bitdrift.io",
)

private val TRACKER_PERMISSIONS = setOf(
    "com.google.android.gms.permission.AD_ID",
    "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
    "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
    "android.permission.ACCESS_ADSERVICES_TOPICS",
    "android.permission.AD_SERVICES_CONFIG",
)

private val TRACKER_PROVIDERS = setOf(
    "com.datadog.android.rum.DdRumContentProvider",
    "io.sentry.ndk.SentryNdkPreloadProvider",
)

private val TRACKER_STARTUP_META = setOf(
    "io.bitdrift.capture.ContextHolder",
    "io.sentry.gradle-plugin-integrations",
)

private const val OAI_ANALYTICS_EVENT = "Lcom/openai/valdi/oai/platform/OAIAnalyticsEvent;"
private const val BITDRIFT_SESSION_CFG = "Lio/bitdrift/capture/providers/session/SessionStrategy\$Configuration;"

private fun isTelemetryString(value: String): Boolean {
    if (value.startsWith("https://docs.sentry.io")) return false
    return TELEMETRY_DOMAINS.any { value.contains(it) }
}

/**
 * Combines Loki's live-toggleable telemetry URL redirection with Proteus's manifest hardening
 * and version-resilient shape-based no-ops for OpenAI Valdi Analytics & Bitdrift session replay.
 * Deliberately leaves chat API (`backend-api`), Statsig feature evaluation, login, and FCM intact.
 */
@Suppress("unused")
val removeTelemetryPatch = patch(
    name = "Remove telemetry & trackers",
    description = "Blocks Sentry crash/replay, Datadog RUM, Segment, Bitdrift session replay, OpenAI CES event endpoints, Valdi analytics, and AD_ID/install-referrer permissions without affecting chats, login, or push notifications. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_PRIVACY)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.REMOVE_TELEMETRY)

        // 1. Manifest hardening: disable Sentry flags, remove Datadog/Sentry providers, Bitdrift startup, and AD_ID.
        document("AndroidManifest.xml").use { doc ->
            val manifest = doc.documentElement
            val application = doc.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("ChatGPT: AndroidManifest.xml missing <application>.")

            listOf("uses-permission", "uses-permission-sdk-23").forEach { tag ->
                val nodes = doc.getElementsByTagName(tag)
                for (i in nodes.length - 1 downTo 0) {
                    val el = nodes.item(i) as Element
                    val name = el.getAttribute("android:name")
                    if (name in TRACKER_PERMISSIONS || name.startsWith("android.permission.ACCESS_ADSERVICES_")) {
                        manifest.removeChild(el)
                    }
                }
            }

            val providers = doc.getElementsByTagName("provider")
            for (i in providers.length - 1 downTo 0) {
                val el = providers.item(i) as Element
                if (el.getAttribute("android:name") in TRACKER_PROVIDERS) {
                    el.parentNode?.removeChild(el)
                }
            }

            val metaNodes = doc.getElementsByTagName("meta-data")
            for (i in metaNodes.length - 1 downTo 0) {
                val el = metaNodes.item(i) as Element
                if (el.getAttribute("android:name") in TRACKER_STARTUP_META) {
                    el.parentNode?.removeChild(el)
                }
            }

            val existingMeta = (0 until application.getElementsByTagName("meta-data").length)
                .map { application.getElementsByTagName("meta-data").item(it) as Element }
                .associateBy { it.getAttribute("android:name") }
            listOf(
                "io.sentry.enabled" to "false",
                "io.sentry.traces.sample-rate" to "0",
                "io.sentry.session-replay.session-sample-rate" to "0",
                "io.sentry.anr.enable" to "false",
            ).forEach { (name, value) ->
                val el = existingMeta[name] ?: doc.createElement("meta-data").also {
                    it.setAttribute("android:name", name)
                    application.appendChild(it)
                }
                el.setAttribute("android:value", value)
            }
        }

        // 2. Live-toggleable URL redirection for Sentry / Datadog / Segment / Bitdrift / OpenAI CES.
        var redirectedUrls = 0
        var neutralizedTrackers = 0
        val urlOwners = mutableListOf<String>()
        val trackerOwners = mutableListOf<String>()

        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            if (def.methods.any { m ->
                    m.implementation?.instructions?.any { ins ->
                        ins.stringConstantOrNull()?.let(::isTelemetryString) == true
                    } == true
                }
            ) {
                urlOwners += def.type
            }
            if (def.methods.any { m ->
                    m.name != "<init>" && m.name != "<clinit>" &&
                        m.returnType == "V" && m.implementation != null && (
                        (m.name == "track" && m.paramTypeStrings() == listOf(OAI_ANALYTICS_EVENT)) ||
                            BITDRIFT_SESSION_CFG in m.paramTypeStrings()
                        )
                }
            ) {
                trackerOwners += def.type
            }
        }

        for (owner in urlOwners) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                val code = method.implementation?.instructions?.toList() ?: continue
                val hits = code.withIndex().mapNotNull { (idx, ins) ->
                    if (ins.opcode != Opcode.CONST_STRING && ins.opcode != Opcode.CONST_STRING_JUMBO) return@mapNotNull null
                    val str = ins.stringConstantOrNull() ?: return@mapNotNull null
                    if (isTelemetryString(str)) idx to (ins as OneRegisterInstruction).registerA else null
                }
                hits.sortedByDescending { it.first }.forEach { (idx, reg) ->
                    method.addInstructions(
                        idx + 1,
                        """
                            invoke-static/range {v$reg .. v$reg}, $RUNTIME_CLASS->filterTelemetryUrl(Ljava/lang/String;)Ljava/lang/String;
                            move-result-object v$reg
                        """.trimIndent(),
                    )
                    redirectedUrls++
                }
            }
        }

        // 3. Version-resilient shape-based no-ops for OAIAnalyticsEvent.track() and Bitdrift bootstrap.
        for (owner in trackerOwners) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                if (method.name == "<init>" || method.name == "<clinit>") continue
                if (method.returnType != "V" || method.implementation == null) continue
                val params = method.paramTypeStrings()
                val isOaiTrack = method.name == "track" && params == listOf(OAI_ANALYTICS_EVENT)
                val isBitdriftInit = BITDRIFT_SESSION_CFG in params
                if (!isOaiTrack && !isBitdriftInit) continue

                if (ensureMinimumLocals(method, 1)) {
                    val label = "zaxor_tele_allow_$neutralizedTrackers"
                    method.addInstructionsWithLabels(
                        0,
                        """
                            invoke-static {}, $RUNTIME_CLASS->shouldBlockTelemetry()Z
                            move-result v0
                            if-eqz v0, :$label
                            return-void
                        """.trimIndent(),
                        ExternalLabel(label, method.getInstruction(0)),
                    )
                } else {
                    method.addInstructions(0, "return-void")
                }
                neutralizedTrackers++
            }
        }

        if (redirectedUrls == 0 && neutralizedTrackers == 0) {
            throw PatchException("ChatGPT telemetry: no telemetry URL or analytics entrypoint found.")
        }
    }
}
