// patches/src/main/kotlin/app/zaxor/patches/messenger/appearance/EnableChatHeadsAndSplitScreenPatch.kt
package app.zaxor.patches.messenger.appearance

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.RUNTIME_CLASS
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.localRegisterCount
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import org.w3c.dom.Element

@Suppress("unused")
val enableChatHeadsAndSplitScreenPatch = patch(
    name = "Enable chat heads & split screen",
    description = "Unlocks Chat Heads by bypassing low-RAM device checks and enables full Android multi-window split-screen support in AndroidManifest. [Toggle in Settings: Restart]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_APPEARANCE)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.ENABLE_CHAT_HEADS_SPLIT)

        // 1) Manifest: ensure <application android:resizeableActivity="true">
        document("AndroidManifest.xml").use { doc ->
            val app = doc.getElementsByTagName("application").item(0) as? Element
            app?.setAttribute("android:resizeableActivity", "true")
        }

        // 2) Bytecode: hook ()Z gate checking Build$VERSION.SDK_INT + !ActivityManager.isLowRamDevice()
        val chatHeadGates = mutableListOf<Pair<String, String>>()
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.parameterTypes.isNotEmpty() || m.returnType != "Z" || m.implementation == null) continue
                val insns = m.implementation!!.instructions.toList()
                val checksSdkInt = insns.any { ins ->
                    ins.opcode == Opcode.SGET &&
                        ((ins as ReferenceInstruction).reference as? FieldReference)?.let {
                            it.definingClass == "Landroid/os/Build\$VERSION;" && it.name == "SDK_INT"
                        } == true
                }
                val lowRamIdx = insns.indexOfFirst { ins ->
                    ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.let {
                        it.definingClass == "Landroid/app/ActivityManager;" && it.name == "isLowRamDevice"
                    } == true
                }
                if (checksSdkInt && lowRamIdx >= 0 && m.localRegisterCount() >= 1) {
                    val move = insns.getOrNull(lowRamIdx + 1)
                    val branch = insns.getOrNull(lowRamIdx + 2)
                    val invertedLowRamCheck = move?.opcode == Opcode.MOVE_RESULT &&
                        branch?.opcode == Opcode.IF_NEZ &&
                        (move as OneRegisterInstruction).registerA == (branch as OneRegisterInstruction).registerA
                    if (invertedLowRamCheck) {
                        chatHeadGates.add(cls.type to m.hookId())
                    }
                }
            }
        }
        chatHeadGates.singleOrNull()?.let { (clsType, methodId) ->
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            m.addInstructionsWithLabels(
                0,
                """
                    invoke-static {}, $RUNTIME_CLASS->shouldEnableChatHeads()Z
                    move-result v0
                    if-eqz v0, :stock_chat_heads
                    const/4 v0, 0x1
                    return v0
                """.trimIndent(),
                ExternalLabel("stock_chat_heads", m.getInstruction(0)),
            )
        }
    }
}
