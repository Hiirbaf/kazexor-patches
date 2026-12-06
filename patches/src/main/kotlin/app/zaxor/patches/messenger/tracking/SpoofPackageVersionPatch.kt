// patches/src/main/kotlin/app/zaxor/patches/messenger/tracking/SpoofPackageVersionPatch.kt
package app.zaxor.patches.messenger.tracking

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_TRACKING
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import org.w3c.dom.Element

@Suppress("unused")
val spoofPackageVersionPatch = patch(
    name = "Spoof package version",
    description = "Raises android:versionCode in AndroidManifest.xml (default 2147483647) to prevent Google Play from auto-updating over your patched Messenger.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_TRACKING)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    val versionCode by stringOption(
        key = "versionCode",
        default = "2147483647",
        title = "Spoofed versionCode",
        description = "Positive integer versionCode written into AndroidManifest.xml.",
        required = true,
    ) { it?.toIntOrNull()?.let { v -> v > 0 } == true }

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.SPOOF_PACKAGE_VERSION)
        val code = versionCode?.trim()?.toIntOrNull()
            ?: throw PatchException("Messenger spoofPackageVersion: Invalid versionCode")
        document("AndroidManifest.xml").use { doc ->
            val manifest = doc.documentElement as? Element
                ?: throw PatchException("Messenger spoofPackageVersion: Missing <manifest> root")
            manifest.setAttribute("android:versionCode", code.toString())
        }
    }
}
