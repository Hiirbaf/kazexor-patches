// patches/src/main/kotlin/app/zaxor/patches/chatgpt/system/SpoofAppSignaturePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / PackageInfo.CREATOR signature spoofing for ChatGPT
// Derived from ineednotitle/Proteus-Patches & jkennethcarino/adobo (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.system

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_SETTINGS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.SIGNATURE_SPOOF_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.indexAfterSuperCall
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.recordOriginalIdentity
import app.zaxor.patches.chatgpt.shared.resolveMainApplicationOnCreate
import app.zaxor.patches.chatgpt.shared.stringConstantOrNull
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import java.util.Base64

private val signatureOverrideOption = stringOption(
    key = "certificateBase64",
    default = "",
    title = "Certificate Base64 override (optional)",
    description = "Leave blank to auto-extract OpenAI's original DER certificate from the stock APK.",
    required = false,
) { raw ->
    raw == null || raw.isBlank() ||
        runCatching { Base64.getDecoder().decode(raw.replace(Regex("\\s+"), "")) }.isSuccess
}

@Suppress("unused")
val spoofAppSignaturePatch = patch(
    name = "Spoof app signature",
    description = "Proxies PackageInfo.CREATOR at startup so in-app PackageManager certificate checks see OpenAI's original signing certificate after Morphe re-signs the APK. Does not bypass server-side Play Integrity hardware attestation. [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_SETTINGS)
    dependsOn(chatGptSettingsMenuPatch)
    signatureOverrideOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.SPOOF_SIGNATURE)
        val identity = recordOriginalIdentity()
        val certB64 = signatureOverrideOption.value?.replace(Regex("\\s+"), "")?.takeIf { it.isNotEmpty() }
            ?: identity.certificateBase64.takeIf { it.isNotEmpty() }
            ?: throw PatchException(
                "ChatGPT Spoof Signature: could not extract certificate from APK. Supply certificateBase64 option.",
            )

        val spoofClass = mutableClassDefBy(SIGNATURE_SPOOF_CLASS)
        spoofClass.methods.forEach { method ->
            val code = method.implementation?.instructions?.toList() ?: return@forEach
            code.forEachIndexed { idx, ins ->
                when (ins.stringConstantOrNull()) {
                    "<zaxor-chatgpt-package>" -> {
                        val reg = (ins as OneRegisterInstruction).registerA
                        method.replaceInstruction(
                            idx,
                            BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, reg, ImmutableStringReference(identity.packageName)),
                        )
                    }
                    "<zaxor-chatgpt-signature>" -> {
                        val reg = (ins as OneRegisterInstruction).registerA
                        method.replaceInstruction(
                            idx,
                            BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, reg, ImmutableStringReference(certB64)),
                        )
                    }
                }
            }
        }

        val onCreate = resolveMainApplicationOnCreate()
        onCreate.addInstructions(
            onCreate.indexAfterSuperCall("onCreate"),
            "invoke-static {}, $SIGNATURE_SPOOF_CLASS->install()V",
        )
    }
}
