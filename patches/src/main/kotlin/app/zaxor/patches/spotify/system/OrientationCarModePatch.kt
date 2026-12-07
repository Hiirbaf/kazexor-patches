// patches/src/main/kotlin/app/zaxor/patches/spotify/system/OrientationCarModePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Unlocks rotation & orientation lock for phones, tablets & car units

package app.zaxor.patches.spotify.system

import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.zaxor.patches.spotify.settings.spotifySettingsMenuPatch
import app.zaxor.patches.spotify.shared.SpotifyConstants.CATEGORY_SYSTEM
import app.zaxor.patches.spotify.shared.SpotifyConstants.COMPATIBILITY_SPOTIFY
import app.zaxor.patches.spotify.shared.SpotifyConstants.EXTENSION_FILE
import app.zaxor.patches.spotify.shared.SpotifyFeatureId
import app.zaxor.patches.spotify.shared.markSpotifyFeatureApplied
import org.w3c.dom.Element

@Suppress("unused")
val orientationCarModePatch = patch(
    name = "Orientation lock & car landscape mode",
    description = "Unlocks full landscape rotation on phones and car head units, with live Auto / Portrait / Landscape / Full-Sensor mode selector in Spotify X0R.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_SPOTIFY)
    category(CATEGORY_SYSTEM)
    dependsOn(spotifySettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markSpotifyFeatureApplied(SpotifyFeatureId.ORIENTATION_CAR_MODE)
        document("AndroidManifest.xml").use { manifest ->
            val activities = manifest.getElementsByTagName("activity")
            for (i in 0 until activities.length) {
                val el = activities.item(i) as? Element ?: continue
                val name = el.getAttribute("android:name")
                if (name.endsWith("SpotifyMainActivity")) {
                    val orient = el.getAttribute("android:screenOrientation")
                    if (orient.contains("portrait", ignoreCase = true)) {
                        el.setAttribute("android:screenOrientation", "unspecified")
                    }
                }
            }
        }
    }
}
