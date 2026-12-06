/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.patches.threads.profile

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.threads.compat.AppCompatibilities
import app.zaxor.patches.threads.misc.extension.EXTENSION_PACKAGE
import app.zaxor.patches.threads.misc.extension.enableStatus
import app.zaxor.patches.threads.misc.extension.parameterRegister
import app.zaxor.patches.threads.misc.extension.requireStatusMethod
import app.zaxor.patches.threads.misc.extension.threadsExtensionPatch
import app.zaxor.patches.threads.misc.settings.EXTENSION_ROOT
import app.zaxor.patches.threads.misc.settings.settingsPatch
import app.zaxor.patches.threads.util.findMutableMethodOf
import app.zaxor.patches.threads.util.getReference
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val PATCH = "Hide verified badges"
private const val BADGE_HOOK = "$EXTENSION_PACKAGE/profile/VerifiedBadges;"
private const val SHOW_BADGE = "$BADGE_HOOK->show(Z)Z"

/**
 * UI-only verified badge suppression: intercepts Compose verified-badge inline text renderers
 * (matched by the `"verified_badge"` inline content key) without touching `User.isVerified()`, so
 * feed post filters that inspect verified accounts keep working accurately.
 */
@Suppress("unused")
val hideVerifiedBadgesPatch = bytecodePatch(
    name = PATCH,
    description = "Hides verified checkmark badges next to usernames in feeds and posts (UI-only, leaves feed filters intact). " +
        "Starts off. Turn it on in Threads X0R settings > Appearance.",
    default = true,
) {
    category("Interface")
    dependsOn(settingsPatch)
    dependsOn(threadsExtensionPatch)
    compatibleWith(*AppCompatibilities.threads())

    execute {
        requireStatusMethod("hideVerifiedBadges")

        val booleanParamTargets = mutableListOf<Pair<Method, Int>>()
        val fieldReadTargets = mutableListOf<Pair<Method, Int>>()

        classDefForEach { cd ->
            if (cd.type.startsWith(EXTENSION_ROOT)) return@classDefForEach
            for (m in cd.methods) {
                val impl = m.implementation ?: continue
                val insns = impl.instructions.toList()
                val hasVerifiedTag = insns.any {
                    (it.opcode == Opcode.CONST_STRING || it.opcode == Opcode.CONST_STRING_JUMBO) &&
                        it.getReference<StringReference>()?.string == "verified_badge"
                }
                if (!hasVerifiedTag) continue

                // Case 1: Composable helper with a single boolean parameter (isVerified), e.g. LX/YaN;->A03(Composer, String, int, boolean)V
                val boolParams = m.parameterTypes.indices.filter { m.parameterTypes[it].toString() == "Z" }
                if (boolParams.size == 1 && m.returnType == "V") {
                    booleanParamTargets += m to boolParams.single()
                    continue
                }

                // Case 2: Annotated string builder reading boolean verified field from an array of user entries, e.g. LX/5JW;->A00
                if (m.parameterTypes.any { it.toString().startsWith("[L") }) {
                    val igetBools = insns.indices.filter { insns[it].opcode == Opcode.IGET_BOOLEAN }
                    if (igetBools.size == 1) {
                        fieldReadTargets += m to igetBools.single()
                    }
                }
            }
        }

        if (booleanParamTargets.isEmpty() && fieldReadTargets.isEmpty()) {
            throw PatchException("$PATCH: found no verified_badge Compose renderers to hook")
        }

        for ((method, paramIdx) in booleanParamTargets) {
            val mutable = mutableClassDefBy(method.definingClass).findMutableMethodOf(method)
            val reg = mutable.parameterRegister(paramIdx)
            mutable.addInstructions(
                0,
                """
                    invoke-static/range { $reg .. $reg }, $SHOW_BADGE
                    move-result $reg
                """,
            )
        }

        for ((method, igetIdx) in fieldReadTargets) {
            val mutable = mutableClassDefBy(method.definingClass).findMutableMethodOf(method)
            val ins = mutable.implementation!!.instructions.toList()[igetIdx] as TwoRegisterInstruction
            val reg = ins.registerA
            mutable.addInstructions(
                igetIdx + 1,
                """
                    invoke-static/range { v$reg .. v$reg }, $SHOW_BADGE
                    move-result v$reg
                """,
            )
        }

        enableStatus("hideVerifiedBadges")
    }
}
