// patches/src/main/kotlin/app/zaxor/patches/messenger/conversations/UnsendSeveralMessagesPatch.kt
// Kotlin / Morphe Patcher 2.7 / Batch unsend multi-message picker on UnsendMessageDialogFragment

package app.zaxor.patches.messenger.conversations

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_CONVERSATIONS
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.INBOX_CHAT_CLASS
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.invokeRegisters
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import app.zaxor.patches.messenger.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

private const val UNSEND_DIALOG = "Lcom/facebook/messaging/deletemessage/ui/UnsendMessageDialogFragment;"
private const val CONFIRM_DIALOG = "Lcom/facebook/messaging/dialog/ConfirmActionDialogFragment;"

@Suppress("unused")
val unsendSeveralMessagesPatch = bytecodePatch(
    name = "Unsend several messages",
    description = "Populates the neutral 'Pick more' action in Messenger's Unsend dialog so you can select and unsend multiple own messages in one batch. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_CONVERSATIONS)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.UNSEND_SEVERAL_MESSAGES)
        val dlgCls = classDefByOrNull(UNSEND_DIALOG)
            ?: throw PatchException("Messenger unsendSeveralMessages: Missing $UNSEND_DIALOG")
        val onCreate = dlgCls.methods.firstOrNull {
            it.name == "onCreate" && it.implementation != null &&
                it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/os/Bundle;")
        } ?: throw PatchException("Messenger unsendSeveralMessages: Missing onCreate(Bundle)V")

        // Verify unsend failure callback anchor exists
        var hasUnsendFailure = false
        classDefForEach { cls ->
            if (hasUnsendFailure || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            if (cls.methods.any { "UnsendMessageUIController::unsendMessage::onFailure" in it.stringConstants() }) {
                hasUnsendFailure = true
            }
        }
        if (!hasUnsendFailure) {
            throw PatchException("Messenger unsendSeveralMessages: Missing UnsendMessageUIController failure anchor")
        }

        val m = mutableClassDefBy(dlgCls).methods.first { it.hookId() == onCreate.hookId() }
        val code = m.implementation!!.instructions.toList()
        val paramsCtorIdx = code.indexOfFirst { ins ->
            (ins.opcode == Opcode.INVOKE_DIRECT || ins.opcode == Opcode.INVOKE_DIRECT_RANGE) &&
                ((ins as ReferenceInstruction).reference as? MethodReference)?.let { ref ->
                    ref.name == "<init>" && ref.definingClass.endsWith("ConfirmActionParams;") &&
                        ref.parameterTypes.count { it.toString() == "Ljava/lang/String;" } >= 5
                } == true
        }
        if (paramsCtorIdx < 0) {
            throw PatchException("Messenger unsendSeveralMessages: Could not locate ConfirmActionParams.<init>")
        }
        val ref = (code[paramsCtorIdx] as ReferenceInstruction).reference as MethodReference
        val regs = code[paramsCtorIdx].invokeRegisters()
        // 3rd String parameter in ConfirmActionParams.<init> (A04 = Neutral button; A06 = Title is 5th!)
        var strSeen = 0
        var slot = 1 // offset +1 for `this`
        var neutralReg = -1
        for (pt in ref.parameterTypes) {
            val s = pt.toString()
            if (s == "Ljava/lang/String;") {
                strSeen++
                if (strSeen == 3) {
                    neutralReg = regs.getOrNull(slot) ?: -1
                    break
                }
            }
            slot += if (s == "J" || s == "D") 2 else 1
        }
        if (neutralReg < 0) {
            throw PatchException("Messenger unsendSeveralMessages: Could not resolve neutral label register")
        }
        m.addInstructions(
            paramsCtorIdx,
            """
                invoke-static/range {v$neutralReg .. v$neutralReg}, $INBOX_CHAT_CLASS->unsendPickMoreLabel(Ljava/lang/String;)Ljava/lang/String;
                move-result-object v$neutralReg
            """.trimIndent(),
        )

        // Hook ConfirmActionDialogFragment neutral-button handler (non-static ()V checking DownloadAttachmentDialogFragment)
        classDefByOrNull(CONFIRM_DIALOG)?.let { confirmCls ->
            val neutralHandler = confirmCls.methods.firstOrNull { cm ->
                !AccessFlags.STATIC.isSet(cm.accessFlags) &&
                    cm.parameterTypes.isEmpty() &&
                    cm.returnType == "V" &&
                    cm.implementation?.instructions?.any { ins ->
                        ins.opcode == Opcode.INSTANCE_OF &&
                            ((ins as ReferenceInstruction).reference as? TypeReference)?.type
                                ?.endsWith("DownloadAttachmentDialogFragment;") == true
                    } == true
            }
            if (neutralHandler != null) {
                val mutHandler = mutableClassDefBy(confirmCls).methods.first { it.hookId() == neutralHandler.hookId() }
                mutHandler.addInstruction(
                    0,
                    "invoke-static/range {p0 .. p0}, $INBOX_CHAT_CLASS->onConfirmActionNeutralClicked(Ljava/lang/Object;)V",
                )
            }
        }
    }
}
