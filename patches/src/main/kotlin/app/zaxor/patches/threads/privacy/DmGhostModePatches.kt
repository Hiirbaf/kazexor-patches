/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.patches.threads.privacy

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.string
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.threads.compat.AppCompatibilities
import app.zaxor.patches.threads.misc.extension.EXTENSION_PACKAGE
import app.zaxor.patches.threads.misc.extension.enableStatus
import app.zaxor.patches.threads.misc.extension.requireLocals
import app.zaxor.patches.threads.misc.extension.requireStatusMethod
import app.zaxor.patches.threads.misc.extension.threadsExtensionPatch
import app.zaxor.patches.threads.misc.settings.EXTENSION_ROOT
import app.zaxor.patches.threads.misc.settings.settingsPatch
import app.zaxor.patches.threads.util.findMutableMethodOf
import app.zaxor.patches.threads.util.getReference
import app.zaxor.patches.threads.util.singleOrPatchException
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction
import com.android.tools.smali.dexlib2.iface.instruction.SwitchPayload
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val DM_GHOST = "$EXTENSION_PACKAGE/privacy/DmGhostMode;"
private const val TYPING_PATCH = "DM ghost mode — Hide typing indicator"
private const val READ_PATCH = "DM ghost mode — Hide read receipts"

internal object PublishTypingIndicatorFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        string("BcnPublishTypingIndicatorEventMutation"),
        string("slide_publish_typing_indicator_event_mutation"),
    ),
)

internal object MarkThreadSeenLegacyFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(string("mark_thread_seen-")),
)

internal object MarkUserActiveProcessorFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(string("BcnMarkUserActiveInThreadProcessor")),
)

internal object MarkThreadReadCoroutineFingerprint : Fingerprint(
    name = "invokeSuspend",
    returnType = "Ljava/lang/Object;",
    filters = listOf(string("BcnMarkThreadReadMutationProcessor")),
)

@Suppress("unused")
val dmHideTypingPatch = bytecodePatch(
    name = TYPING_PATCH,
    description = "Suppresses outgoing DM typing indicator mutations so contacts never see when you are typing. " +
        "Starts off. Turn it on in Threads X0R settings > Privacy.",
    default = true,
) {
    category("Privacy")
    dependsOn(settingsPatch)
    dependsOn(threadsExtensionPatch)
    compatibleWith(*AppCompatibilities.threads())

    execute {
        requireStatusMethod("dmHideTyping")
        val method = PublishTypingIndicatorFingerprint.method
        method.injectVoidGuard(TYPING_PATCH, "$DM_GHOST->blockTypingIndicator()Z")
        enableStatus("dmHideTyping")
    }
}

@Suppress("unused")
val dmHideReadReceiptsPatch = bytecodePatch(
    name = READ_PATCH,
    description = "Suppresses Slide DM read receipts, active-in-thread presence beacons, and Direct mark-thread-seen " +
        "requests so messages remain unread to senders. Starts off. Turn it on in Threads X0R settings > Privacy.",
    default = true,
) {
    category("Privacy")
    dependsOn(settingsPatch)
    dependsOn(threadsExtensionPatch)
    compatibleWith(*AppCompatibilities.threads())

    execute {
        requireStatusMethod("dmHideReadReceipts")

        // 1. Direct legacy mark-seen static void entry
        val legacySeen = MarkThreadSeenLegacyFingerprint.method
        // 2. Slide active-in-thread processor void entry
        val activeProc = MarkUserActiveProcessorFingerprint.method
        // 3. Slide BcnMarkThreadReadMutationProcessor void entry (resolved via coroutine switch arm)
        val slideReadProc = findSlideMarkReadProcessor()

        legacySeen.injectVoidGuard(READ_PATCH, "$DM_GHOST->blockReadReceipt()Z")
        activeProc.injectVoidGuard(READ_PATCH, "$DM_GHOST->blockReadReceipt()Z")
        slideReadProc.injectVoidGuard(READ_PATCH, "$DM_GHOST->blockReadReceipt()Z")

        enableStatus("dmHideReadReceipts")
    }
}

