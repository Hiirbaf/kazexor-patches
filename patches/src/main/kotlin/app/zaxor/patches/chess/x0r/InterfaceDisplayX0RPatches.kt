/*
 * KazeXor Chess X0R — Original Interface, Display, Theme & Accessibility Patches (GPL-3.0).
 */
package app.zaxor.patches.chess.x0r

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chess.misc.settings.settingsPatch
import app.zaxor.patches.chess.shared.Constants
import app.zaxor.patches.chess.shared.markFeaturePatched
import app.zaxor.patches.chess.theme.amoledPatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private const val LOCAL_TITLE = "${Constants.EXTENSION_PACKAGE}/x0r/LocalCustomTitle;"

private object UserDataGetChessTitleFp : Fingerprint(
    definingClass = "Lcom/chess/net/model/UserData;",
    name = "getChess_title",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

private object LiveUserInfoGetChessTitleFp : Fingerprint(
    definingClass = "Lcom/chess/entities/LiveUserInfo;",
    name = "getChessTitle",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

private object DailyUserInfoGetChessTitleFp : Fingerprint(
    definingClass = "Lcom/chess/entities/DailyUserInfo;",
    name = "getChessTitle",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

@Suppress("unused")
val curatedPalettesPatch = patch(
    name = "Curated dark theme palettes",
    description = "Extends AMOLED black with 6 hand-tuned dark palettes: Pitch Black, Catppuccin Mocha, Nord, Dracula, Tokyo Night & Forest.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch, amoledPatch)

    execute {
        markFeaturePatched("curatedPalettesPatched")
    }
}

@Suppress("unused")
val highRefreshRatePatch = patch(
    name = "120Hz high refresh rate",
    description = "Unlocks highest hardware display refresh rate (90Hz / 120Hz / 144Hz) for ultra-smooth piece dragging and board animations.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("highRefreshRatePatched")
    }
}

@Suppress("unused")
val nightDimmerPatch = patch(
    name = "Night dimmer & blue-light filter",
    description = "Non-interactive OLED sub-1% night dimmer and warm amber blue-light filter with optional dusk-to-dawn schedule.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("nightDimmerPatched")
    }
}

@Suppress("unused")
val displayControlsPatch = patch(
    name = "Orientation lock & immersive fullscreen",
    description = "Adds Portrait/Landscape orientation locking and Immersive fullscreen mode toggle in Chess X0R settings.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("displayControlsPatched")
    }
}

@Suppress("unused")
val typographyPatch = patch(
    name = "Custom UI font scale & high-contrast coordinates",
    description = "Independent UI typography scaling (85%–135%) and high-contrast board coordinate labels for improved accessibility.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("typographyPatched")
    }
}

@Suppress("unused")
val localCustomTitlePatch = patch(
    name = "Local cosmetic title flair",
    description = "100% offline local-only cosmetic title badge (GM, IM, FM, X0R...) next to your own username. Zero external server calls.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("localCustomTitlePatched")

        listOf(UserDataGetChessTitleFp, LiveUserInfoGetChessTitleFp, DailyUserInfoGetChessTitleFp).forEach { fp ->
            val method = fp.methodOrNull ?: return@forEach
            val impl = method.implementation ?: return@forEach
            val retIdx = impl.instructions.indexOfLast { it.opcode == Opcode.RETURN_OBJECT }
            if (retIdx >= 0) {
                val reg = method.getInstruction<OneRegisterInstruction>(retIdx).registerA
                method.addInstructions(
                    retIdx,
                    """
                        invoke-static { p0, v$reg }, $LOCAL_TITLE->overrideTitle(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/String;
                        move-result-object v$reg
                    """,
                )
            }
        }
    }
}

@Suppress("unused")
val quickMenuGesturePatch = patch(
    name = "Top-bar long-press Quick Menu",
    description = "Long-press the top bar anywhere in Chess.com for instant Zen Mode, Blindfold, Coordinates, Dimmer & Audio toggles.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("quickMenuPatched")
    }
}

@Suppress("unused")
val cacheManagerPatch = patch(
    name = "Storage & cache manager",
    description = "Adds an in-app storage breakdown and safe one-tap cleaner for caches, Lichess puzzles DB, saved reviews, and logs.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(settingsPatch)

    execute {
        markFeaturePatched("cacheManagerPatched")
    }
}
