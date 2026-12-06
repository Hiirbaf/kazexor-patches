// patches/src/main/kotlin/app/zaxor/patches/messenger/tracking/BlockAnalyticsUploadsPatch.kt
// Kotlin / Morphe Patcher 2.7 / Block Analytics2 upload services, XAnalytics timer & LatStatusJob ad attribution

package app.zaxor.patches.messenger.tracking

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_TRACKING
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.FB_USER_SESSION
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.entrySignature
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.injectRuntimeGuard
import app.zaxor.patches.messenger.shared.localRegisterCount
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import app.zaxor.patches.messenger.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val LOGGER_PKG = "Lcom/facebook/analytics2/logger"
private const val UPLOADER_PKG = "$LOGGER_PKG/legacy/uploader"
private const val ANALYTICS2_UPLOAD_SERVICE = "$UPLOADER_PKG/Analytics2UploadService;"
private const val GOOGLE_PLAY_UPLOAD_SERVICE = "$LOGGER_PKG/GooglePlayUploadService;"
private const val START_COMMAND = "onStartCommand(Landroid/content/Intent;II)I"
private const val START_JOB = "onStartJob(Landroid/app/job/JobParameters;)Z"
private const val RECEIVE = "onReceive(Landroid/content/Context;Landroid/content/Intent;)V"
private const val XANALYTICS_FLUSH = "Lcom/facebook/xanalytics/XAnalyticsHolder;->flush()V"
private const val XANALYTICS_UPLOAD = "Lcom/facebook/xanalytics/XAnalyticsNative;->kickOffUpload()V"
private const val ATTRIBUTION_SEND_MARK =
    "Failure while creating and sending attribution state through AttributionIdUpdate."
private const val AD_ID_SERVICE = "com.google.android.gms.ads.identifier.internal.IAdvertisingIdService"

private val ANALYTICS_UPLOAD_ENTRIES = mapOf(
    "$UPLOADER_PKG/AlarmBasedUploadService;" to setOf(START_COMMAND),
    "$UPLOADER_PKG/LollipopUploadService;" to setOf(START_COMMAND, START_JOB),
    "$LOGGER_PKG/service/LollipopUploadSafeService;" to setOf(START_COMMAND, START_JOB),
    GOOGLE_PLAY_UPLOAD_SERVICE to setOf(START_COMMAND),
    "$UPLOADER_PKG/HighPriUploadRetryReceiver;" to setOf(RECEIVE),
)

@Suppress("unused")
val blockAnalyticsUploadsPatch = bytecodePatch(
    name = "Stop analytics & attribution uploads",
    description = "Stops Analytics2 upload services/receivers, native XAnalytics flush timers, and LatStatusJob Advertising ID attribution uploads. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_TRACKING)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.BLOCK_ANALYTICS)

        val targets = LinkedHashMap<String, Pair<String, String>>() // methodId -> (clsType, earlyReturnSmali)

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach

            // 1) Manifest-anchored Analytics2 upload services & retry receiver
            ANALYTICS_UPLOAD_ENTRIES[cls.type]?.let { entries ->
                for (m in cls.methods) {
                    if (AccessFlags.STATIC.isSet(m.accessFlags) || m.implementation == null) continue
                    val sig = m.entrySignature()
                    if (sig in entries && m.localRegisterCount() >= 1) {
                        val ret = when (m.returnType) {
                            "I" -> "const/4 v0, 0x2\nreturn v0" // START_NOT_STICKY
                            "Z" -> "const/4 v0, 0x0\nreturn v0" // false (no work remaining)
                            else -> "return-void"
                        }
                        targets[m.hookId()] = cls.type to ret
                    }
                }
            }

            // 2) Native XAnalytics flush + kickOffUpload periodic timer Runnable
            if ("Ljava/lang/Runnable;" in cls.interfaces) {
                for (m in cls.methods) {
                    if (AccessFlags.STATIC.isSet(m.accessFlags) || m.entrySignature() != "run()V" || m.implementation == null) {
                        continue
                    }
                    val calls = m.implementation!!.instructions
                        .filter { it.opcode.name.startsWith("INVOKE") }
                        .mapNotNull { ((it as ReferenceInstruction).reference as? MethodReference)?.toString() }
                    if (XANALYTICS_FLUSH in calls && XANALYTICS_UPLOAD in calls &&
                        calls.indexOf(XANALYTICS_FLUSH) < calls.indexOf(XANALYTICS_UPLOAD) &&
                        m.localRegisterCount() >= 1
                    ) {
                        targets[m.hookId()] = cls.type to "return-void"
                    }
                }
            }

            // 3) LatStatusJob ad attribution upload worker
            for (m in cls.methods) {
                if (m.implementation == null || m.returnType != "V") continue
                if (m.parameterTypes.none { it.toString() == FB_USER_SESSION }) continue
                val strs = m.stringConstants()
                if (ATTRIBUTION_SEND_MARK in strs && AD_ID_SERVICE in strs && m.localRegisterCount() >= 1) {
                    targets[m.hookId()] = cls.type to "return-void"
                }
            }
        }

        // Also check Analytics2UploadService's abstract JobService base if it owns onStartCommand/onStartJob
        classDefByOrNull(ANALYTICS2_UPLOAD_SERVICE)?.superclass?.let { baseType ->
            val baseCls = classDefByOrNull(baseType)
            if (baseCls != null && AccessFlags.ABSTRACT.isSet(baseCls.accessFlags) &&
                baseCls.superclass == "Landroid/app/job/JobService;"
            ) {
                var subCount = 0
                classDefForEach { if (it.superclass == baseType) subCount++ }
                if (subCount == 1) {
                    for (m in baseCls.methods) {
                        if (AccessFlags.STATIC.isSet(m.accessFlags) || m.implementation == null) continue
                        val sig = m.entrySignature()
                        if (sig == START_COMMAND && m.localRegisterCount() >= 1) {
                            targets[m.hookId()] = baseCls.type to "const/4 v0, 0x2\nreturn v0"
                        } else if (sig == START_JOB && m.localRegisterCount() >= 1) {
                            targets[m.hookId()] = baseCls.type to "const/4 v0, 0x0\nreturn v0"
                        }
                    }
                }
            }
        }

        if (targets.isEmpty()) {
            throw PatchException("Messenger blockAnalyticsUploads: Could not locate Analytics2/XAnalytics/Attribution upload targets")
        }

        for ((methodId, pair) in targets) {
            val (clsType, earlyRet) = pair
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            m.injectRuntimeGuard("shouldBlockAnalytics", earlyRet)
        }
    }
}
