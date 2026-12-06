// patches/src/main/kotlin/app/zaxor/patches/chatgpt/chats/VoiceMediaSpeakerPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Rootless DEX port of ChatGPT-Speaker media audio routing
// Inspired by Hashxxl/io.github.hashxxl.chatgptspeaker (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.chats

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_CHATS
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

private const val AUDIO_MANAGER = "Landroid/media/AudioManager;"
private const val AUDIO_DEVICE_INFO = "Landroid/media/AudioDeviceInfo;"
private const val AUDIO_ATTR_BUILDER = "Landroid/media/AudioAttributes\$Builder;"

private val AUDIO_CALL_MAP: Map<String, ImmutableMethodReference> = mapOf(
    "$AUDIO_MANAGER->setMode(I)V" to
        ImmutableMethodReference(RUNTIME_CLASS, "setAudioMode", listOf(AUDIO_MANAGER, "I"), "V"),
    "$AUDIO_MANAGER->setSpeakerphoneOn(Z)V" to
        ImmutableMethodReference(RUNTIME_CLASS, "setSpeakerphoneOn", listOf(AUDIO_MANAGER, "Z"), "V"),
    "$AUDIO_MANAGER->setCommunicationDevice($AUDIO_DEVICE_INFO)Z" to
        ImmutableMethodReference(RUNTIME_CLASS, "setCommunicationDevice", listOf(AUDIO_MANAGER, AUDIO_DEVICE_INFO), "Z"),
    "$AUDIO_ATTR_BUILDER->setUsage(I)$AUDIO_ATTR_BUILDER" to
        ImmutableMethodReference(RUNTIME_CLASS, "setAudioUsage", listOf(AUDIO_ATTR_BUILDER, "I"), AUDIO_ATTR_BUILDER),
)

private val respectExternalHeadphonesOption = booleanOption(
    key = "respectExternalHeadphones",
    default = true,
    title = "Respect Bluetooth & wired headphones",
    description = "When headphones or Bluetooth audio are connected, keep voice audio routed to them instead of forcing the phone speaker.",
)

/**
 * Rootless bytecode port of ChatGPT-Speaker: intercepts ChatGPT's Voice Mode audio calls to
 * route output through the full-volume media stream/speaker instead of the quiet VoIP earpiece.
 */
@Suppress("unused")
val voiceMediaSpeakerPatch = patch(
    name = "Voice media speaker routing",
    description = "Routes ChatGPT Voice Mode audio to the normal full-volume media speaker instead of the quiet VoIP call stream, with automatic Bluetooth/wired headphone detection. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_CHATS)
    dependsOn(chatGptSettingsMenuPatch)
    respectExternalHeadphonesOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.VOICE_MEDIA_SPEAKER)
        applyChatGptDefault(
            "cg_speaker_respect_external",
            (respectExternalHeadphonesOption.value ?: true).toString(),
        )

        val ownerTypes = mutableListOf<String>()
        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val matches = def.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ((ins as ReferenceInstruction).reference as? MethodReference)?.toString() in AUDIO_CALL_MAP
                } == true
            }
            if (matches) ownerTypes += def.type
        }

        for (owner in ownerTypes) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                val code = method.implementation?.instructions?.toList() ?: continue
                code.indices.reversed().forEach { index ->
                    val ins = code[index]
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEach
                    val ref = ((ins as ReferenceInstruction).reference as? MethodReference)?.toString() ?: return@forEach
                    val replacement = AUDIO_CALL_MAP[ref] ?: return@forEach
                    method.replaceVirtualWithStatic(index, method.getInstruction(index), replacement)
                }
            }
        }
    }
}
