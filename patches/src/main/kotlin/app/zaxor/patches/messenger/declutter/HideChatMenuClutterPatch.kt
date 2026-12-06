// patches/src/main/kotlin/app/zaxor/patches/messenger/declutter/HideChatMenuClutterPatch.kt
package app.zaxor.patches.messenger.declutter

import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookPluginGates
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied

private val CHAT_CLUTTER_GATES = setOf(
    "com.facebook.messaging.customthreads.plugins.core.customize.threadsettingsactionbutton.ThreadSettingsCustomizeChatActionButton",
    "com.facebook.messaging.threadlist.threaditemmenu.plugins.core.markreadmenuitem.MarkReadMenuItemImplementation",
)

@Suppress("unused")
val hideChatMenuClutterPatch = bytecodePatch(
    name = "Hide Customize & Mark-as-read clutter",
    description = "Hides the Customize button on chat details screens and the Mark as read action in thread long-press menus. [Toggle in Settings: Restart]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_DECLUTTER)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.HIDE_CHAT_MENU_CLUTTER)
        hookPluginGates(MessengerFeatureId.HIDE_CHAT_MENU_CLUTTER, CHAT_CLUTTER_GATES, required = true)
    }
}
