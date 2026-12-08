// patches/src/main/kotlin/app/zaxor/patches/instagram/wavev/InstagramWaveVReclamationPatches.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / 16 Wave V Upstream Reclamation & Ergonomics patches for Instagram X0R
// Zero hardcoded obfuscated class names, zero hardcoded resource hex IDs, zero unguarded return-void param hooks.

package app.zaxor.patches.instagram.wavev

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.resource.ResourceType
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_DM
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_FEED
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_REELS
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_STORIES
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramConstants.MEDIA_OPTION
import app.zaxor.patches.instagram.shared.InstagramConstants.WAVE_V_HELPERS_CLASS
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensureInboxSectionsFilterHooked
import app.zaxor.patches.instagram.shared.ensureInstagramLifecycleHooked
import app.zaxor.patches.instagram.shared.ensureMediaBridges
import app.zaxor.patches.instagram.shared.ensurePandoBooleanHook
import app.zaxor.patches.instagram.shared.ensureParsedFeedItemFilterHook
import app.zaxor.patches.instagram.shared.ensureReelPagerHook
import app.zaxor.patches.instagram.shared.ensureReelsFollowButtonFlagHook
import app.zaxor.patches.instagram.shared.ensureReelsPageFilterHook
import app.zaxor.patches.instagram.shared.ensureStoryItemMediaBridge
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.ensureTouchDispatchHook
import app.zaxor.patches.instagram.shared.ensureUserBridges
import app.zaxor.patches.instagram.shared.ensureWaveODirectThreadHooks
import app.zaxor.patches.instagram.shared.ensureWaveOPlayerHooks
import app.zaxor.patches.instagram.shared.ensureWaveVExploreUriHook
import app.zaxor.patches.instagram.shared.ensureWaveVPlayInternalHook
import app.zaxor.patches.instagram.shared.ensureWaveVTouchHook
import app.zaxor.patches.instagram.shared.igFieldRef
import app.zaxor.patches.instagram.shared.igFindPlayInternal
import app.zaxor.patches.instagram.shared.igHookReturnedObject
import app.zaxor.patches.instagram.shared.igJumpTargets
import app.zaxor.patches.instagram.shared.igLoadsLiteral
import app.zaxor.patches.instagram.shared.igLoadsString
import app.zaxor.patches.instagram.shared.igLocalCount
import app.zaxor.patches.instagram.shared.igMakeClassPublic
import app.zaxor.patches.instagram.shared.igMakeMethodPublic
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igParamPReg
import app.zaxor.patches.instagram.shared.igResourceIdOrNull
import app.zaxor.patches.instagram.shared.igRewriteStaticStub
import app.zaxor.patches.instagram.shared.igRunState
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import app.zaxor.patches.shared.insertSafeReturnVoidHook
import app.zaxor.patches.shared.isParamRegisterClobbered
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val IG_FRAGMENT_ACTIVITY = "Lcom/instagram/base/activity/IgFragmentActivity;"
private const val ROUNDED_MEDIA_LAYOUT = "Lcom/instagram/ui/widget/roundedcornerlayout/RoundedCornerMediaFrameLayout;"
private const val IG_IMAGE_VIEW = "Lcom/instagram/common/ui/widget/imageview/IgImageView;"

// ── 1. Ambient Light Backdrop (HushGram) ─────────────────────────────────────

@Suppress("unused")
val ambientLightBackdropPatch = bytecodePatch(
    name = "Ambient light backdrop",
    description = "Adds a lightweight static sampled-color ambient glow behind media viewers without per-frame bitmap allocations or leaks. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureWaveOPlayerHooks()

        // Hook RoundedCornerMediaFrameLayout.onAttachedToWindow() at entry index 0 to attach/restore ambient glow.
        mutableClassDefByOrNull(ROUNDED_MEDIA_LAYOUT)?.methods?.firstOrNull {
            it.name == "onAttachedToWindow" && it.returnType == "V" &&
                it.parameterTypes.isEmpty() && it.implementation != null && 0 !in it.igJumpTargets()
        }?.addInstructions(
            0,
            "invoke-static/range { p0 .. p0 }, $WAVE_V_HELPERS_CLASS->applyAmbientBackdropToView(Landroid/view/View;)V",
        )

        // Hook IgImageView.setImageBitmap(Bitmap) at entry index 0 to statically sample a 4x4 pixel grid (no copy).
        mutableClassDefByOrNull(IG_IMAGE_VIEW)?.methods?.firstOrNull {
            it.name == "setImageBitmap" && it.returnType == "V" &&
                it.parameterTypes.map(Any::toString) == listOf("Landroid/graphics/Bitmap;") &&
                it.implementation != null && 0 !in it.igJumpTargets()
        }?.addInstructions(
            0,
            "invoke-static/range { p0 .. p1 }, $WAVE_V_HELPERS_CLASS->sampleBitmapForAmbientBackdrop(Landroid/view/View;Landroid/graphics/Bitmap;)V",
        )

        markInstagramFeatureApplied(InstagramFeatureId.AMBIENT_LIGHT_BACKDROP)
    }
}

