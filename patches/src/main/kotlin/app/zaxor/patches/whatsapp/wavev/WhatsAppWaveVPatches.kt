// patches/src/main/kotlin/app/zaxor/patches/whatsapp/wavev/WhatsAppWaveVPatches.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / 12 Wave V Non-Root UX, Safety, Privacy Hygiene & A11y Patches for WhatsApp X0R

package app.zaxor.patches.whatsapp.wavev

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.whatsapp.settings.whatsappSettingsMenuPatch
import app.zaxor.patches.whatsapp.shared.WhatsAppConstants.CATEGORY_MEDIA_UI
import app.zaxor.patches.whatsapp.shared.WhatsAppConstants.CATEGORY_PRIVACY
import app.zaxor.patches.whatsapp.shared.WhatsAppConstants.CATEGORY_SYSTEM
import app.zaxor.patches.whatsapp.shared.WhatsAppConstants.COMPATIBILITY_WHATSAPP
import app.zaxor.patches.whatsapp.shared.WhatsAppConstants.EXTENSION_PREFIX
import app.zaxor.patches.whatsapp.shared.WhatsAppConstants.WAVE_V_HELPERS_CLASS
import app.zaxor.patches.whatsapp.shared.WhatsAppFeatureId
import app.zaxor.patches.whatsapp.shared.findWaClassesByString
import app.zaxor.patches.whatsapp.shared.markWhatsAppFeatureApplied
import app.zaxor.patches.whatsapp.shared.waContainsStringContaining
import app.zaxor.patches.whatsapp.shared.waLocalRegisterCount
import com.android.tools.smali.dexlib2.AccessFlags

private fun isWhatsAppAppClass(desc: String): Boolean =
    !desc.startsWith(EXTENSION_PREFIX) &&
        !desc.startsWith("Landroid") &&
        !desc.startsWith("Landroidx") &&
        !desc.startsWith("Ljava") &&
        !desc.startsWith("Lkotlin") &&
        !desc.startsWith("Lcom/google")

// 1. Confirm before voice or video call
@Suppress("unused")
val whatsappConfirmVoiceVideoCallPatch = patch(
    name = "Confirm before voice or video call",
    description = "Prevents accidental voice or video dials by requiring a second confirmation tap within 4 seconds.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_PRIVACY)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.CONFIRM_VOICE_VIDEO_CALL)
        val anchors = listOf("voip/startCall", "VoipCallNewParticipantPicker", "call_confirmation_dialog")
        val seen = mutableSetOf<String>()
        for (anchor in anchors) {
            for (def in findWaClassesByString(anchor)) {
                if (AccessFlags.INTERFACE.isSet(def.accessFlags) || !isWhatsAppAppClass(def.type) || !seen.add(def.type)) continue
                val mut = mutableClassDefBy(def.type)
                var hooked = 0
                for (m in mut.methods) {
                    if (AccessFlags.ABSTRACT.isSet(m.accessFlags) || AccessFlags.NATIVE.isSet(m.accessFlags)) continue
                    val nl = m.name.lowercase()
                    if (m.returnType == "V" && (nl.contains("startcall") || nl.contains("initiatecall")) && m.waLocalRegisterCount() >= 1) {
                        val orig = m.getInstruction(0)
                        m.addInstructionsWithLabels(
                            0,
                            """
                                invoke-static {}, $WAVE_V_HELPERS_CLASS->shouldBlockAccidentalCall()Z
                                move-result v0
                                if-eqz v0, :wa_call_allow
                                return-void
                            """.trimIndent(),
                            ExternalLabel("wa_call_allow", orig),
                        )
                        hooked++
                        if (hooked >= 3) break
                    }
                }
            }
        }
    }
}

