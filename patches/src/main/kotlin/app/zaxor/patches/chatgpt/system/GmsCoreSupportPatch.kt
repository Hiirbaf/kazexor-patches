// patches/src/main/kotlin/app/zaxor/patches/chatgpt/system/GmsCoreSupportPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / GmsCore / MicroG-RE support for ChatGPT
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.system

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_SETTINGS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.MICROG_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.ensureMinimumLocals
import app.zaxor.patches.chatgpt.shared.escapeSmaliString
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.recordOriginalIdentity
import app.zaxor.patches.chatgpt.shared.smaliRegisterName
import app.zaxor.patches.chatgpt.shared.stringConstantOrNull
import app.zaxor.patches.chatgpt.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import org.w3c.dom.Element

private const val GMS_VENDOR = "app.revanced"
private const val GMS_PACKAGE = "$GMS_VENDOR.android.gms"
private const val PLAY_SERVICES_UTIL = "Lcom/google/android/gms/common/GooglePlayServicesUtilLight;"
private const val CREDENTIAL_PROVIDER_KEY = "androidx.credentials.CREDENTIAL_PROVIDER_KEY"
private const val LEANBACK_FEATURE = "android.software.leanback"
private const val IDENTITY_CREDENTIALS_ACTION = "com.google.android.gms.identitycredentials.service.START"

private val GMS_PERMISSIONS = setOf(
    "com.google.android.c2dm.permission.RECEIVE",
    "com.google.android.c2dm.permission.SEND",
    "com.google.android.gms.auth.api.phone.permission.SEND",
    "com.google.android.gms.permission.AD_ID",
    "com.google.android.gms.permission.AD_ID_NOTIFICATION",
    "com.google.android.googleapps.permission.GOOGLE_AUTH",
    "com.google.android.gtalkservice.permission.GTALK_SERVICE",
    "com.google.android.providers.gsf.permission.READ_GSERVICES",
)

private val GMS_ACTIONS = setOf(
    "com.google.android.c2dm.intent.RECEIVE",
    "com.google.android.c2dm.intent.REGISTER",
    "com.google.android.c2dm.intent.UNREGISTER",
    "com.google.android.gcm.intent.SEND",
    "com.google.android.gms.accounts.ACCOUNT_SERVICE",
    "com.google.android.gms.auth.GOOGLE_SIGN_IN",
    "com.google.android.gms.auth.api.credentials.PICKER",
    "com.google.android.gms.auth.api.credentials.service.START",
    "com.google.android.gms.auth.api.identity.service.authorization.START",
    "com.google.android.gms.auth.api.identity.service.credentialsaving.START",
    "com.google.android.gms.auth.api.identity.service.signin.START",
    "com.google.android.gms.auth.api.signin.service.START",
    "com.google.android.gms.auth.blockstore.service.START",
    "com.google.android.gms.auth.service.START",
    "com.google.android.gms.common.account.CHOOSE_ACCOUNT",
    "com.google.android.gms.common.service.START",
    "com.google.android.gms.credential.manager.service.firstparty.START",
    "com.google.android.gms.fido.fido2.regular.START",
    "com.google.android.gms.gmscompliance.service.START",
    "com.google.android.gms.phenotype.service.START",
    "com.google.android.gms.signin.service.START",
    "com.google.iid.TOKEN_REQUEST",
    IDENTITY_CREDENTIALS_ACTION,
)

private val GMS_AUTHORITIES = setOf(
    "com.google.android.gms.auth.accounts",
    "com.google.android.gms.fonts",
    "com.google.android.gms.phenotype",
    "com.google.android.gsf.gservices",
    "com.google.settings",
)

private val signatureSha1OverrideOption = stringOption(
    key = "signatureSha1",
    default = "",
    title = "Original signature SHA-1 (optional)",
    description = "Leave blank to auto-detect the SHA-1 from the stock APK certificate for MicroG/Firebase push registration.",
    required = false,
) { raw ->
    raw.isNullOrBlank() || Regex("^[0-9a-fA-F]{40}$").matches(raw.trim())
}

