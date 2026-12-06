// patches/src/main/kotlin/app/zaxor/patches/messenger/conversations/ChatPreviewLongPressPatch.kt
package app.zaxor.patches.messenger.conversations

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.APPEARANCE_NAV_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_CONVERSATIONS
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.invokeRegisters
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

private const val PREVIEW_DIALOG =
    "Lcom/facebook/messaging/threadlist/threaditemmenu/preview/InboxThreadPreviewDialogFragment;"
private const val MC_UNSAFE = "Lcom/facebook/mobileconfig/factory/MobileConfigUnsafeContext;"

@Suppress("unused")
val chatPreviewLongPressPatch = bytecodePatch(
    name = "Preview chats on long press & bigger preview",
    description = "Enables Messenger's long-press chat preview (peek without marking read) and expands the preview to 65% height with drag-to-scroll support. [Toggle in Settings: Restart]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_CONVERSATIONS)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.CHAT_PREVIEW_LONG_PRESS)
        var hooked = 0

        // 1) Dynamically locate builder allocating InboxThreadPreviewDialogFragment and its callers to extract MC flags
        var builderId: String? = null
        classDefForEach { cls ->
            if (builderId != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.implementation == null || m.returnType != "Z") continue
                val allocatesPreview = m.implementation!!.instructions.any { ins ->
                    ins.opcode == Opcode.NEW_INSTANCE &&
                        ((ins as ReferenceInstruction).reference as? TypeReference)?.type == PREVIEW_DIALOG
                }
                if (allocatesPreview) {
                    builderId = m.hookId()
                    break
                }
            }
        }
        val bId = builderId
        if (bId != null) {
            val callers = mutableListOf<Triple<String, String, Set<Long>>>()
            classDefForEach { cls ->
                if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
                for (m in cls.methods) {
                    val code = m.implementation?.instructions?.toList() ?: continue
                    val callsBuilder = code.any { ins ->
                        val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference ?: return@any false
                        "${ref.definingClass}->${ref.name}(${ref.parameterTypes.joinToString("")})${ref.returnType}" == bId
                    }
                    if (!callsBuilder) continue
                    val wides = code.filter { it.opcode == Opcode.CONST_WIDE }
                        .map { (it as WideLiteralInstruction).wideLiteral }.toSet()
                    callers.add(Triple(cls.type, m.hookId(), wides))
                }
            }
            if (callers.isNotEmpty()) {
                val commonBoolFlags = callers.map { it.third }
                    .reduce { a, b -> a.intersect(b) }
                    .filter { (it ushr 48) == 0x0101L || (it ushr 48) == 0x0081L }
                val mainPreviewFlag = commonBoolFlags.firstOrNull()
                val enableFlags = LinkedHashSet<Long>()
                val disableColdFlags = LinkedHashSet<Long>()
                if (mainPreviewFlag != null) {
                    enableFlags.add(mainPreviewFlag)
                    val configId = (mainPreviewFlag ushr 24) and 0xFFFFL
                    for ((_, _, wides) in callers) {
                        for (w in wides) {
                            if ((w ushr 48) == 0x2101L && ((w ushr 24) and 0xFFFFL) == configId) {
                                disableColdFlags.add(w)
                            }
                        }
                    }
                }
                // Also detect E2EE preview bool flag checked >= 2 times in a caller
                for ((clsType, methodId, _) in callers) {
                    val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
                    val code = m.implementation!!.instructions.toList()
                    val counts = HashMap<Long, Int>()
                    code.filter { it.opcode == Opcode.CONST_WIDE }.forEach {
                        val v = (it as WideLiteralInstruction).wideLiteral
                        if ((v ushr 48) == 0x0101L) counts[v] = (counts[v] ?: 0) + 1
                    }
                    counts.filter { it.value >= 2 && it.key !in disableColdFlags }.keys.forEach(enableFlags::add)
                }

                var flagHooks = 0
                for ((clsType, methodId, _) in callers) {
                    val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
                    val code = m.implementation!!.instructions.toList()
                    val sites = mutableListOf<Triple<Int, Int, String>>()
                    for (i in code.indices) {
                        if (code[i].opcode != Opcode.CONST_WIDE) continue
                        val lit = (code[i] as WideLiteralInstruction).wideLiteral
                        val helper = when (lit) {
                            in enableFlags -> "overrideChatPreviewFlag"
                            in disableColdFlags -> "overrideChatPreviewColdFlag"
                            else -> continue
                        }
                        for (j in i + 1 until minOf(code.size - 1, i + 6)) {
                            val ref = (code[j] as? ReferenceInstruction)?.reference as? MethodReference ?: continue
                            val isDirectMc = ref.definingClass == MC_UNSAFE && ref.returnType == "Z"
                            val isStaticMcWrapper = code[j].opcode == Opcode.INVOKE_STATIC &&
                                ref.returnType == "Z" &&
                                ref.parameterTypes.lastOrNull()?.toString() == "J" &&
                                classDefByOrNull(ref.definingClass)?.methods?.firstOrNull { wm ->
                                    wm.name == ref.name &&
                                        wm.parameterTypes.map { it.toString() } == ref.parameterTypes.map { it.toString() }
                                }?.implementation?.instructions?.any { wi ->
                                    ((wi as? ReferenceInstruction)?.reference as? MethodReference)?.definingClass == MC_UNSAFE
                                } == true
                            if ((isDirectMc || isStaticMcWrapper) && code[j + 1].opcode == Opcode.MOVE_RESULT) {
                                val r = (code[j + 1] as OneRegisterInstruction).registerA
                                sites.add(Triple(j + 2, r, helper))
                                break
                            }
                        }
                    }
                    for ((insertAt, reg, helper) in sites.sortedByDescending { it.first }) {
                        m.addInstructions(
                            insertAt,
                            """
                                invoke-static/range {v$reg .. v$reg}, $APPEARANCE_NAV_CLASS->$helper(Z)Z
                                move-result v$reg
                            """.trimIndent(),
                        )
                        flagHooks++
                        hooked++
                    }
                }
                if (flagHooks == 0) {
                    throw PatchException("Messenger chatPreviewLongPress: Matched callers but hooked 0 MobileConfig preview flags")
                }
            }
        }

        // 2) Bigger scrollable preview in InboxThreadPreviewDialogFragment.onCreateView
        val dlgCls = classDefByOrNull(PREVIEW_DIALOG)
        val onCreateView = dlgCls?.methods?.firstOrNull {
            it.name == "onCreateView" && it.implementation != null
        }
        if (onCreateView != null) {
            val m = mutableClassDefBy(dlgCls).methods.first { it.hookId() == onCreateView.hookId() }
            val code = m.implementation!!.instructions.toList()
            val edits = mutableListOf<Pair<Int, String>>()

            // 2a) Tap layer scroll forwarder after "InboxThreadPreviewDialogFragment.preview_tap" -> setTag -> iput-object
            val tagIdx = code.indexOfFirst { ins ->
                ((ins as? ReferenceInstruction)?.reference as? StringReference)?.string ==
                    "InboxThreadPreviewDialogFragment.preview_tap"
            }
            if (tagIdx >= 0) {
                val setTagIdx = (tagIdx + 1 until minOf(code.size, tagIdx + 6)).firstOrNull { j ->
                    ((code[j] as? ReferenceInstruction)?.reference as? MethodReference)?.name == "setTag"
                }
                if (setTagIdx != null) {
                    val viewReg = code[setTagIdx].invokeRegisters().firstOrNull()
                    if (viewReg != null) {
                        edits.add(
                            (setTagIdx + 1) to
                                "invoke-static/range {v$viewReg .. v$viewReg}, $APPEARANCE_NAV_CLASS->attachPreviewScrollForwarder(Landroid/view/View;)V",
                        )
                    }
                }
            }

            // 2b) Expand preview height (65% of maxAvailable) before Math.min(height, least)
            val minIdx = code.indexOfFirst { ins ->
                ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.toString() ==
                    "Ljava/lang/Math;->min(II)I"
            }
            if (minIdx >= 3) {
                val minRegs = code[minIdx].invokeRegisters()
                val hReg = minRegs.getOrNull(0)
                val leastReg = minRegs.getOrNull(1)
                // Look back for iput of most (preceding iput of height)
                val iputs = (maxOf(0, minIdx - 6) until minIdx).filter { code[it].opcode == Opcode.IPUT }
                val mostReg = iputs.firstOrNull()?.let { (code[it] as TwoRegisterInstruction).registerA }
                val insertBefore = iputs.firstOrNull() ?: minIdx
                if (hReg != null && leastReg != null && mostReg != null && hReg < 16 && leastReg < 16 && mostReg < 16) {
                    edits.add(
                        insertBefore to """
                            invoke-static {v$hReg, v$mostReg}, $APPEARANCE_NAV_CLASS->previewHeight(II)I
                            move-result v$hReg
                            invoke-static {v$leastReg, v$hReg}, $APPEARANCE_NAV_CLASS->previewLeast(II)I
                            move-result v$leastReg
                        """.trimIndent(),
                    )
                }
            }

            for ((at, smali) in edits.sortedByDescending { it.first }) {
                if ('\n' in smali) m.addInstructions(at, smali) else m.addInstruction(at, smali)
                hooked++
            }
        }

        if (hooked == 0) {
            throw PatchException("Messenger chatPreviewLongPress: Could not hook chat preview flags or dialog")
        }
    }
}
