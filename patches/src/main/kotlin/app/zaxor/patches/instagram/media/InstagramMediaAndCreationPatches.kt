// patches/src/main/kotlin/app/zaxor/patches/instagram/media/InstagramMediaAndCreationPatches.kt
// Kotlin / Morphe Patcher 2.7 / 9 Media Download, Instants & Creation patches for Instagram X0R

package app.zaxor.patches.instagram.media

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_MEDIA
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramConstants.FRAGMENT_ACTIVITY
import app.zaxor.patches.instagram.shared.InstagramConstants.MEDIA_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.MEDIA_CLASS_IG
import app.zaxor.patches.instagram.shared.InstagramConstants.MEDIA_OPTION
import app.zaxor.patches.instagram.shared.InstagramConstants.USER_SESSION
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.igFieldRef
import app.zaxor.patches.instagram.shared.igHookReturnedObject
import app.zaxor.patches.instagram.shared.igLocalCount
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igParamPReg
import app.zaxor.patches.instagram.shared.igRedexOriginalName
import app.zaxor.patches.instagram.shared.igRegisterList
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter

// ── 77. HD Media Downloader (Feed, Carousels, Reels, Stories — Zero Watermark) ──

@Suppress("unused")
val downloadMediaHdPatch = bytecodePatch(
    name = "Download Posts, Reels, and Stories HD",
    description = "Adds native watermark-free Download actions across posts, carousels, Reels, and Stories backed by non-root MediaStore saving to Pictures/Instagram X0R & Movies/Instagram X0R. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_MEDIA)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.DOWNLOAD_MEDIA_HD)

        // 1) Resolve carousel_media getter on Media by Pando hashCode
        val carouselGetterName = Fingerprint(
            definingClass = MEDIA_CLASS_IG,
            returnType = "Ljava/util/List;",
            parameters = emptyList(),
            custom = { m, _ ->
                m.implementation?.instructions?.any {
                    (it as? NarrowLiteralInstruction)?.narrowLiteral == "carousel_media".hashCode()
                } == true
            },
        ).methodOrNull?.name
        if (carouselGetterName != null) {
            mutableClassDefByOrNull(MEDIA_CLASS)?.methods?.singleOrNull { it.name == "carouselGetter" }?.addInstructions(
                0,
                "const-string v0, \"$carouselGetterName\"\nreturn-object v0",
            )
        }

        // 2) Allow DOWNLOAD option through non-owner post whitelist
        Fingerprint(
            returnType = "Ljava/util/List;",
            parameters = listOf("Z"),
            custom = { m, _ ->
                val names = m.implementation?.instructions
                    ?.mapNotNull { it.igFieldRef()?.takeIf { f -> f.type == MEDIA_OPTION }?.name }
                    .orEmpty()
                AccessFlags.STATIC.isSet(m.accessFlags) && "REPORT" in names && "HIDE_OPTIONS" in names && "SEE_MORE" in names
            },
        ).methodOrNull?.igHookReturnedObject("$MEDIA_CLASS->allowInMenu(Ljava/util/List;)Ljava/util/List;")

        // 3) Feed post overflow click handler (MediaOptionsOverflowHelper)
        val feedClickMatch = Fingerprint(
            returnType = "V",
            parameters = listOf(MEDIA_OPTION),
            custom = { m, cls ->
                !AccessFlags.STATIC.isSet(m.accessFlags) && cls.igRedexOriginalName() == "MediaOptionsOverflowHelper"
            },
        ).matchOrNull()
        if (feedClickMatch != null) {
            val helper = feedClickMatch.classDef
            val actField = helper.fields.singleOrNull { it.type == FRAGMENT_ACTIVITY }
            val mediaGetter = helper.methods.firstOrNull {
                AccessFlags.STATIC.isSet(it.accessFlags) && it.returnType == MEDIA_CLASS_IG &&
                    it.parameterTypes.map(Any::toString) == listOf(helper.type)
            }
            val m = feedClickMatch.method
            if (actField != null && mediaGetter != null && m.igLocalCount() >= 4) {
                m.addInstructionsWithLabels(
                    0,
                    """
                        move-object/from16 v0, p1
                        invoke-static { v0 }, $MEDIA_CLASS->isOurs(Ljava/lang/Object;)Z
                        move-result v1
                        if-eqz v1, :ig_orig_feed_click
                        move-object/from16 v0, p0
                        iget-object v1, v0, $actField
                        invoke-static { v0 }, $mediaGetter
                        move-result-object v2
                        const/4 v3, -0x1
                        move-object/from16 v0, p1
                        invoke-static { v0, v1, v2, v3 }, $MEDIA_CLASS->feedClick(Ljava/lang/Object;Landroid/content/Context;Ljava/lang/Object;I)V
                        return-void
                    """.trimIndent(),
                    ExternalLabel("ig_orig_feed_click", m.getInstruction(0)),
                )
            }
        }

        // 4) Stories & Highlights overflow menu (ReelOptionsOverflowHelper)
        var storyCls: com.android.tools.smali.dexlib2.iface.ClassDef? = null
        classDefForEach { cls ->
            if (storyCls == null && cls.igRedexOriginalName() == "ReelOptionsOverflowHelper") {
                storyCls = cls
            }
        }
        storyCls?.let { sc ->
            val storyType = sc.type
            mutableClassDefBy(sc).methods.forEach { method ->
                if (!AccessFlags.STATIC.isSet(method.accessFlags) || method.implementation == null) return@forEach
                val params = method.parameterTypes.map(Any::toString)
                when {
                    method.returnType == "[Ljava/lang/CharSequence;" && params == listOf(storyType) -> {
                        method.igHookReturnedObject("$MEDIA_CLASS->addStoryItem([Ljava/lang/CharSequence;)[Ljava/lang/CharSequence;")
                    }
                    method.returnType == "V" && params.lastOrNull() == "Ljava/lang/CharSequence;" &&
                        storyType in params && method.igLocalCount() >= 2 -> {
                        val helperP = method.igParamPReg(params.indexOf(storyType))
                        val labelP = method.igParamPReg(params.size - 1)
                        method.addInstructionsWithLabels(
                            0,
                            """
                                move-object/from16 v0, p$helperP
                                move-object/from16 v1, p$labelP
                                invoke-static { v0, v1 }, $MEDIA_CLASS->storyClick(Ljava/lang/Object;Ljava/lang/CharSequence;)Z
                                move-result v0
                                if-eqz v0, :ig_orig_story_click
                                return-void
                            """.trimIndent(),
                            ExternalLabel("ig_orig_story_click", method.getInstruction(0)),
                        )
                    }
                }
            }
        }

        // 5) Reels viewer overflow option handler (ClipsOrganicMoreOptionsHelper)
        val clipsClick = Fingerprint(
            returnType = "V",
            parameters = listOf(MEDIA_OPTION),
            custom = { method, cls ->
                !AccessFlags.STATIC.isSet(method.accessFlags) &&
                    cls.igRedexOriginalName() == "ClipsOrganicMoreOptionsHelper" && !AccessFlags.PRIVATE.isSet(method.accessFlags) &&
                    cls.methods.any { caller ->
                        caller.name != method.name && caller.returnType == "V" &&
                            !AccessFlags.STATIC.isSet(caller.accessFlags) &&
                            caller.parameterTypes.map(Any::toString) == listOf(MEDIA_OPTION) &&
                            caller.implementation?.instructions?.any {
                                val r = it.igMethodRef()
                                r != null && r.definingClass == method.definingClass && r.name == method.name
                            } == true
                    }
            },
        ).matchOrNull()
        if (clipsClick != null) {
            val fields = clipsClick.classDef.fields
            val actField = fields.singleOrNull { it.type == FRAGMENT_ACTIVITY }
            val mediaField = fields.singleOrNull { it.type == MEDIA_CLASS_IG }
            val m = clipsClick.method
            if (actField != null && mediaField != null && m.igLocalCount() >= 3) {
                m.addInstructionsWithLabels(
                    0,
                    """
                        move-object/from16 v0, p0
                        iget-object v1, v0, $actField
                        iget-object v2, v0, $mediaField
                        move-object/from16 v0, p1
                        invoke-static { v1, v2, v0 }, $MEDIA_CLASS->clipsOption(Landroid/content/Context;Ljava/lang/Object;Ljava/lang/Object;)Z
                        move-result v0
                        if-eqz v0, :ig_orig_clips_opt
                        return-void
                    """.trimIndent(),
                    ExternalLabel("ig_orig_clips_opt", m.getInstruction(0)),
                )
            }
        }
    }
}

