// patches/src/main/kotlin/app/zaxor/patches/soundcloud/ui/StopIdleDiscoverAnimationsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Stops idle infinite Compose animations on Discover tab
// Portions derived from Allvoid/arsound FeedMuteIconPatch (GPL-3.0).

package app.zaxor.patches.soundcloud.ui

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.removeInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.soundcloud.settings.soundCloudSettingsMenuPatch
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.CATEGORY_INTERFACE
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.COMPATIBILITY_SOUNDCLOUD
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.SC_ROOT
import app.zaxor.patches.soundcloud.shared.SoundCloudFeatureId
import app.zaxor.patches.soundcloud.shared.exactMethodOrNull
import app.zaxor.patches.soundcloud.shared.markSoundCloudFeatureApplied
import app.zaxor.patches.soundcloud.shared.methodRefOrNull
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private const val INFINITE_TRANSITION_KT = "Landroidx/compose/animation/core/InfiniteTransitionKt;"
private const val TRANSITION_VALUE = "Landroidx/compose/animation/core/InfiniteTransition\$TransitionAnimationState;"
private const val FROZEN_FILL = "0x3f2147ae"
private const val RADIAL_SPINNER = "${SC_ROOT}ui/components/compose/progress/RadialSpinner;"
private const val SPACER_KT = "Landroidx/compose/foundation/layout/SpacerKt;"
private const val FEED_CONTENT_STATE = "${SC_ROOT}features/feed/ui/models/FeedContentState;"

@Suppress("unused")
val stopIdleDiscoverAnimationsPatch = patch(
    name = "Stop idle Discover animations",
    description = "Eliminates endless 60/120fps Compose redraws in the Discover 'Tap to preview' speaker overlay and hidden card loading spinners to cut idle GPU and battery drain.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SOUNDCLOUD)
    category(CATEGORY_INTERFACE)
    dependsOn(soundCloudSettingsMenuPatch)

    execute {
        markSoundCloudFeatureApplied(SoundCloudFeatureId.STOP_IDLE_DISCOVER_ANIMATIONS)

        // 1. Only compose RadialSpinner on Discover cards when FeedContentState.d() (loading) is true.
        exactMethodOrNull(
            "${SC_ROOT}features/feed/ui/components/FeedDiscoverKt\$FeedDiscover\$lambda\$2\$\$inlined\$ConstraintLayout\$5;",
            name = "invoke",
        )?.let { method ->
            val insns = method.implementation?.instructions?.toList() ?: emptyList()
            val spinner = insns.indexOfFirst {
                val mr = it.methodRefOrNull()
                mr?.definingClass == RADIAL_SPINNER && mr.name == "b"
            }
            if (spinner >= 2 && spinner + 1 < insns.size) {
                val stateInit = (spinner - 1 downTo 0).firstOrNull { idx ->
                    val mr = insns[idx].methodRefOrNull()
                    mr?.name == "<init>" && mr.parameterTypes.map { it.toString() } == listOf(FEED_CONTENT_STATE)
                }
                if (stateInit != null) {
                    val stateReg = (insns[stateInit] as? FiveRegisterInstruction)?.registerD
                    val freeReg = (insns[spinner - 2] as? OneRegisterInstruction)?.registerA
                    val spinCall = insns[spinner] as? FiveRegisterInstruction
                    if (stateReg != null && freeReg != null && spinCall != null &&
                        stateReg <= 15 && freeReg <= 15 && spinCall.registerD <= 15 && spinCall.registerF <= 15
                    ) {
                        val modifierReg = spinCall.registerD
                        val composerReg = spinCall.registerF
                        val doneInsn = method.getInstruction(spinner + 1)
                        method.addInstructionsWithLabels(
                            spinner + 1,
                            """
                                goto :zaxor_spin_done
                                :zaxor_spin_hidden
                                const/4 v$freeReg, 0x0
                                invoke-static { v$modifierReg, v$composerReg, v$freeReg }, $SPACER_KT->Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V
                            """.trimIndent(),
                            ExternalLabel("zaxor_spin_done", doneInsn),
                        )
                        method.addInstructionsWithLabels(
                            spinner - 2,
                            """
                                invoke-virtual { v$stateReg }, $FEED_CONTENT_STATE->d()Z
                                move-result v$freeReg
                                if-eqz v$freeReg, :zaxor_spin_hidden
                            """.trimIndent(),
                            ExternalLabel("zaxor_spin_hidden", method.getInstruction(spinner + 2)),
                        )
                    }
                }
            }
        }

        // 2. Freeze the pulsing speaker fill animation in FeedOverlayKt.a so idle Discover stops requesting frames.
        exactMethodOrNull(
            "${SC_ROOT}features/feed/ui/components/FeedOverlayKt;",
            name = "a",
            returnType = "V",
        )?.let { method ->
            val insns = method.implementation?.instructions?.toList() ?: emptyList()
            val valueRead = insns.indexOfFirst {
                val mr = it.methodRefOrNull()
                mr?.definingClass == TRANSITION_VALUE && mr.name == "getValue"
            }
            val floatCall = if (valueRead >= 0) {
                (valueRead until insns.size).firstOrNull { insns[it].methodRefOrNull()?.name == "floatValue" }
            } else null
            val transition = insns.indexOfFirst {
                val mr = it.methodRefOrNull()
                mr?.definingClass == INFINITE_TRANSITION_KT && mr.name == "c"
            }
            val animCall = if (transition > 0) {
                (transition until insns.size).firstOrNull {
                    val mr = insns[it].methodRefOrNull()
                    mr?.definingClass == INFINITE_TRANSITION_KT && mr.name == "a"
                }
            } else null

            if (valueRead >= 0 && floatCall != null && floatCall + 1 < insns.size &&
                transition > 0 && animCall != null && animCall + 1 < insns.size &&
                animCall + 1 < valueRead
            ) {
                val fillReg = (insns[floatCall + 1] as? OneRegisterInstruction)?.registerA
                val animReg = (insns[animCall + 1] as? OneRegisterInstruction)?.registerA
                if (fillReg != null && animReg != null && animReg <= 15) {
                    val fillRead = floatCall + 1
                    method.removeInstructions(valueRead, fillRead - valueRead)
                    method.replaceInstruction(valueRead, "const v$fillReg, $FROZEN_FILL")

                    val labelIdx = transition - 1
                    val animSet = animCall + 1
                    method.removeInstructions(labelIdx, animSet - labelIdx)
                    method.replaceInstruction(labelIdx, "const/4 v$animReg, 0x0")
                }
            }
        }
    }
}
