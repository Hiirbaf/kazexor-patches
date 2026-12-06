// patches/src/main/kotlin/app/zaxor/patches/messenger/declutter/HideSearchClutterPatch.kt
package app.zaxor.patches.messenger.declutter

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.ensureSearchSectionsHooked
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied

@Suppress("unused")
val hideSearchClutterPatch = bytecodePatch(
    name = "Hide Suggested, Recent Reels & Strangers in Search",
    description = "Removes null-state suggestions, recently viewed Reels, AI bots, and non-friends from Search results (588/589 flexible constructor discovery). [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_DECLUTTER)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.HIDE_SEARCH_CLUTTER)
        if (!ensureSearchSectionsHooked()) {
            throw PatchException("Messenger hideSearchClutter: Could not match Search Section or PYMK constructors")
        }
    }
}
