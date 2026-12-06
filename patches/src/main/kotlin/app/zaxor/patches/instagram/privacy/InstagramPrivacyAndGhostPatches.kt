// patches/src/main/kotlin/app/zaxor/patches/instagram/privacy/InstagramPrivacyAndGhostPatches.kt
// Kotlin / Morphe Patcher 2.7 / 18 Privacy & Ghost Mode patches for Instagram X0R

package app.zaxor.patches.instagram.privacy

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_PRIVACY
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramConstants.PRIVACY_DM_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.USER_SESSION
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensureShareLinksHook
import app.zaxor.patches.instagram.shared.ensureStorySwipeUpHook
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.igBranchesToEntry
import app.zaxor.patches.instagram.shared.igLoadsString
import app.zaxor.patches.instagram.shared.igLocalCount
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igParamPReg
import app.zaxor.patches.instagram.shared.igRegisterList
import app.zaxor.patches.instagram.shared.igReturnNullIf
import app.zaxor.patches.instagram.shared.igReturnStringIf
import app.zaxor.patches.instagram.shared.igReturnVoidIf
import app.zaxor.patches.instagram.shared.igRunState
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction

private const val TEXT = "Ljava/lang/String;"
private const val SET_WINDOW_FLAGS = "Landroid/view/Window;->setFlags(II)V"
private const val ADD_WINDOW_FLAGS = "Landroid/view/Window;->addFlags(I)V"

// ── 13. View Stories Anonymously ─────────────────────────────────────────────

@Suppress("unused")
val ghostStoriesPatch = bytecodePatch(
    name = "View stories anonymously",
    description = "Blocks story seen-state requests and reels_tray view telemetry so you never appear in viewer lists. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.GHOST_STORIES)
        ensureTigonNetworkBlockedHook()

        val stateType = Fingerprint(strings = listOf("media/seen/?reel=%s&live_vod=0")).classDefOrNull?.type
        val storeCls = Fingerprint(strings = listOf("PendingReelSeenStateStore.deserializeFromDisk")).classDefOrNull
        if (stateType != null && storeCls != null) {
            val send = storeCls.methods.singleOrNull {
                it.returnType == "V" && it.parameterTypes.map(Any::toString) == listOf(stateType)
            }
            if (send != null) {
                mutableClassDefBy(storeCls).methods.first {
                    it.name == send.name && it.parameterTypes == send.parameterTypes
                }.igReturnVoidIf(PRIVACY_DM_CLASS, "isStorySeenHidden")
            }
        }
        Fingerprint(
            returnType = TEXT,
            parameters = listOf("Ljava/util/Map;"),
            strings = listOf("reel_media_owner_id", "reel_media_creation_seen_at"),
        ).methodOrNull?.igReturnStringIf(PRIVACY_DM_CLASS, "isStorySeenHidden", "[]")
    }
}

// ── 14. View Live Streams Anonymously ────────────────────────────────────────

