// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/OrientationControlPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Live screen orientation control (Auto / Portrait / Landscape)

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.replaceVirtualWithStatic
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

private val defaultOrientationOption = stringOption(
    key = "defaultOrientationMode",
    default = "auto",
    values = mapOf(
        "Auto-Rotate (All Directions)" to "auto",
        "Lock Portrait" to "portrait",
        "Lock Landscape" to "landscape",
        "System Default" to "system",
    ),
    title = "Default orientation mode",
    description = "Orientation applied when Screen Orientation Control is enabled in ChatGPT X0R Settings.",
    required = true,
) { it in setOf("auto", "portrait", "landscape", "system") }

@Suppress("unused")
val orientationControlPatch = patch(
    name = "Screen orientation control",
    description = "Allows full auto-rotation, portrait lock, or landscape lock across ChatGPT screens and overrides app-forced orientation locks live. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)
    defaultOrientationOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.ORIENTATION_CONTROL)
        applyChatGptDefault("cg_orientation_mode", defaultOrientationOption.value ?: "auto")

        val replacement = ImmutableMethodReference(
            RUNTIME_CLASS,
            "interceptRequestedOrientation",
            listOf("Landroid/app/Activity;", "I"),
            "V",
        )
        val owners = mutableListOf<String>()
        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = def.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ((ins as ReferenceInstruction).reference as? MethodReference)?.let { ref ->
                            ref.name == "setRequestedOrientation" &&
                                ref.parameterTypes.map { it.toString() } == listOf("I") &&
                                ref.returnType == "V" &&
                                (ref.definingClass == "Landroid/app/Activity;" || ref.definingClass.endsWith("Activity;"))
                        } == true
                } == true
            }
            if (hits) owners += def.type
        }

        var rewritten = 0
        for (owner in owners) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                val code = method.implementation?.instructions?.toList() ?: continue
                code.indices.reversed().forEach { idx ->
                    val ins = code[idx]
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEach
                    val ref = (ins as ReferenceInstruction).reference as? MethodReference ?: return@forEach
                    if (ref.name == "setRequestedOrientation" &&
                        ref.parameterTypes.map { it.toString() } == listOf("I") &&
                        ref.returnType == "V" &&
                        (ref.definingClass == "Landroid/app/Activity;" || ref.definingClass.endsWith("Activity;"))
                    ) {
                        if (method.replaceVirtualWithStatic(idx, method.getInstruction(idx), replacement)) {
                            rewritten++
                        }
                    }
                }
            }
        }
        if (rewritten == 0) {
            throw PatchException("ChatGPT: no Activity.setRequestedOrientation call site found.")
        }
    }
}
