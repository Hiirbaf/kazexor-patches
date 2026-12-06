// patches/src/main/kotlin/app/zaxor/patches/instagram/stories/InstagramStoriesPatches.kt
// Kotlin / Morphe Patcher 2.7 / 7 Stories Controls patches for Instagram X0R

package app.zaxor.patches.instagram.stories

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_STORIES
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.MEDIA_CLASS
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensureStorySwipeUpHook
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied

// ── 57. Disable Story Swipe-Up Reply Gesture ─────────────────────────────────

@Suppress("unused")
val disableStorySwipeUpPatch = bytecodePatch(
    name = "Disable Story swipe-up reply",
    description = "Blocks the accidental swipe-up reply gesture on Stories while keeping the reply composer clickable. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_STORIES)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.DISABLE_STORY_SWIPE_UP)
        ensureStorySwipeUpHook()
    }
}

// ── 58. Inspect Hidden Story Mentions ────────────────────────────────────────

@Suppress("unused")
val storyMentionIndicatorPatch = bytecodePatch(
    name = "Inspect hidden Story mentions",
    description = "Inspects active Story bound items at ReelViewerFragment.onCurrentActiveItemBound to log hidden @mentions locally. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_STORIES)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.STORY_MENTION_INDICATOR)
        Fingerprint(
            strings = listOf("ReelViewerFragment.onCurrentActiveItemBound"),
            custom = { m, _ ->
                !com.android.tools.smali.dexlib2.AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.parameterTypes.firstOrNull()?.toString()?.startsWith("L") == true
            },
        ).methodOrNull?.apply {
            addInstructions(
                0,
                "invoke-static/range { p1 .. p1 }, $MEDIA_CLASS->onStoryBound(Ljava/lang/Object;)V",
            )
        }
    }
}

// ── 59. Hide Profile Story Highlights ────────────────────────────────────────

@Suppress("unused")
val disableHighlightsPatch = bytecodePatch(
    name = "Hide profile Story Highlights",
    description = "Suppresses Story Highlights trays on user profiles at the network layer. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_STORIES)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.DISABLE_HIGHLIGHTS)
        ensureTigonNetworkBlockedHook()
    }
}
