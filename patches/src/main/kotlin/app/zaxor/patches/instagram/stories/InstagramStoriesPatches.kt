// patches/src/main/kotlin/app/zaxor/patches/instagram/stories/InstagramStoriesPatches.kt
// Kotlin / Morphe Patcher 2.7 / 7 Stories Controls patches for Instagram X0R

package app.zaxor.patches.instagram.stories

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.APPEARANCE_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_STORIES
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramConstants.MEDIA_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.MEDIA_CLASS_IG
import app.zaxor.patches.instagram.shared.InstagramConstants.NETWORK_FEED_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.USER_CLASS_IG
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.IG_REEL_ITEM
import app.zaxor.patches.instagram.shared.ensureStoryItemMediaBridge
import app.zaxor.patches.instagram.shared.ensureStorySwipeUpHook
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.ensureUserBridges
import app.zaxor.patches.instagram.shared.igArgRegs
import app.zaxor.patches.instagram.shared.igFieldRef
import app.zaxor.patches.instagram.shared.igLoadsString
import app.zaxor.patches.instagram.shared.igLocalCount
import app.zaxor.patches.instagram.shared.igMakeClassPublic
import app.zaxor.patches.instagram.shared.igMakeFieldPublic
import app.zaxor.patches.instagram.shared.igMakeMethodPublic
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igPandoGetter
import app.zaxor.patches.instagram.shared.igReadRegs
import app.zaxor.patches.instagram.shared.igReturnVoidIf
import app.zaxor.patches.instagram.shared.igRewriteCheckedObjectBridge
import app.zaxor.patches.instagram.shared.igRewriteStaticStub
import app.zaxor.patches.instagram.shared.igStringLoadedAt
import app.zaxor.patches.instagram.shared.igStringRef
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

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
    description = "Extracts real @mentions from each Story's reel_mentions model at ReelViewerItemBinder.bindMedia, shows a clickable @N badge in the Story header, and logs @usernames locally. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_STORIES)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.STORY_MENTION_INDICATOR)
        ensureUserBridges()
        ensureStoryItemMediaBridge()

        val reelViewGroup = "Lcom/instagram/reels/viewer/common/ReelViewGroup;"
        fun com.android.tools.smali.dexlib2.iface.Method.isStringPool(): Boolean =
            AccessFlags.STATIC.isSet(accessFlags) && returnType == "Ljava/lang/String;" &&
                parameterTypes.map(Any::toString) == listOf("I")

        // 1) Wire Media -> reel_mentions and mention interface -> User bridges
        val mentionsGetter = igPandoGetter(MEDIA_CLASS_IG, "reel_mentions", "Ljava/util/List;")
        if (mentionsGetter != null && igMakeMethodPublic(mentionsGetter)) {
            igRewriteCheckedObjectBridge(
                MEDIA_CLASS, "mediaReelMentions", "Ljava/util/List;", MEDIA_CLASS_IG,
                "invoke-virtual { p0 }, $MEDIA_CLASS_IG->${mentionsGetter.name}()Ljava/util/List;",
            )
            val mentionTypes = mentionsGetter.implementation?.instructions?.toList().orEmpty()
                .filter { it.opcode == Opcode.CONST_CLASS }
                .mapNotNull { ((it as? ReferenceInstruction)?.reference as? TypeReference)?.type }
                .distinct()
            val mentionCls = mentionTypes.singleOrNull()?.let { classDefByOrNull(it) }
            val userHolder = mentionCls?.interfaces?.mapNotNull { ifaceName ->
                val iface = classDefByOrNull(ifaceName) ?: return@mapNotNull null
                if (!AccessFlags.INTERFACE.isSet(iface.accessFlags)) return@mapNotNull null
                val userGetter = iface.methods.filter { gm ->
                    gm.parameterTypes.isEmpty() && gm.returnType == USER_CLASS_IG &&
                        AccessFlags.ABSTRACT.isSet(gm.accessFlags) && !AccessFlags.STATIC.isSet(gm.accessFlags)
                }.singleOrNull() ?: return@mapNotNull null
                iface to userGetter
            }?.singleOrNull()
            if (userHolder != null) {
                val (iface, userGetter) = userHolder
                igRewriteCheckedObjectBridge(
                    MEDIA_CLASS, "storyMentionUser", "Ljava/lang/Object;", iface.type,
                    "invoke-interface { p0 }, ${iface.type}->${userGetter.name}()$USER_CLASS_IG",
                )
            }
        }

        // 2) Hook ReelViewerItemBinder.bindMedia binders (main & catch-up viewers)
        data class StoryBindHit(val cls: String, val name: String, val params: List<String>, val putIdx: Int, val pageReg: Int, val itemReg: Int, val pageType: String)
        val binds = ArrayList<StoryBindHit>()
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.isStringPool() || !m.igLoadsString("ReelViewerItemBinder.bindMedia")) continue
                val code = m.implementation?.instructions?.toList() ?: continue
                val namedAt = code.indices.firstOrNull { igStringLoadedAt(code, it) == "ReelViewerItemBinder.bindMedia" } ?: continue
                val putIdx = (namedAt + 1 until code.size).singleOrNull { i ->
                    code[i].opcode == Opcode.IPUT_OBJECT && code[i].igFieldRef()?.type == IG_REEL_ITEM
                } ?: continue
                val ins = code[putIdx] as TwoRegisterInstruction
                val pageType = code[putIdx].igFieldRef()!!.definingClass
                binds += StoryBindHit(cls.type, m.name, m.parameterTypes.map(Any::toString), putIdx, ins.registerB, ins.registerA, pageType)
            }
        }
        val pageType = binds.map { it.pageType }.distinct().singleOrNull()
        val viewField = pageType?.let { pt ->
            classDefByOrNull(pt)?.fields?.singleOrNull { !AccessFlags.STATIC.isSet(it.accessFlags) && it.type == reelViewGroup }
        }
        if (pageType != null && viewField != null) {
            igMakeClassPublic(pageType)
            igMakeFieldPublic(viewField)
            igRewriteStaticStub(
                MEDIA_CLASS, "storyPageView", listOf("Ljava/lang/Object;"), "Landroid/view/View;", 1,
                """
                    instance-of v0, p0, $pageType
                    if-eqz v0, :null_ret
                    check-cast p0, $pageType
                    iget-object v0, p0, $viewField
                    return-object v0
                    :null_ret
                    const/4 v0, 0x0
                    return-object v0
                """,
            )
            for (b in binds) {
                val mutM = mutableClassDefBy(b.cls).methods.single {
                    it.name == b.name && it.parameterTypes.map(Any::toString) == b.params
                }
                mutM.addInstructions(
                    b.putIdx + 1,
                    "invoke-static { v${b.pageReg}, v${b.itemReg} }, $MEDIA_CLASS->onStoryPageBound(Ljava/lang/Object;Ljava/lang/Object;)V",
                )
            }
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

        // Client-side ProfileHeaderBinderGroup ITEM_TYPE_REEL_TRAY row skip (clean zero-spinner removal)
        val headerBinderCls = Fingerprint(
            name = "bindView",
            strings = listOf("ProfileHeaderBinderGroup.bindView"),
            custom = { _, cls -> cls.methods.any { it.igLoadsString("ProfileHeaderBinderGroup.createView") } },
        ).classDefOrNull
        var trayEnumField: com.android.tools.smali.dexlib2.iface.reference.FieldReference? = null
        classDefForEach { cls ->
            if (trayEnumField != null || cls.superclass != "Ljava/lang/Enum;") return@classDefForEach
            val clinit = cls.methods.singleOrNull { it.name == "<clinit>" } ?: return@classDefForEach
            val code = clinit.implementation?.instructions?.toList() ?: return@classDefForEach
            val strIdx = code.indexOfFirst { it.igStringRef() == "ITEM_TYPE_REEL_TRAY" }
            if (strIdx >= 0) {
                val putIdx = (strIdx + 1 until minOf(strIdx + 12, code.size)).firstOrNull {
                    code[it].opcode == Opcode.SPUT_OBJECT && code[it].igFieldRef()?.definingClass == cls.type
                }
                if (putIdx != null) trayEnumField = code[putIdx].igFieldRef()
            }
        }
        val trayField = trayEnumField
        if (headerBinderCls != null && trayField != null) {
            for (m in mutableClassDefBy(headerBinderCls).methods) {
                val code = m.implementation?.instructions?.toList() ?: continue
                val trayIdx = code.indices.singleOrNull { i ->
                    i + 2 < code.size &&
                        code[i].opcode == Opcode.SGET_OBJECT &&
                        code[i].igFieldRef()?.toString() == trayField.toString() &&
                        code[i + 1].opcode == Opcode.IGET &&
                        (code[i + 1] as TwoRegisterInstruction).registerB == (code[i] as OneRegisterInstruction).registerA &&
                        (code[i + 1] as TwoRegisterInstruction).registerA in code[i + 2].igArgRegs() &&
                        code[i + 2].igMethodRef()?.let { r ->
                            r.returnType == "V" && r.parameterTypes.map(Any::toString) == listOf("I")
                        } == true
                } ?: continue
                val reg = (code[trayIdx] as OneRegisterInstruction).registerA
                val regDeadAfter = (trayIdx + 3 until code.size).none { reg in code[it].igReadRegs() }
                val checkReg = if (reg < 16 && regDeadAfter) {
                    reg
                } else {
                    (0 until minOf(m.igLocalCount(), 16)).firstOrNull { r ->
                        r != reg && (trayIdx + 3 until code.size).none { r in code[it].igReadRegs() }
                    } ?: -1
                }
                if (checkReg in 0..15 && trayIdx + 3 < code.size) {
                    m.replaceInstruction(trayIdx, "invoke-static { }, $NETWORK_FEED_CLASS->shouldKeepProfileHighlights()Z")
                    m.addInstructionsWithLabels(
                        trayIdx + 1,
                        """
                            move-result v$checkReg
                            if-eqz v$checkReg, :ig_skip_hl_row
                            sget-object v$reg, $trayField
                        """.trimIndent(),
                        ExternalLabel("ig_skip_hl_row", m.getInstruction(trayIdx + 3)),
                    )
                    break
                }
            }
        }
    }
}

