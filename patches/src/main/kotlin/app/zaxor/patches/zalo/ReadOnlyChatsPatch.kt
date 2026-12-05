package app.zaxor.patches.zalo

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction

private object ReadOnlyMenuCreateFingerprint : Fingerprint(
    definingClass = "Lcom/zing/zalo/ui/chat/contextmenu/ConversationContextMenuView;",
    name = "X6",
    parameters = listOf("Lxeq;"),
    returnType = "Lcom/zing/zalo/zdesign/component/popover/PopoverView;",
)

private object ReadOnlyMenuClickFingerprint : Fingerprint(
    definingClass = "Lcom/zing/zalo/ui/chat/contextmenu/ConversationContextMenuView;",
    name = "Y6",
    parameters = emptyList(),
    returnType = "V",
)

private object ReadOnlyChatInputBarFingerprint : Fingerprint(
    definingClass = "Lcom/zing/zalo/ui/chat/widget/inputbar/ChatInputBar;",
    name = "<init>",
    parameters = listOf("Landroid/content/Context;", "Ljava/lang/String;", "Ln84;", "Lgb4;", "Lvo7;"),
    returnType = "V",
)

private object ReadOnlyReactionPickerFingerprint : Fingerprint(
    definingClass = "Lcom/zing/zalo/ui/widget/reaction/ReactionPickerView;",
    name = "<init>",
    parameters = listOf("Landroid/content/Context;", "Z", "Ljava/lang/String;", "Ls9l;", "Ljava/lang/String;"),
    returnType = "V",
)

private object ReadOnlyQuickHeartFingerprint : Fingerprint(
    definingClass = "Lcom/zing/zalo/ui/chat/chatrow/ChatRow;",
    name = "I",
    parameters = listOf("Lv9h;", "Lh04;"),
    returnType = "Z",
)

private object ReadOnlyActionBarButtonFingerprint : Fingerprint(
    definingClass = "Lcom/zing/zalo/ui/chat/actionbar/ChatViewActionBarButton;",
    name = "setIconResId",
    parameters = listOf("I"),
    returnType = "V",
)

@Suppress("unused")
val readOnlyChatsPatch = patch(
    name = "Read-only chats",
    description = "Long-press a conversation in the Messages list to lock it read-only, preventing accidental messages, reactions, or calls.",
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
        registerApplied(PatchId.READ_ONLY_CHATS)
        check(ReadOnlyMenuCreateFingerprint.matchAll(1..1).size == 1)
        check(ReadOnlyMenuClickFingerprint.matchAll(1..1).size == 1)
        check(ReadOnlyChatInputBarFingerprint.matchAll(1..1).size == 1)
        check(ReadOnlyReactionPickerFingerprint.matchAll(1..1).size == 1)
        check(ReadOnlyQuickHeartFingerprint.matchAll(1..1).size == 1)
        check(ReadOnlyActionBarButtonFingerprint.matchAll(1..1).size == 1)

        // 1. Append the Read-only toggle item to the conversation context menu list.
        // In X6(Lxeq;), Z6(p1) returns the List into v12 (overwriting p1), while v0 is free until new-instance Lmm1.
        val menuCreate = ReadOnlyMenuCreateFingerprint.method
        val createCode = checkNotNull(menuCreate.implementation).instructions.toList()
        val buildListIdx = createCode.indices.single {
            (createCode[it] as? ReferenceInstruction)?.reference?.toString() ==
                "Lcom/zing/zalo/ui/chat/contextmenu/ConversationContextMenuView;->Z6(Lxeq;)Ljava/util/List;"
        }
        check(createCode[buildListIdx + 1].opcode == Opcode.MOVE_RESULT_OBJECT)
        val listReg = (createCode[buildListIdx + 1] as OneRegisterInstruction).registerA
        check(menuCreate.implementation!!.registerCount <= 16)
        menuCreate.addInstructions(
            buildListIdx + 2,
            "invoke-static {v$listReg, p0, v0}, $READ_ONLY_CHATS->appendMenuItem(Ljava/util/List;Ljava/lang/Object;Ljava/lang/Object;)V",
        )
        menuCreate.addInstructions(buildListIdx, "move-object v0, p1")

        // 2. Handle clicks on our Read-only menu item before Zalo dispatches native menu actions.
        val menuClick = ReadOnlyMenuClickFingerprint.method
        val clickFirst = checkNotNull(menuClick.implementation).instructions.first()
        menuClick.addInstructionsWithLabels(
            0,
            """
                invoke-static {p0}, $READ_ONLY_CHATS->handleMenuClick(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :zaxor_native_conv_menu
                return-void
            """.trimIndent(),
            ExternalLabel("zaxor_native_conv_menu", clickFirst),
        )

        // 3. Replace composer with Read-only banner when entering a locked chat.
        val inputBarInit = ReadOnlyChatInputBarFingerprint.method
        val inputCode = checkNotNull(inputBarInit.implementation).instructions.toList()
        val inputReturns = inputCode.indices.filter { inputCode[it].opcode == Opcode.RETURN_VOID }
        check(inputReturns.isNotEmpty())
        for (retIdx in inputReturns.asReversed()) {
            inputBarInit.replaceInstruction(retIdx, "move-object/from16 v0, p0")
            inputBarInit.addInstructions(
                retIdx + 1,
                """
                    move-object/from16 v1, p2
                    invoke-static {v0, v1}, $READ_ONLY_CHATS->applyInputBar(Landroid/view/View;Ljava/lang/String;)V
                    return-void
                """.trimIndent(),
            )
        }

        // 4. Hide emoji reaction picker in locked chats.
        val reactionInit = ReadOnlyReactionPickerFingerprint.method
        val reactionCode = checkNotNull(reactionInit.implementation).instructions.toList()
        val reactionReturns = reactionCode.indices.filter { reactionCode[it].opcode == Opcode.RETURN_VOID }
        check(reactionReturns.isNotEmpty())
        for (retIdx in reactionReturns.asReversed()) {
            reactionInit.replaceInstruction(
                retIdx,
                "invoke-static/range {p0 .. p0}, $READ_ONLY_CHATS->applyReactionPicker(Landroid/view/View;)V",
            )
            reactionInit.addInstructions(retIdx + 1, "return-void")
        }

        // 5. Hide quick-heart on media bubbles in locked chats.
        val quickHeart = ReadOnlyQuickHeartFingerprint.method
        val quickHeartFirst = checkNotNull(quickHeart.implementation).instructions.first()
        quickHeart.addInstructionsWithLabels(
            0,
            """
                invoke-static {}, $READ_ONLY_CHATS->shouldHideQuickHeart()Z
                move-result v0
                if-eqz v0, :zaxor_native_quick_heart
                const/4 v0, 0x0
                return v0
            """.trimIndent(),
            ExternalLabel("zaxor_native_quick_heart", quickHeartFirst),
        )

        // 6. Hide call / video / invite buttons in chat header when locked.
        val actionBarBtn = ReadOnlyActionBarButtonFingerprint.method
        actionBarBtn.addInstructions(
            0,
            "invoke-static {p0, p1}, $READ_ONLY_CHATS->applyActionBarButton(Landroid/view/View;I)V",
        )

        registerHooks(
            PatchId.READ_ONLY_CHATS,
            menuCreate, menuClick, inputBarInit, reactionInit, quickHeart, actionBarBtn,
        )
        attachZaxorSettings("attachReadOnlyChats")
    }
}