// ── 2. Blur Letterbox Bars Around Reels (HushGram) ───────────────────────────

@Suppress("unused")
val blurReelsLetterboxBarsPatch = bytecodePatch(
    name = "Blur letterbox bars around Reels",
    description = "Fills black letterbox bars around Reels using reflective API 31+ RenderEffect blur or a smooth gradient backdrop on API 26-30. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureWaveOPlayerHooks()
        ensureReelPagerHook()

        // Hook IgFragmentActivity.onWindowFocusChanged(Z)V at entry index 0 so Reels letterbox backdrop syncs live.
        mutableClassDefByOrNull(IG_FRAGMENT_ACTIVITY)?.methods?.firstOrNull {
            it.name == "onWindowFocusChanged" && it.returnType == "V" &&
                it.parameterTypes.map(Any::toString) == listOf("Z") &&
                it.implementation != null && 0 !in it.igJumpTargets()
        }?.addInstructions(
            0,
            "invoke-static/range { p0 .. p0 }, $WAVE_V_HELPERS_CLASS->applyReelsLetterboxBlur(Landroid/app/Activity;)V",
        )

        markInstagramFeatureApplied(InstagramFeatureId.BLUR_REELS_LETTERBOX_BARS)
    }
}

// ── 3. Hide Followers and Following Counts on Profiles (HushGram) ────────────

@Suppress("unused")
val hideProfileFollowerCountsPatch = bytecodePatch(
    name = "Hide Followers and Following counts on profiles",
    description = "Hides Followers and Following stat counters on profile headers for cleaner distraction-free browsing. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureUserBridges()

        // Verified structural anchor: ProfileHeaderBinderGroup.bindView — guarded by isParamRegisterClobbered + insertSafeReturnVoidHook.
        val bindViewMethod = Fingerprint(
            name = "bindView",
            strings = listOf("ProfileHeaderBinderGroup.bindView"),
            custom = { m, cls ->
                m.returnType == "V" && cls.methods.any { it.igLoadsString("ProfileHeaderBinderGroup.createView") }
            },
        ).methodOrNull
        if (bindViewMethod != null) {
            val viewParamIdx = bindViewMethod.parameterTypes.indexOfFirst { it.toString() == "Landroid/view/View;" }
            if (viewParamIdx >= 0) {
                val pReg = bindViewMethod.igParamPReg(viewParamIdx)
                val paramIdxWithThis = if (AccessFlags.STATIC.isSet(bindViewMethod.accessFlags)) viewParamIdx else viewParamIdx + 1
                if (!isParamRegisterClobbered(bindViewMethod, paramIdxWithThis)) {
                    insertSafeReturnVoidHook(
                        bindViewMethod,
                        "invoke-static/range { p$pReg .. p$pReg }, $WAVE_V_HELPERS_CLASS->applyProfileFollowerCountsVisibility(Landroid/view/View;)V",
                        "Hide profile follower counts",
                        paramIdxWithThis,
                    )
                }
            }
        }

        // Also gate any boolean visibility helper referencing dynamically resolved followers count resource IDs.
        val countResIds = listOfNotNull(
            igResourceIdOrNull(ResourceType.ID, "profile_header_followers_stacked_familiar"),
            igResourceIdOrNull(ResourceType.ID, "profile_header_following_stacked_familiar"),
            igResourceIdOrNull(ResourceType.ID, "row_profile_header_textview_followers_count"),
        )
        if (countResIds.isNotEmpty()) {
            var hooked = 0
            classDefForEach { cd ->
                if (hooked >= 2 || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) return@classDefForEach
                for (m in cd.methods) {
                    if (m.implementation == null || m.returnType != "Z" || m.igLocalCount() < 1 || 0 in m.igJumpTargets()) continue
                    if (countResIds.none { m.igLoadsLiteral(it) }) continue
                    val mut = mutableClassDefBy(cd.type).methods.single {
                        it.name == m.name && it.returnType == "Z" &&
                            it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                    }
                    val first = mut.getInstruction(0)
                    mut.addInstructionsWithLabels(
                        0,
                        """
                            invoke-static { }, $WAVE_V_HELPERS_CLASS->shouldHideProfileFollowerCounts()Z
                            move-result v0
                            if-eqz v0, :wavev_prof_cnt_orig
                            const/4 v0, 0x0
                            return v0
                        """.trimIndent(),
                        ExternalLabel("wavev_prof_cnt_orig", first),
                    )
                    hooked++
                    break
                }
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.HIDE_PROFILE_FOLLOWER_COUNTS)
    }
}