// ── 60. Stop Story Auto-Advance ──────────────────────────────────────────────

@Suppress("unused")
val stopStoryAutoAdvancePatch = bytecodePatch(
    name = "Stop Story auto-advance",
    description = "Holds the current Story when its timer runs out instead of automatically advancing to the next slide. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_STORIES)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.STOP_STORY_AUTO_ADVANCE)

        val viewerCls = mutableClassDefByOrNull("Linstagram/features/stories/fragment/ReelViewerFragment;") ?: return@execute
        val reelItem = "Lcom/instagram/model/reels/ReelItem;"
        // Direct BRIDGE (Object)V or (ReelItem)V forwarded from a 3-insn BRIDGE (Object)V
        val target = viewerCls.methods.firstOrNull { m ->
            !AccessFlags.STATIC.isSet(m.accessFlags) && m.returnType == "V" && m.igLoadsString("userSession") && (
                (AccessFlags.BRIDGE.isSet(m.accessFlags) && m.parameterTypes.map(Any::toString) == listOf("Ljava/lang/Object;")) ||
                    (!AccessFlags.BRIDGE.isSet(m.accessFlags) && m.parameterTypes.map(Any::toString) == listOf(reelItem) &&
                        viewerCls.methods.any { br ->
                            AccessFlags.BRIDGE.isSet(br.accessFlags) &&
                                br.returnType == "V" &&
                                br.parameterTypes.map(Any::toString) == listOf("Ljava/lang/Object;") &&
                                br.implementation?.instructions?.toList()?.let { insns ->
                                    insns.size == 3 &&
                                        insns[0].opcode == Opcode.CHECK_CAST &&
                                        ((insns[0] as? ReferenceInstruction)?.reference as? TypeReference)?.type == reelItem &&
                                        insns[1].igMethodRef()?.let { r ->
                                            r.definingClass == viewerCls.type && r.name == m.name &&
                                                r.parameterTypes.map(Any::toString) == listOf(reelItem)
                                        } == true &&
                                        insns[2].opcode == Opcode.RETURN_VOID
                                } == true
                        })
                )
        }
        target?.igReturnVoidIf(APPEARANCE_CLASS, "shouldHoldStoryAdvance")
    }
}