@Suppress("unused")
val ghostLivePatch = bytecodePatch(
    name = "View live streams anonymously",
    description = "Blocks live viewer heartbeat and join beacons at the Tigon layer when watching broadcasts. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.GHOST_LIVE)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 15. Hide DM Read Receipts (with Local Unread Sync) ───────────────────────

@Suppress("unused")
val ghostDmSeenPatch = bytecodePatch(
    name = "Hide DM read receipts",
    description = "Blocks outbound IGDirectItemSeenMutation receipts while locally reconciling unread state so chats still look read on your screen. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.GHOST_DM_SEEN)
        val state = igRunState()
        if (!state.dmSeenHooked) {
            state.dmSeenHooked = true

            // 1) Intercept IGDirectItemSeenMutation sender & complete queued callback locally
            val receipt = Fingerprint(
                returnType = "V",
                strings = listOf("IGDirectItemSeenMutation", "xig_direct_item_seen"),
                custom = { m, _ -> !AccessFlags.STATIC.isSet(m.accessFlags) && m.parameterTypes.size == 3 },
            ).methodOrNull
            if (receipt != null && receipt.igLocalCount() >= 2 && receipt.parameterTypes[1].toString().startsWith("L")) {
                val cbCls = classDefByOrNull(receipt.parameterTypes[1].toString())
                val done = cbCls?.methods?.singleOrNull {
                    it.returnType == "V" &&
                        !AccessFlags.STATIC.isSet(it.accessFlags) &&
                        !AccessFlags.PRIVATE.isSet(it.accessFlags) &&
                        !AccessFlags.CONSTRUCTOR.isSet(it.accessFlags) &&
                        it.parameterTypes.size == 2 &&
                        it.parameterTypes[0].toString() !in setOf("J", "D") &&
                        it.parameterTypes[1].toString() == TEXT
                }
                if (done != null) {
                    val cbParamP = receipt.igParamPReg(1)
                    val doneDesc = "${done.definingClass}->${done.name}(${done.parameterTypes.joinToString("")})V"
                    val isIface = AccessFlags.INTERFACE.isSet(cbCls.accessFlags)
                    val invokeOp = if (isIface) "invoke-interface" else "invoke-virtual"
                    receipt.addInstructionsWithLabels(
                        0,
                        """
                            invoke-static { }, $PRIVACY_DM_CLASS->isDmSeenHidden()Z
                            move-result v0
                            if-eqz v0, :ig_send_seen
                            move-object/from16 v0, p$cbParamP
                            if-eqz v0, :ig_skip_cb
                            const/4 v1, 0x0
                            $invokeOp { v0, v1, v1 }, $doneDesc
                            :ig_skip_cb
                            return-void
                        """.trimIndent(),
                        ExternalLabel("ig_send_seen", receipt.getInstruction(0)),
                    )
                } else {
                    receipt.igReturnVoidIf(PRIVACY_DM_CLASS, "isDmSeenHidden")
                }
            }

            // 2) Record locally read message IDs at "mark_thread_seen-"
            val queued = Fingerprint(
                returnType = "V",
                strings = listOf("mark_thread_seen-"),
                custom = { m, _ -> AccessFlags.STATIC.isSet(m.accessFlags) },
            ).methodOrNull
            if (queued != null && queued.igLocalCount() >= 1) {
                val strIndices = queued.parameterTypes.indices.filter { queued.parameterTypes[it].toString() == TEXT }
                val targetIndices = if (strIndices == listOf(2, 3, 4)) listOf(3) else strIndices
                val calls = targetIndices.joinToString("\n") { idx ->
                    val p = queued.igParamPReg(idx)
                    "invoke-static/range { p$p .. p$p }, $PRIVACY_DM_CLASS->rememberSeenItem(Ljava/lang/String;)V"
                }
                if (calls.isNotEmpty()) {
                    queued.addInstructionsWithLabels(
                        0,
                        """
                            invoke-static { }, $PRIVACY_DM_CLASS->isDmSeenHidden()Z
                            move-result v0
                            if-eqz v0, :ig_queue_seen
                            $calls
                        """.trimIndent(),
                        ExternalLabel("ig_queue_seen", queued.getInstruction(0)),
                    )
                }
            }

            // 3) Reconcile inbox unread state locally via ChatUnreadAnswerFingerprint
            val unread = Fingerprint(
                returnType = "Z",
                parameters = listOf(USER_SESSION),
                custom = { m, _ ->
                    var flags = 0
                    var checks = 0
                    for (ins in m.implementation?.instructions ?: return@Fingerprint false) {
                        val ref = ins.igMethodRef() ?: continue
                        if (ref.definingClass != m.definingClass || ref.returnType != "Z") continue
                        if (ref.parameterTypes.isEmpty()) flags++
                        else if (ref.parameterTypes.map(Any::toString) == listOf(TEXT, TEXT, TEXT)) checks++
                    }
                    flags >= 1 && checks == 1
                },
            ).methodOrNull
            if (unread != null) {
                val seenCheckRef = unread.instructions.mapNotNull { it.igMethodRef() }
                    .singleOrNull {
                        it.definingClass == unread.definingClass && it.returnType == "Z" &&
                            it.parameterTypes.map(Any::toString) == listOf(TEXT, TEXT, TEXT)
                    }
                if (seenCheckRef != null) {
                    val seenMethod = mutableClassDefBy(unread.definingClass).methods.singleOrNull {
                        it.name == seenCheckRef.name && it.returnType == "Z" &&
                            it.parameterTypes.map(Any::toString) == listOf(TEXT, TEXT, TEXT)
                    }
                    if (seenMethod != null && seenMethod.igLocalCount() >= 1) {
                        val msgIdP = seenMethod.igParamPReg(1)
                        seenMethod.addInstructionsWithLabels(
                            0,
                            """
                                invoke-static/range { p$msgIdP .. p$msgIdP }, $PRIVACY_DM_CLASS->isItemSeenLocally(Ljava/lang/String;)Z
                                move-result v0
                                if-eqz v0, :ig_orig_seen
                                const/4 v0, 0x1
                                return v0
                            """.trimIndent(),
                            ExternalLabel("ig_orig_seen", seenMethod.getInstruction(0)),
                        )
                    }
                }
            }
        }
    }
}

