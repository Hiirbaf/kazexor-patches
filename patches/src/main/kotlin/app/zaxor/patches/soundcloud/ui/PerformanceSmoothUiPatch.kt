// patches/src/main/kotlin/app/zaxor/patches/soundcloud/ui/PerformanceSmoothUiPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / 120Hz Likes Scroll, Smooth Player Collapse, Zero-Jank Ring/Marquee/Spinner, Read More Polish & Top Fans
// Portions derived from Allvoid/arsound (GPL-3.0).

package app.zaxor.patches.soundcloud.ui

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.removeInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.soundcloud.settings.soundCloudSettingsMenuPatch
import app.zaxor.patches.soundcloud.shared.FiresOn
import app.zaxor.patches.soundcloud.shared.GuardExit
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.CATEGORY_INTERFACE
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.COMPATIBILITY_SOUNDCLOUD
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.SC_ROOT
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.SMOOTH_UI_CLASS
import app.zaxor.patches.soundcloud.shared.SoundCloudFeatureId
import app.zaxor.patches.soundcloud.shared.exactMethodOrNull
import app.zaxor.patches.soundcloud.shared.indexOfFirstOrThrow
import app.zaxor.patches.soundcloud.shared.indexOfLastOrThrow
import app.zaxor.patches.soundcloud.shared.insertGuard
import app.zaxor.patches.soundcloud.shared.markSoundCloudFeatureApplied
import app.zaxor.patches.soundcloud.shared.methodRefOrNull
import app.zaxor.patches.soundcloud.shared.stringConstants
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction

