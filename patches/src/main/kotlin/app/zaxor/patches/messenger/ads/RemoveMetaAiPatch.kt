/*
 * Dynamic Meta AI MobileConfig prefix technique adapted from De-Vanced / ReVanced (GPL-3.0).
 * Plugin gate integration adapted from HushMessenger (GPL-3.0).
 */
package app.zaxor.patches.messenger.ads

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.OpcodesFilter
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_ADS_AI
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.RUNTIME_CLASS
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.ensureMessengerLifecycleHooked
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.hookPluginGates
import app.zaxor.patches.messenger.shared.injectRuntimeGuard
import app.zaxor.patches.messenger.shared.localRegisterCount
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import app.zaxor.patches.messenger.shared.parameterRegister
import app.zaxor.patches.messenger.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val MOBILE_CONFIG_UNSAFE_CONTEXT = "Lcom/facebook/mobileconfig/factory/MobileConfigUnsafeContext;"
private const val META_AI_KS_SUFFIX = "SearchAiagentImplementationsKillSwitch"

private val META_AI_DRAWER_PLUGINS = setOf(
    "com.facebook.messaging.navigation.plugins.aicreationfolder.folderitem.AiCreationFolderItem",
    "com.facebook.messaging.navigation.plugins.aihomefolder.folderitem.AiHomeFolderItem",
)

private val META_AI_PLUGIN_GATES = setOf(
    "com.facebook.messaging.inbox.tab.plugins.core.tabtoolbarbutton.aihomebutton.AiHomeButtonKillSwitch",
    "com.facebook.messaging.aibot.plugins.tab.tabcontent.MetaAiTabContentImplementation",
    "com.facebook.messaging.aiagent.plugins.tab.tabcontent.MuseTabContentImplementation",
    "com.facebook.messaging.search.aiagent.plugins.implementations.SearchAiagentImplementationsKillSwitch",
)

private fun Instruction.writesAnyRegister(targets: Set<Int>): Boolean {
    if (!opcode.setsRegister() || this !is OneRegisterInstruction) return false
    if (registerA in targets) return true
    return opcode.setsWideRegister() && (registerA + 1) in targets
}

internal object AiFabComponentFingerprint : Fingerprint(
    strings = listOf("AiFabComponent"),
    filters = OpcodesFilter.opcodesToFilters(Opcode.RETURN_OBJECT),
)

