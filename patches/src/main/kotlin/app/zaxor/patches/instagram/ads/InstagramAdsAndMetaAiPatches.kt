// patches/src/main/kotlin/app/zaxor/patches/instagram/ads/InstagramAdsAndMetaAiPatches.kt
// Kotlin / Morphe Patcher 2.7 / 10 Ads, Sponsorships & Meta AI removal patches for Instagram X0R

package app.zaxor.patches.instagram.ads

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_ADS_AI
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.NETWORK_FEED_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.USER_SESSION
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensureFeedItemJsonFilterHook
import app.zaxor.patches.instagram.shared.ensureQuickPromotionFilterHook
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.igDirectStrings
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igReturnFalseIf
import app.zaxor.patches.instagram.shared.igReturnNullIf
import app.zaxor.patches.instagram.shared.igStringRef
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private const val STRING_EQUALS = "Ljava/lang/String;->equals(Ljava/lang/Object;)Z"

private fun Method.findHatchEqualsMoveResult(): Int? {
    val code = implementation?.instructions?.toList() ?: return null
    val at = code.indices.firstOrNull { i ->
        if (i + 3 >= code.size) return@firstOrNull false
        val c = code[i]
        if ((c.opcode != Opcode.CONST_STRING && c.opcode != Opcode.CONST_STRING_JUMBO) || c.igStringRef() != "hatch") {
            return@firstOrNull false
        }
        val hatchReg = (c as OneRegisterInstruction).registerA
        val call = code[i + 1] as? FiveRegisterInstruction ?: return@firstOrNull false
        val res = code[i + 2] as? OneRegisterInstruction ?: return@firstOrNull false
        val test = code[i + 3] as? OneRegisterInstruction ?: return@firstOrNull false
        code[i + 1].opcode == Opcode.INVOKE_VIRTUAL &&
            code[i + 1].igMethodRef()?.toString() == STRING_EQUALS &&
            call.registerD == hatchReg && call.registerC != hatchReg &&
            code[i + 2].opcode == Opcode.MOVE_RESULT &&
            code[i + 3].opcode == Opcode.IF_EQZ &&
            test.registerA == res.registerA
    }
    return at?.plus(2)
}

// ── 31. Hide Feed & Inline Sponsored Ads ─────────────────────────────────────

@Suppress("unused")
val hideFeedAdsPatch = bytecodePatch(
    name = "Hide Feed and inline sponsored ads",
    description = "Drops sponsored Feed posts and ad pivots cleanly at the JSON-parse, Media codec, and Tigon network layers without blank gaps. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_FEED_ADS)
        ensureFeedItemJsonFilterHook()
        ensureTigonNetworkBlockedHook()
    }
}

// ── 32. Hide Reels, Stories & Explore Ads ("Is ad pod") ──────────────────────

@Suppress("unused")
val hideReelsStoriesAdsPatch = bytecodePatch(
    name = "Hide Reels, Stories, and Explore ads",
    description = "Stops Instagram's ad-pod injection engine across Reels, Stories, Explore, and contextual feeds. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_REELS_STORIES_ADS)
        ensureTigonNetworkBlockedHook()
        Fingerprint(
            returnType = "Z",
            strings = listOf("Is ad pod"),
        ).methodOrNull?.igReturnFalseIf(NETWORK_FEED_CLASS, "isAdPodBlocked")
    }
}

// ── 33. Hide Suggested Posts & Netego Units ──────────────────────────────────

@Suppress("unused")
val hideSuggestedPostsPatch = bytecodePatch(
    name = "Hide suggested posts and netego units",
    description = "Filters suggested accounts, recommended posts, netego shelves, and inline Threads cards out of Home. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_SUGGESTED_POSTS)
        ensureFeedItemJsonFilterHook()
    }
}

// ── 34. Hide Paid Partnership Posts ──────────────────────────────────────────

@Suppress("unused")
val hidePaidPartnershipsPatch = bytecodePatch(
    name = "Hide paid partnership posts",
    description = "Filters branded content and paid-partnership sponsored units from feeds at media parse time. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_PAID_PARTNERSHIPS)
        ensureFeedItemJsonFilterHook()
    }
}

// ── 35. Remove Meta AI & Muse Everywhere ─────────────────────────────────────

@Suppress("unused")
val hideMetaAiPatch = bytecodePatch(
    name = "Remove Meta AI and Muse everywhere",
    description = "Removes Meta AI and Muse feed units (Vibes/Hatch/MeMu), share-sheet targets, QuickPromotion cards, and 'About this reel' AI summaries. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_META_AI)
        ensureTigonNetworkBlockedHook()
        ensureFeedItemJsonFilterHook()
        ensureQuickPromotionFilterHook()

        // Remove "hatch" Meta AI share target from share sheet
        Fingerprint(
            custom = { m, _ ->
                m.findHatchEqualsMoveResult() != null && m.igDirectStrings().any { it.endsWith("whatsapp_status") }
            },
        ).methodOrNull?.apply {
            val moveIdx = findHatchEqualsMoveResult()!!
            val reg = (getInstruction(moveIdx) as OneRegisterInstruction).registerA
            addInstructions(
                moveIdx + 1,
                """
                    invoke-static/range { v$reg .. v$reg }, $NETWORK_FEED_CLASS->filterMetaAiShareTarget(Z)Z
                    move-result v$reg
                """.trimIndent(),
            )
        }
    }
}

// ── 36. Hide AI-Labeled Content ──────────────────────────────────────────────

@Suppress("unused")
val hideAiLabeledContentPatch = bytecodePatch(
    name = "Hide AI-labeled content",
    description = "Filters posts and Reels carrying AI-generated provenance labels at parse time. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_AI_LABELED_CONTENT)
        ensureFeedItemJsonFilterHook()
    }
}

// ── 37. Hide "Made with Edits" & Instagram Plus Promos ───────────────────────

@Suppress("unused")
val hideMadeWithEditsPatch = bytecodePatch(
    name = "Hide Edits badges and Plus promos",
    description = "Suppresses Made with Edits attribution promotions and Instagram Plus / Meta Verified upsells. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_MADE_WITH_EDITS)
        ensureQuickPromotionFilterHook()
    }
}

// ── 38. Skip Ad-Data & Tracking Consent Reminders ────────────────────────────

@Suppress("unused")
val hideAdDataRemindersPatch = bytecodePatch(
    name = "Skip ad-data consent reminders",
    description = "Suppresses recurring ad-preferences and tracking personalization nag prompts. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_AD_DATA_REMINDERS)
        ensureQuickPromotionFilterHook()
    }
}

// ── 39. Hide Shopping Tags & Promotional Banners ─────────────────────────────

@Suppress("unused")
val hideShoppingAndPromosPatch = bytecodePatch(
    name = "Hide shopping tags and promos",
    description = "Hides shopping recommendation units, product overlays, and promotional megaphones. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_SHOPPING_AND_PROMOS)
        ensureFeedItemJsonFilterHook()
        ensureQuickPromotionFilterHook()
        ensureTigonNetworkBlockedHook()
    }
}

// ── 40. Hide Turn-On-Notifications Prompts ───────────────────────────────────

@Suppress("unused")
val hideNotificationPromptsPatch = bytecodePatch(
    name = "Hide turn-on-notifications prompts",
    description = "Suppresses notification opt-in nag promotions structurally across locales without affecting real notifications. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_ADS_AI)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_NOTIFICATION_PROMPTS)
        ensureQuickPromotionFilterHook()
    }
}
