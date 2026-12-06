// patches/src/main/kotlin/app/zaxor/patches/chatgpt/chats/DeveloperSettingsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Unlock built-in Developer Settings & Statsig Feature Flag Explorer

package app.zaxor.patches.chatgpt.chats

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_CHATS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.STATSIG_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.isStaticMethod
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.paramTypeStrings
import app.zaxor.patches.chatgpt.shared.parameterWordCount
import app.zaxor.patches.chatgpt.shared.smaliRegisterName
import app.zaxor.patches.chatgpt.shared.stringConstantOrNull
import app.zaxor.patches.chatgpt.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter

@Suppress("unused")
val developerSettingsPatch = patch(
    name = "Developer settings & Feature Flag Explorer",
    description = "Unlocks ChatGPT's hidden Debug / Developer Settings & Experiment Overrides menu in Settings and powers the live Statsig Feature Flag Explorer with local client-side boolean overrides. [Toggle in Settings: Live / Restart, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_CHATS)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.DEVELOPER_SETTINGS)

        var devHooks = 0
        var statsigHooks = 0

        val devTargets = mutableListOf<Pair<String, Method>>()
        val statsigTargets = mutableListOf<Pair<String, Method>>()

        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in def.methods) {
                val strs = m.stringConstants()
                if (strs.isEmpty()) continue
                if ("experiment_overrides" in strs && "debug_section" in strs) {
                    devTargets += def.type to m
                }
                if (!isStaticMethod(m.accessFlags) &&
                    m.returnType == "Z" &&
                    m.parameterTypes.size == 2 &&
                    m.paramTypeStrings()[0] == "Ljava/lang/String;" &&
                    "checkGate" in strs
                ) {
                    statsigTargets += def.type to m
                }
            }
        }

        // 1. Unlock hidden Settings debug_section (experiment_overrides + developer_settings) gated live.
        // Narrow strictly to IGET_BOOLEAN instructions guarding the experiment_overrides / debug_section window.
        for ((owner, m) in devTargets) {
            val target = mutableClassDefBy(owner).methods.first {
                it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
            }
            val code = target.implementation?.instructions?.toList() ?: continue
            val expIdx = code.indexOfFirst { it.stringConstantOrNull() == "experiment_overrides" }
            val debugIdx = code.indexOfFirst { it.stringConstantOrNull() == "debug_section" }
            val windowStart = when {
                expIdx >= 0 && debugIdx >= 0 -> maxOf(0, minOf(expIdx, debugIdx) - 12)
                expIdx >= 0 -> maxOf(0, expIdx - 12)
                debugIdx >= 0 -> maxOf(0, debugIdx - 12)
                else -> 0
            }
            val windowEnd = when {
                expIdx >= 0 && debugIdx >= 0 -> maxOf(expIdx, debugIdx)
                debugIdx >= 0 -> debugIdx
                expIdx >= 0 -> expIdx
                else -> code.size
            }
            val flagReadIndices = code.withIndex().mapNotNull { (idx, ins) ->
                if (idx !in windowStart until windowEnd) return@mapNotNull null
                if (ins.opcode != Opcode.IGET_BOOLEAN) return@mapNotNull null
                if (code.getOrNull(idx + 1)?.opcode != Opcode.IF_EQZ) return@mapNotNull null
                val field = (ins as? ReferenceInstruction)?.reference as? FieldReference ?: return@mapNotNull null
                if (field.definingClass == owner) {
                    idx to (ins as OneRegisterInstruction).registerA
                } else {
                    null
                }
            }
            flagReadIndices.sortedByDescending { it.first }.forEach { (idx, reg) ->
                val regName = target.smaliRegisterName(reg)
                target.addInstructions(
                    idx + 1,
                    """
                        invoke-static/range {$regName .. $regName}, $STATSIG_CLASS->shouldShowDevSettings(Z)Z
                        move-result $regName
                    """.trimIndent(),
                )
                devHooks++
            }
        }

        // 2. Observe & override StatsigClient.checkGate(String, CheckGateOptions)Z via a clean private trampoline.
        // Preserves intact p1 (gateName) across all return paths and eliminates register/branch hazards.
        for ((owner, m) in statsigTargets) {
            val mutableOwner = mutableClassDefBy(owner)
            val target = mutableOwner.methods.first {
                it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
            }
            val originalImpl = target.implementation ?: continue
            val paramsCopy = target.parameters.map { ImmutableMethodParameter(it.type, it.annotations, it.name) }
            val origCopy = ImmutableMethodImplementation.of(originalImpl)
            val helperName = "zaxorOrigCheckGate$$statsigHooks"
            val helper = ImmutableMethod(
                owner,
                helperName,
                paramsCopy,
                target.returnType,
                AccessFlags.PRIVATE.value,
                null,
                null,
                origCopy,
            ).toMutable()
            mutableOwner.methods.add(helper)

            val paramWords = target.parameterWordCount()
            val lastParam = paramWords - 1
            val paramSig = target.paramTypeStrings().joinToString("")
            val wrapper = ImmutableMethod(
                owner,
                target.name,
                paramsCopy,
                target.returnType,
                target.accessFlags,
                target.annotations,
                target.hiddenApiRestrictions,
                MutableMethodImplementation(2 + paramWords),
            ).toMutable()
            wrapper.addInstructions(
                0,
                """
                    invoke-direct/range {p0 .. p$lastParam}, $owner->$helperName($paramSig)Z
                    move-result v0
                    invoke-static {p1, v0}, $STATSIG_CLASS->interceptCheckGate(Ljava/lang/String;Z)Z
                    move-result v0
                    return v0
                """.trimIndent(),
            )
            mutableOwner.methods.remove(target)
            mutableOwner.methods.add(wrapper)
            statsigHooks++
        }

        if (devHooks == 0) {
            throw PatchException("ChatGPT: built-in Developer Settings / debug_section builder not found.")
        }
        if (statsigHooks == 0) {
            throw PatchException("ChatGPT: StatsigClient.checkGate(String, ...)Z not found.")
        }
    }
}