// ── 78. View & Save HD Profile Pictures ──────────────────────────────────────

@Suppress("unused")
val saveProfilePicturePatch = bytecodePatch(
    name = "View and save HD profile pictures",
    description = "Long-press any profile avatar to download the full-resolution HD profile picture directly to gallery (zero MobileConfig IDs). [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_MEDIA)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.SAVE_PROFILE_PICTURE)

        // Hook UserDetailFragment user loaded callback to cache the active profile User
        Fingerprint(
            strings = listOf("UserDetailFragment.onUserUpdatedFromNetworkCallback"),
            custom = { m, _ ->
                !AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.parameterTypes.firstOrNull()?.toString()?.startsWith("L") == true
            },
        ).methodOrNull?.apply {
            addInstructions(
                0,
                "invoke-static/range { p0 .. p1 }, $MEDIA_CLASS->onProfileUserLoaded(Ljava/lang/Object;Ljava/lang/Object;)V",
            )
        }

        // Hook profile avatar long-press ("hasPrideMediaReel")
        Fingerprint(
            returnType = "V",
            strings = listOf("hasPrideMediaReel"),
            custom = { m, _ ->
                !AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.parameterTypes.size == 3 &&
                    m.parameterTypes[0].toString().startsWith("L") &&
                    m.parameterTypes[2].toString() == "Lkotlin/jvm/functions/Function0;"
            },
        ).methodOrNull?.apply {
            val getUserId = instructions.firstOrNull {
                it.igMethodRef()?.let { r ->
                    r.name == "getUserId" && r.parameterTypes.isEmpty() && r.returnType == "Ljava/lang/String;" &&
                        (r.definingClass == parameterTypes[0].toString() || it.opcode == Opcode.INVOKE_INTERFACE)
                } == true
            }
            val sessionField = classDefByOrNull(definingClass)?.fields?.singleOrNull { it.type == USER_SESSION }
            if (getUserId != null && sessionField != null && igLocalCount() >= 2) {
                val invokeOp = if (getUserId.opcode == Opcode.INVOKE_INTERFACE || getUserId.opcode == Opcode.INVOKE_INTERFACE_RANGE) {
                    "invoke-interface"
                } else {
                    "invoke-virtual"
                }
                addInstructionsWithLabels(
                    0,
                    """
                        move-object/from16 v0, p1
                        if-eqz v0, :ig_orig_avatar_lp
                        $invokeOp { v0 }, ${getUserId.igMethodRef()}
                        move-result-object v0
                        move-object/from16 v1, p0
                        iget-object v1, v1, $sessionField
                        invoke-static { v1, v0 }, $MEDIA_CLASS->profileAvatarLongPress(Ljava/lang/Object;Ljava/lang/String;)Z
                        move-result v0
                        if-eqz v0, :ig_orig_avatar_lp
                        return-void
                    """.trimIndent(),
                    ExternalLabel("ig_orig_avatar_lp", getInstruction(0)),
                )
            }
        }
    }
}

