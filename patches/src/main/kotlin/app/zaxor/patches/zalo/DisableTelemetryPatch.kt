package app.zaxor.patches.zalo

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import org.w3c.dom.Element

private const val FIREBASE_CRASHLYTICS = "Lcom/google/firebase/crashlytics/FirebaseCrashlytics;"
private const val ADTIMA = "Lcom/adtima/Adtima;"

private val AD_ID_PERMISSIONS = setOf(
    "com.google.android.gms.permission.AD_ID",
    "android.permission.ACCESS_ADSERVICES_AD_ID",
)

private val CRASHLYTICS_VOID_SINKS = setOf(
    "recordException",
    "log",
    "sendUnsentReports",
    "setUserId",
    "setCustomKey",
    "setCustomKeys",
    "setCrashlyticsCollectionEnabled",
)

@Suppress("unused")
val disableTelemetryPatch = patch(
    name = "Disable telemetry & Ad ID",
    description = "Strips Google Advertising ID permissions, disables Firebase Crashlytics telemetry uploads, " +
        "forces Adtima Limit Ad Tracking (LAT), and removes third-party AdMob/DFP/IMA ad networks.",
    default = true,
) {
    compatibleWith(Compatibility(
        name = "Zalo",
        packageName = "com.zing.zalo",
        description = "Fast and reliable messaging, HD voice and video calls, file sharing, and social moments.",
        apkFileType = ApkFileType.APKM,
        appIconColor = 0x0068FF,
        targets = listOf(AppTarget(version = "26.12.01", minSdk = 32)),
    ))

    dependsOn(nativeSignaturePatch)
    extendWith("extensions/zalo.mpe")

    execute {
        registerApplied(PatchId.DISABLE_TELEMETRY_AD_ID)

        // 1. Manifest hardening: remove AD_ID permissions and disable Crashlytics collection at startup.
        document("AndroidManifest.xml").use { doc ->
            val manifest = doc.documentElement
            val permissions = manifest.getElementsByTagName("uses-permission")
            val toRemove = (0 until permissions.length)
                .map { permissions.item(it) as Element }
                .filter { it.getAttribute("android:name") in AD_ID_PERMISSIONS }
            toRemove.forEach { it.parentNode.removeChild(it) }

            val application = manifest.getElementsByTagName("application").item(0) as Element
            val metas = application.getElementsByTagName("meta-data")
            val existing = (0 until metas.length)
                .map { metas.item(it) as Element }
                .firstOrNull { it.getAttribute("android:name") == "firebase_crashlytics_collection_enabled" }
            if (existing != null) {
                existing.setAttribute("android:value", "false")
            } else {
                val meta = doc.createElement("meta-data")
                meta.setAttribute("android:name", "firebase_crashlytics_collection_enabled")
                meta.setAttribute("android:value", "false")
                application.appendChild(meta)
            }
        }

        // 2. FirebaseCrashlytics bytecode sinks.
        val crashlytics = mutableClassDefBy(FIREBASE_CRASHLYTICS)
        var crashlyticsPatched = 0
        crashlytics.methods.forEach { method ->
            if (method.implementation == null) return@forEach
            if (method.name in CRASHLYTICS_VOID_SINKS && method.returnType == "V") {
                method.addInstructions(0, "return-void")
                registerTouched(PatchId.DISABLE_TELEMETRY_AD_ID, method)
                crashlyticsPatched++
            } else if (method.name == "isCrashlyticsCollectionEnabled" &&
                method.parameterTypes.isEmpty() && method.returnType == "Z"
            ) {
                method.addInstructions(0, "const/4 v0, 0x0\nreturn v0")
                registerTouched(PatchId.DISABLE_TELEMETRY_AD_ID, method)
                crashlyticsPatched++
            }
        }
        check(crashlyticsPatched >= 6) {
            "Expected >=6 FirebaseCrashlytics telemetry methods, patched $crashlyticsPatched"
        }

        // 3. Adtima: always strip admob/dfp/ima networks and force mIsLat = 1 without fetching GAID.
        val adtima = mutableClassDefBy(ADTIMA)
        val updateSupport = adtima.methods.single {
            it.name == "updateSupportNetwork" && it.parameterTypes.isEmpty() && it.returnType == "V"
        }
        val supportInstructions = updateSupport.implementation!!.instructions.toList()
        val admobIndex = supportInstructions.indices.single { i ->
            supportInstructions[i].opcode == Opcode.CONST_STRING &&
                ((supportInstructions[i] as ReferenceInstruction).reference as? StringReference)?.string == "admob"
        }
        check(admobIndex >= 1 && supportInstructions[admobIndex - 1].opcode == Opcode.IF_NEZ) {
            "Unexpected Adtima.updateSupportNetwork branch before admob (${supportInstructions.getOrNull(admobIndex - 1)?.opcode})"
        }
        updateSupport.replaceInstruction(admobIndex - 1, "nop")

        check(adtima.fields.any { it.name == "mIsLat" && it.type == "I" }) {
            "Adtima.mIsLat:I field not found"
        }
        val getIsLat = adtima.methods.single {
            it.name == "getIsLat" &&
                it.parameterTypes.map { t -> t.toString() } == listOf("Landroid/content/Context;") &&
                it.returnType == "V"
        }
        check(getIsLat.implementation!!.registerCount >= 2) {
            "Adtima.getIsLat has no free local register"
        }
        getIsLat.addInstructions(0, """
            const/4 v0, 0x1
            sput v0, $ADTIMA->mIsLat:I
            return-void
        """.trimIndent())

        registerHooks(PatchId.DISABLE_TELEMETRY_AD_ID, updateSupport, getIsLat)
    }
}
