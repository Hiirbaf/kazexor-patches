// patches/src/main/kotlin/app/zaxor/patches/spotify/ui/CustomFontStudioPatch.kt

package app.zaxor.patches.spotify.ui

import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.spotify.settings.spotifySettingsMenuPatch
import app.zaxor.patches.spotify.shared.SpotifyConstants.CATEGORY_INTERFACE
import app.zaxor.patches.spotify.shared.SpotifyConstants.COMPATIBILITY_SPOTIFY
import app.zaxor.patches.spotify.shared.SpotifyConstants.EXTENSION_FILE
import app.zaxor.patches.spotify.shared.SpotifyFeatureId
import app.zaxor.patches.spotify.shared.markSpotifyFeatureApplied

@Suppress("unused")
val customFontStudioPatch = bytecodePatch(
    name = "Custom app font & UI scale studio",
    description = "Switch between 6 built-in font styles or import a custom .ttf/.otf font via SAF (zero storage permissions), plus adjustable UI font scaling 85%–135% (opt-in).",
    default = false,
) {
    compatibleWith(COMPATIBILITY_SPOTIFY)
    category(CATEGORY_INTERFACE)
    dependsOn(spotifySettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markSpotifyFeatureApplied(SpotifyFeatureId.CUSTOM_FONT_STUDIO)
    }
}
