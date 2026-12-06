// patches/src/main/kotlin/app/zaxor/patches/soundcloud/playback/SyncedLyricsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Synced LRCLIB lyrics viewer & real MediaMetadata capture
// Inspired by Allvoid/arsound LyricsPatch (GPL-3.0).

package app.zaxor.patches.soundcloud.playback

import app.morphe.patcher.patch.patch
import app.zaxor.patches.soundcloud.settings.soundCloudSettingsMenuPatch
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.CATEGORY_PLAYBACK
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.COMPATIBILITY_SOUNDCLOUD
import app.zaxor.patches.soundcloud.shared.SoundCloudFeatureId
import app.zaxor.patches.soundcloud.shared.ensureExoPlayerPlayHooked
import app.zaxor.patches.soundcloud.shared.ensureMediaMetadataHooked
import app.zaxor.patches.soundcloud.shared.ensureProgressChangedHooked
import app.zaxor.patches.soundcloud.shared.markSoundCloudFeatureApplied

@Suppress("unused")
val syncedLyricsPatch = patch(
    name = "Synced Lyrics (LRCLIB) & real track metadata",
    description = "Fetches synced LRC and plain lyrics from open LRCLIB with live line highlight, tap-to-seek, and real track titles for Listening Stats.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SOUNDCLOUD)
    category(CATEGORY_PLAYBACK)
    dependsOn(soundCloudSettingsMenuPatch)

    execute {
        markSoundCloudFeatureApplied(SoundCloudFeatureId.SYNCED_LYRICS)
        ensureExoPlayerPlayHooked()
        ensureProgressChangedHooked()
        ensureMediaMetadataHooked()
    }
}
