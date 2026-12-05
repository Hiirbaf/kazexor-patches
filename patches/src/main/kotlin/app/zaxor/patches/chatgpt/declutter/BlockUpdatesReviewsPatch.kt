// patches/src/main/kotlin/app/zaxor/patches/chatgpt/declutter/BlockUpdatesReviewsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / R8-resilient Play Core in-app update & review blocker
// Portions derived from ineednotitle/Proteus-Patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.declutter

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.smaliRegisterName
import app.zaxor.patches.chatgpt.shared.stringConstantOrNull
import app.zaxor.patches.chatgpt.shared.stringConstants
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val APP_UPDATE_INFO = "Lcom/google/android/play/core/appupdate/AppUpdateInfo;"
private const val APP_UPDATE_MANAGER = "Lcom/google/android/play/core/appupdate/AppUpdateManager;"
private const val REVIEW_MANAGER = "Lcom/google/android/play/core/review/ReviewManager;"
private const val UPDATE_NOT_AVAILABLE = 1

private val INVOKE_OPCODES = setOf(
    Opcode.INVOKE_VIRTUAL,
    Opcode.INVOKE_VIRTUAL_RANGE,
    Opcode.INVOKE_INTERFACE,
    Opcode.INVOKE_INTERFACE_RANGE,
)

private val MOVE_RESULT_OPCODES = setOf(
    Opcode.MOVE_RESULT,
    Opcode.MOVE_RESULT_OBJECT,
    Opcode.MOVE_RESULT_WIDE,
)