@Suppress("unused")
val performanceSmoothUiPatch = patch(
    name = "120Hz Smooth UI & Top Fans",
    description = "Fixes Likes screen scroll jank, smooths player collapse transitions, eliminates idle 120fps ring/marquee/spinner redraws, polishes Read More links, and restores Top Fans leaderboard visibility.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SOUNDCLOUD)
    category(CATEGORY_INTERFACE)
    dependsOn(soundCloudSettingsMenuPatch)

    execute {
        markSoundCloudFeatureApplied(SoundCloudFeatureId.PERFORMANCE_SMOOTH_UI)

        // 1. Likes list smooth scrolling (derivedStateOf wrapper)
        val fn0 = "Lkotlin/jvm/functions/Function0;"
        exactMethodOrNull(
            "${SC_ROOT}features/library/mytracks/compose/TrackLikesScreenKt;",
            name = "a",
            returnType = "V",
        )?.let { method ->
            runCatching {
                val listStateIdx = method.indexOfFirstOrThrow(what = "rememberLazyListState") {
                    it.opcode == Opcode.INVOKE_STATIC && it.methodRefOrNull()?.name == "rememberLazyListState"
                }
                val derivedIdx = method.indexOfFirstOrThrow(listStateIdx, "derivedStateOf") {
                    it.opcode == Opcode.INVOKE_STATIC && it.methodRefOrNull()?.let { ref ->
                        ref.definingClass == "Landroidx/compose/runtime/SnapshotStateKt;" &&
                            ref.returnType == "Landroidx/compose/runtime/State;" &&
                            ref.parameterTypes.map(CharSequence::toString) == listOf(fn0)
                    } == true
                }
                val calcReg = (method.getInstruction(derivedIdx) as FiveRegisterInstruction).registerC
                method.addInstructions(
                    derivedIdx,
                    """
                        invoke-static/range { v$calcReg .. v$calcReg }, $SMOOTH_UI_CLASS->atTopOnly($fn0)$fn0
                        move-result-object v$calcReg
                    """.trimIndent(),
                )
            }
        }

        // 2. Smooth player sheet collapse & artwork layer caching
        val artworkView = "${SC_ROOT}artwork/PlayerTrackArtworkView;"
        val shapeableIv = "Lcom/google/android/material/imageview/ShapeableImageView;"

        mutableClassDefByOrNull("${SC_ROOT}playback/ui/SlidingPlayerController\$1;")?.methods?.singleOrNull {
            it.name == "c" && it.returnType == "V" &&
                it.parameterTypes.map(CharSequence::toString) == listOf("I", "Landroid/view/View;") &&
                "onStateChanged: STATE_COLLAPSED" in it.stringConstants()
        }?.addInstructions(
            0,
            "invoke-static/range { p1 .. p2 }, $SMOOTH_UI_CLASS->onSheetState(ILjava/lang/Object;)V",
        )

        mutableClassDefByOrNull("${SC_ROOT}playback/ui/TrackPagePresenter;")?.methods?.singleOrNull {
            it.name == "l" && it.returnType == "V" &&
                it.parameterTypes.map(CharSequence::toString) == listOf("Landroid/view/View;", "F") &&
                it.implementation?.instructions?.any { insn ->
                    val ref = insn.methodRefOrNull()
                    ref?.definingClass == "${SC_ROOT}playback/ui/ArtworkView;" && ref.name == "<init>"
                } == true
        }?.insertGuard(
            call = "invoke-static/range { p1 .. p2 }, $SMOOTH_UI_CLASS->skipSlide(Landroid/view/View;F)Z",
            exit = GuardExit.ReturnVoid,
        )

        mutableClassDefByOrNull(artworkView)?.let { cls ->
            cls.methods.singleOrNull {
                it.name == "a" && it.returnType == "V" && it.parameterTypes.map(CharSequence::toString) == listOf("I") &&
                    it.implementation?.instructions?.any { insn ->
                        insn.methodRefOrNull()?.let { r -> r.definingClass == shapeableIv && r.name == "setShapeAppearanceModel" } == true
                    } == true
            }?.insertGuard(
                call = "invoke-static/range { p0 .. p1 }, $SMOOTH_UI_CLASS->roundArtwork(Landroid/view/View;I)Z",
                exit = GuardExit.ReturnVoid,
                fires = FiresOn.FALSE,
            )

            cls.methods.singleOrNull {
                it.name == "b" && it.returnType == "V" && it.parameterTypes.isEmpty() &&
                    it.implementation?.instructions?.any { insn ->
                        insn.methodRefOrNull()?.let { r -> r.definingClass == shapeableIv && r.name == "setShapeAppearanceModel" } == true
                    } == true
            }?.insertGuard(
                call = "invoke-static/range { p0 .. p0 }, $SMOOTH_UI_CLASS->squareArtwork(Landroid/view/View;)Z",
                exit = GuardExit.ReturnVoid,
                fires = FiresOn.FALSE,
            )

            cls.methods.singleOrNull {
                it.name == "setWrappedImageView" && it.returnType == "V" &&
                    it.parameterTypes.map(CharSequence::toString) == listOf(shapeableIv)
            }?.addInstructions(0, "invoke-static/range { p0 .. p0 }, $SMOOTH_UI_CLASS->artworkCreated(Landroid/view/View;)V")
        }

        // 3. Zero-jank progress ring (eliminate continuous 120fps tween redraws)
        fun MutableMethod.zeroFirstTweenDuration() {
            val tweenIdx = indexOfFirstOrThrow(what = "AnimationSpecKt.d") {
                it.opcode == Opcode.INVOKE_STATIC && it.methodRefOrNull()?.let { ref ->
                    ref.definingClass == "Landroidx/compose/animation/core/AnimationSpecKt;" && ref.name == "d"
                } == true
            }
            val durReg = (getInstruction(tweenIdx) as FiveRegisterInstruction).registerC
            val setIdx = (tweenIdx - 1 downTo 0).firstOrNull { i ->
                val insn = getInstruction(i)
                insn is OneRegisterInstruction && insn.registerA == durReg && insn is WideLiteralInstruction
            } ?: return
            replaceInstruction(setIdx, "const/4 v$durReg, 0x0")
        }

        mutableClassDefByOrNull("${SC_ROOT}ui/components/compose/buttons/PlayPauseProgressButtonKt;")?.methods?.singleOrNull {
            it.name == "a" && it.returnType == "V" && "PlayPauseProgressButtonAnimation" in it.stringConstants()
        }?.let { runCatching { it.zeroFirstTweenDuration() } }

        exactMethodOrNull("${SC_ROOT}features/feed/ui/components/FeedPlayProgressButtonKt;", "a", "V")
            ?.let { runCatching { it.zeroFirstTweenDuration() } }

        // 4. Stop idle Feed marquee redraws
        exactMethodOrNull("Landroidx/compose/foundation/BasicMarqueeKt;", name = "basicMarquee-1Mj1MLw")
            ?.addInstruction(0, "const/4 p1, 0x0")

        // 5. Stop idle Feed Discover mute fill animation & hidden spinner
        exactMethodOrNull(
            "${SC_ROOT}features/feed/ui/components/FeedDiscoverKt\$FeedDiscover\$lambda\$2\$\$inlined\$ConstraintLayout\$5;",
            name = "invoke",
        )?.let { method ->
            runCatching {
                val radialSpinner = "${SC_ROOT}ui/components/compose/progress/RadialSpinner;"
                val feedState = "${SC_ROOT}features/feed/ui/models/FeedContentState;"
                val spinnerIdx = method.indexOfFirstOrThrow(what = "RadialSpinner.b") {
                    it.methodRefOrNull()?.let { r -> r.definingClass == radialSpinner && r.name == "b" } == true
                }
                val stateInitIdx = method.indexOfLastOrThrow(spinnerIdx, "FeedContentState.<init>") {
                    it.methodRefOrNull()?.let { r -> r.name == "<init>" && r.parameterTypes.map(CharSequence::toString) == listOf(feedState) } == true
                }
                val stateReg = (method.getInstruction(stateInitIdx) as FiveRegisterInstruction).registerD
                val beforeIdx = spinnerIdx - 2
                val freeReg = (method.getInstruction(beforeIdx) as OneRegisterInstruction).registerA
                val spinnerCall = method.getInstruction(spinnerIdx) as FiveRegisterInstruction
                val modReg = spinnerCall.registerD
                val compReg = spinnerCall.registerF
                val doneInsn = method.getInstruction(spinnerIdx + 1)
                method.addInstructionsWithLabels(
                    spinnerIdx + 1,
                    """
                        goto :zaxor_spinner_done
                        :zaxor_spinner_hidden
                        const/4 v$freeReg, 0x0
                        invoke-static { v$modReg, v$compReg, v$freeReg }, Landroidx/compose/foundation/layout/SpacerKt;->Spacer(Landroidx/compose/ui/Modifier;Landroidx/compose/runtime/Composer;I)V
                    """.trimIndent(),
                    ExternalLabel("zaxor_spinner_done", doneInsn),
                )
                method.addInstructionsWithLabels(
                    beforeIdx,
                    """
                        invoke-virtual { v$stateReg }, $feedState->d()Z
                        move-result v$freeReg
                        if-eqz v$freeReg, :zaxor_spinner_hidden
                    """.trimIndent(),
                    ExternalLabel("zaxor_spinner_hidden", method.getInstruction(spinnerIdx + 2)),
                )
            }
        }

        exactMethodOrNull("${SC_ROOT}features/feed/ui/components/FeedOverlayKt;", "a", "V")?.let { method ->
            runCatching {
                val transVal = "Landroidx/compose/animation/core/InfiniteTransition\$TransitionAnimationState;"
                val infTrans = "Landroidx/compose/animation/core/InfiniteTransitionKt;"
                val valRead = method.indexOfFirstOrThrow(what = "TransitionAnimationState.getValue") {
                    it.methodRefOrNull()?.let { r -> r.definingClass == transVal && r.name == "getValue" } == true
                }
                val fillRead = method.indexOfFirstOrThrow(valRead, "floatValue") {
                    it.methodRefOrNull()?.name == "floatValue"
                } + 1
                val fillReg = (method.getInstruction(fillRead) as OneRegisterInstruction).registerA
                method.removeInstructions(valRead, fillRead - valRead)
                method.replaceInstruction(valRead, "const v$fillReg, 0x3f2147ae")

                val transIdx = method.indexOfFirstOrThrow(what = "InfiniteTransitionKt.c") {
                    it.methodRefOrNull()?.let { r -> r.definingClass == infTrans && r.name == "c" } == true
                }
                val animSet = method.indexOfFirstOrThrow(transIdx, "InfiniteTransitionKt.a") {
                    it.methodRefOrNull()?.let { r -> r.definingClass == infTrans && r.name == "a" } == true
                } + 1
                val animReg = (method.getInstruction(animSet) as OneRegisterInstruction).registerA
                val lblIdx = transIdx - 1
                method.removeInstructions(lblIdx, animSet - lblIdx)
                method.replaceInstruction(lblIdx, "const/4 v$animReg, 0x0")
            }
        }

        // 6. Polish Read More link pill (transparent container instead of grey ghost pill)
        exactMethodOrNull("${SC_ROOT}ui/components/compose/text/DescriptionWithLinkKt;", "a", "V")?.let { method ->
            runCatching {
                val buttonKt = "${SC_ROOT}ui/components/compose/buttons/ButtonKt;"
                val callIdx = method.indexOfFirstOrThrow(what = "ButtonKt.b") {
                    it.opcode == Opcode.INVOKE_STATIC_RANGE && it.methodRefOrNull()?.let { r ->
                        r.definingClass == buttonKt && r.name == "b"
                    } == true
                }
                val range = method.getInstruction(callIdx) as RegisterRangeInstruction
                val maskReg = range.startRegister + range.registerCount - 1
                val maskSet = (callIdx - 1 downTo 0).firstOrNull { i ->
                    val insn = method.getInstruction(i)
                    (insn.opcode == Opcode.CONST_16 || insn.opcode == Opcode.CONST) &&
                        (insn as OneRegisterInstruction).registerA == maskReg
                } ?: return@runCatching
                val defaults = (method.getInstruction(maskSet) as NarrowLiteralInstruction).narrowLiteral
                val bit = 1 shl 8
                if (defaults and bit != 0) {
                    method.replaceInstruction(maskSet, "const/16 v$maskReg, ${defaults and bit.inv()}")
                    method.addInstruction(callIdx, "const-wide/16 v${range.startRegister + 8}, 0x0")
                }
            }
        }

        // 7. Restore Top Fans leaderboard visibility
        val topFansType = "${SC_ROOT}properties/Features\$TopFans;"
        exactMethodOrNull(topFansType, name = "e", returnType = "Z")?.addInstructions(
            0,
            """
                const/4 v0, 0x0
                return v0
            """.trimIndent(),
        )
        exactMethodOrNull(topFansType, name = "a", returnType = "Ljava/lang/Object;")?.addInstructions(
            0,
            """
                sget-object v0, Ljava/lang/Boolean;->TRUE:Ljava/lang/Boolean;
                return-object v0
            """.trimIndent(),
        )
    }
}