// ── 4. Hide Hidden DM Requests Button (Piko) ─────────────────────────────────

@Suppress("unused")
val hideHiddenDmRequestsPatch = bytecodePatch(
    name = "Hide hidden DM requests button",
    description = "Hides the spam and hidden message requests banner and entry button inside your Direct inbox. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_DM)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureInboxSectionsFilterHooked()
        ensureWaveODirectThreadHooks()

        // Gate Direct inbox hidden/spam request row visibility helpers structurally (zero hardcoded LX/ pins).
        val hiddenReqResId = igResourceIdOrNull(ResourceType.ID, "hidden_requests_row")
        var hooked = 0
        classDefForEach { cd ->
            if (hooked >= 2 || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) return@classDefForEach
            for (m in cd.methods) {
                if (m.implementation == null || m.returnType != "Z" || m.igLocalCount() < 1 || 0 in m.igJumpTargets()) continue
                val matches = m.igLoadsString("direct_hidden_requests") ||
                    m.igLoadsString("hidden_requests_folder") ||
                    (hiddenReqResId != null && m.igLoadsLiteral(hiddenReqResId))
                if (!matches) continue
                val mut = mutableClassDefBy(cd.type).methods.single {
                    it.name == m.name && it.returnType == "Z" &&
                        it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                }
                val first = mut.getInstruction(0)
                mut.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static { }, $WAVE_V_HELPERS_CLASS->shouldHideHiddenDmRequests()Z
                        move-result v0
                        if-eqz v0, :wavev_hid_req_orig
                        const/4 v0, 0x0
                        return v0
                    """.trimIndent(),
                    ExternalLabel("wavev_hid_req_orig", first),
                )
                hooked++
                break
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.HIDE_HIDDEN_DM_REQUESTS)
    }
}

// ── 5. Hide Pinned Author Comments on Reels (brandonp2412) ───────────────────

@Suppress("unused")
val hideReelAuthorCommentsPatch = bytecodePatch(
    name = "Hide pinned author comments on Reels",
    description = "Filters pinned creator comment overlays displayed on top of Reels videos while keeping the Comments sheet intact. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensurePandoBooleanHook()
        ensureReelsPageFilterHook()
        ensureParsedFeedItemFilterHook()

        // Hook pinned creator comment overlay visibility checks & overlay comment list builders structurally.
        var boolHooked = 0
        var listHooked = 0
        classDefForEach { cd ->
            if ((boolHooked >= 2 && listHooked >= 1) || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) {
                return@classDefForEach
            }
            for (m in cd.methods) {
                if (m.implementation == null || 0 in m.igJumpTargets()) continue
                val loadsMarker = m.igLoadsString("clips_pinned_comment") ||
                    m.igLoadsString("pinned_comment_overlay") ||
                    m.igLoadsString("creator_pinned_comment")
                if (!loadsMarker) continue
                if (m.returnType == "Z" && m.igLocalCount() >= 1 && boolHooked < 2) {
                    val mut = mutableClassDefBy(cd.type).methods.single {
                        it.name == m.name && it.returnType == "Z" &&
                            it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                    }
                    val first = mut.getInstruction(0)
                    mut.addInstructionsWithLabels(
                        0,
                        """
                            invoke-static { }, $WAVE_V_HELPERS_CLASS->shouldHideReelAuthorComments()Z
                            move-result v0
                            if-eqz v0, :wavev_pin_cmt_orig
                            const/4 v0, 0x0
                            return v0
                        """.trimIndent(),
                        ExternalLabel("wavev_pin_cmt_orig", first),
                    )
                    boolHooked++
                    break
                } else if (m.returnType == "Ljava/util/List;" && listHooked < 1 && m.igLocalCount() >= 2) {
                    val mut = mutableClassDefBy(cd.type).methods.single {
                        it.name == m.name && it.returnType == "Ljava/util/List;" &&
                            it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                    }
                    val code = mut.instructions.toList()
                    val retIndices = code.indices.filter { code[it].opcode == Opcode.RETURN_OBJECT }.reversed()
                    var patchedAny = false
                    for (retIdx in retIndices) {
                        val retReg = (code[retIdx] as OneRegisterInstruction).registerA
                        val nullReg = if (retReg == 0) 1 else 0
                        if (retReg <= 15 && nullReg <= 15) {
                            mut.replaceInstruction(retIdx, "const/4 v$nullReg, 0x0")
                            mut.addInstructions(
                                retIdx + 1,
                                """
                                    invoke-static { v$retReg, v$nullReg }, $WAVE_V_HELPERS_CLASS->filterReelOverlayComments(Ljava/util/List;Ljava/lang/String;)Ljava/util/List;
                                    move-result-object v$retReg
                                    return-object v$retReg
                                """.trimIndent(),
                            )
                            patchedAny = true
                        }
                    }
                    if (patchedAny) {
                        listHooked++
                        break
                    }
                }
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.HIDE_REEL_AUTHOR_COMMENTS)
    }
}

// ── 6. Hide Reels Bottom Comment Bar (Piko) ──────────────────────────────────

@Suppress("unused")
val hideReelsCommentBarPatch = bytecodePatch(
    name = "Hide Reels bottom comment bar",
    description = "Hides the persistent bottom comment-input bar inside the Reels player for unobstructed video viewing. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureWaveOPlayerHooks()

        val barResIds = listOfNotNull(
            igResourceIdOrNull(ResourceType.ID, "clips_comment_composer_container"),
            igResourceIdOrNull(ResourceType.ID, "clips_bottom_comment_bar"),
        )
        var hooked = 0
        classDefForEach { cd ->
            if (hooked >= 2 || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) return@classDefForEach
            for (m in cd.methods) {
                if (m.implementation == null || m.returnType != "Z" || m.igLocalCount() < 1 || 0 in m.igJumpTargets()) continue
                val matches = m.igLoadsString("clips_comment_composer") ||
                    m.igLoadsString("clips_viewer_comment_bar") ||
                    barResIds.any { m.igLoadsLiteral(it) }
                if (!matches) continue
                val mut = mutableClassDefBy(cd.type).methods.single {
                    it.name == m.name && it.returnType == "Z" &&
                        it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                }
                val first = mut.getInstruction(0)
                mut.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static { }, $WAVE_V_HELPERS_CLASS->shouldHideReelsCommentBar()Z
                        move-result v0
                        if-eqz v0, :wavev_rcb_orig
                        const/4 v0, 0x0
                        return v0
                    """.trimIndent(),
                    ExternalLabel("wavev_rcb_orig", first),
                )
                hooked++
                break
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.HIDE_REELS_COMMENT_BAR)
    }
}

