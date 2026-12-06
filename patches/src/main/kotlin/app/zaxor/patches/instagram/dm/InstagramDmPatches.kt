// patches/src/main/kotlin/app/zaxor/patches/instagram/dm/InstagramDmPatches.kt
// Kotlin / Morphe Patcher 2.7 / 9 Direct Messages & Chat patches for Instagram X0R

package app.zaxor.patches.instagram.dm

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_DM
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramConstants.PRIVACY_DM_CLASS
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensureTabListHook
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.igFieldRef
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igParamPReg
import app.zaxor.patches.instagram.shared.igReturnVoidIf
import app.zaxor.patches.instagram.shared.igStringRef
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c

// ── 60. Keep DM Scroll Position on Old-Message Reply ─────────────────────────

@Suppress("unused")
val keepDmScrollPositionPatch = bytecodePatch(
    name = "Keep DM scroll position on reply",
    description = "Prevents Instagram Direct from jumping to the bottom when replying to older messages. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_DM)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.KEEP_DM_SCROLL_POSITION)

        val textSend = Fingerprint(strings = listOf("DirectThreadFragment.sendTextMessage")).methodOrNull
        if (textSend != null) {
            val senderCallbacks = textSend.instructions.mapNotNull { it.igMethodRef() }
                .filter { it.returnType == "V" && it.parameterTypes.size == 4 && it.parameterTypes.last().toString() == "I" }
            val completedMatches = runCatching {
                Fingerprint(
                    returnType = "V",
                    custom = { m, cls ->
                        senderCallbacks.any { cb ->
                            cb.definingClass in cls.interfaces && m.name == cb.name && m.parameterTypes == cb.parameterTypes
                        } && m.implementation?.instructions?.any {
                            it.igMethodRef()?.let { r -> r.definingClass == "Landroid/view/View;" && r.name == "postDelayed" } == true
                        } == true
                    },
                ).matchAll()
            }.getOrDefault(emptyList())
            if (completedMatches.size == 1) {
                val completed = completedMatches.single().method
                val code = completed.instructions.toList()
                val postIdx = code.indexOfFirst {
                    it.igMethodRef()?.let { r -> r.definingClass == "Landroid/view/View;" && r.name == "postDelayed" } == true
                }
                if (postIdx >= 2 && code[postIdx - 1].opcode == Opcode.INT_TO_LONG &&
                    code.getOrNull(postIdx + 1)?.opcode != Opcode.MOVE_RESULT
                ) {
                    val post = code[postIdx] as? Instruction35c
                    val delay = code[postIdx - 1] as? TwoRegisterInstruction
                    val ctor = code[postIdx - 2] as? Instruction35c
                    val ctorRef = ctor?.igMethodRef()
                    if (post != null && delay != null && ctor != null && ctorRef != null &&
                        ctor.opcode == Opcode.INVOKE_DIRECT && ctorRef.name == "<init>" &&
                        ctorRef.parameterTypes.size == 1 && ctor.registerC == post.registerD
                    ) {
                        val controllerType = ctorRef.parameterTypes.single().toString()
                        val controllerReg = ctor.registerD
                        val controllerCls = classDefByOrNull(controllerType)
                        val atLatest = controllerCls?.methods?.singleOrNull { mm ->
                            !com.android.tools.smali.dexlib2.AccessFlags.STATIC.isSet(mm.accessFlags) &&
                                !com.android.tools.smali.dexlib2.AccessFlags.PRIVATE.isSet(mm.accessFlags) &&
                                mm.returnType == "Z" && mm.parameterTypes.isEmpty() &&
                                mm.implementation?.instructions?.any { it.igMethodRef()?.name == "findFirstCompletelyVisibleItemPosition" } == true &&
                                mm.implementation?.instructions?.any { it.igMethodRef()?.name == "findFirstVisibleItemPosition" } == true
                        }
                        val low = delay.registerA
                        val high = low + 1
                        val replyParamOk = completed.parameterTypes.size >= 3 && completed.parameterTypes[2].toString().startsWith("L")
                        if (atLatest != null && replyParamOk && low == post.registerE && high == post.registerF &&
                            high <= 15 && controllerReg <= 15 &&
                            setOf(low, high).intersect(setOf(post.registerC, post.registerD, delay.registerB)).isEmpty()
                        ) {
                            val replyP = completed.igParamPReg(2)
                            completed.addInstructionsWithLabels(
                                postIdx - 1,
                                """
                                    invoke-virtual { v$controllerReg }, $atLatest
                                    move-result v$low
                                    move-object/from16 v$high, p$replyP
                                    invoke-static { v$high, v$low }, $PRIVACY_DM_CLASS->shouldKeepDmScrollPosition(Ljava/lang/Object;Z)Z
                                    move-result v$low
                                    if-eqz v$low, :ig_normal_dm_scroll
                                    invoke-static { v${post.registerC} }, $PRIVACY_DM_CLASS->preserveReplyLayout(Landroid/view/View;)V
                                    goto :ig_skip_dm_scroll
                                """.trimIndent(),
                                ExternalLabel("ig_normal_dm_scroll", completed.getInstruction(postIdx - 1)),
                                ExternalLabel("ig_skip_dm_scroll", completed.getInstruction(postIdx + 1)),
                            )
                        }
                    }
                }
            }
        }

        val viewportMatch = Fingerprint(
            strings = listOf("DirectThreadScrollBottomIntoViewportLayoutHelper.afterLayoutChildren"),
        ).matchOrNull()
        if (viewportMatch != null) {
            val layout = viewportMatch.method
            val code = layout.instructions.toList()
            val sec = code.indexOfFirst { it.igStringRef() == "DirectThreadScrollBottomIntoViewportLayoutHelper.afterLayoutChildren" }
            val visIdx = if (sec >= 0) (sec + 1 until code.size).firstOrNull {
                code[it].igMethodRef()?.name == "findFirstVisibleItemPosition"
            } else null
            val listRef = viewportMatch.classDef.fields.singleOrNull { it.type == "Ljava/lang/ref/WeakReference;" }
            if (visIdx != null && listRef != null && visIdx + 3 < code.size &&
                code[visIdx + 1].opcode == Opcode.MOVE_RESULT &&
                code[visIdx + 2].opcode == Opcode.CONST_4 &&
                (code[visIdx + 2] as? NarrowLiteralInstruction)?.narrowLiteral == -1 &&
                code[visIdx + 3].opcode == Opcode.IF_EQ
            ) {
                val scratch = (code[visIdx + 2] as OneRegisterInstruction).registerA
                val branch = code[visIdx + 3] as OffsetInstruction
                val addrs = code.runningFold(0) { acc, ins -> acc + ins.codeUnits }
                val exitIdx = addrs.indexOf(addrs[visIdx + 3] + branch.codeOffset)
                if (exitIdx > visIdx + 3 && exitIdx < code.size) {
                    layout.addInstructionsWithLabels(
                        visIdx + 2,
                        """
                            move-object/from16 v$scratch, p0
                            iget-object v$scratch, v$scratch, $listRef
                            invoke-static { v$scratch }, $PRIVACY_DM_CLASS->shouldSkipReplyLayoutScroll(Ljava/lang/ref/WeakReference;)Z
                            move-result v$scratch
                            if-nez v$scratch, :ig_skip_nudge
                        """.trimIndent(),
                        ExternalLabel("ig_skip_nudge", layout.getInstruction(exitIdx)),
                    )
                }
            }
        }
    }
}

