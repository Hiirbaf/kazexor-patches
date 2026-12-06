// patches/src/main/kotlin/app/zaxor/patches/instagram/appearance/InstagramAppearancePatches.kt
// Kotlin / Morphe Patcher 2.7 / 12 Appearance, Theme, Display & Navigation patches for Instagram X0R

package app.zaxor.patches.instagram.appearance

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.APPEARANCE_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.BASE_PRISM_COLORS
import app.zaxor.patches.instagram.shared.InstagramConstants.BASE_PRISM_COLORS_V2
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramConstants.NETWORK_FEED_CLASS
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensureTabListHook
import app.zaxor.patches.instagram.shared.igEnsureStyleOverlay
import app.zaxor.patches.instagram.shared.igFieldRef
import app.zaxor.patches.instagram.shared.igLocalCount
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igRegisterList
import app.zaxor.patches.instagram.shared.igReturnVoidIf
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction

private val BASE_PRISM_BLACK_LITERALS = setOf(
    0x00000000ff0c1014L,
    -0x00F3EFEC00000000L, // 0xFF0C101400000000L (R8-inlined Compose Color ULong)
)

private val amoledOverlayResourcePatch = resourcePatch {
    execute {
        document("res/values/styles.xml").use { doc ->
            doc.igEnsureStyleOverlay(
                "X0rAmoledOverlay",
                mapOf(
                    "igds_color_primary_background" to "@color/bds_black",
                    "status_bar_background" to "@color/bds_black",
                    "igds_color_elevated_background" to "@color/bds_black",
                    "igds_color_media_background" to "@color/bds_black",
                    "igds_color_clips_tab_bar_background" to "@color/bds_black",
                ),
            )
        }
    }
}

// ── 86. True AMOLED Pure Black Theme (Reversible View + Compose Prism) ───────

@Suppress("unused")
val amoledPureBlackPatch = bytecodePatch(
    name = "True AMOLED pure-black theme",
    description = "Applies a reversible #000000 pure-black overlay across both View styles (X0rAmoledOverlay) and Compose BasePrismColors/BasePrismColorsV2 without mutating stock colors. [Toggle in Settings: Restart]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch, amoledOverlayResourcePatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.AMOLED_PURE_BLACK)

        fun hookComposeBlack(descriptor: String, fieldName: String) {
            val cls = mutableClassDefByOrNull(descriptor) ?: return
            val clinit = cls.methods.singleOrNull { it.name == "<clinit>" && it.parameterTypes.isEmpty() } ?: return
            val code = clinit.instructions.toList()
            val sputIdx = code.indices.singleOrNull { i ->
                code[i].opcode == Opcode.SPUT_WIDE && code[i].igFieldRef()?.let { f ->
                    f.definingClass == descriptor && f.name == fieldName && f.type == "J"
                } == true
            } ?: return
            val reg = (code[sputIdx] as? OneRegisterInstruction)?.registerA ?: return
            val hasNearBlack = (0 until sputIdx).any { i ->
                code[i].opcode == Opcode.CONST_WIDE &&
                    (code[i] as? WideLiteralInstruction)?.wideLiteral in BASE_PRISM_BLACK_LITERALS &&
                    (code[i] as? OneRegisterInstruction)?.registerA == reg
            }
            if (hasNearBlack && reg < 15) {
                clinit.addInstructions(
                    sputIdx,
                    """
                        invoke-static { v$reg, v${reg + 1} }, $APPEARANCE_CLASS->composeBlack(J)J
                        move-result-wide v$reg
                    """.trimIndent(),
                )
            }
        }

        hookComposeBlack(BASE_PRISM_COLORS, "BLACK")
        hookComposeBlack(BASE_PRISM_COLORS_V2, "GRAY_1600")
    }
}

// ── 87. Custom Accent Color Studio ───────────────────────────────────────────

@Suppress("unused")
val accentColorStudioPatch = bytecodePatch(
    name = "Custom Accent Color Studio",
    description = "Customizes accent highlight colors across Instagram X0R controls with custom hex presets. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.ACCENT_COLOR_STUDIO)
    }
}

// ── 88. Liquid Glass Navigation Bar & TextureView Surface ────────────────────

