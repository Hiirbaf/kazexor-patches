// patches/src/main/kotlin/app/zaxor/patches/chatgpt/declutter/HideUpgradePromptsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Hide ChatGPT Plus/Go upgrade sheets, banners & Settings upsell
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.declutter

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_DECLUTTER
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.composableFingerprint
import app.zaxor.patches.chatgpt.shared.ensureMinimumLocals
import app.zaxor.patches.chatgpt.shared.hideComposables
import app.zaxor.patches.chatgpt.shared.hideComposablesByTagsSoft
import app.zaxor.patches.chatgpt.shared.hideValdiComponents
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.stringConstants
import com.android.tools.smali.dexlib2.iface.Method

@Suppress("unused")
val hideUpgradePromptsPatch = patch(
    name = "Hide upgrade prompts",
    description = "Hides Try Plus/Go trial sheets, upgrade banners, referral invite sheets, and the Upgrade row in Settings. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_DECLUTTER)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.HIDE_UPGRADE_PROMPTS)

        hideValdiComponents(
            ChatGptFeatureId.HIDE_UPGRADE_PROMPTS,
            "PromoTrialIntroSheet",
            "NoPaymentTrialBottomSheetContent",
            "NoPaymentTrialExpiryBottomSheet",
            "UpsellProgressButton",
            "ReferralInviteBottomSheetHost",
        )

        hideComposables(
            ChatGptFeatureId.HIDE_UPGRADE_PROMPTS,
            composableFingerprint("SettingsUpgradeBanner", 5..9),
            composableFingerprint("LibraryUpgradeBanner", 5..10),
            composableFingerprint("ImageGenInlineUpsellFooter", 5..10),
            composableFingerprint("CollegePlanPromotion", 9..14),
            composableFingerprint("DotsUpgradeDialog", 6..12),
        )

        hideComposablesByTagsSoft(
            ChatGptFeatureId.HIDE_UPGRADE_PROMPTS,
            setOf(
                "DotsTabUpsellContent",
                "DotsPausedDotUpgradeButton",
                "CalpicoUpgradeToProCard",
                "DefaultUpsellSection",
            ),
        )

        // Hide the "Upgrade to ChatGPT Plus" Settings row resolved by shape ("subscription_upsell" + getKey).
        val rowTypes = mutableSetOf<String>()
        classDefForEach { def ->
            if (def.methods.any { "subscription_upsell" in it.stringConstants() } &&
                def.methods.any { it.name == "getKey" }
            ) {
                rowTypes += def.type
            }
        }
        val rowType = rowTypes.singleOrNull()
            ?: throw PatchException("ChatGPT: subscription_upsell row type not uniquely found (${rowTypes.size}).")

        val builders = mutableListOf<Pair<String, Method>>()
        classDefForEach { def ->
            def.methods.forEach { m ->
                if (m.returnType == rowType && m.parameterTypes.isEmpty()) {
                    builders += def.type to m
                }
            }
        }
        val upgradeBuilders = builders.map { (owner, m) ->
            mutableClassDefBy(owner).methods.first {
                it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
            }
        }
        if (upgradeBuilders.size != 1) {
            throw PatchException("ChatGPT: subscription_upsell builder not uniquely found (${upgradeBuilders.size}).")
        }
        val builder = upgradeBuilders.single()
        if (!ensureMinimumLocals(builder, 1)) {
            throw PatchException("ChatGPT: subscription_upsell builder lacks a spare local register.")
        }
        builder.addInstructionsWithLabels(
            0,
            """
                const-string v0, "${ChatGptFeatureId.HIDE_UPGRADE_PROMPTS}"
                invoke-static {v0}, $RUNTIME_CLASS->shouldHide(Ljava/lang/String;)Z
                move-result v0
                if-eqz v0, :zaxor_upsell_keep
                const/4 v0, 0x0
                return-object v0
            """.trimIndent(),
            ExternalLabel("zaxor_upsell_keep", builder.getInstruction(0)),
        )
    }
}
