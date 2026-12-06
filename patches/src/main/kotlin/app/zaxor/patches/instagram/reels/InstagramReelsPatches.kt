// patches/src/main/kotlin/app/zaxor/patches/instagram/reels/InstagramReelsPatches.kt
// Kotlin / Morphe Patcher 2.7 / 8 Reels Controls & Conscious Gate patches for Instagram X0R

package app.zaxor.patches.instagram.reels

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.APPEARANCE_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_REELS
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensureFeedItemJsonFilterHook
import app.zaxor.patches.instagram.shared.ensureReelPagerHook
import app.zaxor.patches.instagram.shared.ensureTabListHook
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.igFieldRef
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igRegisterList
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction

// ── 53. Disable Reels Completely ─────────────────────────────────────────────

@Suppress("unused")
val disableReelsCompletelyPatch = bytecodePatch(
    name = "Disable Reels completely",
    description = "Blocks Reels discovery streams, removes Reels from the tab bar and Home feed, and locks Reels swiping. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.DISABLE_REELS_COMPLETELY)
        ensureTigonNetworkBlockedHook()
        ensureFeedItemJsonFilterHook()
        ensureTabListHook()
        ensureReelPagerHook()
    }
}

// ── 54. Stop Endless Reels Vertical Scrolling ────────────────────────────────

@Suppress("unused")
val disableEndlessReelsScrollPatch = bytecodePatch(
    name = "Stop endless Reels scrolling",
    description = "Disables vertical swiping to the next Reel so you can watch linked Reels without doomscrolling. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.DISABLE_ENDLESS_REELS_SCROLL)
        ensureReelPagerHook()
    }
}

// ── 55. Keep Screen On While Playing Video ───────────────────────────────────

@Suppress("unused")
val keepScreenOnVideoPatch = bytecodePatch(
    name = "Keep screen on while playing video",
    description = "Routes View.setKeepScreenOn(boolean) through a register-safe static bridge to keep displays awake during active video playback. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.KEEP_SCREEN_ON_VIDEO)

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = cls.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ins.igMethodRef()?.let { r ->
                            r.definingClass == "Landroid/view/View;" && r.name == "setKeepScreenOn" &&
                                r.parameterTypes.map(Any::toString) == listOf("Z")
                        } == true
                } == true
            }
            if (!hits) return@classDefForEach
            mutableClassDefBy(cls).methods.forEach { m ->
                val insns = m.implementation?.instructions?.toList() ?: return@forEach
                insns.forEachIndexed { idx, ins ->
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEachIndexed
                    val r = ins.igMethodRef() ?: return@forEachIndexed
                    if (r.definingClass == "Landroid/view/View;" && r.name == "setKeepScreenOn" &&
                        r.parameterTypes.map(Any::toString) == listOf("Z")
                    ) {
                        val isRange = ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE
                        val regList = ins.igRegisterList()
                        m.replaceInstruction(
                            idx,
                            "invoke-static${if (isRange) "/range" else ""} { $regList }, $APPEARANCE_CLASS->setKeepScreenOnBridge(Landroid/view/View;Z)V",
                        )
                    }
                }
            }
        }
    }
}

// ── 56. Conscious Scroll Gate & 24h Focus Lock ───────────────────────────────

@Suppress("unused")
val consciousScrollGatePatch = bytecodePatch(
    name = "Conscious Gate and Focus Lock",
    description = "Enforces a configurable daily scroll-time budget with a crisp gate overlay, 15-minute snooze, and optional 24-hour cooling-off Focus Lock. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.CONSCIOUS_SCROLL_GATE)
    }
}