// ── 79. Save Instants (QuickSnaps) to Gallery & Vault ────────────────────────

@Suppress("unused")
val saveInstantsMediaPatch = bytecodePatch(
    name = "Save Instants to gallery and vault",
    description = "Captures viewed QuickSnaps structurally and saves them to local storage inside Instagram X0R. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_MEDIA)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.SAVE_INSTANTS_MEDIA)

        // Structural Instant item capture: class referencing NUX_VIDEO & holding Media field
        val instantCtor = Fingerprint(
            name = "<init>",
            custom = { m, cls ->
                m.parameterTypes.firstOrNull()?.toString() == MEDIA_CLASS_IG &&
                    cls.methods.any { mm ->
                        val strs = mm.implementation?.instructions?.mapNotNull { it.igMethodRef() }
                        strs != null && cls.fields.any { it.type == MEDIA_CLASS_IG }
                    } &&
                    cls.methods.any { mm ->
                        mm.implementation?.instructions?.any { ins ->
                            (ins.opcode == Opcode.CONST_STRING || ins.opcode == Opcode.CONST_STRING_JUMBO) &&
                                ((ins as? ReferenceInstruction)?.reference as? com.android.tools.smali.dexlib2.iface.reference.StringReference)?.string == "NUX_VIDEO"
                        } == true
                    }
            },
        ).methodOrNull
        instantCtor?.addInstructions(
            0,
            "invoke-static/range { p1 .. p1 }, $MEDIA_CLASS->noteInstantMedia(Ljava/lang/Object;)V",
        )
    }
}

