package app.zaxor.patches.zalo

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val CHAT_ROW = "Lcom/zing/zalo/ui/chat/chatrow/ChatRow;"
private const val CHAT_ROW_HAS_CAPTION = "Lcom/zing/zalo/ui/chat/chatrow/ChatRowHasCaption;"
private const val CORE_UTILITY = "Lcom/zing/zalocore/CoreUtility;"

private object ChatRowHasCaptionDrawFingerprint : Fingerprint(
    definingClass = CHAT_ROW_HAS_CAPTION,
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf("Landroid/graphics/Canvas;"),
    filters = listOf(
        methodCall(
            definingClass = "Landroid/text/Layout;",
            name = "draw",
            parameters = listOf("Landroid/graphics/Canvas;"),
        ),
    ),
)

private object ChatRowTimeTextAnchorFingerprint : Fingerprint(
    definingClass = CHAT_ROW,
    name = "getCurrentTimeText",
    returnType = "Ljava/lang/String;",
    parameters = emptyList(),
)

@Suppress("unused")
val customChatTextColorPatch = patch(
    name = "Custom chat text color",
    description = "Live color studio in Zaxor Settings to customize outgoing, incoming, and link text colors inside chat bubbles without restarting.",
    default = true,
) {
    compatibleWith(Compatibility(
        name = "Zalo",
        packageName = "com.zing.zalo",
        description = "Fast and reliable messaging, HD voice and video calls, file sharing, and social moments.",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x0068FF,
        targets = listOf(AppTarget(version = "26.12.01", minSdk = 32)),
    ))

    dependsOn(nativeSignaturePatch)
    extendWith("extensions/zalo.mpe")

    execute {
        registerApplied(PatchId.CUSTOM_CHAT_TEXT_COLOR)
        check(ChatRowHasCaptionDrawFingerprint.matchAll(1..1).size == 1)
        check(ChatRowTimeTextAnchorFingerprint.matchAll(1..1).size == 1)

        val drawMethod = ChatRowHasCaptionDrawFingerprint.method
        val drawImpl = drawMethod.implementation!!
        val drawInsns = drawImpl.instructions.toList()

        val drawIdx = drawInsns.indices.single { idx ->
            val ins = drawInsns[idx]
            val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference
            ins.opcode == Opcode.INVOKE_VIRTUAL &&
                ref != null &&
                ref.definingClass == "Landroid/text/Layout;" &&
                ref.name == "draw" &&
                ref.parameterTypes.map { it.toString() } == listOf("Landroid/graphics/Canvas;")
        }
        val drawCall = drawInsns[drawIdx] as FiveRegisterInstruction
        val thisReg = drawImpl.registerCount - 2
        val layoutReg = drawCall.registerC
        val canvasReg = drawCall.registerD
        check(thisReg in 0..15 && layoutReg in 0..15 && canvasReg in 0..15) {
            "Unexpected registers in ChatRowHasCaption draw: this=v$thisReg layout=v$layoutReg canvas=v$canvasReg"
        }

        // Dynamically locate the recalled/dimmed boolean field read right before Layout.draw(Canvas).
        val dimmedFieldName = (drawIdx - 1 downTo 0).asSequence()
            .filter { drawInsns[it].opcode == Opcode.IGET_BOOLEAN }
            .mapNotNull { (drawInsns[it] as? ReferenceInstruction)?.reference as? FieldReference }
            .first { it.definingClass == CHAT_ROW_HAS_CAPTION && it.type == "Z" }
            .name

        // Dynamically locate ChatRow's message field and its outgoing-sender check against CoreUtility.
        val timeTextInsns = ChatRowTimeTextAnchorFingerprint.method.implementation!!.instructions.toList()
        val candidateMsgFields = timeTextInsns
            .filter { it.opcode == Opcode.IGET_OBJECT }
            .mapNotNull { (it as? ReferenceInstruction)?.reference as? FieldReference }
            .filter { it.definingClass == CHAT_ROW && it.type.startsWith("L") && !it.type.startsWith("Ljava/") && !it.type.startsWith("Landroid/") }
            .distinctBy { it.name to it.type }

        data class SenderBinding(
            val msgFieldName: String,
            val senderFieldName: String,
            val currentUidClass: String,
            val currentUidFieldName: String,
        )

        val bindings = candidateMsgFields.mapNotNull { msgField ->
            val msgClass = mutableClassDefBy(msgField.type)
            val isMeMethods = msgClass.methods.filter { m ->
                m.parameterTypes.isEmpty() &&
                    m.returnType == "Z" &&
                    m.implementation != null &&
                    m.implementation!!.instructions.count() <= 14
            }.mapNotNull { m ->
                val insns = m.implementation!!.instructions.toList()
                val uidRead = insns
                    .filter { it.opcode == Opcode.SGET_OBJECT }
                    .mapNotNull { (it as? ReferenceInstruction)?.reference as? FieldReference }
                    .singleOrNull { it.definingClass == CORE_UTILITY && it.type == "Ljava/lang/String;" }
                    ?: return@mapNotNull null
                val senderRead = insns
                    .filter { it.opcode == Opcode.IGET_OBJECT }
                    .mapNotNull { (it as? ReferenceInstruction)?.reference as? FieldReference }
                    .singleOrNull { it.definingClass == msgField.type && it.type == "Ljava/lang/String;" }
                    ?: return@mapNotNull null
                val invokes = insns.mapNotNull { (it as? ReferenceInstruction)?.reference as? MethodReference }
                val onlyStringEquals = invokes.size == 1 &&
                    invokes[0].definingClass == "Ljava/lang/String;" &&
                    invokes[0].name == "equals"
                if (!onlyStringEquals) return@mapNotNull null
                SenderBinding(
                    msgFieldName = msgField.name,
                    senderFieldName = senderRead.name,
                    currentUidClass = uidRead.definingClass.removePrefix("L").removeSuffix(";").replace('/', '.'),
                    currentUidFieldName = uidRead.name,
                )
            }
            isMeMethods.singleOrNull()
        }
        val binding = bindings.single()

        bakeStringStub(CHAT_TEXT_COLOR, "bakedMsgField", binding.msgFieldName)
        bakeStringStub(CHAT_TEXT_COLOR, "bakedSenderField", binding.senderFieldName)
        bakeStringStub(CHAT_TEXT_COLOR, "bakedCurrentUidClass", binding.currentUidClass)
        bakeStringStub(CHAT_TEXT_COLOR, "bakedCurrentUidField", binding.currentUidFieldName)
        bakeStringStub(CHAT_TEXT_COLOR, "bakedDimmedField", dimmedFieldName)

        // Replace Layout.draw(Canvas) in-place so existing goto targets and try/catch ranges stay untouched.
        drawMethod.replaceInstruction(
            drawIdx,
            "invoke-static {v$thisReg, v$layoutReg, v$canvasReg}, $CHAT_TEXT_COLOR->drawLayout(Landroid/view/View;Landroid/text/Layout;Landroid/graphics/Canvas;)V",
        )

        registerHooks(PatchId.CUSTOM_CHAT_TEXT_COLOR, drawMethod)
        attachZaxorSettings("attachCustomChatTextColor")
    }
}