// ── 16. Auto-Mark DM Read After Reply ────────────────────────────────────────

@Suppress("unused")
val markReadAfterReplyPatch = bytecodePatch(
    name = "Auto-mark DM read after reply",
    description = "Automatically flushes the held read state once you send a reply inside a thread while Ghost DM Seen is enabled. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch, ghostDmSeenPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.MARK_READ_AFTER_REPLY)
        Fingerprint(
            strings = listOf("DirectThreadFragment.sendTextMessage"),
        ).methodOrNull?.addInstructions(
            0,
            "invoke-static { }, $PRIVACY_DM_CLASS->onDmReplySent()V",
        )
    }
}

// ── 17. Hide Typing Indicator ────────────────────────────────────────────────

@Suppress("unused")
val ghostTypingPatch = bytecodePatch(
    name = "Hide typing indicator",
    description = "Blocks outbound MQTT indicate_activity packets so typing status is never shown to recipients. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.GHOST_TYPING)
        Fingerprint(
            returnType = "V",
            strings = listOf("indicate_activity"),
        ).methodOrNull?.igReturnVoidIf(PRIVACY_DM_CLASS, "isTypingHidden")
    }
}

// ── 18. Hide Active Online Status ────────────────────────────────────────────

@Suppress("unused")
val ghostOnlineStatusPatch = bytecodePatch(
    name = "Hide active online status",
    description = "Suppresses presence heartbeat endpoints so your active green dot stays hidden. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.GHOST_ONLINE_STATUS)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 19. View Instants (QuickSnaps) Anonymously ───────────────────────────────

@Suppress("unused")
val ghostInstantsPatch = bytecodePatch(
    name = "View Instants anonymously",
    description = "Blocks IGQuickSnapUpdateSeenStateMutation so watching a friend's Instant never marks it as seen. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.GHOST_INSTANTS)
        Fingerprint(
            returnType = "Ljava/lang/Object;",
            strings = listOf("IGQuickSnapUpdateSeenStateMutation"),
        ).methodOrNull?.igReturnNullIf(PRIVACY_DM_CLASS, "isInstantsSeenHidden")
    }
}

// ── 20. View Disappearing DM Media Anonymously ───────────────────────────────

