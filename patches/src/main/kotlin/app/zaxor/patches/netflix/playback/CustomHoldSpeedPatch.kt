// patches/src/main/kotlin/app/zaxor/patches/netflix/playback/CustomHoldSpeedPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Customizable press-and-hold playback speed (1.5x–3.0x)

package app.zaxor.patches.netflix.playback

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.intOption
import app.morphe.patcher.patch.mutableClassDefBy
import app.zaxor.patches.netflix.settings.netflixSettingsMenuPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_PLAYBACK
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_PREFIX
import app.zaxor.patches.netflix.shared.NetflixConstants.RUNTIME_CLASS
import app.zaxor.patches.netflix.shared.NetflixFeatureId
import app.zaxor.patches.netflix.shared.applyNetflixDefault
import app.zaxor.patches.netflix.shared.markNetflixFeatureApplied
import app.zaxor.patches.netflix.shared.paramTypeStrings
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val ONE_POINT_FIVE_BITS = 0x3fc00000L // 1.5f
private const val TWO_POINT_ZERO_BITS = 0x40000000L // 2.0f
private const val ZERO_POINT_FIVE_BITS = 0x3f000000L // 0.5f

private val holdSpeedOption = intOption(
    key = "defaultHoldSpeedX10",
    default = 20,
    values = mapOf(
        "1.5x (Stock)" to 15,
        "2.0x" to 20,
        "2.5x" to 25,
        "3.0x" to 30,
    ),
    title = "Default press-and-hold speed",
    description = "Initial playback speed when pressing and holding the player screen (changeable live in Settings).",
    required = true,
) { it in 10..30 }

@Suppress("unused")
val customHoldSpeedPatch = bytecodePatch(
    name = "Custom hold-to-speedup rate",
    description = "Lets you customize Netflix's press-and-hold fast-forward speed (1.5x, 2.0x, 2.5x, or 3.0x) live in Settings. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_PLAYBACK)
    compatibleWith(COMPATIBILITY_NETFLIX)
    dependsOn(netflixSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    holdSpeedOption()

    execute {
        markNetflixFeatureApplied(NetflixFeatureId.CUSTOM_HOLD_SPEED)
        applyNetflixDefault("nf_hold_speed_x10", (holdSpeedOption.value ?: 20).toString())

        // 1. Raise upper speed clamp in PlayerFragment.a(float): clamp(f, 0.5f, 2.0f) -> clamp(f, 0.5f, getMaxPlaybackSpeedCap(2.0f))
        var clampHooked = false
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX) || clampHooked) return@classDefForEach
            for (m in cls.methods) {
                if (m.returnType == "V" && m.paramTypeStrings() == listOf("F")) {
                    val insns = m.implementation?.instructions?.toList() ?: continue
                    val hasHalf = insns.any { it.opcode == Opcode.CONST_HIGH16 && (it as com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction).wideLiteral == ZERO_POINT_FIVE_BITS }
                    val twoIdx = insns.indexOfFirst { it.opcode == Opcode.CONST_HIGH16 && (it as com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction).wideLiteral == TWO_POINT_ZERO_BITS }
                    if (hasHalf && twoIdx >= 0) {
                        val mutMethod = mutableClassDefBy(cls.type).methods.first { it.name == m.name && it.paramTypeStrings() == listOf("F") }
                        val reg = (insns[twoIdx] as OneRegisterInstruction).registerA
                        mutMethod.addInstructions(
                            twoIdx + 1,
                            """
                                invoke-static/range {v$reg .. v$reg}, $RUNTIME_CLASS->getMaxPlaybackSpeedCap(F)F
                                move-result v$reg
                            """.trimIndent(),
                        )
                        clampHooked = true
                        break
                    }
                }
            }
        }
        if (!clampHooked) throw PatchException("Netflix playback speed clamp method not found")

        // 2. Hook every 1.5f constant passed to setPlaybackSpeed(1.5f) in the hold-to-fast-forward handler (o.ozb).
        var holdHooked = 0
        val owners = mutableListOf<String>()
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = cls.methods.any { m ->
                val insns = m.implementation?.instructions?.toList() ?: return@any false
                insns.indices.any { i ->
                    insns[i].opcode == Opcode.CONST_HIGH16 &&
                        (insns[i] as com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction).wideLiteral == ONE_POINT_FIVE_BITS &&
                        (i + 1 until minOf(insns.size, i + 4)).any { j ->
                            insns[j].opcode == Opcode.INVOKE_VIRTUAL &&
                                ((insns[j] as ReferenceInstruction).reference as? MethodReference)?.let { ref ->
                                    ref.returnType == "V" && ref.parameterTypes.map { it.toString() } == listOf("F")
                                } == true
                        }
                }
            }
            if (hits) owners += cls.type
        }

        for (owner in owners) {
            for (m in mutableClassDefBy(owner).methods) {
                val insns = m.implementation?.instructions?.toList() ?: continue
                for (i in insns.indices.reversed()) {
                    val ins = insns[i]
                    if (ins.opcode == Opcode.CONST_HIGH16 &&
                        (ins as com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction).wideLiteral == ONE_POINT_FIVE_BITS
                    ) {
                        val invokesSpeedSetter = (i + 1 until minOf(insns.size, i + 4)).any { j ->
                            insns[j].opcode == Opcode.INVOKE_VIRTUAL &&
                                ((insns[j] as ReferenceInstruction).reference as? MethodReference)?.let { ref ->
                                    ref.returnType == "V" && ref.parameterTypes.map { it.toString() } == listOf("F")
                                } == true
                        }
                        if (invokesSpeedSetter) {
                            val reg = (ins as OneRegisterInstruction).registerA
                            m.addInstructions(
                                i + 1,
                                """
                                    invoke-static/range {v$reg .. v$reg}, $RUNTIME_CLASS->getHoldPlaybackSpeed(F)F
                                    move-result v$reg
                                """.trimIndent(),
                            )
                            holdHooked++
                        }
                    }
                }
            }
        }
        if (holdHooked == 0) throw PatchException("Netflix hold-to-fast-forward 1.5f call sites not found")
    }
}
