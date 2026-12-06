// patches/src/main/kotlin/app/zaxor/patches/messenger/ads/HideBusinessPromptsPatch.kt
package app.zaxor.patches.messenger.ads

import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_ADS_AI
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookPluginGates
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied

private val BUSINESS_PROMPT_GATES = setOf(
    "com.facebook.messaging.nativepagereply.plugins.adscontextprovider.threadviewbanner.CTMAdsThreadViewBannerImplementation",
    "com.facebook.messaging.business.plugins.suggestedreply.SuggestedReplyKillSwitch",
    "com.facebook.messaging.business.plugins.suggestasyoutype.SAYTKillSwitch",
)

@Suppress("unused")
val hideBusinessPromptsPatch = bytecodePatch(
    name = "Hide business ad banners & prompts",
    description = "Hides click-to-message ad context banners, business suggested replies, and business typing suggestions. [Toggle in Settings: Restart]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_ADS_AI)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.HIDE_BUSINESS_PROMPTS)
        hookPluginGates(MessengerFeatureId.HIDE_BUSINESS_PROMPTS, BUSINESS_PROMPT_GATES, required = true)
    }
}
