// patches/src/main/kotlin/app/zaxor/patches/messenger/declutter/HideMomentsReelsPatch.kt
package app.zaxor.patches.messenger.declutter

import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookPluginGates
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied

private val MOMENTS_REELS_GATES = setOf(
    "com.facebook.messaging.navigation.plugins.momentsfolder.NavigationMomentsfolderKillSwitch",
    "com.facebook.messaging.reels.plugins.badge.ReelsBadgeKillSwitch",
)

@Suppress("unused")
val hideMomentsReelsPatch = bytecodePatch(
    name = "Hide Chat Moments & Reels badge",
    description = "Hides the Chat Moments navigation folder and distracting Reels badges. [Toggle in Settings: Restart]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_DECLUTTER)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.HIDE_MOMENTS_REELS)
        hookPluginGates(MessengerFeatureId.HIDE_MOMENTS_REELS, MOMENTS_REELS_GATES, required = true)
    }
}
