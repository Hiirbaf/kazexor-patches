/*
 * KazeXor Chess X0R — Original Board, Gameplay, Accessibility & Fair-Play Patches (GPL-3.0).
 */
package app.zaxor.patches.chess.x0r

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.chess.arrows.arrowsCorePatch
import app.zaxor.patches.chess.gamereview.gameReviewPatch
import app.zaxor.patches.chess.misc.settings.settingsPatch
import app.zaxor.patches.chess.shared.Constants
import app.zaxor.patches.chess.shared.markFeaturePatched
import app.zaxor.patches.chess.stockfish.stockfishPatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val X0R = "${Constants.EXTENSION_PACKAGE}/x0r"
private const val ZEN_MODE = "$X0R/ZenMode;"
private const val DOUBLE_BACK = "$X0R/DoubleBackExit;"
private const val AUDIO_HAPTICS = "$X0R/AudioHapticsControl;"

private const val PLAYER_STATUS_VIEW = "Lcom/chess/features/playerstatus/views/PlayerStatusView;"
private const val HAPTICS_PLAYER = "Lcom/chess/soundandhaptics/impl/haptics/HapticsPlayer;"
private const val SOUND_PLAYER_CLASS = "Lcom/chess/soundandhaptics/impl/sound/i;"
private const val SOUND_PLAYER_LOAD_LAMBDA = "Lcom/chess/soundandhaptics/impl/sound/SoundPoolSoundPlayer\$1\$2;"

@Suppress("unused")
val zenModePatch = patch(
    name = "Zen / Focus mode",
    description = "Hides opponent rating, trophies/leagues, and chat bubbles during matches so you focus purely on the board.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("zenModePatched")

        mutableClassDefByOrNull(PLAYER_STATUS_VIEW)?.let { cls ->
            cls.methods.firstOrNull { it.name == "setRatingRangeString" && it.parameterTypes.size == 1 }?.apply {
                addInstructions(
                    0,
                    """
                        invoke-static/range { p1 .. p1 }, $ZEN_MODE->filterRatingRange(Ljava/lang/String;)Ljava/lang/String;
                        move-result-object p1
                    """,
                )
            }
            // Hook player/chat/league update methods right before RETURN_VOID so Zen visibility re-applies cleanly
            val hookTargets = cls.methods.filter { m ->
                m.returnType == "V" && m.implementation != null && (
                    m.name == "onFinishInflate" ||
                        (m.parameterTypes.size == 2 && m.parameterTypes[0].toString() == "Lcom/chess/entities/UserInfo;") ||
                        (m.parameterTypes.size == 2 && m.parameterTypes[0].toString() == "Lcom/chess/chat/sharedviews/a;") ||
                        (m.parameterTypes.size == 1 && m.parameterTypes[0].toString() == "Lcom/chess/entities/LeagueInfo;")
                    )
            }
            hookTargets.forEach { method ->
                method.instructions.withIndex()
                    .filter { it.value.opcode == Opcode.RETURN_VOID }
                    .map { it.index }
                    .reversed()
                    .forEach { idx ->
                        method.addInstructions(
                            idx,
                            "invoke-static/range { p0 .. p0 }, $ZEN_MODE->applyToPlayerStatus(Landroid/view/View;)V",
                        )
                    }
            }
        }
    }
}

@Suppress("unused")
val doubleBackExitPatch = patch(
    name = "Double-back exit guard",
    description = "Requires pressing Back twice within 2 seconds on Home and live games to prevent accidental exits.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("doubleBackExitPatched")

        // Intercept Activity.onBackPressed() on Chess.com's HomeActivity (and fallback BaseActivity) if declared,
        // plus LiveGameV6Activity's OnBackPressedDispatcher lambda (`com.chess.features.gameplayv6.o.invoke`).
        listOf(
            "Lcom/chess/home/HomeActivity;",
            "Lcom/chess/features/gameplayv6/LiveGameV6Activity;",
        ).forEach { actType ->
            mutableClassDefByOrNull(actType)?.methods?.firstOrNull {
                it.name == "onBackPressed" && it.parameterTypes.isEmpty() && it.implementation != null
            }?.apply {
                addInstructionsWithLabels(
                    0,
                    """
                        invoke-static/range { p0 .. p0 }, $DOUBLE_BACK->shouldIntercept(Landroid/app/Activity;)Z
                        move-result v0
                        if-eqz v0, :proceed_back
                        return-void
                    """,
                    ExternalLabel("proceed_back", getInstruction(0)),
                )
            }
        }

        // Hook androidx.activity.OnBackPressedDispatcher.onBackPressed() globally for guarded screens
        val dispatcher = classDefByOrNull("Landroidx/activity/OnBackPressedDispatcher;")
        if (dispatcher != null) {
            mutableClassDefBy(dispatcher.type).methods.firstOrNull {
                it.name == "onBackPressed" && it.parameterTypes.isEmpty() && it.implementation != null
            }?.apply {
                addInstructionsWithLabels(
                    0,
                    """
                        invoke-static { }, ${Constants.UTILS}->resumedActivity()Landroid/app/Activity;
                        move-result-object v0
                        invoke-static { v0 }, $DOUBLE_BACK->shouldInterceptGuarded(Landroid/app/Activity;)Z
                        move-result v0
                        if-eqz v0, :proceed_dispatch
                        return-void
                    """,
                    ExternalLabel("proceed_dispatch", getInstruction(0)),
                )
            }
        }
    }
}