@Suppress("unused")
val liquidGlassTabBarPatch = bytecodePatch(
    name = "Liquid Glass navigation bar",
    description = "Applies a floating Liquid Glass pill over the bottom tab bar and optionally switches videos to TextureView (via getEnforceTextureView) for smooth translucency. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.LIQUID_GLASS_TAB_BAR)

        // Hook getEnforceTextureView callers so TextureView refraction is runtime-toggleable
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = cls.methods.any { m ->
                m.implementation?.instructions?.any {
                    it.igMethodRef()?.name == "getEnforceTextureView"
                } == true
            }
            if (!hits) return@classDefForEach
            mutableClassDefBy(cls).methods.forEach { m ->
                val code = m.implementation?.instructions?.toList() ?: return@forEach
                for (i in code.indices.reversed()) {
                    if (code[i].igMethodRef()?.name == "getEnforceTextureView" &&
                        code.getOrNull(i + 1)?.opcode == Opcode.MOVE_RESULT
                    ) {
                        val reg = (code[i + 1] as OneRegisterInstruction).registerA
                        if (reg < 16) {
                            m.addInstructions(
                                i + 2,
                                """
                                    invoke-static { v$reg }, $APPEARANCE_CLASS->shouldForceTextureView(Z)Z
                                    move-result v$reg
                                """.trimIndent(),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── 89. Customize Bottom Navigation Tabs ─────────────────────────────────────

@Suppress("unused")
val customizeNavTabsPatch = bytecodePatch(
    name = "Customize bottom navigation tabs",
    description = "Hide or customize bottom navigation tabs (Reels, Create, Search) and choose your start tab structurally. [Toggle in Settings: Restart]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.CUSTOMIZE_NAV_TABS)
        ensureTabListHook()
    }
}

// ── 77. Force SDR Display (Fix Washed-Out OLED HDR Blacks) ───────────────────

@Suppress("unused")
val forceSdrDisplayPatch = bytecodePatch(
    name = "Force SDR display mode",
    description = "Reroutes every Window.setColorMode(int) call across the DEX to pin windows to SDR so OLED dark blacks stay deep instead of washing out under HDR. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.FORCE_SDR_DISPLAY)

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = cls.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ins.igMethodRef()?.let { r -> r.definingClass == "Landroid/view/Window;" && r.name == "setColorMode" } == true
                } == true
            }
            if (!hits) return@classDefForEach
            mutableClassDefBy(cls).methods.forEach { m ->
                val code = m.implementation?.instructions?.toList() ?: return@forEach
                code.forEachIndexed { idx, ins ->
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEachIndexed
                    val ref = ins.igMethodRef() ?: return@forEachIndexed
                    if (ref.definingClass == "Landroid/view/Window;" && ref.name == "setColorMode") {
                        val isRange = ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE
                        val regList = ins.igRegisterList()
                        m.replaceInstruction(
                            idx,
                            "invoke-static${if (isRange) "/range" else ""} { $regList }, $APPEARANCE_CLASS->setColorMode(Landroid/view/Window;I)V",
                        )
                    }
                }
            }
        }
    }
}

// ── 92. High Refresh Rate Display Lock (120Hz / 90Hz / 60Hz) ─────────────────

@Suppress("unused")
val screenRefreshRatePatch = bytecodePatch(
    name = "High refresh rate display lock",
    description = "Locks Instagram windows to the highest supported refresh rate (120Hz/90Hz/60Hz) for ultra-smooth scrolling. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.SCREEN_REFRESH_RATE)
    }
}

// ── 93. AMOLED Night Dimmer & Blue-Light Filter ──────────────────────────────

@Suppress("unused")
val amoledNightDimmerPatch = bytecodePatch(
    name = "AMOLED night dimmer and blue filter",
    description = "Adds a touch-transparent sub-1% night dimming overlay and optional warm amber filter for dark rooms. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.AMOLED_NIGHT_DIMMER)
    }
}

// ── 94. Custom Home Header Text ──────────────────────────────────────────────

@Suppress("unused")
val customHomeHeaderPatch = bytecodePatch(
    name = "Custom Home header text",
    description = "Lets you personalize the Home feed header wordmark text inside Instagram X0R. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.CUSTOM_HOME_HEADER)
    }
}

// ── 81. Suppress Noisy Refresh Error Toasts ("Couldn't refresh feed") ────────

@Suppress("unused")
val hideInstagramPopupsPatch = bytecodePatch(
    name = "Suppress noisy refresh error toasts",
    description = "Intercepts Instagram's Toast subclass show() to silence repeated network-block error pills cleanly (toggleable live; disabled by default inside X0R). [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_INSTAGRAM_POPUPS)
        classDefForEach { cls ->
            if (cls.superclass != "Landroid/widget/Toast;") return@classDefForEach
            val hasShow = cls.methods.any { it.name == "show" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null }
            if (!hasShow) return@classDefForEach
            mutableClassDefBy(cls).methods
                .firstOrNull { it.name == "show" && it.parameterTypes.isEmpty() && it.returnType == "V" }
                ?.let { m ->
                    if (m.igLocalCount() >= 1) {
                        m.igReturnVoidIf(NETWORK_FEED_CLASS, "shouldSuppressToast")
                    }
                }
        }
    }
}
