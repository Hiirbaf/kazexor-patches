// patches/src/main/kotlin/app/zaxor/patches/instagram/tracking/InstagramTrackingAndSystemPatches.kt
// Kotlin / Morphe Patcher 2.7 / 5 Telemetry, Crash Diagnostics, Notification Grouping & UFI patches for Instagram X0R

package app.zaxor.patches.instagram.tracking

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.resourcePatch
import app.zaxor.patches.instagram.settings.instagramSettingsMenuPatch
import app.zaxor.patches.instagram.shared.InstagramConstants.APPEARANCE_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.CATEGORY_TRACKING
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPATIBILITY_INSTAGRAM
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_FILE
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramConstants.NETWORK_FEED_CLASS
import app.zaxor.patches.instagram.shared.InstagramFeatureId
import app.zaxor.patches.instagram.shared.ensurePandoBooleanHook
import app.zaxor.patches.instagram.shared.ensureTigonNetworkBlockedHook
import app.zaxor.patches.instagram.shared.igDisableComponents
import app.zaxor.patches.instagram.shared.igLocalCount
import app.zaxor.patches.instagram.shared.igMethodRef
import app.zaxor.patches.instagram.shared.igReturnVoidIf
import app.zaxor.patches.instagram.shared.igStripPermissions
import app.zaxor.patches.instagram.shared.markInstagramFeatureApplied
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction

// ── 98. Block Analytics2, XAnalytics & AD_ID Trackers ────────────────────────

private val telemetryManifestPurgePatch = resourcePatch {
    execute {
        val blockedPerms = setOf(
            "com.google.android.gms.permission.AD_ID",
            "android.permission.ACCESS_ADSERVICES_ATTRIBUTION",
            "android.permission.ACCESS_ADSERVICES_AD_ID",
            "android.permission.ACCESS_ADSERVICES_CUSTOM_AUDIENCE",
            "android.permission.ACCESS_ADSERVICES_TOPICS",
            "com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE",
        )
        val blockedComponents = setOf(
            "com.instagram.common.analytics.fdidlite.AsyncInstagramFDIDLiteProvider",
            "com.instagram.common.analytics.phoneid.AsyncInstagramPhoneIdProvider",
            "com.instagram.contentprovider.InstallReferrerProvider",
            "com.facebook.analytics2.fabric.onefabric.FFAlarmUploadJobService",
            "com.facebook.analytics2.logger.GooglePlayUploadService",
            "com.facebook.analytics2.logger.legacy.uploader.AlarmBasedUploadService",
            "com.facebook.analytics2.logger.legacy.uploader.Analytics2UploadService",
            "com.facebook.analytics2.logger.legacy.uploader.LollipopUploadService",
            "com.facebook.analytics2.logger.service.LollipopUploadSafeService",
            "com.google.android.datatransport.runtime.backends.TransportBackendDiscovery",
            "com.google.android.datatransport.runtime.scheduling.jobscheduling.JobInfoSchedulerService",
            "com.google.android.gms.analytics.AnalyticsJobService",
            "com.google.android.gms.analytics.AnalyticsService",
            "com.meta.mfa.service.MfaCrossAppServiceImpl",
            "com.meta.trusteddevice.service.TrustedDeviceFoundationServiceImpl",
            "com.meta.wearable.acdc.sdk.service.ACDCRegistrationService",
            "com.facebook.analytics2.fabric.onefabric.OneFabricUploadAlarmReceiver",
            "com.facebook.analytics2.logger.legacy.uploader.HighPriUploadRetryReceiver",
            "com.google.android.datatransport.runtime.scheduling.jobscheduling.AlarmManagerSchedulerBroadcastReceiver",
            "com.google.android.gms.analytics.AnalyticsReceiver",
            "com.instagram.analytics.uploadscheduler.AnalyticsUploadAlarmReceiver",
            "com.instagram.common.analytics.phoneid.InstagramPhoneIdRequestReceiver",
        )
        document("AndroidManifest.xml").use { doc ->
            doc.igStripPermissions(blockedPerms)
            doc.igDisableComponents(blockedComponents)
        }
    }
}

