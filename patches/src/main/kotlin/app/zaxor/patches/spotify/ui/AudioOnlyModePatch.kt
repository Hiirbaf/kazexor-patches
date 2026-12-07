// patches/src/main/kotlin/app/zaxor/patches/spotify/ui/AudioOnlyModePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Live-toggleable Audio-Only Mode (disables Canvas & video codecs)
// Derived from menipdf-svg/Spotify-patch (GPL-3.0), split into an independent opt-in live switch.

package app.zaxor.patches.spotify.ui

import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.spotify.settings.spotifySettingsMenuPatch
import app.zaxor.patches.spotify.shared.SpotifyConstants.CATEGORY_INTERFACE
import app.zaxor.patches.spotify.shared.SpotifyConstants.COMPATIBILITY_SPOTIFY
import app.zaxor.patches.spotify.shared.SpotifyConstants.EXTENSION_FILE
import app.zaxor.patches.spotify.shared.SpotifyFeatureId
import app.zaxor.patches.spotify.shared.ensureMediaFilterHooked
import app.zaxor.patches.spotify.shared.markSpotifyFeatureApplied

@Suppress("unused")
val audioOnlyModePatch = bytecodePatch(
    name = "Audio-only mode (Disable Canvas & video)",
    description = "Disables video decoder usage for Canvas loops, music video clips, and video podcasts to save battery and mobile data while keeping audio untouched (live toggleable).",
    default = false,
) {
    compatibleWith(COMPATIBILITY_SPOTIFY)
    category(CATEGORY_INTERFACE)
    dependsOn(spotifySettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markSpotifyFeatureApplied(SpotifyFeatureId.AUDIO_ONLY_MODE)
        ensureMediaFilterHooked()
    }
}
