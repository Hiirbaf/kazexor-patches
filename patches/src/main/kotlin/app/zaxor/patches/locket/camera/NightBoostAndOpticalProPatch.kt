// patches/src/main/kotlin/app/zaxor/patches/locket/camera/NightBoostAndOpticalProPatch.kt
// Kotlin / Morphe Patcher (JVM 11, Android API 26) / VisionCamera 5 Night Low-Light Boost, Smooth AF, Distortion Correction & Torch Dimmer

package app.zaxor.patches.locket.camera

import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.intOption
import app.morphe.patcher.patch.patch
import app.zaxor.patches.locket.network.spoofFirebaseCertPatch
import app.zaxor.patches.locket.settings.locketSettingsMenuPatch
import app.zaxor.patches.locket.shared.Constants.CATEGORY_CAMERA_MEDIA
import app.zaxor.patches.locket.shared.Constants.COMPATIBILITY_LOCKET
import app.zaxor.patches.locket.shared.PatchFeatureId
import app.zaxor.patches.locket.shared.PatchOptionId
import app.zaxor.patches.locket.shared.applyPatchDefaultInMainApplication
import app.zaxor.patches.locket.shared.markFeatureAppliedInMainApplication

/**
 * Unlocks VisionCamera 5's hidden optical hardware controls via `HybridCameraControllerSpec`:
 * Night Low-Light Boost, Smooth Continuous Auto-Focus, Optical Lens Distortion Correction,
 * Android 13+ Dimmable LED Torch (10–100%), and live AE/AF Exposure+Focus Lock via Camera Hardware Pro Studio.
 */
@Suppress("unused")
val nightBoostAndOpticalProPatch = patch(
    name = "Night Low-Light Boost & optical pro controls",
    description = "Unlocks VisionCamera 5 hardware Night Low-Light Boost, Smooth Auto-Focus, Lens Distortion Correction, adjustable LED Torch strength (10–100%), and live AE/AF Lock in Camera Hardware Pro Studio. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_LOCKET)
    category(CATEGORY_CAMERA_MEDIA)

    dependsOn(spoofFirebaseCertPatch, locketSettingsMenuPatch, cameraExposureAndFocusPatch)

    val enableLowLightBoost by booleanOption(
        key = "enableLowLightBoost",
        default = true,
        title = "Enable Night Low-Light Boost",
        description = "Activates hardware low-light camera boost in dim environments when supported by the sensor.",
        required = false,
    )

    val enableSmoothAutoFocus by booleanOption(
        key = "enableSmoothAutoFocus",
        default = true,
        title = "Enable smooth cinematic auto-focus",
        description = "Enables gradual continuous auto-focus transitions during preview and recording.",
        required = false,
    )

    val enableDistortionCorrection by booleanOption(
        key = "enableDistortionCorrection",
        default = true,
        title = "Enable optical distortion correction",
        description = "Applies hardware lens barrel-distortion correction on wide and ultra-wide sensors.",
        required = false,
    )

    val torchStrengthPct by intOption(
        key = "torchStrengthPct",
        default = 100,
        title = "Default LED torch strength (%)",
        description = "Default flashlight intensity (10–100%) on Android 13+ hardware supporting dimmable torch.",
        required = false,
    ) { value -> value != null && value in 10..100 }

    execute {
        markFeatureAppliedInMainApplication(PatchFeatureId.NIGHT_BOOST_OPTICAL_PRO)

        val resolvedTorch = (torchStrengthPct ?: 100).coerceIn(10, 100)
        applyPatchDefaultInMainApplication(
            PatchOptionId.OPTICAL_LOW_LIGHT_BOOST,
            (enableLowLightBoost ?: true).toString(),
        )
        applyPatchDefaultInMainApplication(
            PatchOptionId.OPTICAL_SMOOTH_AUTOFOCUS,
            (enableSmoothAutoFocus ?: true).toString(),
        )
        applyPatchDefaultInMainApplication(
            PatchOptionId.OPTICAL_DISTORTION_CORRECTION,
            (enableDistortionCorrection ?: true).toString(),
        )
        applyPatchDefaultInMainApplication(
            PatchOptionId.OPTICAL_TORCH_STRENGTH_PCT,
            resolvedTorch.toString(),
        )
    }
}