@Suppress("unused")
val ghostDmVisualMediaPatch = bytecodePatch(
    name = "View disappearing DM media anonymously",
    description = "Blocks visual-item seen and replay beacons for View Once / disappearing chat photos and videos. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.GHOST_DM_VISUAL_MEDIA)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 21. Don't Send Feed & Reels Watch History ────────────────────────────────

@Suppress("unused")
val ghostFeedHistoryPatch = bytecodePatch(
    name = "Block feed and Reels watch history",
    description = "Drops feed and Reels watch-duration impression beacons at the Tigon layer. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.GHOST_FEED_HISTORY)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 22. Block Screenshot & Screen-Recording Detection ────────────────────────

@Suppress("unused")
val blockScreenshotDetectionPatch = bytecodePatch(
    name = "Block screenshot and recording detection",
    description = "Disables both content-observer and folder-observer screenshot detectors so senders are never notified. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.BLOCK_SCREENSHOT_DETECTION)
        val state = igRunState()
        if (state.screenshotDetectorsHooked) return@execute
        state.screenshotDetectorsHooked = true

        val sessions = ArrayList<Method>()
        val reports = ArrayList<Method>()
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.igLoadsString("ScreenshotDetectorByContent") && m.igLoadsString("Started new screenshot session")) {
                    sessions += m
                }
                if (m.returnType == "V" && AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.parameterTypes.map(Any::toString).takeLast(2) == listOf(TEXT, "Ljava/util/List;") &&
                    m.igLoadsString("Reporting screenshot: %s -> %s")
                ) {
                    reports += m
                }
            }
        }
        sessions.singleOrNull()?.let { sess ->
            val handoff = classDefBy(sess.definingClass).methods.singleOrNull {
                it.returnType == "V" && !AccessFlags.STATIC.isSet(it.accessFlags) && it.implementation != null &&
                    it.parameterTypes.map(Any::toString) == listOf("J", TEXT, "Ljava/util/List;")
            }
            if (handoff != null) {
                val mut = mutableClassDefBy(handoff.definingClass).methods.single {
                    it.name == handoff.name && it.returnType == handoff.returnType && it.parameterTypes == handoff.parameterTypes
                }
                if (!mut.igBranchesToEntry() && mut.igLocalCount() >= 1) {
                    mut.igReturnVoidIf(PRIVACY_DM_CLASS, "isScreenshotHidden")
                }
            }
        }
        reports.singleOrNull()?.let { rep ->
            val mut = mutableClassDefBy(rep.definingClass).methods.single {
                it.name == rep.name && it.returnType == rep.returnType && it.parameterTypes == rep.parameterTypes
            }
            if (!mut.igBranchesToEntry() && mut.igLocalCount() >= 1) {
                mut.igReturnVoidIf(PRIVACY_DM_CLASS, "isScreenshotHidden")
            }
        }
    }
}

// ── 23. Allow Screenshots Everywhere (Conflict-Safe FLAG_SECURE Router) ──────

@Suppress("unused")
val allowScreenshotsPatch = bytecodePatch(
    name = "Allow screenshots everywhere",
    description = "Routes Window.setFlags/addFlags and Instagram's secure-window helper to strip FLAG_SECURE on disappearing media (auto-yields to App Lock Recents shield). [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.ALLOW_SCREENSHOTS)
        val state = igRunState()
        if (state.secureWindowHooked) return@execute
        state.secureWindowHooked = true

        // Locate Instagram's secure-window helper before rewriting setFlags
        var helperMethod: Method? = null
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.returnType == "V" && !AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.parameterTypes.map(Any::toString) == listOf("Landroid/view/Window;", TEXT)
                ) {
                    val insns = m.implementation?.instructions ?: continue
                    var setsFlags = false
                    var hasSecure = false
                    for (ins in insns) {
                        if (ins.igMethodRef()?.toString() == SET_WINDOW_FLAGS) setsFlags = true
                        if ((ins as? WideLiteralInstruction)?.wideLiteral == 0x2000L) hasSecure = true
                    }
                    if (setsFlags && hasSecure && helperMethod == null) {
                        helperMethod = m
                    }
                }
            }
        }

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = cls.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    ins.opcode != Opcode.INVOKE_SUPER && ins.opcode != Opcode.INVOKE_SUPER_RANGE &&
                        ins.igMethodRef()?.toString().let {
                            it == SET_WINDOW_FLAGS || it == ADD_WINDOW_FLAGS
                        }
                } == true
            }
            if (!hits) return@classDefForEach
            mutableClassDefBy(cls).methods.forEach { m ->
                val code = m.implementation?.instructions?.toList() ?: return@forEach
                code.forEachIndexed { idx, ins ->
                    if (ins.opcode == Opcode.INVOKE_SUPER || ins.opcode == Opcode.INVOKE_SUPER_RANGE) return@forEachIndexed
                    val ref = ins.igMethodRef()?.toString() ?: return@forEachIndexed
                    val target = when (ref) {
                        SET_WINDOW_FLAGS -> "$PRIVACY_DM_CLASS->setWindowFlags(Landroid/view/Window;II)V"
                        ADD_WINDOW_FLAGS -> "$PRIVACY_DM_CLASS->addWindowFlags(Landroid/view/Window;I)V"
                        else -> return@forEachIndexed
                    }
                    val isRange = ins.opcode.name.endsWith("_RANGE")
                    m.replaceInstruction(
                        idx,
                        "invoke-static${if (isRange) "/range" else ""} { ${ins.igRegisterList()} }, $target",
                    )
                }
            }
        }

        helperMethod?.let { found ->
            val mut = mutableClassDefBy(found.definingClass).methods.single {
                it.name == found.name && it.returnType == found.returnType && it.parameterTypes == found.parameterTypes
            }
            if (!mut.igBranchesToEntry() && mut.igLocalCount() >= 1) {
                mut.igReturnVoidIf(PRIVACY_DM_CLASS, "shouldLiftScreenshotBlock")
            }
        }
    }
}