@Suppress("unused")
val audioControlPatch = patch(
    name = "Audio volume & quiet study mode",
    description = "Independent software volume control (0%–100%) for chess move sounds without changing system or music volume.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("audioControlPatched")

        // Rewrite every SoundPool.play(soundID, leftVol, rightVol, priority, loop, rate) call in SoundPoolSoundPlayer
        listOf(SOUND_PLAYER_CLASS, SOUND_PLAYER_LOAD_LAMBDA).forEach { clsName ->
            val cls = mutableClassDefByOrNull(clsName) ?: return@forEach
            cls.methods.forEach { method ->
                val impl = method.implementation ?: return@forEach
                val insns = impl.instructions.toList()
                val hits = mutableListOf<Pair<Int, Int>>() // (index, startRegister)
                insns.forEachIndexed { idx, insn ->
                    if (insn.opcode == Opcode.INVOKE_VIRTUAL_RANGE) {
                        val ref = (insn as? ReferenceInstruction)?.reference as? MethodReference
                        if (ref?.definingClass == "Landroid/media/SoundPool;" && ref.name == "play") {
                            val start = (insn as RegisterRangeInstruction).startRegister
                            hits += idx to start
                        }
                    }
                }
                // In invoke-virtual/range { vN .. vN+6 }, vN=SoundPool, vN+1=soundId, vN+2=leftVol, vN+3=rightVol
                hits.reversed().forEach { (idx, start) ->
                    val leftReg = "v${start + 2}"
                    val rightReg = "v${start + 3}"
                    method.addInstructions(
                        idx,
                        """
                            invoke-static/range { $leftReg .. $leftReg }, $AUDIO_HAPTICS->scaleVolume(F)F
                            move-result $leftReg
                            invoke-static/range { $rightReg .. $rightReg }, $AUDIO_HAPTICS->scaleVolume(F)F
                            move-result $rightReg
                        """,
                    )
                }
            }
        }
    }
}

@Suppress("unused")
val hapticControlPatch = patch(
    name = "Disable move haptics",
    description = "Independently disables move, capture, and check vibrations inside Chess.com without affecting system haptics.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("hapticControlPatched")

        mutableClassDefByOrNull(HAPTICS_PLAYER)?.methods?.firstOrNull {
            it.returnType == "V" && it.parameterTypes.size == 1 &&
                it.parameterTypes[0].toString().startsWith("Lcom/chess/soundandhaptics/api/haptics/")
        }?.apply {
            addInstructionsWithLabels(
                0,
                """
                    invoke-static { }, $AUDIO_HAPTICS->isHapticsDisabled()Z
                    move-result v0
                    if-eqz v0, :proceed_haptics
                    return-void
                """,
                ExternalLabel("proceed_haptics", getInstruction(0)),
            )
        }
    }
}

@Suppress("unused")
val sessionStatsPatch = patch(
    name = "Local session stats & Tilt Guard",
    description = "100% offline local tracker for play time, game/puzzle/review counts, and configurable Tilt-Guard break reminders.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("sessionStatsPatched")
    }
}

@Suppress("unused")
val speakMovesTtsPatch = patch(
    name = "Speak coordinates & move notation (TTS)",
    description = "Speaks tapped squares and played moves aloud in English or Vietnamese via Android TextToSpeech.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch, arrowsCorePatch)

    execute {
        markFeaturePatched("speakMovesPatched")
    }
}

@Suppress("unused")
val pgnExportPatch = patch(
    name = "Post-game FEN & Lichess export",
    description = "One-tap FEN copy and Open-in-Lichess-Analysis pill on finished/archived/analysis screens only (never active in live games).",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch, stockfishPatch)

    execute {
        markFeaturePatched("pgnExportPatched")
    }
}

@Suppress("unused")
val cloudEvalPatch = patch(
    name = "Lichess Cloud Eval & Syzygy Tablebase",
    description = "Enables fast Lichess Cloud Eval (depth 30+) and 7-piece Syzygy endgame tablebase lookup for post-game reviews.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch, gameReviewPatch)

    execute {
        markFeaturePatched("cloudEvalPatched")
    }
}