@Suppress("unused")
val removeMetaAiPatch = bytecodePatch(
    name = "Remove Meta AI",
    description = "Removes Meta AI surfaces (floating AI FAB, AI/MUSE bottom tabs, toolbar button, Create/Chat with AIs drawer items, and dynamic Meta AI MobileConfig flags). [Toggle in Settings: Live / Restart for tabs]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_ADS_AI)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.REMOVE_META_AI)
        var hooked = 0

        // 1) Dynamically extract the 7-digit Meta AI MobileConfig prefix & getter name from SearchAiagentImplementationsKillSwitch
        var extractedPrefix: String? = null
        var boolGetterName: String? = null
        classDefForEach { cls ->
            if (extractedPrefix != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                val code = m.implementation?.instructions?.toList() ?: continue
                if (m.stringConstants().none { it.endsWith(META_AI_KS_SUFFIX) }) continue
                var lastWide: Long? = null
                for (ins in code) {
                    if (ins.opcode == Opcode.CONST_WIDE) {
                        lastWide = (ins as WideLiteralInstruction).wideLiteral
                    } else if (ins.opcode == Opcode.INVOKE_INTERFACE) {
                        val ref = (ins as ReferenceInstruction).reference as? MethodReference ?: continue
                        if (ref.definingClass == MOBILE_CONFIG_UNSAFE_CONTEXT &&
                            ref.returnType == "Z" &&
                            ref.parameterTypes.map { it.toString() } == listOf("J") &&
                            lastWide != null
                        ) {
                            extractedPrefix = lastWide.toString().take(7)
                            boolGetterName = ref.name
                            break
                        }
                    }
                }
                if (extractedPrefix != null) break
            }
        }

        val prefix = extractedPrefix
            ?: throw PatchException("Messenger removeMetaAi: Could not extract Meta AI MobileConfig prefix from $META_AI_KS_SUFFIX")
        val getterName = boolGetterName
            ?: throw PatchException("Messenger removeMetaAi: Could not resolve MobileConfigUnsafeContext.(J)Z getter")

        val appOnCreate = ensureMessengerLifecycleHooked()
        if (appOnCreate.localRegisterCount() < 1) {
            throw PatchException("Messenger removeMetaAi: Application.onCreate needs >= 1 local register")
        }
        appOnCreate.addInstructions(
            0,
            """
                const-string v0, "$prefix"
                invoke-static {v0}, $RUNTIME_CLASS->setMetaAiFlagPrefix(Ljava/lang/String;)V
            """.trimIndent(),
        )

        // Resolve all concrete classes implementing MobileConfigUnsafeContext (directly or via interface/superclass hierarchy)
        val superMap = HashMap<String, String?>()
        val ifaceMap = HashMap<String, List<String>>()
        classDefForEach { cls ->
            superMap[cls.type] = cls.superclass
            ifaceMap[cls.type] = cls.interfaces.toList()
        }
        fun implementsMcUnsafe(type: String): Boolean {
            val visited = HashSet<String>()
            val queue = ArrayDeque<String>()
            queue.add(type)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                if (!visited.add(cur)) continue
                if (cur == MOBILE_CONFIG_UNSAFE_CONTEXT) return true
                ifaceMap[cur]?.forEach { queue.add(it) }
                superMap[cur]?.let { queue.add(it) }
            }
            return false
        }

        val mcTargets = mutableListOf<Pair<String, String>>()
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX) || AccessFlags.INTERFACE.isSet(cls.accessFlags)) return@classDefForEach
            if (!implementsMcUnsafe(cls.type)) return@classDefForEach
            for (m in cls.methods) {
                if (AccessFlags.STATIC.isSet(m.accessFlags) ||
                    m.name != getterName ||
                    m.returnType != "Z" ||
                    m.parameterTypes.map { it.toString() } != listOf("J") ||
                    m.implementation == null
                ) continue
                val p1 = m.parameterRegister(1)
                val p2 = p1 + 1
                if (p2 > 15) continue
                val code = m.implementation!!.instructions.toList()
                val paramRegs = setOf(p1, p2)
                if (code.any { it.writesAnyRegister(paramRegs) }) continue
                val returns = code.indices.filter { code[it].opcode == Opcode.RETURN }
                if (returns.isEmpty()) continue
                val allReturnsSafe = returns.all { idx ->
                    val r = (code[idx] as OneRegisterInstruction).registerA
                    r <= 15 && r != p1 && r != p2
                }
                if (allReturnsSafe) {
                    mcTargets.add(cls.type to m.hookId())
                }
            }
        }
        if (mcTargets.isEmpty()) {
            throw PatchException("Messenger removeMetaAi: No concrete $MOBILE_CONFIG_UNSAFE_CONTEXT->$getterName(J)Z implementation matched")
        }

        for ((clsType, methodId) in mcTargets) {
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            val p1 = m.parameterRegister(1)
            val p2 = p1 + 1
            val code = m.implementation!!.instructions.toList()
            val returnIndices = code.indices.filter { code[it].opcode == Opcode.RETURN }.sortedDescending()
            for (retIdx in returnIndices) {
                val retReg = (code[retIdx] as OneRegisterInstruction).registerA
                // replaceInstruction keeps branch targets jumping to retIdx routed through our override!
                m.replaceInstruction(
                    retIdx,
                    "invoke-static {v$p1, v$p2, v$retReg}, $RUNTIME_CLASS->overrideMetaAiFlag(JZ)Z",
                )
                m.addInstructions(
                    retIdx + 1,
                    """
                        move-result v$retReg
                        return v$retReg
                    """.trimIndent(),
                )
            }
            hooked++
        }

        // 2) Meta AI Floating Action Button (AiFabComponent render -> return null when enabled)
        AiFabComponentFingerprint.methodOrNull?.let { fabRender ->
            if (fabRender.localRegisterCount() >= 1) {
                fabRender.injectRuntimeGuard("shouldRemoveMetaAi", "const/4 v0, 0x0\nreturn-object v0")
                hooked++
            }
        }

        // 3) Drawer/Menu "Create an AI" & "Chat with AIs" visibility gates
        val drawerGateTargets = mutableListOf<Pair<String, String>>()
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.parameterTypes.isEmpty() && m.returnType == "Z" && m.implementation != null &&
                    m.stringConstants().any { it in META_AI_DRAWER_PLUGINS }
                ) {
                    drawerGateTargets.add(cls.type to m.hookId())
                }
            }
        }
        for ((clsType, methodId) in drawerGateTargets) {
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            if (m.localRegisterCount() >= 1) {
                m.injectRuntimeGuard("shouldRemoveMetaAi", "const/4 v0, 0x0\nreturn v0")
                hooked++
            }
        }

        // 4) AI toolbar button & AI/MUSE bottom tab plugin composite gates
        hooked += hookPluginGates(MessengerFeatureId.REMOVE_META_AI, META_AI_PLUGIN_GATES, required = false)

        if (hooked == 0) {
            throw PatchException("Messenger removeMetaAi: Could not match any Meta AI surface")
        }
    }
}