// ── 7. Hide Reels Follow Button (Piko) ───────────────────────────────────────

@Suppress("unused")
val hideReelsFollowButtonPatch = bytecodePatch(
    name = "Hide Reels Follow button",
    description = "Hides the inline Follow action chip next to creator handles inside the Reels player overlay. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureReelsFollowButtonFlagHook()

        // Also gate any structural Reels follow-button visibility predicate referencing clips follow resources.
        val followResId = igResourceIdOrNull(ResourceType.ID, "clips_author_follow_button")
        var hooked = 0
        classDefForEach { cd ->
            if (hooked >= 2 || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) return@classDefForEach
            for (m in cd.methods) {
                if (m.implementation == null || m.returnType != "Z" || m.igLocalCount() < 1 || 0 in m.igJumpTargets()) continue
                val matches = m.igLoadsString("clips_viewer_follow_button") ||
                    (followResId != null && m.igLoadsLiteral(followResId))
                if (!matches) continue
                val mut = mutableClassDefBy(cd.type).methods.single {
                    it.name == m.name && it.returnType == "Z" &&
                        it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                }
                val first = mut.getInstruction(0)
                mut.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static { }, $WAVE_V_HELPERS_CLASS->shouldHideReelsFollowButton()Z
                        move-result v0
                        if-eqz v0, :wavev_rfb_orig
                        const/4 v0, 0x0
                        return v0
                    """.trimIndent(),
                    ExternalLabel("wavev_rfb_orig", first),
                )
                hooked++
                break
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.HIDE_REELS_FOLLOW_BUTTON)
    }
}

// ── 8. Hide Save Buttons on Posts and Reels (brosssh + Piko) ─────────────────

@Suppress("unused")
val hideSaveButtonsPatch = bytecodePatch(
    name = "Hide Save buttons on posts and Reels",
    description = "Hides the bookmark Save icon on Home feed posts and Reels overlays while allowing optional overflow-menu saving. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensurePandoBooleanHook()
        ensureParsedFeedItemFilterHook()

        val saveResIds = listOfNotNull(
            igResourceIdOrNull(ResourceType.ID, "row_feed_button_save"),
            igResourceIdOrNull(ResourceType.ID, "clips_ufi_save_button"),
        )
        var hooked = 0
        classDefForEach { cd ->
            if (hooked >= 2 || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) return@classDefForEach
            for (m in cd.methods) {
                if (m.implementation == null || m.returnType != "Z" || m.igLocalCount() < 1 || 0 in m.igJumpTargets()) continue
                val matches = m.igLoadsString("row_feed_button_save") ||
                    m.igLoadsString("is_save_button_visible") ||
                    saveResIds.any { m.igLoadsLiteral(it) }
                if (!matches) continue
                val mut = mutableClassDefBy(cd.type).methods.single {
                    it.name == m.name && it.returnType == "Z" &&
                        it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                }
                val first = mut.getInstruction(0)
                mut.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static { }, $WAVE_V_HELPERS_CLASS->shouldHideSaveButtons()Z
                        move-result v0
                        if-eqz v0, :wavev_save_orig
                        const/4 v0, 0x0
                        return v0
                    """.trimIndent(),
                    ExternalLabel("wavev_save_orig", first),
                )
                hooked++
                break
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.HIDE_SAVE_BUTTONS)
    }
}

