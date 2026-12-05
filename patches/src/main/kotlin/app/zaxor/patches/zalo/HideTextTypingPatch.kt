package app.zaxor.patches.zalo

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.literal
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.string
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.AccessFlags

// 26.12.01 unified both direct and group typing into SendTypingUseCase (bnn.a(ann, boolean)).
// ann.b (the single non-static int field on the request param) == 0 marks text typing.
private object SendTypingUseCaseFingerprint : Fingerprint(
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("L", "Z"),
    filters = listOf(
        literal(10000),
        string("MessageRepository"),
        literal(3000),
        literal(3600001),
        string("SendTypingUseCase"),
    ),
)

@Suppress("unused")
val hideTextTypingPatch = patch(
    name = "Hide text typing",
    description = "Hide outgoing text typing in direct and group chats when enabled in Zaxor Settings.",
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
        registerApplied(PatchId.HIDE_TEXT_TYPING)
        check(SendTypingUseCaseFingerprint.matchAll(1..1).size == 1)
        val method = SendTypingUseCaseFingerprint.method
        val paramType = method.parameterTypes[0].toString()
        val typeField = classDefBy(paramType).fields.single {
            !AccessFlags.STATIC.isSet(it.accessFlags) && it.type == "I"
        }
        val impl = method.implementation!!
        check(impl.registerCount - 3 >= 1) { "SendTypingUseCase has no free local register" }
        val first = impl.instructions.first()
        method.addInstructionsWithLabels(0, """
            if-eqz p1, :zaxor_send_typing
            iget v0, p1, $paramType->${typeField.name}:I
            if-nez v0, :zaxor_send_typing
            invoke-static {}, Lcom/zing/zalo/MainApplication;->getAppContext()Landroid/content/Context;
            move-result-object v0
            invoke-static {v0}, $CHAT_OPTIONS->isTypingHidden(Landroid/content/Context;)Z
            move-result v0
            if-eqz v0, :zaxor_send_typing
            return-void
        """.trimIndent(), ExternalLabel("zaxor_send_typing", first))
        registerHooks(PatchId.HIDE_TEXT_TYPING, method)
        attachZaxorSettings("attachTyping")
    }
}