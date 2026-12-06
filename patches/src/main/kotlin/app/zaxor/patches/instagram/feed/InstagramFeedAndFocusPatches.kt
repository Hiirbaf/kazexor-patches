// patches/src/main/kotlin/app/zaxor/patches/instagram/feed/InstagramFeedAndFocusPatches.kt
// Kotlin / Morphe Patcher 2.7 / 12 Feed, Home & Distraction-Free patches for Instagram X0R

package app.zaxor.patches.instagram.feed

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_FEED
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.NETWORK_FEED_CLASS
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensureFeedItemJsonFilterHook
import app.zaxor.patches.instagram.shared.ensurePandoBooleanHook
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.igFieldRef
import app.zaxor.patches.instagram.shared.igLocalCount
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igReturnVoidIf
import app.zaxor.patches.instagram.shared.igStringRef
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

// ── 41. Following-Only Chronological Home Feed ───────────────────────────────

@Suppress("unused")
val limitFeedToFollowingPatch = bytecodePatch(
    name = "Following-only Home feed",
    description = "Rewrites Home timeline pagination headers dynamically so your feed displays only followed accounts. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.LIMIT_FEED_TO_FOLLOWING)

        val headerFinder = Fingerprint(strings = listOf("pagination_source", "FEED_REQUEST_SENT")).methodOrNull
        if (headerFinder != null) {
            val mapFields = headerFinder.instructions.mapNotNull { it.igFieldRef() }
                .filter { it.type == "Ljava/util/Map;" }
            val candidateTypes = mapFields.map { it.definingClass }.toSet()
            var targetCls: com.android.tools.smali.dexlib2.iface.ClassDef? = null
            classDefForEach { cls ->
                if (targetCls != null) return@classDefForEach
                val hasMarkers = cls.methods.any { m ->
                    val strs = m.implementation?.instructions?.mapNotNull { it.igStringRef() }.orEmpty()
                    "Request{mReason=" in strs && ", mInstanceNumber=" in strs
                }
                if (hasMarkers && cls.type in candidateTypes) {
                    targetCls = cls
                }
            }
            targetCls?.let { reqCls ->
                val headerFieldName = mapFields.firstOrNull { it.definingClass == reqCls.type }?.name
                val mutReq = mutableClassDefBy(reqCls)
                val initMethod = mutReq.methods.firstOrNull { m ->
                    m.name == "<init>" && m.implementation?.instructions?.any {
                        it.opcode == Opcode.IPUT_OBJECT && it.igFieldRef()?.name == headerFieldName
                    } == true
                }
                if (headerFieldName != null && initMethod != null) {
                    val store = initMethod.instructions.firstOrNull {
                        it.opcode == Opcode.IPUT_OBJECT && it.igFieldRef()?.name == headerFieldName
                    }
                    if (store != null) {
                        val reg = (store as TwoRegisterInstruction).registerA
                        initMethod.addInstructions(
                            store.location.index,
                            "invoke-static/range { v$reg .. v$reg }, $NETWORK_FEED_CLASS->setFollowingHeader(Ljava/util/Map;)V",
                        )
                    }
                }
            }
        }
    }
}

// ── 42. Hide Home Feed Completely ────────────────────────────────────────────

@Suppress("unused")
val hideHomeFeedPatch = bytecodePatch(
    name = "Hide Home feed completely",
    description = "Blocks Home timeline loading at the network layer for distraction-free use. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_HOME_FEED)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 43. Hide Reels Inside Home Feed ──────────────────────────────────────────

@Suppress("unused")
val hideReelsInFeedPatch = bytecodePatch(
    name = "Hide Reels cards inside Home feed",
    description = "Filters inline Reels suggestion shelves out of Home while leaving the Reels tab intact. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_REELS_IN_FEED)
        ensureFeedItemJsonFilterHook()
    }
}

// ── 44. Hide Explore Recommendation Grid ─────────────────────────────────────

