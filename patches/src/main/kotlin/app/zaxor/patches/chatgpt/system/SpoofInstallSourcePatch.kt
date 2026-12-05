// patches/src/main/kotlin/app/zaxor/patches/chatgpt/system/SpoofInstallSourcePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Two-layer Play Store install-source spoofing for ChatGPT
// Derived from ineednotitle/Proteus-Patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.system

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_SETTINGS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.INSTALL_SOURCE_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.ensureMinimumLocals
import app.zaxor.patches.chatgpt.shared.escapeSmaliString
import app.zaxor.patches.chatgpt.shared.indexAfterSuperCall
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.resolveMainApplicationOnCreate
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference

private const val PACKAGE_MANAGER = "Landroid/content/pm/PackageManager;"
private const val INSTALL_SOURCE_INFO = "Landroid/content/pm/InstallSourceInfo;"
private const val SESSION_INFO = "Landroid/content/pm/PackageInstaller\$SessionInfo;"
private const val PACKAGE_SOURCE_STORE = 2

private val installerPackageOption = stringOption(
    key = "installerPackageName",
    default = "com.android.vending",
    values = mapOf(
        "Google Play Store" to "com.android.vending",
        "Samsung Galaxy Store" to "com.sec.android.app.samsungapps",
        "Aurora / Amazon Store" to "com.amazon.venezia",
    ),
    title = "Store package to impersonate",
    description = "Installer package name reported to ChatGPT (default: com.android.vending).",
    required = true,
) { it != null && Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$").matches(it) }

private fun MethodReference.isInstallerStringGetter(): Boolean =
    (definingClass == PACKAGE_MANAGER && name == "getInstallerPackageName" && returnType == "Ljava/lang/String;") ||
        (definingClass == INSTALL_SOURCE_INFO && name in setOf(
            "getInitiatingPackageName",
            "getInstallingPackageName",
            "getOriginatingPackageName",
            "getUpdateOwnerPackageName",
        ) && returnType == "Ljava/lang/String;") ||
        (definingClass == SESSION_INFO && name in setOf(
            "getInstallerPackageName",
            "getInstallInitiatingPackageName",
            "getInstallOriginatingPackageName",
        ) && returnType == "Ljava/lang/String;")

private fun MethodReference.isPackageSourceIntGetter(): Boolean =
    definingClass == INSTALL_SOURCE_INFO && name == "getPackageSource" && returnType == "I"

@Suppress("unused")
val spoofInstallSourcePatch = patch(
    name = "Spoof install source",
    description = "Reports Google Play Store (com.android.vending) as ChatGPT's install source across PackageManager/InstallSourceInfo DEX call sites and ActivityThread.sPackageManager. [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_SETTINGS)
    dependsOn(chatGptSettingsMenuPatch)
    installerPackageOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.SPOOF_INSTALL_SOURCE)
        val installer = installerPackageOption.value ?: "com.android.vending"

        // Layer 1: DEX call-site result substitution.
        val owners = mutableListOf<String>()
        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = def.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ((ins as ReferenceInstruction).reference as? MethodReference)?.let {
                            it.isInstallerStringGetter() || it.isPackageSourceIntGetter()
                        } == true
                } == true
            }
            if (hits) owners += def.type
        }
        for (owner in owners) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                val code = method.implementation?.instructions?.toList() ?: continue
                code.indices.reversed().forEach { index ->
                    val ins = code[index]
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEach
                    val ref = (ins as ReferenceInstruction).reference as? MethodReference ?: return@forEach
                    val isInt = ref.isPackageSourceIntGetter()
                    if (!isInt && !ref.isInstallerStringGetter()) return@forEach
                    val next = code.getOrNull(index + 1) as? OneRegisterInstruction ?: return@forEach
                    val expectedOp = if (isInt) Opcode.MOVE_RESULT else Opcode.MOVE_RESULT_OBJECT
                    if (next.opcode != expectedOp) return@forEach
                    val reg = next.registerA
                    if (isInt) {
                        val op = if (reg < 16) "const/4" else "const/16"
                        method.replaceInstruction(index + 1, "$op v$reg, 0x$PACKAGE_SOURCE_STORE")
                    } else {
                        method.replaceInstruction(
                            index + 1,
                            BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, reg, ImmutableStringReference(installer)),
                        )
                    }
                }
            }
        }

        // Layer 2: Binder proxy in MainApplication.onCreate.
        val onCreate = resolveMainApplicationOnCreate()
        if (ensureMinimumLocals(onCreate, 1)) {
            onCreate.addInstructions(
                0,
                """
                    const-string/jumbo v0, "${escapeSmaliString(installer)}"
                    invoke-static {v0}, $INSTALL_SOURCE_CLASS->init(Ljava/lang/String;)V
                """.trimIndent(),
            )
        }
    }
}