private fun MutableMethod.injectVoidGuard(patch: String, checkDescriptor: String) {
    requireLocals(patch, 1)
    addInstructionsWithLabels(
        0,
        """
            invoke-static { }, $checkDescriptor
            move-result v0
            if-eqz v0, :proceed
            return-void
        """,
        ExternalLabel("proceed", getInstruction(0)),
    )
}

/**
 * Resolves the void processor method that spawns the BcnMarkThreadReadMutationProcessor coroutine:
 * finds the packed/sparse switch arm key `k` inside invokeSuspend containing the processor string,
 * then finds the unique void method outside the extension constructing that coroutine class with `$t == k`.
 */
private fun BytecodePatchContext.findSlideMarkReadProcessor(): MutableMethod {
    val coroutineMethod = MarkThreadReadCoroutineFingerprint.method
    val coroutineClass = coroutineMethod.definingClass
    val switchKey = coroutineMethod.findSwitchKeyForString("BcnMarkThreadReadMutationProcessor")
        ?: throw PatchException("$READ_PATCH: could not map switch arm for BcnMarkThreadReadMutationProcessor in $coroutineClass")

    val matches = mutableListOf<Method>()
    classDefForEach { cd ->
        if (cd.type.startsWith(EXTENSION_ROOT) || cd.type == coroutineClass) return@classDefForEach
        for (m in cd.methods) {
            if (m.returnType != "V" || m.implementation == null) continue
            val insns = m.implementation!!.instructions.toList()
            for (i in insns.indices) {
                val ref = insns[i].getReference<MethodReference>() ?: continue
                if (ref.definingClass != coroutineClass || ref.name != "<init>") continue
                // Check if the literal switchKey was loaded right before constructing the coroutine
                val windowStart = maxOf(0, i - 6)
                val loadsKey = (windowStart until i).any { idx ->
                    (insns[idx] as? NarrowLiteralInstruction)?.narrowLiteral == switchKey
                }
                if (loadsKey) {
                    matches += m
                    break
                }
            }
        }
    }
    val chosen = matches.singleOrPatchException(
        "$READ_PATCH: void processor spawning $coroutineClass with switch key $switchKey",
    )
    return mutableClassDefBy(chosen.definingClass).findMutableMethodOf(chosen)
}

private fun Method.findSwitchKeyForString(needle: String): Int? {
    val insns = implementation?.instructions?.toList() ?: return null
    val offsets = IntArray(insns.size)
    var cur = 0
    for (i in insns.indices) {
        offsets[i] = cur
        cur += insns[i].codeUnits
    }
    val offsetToIdx = HashMap<Int, Int>(insns.size * 2)
    for (i in insns.indices) offsetToIdx[offsets[i]] = i

    val arms = mutableListOf<Pair<Int, Int>>() // (codeOffset, switchKey)
    for (i in insns.indices) {
        val op = insns[i].opcode
        if (op == Opcode.PACKED_SWITCH || op == Opcode.SPARSE_SWITCH) {
            val swOff = offsets[i]
            val payloadIdx = offsetToIdx[swOff + (insns[i] as OffsetInstruction).codeOffset] ?: continue
            val payload = insns[payloadIdx] as? SwitchPayload ?: continue
            for (el in payload.switchElements) {
                arms += (swOff + el.offset) to el.key
            }
        }
    }
    if (arms.isEmpty()) return null
    arms.sortBy { it.first }

    val hitIdx = insns.indexOfFirst {
        (it.opcode == Opcode.CONST_STRING || it.opcode == Opcode.CONST_STRING_JUMBO) &&
            it.getReference<StringReference>()?.string == needle
    }
    if (hitIdx < 0) return null
    val hitOff = offsets[hitIdx]
    return arms.lastOrNull { it.first <= hitOff }?.second
}