// ── 69. External Downloader Handoff (Seal / yt-dlp) ──────────────────────────

@Suppress("unused")
val externalDownloaderHandoffPatch = bytecodePatch(
    name = "External downloader handoff",
    description = "Routes Download actions across Posts, Reels, and Stories directly to installed external downloaders like Seal or yt-dlp. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_MEDIA)
    dependsOn(instagramSettingsMenuPatch, downloadMediaHdPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.EXTERNAL_DOWNLOADER_HANDOFF)
    }
}

// ── 70. High-Quality Photo & Story Uploads (Bitmap.compress Bridge) ──────────

private const val BITMAP_COMPRESS_SIG =
    "Landroid/graphics/Bitmap;->compress(Landroid/graphics/Bitmap\$CompressFormat;ILjava/io/OutputStream;)Z"

@Suppress("unused")
val fullResolutionUploadsPatch = bytecodePatch(
    name = "High-quality photo and Story uploads",
    description = "Routes Bitmap.compress calls across Instagram through a register-safe bridge boosting JPEG quality to 100% when enabled. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_MEDIA)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.FULL_RESOLUTION_UPLOADS)
        classDefForEach { cls ->
            if (!cls.type.startsWith("Lcom/instagram/")) return@classDefForEach
            val hits = cls.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ins.igMethodRef()?.toString() == BITMAP_COMPRESS_SIG
                } == true
            }
            if (!hits) return@classDefForEach
            mutableClassDefBy(cls).methods.forEach { m ->
                val code = m.implementation?.instructions?.toList() ?: return@forEach
                code.forEachIndexed { idx, ins ->
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEachIndexed
                    if (ins.igMethodRef()?.toString() != BITMAP_COMPRESS_SIG) return@forEachIndexed
                    val isRange = ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE
                    val regList = ins.igRegisterList()
                    m.replaceInstruction(
                        idx,
                        "invoke-static${if (isRange) "/range" else ""} { $regList }, $MEDIA_CLASS->compressBitmap(Landroid/graphics/Bitmap;Landroid/graphics/Bitmap\$CompressFormat;ILjava/io/OutputStream;)Z",
                    )
                }
            }
        }
    }
}

// ── 83. Preserve Post Caption Draft Fix (Compose Bug Fix) ────────────────────

