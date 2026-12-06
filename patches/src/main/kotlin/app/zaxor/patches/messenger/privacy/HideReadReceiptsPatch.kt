// patches/src/main/kotlin/app/zaxor/patches/messenger/privacy/HideReadReceiptsPatch.kt
// Kotlin / Morphe Patcher 2.7 / Hide read receipts across standard + E2EE MSYS chats

package app.zaxor.patches.messenger.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_PRIVACY
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.FB_USER_SESSION
import app.zaxor.patches.messenger.shared.MessengerConstants.PRIVACY_SAFETY_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.RUNTIME_CLASS
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.localRegisterCount
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import app.zaxor.patches.messenger.shared.parameterRegister
import app.zaxor.patches.messenger.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val CHAT_SEEN_JOB = "MARK_THREAD_AS_SEEN_JOB"
private const val CHAT_SEEN_TRACE = "broadcast_message_seen_internal"
private const val SHIM_THREAD_WRITER = "Lcom/facebook/messengershimcqljava/SHIMThreadWriterQuery;"
private const val NATIVE_MARK_READ = "nativeSHIMTransportHybridThreadMarkThreadRead"

@Suppress("unused")
val hideReadReceiptsPatch = bytecodePatch(
    name = "Hide read receipts",
    description = "Prevents Messenger from sending 'Seen' read receipts in both standard and E2EE MSYS chats while preserving manual Mark as read and local unread clearing. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_PRIVACY)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.HIDE_READ_RECEIPTS)

        val chatSeenTargets = mutableListOf<Pair<String, String>>()
        val e2eeCallerTargets = mutableListOf<Pair<String, String>>()

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (method in cls.methods) {
                if (method.implementation == null) continue
                val strings = method.stringConstants()
                if (AccessFlags.STATIC.isSet(method.accessFlags) &&
                    method.returnType == "V" &&
                    method.parameterTypes.map { it.toString() } == listOf(FB_USER_SESSION, cls.type, "Ljava/lang/String;") &&
                    CHAT_SEEN_JOB in strings &&
                    CHAT_SEEN_TRACE in strings
                ) {
                    chatSeenTargets.add(cls.type to method.hookId())
                }

                val callsShimNative = method.implementation!!.instructions.any { ins ->
                    val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference
                    ref != null && ref.definingClass == SHIM_THREAD_WRITER && ref.name == NATIVE_MARK_READ
                }
                if (callsShimNative && method.returnType == "V") {
                    e2eeCallerTargets.add(cls.type to method.hookId())
                }
            }
        }

        var hooked = 0
        for ((clsType, methodId) in chatSeenTargets) {
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            if (m.localRegisterCount() >= 1) {
                val idReg = m.parameterRegister(2)
                m.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static {}, $RUNTIME_CLASS->shouldHideReadReceipts()Z
                        move-result v0
                        if-eqz v0, :stock_chat_seen
                        invoke-static/range {v$idReg .. v$idReg}, $PRIVACY_SAFETY_CLASS->onReadReceiptSuppressed(Ljava/lang/Object;)V
                        return-void
                    """.trimIndent(),
                    ExternalLabel("stock_chat_seen", m.getInstruction(0)),
                )
                hooked++
            }
        }

        for ((clsType, methodId) in e2eeCallerTargets) {
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            if (m.localRegisterCount() >= 1) {
                m.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static {}, $RUNTIME_CLASS->shouldHideReadReceipts()Z
                        move-result v0
                        if-eqz v0, :stock_e2ee_read
                        return-void
                    """.trimIndent(),
                    ExternalLabel("stock_e2ee_read", m.getInstruction(0)),
                )
                hooked++
            }
        }

        if (hooked == 0) {
            throw PatchException("Messenger hideReadReceipts: Could not find read receipt hooks")
        }
    }
}