// ── 9. Resume Reels After Scrolling Back (Piko) ──────────────────────────────

@Suppress("unused")
val resumeReelsAfterScrollPatch = bytecodePatch(
    name = "Resume Reels after scrolling back",
    description = "Maintains a bounded session LRU cache remembering each Reel's playback position and restoring it when you scroll back. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureWaveOPlayerHooks()
        ensureReelPagerHook()
        ensureWaveVPlayInternalHook()

        // Wire zero-reflection seekTo / getCurrentPosition static stubs directly onto IgVideoPlayerImpl when present.
        val playPair = igFindPlayInternal()
        if (playPair != null) {
            val (playerCls, _) = playPair
            val playerType = playerCls.type
            val seekTwoArg = playerCls.methods.firstOrNull { m ->
                !AccessFlags.STATIC.isSet(m.accessFlags) && m.name == "seekTo" &&
                    m.returnType == "V" && m.parameterTypes.map(Any::toString) == listOf("I", "Z")
            }
            val seekOneArg = if (seekTwoArg == null) {
                playerCls.methods.firstOrNull { m ->
                    !AccessFlags.STATIC.isSet(m.accessFlags) && m.name == "seekTo" &&
                        m.returnType == "V" && m.parameterTypes.map(Any::toString) == listOf("I")
                }
            } else null

            if (seekTwoArg != null && igMakeMethodPublic(seekTwoArg)) {
                igMakeClassPublic(playerType)
                igRewriteStaticStub(
                    WAVE_V_HELPERS_CLASS,
                    "seekPlayerToMs",
                    listOf("Ljava/lang/Object;", "I"),
                    "V",
                    2,
                    """
                        if-nez p0, :wavev_seek2_chk
                        return-void
                        :wavev_seek2_chk
                        instance-of v0, p0, $playerType
                        if-eqz v0, :wavev_seek2_ret
                        check-cast p0, $playerType
                        const/4 v1, 0x0
                        invoke-virtual { p0, p1, v1 }, $playerType->${seekTwoArg.name}(IZ)V
                        :wavev_seek2_ret
                        return-void
                    """.trimIndent(),
                )
            } else if (seekOneArg != null && igMakeMethodPublic(seekOneArg)) {
                igMakeClassPublic(playerType)
                igRewriteStaticStub(
                    WAVE_V_HELPERS_CLASS,
                    "seekPlayerToMs",
                    listOf("Ljava/lang/Object;", "I"),
                    "V",
                    1,
                    """
                        if-nez p0, :wavev_seek1_chk
                        return-void
                        :wavev_seek1_chk
                        instance-of v0, p0, $playerType
                        if-eqz v0, :wavev_seek1_ret
                        check-cast p0, $playerType
                        invoke-virtual { p0, p1 }, $playerType->${seekOneArg.name}(I)V
                        :wavev_seek1_ret
                        return-void
                    """.trimIndent(),
                )
            }

            val posGetter = playerCls.methods.firstOrNull { m ->
                !AccessFlags.STATIC.isSet(m.accessFlags) && m.name == "getCurrentPosition" &&
                    m.returnType == "I" && m.parameterTypes.isEmpty()
            }
            if (posGetter != null && igMakeMethodPublic(posGetter)) {
                igMakeClassPublic(playerType)
                igRewriteStaticStub(
                    WAVE_V_HELPERS_CLASS,
                    "getPlayerCurrentPositionMs",
                    listOf("Ljava/lang/Object;"),
                    "I",
                    1,
                    """
                        if-nez p0, :wavev_pos_chk
                        const/4 v0, 0x0
                        return v0
                        :wavev_pos_chk
                        instance-of v0, p0, $playerType
                        if-eqz v0, :wavev_pos_zero
                        check-cast p0, $playerType
                        invoke-virtual { p0 }, $playerType->${posGetter.name}()I
                        move-result v0
                        return v0
                        :wavev_pos_zero
                        const/4 v0, 0x0
                        return v0
                    """.trimIndent(),
                )
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.RESUME_REELS_AFTER_SCROLL)
    }
}