@Suppress("unused")
val preservePostCaptionPatch = bytecodePatch(
    name = "Preserve post caption draft fix",
    description = "Syncs Compose post caption edits directly to the draft model before music or story navigation can discard them. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_MEDIA)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.PRESERVE_POST_CAPTION)

        val captionCls = Fingerprint(
            returnType = "Ljava/lang/String;",
            parameters = emptyList(),
            strings = listOf("captionInputTextView"),
            custom = { _, cls -> cls.fields.any { it.type == "Landroidx/compose/runtime/MutableState;" } },
        ).classDefOrNull ?: return@execute

        val captionType = captionCls.type
        val saveSites = ArrayList<Triple<FieldReference, MethodReference, Opcode>>()
        classDefForEach { cls ->
            cls.methods.filter { it.name == "emit" }.forEach { m ->
                val body = m.implementation?.instructions?.toList().orEmpty()
                body.forEachIndexed { idx, ins ->
                    if (ins.opcode != Opcode.IGET_OBJECT) return@forEachIndexed
                    val field = ins.igFieldRef() ?: return@forEachIndexed
                    if (field.definingClass != captionType) return@forEachIndexed
                    val call = body.getOrNull(idx + 1) as? FiveRegisterInstruction ?: return@forEachIndexed
                    if (call.opcode != Opcode.INVOKE_VIRTUAL && call.opcode != Opcode.INVOKE_INTERFACE) return@forEachIndexed
                    val ref = call.igMethodRef() ?: return@forEachIndexed
                    if (ref.definingClass == field.type && ref.returnType == "V" &&
                        ref.parameterTypes.map(Any::toString) == listOf("Ljava/lang/String;") &&
                        call.registerC == (ins as TwoRegisterInstruction).registerA
                    ) {
                        saveSites += Triple(field, ref, call.opcode)
                    }
                }
            }
        }
        val (draftField, saveRef, saveOp) = saveSites.distinctBy { "${it.first}:${it.second}" }.singleOrNull() ?: return@execute
        val saveInvoke = if (saveOp == Opcode.INVOKE_INTERFACE) "invoke-interface" else "invoke-virtual"

        val mutCaption = mutableClassDefBy(captionType)
        val events = mutCaption.methods.flatMap { m ->
            val list = m.implementation?.instructions?.toList().orEmpty()
            list.withIndex().mapNotNull { (idx, ins) ->
                if (ins.opcode != Opcode.IGET_OBJECT) return@mapNotNull null
                val field = ins.igFieldRef() ?: return@mapNotNull null
                if (field.definingClass != captionType) return@mapNotNull null
                list.drop(idx + 1).take(8).firstNotNullOfOrNull { next ->
                    next.igMethodRef()?.takeIf { ref ->
                        next.opcode == Opcode.INVOKE_VIRTUAL && ref.definingClass == field.type &&
                            ref.returnType == "Z" && ref.parameterTypes.map(Any::toString) == listOf("Ljava/lang/Object;")
                    }
                }?.let { field to it }
            }
        }.distinctBy { "${it.first}:${it.second}" }
        val (eventField, emitRef) = events.singleOrNull() ?: return@execute

        val bridge = ImmutableMethod(
            captionType,
            "zaxorSaveCaption",
            listOf(
                ImmutableMethodParameter("Ljava/lang/Object;", null, null),
                ImmutableMethodParameter("Ljava/lang/Object;", null, null),
            ),
            "V",
            AccessFlags.PUBLIC.value or AccessFlags.STATIC.value,
            null,
            null,
            MutableMethodImplementation(4),
        ).toMutable()
        bridge.addInstructions(
            0,
            """
                if-eqz p0, :done
                instance-of v0, p0, $captionType
                if-eqz v0, :done
                instance-of v0, p1, Ljava/lang/String;
                if-eqz v0, :done
                sget-object v0, Lapp/zaxor/extension/instagram/InstagramPatchFeature;->PRESERVE_POST_CAPTION:Lapp/zaxor/extension/instagram/InstagramPatchFeature;
                invoke-static { v0 }, Lapp/zaxor/extension/instagram/InstagramSettings;->isActive(Lapp/zaxor/extension/instagram/InstagramPatchFeature;)Z
                move-result v0
                if-eqz v0, :done
                check-cast p0, $captionType
                check-cast p1, Ljava/lang/String;
                iget-object v0, p0, $captionType->${draftField.name}:${draftField.type}
                if-eqz v0, :done
                $saveInvoke { v0, p1 }, ${saveRef.definingClass}->${saveRef.name}(Ljava/lang/String;)V
                :done
                return-void
            """.trimIndent(),
        )
        mutCaption.methods.add(bridge)

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = cls.methods.any { m ->
                m.implementation?.instructions?.any {
                    it.opcode == Opcode.IGET_OBJECT && it.igFieldRef()?.toString() == eventField.toString()
                } == true
            }
            if (!hits) return@classDefForEach
            mutableClassDefBy(cls).methods.forEach { m ->
                val list = m.implementation?.instructions?.toList() ?: return@forEach
                val loads = list.indices.filter {
                    list[it].opcode == Opcode.IGET_OBJECT && list[it].igFieldRef()?.toString() == eventField.toString()
                }
                for (lIdx in loads.reversed()) {
                    val callIdx = (lIdx + 1 until minOf(lIdx + 9, list.size)).firstOrNull {
                        list[it].opcode == Opcode.INVOKE_VIRTUAL && list[it].igMethodRef()?.toString() == emitRef.toString()
                    } ?: continue
                    val loadInsn = list[lIdx] as TwoRegisterInstruction
                    val ownerReg = loadInsn.registerB
                    // Verify ownerReg is NEVER clobbered between lIdx and callIdx (including loadInsn.registerA == ownerReg)
                    val ownerClobbered = (lIdx until callIdx).any { j ->
                        val step = list[j]
                        step.opcode.setsRegister() && step is OneRegisterInstruction &&
                            (step.registerA == ownerReg || (step.opcode.setsWideRegister() && step.registerA + 1 == ownerReg))
                    }
                    if (ownerClobbered) continue
                    val textReg = (list[callIdx] as FiveRegisterInstruction).registerD
                    if (ownerReg < 16 && textReg < 16) {
                        m.addInstructions(
                            callIdx,
                            "invoke-static { v$ownerReg, v$textReg }, $captionType->zaxorSaveCaption(Ljava/lang/Object;Ljava/lang/Object;)V",
                        )
                    }
                }
            }
        }
    }
}