// ── 70. Hide Notes Tray in Direct Inbox (View & Compose) ─────────────────────

@Suppress("unused")
val hideNotesTrayPatch = bytecodePatch(
    name = "Hide Notes tray in Direct inbox",
    description = "Removes the Notes bubble tray from the Direct inbox across both View and Compose inbox layouts. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_DM)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_NOTES_TRAY)
        ensureTigonNetworkBlockedHook()

        val setup = Fingerprint(
            name = "onCreateView",
            returnType = "Landroid/view/View;",
            strings = listOf("list_setup_start"),
        ).methodOrNull
        if (setup != null) {
            val insns = setup.instructions.toList()
            val at = insns.indexOfFirst { it.igStringRef() == "list_setup_start" }
            val composeGate = insns.drop(at + 1).firstNotNullOfOrNull { ins ->
                ins.igMethodRef()?.takeIf { r ->
                    ins.opcode == Opcode.INVOKE_VIRTUAL && r.returnType == "Z" && r.parameterTypes.isEmpty()
                }
            }
            val gateMethod = composeGate?.let { cg ->
                classDefByOrNull(cg.definingClass)?.methods?.singleOrNull {
                    it.name == cg.name && it.parameterTypes.isEmpty() && it.returnType == "Z"
                }
            }
            val modeField = gateMethod?.implementation?.instructions?.firstNotNullOfOrNull { ins ->
                ins.igFieldRef()?.takeIf { f ->
                    ins.opcode == Opcode.IGET_OBJECT && f.definingClass == composeGate.definingClass
                }
            }
            if (modeField != null) {
                classDefForEach { cls ->
                    if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
                    val hits = cls.methods.any { m ->
                        m.implementation?.instructions?.any {
                            it.opcode == Opcode.IGET_OBJECT && it.igFieldRef()?.toString() == modeField.toString()
                        } == true
                    }
                    if (!hits) return@classDefForEach
                    mutableClassDefBy(cls).methods.forEach { m ->
                        val code = m.implementation?.instructions?.toList() ?: return@forEach
                        val loads = code.indices.filter {
                            code[it].opcode == Opcode.IGET_OBJECT && code[it].igFieldRef()?.toString() == modeField.toString()
                        }
                        for (idx in loads.reversed()) {
                            val unbox = code.getOrNull(idx + 4)
                            val res = code.getOrNull(idx + 5)
                            if (unbox?.igMethodRef()?.let {
                                    it.definingClass == "Ljava/lang/Boolean;" && it.name == "booleanValue"
                                } == true && res?.opcode == Opcode.MOVE_RESULT
                            ) {
                                val reg = (res as OneRegisterInstruction).registerA
                                m.addInstructions(
                                    idx + 6,
                                    """
                                        invoke-static/range { v$reg .. v$reg }, $PRIVACY_DM_CLASS->useComposeInbox(Z)Z
                                        move-result v$reg
                                    """.trimIndent(),
                                )
                            }
                        }
                    }
                }
            }
        }

        val notesModel = Fingerprint(
            returnType = "V",
            strings = listOf("notes_tray_bind_"),
            custom = { m, _ -> m.parameterTypes.size == 1 },
        ).methodOrNull?.parameterTypes?.singleOrNull()?.toString()

        if (notesModel != null) {
            val helperCls = mutableClassDefByOrNull(PRIVACY_DM_CLASS)
            val stub = helperCls?.methods?.singleOrNull {
                it.name == "isNotesRow" && it.parameterTypes.map(Any::toString) == listOf("Ljava/lang/Object;") && it.returnType == "Z"
            }
            stub?.addInstructions(
                0,
                """
                    instance-of v0, p0, $notesModel
                    return v0
                """.trimIndent(),
            )
        }
    }
}