@Suppress("unused")
val hideExploreGridPatch = bytecodePatch(
    name = "Hide Explore recommendation grid",
    description = "Blocks the algorithmic Explore grid while keeping Search fully functional. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_EXPLORE_GRID)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 45. Hide Stories Tray on Home ────────────────────────────────────────────

@Suppress("unused")
val hideStoriesTrayPatch = bytecodePatch(
    name = "Hide Stories tray on Home",
    description = "Suppresses the top Stories row on Home for minimalist browsing. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_STORIES_TRAY)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 46. Hide Suggested Stories in Tray ───────────────────────────────────────

@Suppress("unused")
val hideSuggestedStoriesPatch = bytecodePatch(
    name = "Hide suggested stories in tray",
    description = "Filters recommended non-followed story tiles out of the Stories tray. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_SUGGESTED_STORIES)
        ensureFeedItemJsonFilterHook()
    }
}

// ── 47. Hide Comments Everywhere ─────────────────────────────────────────────

@Suppress("unused")
val hideCommentsEverywherePatch = bytecodePatch(
    name = "Hide comments everywhere",
    description = "Hides comment buttons on Feed and Reels and blocks opening the comment bottom sheet. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_COMMENTS_EVERYWHERE)

        // 1) Block opening comment sheet
        Fingerprint(
            returnType = "V",
            strings = listOf("launchCommentThreadMvvmBottomsheetFragment"),
        ).methodOrNull?.igReturnVoidIf(NETWORK_FEED_CLASS, "shouldHideComments")

        // 2) Clear isCommentsEnabled / shouldShowCommentCountInUfi on Feed UFI state builders
        val ufiToStr = Fingerprint(
            name = "toString",
            strings = listOf(", isCommentsEnabled=", ", shouldShowCommentCountInUfi="),
        ).matchOrNull()
        if (ufiToStr != null) {
            val stateType = ufiToStr.classDef.type
            val code = ufiToStr.method.instructions.toList()
            fun fieldAfter(label: String): FieldReference? {
                val at = code.indexOfFirst { it.igStringRef() == label }
                if (at < 0) return null
                val append = (at until code.size).firstOrNull {
                    code[it].igMethodRef()?.let { r -> r.name == "append" && r.parameterTypes.firstOrNull()?.toString() == "Z" } == true
                } ?: return null
                val appendInsn = code[append]
                var reg = when (appendInsn) {
                    is FiveRegisterInstruction -> appendInsn.registerD
                    is com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction -> appendInsn.startRegister + 1
                    else -> return null
                }
                for (i in append - 1 downTo 0) {
                    val ins = code[i]
                    if ((ins as? OneRegisterInstruction)?.registerA != reg) continue
                    when (ins.opcode) {
                        Opcode.MOVE, Opcode.MOVE_FROM16, Opcode.MOVE_16 -> reg = (ins as TwoRegisterInstruction).registerB
                        Opcode.IGET_BOOLEAN -> return ins.igFieldRef()
                        else -> break
                    }
                }
                return null
            }
            val commentsEnabled = fieldAfter(", isCommentsEnabled=")
            val commentCount = fieldAfter(", shouldShowCommentCountInUfi=")
            if (commentsEnabled != null && commentCount != null) {
                classDefForEach { cls ->
                    val hits = cls.methods.filter { m ->
                        m.returnType == stateType && m.implementation?.instructions?.any {
                            it.opcode == Opcode.NEW_INSTANCE &&
                                ((it as? ReferenceInstruction)?.reference as? TypeReference)?.type == stateType
                        } == true
                    }
                    if (hits.isEmpty()) return@classDefForEach
                    val mutCls = mutableClassDefBy(cls)
                    for (found in hits) {
                        val m = mutCls.methods.first {
                            it.name == found.name && it.parameterTypes == found.parameterTypes && it.returnType == found.returnType
                        }
                        if (m.igLocalCount() < 2) continue
                        m.instructions.filter { it.opcode == Opcode.RETURN_OBJECT }.reversed().forEach { ret ->
                            val reg = (ret as OneRegisterInstruction).registerA
                            val tmp = if (reg == 0) 1 else 0
                            val obj = if (reg > 15) 1 else reg
                            val copy = if (reg > 15) "move-object/from16 v$obj, v$reg\n" else ""
                            val at = ret.location.index
                            m.replaceInstruction(at, "invoke-static { }, $NETWORK_FEED_CLASS->shouldHideComments()Z")
                            m.addInstructionsWithLabels(
                                at + 1,
                                """
                                    move-result v$tmp
                                    if-eqz v$tmp, :ig_keep_comments
                                    ${copy}if-eqz v$obj, :ig_keep_comments
                                    const/4 v$tmp, 0x0
                                    iput-boolean v$tmp, v$obj, $commentsEnabled
                                    iput-boolean v$tmp, v$obj, $commentCount
                                    :ig_keep_comments
                                    return-object v$reg
                                """.trimIndent(),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── 48. Hide Like Counts ─────────────────────────────────────────────────────

@Suppress("unused")
val hideLikeCountsPatch = bytecodePatch(
    name = "Hide like counts",
    description = "Hides public like counters across posts using Pando LiveTreeJNI model interception. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_FEED)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_LIKE_COUNTS)
        ensurePandoBooleanHook()
    }
}