// ── 72. Passive Zero-API Follower / Unfollower Snapshot Tracker ──────────────

@Suppress("unused")
val passiveFollowerTrackerPatch = bytecodePatch(
    name = "Passive follower snapshot tracker",
    description = "Passively records scrolled Followers rows after FollowRowState check-cast to compute unfollowers locally with zero extra API requests. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_MEDIA)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.PASSIVE_FOLLOWER_TRACKER)

        val bindFp = Fingerprint(
            strings = listOf("null cannot be cast to non-null type com.instagram.user.userlist.adapter.FollowRowState"),
        ).methodOrNull
        if (bindFp != null) {
            val insns = bindFp.instructions.toList()
            val castIdx = insns.indexOfFirst { ins ->
                ins.opcode == Opcode.CHECK_CAST &&
                    ((ins as? ReferenceInstruction)?.reference as? com.android.tools.smali.dexlib2.iface.reference.TypeReference)
                        ?.type == "Lcom/instagram/user/userlist/adapter/FollowRowState;"
            }
            if (castIdx >= 0) {
                val reg = (insns[castIdx] as OneRegisterInstruction).registerA
                bindFp.addInstructions(
                    castIdx + 1,
                    "invoke-static/range { v$reg .. v$reg }, $MEDIA_CLASS->onFollowRowBound(Ljava/lang/Object;)V",
                )
            }
        }
    }
}