@Suppress("unused")
val blockUpdatesReviewsPatch = patch(
    name = "Block in-app update & review prompts",
    description = "Prevents Google Play Core in-app update nags and automatic store review popups (including R8-obfuscated Play Core calls) so your patched ChatGPT version stays undisturbed. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_DECLUTTER)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.BLOCK_UPDATES_REVIEWS)

        var hookedCount = 0

        // 1. R8-resilient Play Core hooks verified on obfuscated ChatGPT 1.2026.335+ builds.
        val updateRequestTargets = mutableListOf<Pair<String, Method>>()
        val reviewRequestTargets = mutableListOf<Pair<String, Method>>()
        val reviewLaunchTargets = mutableListOf<Pair<String, Method>>()

        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in def.methods) {
                val strs = m.stringConstants()
                if (strs.isEmpty()) continue
                if ("PlayCore" in strs && "requestUpdateInfo(%s)" in strs) {
                    updateRequestTargets += def.type to m
                }
                if ("PlayCore" in strs && "requestInAppReview (%s)" in strs) {
                    reviewRequestTargets += def.type to m
                }
                if ("confirmation_intent" in strs && "window_flags" in strs && "result_receiver" in strs) {
                    reviewLaunchTargets += def.type to m
                }
            }
        }

        // 1a. In-App Update requestUpdateInfo(%s): filter Play Core service proxy in-place (zero temp registers) -> graceful failed Task.
        for ((owner, m) in updateRequestTargets) {
            val target = mutableClassDefBy(owner).methods.first {
                it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
            }
            val code = target.implementation?.instructions?.toList() ?: continue
            val ifNezIdx = code.indexOfFirst { it.opcode == Opcode.IF_NEZ }
            if (ifNezIdx > 0 && code[ifNezIdx - 1].opcode == Opcode.IGET_OBJECT) {
                val igetInsn = code[ifNezIdx - 1]
                val fieldRef = (igetInsn as? ReferenceInstruction)?.reference as? FieldReference ?: continue
                val serviceReg = (code[ifNezIdx] as OneRegisterInstruction).registerA
                if ((igetInsn as? OneRegisterInstruction)?.registerA != serviceReg) continue
                val regName = target.smaliRegisterName(serviceReg)
                target.addInstructions(
                    ifNezIdx,
                    """
                        invoke-static/range {$regName .. $regName}, $RUNTIME_CLASS->filterPlayCoreService(Ljava/lang/Object;)Ljava/lang/Object;
                        move-result-object $regName
                        check-cast $regName, ${fieldRef.type}
                    """.trimIndent(),
                )
                hookedCount++
            }
        }

        // 1b. In-App Review launch (confirmation_intent): flip ReviewInfo.isNoOp() to true when blocked -> clean no-op Task.
        for ((owner, m) in reviewLaunchTargets) {
            val target = mutableClassDefBy(owner).methods.first {
                it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
            }
            val code = target.implementation?.instructions?.toList() ?: continue
            val igetIdx = code.indexOfFirst { it.opcode == Opcode.IGET_BOOLEAN }
            if (igetIdx >= 0 && code.getOrNull(igetIdx + 1)?.opcode == Opcode.IF_EQZ) {
                val reg = (code[igetIdx] as OneRegisterInstruction).registerA
                if (reg < 16) {
                    val regName = target.smaliRegisterName(reg)
                    val label = "zaxor_review_noop_$hookedCount"
                    target.addInstructionsWithLabels(
                        igetIdx + 1,
                        """
                            if-nez $regName, :$label
                            invoke-static {}, $RUNTIME_CLASS->shouldBlockUpdates()Z
                            move-result $regName
                        """.trimIndent(),
                        ExternalLabel(label, target.getInstruction(igetIdx + 1)),
                    )
                    hookedCount++
                }
            }
        }

        // 1c. In-App Review requestInAppReview (%s): filter remote review binder in-place (zero temp registers) -> graceful fallback.
        for ((owner, m) in reviewRequestTargets) {
            val target = mutableClassDefBy(owner).methods.first {
                it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
            }
            val code = target.implementation?.instructions?.toList() ?: continue
            val strIdx = code.indexOfFirst { it.stringConstantOrNull() == "requestInAppReview (%s)" }
            if (strIdx >= 0) {
                val ifNezIdx = (strIdx + 1 until minOf(strIdx + 8, code.size)).firstOrNull {
                    code[it].opcode == Opcode.IF_NEZ && code[it - 1].opcode == Opcode.IGET_OBJECT
                }
                if (ifNezIdx != null) {
                    val igetInsn = code[ifNezIdx - 1]
                    val fieldRef = (igetInsn as? ReferenceInstruction)?.reference as? FieldReference ?: continue
                    val serviceReg = (code[ifNezIdx] as OneRegisterInstruction).registerA
                    if ((igetInsn as? OneRegisterInstruction)?.registerA != serviceReg) continue
                    val regName = target.smaliRegisterName(serviceReg)
                    target.addInstructions(
                        ifNezIdx,
                        """
                            invoke-static/range {$regName .. $regName}, $RUNTIME_CLASS->filterPlayCoreService(Ljava/lang/Object;)Ljava/lang/Object;
                            move-result-object $regName
                            check-cast $regName, ${fieldRef.type}
                        """.trimIndent(),
                    )
                    hookedCount++
                }
            }
        }

        // 2. Also handle unobfuscated Play Core classes when present on older / non-R8 builds.
        val candidates = mutableListOf<String>()
        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hasTarget = def.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    ins.opcode in INVOKE_OPCODES &&
                        ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.definingClass in
                        setOf(APP_UPDATE_INFO, APP_UPDATE_MANAGER, REVIEW_MANAGER)
                } == true
            }
            if (hasTarget) candidates += def.type
        }

        for (owner in candidates) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                val instructions = method.implementation?.instructions?.toList() ?: continue
                val replacements = sortedMapOf<Int, String>()

                instructions.forEachIndexed { index, ins ->
                    if (ins.opcode !in INVOKE_OPCODES) return@forEachIndexed
                    val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference ?: return@forEachIndexed
                    val next = instructions.getOrNull(index + 1)

                    when {
                        ref.definingClass == APP_UPDATE_INFO && ref.name == "updateAvailability" && ref.returnType == "I" -> {
                            if (next is OneRegisterInstruction && next.opcode == Opcode.MOVE_RESULT && next.registerA < 16) {
                                replacements[index + 1] = "const/4 v${next.registerA}, 0x$UPDATE_NOT_AVAILABLE"
                            }
                        }
                        ref.definingClass == APP_UPDATE_INFO && ref.name == "isUpdateTypeAllowed" && ref.returnType == "Z" -> {
                            if (next is OneRegisterInstruction && next.opcode == Opcode.MOVE_RESULT && next.registerA < 16) {
                                replacements[index + 1] = "const/4 v${next.registerA}, 0x0"
                            }
                        }
                        ref.definingClass == APP_UPDATE_MANAGER && ref.name == "startUpdateFlowForResult" -> {
                            if (next is OneRegisterInstruction && next.opcode == Opcode.MOVE_RESULT && next.registerA < 16) {
                                replacements[index] = "const/4 v${next.registerA}, 0x0"
                                replacements[index + 1] = "nop"
                            } else if (next?.opcode !in MOVE_RESULT_OPCODES) {
                                replacements[index] = "nop"
                            }
                        }
                        ref.definingClass == REVIEW_MANAGER &&
                            (ref.name == "requestReviewFlow" || ref.name == "launchReviewFlow") &&
                            next?.opcode !in MOVE_RESULT_OPCODES -> {
                            replacements[index] = "nop"
                        }
                    }
                }

                replacements.entries.sortedByDescending { it.key }.forEach { (idx, smali) ->
                    method.replaceInstruction(idx, smali)
                    hookedCount++
                }
            }
        }

        if (hookedCount == 0) {
            throw PatchException("ChatGPT: no Play Core in-app update or review hook target matched.")
        }
    }
}
