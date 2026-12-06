// patches/src/main/kotlin/app/zaxor/patches/messenger/ads/HidePromotionsPatch.kt
package app.zaxor.patches.messenger.ads

import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_ADS_AI
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookPluginGates
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied

private val PROMOTION_GATES = setOf(
    "com.facebook.messaging.quickpromotion.plugins.threadlist.QuickpromotionThreadlistKillSwitch",
    "com.facebook.messaging.quickpromotion.plugins.threadlistmsys.QuickpromotionThreadlistmsysKillSwitch",
    "com.facebook.messaging.quickpromotion.plugins.threadview.QuickpromotionThreadviewKillSwitch",
    "com.facebook.messaging.quickpromotion.plugins.threadviewmsys.QuickpromotionThreadviewmsysKillSwitch",
    "com.facebook.messaging.events.plugins.qp.EventsQpKillSwitch",
)

@Suppress("unused")
val hidePromotionsPatch = bytecodePatch(
    name = "Hide inbox & chat promotions",
    description = "Hides QuickPromotion banners in thread lists, inside conversations, and event promotion prompts. [Toggle in Settings: Restart]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_ADS_AI)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.HIDE_PROMOTIONS)
        hookPluginGates(MessengerFeatureId.HIDE_PROMOTIONS, PROMOTION_GATES, required = true)
    }
}
