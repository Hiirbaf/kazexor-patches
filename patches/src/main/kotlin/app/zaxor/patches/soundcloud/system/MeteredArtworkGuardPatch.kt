// patches/src/main/kotlin/app/zaxor/patches/soundcloud/system/MeteredArtworkGuardPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Metered cellular artwork & waveform guard (Wave V)

package app.zaxor.patches.soundcloud.system

import app.morphe.patcher.patch.patch
import app.zaxor.patches.soundcloud.settings.soundCloudSettingsMenuPatch
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.CATEGORY_SYSTEM
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.COMPATIBILITY_SOUNDCLOUD
import app.zaxor.patches.soundcloud.shared.SoundCloudFeatureId
import app.zaxor.patches.soundcloud.shared.ensureSoundCloudLifecycleHooked
import app.zaxor.patches.soundcloud.shared.markSoundCloudFeatureApplied

@Suppress("unused")
val meteredArtworkGuardPatch = patch(
    name = "Metered cellular artwork & waveform guard",
    description = "Detects metered 4G/5G cellular connections and downscales cover artwork URLs and background waveform prefetching to conserve mobile data, restoring full HD on Wi-Fi or when OFF.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_SOUNDCLOUD)
    category(CATEGORY_SYSTEM)
    dependsOn(soundCloudSettingsMenuPatch)

    execute {
        markSoundCloudFeatureApplied(SoundCloudFeatureId.SC_METERED_ARTWORK_GUARD)
        ensureSoundCloudLifecycleHooked()
    }
}