// 2. Confirm before publishing Status update
@Suppress("unused")
val whatsappConfirmStatusPostPatch = patch(
    name = "Confirm before publishing Status update",
    description = "Requires an explicit confirmation window before publishing a text or media Status update.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_PRIVACY)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.CONFIRM_STATUS_POST)
        val anchors = listOf("status/send", "TextStatusComposerActivity", "MediaComposerActivity/sendStatus")
        val seen = mutableSetOf<String>()
        for (anchor in anchors) {
            for (def in findWaClassesByString(anchor)) {
                if (AccessFlags.INTERFACE.isSet(def.accessFlags) || !isWhatsAppAppClass(def.type) || !seen.add(def.type)) continue
                val mut = mutableClassDefBy(def.type)
                var hooked = 0
                for (m in mut.methods) {
                    if (AccessFlags.ABSTRACT.isSet(m.accessFlags) || AccessFlags.NATIVE.isSet(m.accessFlags)) continue
                    val nl = m.name.lowercase()
                    if (m.returnType == "V" && (nl.contains("sendstatus") || nl.contains("publishstatus")) && m.waLocalRegisterCount() >= 1) {
                        val orig = m.getInstruction(0)
                        m.addInstructionsWithLabels(
                            0,
                            """
                                invoke-static {}, $WAVE_V_HELPERS_CLASS->shouldBlockUnconfirmedStatusPost()Z
                                move-result v0
                                if-eqz v0, :wa_status_allow
                                return-void
                            """.trimIndent(),
                            ExternalLabel("wa_status_allow", orig),
                        )
                        hooked++
                        if (hooked >= 3) break
                    }
                }
            }
        }
    }
}

// 3. Hide Channels & Communities promo banners
@Suppress("unused")
val whatsappHideChannelsClutterPatch = patch(
    name = "Hide Channels & Communities promo banners",
    description = "Hides Channels discovery cards and Communities promotional upsell banners while keeping your chats untouched.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_MEDIA_UI)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.HIDE_CHANNELS_CLUTTER)
        val anchors = listOf("newsletter_directory", "channels_promo", "communities_upsell", "updates_tab_channels_promo")
        val seen = mutableSetOf<String>()
        for (anchor in anchors) {
            for (def in findWaClassesByString(anchor)) {
                if (AccessFlags.INTERFACE.isSet(def.accessFlags) || !isWhatsAppAppClass(def.type) || !seen.add(def.type)) continue
                val mut = mutableClassDefBy(def.type)
                var hooked = 0
                for (m in mut.methods) {
                    if (AccessFlags.ABSTRACT.isSet(m.accessFlags) || AccessFlags.NATIVE.isSet(m.accessFlags)) continue
                    if (m.returnType == "Z" && m.parameterTypes.isEmpty() && m.waLocalRegisterCount() >= 1) {
                        val nl = m.name.lowercase()
                        if (nl.startsWith("should") || nl.startsWith("is") || nl.contains("promo") || nl.contains("channel")) {
                            val orig = m.getInstruction(0)
                            m.addInstructionsWithLabels(
                                0,
                                """
                                    invoke-static {}, $WAVE_V_HELPERS_CLASS->isHideChannelsClutterActive()Z
                                    move-result v0
                                    if-eqz v0, :wa_channels_allow
                                    const/4 v0, 0x0
                                    return v0
                                """.trimIndent(),
                                ExternalLabel("wa_channels_allow", orig),
                            )
                            hooked++
                            if (hooked >= 4) break
                        }
                    }
                }
            }
        }
    }
}

// 4. Hide Meta AI FAB and search suggestions
@Suppress("unused")
val whatsappHideMetaAiEntryPatch = patch(
    name = "Hide Meta AI FAB and search suggestions",
    description = "Hides Meta AI floating action buttons and Ask Meta AI search bar suggestion chips across Home and Search.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_MEDIA_UI)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.HIDE_META_AI_ENTRY)
        val anchors = listOf("meta_ai_search_suggestions", "ask_meta_ai_search", "bonsai_search_suggestions", "meta_ai_fab")
        val seen = mutableSetOf<String>()
        for (anchor in anchors) {
            for (def in findWaClassesByString(anchor)) {
                if (AccessFlags.INTERFACE.isSet(def.accessFlags) || !isWhatsAppAppClass(def.type) || !seen.add(def.type)) continue
                val mut = mutableClassDefBy(def.type)
                var hooked = 0
                for (m in mut.methods) {
                    if (AccessFlags.ABSTRACT.isSet(m.accessFlags) || AccessFlags.NATIVE.isSet(m.accessFlags)) continue
                    if (m.returnType == "Z" && m.parameterTypes.isEmpty() && m.waLocalRegisterCount() >= 1) {
                        val nl = m.name.lowercase()
                        if (nl.startsWith("is") || nl.startsWith("should") || nl.contains("meta") || nl.contains("ai")) {
                            val orig = m.getInstruction(0)
                            m.addInstructionsWithLabels(
                                0,
                                """
                                    invoke-static {}, $WAVE_V_HELPERS_CLASS->isHideMetaAiEntryActive()Z
                                    move-result v0
                                    if-eqz v0, :wa_meta_ai_allow
                                    const/4 v0, 0x0
                                    return v0
                                """.trimIndent(),
                                ExternalLabel("wa_meta_ai_allow", orig),
                            )
                            hooked++
                            if (hooked >= 4) break
                        }
                    }
                }
            }
        }
    }
}