// ── 10. Find the Reel You Came From (HushGram) ───────────────────────────────

@Suppress("unused")
val findOriginatingReelPatch = bytecodePatch(
    name = "Find the Reel you came from",
    description = "Tracks the last originating Reel ID before opening a creator's profile so returning highlights or restores that exact Reel. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureWaveOPlayerHooks()
        ensureWaveVPlayInternalHook()
        ensureUserBridges()

        // Verified structural anchor: UserDetailFragment.onUserUpdatedFromNetworkCallback (entry index 0).
        Fingerprint(
            strings = listOf("UserDetailFragment.onUserUpdatedFromNetworkCallback"),
            custom = { m, _ ->
                !AccessFlags.STATIC.isSet(m.accessFlags) && m.implementation != null && 0 !in m.igJumpTargets()
            },
        ).methodOrNull?.addInstructions(
            0,
            "invoke-static/range { p0 .. p0 }, $WAVE_V_HELPERS_CLASS->onProfileOpenedFromNavigation(Ljava/lang/Object;)V",
        )

        markInstagramFeatureApplied(InstagramFeatureId.FIND_ORIGINATING_REEL)
    }
}

// ── 11. Explore Without Personalization (HushGram) ───────────────────────────

@Suppress("unused")
val exploreWithoutPersonalizationPatch = bytecodePatch(
    name = "Explore without personalization",
    description = "Strips personalization and recommendation seed query parameters from Explore feed Tigon requests for neutral discovery. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureTigonNetworkBlockedHook()
        ensureWaveVExploreUriHook()
        ensureParsedFeedItemFilterHook()

        // Also intercept string-URL Explore request builders if present (entry-safe return-object hook).
        var hooked = 0
        classDefForEach { cd ->
            if (hooked >= 1 || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) return@classDefForEach
            for (m in cd.methods) {
                if (m.implementation == null || m.returnType != "Ljava/lang/String;") continue
                if (!m.igLoadsString("discover/topical_explore/")) continue
                val mut = mutableClassDefBy(cd.type).methods.single {
                    it.name == m.name && it.returnType == "Ljava/lang/String;" &&
                        it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                }
                mut.igHookReturnedObject("$WAVE_V_HELPERS_CLASS->filterExploreRequestUrl(Ljava/lang/String;)Ljava/lang/String;")
                hooked++
                break
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.EXPLORE_WITHOUT_PERSONALIZATION)
    }
}

