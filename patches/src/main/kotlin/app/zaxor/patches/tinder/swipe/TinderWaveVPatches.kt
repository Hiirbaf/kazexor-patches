// patches/src/main/kotlin/app/zaxor/patches/tinder/swipe/TinderWaveVPatches.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / 5 Wave V Original Non-Root Innovations for Tinder X0R

package app.zaxor.patches.tinder.swipe

import app.morphe.patcher.patch.patch
import app.zaxor.patches.tinder.settings.tinderSettingsMenuPatch
import app.zaxor.patches.tinder.shared.TinderConstants.CATEGORY_PRIVACY
import app.zaxor.patches.tinder.shared.TinderConstants.CATEGORY_SWIPE
import app.zaxor.patches.tinder.shared.TinderConstants.CATEGORY_SYSTEM
import app.zaxor.patches.tinder.shared.TinderConstants.COMPATIBILITY_TINDER
import app.zaxor.patches.tinder.shared.TinderConstants.EXTENSION_FILE
import app.zaxor.patches.tinder.shared.TinderFeatureId
import app.zaxor.patches.tinder.shared.markTinderFeatureApplied

@Suppress("unused")
val tinderAccidentalSuperlikeGuardPatch = patch(
    name = "Confirm before accidental Super Like / swipe-up",
    description = "Guards against accidental Super Like taps and unintended upward swipe-up gestures by requiring quick confirmation while preserving normal Play Integrity and official entitlements.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_TINDER)
    category(CATEGORY_SWIPE)
    dependsOn(tinderSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    execute { markTinderFeatureApplied(TinderFeatureId.TINDER_ACCIDENTAL_SUPERLIKE_GUARD) }
}

@Suppress("unused")
val tinderSessionSwipeBudgetPatch = patch(
    name = "Conscious daily swipe session budget guard",
    description = "Tracks active session swipe pace locally and surfaces mindful 75% and 100% cooldown reminders with optional extension so browsing stays intentional.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_TINDER)
    category(CATEGORY_SWIPE)
    dependsOn(tinderSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    execute { markTinderFeatureApplied(TinderFeatureId.TINDER_SESSION_SWIPE_BUDGET) }
}

@Suppress("unused")
val tinderHighContrastBioTextPatch = patch(
    name = "High-contrast profile bio scrim (WCAG AA)",
    description = "Applies a reversible WCAG AA/AAA dark translucent scrim and high-contrast typography boost behind profile bios and prompts over bright photos.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_TINDER)
    category(CATEGORY_SYSTEM)
    dependsOn(tinderSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    execute { markTinderFeatureApplied(TinderFeatureId.TINDER_HIGH_CONTRAST_BIO_TEXT) }
}

@Suppress("unused")
val tinderPreUploadExifStripPatch = patch(
    name = "Pre-upload profile photo EXIF & GPS stripper",
    description = "Strips EXIF camera tags, GPS coordinates, XMP/IPTC metadata, and trailing motion payloads losslessly from JPEG profile photos before upload while preserving JFIF and ICC color profiles.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_TINDER)
    category(CATEGORY_PRIVACY)
    dependsOn(tinderSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    execute { markTinderFeatureApplied(TinderFeatureId.TINDER_PRE_UPLOAD_EXIF_STRIP) }
}

@Suppress("unused")
val tinderOfflineSafetyChecklistPatch = patch(
    name = "In-app date safety & meeting checklist notes",
    description = "Provides a private offline date safety checklist and meeting preparation notes vault inside Tinder X0R with zero cloud upload.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_TINDER)
    category(CATEGORY_PRIVACY)
    dependsOn(tinderSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    execute { markTinderFeatureApplied(TinderFeatureId.TINDER_OFFLINE_SAFETY_CHECKLIST) }
}
