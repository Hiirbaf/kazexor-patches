// patches/src/main/kotlin/app/zaxor/patches/messenger/privacy/LocalReadStatePatch.kt
package app.zaxor.patches.messenger.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_PRIVACY
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.PRIVACY_SAFETY_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.THREAD_KEY_TYPE
import app.zaxor.patches.messenger.shared.MessengerConstants.THREAD_SUMMARY_TYPE
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.invokeRegisters
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import app.zaxor.patches.messenger.shared.parameterRegister
import app.zaxor.patches.messenger.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter

@Suppress("unused")
val localReadStatePatch = bytecodePatch(
    name = "Clear unread locally without sending Seen",
    description = "Clears bold unread indicators and unread badge counts locally on your phone when tapping Mark as read without notifying the sender, and restores unread on Mark as unread or new messages. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_PRIVACY)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.LOCAL_READ_STATE)
        var hooked = 0

        // 1) Unread predicate: static (ThreadSummary)Z called by UnreadCountSnippetImpl
        var unreadPredRef: MethodReference? = null
        classDefForEach { cls ->
            if (unreadPredRef != null || !cls.type.endsWith("UnreadCountSnippetImpl;")) return@classDefForEach
            for (m in cls.methods) {
                if (THREAD_SUMMARY_TYPE !in m.parameterTypes.map { it.toString() } || m.implementation == null) continue
                for (ins in m.implementation!!.instructions) {
                    if (ins.opcode != Opcode.INVOKE_STATIC) continue
                    val ref = (ins as ReferenceInstruction).reference as? MethodReference ?: continue
                    if (ref.returnType == "Z" && ref.parameterTypes.map { it.toString() } == listOf(THREAD_SUMMARY_TYPE)) {
                        val defCls = classDefByOrNull(ref.definingClass)
                        val targetM = defCls?.methods?.firstOrNull {
                            it.name == ref.name && it.returnType == "Z" &&
                                it.parameterTypes.map { p -> p.toString() } == listOf(THREAD_SUMMARY_TYPE)
                        }
                        val cmps = targetM?.implementation?.instructions?.count { it.opcode == Opcode.CMP_LONG } ?: 0
                        if (cmps >= 2) {
                            unreadPredRef = ref
                            break
                        }
                    }
                }
            }
        }
        unreadPredRef?.let { ref ->
            val cls = classDefByOrNull(ref.definingClass)
            val m = cls?.let { mutableClassDefBy(it) }?.methods?.firstOrNull {
                it.name == ref.name && it.returnType == "Z" &&
                    it.parameterTypes.map { p -> p.toString() } == listOf(THREAD_SUMMARY_TYPE)
            }
            if (m != null) {
                val sumReg = m.parameterRegister(0)
                val code = m.implementation!!.instructions.toList()
                val rets = code.indices.filter { code[it].opcode == Opcode.RETURN }
                for (retIdx in rets.sortedDescending()) {
                    val retReg = (code[retIdx] as OneRegisterInstruction).registerA
                    if (retReg < 16 && sumReg < 16 && retReg != sumReg) {
                        m.replaceInstruction(
                            retIdx,
                            "invoke-static {v$retReg, v$sumReg}, $PRIVACY_SAFETY_CLASS->overrideThreadUnread(ZLjava/lang/Object;)Z",
                        )
                        m.addInstructions(
                            retIdx + 1,
                            """
                                move-result v$retReg
                                return v$retReg
                            """.trimIndent(),
                        )
                        hooked++
                    }
                }
            }
        }

        // 2) MarkThreadsParams handler: intercept remote mark-as-read call when local-only is ON
        var markHandler: Pair<String, String>? = null
        classDefForEach { cls ->
            if (markHandler != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (!AccessFlags.STATIC.isSet(m.accessFlags) || m.implementation == null) continue
                if (!m.returnType.endsWith("OperationResult;")) continue
                val code = m.implementation!!.instructions.toList()
                val checksMarkParams = code.any { ins ->
                    ins.opcode == Opcode.CHECK_CAST &&
                        ((ins as ReferenceInstruction).reference as? TypeReference)?.type
                            ?.endsWith("MarkThreadsParams;") == true
                }
                if (!checksMarkParams) continue
                val hasReadCall = code.any { ins ->
                    ins.opcode == Opcode.INVOKE_INTERFACE &&
                        ((ins as ReferenceInstruction).reference as? MethodReference)?.let { ref ->
                            ref.returnType == "V" && ref.parameterTypes.size == 3 &&
                                ref.parameterTypes[0].toString() == THREAD_KEY_TYPE &&
                                ref.parameterTypes[1].toString() == "Ljava/lang/Long;"
                        } == true
                }
                if (hasReadCall) {
                    markHandler = cls.type to m.hookId()
                    break
                }
            }
        }
        markHandler?.let { (clsType, methodId) ->
            val mutCls = mutableClassDefBy(clsType)
            val m = mutCls.methods.first { it.hookId() == methodId }
            val code = m.implementation!!.instructions.toList()
            val readCallIdx = code.indexOfFirst { ins ->
                ins.opcode == Opcode.INVOKE_INTERFACE &&
                    ((ins as ReferenceInstruction).reference as? MethodReference)?.let { ref ->
                        ref.returnType == "V" && ref.parameterTypes.size == 3 &&
                            ref.parameterTypes[0].toString() == THREAD_KEY_TYPE &&
                            ref.parameterTypes[1].toString() == "Ljava/lang/Long;"
                    } == true
            }
            if (readCallIdx >= 0) {
                val origRef = (code[readCallIdx] as ReferenceInstruction).reference as MethodReference
                val unreadCallIdx = code.indexOfFirst { ins ->
                    ins.opcode == Opcode.INVOKE_INTERFACE &&
                        ((ins as ReferenceInstruction).reference as? MethodReference)?.let { ref ->
                            ref.definingClass == origRef.definingClass &&
                                ref.returnType == "V" && ref.parameterTypes.size == 2 &&
                                ref.parameterTypes[0].toString() == THREAD_KEY_TYPE
                        } == true
                }
                val replacements = mutableListOf<Pair<Int, String>>()

                val regs = code[readCallIdx].invokeRegisters()
                if (regs.size == 4 && regs.all { it < 16 }) {
                    val helperName = "zaxorInterceptMarkRead"
                    val paramTypes = listOf(
                        origRef.definingClass,
                        origRef.parameterTypes[0].toString(),
                        origRef.parameterTypes[1].toString(),
                        origRef.parameterTypes[2].toString(),
                    )
                    if (mutCls.methods.none { it.name == helperName }) {
                        val impl = MutableMethodImplementation(8)
                        val helper = ImmutableMethod(
                            clsType,
                            helperName,
                            paramTypes.map { ImmutableMethodParameter(it, null, null) },
                            "V",
                            AccessFlags.PRIVATE.value or AccessFlags.STATIC.value,
                            null,
                            null,
                            impl,
                        ).toMutable()
                        helper.addInstructions(
                            0,
                            """
                                const-wide/16 v0, 0x0
                                if-eqz p2, :no_ts
                                invoke-virtual {p2}, Ljava/lang/Long;->longValue()J
                                move-result-wide v0
                                :no_ts
                                const/4 v2, 0x1
                                invoke-static {p1, v0, v1, v2}, $PRIVACY_SAFETY_CLASS->interceptMarkThreads(Ljava/lang/Object;JZ)Z
                                move-result v3
                                if-eqz v3, :forward_mark
                                return-void
                                :forward_mark
                                invoke-interface {p0, p1, p2, p3}, $origRef
                                return-void
                            """.trimIndent(),
                        )
                        mutCls.methods.add(helper)
                    }
                    replacements.add(
                        readCallIdx to
                            "invoke-static {v${regs[0]}, v${regs[1]}, v${regs[2]}, v${regs[3]}}, $clsType->$helperName(${paramTypes.joinToString("")})V",
                    )
                }

                if (unreadCallIdx >= 0) {
                    val unreadRef = (code[unreadCallIdx] as ReferenceInstruction).reference as MethodReference
                    val uRegs = code[unreadCallIdx].invokeRegisters()
                    if (uRegs.size == 3 && uRegs.all { it < 16 }) {
                        val unreadHelper = "zaxorInterceptMarkUnread"
                        val uParams = listOf(
                            unreadRef.definingClass,
                            unreadRef.parameterTypes[0].toString(),
                            unreadRef.parameterTypes[1].toString(),
                        )
                        if (mutCls.methods.none { it.name == unreadHelper }) {
                            val uImpl = MutableMethodImplementation(4)
                            val helper = ImmutableMethod(
                                clsType,
                                unreadHelper,
                                uParams.map { ImmutableMethodParameter(it, null, null) },
                                "V",
                                AccessFlags.PRIVATE.value or AccessFlags.STATIC.value,
                                null,
                                null,
                                uImpl,
                            ).toMutable()
                            helper.addInstructions(
                                0,
                                """
                                    invoke-static/range {p1 .. p1}, $PRIVACY_SAFETY_CLASS->clearThreadLocallyRead(Ljava/lang/Object;)V
                                    invoke-interface {p0, p1, p2}, $unreadRef
                                    return-void
                                """.trimIndent(),
                            )
                            mutCls.methods.add(helper)
                        }
                        replacements.add(
                            unreadCallIdx to
                                "invoke-static {v${uRegs[0]}, v${uRegs[1]}, v${uRegs[2]}}, $clsType->$unreadHelper(${uParams.joinToString("")})V",
                        )
                    }
                }

                for ((idx, smali) in replacements.sortedByDescending { it.first }) {
                    m.replaceInstruction(idx, smali)
                    hooked++
                }
            }
        }

        // 3) UnreadInboxItemsCalculator.updateBadgeUnreadCount: subtract locally-read threads from badge total
        var badgeTarget: Pair<String, String>? = null
        classDefForEach { cls ->
            if (badgeTarget != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (AccessFlags.STATIC.isSet(m.accessFlags) || m.implementation == null) continue
                if (m.parameterTypes.map { it.toString() } ==
                    listOf("Ljava/lang/String;", "Ljava/lang/String;", "I", "I", "I", "I", "I") &&
                    "UnreadInboxItemsCalculator.updateBadgeUnreadCount" in m.stringConstants()
                ) {
                    badgeTarget = cls.type to m.hookId()
                    break
                }
            }
        }
        var badgeHooked = false
        badgeTarget?.let { (clsType, methodId) ->
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            val totalReg = m.parameterRegister(4)
            m.addInstructions(
                0,
                """
                    invoke-static/range {v$totalReg .. v$totalReg}, $PRIVACY_SAFETY_CLASS->adjustUnreadBadgeCount(I)I
                    move-result v$totalReg
                """.trimIndent(),
            )
            badgeHooked = true
            hooked++
        }
        if (!badgeHooked) {
            throw PatchException("Messenger localReadState: Failed to hook UnreadInboxItemsCalculator.updateBadgeUnreadCount")
        }

        if (hooked == 0) {
            throw PatchException("Messenger localReadState: Could not match unread predicate, mark handler, or badge calculator")
        }
    }
}