// ── 12. Keep Story Buttons Below the Story (HushGram) ────────────────────────

@Suppress("unused")
val keepStoryButtonsBelowPatch = bytecodePatch(
    name = "Keep Story buttons below the Story",
    description = "Stabilizes bottom Story action bar layout margins under large system font scales so buttons never float over Story content. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_STORIES)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureStoryItemMediaBridge()

        // Hook IgFragmentActivity.onConfigurationChanged(Configuration) at entry index 0 to stabilize margins on font-scale change.
        mutableClassDefByOrNull(IG_FRAGMENT_ACTIVITY)?.methods?.firstOrNull {
            it.name == "onConfigurationChanged" && it.returnType == "V" &&
                it.parameterTypes.map(Any::toString) == listOf("Landroid/content/res/Configuration;") &&
                it.implementation != null && 0 !in it.igJumpTargets()
        }?.addInstructions(
            0,
            "invoke-static/range { p0 .. p0 }, $WAVE_V_HELPERS_CLASS->stabilizeStoryActionBarLayout(Landroid/app/Activity;)V",
        )

        markInstagramFeatureApplied(InstagramFeatureId.KEEP_STORY_BUTTONS_BELOW)
    }
}

// ── 13. Swipe Left on Reels to Open Profile (HushGram) ───────────────────────

@Suppress("unused")
val swipeLeftOpenProfilePatch = bytecodePatch(
    name = "Swipe left on Reels to open profile",
    description = "Adds an optional horizontal left-swipe gesture shortcut on Reels to open the creator's profile without disturbing vertical scrolling. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureTouchDispatchHook()
        ensureWaveVTouchHook()
        ensureReelPagerHook()
        ensureUserBridges()
        markInstagramFeatureApplied(InstagramFeatureId.SWIPE_LEFT_OPEN_PROFILE)
    }
}

// ── 14. Swipe Through Photos and Posts in Chat (HushGram) ────────────────────

@Suppress("unused")
val swipeChatMediaGalleryPatch = bytecodePatch(
    name = "Swipe through photos and posts in chat",
    description = "Tracks permanent shared media in each Direct Message thread inside a bounded local ring buffer for seamless gallery swiping. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_DM)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureWaveODirectThreadHooks()
        ensureMediaBridges()

        // Hook Direct media viewer entry point structurally (zero hardcoded LX/ pins).
        var hooked = 0
        classDefForEach { cd ->
            if (hooked >= 2 || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) return@classDefForEach
            for (m in cd.methods) {
                if (m.implementation == null || AccessFlags.STATIC.isSet(m.accessFlags) || m.returnType != "V") continue
                if (0 in m.igJumpTargets()) continue
                if (!m.igLoadsString("direct_media_viewer") && !m.igLoadsString("DirectVisualMessageViewer")) continue
                val mut = mutableClassDefBy(cd.type).methods.single {
                    it.name == m.name && it.returnType == "V" &&
                        it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                }
                mut.addInstructions(
                    0,
                    "invoke-static/range { p0 .. p0 }, $WAVE_V_HELPERS_CLASS->onDirectMediaViewerOpened(Ljava/lang/Object;)V",
                )
                hooked++
                break
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.SWIPE_CHAT_MEDIA_GALLERY)
    }
}

// ── 15. Customize Three-Dot Overflow Menu Items (HushGram + ahmedyarub) ──────