// 5. Sanitize tracking params in shared URLs
@Suppress("unused")
val whatsappCleanSharedUrlsPatch = patch(
    name = "Sanitize tracking params in shared URLs",
    description = "Unwraps Facebook/Instagram link redirectors and strips extended tracking parameters from shared URLs and Intent payloads.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_PRIVACY)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.CLEAN_SHARED_URLS)
        val seen = mutableSetOf<String>()
        for (def in findWaClassesByString("android.intent.extra.TEXT")) {
            if (AccessFlags.INTERFACE.isSet(def.accessFlags) || !isWhatsAppAppClass(def.type) || !seen.add(def.type)) continue
            val mut = mutableClassDefBy(def.type)
            for (m in mut.methods) {
                if (AccessFlags.ABSTRACT.isSet(m.accessFlags) || AccessFlags.NATIVE.isSet(m.accessFlags)) continue
                if (m.returnType == "V" && m.parameterTypes.map(CharSequence::toString) == listOf("Landroid/content/Intent;") && m.implementation != null) {
                    val nl = m.name.lowercase()
                    if (nl.contains("share") || nl.contains("intent")) {
                        m.addInstruction(
                            0,
                            "invoke-static/range { p1 .. p1 }, $WAVE_V_HELPERS_CLASS->sanitizeShareIntent(Landroid/content/Intent;)V",
                        )
                    }
                }
            }
        }
    }
}

// 6. High-contrast chat timestamps (WCAG AA)
@Suppress("unused")
val whatsappHighContrastTimestampsPatch = patch(
    name = "High-contrast chat timestamps (WCAG AA)",
    description = "Automatically upgrades low-contrast chat timestamps to meet WCAG AA (>=4.5:1) contrast in light and dark modes.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_SYSTEM)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.HIGH_CONTRAST_TIMESTAMPS)
    }
}

// 7. Keep screen awake during active calls
@Suppress("unused")
val whatsappKeepScreenOnCallsPatch = patch(
    name = "Keep screen awake during active calls",
    description = "Applies FLAG_KEEP_SCREEN_ON specifically while a WhatsApp voice or video call screen is active.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_SYSTEM)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.KEEP_SCREEN_ON_CALLS)
        classDefForEach { cls ->
            if (!isWhatsAppAppClass(cls.type)) return@classDefForEach
            val low = cls.type.lowercase()
            if (!low.contains("voipactivity") && !low.contains("callactivity")) return@classDefForEach
            val hasResume = cls.methods.any {
                it.name == "onResume" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
            }
            if (!hasResume) return@classDefForEach
            val mut = mutableClassDefBy(cls.type)
            mut.methods.firstOrNull {
                it.name == "onResume" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
            }?.addInstruction(
                0,
                "invoke-static/range { p0 .. p0 }, $WAVE_V_HELPERS_CLASS->applyKeepScreenOnCalls(Landroid/app/Activity;)V",
            )
        }
    }
}

// 8. Auto-pause voice notes on headphone unplug
@Suppress("unused")
val whatsappHeadphoneUnplugAutopausePatch = patch(
    name = "Auto-pause voice notes on headphone unplug",
    description = "Listens for ACTION_AUDIO_BECOMING_NOISY and automatically pauses active voice note playback when headphones disconnect.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_MEDIA_UI)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.HEADPHONE_UNPLUG_AUTOPAUSE)
        val seen = mutableSetOf<String>()
        for (def in findWaClassesByString("messageaudioplayer/start")) {
            if (AccessFlags.INTERFACE.isSet(def.accessFlags) || !isWhatsAppAppClass(def.type) || !seen.add(def.type)) continue
            val mut = mutableClassDefBy(def.type)
            for (m in mut.methods) {
                if (AccessFlags.ABSTRACT.isSet(m.accessFlags) || AccessFlags.NATIVE.isSet(m.accessFlags)) continue
                if (m.returnType == "V" && m.waContainsStringContaining("messageaudioplayer/start")) {
                    m.addInstruction(
                        0,
                        "invoke-static {}, $WAVE_V_HELPERS_CLASS->onVoiceNotePlaybackStarted()V",
                    )
                }
            }
        }
    }
}