@Suppress("unused")
val gmsCoreSupportPatch = patch(
    name = "GmsCore support",
    description = "Routes Google Play services and FCM push notifications through MicroG-RE (app.revanced.android.gms) with automatic X-Android-Cert spoofing and legacy Credential Manager routing. Use email/password login if Play Integrity blocks Google sign-in. [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_SETTINGS)
    dependsOn(chatGptSettingsMenuPatch)
    signatureSha1OverrideOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.GMSCORE_SUPPORT)
        val identity = recordOriginalIdentity()
        val sha1 = signatureSha1OverrideOption.value?.trim()?.takeIf { it.isNotEmpty() }
            ?: identity.signatureSha1

        // 1. Update AndroidManifest.xml C2DM namespace, MicroG spoof metadata, and <queries>.
        val manifestFile = resourceFile("AndroidManifest.xml")
        if (manifestFile.isFile) {
            manifestFile.writeText(manifestFile.readText().replace("com.google.android.c2dm", "$GMS_VENDOR.android.c2dm"))
        }
        document("AndroidManifest.xml").use { doc ->
            val application = doc.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("ChatGPT: AndroidManifest.xml missing <application>.")
            fun appendMeta(name: String, value: String) {
                application.appendChild(doc.createElement("meta-data").apply {
                    setAttribute("android:name", name)
                    setAttribute("android:value", value)
                })
            }
            if (identity.packageName.isNotEmpty()) {
                appendMeta("$GMS_PACKAGE.SPOOFED_PACKAGE_NAME", identity.packageName)
            }
            if (sha1.isNotEmpty()) {
                appendMeta("$GMS_PACKAGE.SPOOFED_PACKAGE_SIGNATURE", sha1)
            }
            appendMeta("$GMS_VENDOR.MICROG_PACKAGE_NAME", GMS_PACKAGE)

            val queries = doc.getElementsByTagName("queries").item(0) as? Element
                ?: doc.createElement("queries").also { doc.documentElement.insertBefore(it, application) }
            queries.appendChild(doc.createElement("package").apply {
                setAttribute("android:name", GMS_PACKAGE)
            })
        }

        // 2. Rewrite Play services string constants to GmsCore (keeping chimera/dynamite on stock GMS for ML Kit).
        val directMap = buildMap {
            put("com.google", GMS_VENDOR)
            put("com.google.android.gms", GMS_PACKAGE)
            for (s in GMS_PERMISSIONS + GMS_ACTIONS + GMS_AUTHORITIES) {
                put(s, s.replace("com.google", GMS_VENDOR))
            }
        }
        fun remapGmsString(s: String): String? {
            if (s.contains("chimera") || s.contains("dynamite")) return null
            return directMap[s] ?: GMS_AUTHORITIES.firstOrNull { s.startsWith("content://$it") }?.let { auth ->
                s.replace("content://$auth", "content://${auth.replace("com.google", GMS_VENDOR)}")
            }
        }

        rewriteDexStrings(::remapGmsString)

        // 3. Bypass GooglePlayServicesUtilLight signature/availability checks (named or obfuscated).
        val util = mutableClassDefByOrNull(PLAY_SERVICES_UTIL)
        if (util != null) {
            util.methods.forEach { method ->
                when (method.name) {
                    "isGooglePlayServicesAvailable" -> method.addInstructions(0, "const/4 v0, 0x0\nreturn v0")
                    "ensurePlayServicesAvailable" -> method.addInstructions(0, "return-void")
                }
            }
        } else {
            patchObfuscatedPlayServicesCheck()
        }

        // 4. Ignore gmscompliance "ENFORCE" verdict.
        ignoreGmsComplianceVerdict()

        // 5. Spoof Firebase X-Android-Cert header so FCM token registration succeeds on re-signed builds.
        if (sha1.isNotEmpty()) {
            spoofFirebaseCertHeader(sha1.uppercase())
        }

        // 6. Force androidx.credentials to use the legacy Play services provider route on Android 14+.
        var pickerPatched = 0
        val pickerOwners = mutableListOf<Pair<ClassDef, Pair<Method, Method>>>()
        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val provider = def.methods.firstOrNull {
                it.parameterTypes.isEmpty() && CREDENTIAL_PROVIDER_KEY in it.stringConstants()
            } ?: return@classDefForEach
            val picker = def.methods.firstOrNull {
                it.parameterTypes.map { p -> p.toString() } == listOf("Z") &&
                    it.returnType == provider.returnType &&
                    LEANBACK_FEATURE in it.stringConstants()
            } ?: return@classDefForEach
            pickerOwners += def to (provider to picker)
        }
        for ((def, pair) in pickerOwners) {
            val (provider, picker) = pair
            val target = mutableClassDefBy(def).methods.first {
                it.name == picker.name && it.parameterTypes == picker.parameterTypes && it.returnType == picker.returnType
            }
            if (!ensureMinimumLocals(target, 1)) {
                throw PatchException("ChatGPT GmsCore: credentials picker lacks a spare local register.")
            }
            val invokeLine = when {
                AccessFlags.STATIC.isSet(provider.accessFlags) ->
                    "invoke-static {}, ${def.type}->${provider.name}()${provider.returnType}"
                AccessFlags.PRIVATE.isSet(provider.accessFlags) ->
                    "invoke-direct/range {p0 .. p0}, ${def.type}->${provider.name}()${provider.returnType}"
                else ->
                    "invoke-virtual/range {p0 .. p0}, ${def.type}->${provider.name}()${provider.returnType}"
            }
            target.addInstructions(
                0,
                """
                    $invokeLine
                    move-result-object v0
                    return-object v0
                """.trimIndent(),
            )
            pickerPatched++
        }
        if (pickerPatched != 1) {
            throw PatchException("ChatGPT GmsCore: credentials provider picker not uniquely found ($pickerPatched).")
        }
    }
}