@Suppress("unused")
val customizeThreeDotMenuPatch = bytecodePatch(
    name = "Customize three-dot overflow menu items",
    description = "Filters clutter rows from three-dot overflow bottom sheets and supports moving the Save action into the overflow menu. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_APPEARANCE)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureMediaBridges()
        ensureInstagramLifecycleHooked()

        val state = igRunState()
        if (!state.waveVOverflowMenuHooked) {
            state.waveVOverflowMenuHooked = true

            // 1) Feed MediaOption$Option overflow menu list builder (verified structural fingerprint).
            Fingerprint(
                returnType = "Ljava/util/List;",
                custom = { m, _ ->
                    val names = m.implementation?.instructions?.mapNotNull {
                        it.igFieldRef()?.takeIf { f -> f.definingClass == MEDIA_OPTION }?.name
                    }?.toSet().orEmpty()
                    AccessFlags.STATIC.isSet(m.accessFlags) && "REPORT" in names && "HIDE_OPTIONS" in names && "SEE_MORE" in names
                },
            ).methodOrNull?.igHookReturnedObject("$WAVE_V_HELPERS_CLASS->filterThreeDotMenuOptions(Ljava/util/List;)Ljava/util/List;")

            // 2) Reels ReducedOptionsOverflowBottomSheet ArrayList builder (verified structural anchor).
            var reducedOwner: ClassDef? = null
            var reducedListRef: MethodReference? = null
            classDefForEach { cls ->
                if (reducedListRef != null || cls.type.startsWith(EXTENSION_PREFIX) || cls.type.startsWith("Lapp/zaxor/")) {
                    return@classDefForEach
                }
                for (m in cls.methods) {
                    if (!m.igLoadsString("ReducedOptionsOverflowBottomSheet")) continue
                    val listCall = m.implementation?.instructions?.mapNotNull { it.igMethodRef() }?.firstOrNull { r ->
                        r.definingClass == cls.type && r.returnType == "Ljava/util/ArrayList;"
                    }
                    if (listCall != null) {
                        reducedOwner = cls
                        reducedListRef = listCall
                        break
                    }
                }
            }
            if (reducedOwner != null && reducedListRef != null) {
                mutableClassDefBy(reducedOwner!!).methods.singleOrNull {
                    it.name == reducedListRef!!.name && it.returnType == "Ljava/util/ArrayList;" &&
                        it.parameterTypes.map(Any::toString) == reducedListRef!!.parameterTypes.map(Any::toString)
                }?.igHookReturnedObject(
                    "$WAVE_V_HELPERS_CLASS->filterThreeDotMenuArrayList(Ljava/util/ArrayList;)Ljava/util/ArrayList;",
                    "Ljava/util/ArrayList;",
                )
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.CUSTOMIZE_THREE_DOT_MENU)
    }
}

// ── 16. Reels Quick Interested and Not Interested Pills (ahmedyarub) ─────────

@Suppress("unused")
val reelsQuickInterestPillsPatch = bytecodePatch(
    name = "Reels quick Interested and Not Interested pills",
    description = "Surfaces quick Interested and Not Interested feedback pills on Reels without opening overflow menus and locally suppresses dismissed clips. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_REELS)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)
    compatibleWith(COMPATIBILITY_INSTAGRAM)

    execute {
        ensureInstagramLifecycleHooked()
        ensureReelsPageFilterHook()
        ensureWaveOPlayerHooks()
        ensureWaveVPlayInternalHook()

        // Hook Reels overlay container bind structurally (entry index 0 on View param) to mount/unmount pills live.
        var hooked = 0
        classDefForEach { cd ->
            if (hooked >= 2 || cd.type.startsWith(EXTENSION_PREFIX) || cd.type.startsWith("Lapp/zaxor/")) return@classDefForEach
            for (m in cd.methods) {
                if (m.implementation == null || m.returnType != "V" || 0 in m.igJumpTargets()) continue
                if (!m.igLoadsString("clips_viewer_overlay") && !m.igLoadsString("clips_ufi")) continue
                val viewParamIdx = m.parameterTypes.indexOfFirst { it.toString() == "Landroid/view/View;" }
                if (viewParamIdx < 0) continue
                val pReg = m.igParamPReg(viewParamIdx)
                val mut = mutableClassDefBy(cd.type).methods.single {
                    it.name == m.name && it.returnType == "V" &&
                        it.parameterTypes.map(Any::toString) == m.parameterTypes.map(Any::toString)
                }
                mut.addInstructions(
                    0,
                    "invoke-static/range { p$pReg .. p$pReg }, $WAVE_V_HELPERS_CLASS->onReelsOverlayBound(Landroid/view/View;)V",
                )
                hooked++
                break
            }
        }

        markInstagramFeatureApplied(InstagramFeatureId.REELS_QUICK_INTEREST_PILLS)
    }
}