@Suppress("unused")
val blockTelemetryTrackersPatch = bytecodePatch(
    name = "Block Analytics2 and AD_ID trackers",
    description = "Strips 6 AD_ID/AdServices permissions, disables 22 analytics/FDID/PhoneId manifest components, blocks telemetry Tigon endpoints, and structurally hooks Analytics2 uploaders (zero hardcoded obfuscated method names). [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_TRACKING)
    dependsOn(instagramSettingsMenuPatch, telemetryManifestPurgePatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.BLOCK_TELEMETRY_TRACKERS)
        ensureTigonNetworkBlockedHook()

        // Structural Analytics2 uploader hook (zero hardcoded "I7X" or LX/* types!)
        val uploaderClasses = listOf(
            "Lcom/instagram/analytics/analytics2/IgAnalytics2TaskBasedUploader;",
            "Lcom/instagram/analytics/analytics2/IGAnalytics2SimpleUploader;",
            "Lcom/facebook/analytics2/logger/legacy/uploader/PrivacyControlledUploader;",
        )
        for (clsDesc in uploaderClasses) {
            val mutCls = mutableClassDefByOrNull(clsDesc) ?: continue
            val uploadMethod = mutCls.methods.singleOrNull { m ->
                !AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.name != "<init>" &&
                    m.returnType == "V" &&
                    m.parameterTypes.size == 3 &&
                    m.parameterTypes.all { it.toString().startsWith("L") } &&
                    m.igLocalCount() >= 1
            }
            uploadMethod?.igReturnVoidIf(NETWORK_FEED_CLASS, "shouldBlockTelemetryUpload")
        }
    }
}

// ── 99. Disable Lacrima, Dumper, Flipper & Oxygen Preloads ───────────────────

private val crashDiagnosticsManifestPatch = resourcePatch {
    execute {
        val bloatComponents = setOf(
            "com.facebook.analytics.appstatelogger.AppStateBroadcastReceiver",
            "com.facebook.errorreporting.lacrima.detector.broadcast.LockScreenBroadcastReceiver",
            "com.facebook.errorreporting.lacrima.detector.broadcast.SecureShutdownBootBroadcastReceiver",
            "com.facebook.errorreporting.lacrima.detector.broadcast.MemoryDumpBroadcastReceiver",
            "com.facebook.dumper.DumperUploadService",
            "com.facebook.flipper.android.diagnostics.FlipperDiagnosticActivity",
            "com.facebook.oxygen.preloads.sdk.firstparty.settings.TosAcceptedFlag",
            "com.facebook.oxygen.preloads.sdk.firstparty.managedappcache.IsManagedAppFlag",
            "com.facebook.oxygen.preloads.sdk.firstparty.managedappcache.IsManagedAppReceiver",
            "com.facebook.oxygen.preloads.sdk.firstparty.managedappcache.IsManagedAppCacheService",
            "com.facebook.oxygen.preloads.sdk.firstparty.managedappcache.IsManagedAppCacheJobService",
            "com.instagram.leadads.activity.LeadAdsActivity",
        )
        document("AndroidManifest.xml").use { doc ->
            doc.igDisableComponents(bloatComponents)
        }
    }
}

@Suppress("unused")
val blockCrashDiagnosticsPatch = bytecodePatch(
    name = "Disable background diagnostics bloat",
    description = "Disables Lacrima boot/lockscreen receivers, DumperUploadService, Flipper diagnostics, and Facebook Oxygen carrier preload components to save battery and RAM. [Build-time]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_TRACKING)
    dependsOn(instagramSettingsMenuPatch, crashDiagnosticsManifestPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.BLOCK_CRASH_DIAGNOSTICS)
    }
}

// ── 100. Force Clean Notification Grouping (One UI & Android Fix) ────────────

private val COMPAT_NOTIF_BUILDERS = setOf(
    "Landroidx/core/app/NotificationCompat\$Builder;",
    "Landroid/support/v4/app/NotificationCompat\$Builder;",
)

private fun Instruction.invokeRegList(count: Int): List<Int> = when (this) {
    is FiveRegisterInstruction -> listOf(registerC, registerD, registerE, registerF, registerG).take(count)
    is RegisterRangeInstruction -> (startRegister until startRegister + count).toList()
    else -> emptyList()
}