private fun rewriteDexStrings(transform: (String) -> String?): Int {
    val owners = mutableListOf<ClassDef>()
    classDefForEach { def ->
        if (def.type.startsWith(EXTENSION_PREFIX) || def.type.startsWith("Lcom/google/android/gms/dynamite/")) {
            return@classDefForEach
        }
        val hits = def.methods.any { m ->
            m.implementation?.instructions?.any { ins -> ins.stringConstantOrNull()?.let(transform) != null } == true
        }
        if (hits) owners += def
    }
    var count = 0
    for (def in owners) {
        mutableClassDefBy(def).methods.forEach { m ->
            val code = m.implementation?.instructions?.toList() ?: return@forEach
            code.indices.reversed().forEach { idx ->
                val ins = code[idx]
                val next = ins.stringConstantOrNull()?.let(transform) ?: return@forEach
                val reg = (ins as OneRegisterInstruction).registerA
                m.replaceInstruction(
                    idx,
                    BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, reg, ImmutableStringReference(next)),
                )
                count++
            }
        }
    }
    return count
}

private fun patchObfuscatedPlayServicesCheck() {
    fun Method.isCheck(): Boolean {
        if (returnType != "I" || parameterTypes.map { it.toString() } != listOf("Landroid/content/Context;", "I")) {
            return false
        }
        val strings = stringConstants()
        return ("com.google.app.id" in strings && "com.google.android.gms.version" in strings) ||
            ("MetadataValueReader" in strings && "This should never happen." in strings)
    }
    val owners = mutableListOf<ClassDef>()
    classDefForEach { def -> if (def.methods.any { it.isCheck() }) owners += def }
    for (def in owners) {
        mutableClassDefBy(def).methods.filter { it.isCheck() }.forEach { m ->
            val ctxReg = if (AccessFlags.STATIC.isSet(m.accessFlags)) "p0" else "p1"
            m.addInstructions(
                0,
                """
                    invoke-static/range {$ctxReg .. $ctxReg}, $MICROG_CLASS->availability(Landroid/content/Context;)I
                    move-result v0
                    return v0
                """.trimIndent(),
            )
        }
    }
}

private fun ignoreGmsComplianceVerdict() {
    fun ClassDef.isVerdict(): Boolean {
        val strings = methods.firstOrNull { it.name == "toString" && it.parameterTypes.isEmpty() }
            ?.stringConstants() ?: return false
        return "DO_NOT_ENFORCE" in strings && "ENFORCE" in strings && "NOT_SET" in strings
    }
    val owners = mutableListOf<ClassDef>()
    classDefForEach { def -> if (def.isVerdict()) owners += def }
    for (def in owners) {
        mutableClassDefBy(def).methods.filter {
            it.returnType == "Z" && it.parameterTypes.isEmpty() &&
                !AccessFlags.STATIC.isSet(it.accessFlags) && it.implementation != null
        }.forEach { m ->
            m.addInstructions(0, "const/4 v0, 0x0\nreturn v0")
        }
    }
}

private fun spoofFirebaseCertHeader(sha1Upper: String) {
    val owners = mutableListOf<ClassDef>()
    classDefForEach { def ->
        if (def.methods.any { "X-Android-Cert" in it.stringConstants() }) owners += def
    }
    for (def in owners) {
        mutableClassDefBy(def).methods.forEach { method ->
            val code = method.implementation?.instructions?.toList() ?: return@forEach
            code.indices.reversed().forEach { index ->
                if (code[index].stringConstantOrNull() != "X-Android-Cert") return@forEach
                val headerNameReg = (code[index] as OneRegisterInstruction).registerA
                val callIdx = (index + 1 until minOf(index + 6, code.size)).firstOrNull { at ->
                    val ins = code[at]
                    val target = (ins as? ReferenceInstruction)?.reference as? MethodReference
                    ins is FiveRegisterInstruction && ins.registerCount == 3 &&
                        ins.registerD == headerNameReg &&
                        target?.definingClass == "Ljava/net/URLConnection;" &&
                        target.name.endsWith("RequestProperty")
                } ?: return@forEach
                val valueReg = (code[callIdx] as FiveRegisterInstruction).registerE
                method.addInstructions(
                    callIdx,
                    "const-string/jumbo ${method.smaliRegisterName(valueReg)}, \"${escapeSmaliString(sha1Upper)}\"",
                )
            }
        }
    }
}
