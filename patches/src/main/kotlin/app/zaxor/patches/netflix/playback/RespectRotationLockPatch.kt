// patches/src/main/kotlin/app/zaxor/patches/netflix/playback/RespectRotationLockPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Respect Android rotation lock in player
// Portions derived from semicoloncolonel/mobile-morphe-patches (GPL-3.0).

package app.zaxor.patches.netflix.playback

import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.zaxor.patches.netflix.settings.netflixSettingsMenuPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_PLAYBACK
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_PREFIX
import app.zaxor.patches.netflix.shared.NetflixConstants.ROTATION_LOCK_CLASS
import app.zaxor.patches.netflix.shared.NetflixFeatureId
import app.zaxor.patches.netflix.shared.markNetflixFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private enum class OrientationCall(val parameters: List<String>, val returnType: String, val helper: String) {
    SET(listOf("I"), "V", "$ROTATION_LOCK_CLASS->setRequestedOrientation(Landroid/app/Activity;I)V"),
    GET(emptyList(), "I", "$ROTATION_LOCK_CLASS->getRequestedOrientation(Landroid/app/Activity;)I"),
}

private fun Instruction.orientationCall(): OrientationCall? {
    if (opcode != Opcode.INVOKE_VIRTUAL && opcode != Opcode.INVOKE_VIRTUAL_RANGE) return null
    val ref = (this as ReferenceInstruction).reference as? MethodReference ?: return null
    if (ref.definingClass != "Landroid/app/Activity;") return null
    val call = when (ref.name) {
        "setRequestedOrientation" -> OrientationCall.SET
        "getRequestedOrientation" -> OrientationCall.GET
        else -> return null
    }
    return call.takeIf {
        ref.returnType == it.returnType && ref.parameterTypes.map { t -> t.toString() } == it.parameters
    }
}

@Suppress("unused")
val respectRotationLockPatch = bytecodePatch(
    name = "Respect rotation lock",
    description = "Keeps the player on one side of landscape while auto-rotate is off instead of flipping upside down. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_PLAYBACK)
    compatibleWith(COMPATIBILITY_NETFLIX)
    dependsOn(netflixSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markNetflixFeatureApplied(NetflixFeatureId.RESPECT_ROTATION_LOCK)

        val targets = mutableListOf<String>()
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            if (cls.methods.any { m -> m.implementation?.instructions?.any { it.orientationCall() != null } == true }) {
                targets += cls.type
            }
        }

        val counts = mutableMapOf<OrientationCall, Int>()
        targets.forEach { type ->
            mutableClassDefBy(type).methods.forEach { method ->
                val insns = method.implementation?.instructions?.toList() ?: return@forEach
                insns.forEachIndexed { index, ins ->
                    val call = ins.orientationCall() ?: return@forEachIndexed
                    val smali = when (ins) {
                        is FiveRegisterInstruction -> {
                            val regs = listOf(ins.registerC, ins.registerD).take(ins.registerCount)
                            "invoke-static {${regs.joinToString { "v$it" }}}, ${call.helper}"
                        }
                        is RegisterRangeInstruction ->
                            "invoke-static/range { v${ins.startRegister} .. v${ins.startRegister + ins.registerCount - 1} }, ${call.helper}"
                        else -> throw PatchException("Unexpected ${call.name} instruction in $type")
                    }
                    method.replaceInstruction(index, smali)
                    counts.merge(call, 1, Int::plus)
                }
            }
        }

        OrientationCall.entries.forEach { call ->
            if (counts[call] == null) throw PatchException("No ${call.name} orientation calls found")
        }
    }
}