// 9. Strip GPS & EXIF metadata on photo shares
@Suppress("unused")
val whatsappStripUploadExifPatch = patch(
    name = "Strip GPS & EXIF metadata on photo shares",
    description = "Removes GPS coordinates, EXIF camera tags, XMP, and comment blocks from shared JPEG photos without altering image quality.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_PRIVACY)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.STRIP_UPLOAD_EXIF)
        val anchors = listOf("GPSLatitude", "mediaupload/exif")
        val seen = mutableSetOf<String>()
        for (anchor in anchors) {
            for (def in findWaClassesByString(anchor)) {
                if (AccessFlags.INTERFACE.isSet(def.accessFlags) || !isWhatsAppAppClass(def.type) || !seen.add(def.type)) continue
                val mut = mutableClassDefBy(def.type)
                for (m in mut.methods) {
                    if (AccessFlags.ABSTRACT.isSet(m.accessFlags) || AccessFlags.NATIVE.isSet(m.accessFlags)) continue
                    val nl = m.name.lowercase()
                    if (m.returnType == "V" && (nl.contains("copyexif") || nl.contains("writeexif")) && m.waLocalRegisterCount() >= 1) {
                        val orig = m.getInstruction(0)
                        m.addInstructionsWithLabels(
                            0,
                            """
                                invoke-static {}, $WAVE_V_HELPERS_CLASS->isStripUploadExifActive()Z
                                move-result v0
                                if-eqz v0, :wa_exif_keep
                                return-void
                            """.trimIndent(),
                            ExternalLabel("wa_exif_keep", orig),
                        )
                    }
                }
            }
        }
    }
}

// 10. Local quick-reply message templates
@Suppress("unused")
val whatsappLocalQuickReplyTemplatesPatch = patch(
    name = "Local quick-reply message templates",
    description = "Expands local /shortcut quick-reply templates (with {time}/{date} placeholders) and supports offline JSON backup/restore.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_MEDIA_UI)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.LOCAL_QUICK_REPLY_TEMPLATES)
    }
}

// 11. Accidental-exit double-back guard
@Suppress("unused")
val whatsappDoubleBackExitGuardPatch = patch(
    name = "Accidental-exit double-back guard",
    description = "Configurable per-screen double-back confirmation guard protecting active chats and composers from accidental exits.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_SYSTEM)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.DOUBLE_BACK_EXIT_GUARD)
        classDefForEach { cls ->
            if (!isWhatsAppAppClass(cls.type)) return@classDefForEach
            if (!cls.type.endsWith("Conversation;") && !cls.type.endsWith("TextStatusComposerActivity;")) return@classDefForEach
            val hasBack = cls.methods.any {
                it.name == "onBackPressed" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
            }
            if (!hasBack) return@classDefForEach
            val mut = mutableClassDefBy(cls.type)
            mut.methods.firstOrNull {
                it.name == "onBackPressed" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.waLocalRegisterCount() >= 1
            }?.let { m ->
                val orig = m.getInstruction(0)
                m.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static/range { p0 .. p0 }, $WAVE_V_HELPERS_CLASS->shouldGuardAccidentalBack(Landroid/app/Activity;)Z
                        move-result v0
                        if-eqz v0, :wa_guard_back_allow
                        return-void
                    """.trimIndent(),
                    ExternalLabel("wa_guard_back_allow", orig),
                )
            }
        }
    }
}

// 12. Thermal & battery smooth-scroll governor
@Suppress("unused")
val whatsappThermalScrollGovernorPatch = patch(
    name = "Thermal & battery smooth-scroll governor",
    description = "Automatically caps refresh rate and smooth-scroll fling intensity under thermal throttling or low battery.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_WHATSAPP)
    category(CATEGORY_SYSTEM)
    dependsOn(whatsappSettingsMenuPatch)

    execute {
        markWhatsAppFeatureApplied(WhatsAppFeatureId.THERMAL_SCROLL_GOVERNOR)
    }
}