// ── 24. Sanitize Sharing Links ───────────────────────────────────────────────

@Suppress("unused")
val sanitizeShareLinksPatch = bytecodePatch(
    name = "Sanitize sharing links",
    description = "Strips tracking parameters (igsh, igshid, utm_*, fbclid, si) from copied and shared Instagram links while preserving img_index and comment_id. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.SANITIZE_SHARE_LINKS)
        ensureShareLinksHook()
    }
}

// ── 25. Custom Sharing Domain ────────────────────────────────────────────────

@Suppress("unused")
val customSharingDomainPatch = bytecodePatch(
    name = "Custom sharing domain",
    description = "Rewrites copied and shared instagram.com URLs to a validated custom embed domain such as kkinstagram.com or ddinstagram.com. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.CUSTOM_SHARING_DOMAIN)
        ensureShareLinksHook()
    }
}

// ── 26. Open Links in External Browser (Hardened http/https Allowlist) ───────

private val START_ACTIVITY_TARGETS = setOf(
    "Landroid/content/Context;->startActivity(Landroid/content/Intent;)V",
    "Landroid/app/Activity;->startActivity(Landroid/content/Intent;)V",
)

@Suppress("unused")
val openLinksExternallyPatch = bytecodePatch(
    name = "Open links in external browser",
    description = "Bypasses Instagram's in-app browser, unwraps l.instagram.com redirectors with strict URI host parsing, and enforces http/https + CATEGORY_BROWSABLE. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.OPEN_LINKS_EXTERNALLY)
        ensureShareLinksHook()

        classDefForEach { cls ->
            if (!cls.type.startsWith("Lcom/instagram/")) return@classDefForEach
            val hits = cls.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ins.igMethodRef()?.toString() in START_ACTIVITY_TARGETS
                } == true
            }
            if (!hits) return@classDefForEach
            mutableClassDefBy(cls).methods.forEach { m ->
                val code = m.implementation?.instructions?.toList() ?: return@forEach
                code.forEachIndexed { idx, ins ->
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEachIndexed
                    if (ins.igMethodRef()?.toString() !in START_ACTIVITY_TARGETS) return@forEachIndexed
                    val isRange = ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE
                    m.replaceInstruction(
                        idx,
                        "invoke-static${if (isRange) "/range" else ""} { ${ins.igRegisterList()} }, $PRIVACY_DM_CLASS->startActivityChecked(Landroid/content/Context;Landroid/content/Intent;)V",
                    )
                }
            }
        }
    }
}

// ── 27. PIN App Lock & Recents Privacy Shield ────────────────────────────────

@Suppress("unused")
val appBiometricLockPatch = bytecodePatch(
    name = "PIN app lock and recents shield",
    description = "Adds non-root PBKDF2-HMAC-SHA256 PIN app lock across Instagram and the X0R Hub, brute-force lockout, and Recents FLAG_SECURE privacy shielding. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.APP_BIOMETRIC_LOCK)
    }
}

// ── 28. Per-App HTTP / SOCKS5 Proxy Router ───────────────────────────────────

@Suppress("unused")
val appProxyRouterPatch = bytecodePatch(
    name = "Per-app HTTP and SOCKS5 proxy",
    description = "Installs a non-root per-app HTTP/SOCKS5 JVM ProxySelector configurable inside Instagram X0R with automatic secret redaction in JSON backups. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_PRIVACY)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.APP_PROXY_ROUTER)
    }
}
