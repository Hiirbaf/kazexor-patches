// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/DisableHapticsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Disable token-streaming & UI haptic feedback + SafeVibrator
// Portions derived from nguoimegame/ApkPatches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.SAFE_VIBRATOR_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.replaceVirtualWithStatic
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

private const val VIEW = "Landroid/view/View;"
private const val VIBRATOR = "Landroid/os/Vibrator;"
private const val VIBRATION_EFFECT = "Landroid/os/VibrationEffect;"
private const val AUDIO_ATTRS = "Landroid/media/AudioAttributes;"
private const val VIBRATION_ATTRS = "Landroid/os/VibrationAttributes;"

private val HAPTIC_CALL_MAP: Map<String, ImmutableMethodReference> = mapOf(
    "$VIEW->performHapticFeedback(I)Z" to
        ImmutableMethodReference(RUNTIME_CLASS, "performHapticFeedback", listOf(VIEW, "I"), "Z"),
    "$VIEW->performHapticFeedback(II)Z" to
        ImmutableMethodReference(RUNTIME_CLASS, "performHapticFeedbackFlags", listOf(VIEW, "I", "I"), "Z"),
    "$VIBRATOR->vibrate(J)V" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "vibrate", listOf(VIBRATOR, "J"), "V"),
    "$VIBRATOR->vibrate(J$AUDIO_ATTRS)V" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "vibrate", listOf(VIBRATOR, "J", AUDIO_ATTRS), "V"),
    "$VIBRATOR->vibrate([JI)V" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "vibrate", listOf(VIBRATOR, "[J", "I"), "V"),
    "$VIBRATOR->vibrate([JI$AUDIO_ATTRS)V" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "vibrate", listOf(VIBRATOR, "[J", "I", AUDIO_ATTRS), "V"),
    "$VIBRATOR->vibrate($VIBRATION_EFFECT)V" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "vibrate", listOf(VIBRATOR, VIBRATION_EFFECT), "V"),
    "$VIBRATOR->vibrate($VIBRATION_EFFECT$AUDIO_ATTRS)V" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "vibrate", listOf(VIBRATOR, VIBRATION_EFFECT, AUDIO_ATTRS), "V"),
    "$VIBRATOR->vibrate($VIBRATION_EFFECT$VIBRATION_ATTRS)V" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "vibrate", listOf(VIBRATOR, VIBRATION_EFFECT, VIBRATION_ATTRS), "V"),
    "$VIBRATOR->cancel()V" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "cancel", listOf(VIBRATOR), "V"),
    "$VIBRATOR->hasVibrator()Z" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "hasVibrator", listOf(VIBRATOR), "Z"),
    "$VIBRATOR->hasAmplitudeControl()Z" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "hasAmplitudeControl", listOf(VIBRATOR), "Z"),
    "$VIBRATOR->areAllPrimitivesSupported([I)Z" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "areAllPrimitivesSupported", listOf(VIBRATOR, "[I"), "Z"),
    "$VIBRATOR->arePrimitivesSupported([I)[Z" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "arePrimitivesSupported", listOf(VIBRATOR, "[I"), "[Z"),
    "$VIBRATOR->areAllEffectsSupported([I)I" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "areAllEffectsSupported", listOf(VIBRATOR, "[I"), "I"),
    "$VIBRATOR->areEffectsSupported([I)[I" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "areEffectsSupported", listOf(VIBRATOR, "[I"), "[I"),
    "$VIBRATOR->getPrimitiveDurations([I)[I" to
        ImmutableMethodReference(SAFE_VIBRATOR_CLASS, "getPrimitiveDurations", listOf(VIBRATOR, "[I"), "[I"),
)

@Suppress("unused")
val disableHapticsPatch = patch(
    name = "Disable haptic feedback & SafeVibrator",
    description = "Silences continuous vibration while ChatGPT streams responses and wraps all 14 android.os.Vibrator calls with crash-proof SafeVibrator guards for tablets and custom ROMs. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.DISABLE_HAPTICS)

        val ownerTypes = mutableListOf<String>()
        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = def.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ((ins as ReferenceInstruction).reference as? MethodReference)?.toString() in HAPTIC_CALL_MAP
                } == true
            }
            if (hits) ownerTypes += def.type
        }

        var rewritten = 0
        for (owner in ownerTypes) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                val code = method.implementation?.instructions?.toList() ?: continue
                code.indices.reversed().forEach { index ->
                    val ins = code[index]
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEach
                    val ref = ((ins as ReferenceInstruction).reference as? MethodReference)?.toString() ?: return@forEach
                    val target = HAPTIC_CALL_MAP[ref] ?: return@forEach
                    if (method.replaceVirtualWithStatic(index, method.getInstruction(index), target)) {
                        rewritten++
                    }
                }
            }
        }
        if (rewritten == 0) {
            throw PatchException("ChatGPT: no Vibrator or View.performHapticFeedback call site found.")
        }
    }
}
