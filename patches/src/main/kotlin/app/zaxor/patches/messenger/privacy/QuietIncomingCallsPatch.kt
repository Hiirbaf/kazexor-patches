// patches/src/main/kotlin/app/zaxor/patches/messenger/privacy/QuietIncomingCallsPatch.kt
package app.zaxor.patches.messenger.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_PRIVACY
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.PRIVACY_SAFETY_CLASS
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.branchTarget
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

private const val RTC_FG_SERVICE = "Lcom/facebook/rtc/notification/RtcNotificationForegroundService;"

@Suppress("unused")
val quietIncomingCallsPatch = bytecodePatch(
    name = "Quiet incoming calls",
    description = "Silences incoming call ringtones, vibration, and full-screen pop-ups while keeping Answer/Decline in the notification shade. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_PRIVACY)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.QUIET_INCOMING_CALLS)
        var hooked = 0

        // 1) Ring decider: run()V containing "Maybe start ringing", "ringtone_disabled", "notifications_blocked"
        var ringTarget: Pair<String, String>? = null
        classDefForEach { cls ->
            if (ringTarget != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.name != "run" || m.parameterTypes.isNotEmpty() || m.implementation == null) continue
                val strs = m.stringConstants()
                if ("Maybe start ringing" in strs && "ringtone_disabled" in strs && "notifications_blocked" in strs) {
                    ringTarget = cls.type to m.hookId()
                    break
                }
            }
        }
        ringTarget?.let { (clsType, methodId) ->
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            val code = m.implementation!!.instructions.toList()
            val ringIdx = code.indexOfFirst { ins ->
                ((ins as? ReferenceInstruction)?.reference as? StringReference)?.string == "Maybe start ringing"
            }
            val disIdx = code.indexOfFirst { ins ->
                ((ins as? ReferenceInstruction)?.reference as? StringReference)?.string == "ringtone_disabled"
            }
            if (ringIdx > 0 && disIdx > ringIdx && m.localRegisterCount() >= 1) {
                // Find the branch before "Maybe start ringing" that skips over ringing into (ringIdx..disIdx)
                val skipBranch = (ringIdx - 1 downTo 0).firstOrNull { idx ->
                    val op = code[idx].opcode
                    if (op != Opcode.IF_NEZ && op != Opcode.IF_EQZ) return@firstOrNull false
                    val tgt = code.branchTarget(idx)
                    tgt in (ringIdx + 1)..disIdx
                }
                if (skipBranch != null) {
                    val targetIdx = code.branchTarget(skipBranch)
                    val flagReg = (code[skipBranch] as OneRegisterInstruction).registerA
                    if (flagReg < 16) {
                        m.addInstructionsWithLabels(
                            skipBranch + 1,
                            """
                                invoke-static {}, $PRIVACY_SAFETY_CLASS->shouldQuietIncomingCalls()Z
                                move-result v$flagReg
                                if-nez v$flagReg, :quiet_skip_ring
                            """.trimIndent(),
                            ExternalLabel("quiet_skip_ring", m.getInstruction(targetIdx)),
                        )
                        hooked++
                    }
                }
            }
        }

        // 2) Call foreground service notification poster: silence fullScreenIntent via GROUP_ALERT_SUMMARY
        val rtcCls = classDefByOrNull(RTC_FG_SERVICE)
        val fgPoster = rtcCls?.methods?.firstOrNull { m ->
            AccessFlags.STATIC.isSet(m.accessFlags) &&
                m.returnType == "V" &&
                m.parameterTypes.size >= 2 &&
                m.parameterTypes[0].toString() == "Landroid/app/Notification;" &&
                m.parameterTypes[1].toString() == "Landroid/content/Context;" &&
                m.implementation?.instructions?.any { ins ->
                    ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.name == "startForeground"
                } == true
        }
        if (fgPoster != null && fgPoster.localRegisterCount() >= 2) {
            val m = mutableClassDefBy(rtcCls).methods.first { it.hookId() == fgPoster.hookId() }
            val notifReg = m.parameterRegister(0)
            val ctxReg = m.parameterRegister(1)
            m.addInstructions(
                0,
                """
                    move-object/from16 v0, v$notifReg
                    move-object/from16 v1, v$ctxReg
                    invoke-static {v0, v1}, $PRIVACY_SAFETY_CLASS->quietCallNotification(Landroid/app/Notification;Landroid/content/Context;)Landroid/app/Notification;
                    move-result-object v0
                    move-object/from16 v$notifReg, v0
                """.trimIndent(),
            )
            hooked++
        }

        if (hooked == 0) {
            throw PatchException("Messenger quietIncomingCalls: Could not match ring decider or RtcNotificationForegroundService")
        }
    }
}
