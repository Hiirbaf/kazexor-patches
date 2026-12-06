// patches/src/main/kotlin/app/zaxor/patches/messenger/privacy/HideKeywordMessagesPatch.kt
package app.zaxor.patches.messenger.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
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
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.localRegisterCount
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import app.zaxor.patches.messenger.shared.parameterRegister
import app.zaxor.patches.messenger.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val MESSAGING_NOTIFICATION = "Lcom/facebook/messaging/notify/type/MessagingNotification;"

@Suppress("unused")
val hideKeywordMessagesPatch = bytecodePatch(
    name = "Hide messages with chosen words",
    description = "Masks messages containing your chosen keywords as [hidden] locally and suppresses their notifications without deleting anything. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_PRIVACY)
    dependsOn(messengerSettingsMenuPatch, messageLogPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.HIDE_KEYWORD_MESSAGES)
        var hooked = 0

        // 1) Discover row text getter interface via method loading "text=", "message_id=", "is_unsent="
        var rowIfaceType: String? = null
        var textGetterName: String? = null
        classDefForEach { cls ->
            if (rowIfaceType != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                val code = m.implementation?.instructions?.toList() ?: continue
                val strs = m.stringConstants()
                if ("text=" !in strs || "message_id=" !in strs || "is_unsent=" !in strs) continue
                val textStrIdx = code.indexOfFirst { ins ->
                    ((ins as? ReferenceInstruction)?.reference as? StringReference)?.string == "text="
                }
                if (textStrIdx <= 0) continue
                val rowParam = m.parameterTypes.firstOrNull()?.toString() ?: continue
                // Search nearby invoke-interface returning String
                val getterRef = (maxOf(0, textStrIdx - 8) until minOf(code.size, textStrIdx + 8)).mapNotNull { j ->
                    val ref = (code[j] as? ReferenceInstruction)?.reference as? MethodReference ?: return@mapNotNull null
                    if (ref.returnType == "Ljava/lang/String;" && ref.parameterTypes.size <= 1) ref else null
                }.firstOrNull()
                if (getterRef != null) {
                    rowIfaceType = rowParam
                    textGetterName = getterRef.name
                    break
                }
            }
        }

        // Hook all concrete implementors of rowIfaceType whose (I)String delegates or returns message text
        val iface = rowIfaceType
        val gName = textGetterName
        if (iface != null) {
            val rowImpls = mutableListOf<Pair<String, String>>()
            classDefForEach { cls ->
                if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
                if (iface !in cls.interfaces) return@classDefForEach
                for (m in cls.methods) {
                    if (AccessFlags.STATIC.isSet(m.accessFlags) || m.implementation == null) continue
                    if (m.returnType != "Ljava/lang/String;") continue
                    val isDirectMatch = (gName != null && m.name == gName && m.parameterTypes.isEmpty())
                    val delegatesToGetter = m.parameterTypes.map { it.toString() } == listOf("I") &&
                        gName != null &&
                        m.implementation!!.instructions.any { ins ->
                            ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.name == gName
                        }
                    if (isDirectMatch || delegatesToGetter) {
                        rowImpls.add(cls.type to m.hookId())
                    }
                }
            }
            for ((clsType, methodId) in rowImpls) {
                val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
                val code = m.implementation!!.instructions.toList()
                val rets = code.indices.filter { code[it].opcode == Opcode.RETURN_OBJECT }
                for (retIdx in rets.sortedDescending()) {
                    val reg = (code[retIdx] as OneRegisterInstruction).registerA
                    m.replaceInstruction(
                        retIdx,
                        "invoke-static/range {v$reg .. v$reg}, $PRIVACY_SAFETY_CLASS->maskHiddenWords(Ljava/lang/String;)Ljava/lang/String;",
                    )
                    m.addInstructions(
                        retIdx + 1,
                        """
                            move-result-object v$reg
                            return-object v$reg
                        """.trimIndent(),
                    )
                }
                hooked++
            }
        }

        // 2) Notification drop hook on (Notification, FbUserSession, MessagingNotification, String, I)Z
        var notifPoster: Pair<String, String>? = null
        classDefForEach { cls ->
            if (notifPoster != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.implementation == null || m.returnType != "Z") continue
                val pts = m.parameterTypes.map { it.toString() }
                if (pts == listOf(
                        "Landroid/app/Notification;",
                        FB_USER_SESSION,
                        MESSAGING_NOTIFICATION,
                        "Ljava/lang/String;",
                        "I",
                    )
                ) {
                    notifPoster = cls.type to m.hookId()
                    break
                }
            }
        }
        notifPoster?.let { (clsType, methodId) ->
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            if (m.localRegisterCount() >= 1) {
                val msgNotifParamIdx = if (AccessFlags.STATIC.isSet(m.accessFlags)) 2 else 3
                val notifReg = m.parameterRegister(msgNotifParamIdx)
                m.addInstructionsWithLabels(
                    0,
                    """
                        move-object/from16 v0, v$notifReg
                        invoke-static {v0}, $PRIVACY_SAFETY_CLASS->shouldDropNotification(Ljava/lang/Object;)Z
                        move-result v0
                        if-eqz v0, :stock_post_notif
                        const/4 v0, 0x0
                        return v0
                    """.trimIndent(),
                    ExternalLabel("stock_post_notif", m.getInstruction(0)),
                )
                hooked++
            }
        }

        if (hooked == 0) {
            throw PatchException("Messenger hideKeywordMessages: Could not locate message text getter or notification poster")
        }
    }
}
