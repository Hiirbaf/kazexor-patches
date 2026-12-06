// patches/src/main/kotlin/app/zaxor/patches/messenger/conversations/ShowPinnedMessagesPatch.kt
package app.zaxor.patches.messenger.conversations

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefByOrNull
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_CONVERSATIONS
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.ensureMsysChatViewCreatedHooked
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied

private const val PINNED_SHEET = "Lcom/facebook/messaging/pinnedmessages/bottomsheet/MsysPinnedMessagesListBottomSheet;"

@Suppress("unused")
val showPinnedMessagesPatch = bytecodePatch(
    name = "Show pinned messages bar",
    description = "Shows a clickable pinned-messages banner directly below the top bar inside MSYS and E2EE conversations so you can jump straight to pinned messages. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_CONVERSATIONS)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.SHOW_PINNED_MESSAGES)
        if (!ensureMsysChatViewCreatedHooked()) {
            throw PatchException("Messenger showPinnedMessages: Could not hook MsysThreadViewFragment.onViewCreated")
        }
        if (classDefByOrNull(PINNED_SHEET) == null) {
            throw PatchException("Messenger showPinnedMessages: Missing $PINNED_SHEET anchor")
        }
    }
}