@Suppress("unused")
val forceNotificationGroupingPatch = bytecodePatch(
    name = "Force clean notification grouping",
    description = "Intercepts Notification.Builder, NotificationCompat.Builder, and NotificationManager.notify to group Instagram notifications cleanly into one stack or by category, fixing Android and One UI splitting. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_TRACKING)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.FORCE_NOTIFICATION_GROUPING)

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hasHit = cls.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@any false
                    val ref = ins.igMethodRef() ?: return@any false
                    (ref.name == "build" && ref.returnType == "Landroid/app/Notification;" && ref.parameterTypes.isEmpty() &&
                        (ref.definingClass == "Landroid/app/Notification\$Builder;" || ref.definingClass in COMPAT_NOTIF_BUILDERS)) ||
                        (ref.definingClass == "Landroid/app/NotificationManager;" && ref.returnType == "V" &&
                            ref.name in setOf("notify", "notifyAsPackage", "notifyAsUser") &&
                            "Landroid/app/Notification;" in ref.parameterTypes.map(Any::toString))
                } == true
            }
            if (!hasHit) return@classDefForEach
            mutableClassDefBy(cls).methods.forEach { m ->
                val code = m.implementation?.instructions?.toList() ?: return@forEach
                val hooks = ArrayList<Pair<Int, String>>()
                code.forEachIndexed { idx, ins ->
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEachIndexed
                    val ref = ins.igMethodRef() ?: return@forEachIndexed
                    if (ref.name == "build" && ref.returnType == "Landroid/app/Notification;" && ref.parameterTypes.isEmpty()) {
                        val bReg = ins.invokeRegList(1).firstOrNull() ?: return@forEachIndexed
                        if (ref.definingClass == "Landroid/app/Notification\$Builder;") {
                            hooks += idx to "invoke-static/range { v$bReg .. v$bReg }, $APPEARANCE_CLASS->applyNotificationBuilder(Landroid/app/Notification${'$'}Builder;)V"
                        } else if (ref.definingClass in COMPAT_NOTIF_BUILDERS) {
                            hooks += idx to "invoke-static/range { v$bReg .. v$bReg }, $APPEARANCE_CLASS->applyCompatNotificationBuilder(Ljava/lang/Object;)V"
                        }
                    } else if (ref.definingClass == "Landroid/app/NotificationManager;" && ref.returnType == "V" &&
                        ref.name in setOf("notify", "notifyAsPackage", "notifyAsUser")
                    ) {
                        val nIdx = ref.parameterTypes.indexOfFirst { it.toString() == "Landroid/app/Notification;" }
                        if (nIdx >= 0) {
                            val nReg = ins.invokeRegList(ref.parameterTypes.size + 1).getOrNull(nIdx + 1) ?: return@forEachIndexed
                            hooks += idx to "invoke-static/range { v$nReg .. v$nReg }, $APPEARANCE_CLASS->beforeNotify(Landroid/app/Notification;)V"
                        }
                    }
                }
                for ((idx, smali) in hooks.asReversed()) {
                    m.addInstructions(idx, smali)
                }
            }
        }
    }
}

// ── 101. Reduce Background Wake-Ups ──────────────────────────────────────────

@Suppress("unused")
val stopBackgroundWakeupsPatch = bytecodePatch(
    name = "Reduce background wake-ups",
    description = "Throttles non-essential background analytics/prefetch wake-ups while keeping Direct push notifications intact. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_TRACKING)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.STOP_BACKGROUND_WAKEUPS)
        ensureTigonNetworkBlockedHook()
    }
}

// ── 102. Hide Repost & Clutter Action Buttons (Pando LiveTreeJNI) ────────────

@Suppress("unused")
val hideClutterUfiButtonsPatch = bytecodePatch(
    name = "Hide Repost and clutter action buttons",
    description = "Hides Repost/Reshare and clutter action bar icons cleanly at the Pando LiveTreeJNI model layer without leaving empty gaps. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_INSTAGRAM)
    category(CATEGORY_TRACKING)
    dependsOn(instagramSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markInstagramFeatureApplied(InstagramFeatureId.HIDE_CLUTTER_UFI_BUTTONS)
        ensurePandoBooleanHook()
    }
}