// ── 71. Disable Vanish Mode / Disappearing Messages Swipe-Up ─────────────────

@Suppress("unused")
val disableDisappearingSwipePatch = bytecodePatch(
    name = "Disable Vanish Mode swipe-up",
    description = "Prevents accidental upward drag gestures in Direct threads from activating disappearing messages / Vanish Mode. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_DM)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.DISABLE_DISAPPEARING_SWIPE)
        val refreshParent = "Lcom/instagram/ui/widget/refresh/RefreshableNestedScrollingParent;"
        mutableClassDefByOrNull(refreshParent)?.methods?.firstOrNull {
            it.name == "setRefreshingDistance" && it.returnType == "V"
        }?.igReturnVoidIf(PRIVACY_DM_CLASS, "isDisappearingSwipeBlocked")
    }
}

// ── 72. Unlimited Replay for View Once / Ephemeral Media ─────────────────────

@Suppress("unused")
val makeEphemeralPermanentPatch = bytecodePatch(
    name = "Unlimited replay for View Once media",
    description = "Allows replaying View Once / disappearing DM photos and videos locally. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_DM)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.MAKE_EPHEMERAL_PERMANENT)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 64. Hide Suggested Accounts & Channels in DMs ────────────────────────────

@Suppress("unused")
val hideDmSuggestedAccountsPatch = bytecodePatch(
    name = "Hide suggested accounts in DMs",
    description = "Filters suggested contacts and non-follower recommendations inside the Direct inbox via network gating. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_DM)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_DM_SUGGESTED_ACCOUNTS)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 65. Direct-Only Focus Mode (Chat Only) ───────────────────────────────────

@Suppress("unused")
val chatOnlyModePatch = bytecodePatch(
    name = "Direct-only focus mode",
    description = "Turns Instagram into a clean messaging-only client by suppressing Feed, Reels, and Explore when enabled. [Toggle in Settings: Restart]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_DM)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.CHAT_ONLY_MODE)
        ensureTigonNetworkBlockedHook()
        ensureTabListHook()
    }
}
