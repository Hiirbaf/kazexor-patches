// patches/src/main/kotlin/app/zaxor/patches/chatgpt/shared/ChatGptHookEngine.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Shape-based ChatGPT DEX resolvers & register-safe hooks
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.shared

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.MAIN_ACTIVITY_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.MAIN_APPLICATION_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.NAMES_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.SETTINGS_CLASS
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import java.security.MessageDigest
import java.util.Base64
import java.util.WeakHashMap

private const val STRING_TYPE = "Ljava/lang/String;"

internal data class OriginalChatGptIdentity(
    val packageName: String,
    val signatureSha1: String,
    val certificateBase64: String,
)

private class PatchRunState {
    var identity: OriginalChatGptIdentity? = null
    var symbols: Map<String, String>? = null
    var clipboardHooked: Boolean = false
    var browserHooked: Boolean = false
    var appLifecycleHooked: Boolean = false
    var activityLifecycleHooked: Boolean = false
    var fontScaleHooked: Boolean = false
    var finishGuardHooked: Boolean = false
}

private val runStates = WeakHashMap<Any, PatchRunState>()

private fun currentState(): PatchRunState = synchronized(runStates) {
    runStates.getOrPut(packageMetadata) { PatchRunState() }
}

internal fun recordOriginalIdentity(): OriginalChatGptIdentity {
    val state = currentState()
    state.identity?.let { return it }
    val meta = packageMetadata
    val certBytes = meta.signingCertificates.values.firstOrNull()?.firstOrNull()?.encoded
    val sha1 = certBytes?.let { bytes ->
        MessageDigest.getInstance("SHA-1").digest(bytes).joinToString("") { "%02x".format(it) }
    } ?: ""
    val base64 = certBytes?.let { Base64.getEncoder().encodeToString(it) } ?: ""
    return OriginalChatGptIdentity(meta.packageName, sha1, base64).also { state.identity = it }
}

// ---------------------------------------------------------------- Common Method/Register Utilities

internal fun Method.paramTypeStrings(): List<String> = parameterTypes.map { it.toString() }

internal fun Method.stringConstants(): Set<String> = implementation?.instructions?.mapNotNull {
    ((it as? ReferenceInstruction)?.reference as? StringReference)?.string
}?.toSet().orEmpty()

internal fun Instruction.stringConstantOrNull(): String? =
    if (opcode != Opcode.CONST_STRING && opcode != Opcode.CONST_STRING_JUMBO) null
    else ((this as? ReferenceInstruction)?.reference as? StringReference)?.string

internal fun isObfuscatedType(type: String): Boolean = type.startsWith("L") && !type.contains('/')

internal fun isStaticMethod(flags: Int): Boolean = (flags and AccessFlags.STATIC.value) != 0

internal fun smaliToJavaName(type: String): String = type.removePrefix("L").removeSuffix(";").replace('/', '.')

internal fun MutableMethod.parameterWordCount(): Int {
    val thisSlot = if (AccessFlags.STATIC.isSet(accessFlags)) 0 else 1
    val paramWords = parameterTypes.sumOf { p ->
        val s = p.toString()
        if (s == "J" || s == "D") 2 else 1
    }
    return thisSlot + paramWords
}

internal fun MutableMethod.localRegisterCount(): Int {
    val impl = implementation ?: return 0
    return (impl.registerCount - parameterWordCount()).coerceAtLeast(0)
}

internal fun MutableMethod.smaliRegisterName(rawRegister: Int): String {
    val locals = localRegisterCount()
    return if (rawRegister < locals) "v$rawRegister" else "p${rawRegister - locals}"
}

internal fun MutableMethod.indexAfterSuperCall(superName: String): Int {
    val idx = instructions.indexOfFirst { insn ->
        insn.opcode == Opcode.INVOKE_SUPER &&
            ((insn as? ReferenceInstruction)?.reference as? MethodReference)?.name == superName
    }
    return if (idx >= 0) idx + 1 else 0
}

internal fun escapeSmaliString(raw: String): String = buildString(raw.length + 8) {
    for (ch in raw) {
        when (ch) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> append(ch)
        }
    }
}

internal fun ensureMinimumLocals(method: MutableMethod, requiredLocals: Int): Boolean {
    val impl = method.implementation ?: return false
    return (impl.registerCount - method.parameterWordCount()) >= requiredLocals
}

/**
 * Rewrites an `invoke-virtual` or `invoke-virtual/range` instruction into an equivalent
 * `invoke-static` / `invoke-static/range` call to [staticTarget] (preserving all registers).
 */
internal fun MutableMethod.replaceVirtualWithStatic(
    index: Int,
    instruction: Instruction,
    staticTarget: ImmutableMethodReference,
): Boolean {
    val replacement = when (instruction.opcode) {
        Opcode.INVOKE_VIRTUAL -> {
            val ins = instruction as FiveRegisterInstruction
            BuilderInstruction35c(
                Opcode.INVOKE_STATIC,
                ins.registerCount,
                ins.registerC,
                ins.registerD,
                ins.registerE,
                ins.registerF,
                ins.registerG,
                staticTarget,
            )
        }
        Opcode.INVOKE_VIRTUAL_RANGE -> {
            val ins = instruction as RegisterRangeInstruction
            BuilderInstruction3rc(
                Opcode.INVOKE_STATIC_RANGE,
                ins.startRegister,
                ins.registerCount,
                staticTarget,
            )
        }
        else -> return false
    }
    replaceInstruction(index, replacement)
    return true
}

/**
 * Rewrites an `invoke-static` or `invoke-static/range` instruction to call [staticTarget]
 * (preserving all argument registers).
 */
internal fun MutableMethod.replaceStaticWithStatic(
    index: Int,
    instruction: Instruction,
    staticTarget: ImmutableMethodReference,
): Boolean {
    val replacement = when (instruction.opcode) {
        Opcode.INVOKE_STATIC -> {
            val ins = instruction as FiveRegisterInstruction
            BuilderInstruction35c(
                Opcode.INVOKE_STATIC,
                ins.registerCount,
                ins.registerC,
                ins.registerD,
                ins.registerE,
                ins.registerF,
                ins.registerG,
                staticTarget,
            )
        }
        Opcode.INVOKE_STATIC_RANGE -> {
            val ins = instruction as RegisterRangeInstruction
            BuilderInstruction3rc(
                Opcode.INVOKE_STATIC_RANGE,
                ins.startRegister,
                ins.registerCount,
                staticTarget,
            )
        }
        else -> return false
    }
    replaceInstruction(index, replacement)
    return true
}

// ---------------------------------------------------------------- Application & Activity Lifecycle Hooks

internal fun resolveMainApplicationOnCreate(): MutableMethod {
    var cursor: String? = MAIN_APPLICATION_CLASS
    var hops = 0
    while (cursor != null && hops++ < 6) {
        val cls = mutableClassDefByOrNull(cursor) ?: break
        val onCreate = cls.methods.firstOrNull {
            it.name == "onCreate" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
        }
        if (onCreate != null) {
            return onCreate
        }
        cursor = cls.superclass
    }
    // Synthesize MainApplication.onCreate if the concrete subclass inherits it directly.
    val appClass = mutableClassDefBy(MAIN_APPLICATION_CLASS)
    val superType = appClass.superclass ?: "Landroid/app/Application;"
    val synthesized = ImmutableMethod(
        MAIN_APPLICATION_CLASS,
        "onCreate",
        emptyList(),
        "V",
        AccessFlags.PUBLIC.value,
        null,
        null,
        MutableMethodImplementation(3),
    ).toMutable()
    synthesized.addInstructions(
        0,
        """
            invoke-super {p0}, $superType->onCreate()V
            return-void
        """.trimIndent(),
    )
    appClass.methods.add(synthesized)
    return synthesized
}

internal fun resolveMainApplicationAttachBaseContext(): MutableMethod {
    var cursor: String? = MAIN_APPLICATION_CLASS
    var hops = 0
    while (cursor != null && hops++ < 6) {
        val cls = mutableClassDefByOrNull(cursor) ?: break
        val method = cls.methods.firstOrNull {
            it.name == "attachBaseContext" &&
                it.paramTypeStrings() == listOf("Landroid/content/Context;") &&
                it.returnType == "V" &&
                it.implementation != null
        }
        if (method != null) {
            return method
        }
        cursor = cls.superclass
    }
    throw PatchException("ChatGPT: could not locate attachBaseContext(Context) on $MAIN_APPLICATION_CLASS hierarchy.")
}

internal fun ensureChatGptLifecycleHooked() {
    val state = currentState()
    if (!state.appLifecycleHooked) {
        val onCreate = resolveMainApplicationOnCreate()
        onCreate.addInstructions(
            onCreate.indexAfterSuperCall("onCreate"),
            "invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->onApplicationCreate(Landroid/content/Context;)V",
        )
        state.appLifecycleHooked = true
    }

    if (!state.activityLifecycleHooked) {
        val mainActivity = mutableClassDefByOrNull(MAIN_ACTIVITY_CLASS)
        if (mainActivity != null) {
            hookOrOverrideOnResume(mainActivity)
            hookOrOverrideOnNewIntent(mainActivity)
            state.activityLifecycleHooked = true
        }
    }
}

private fun hookOrOverrideOnResume(activityClass: MutableClass) {
    val existing = activityClass.methods.firstOrNull {
        it.name == "onResume" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
    }
    if (existing != null) {
        existing.addInstructions(
            existing.indexAfterSuperCall("onResume"),
            "invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->onActivityResume(Landroid/app/Activity;)V",
        )
        return
    }
    val superType = activityClass.superclass ?: "Landroid/app/Activity;"
    val synthesized = ImmutableMethod(
        activityClass.type,
        "onResume",
        emptyList(),
        "V",
        AccessFlags.PROTECTED.value,
        null,
        null,
        MutableMethodImplementation(2),
    ).toMutable()
    synthesized.addInstructions(
        0,
        """
            invoke-super/range {p0 .. p0}, $superType->onResume()V
            invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->onActivityResume(Landroid/app/Activity;)V
            return-void
        """.trimIndent(),
    )
    activityClass.methods.add(synthesized)
}

private fun hookOrOverrideOnNewIntent(activityClass: MutableClass) {
    val intentType = "Landroid/content/Intent;"
    val existing = activityClass.methods.firstOrNull {
        it.name == "onNewIntent" &&
            it.paramTypeStrings() == listOf(intentType) &&
            it.returnType == "V" &&
            it.implementation != null
    }
    if (existing != null) {
        existing.addInstructions(
            0,
            "invoke-static/range {p0 .. p1}, $RUNTIME_CLASS->onActivityNewIntent(Landroid/app/Activity;$intentType)V",
        )
        return
    }
    val superType = activityClass.superclass ?: "Landroid/app/Activity;"
    val synthesized = ImmutableMethod(
        activityClass.type,
        "onNewIntent",
        listOf(ImmutableMethodParameter(intentType, null, null)),
        "V",
        AccessFlags.PROTECTED.value,
        null,
        null,
        MutableMethodImplementation(3),
    ).toMutable()
    synthesized.addInstructions(
        0,
        """
            invoke-static/range {p0 .. p1}, $RUNTIME_CLASS->onActivityNewIntent(Landroid/app/Activity;$intentType)V
            invoke-super/range {p0 .. p1}, $superType->onNewIntent($intentType)V
            return-void
        """.trimIndent(),
    )
    activityClass.methods.add(synthesized)
}

internal fun ensureMainActivityAttachBaseContext() {
    val state = currentState()
    if (state.fontScaleHooked) return
    val mainActivity = mutableClassDefBy(MAIN_ACTIVITY_CLASS)
    val ctxType = "Landroid/content/Context;"
    val existing = mainActivity.methods.firstOrNull {
        it.name == "attachBaseContext" &&
            it.paramTypeStrings() == listOf(ctxType) &&
            it.returnType == "V" &&
            it.implementation != null
    }
    if (existing != null) {
        existing.addInstructions(
            0,
            """
                invoke-static/range {p1 .. p1}, $RUNTIME_CLASS->wrapContextWithFontScale($ctxType)$ctxType
                move-result-object p1
            """.trimIndent(),
        )
    } else {
        val superType = mainActivity.superclass ?: "Landroid/app/Activity;"
        val synthesized = ImmutableMethod(
            mainActivity.type,
            "attachBaseContext",
            listOf(ImmutableMethodParameter(ctxType, null, null)),
            "V",
            AccessFlags.PROTECTED.value,
            null,
            null,
            MutableMethodImplementation(3),
        ).toMutable()
        synthesized.addInstructions(
            0,
            """
                invoke-static/range {p1 .. p1}, $RUNTIME_CLASS->wrapContextWithFontScale($ctxType)$ctxType
                move-result-object v0
                invoke-super {p0, v0}, $superType->attachBaseContext($ctxType)V
                return-void
            """.trimIndent(),
        )
        mainActivity.methods.add(synthesized)
    }
    state.fontScaleHooked = true
}

internal fun ensureMainActivityFinishGuard() {
    val state = currentState()
    if (state.finishGuardHooked) return
    val mainActivity = mutableClassDefBy(MAIN_ACTIVITY_CLASS)
    val superType = mainActivity.superclass ?: "Landroid/app/Activity;"

    val existingFinish = mainActivity.methods.firstOrNull {
        it.name == "finish" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
    }
    if (existingFinish != null) {
        if (!ensureMinimumLocals(existingFinish, 1)) {
            throw PatchException("ChatGPT: MainActivity.finish lacks a spare local register.")
        }
        existingFinish.addInstructionsWithLabels(
            0,
            """
                invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->shouldBlockBackExit(Landroid/app/Activity;)Z
                move-result v0
                if-eqz v0, :zaxor_allow_finish
                return-void
            """.trimIndent(),
            ExternalLabel("zaxor_allow_finish", existingFinish.getInstruction(0)),
        )
    } else {
        val synthesized = ImmutableMethod(
            mainActivity.type,
            "finish",
            emptyList(),
            "V",
            AccessFlags.PUBLIC.value,
            null,
            null,
            MutableMethodImplementation(2),
        ).toMutable()
        synthesized.addInstructions(
            0,
            """
                invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->shouldBlockBackExit(Landroid/app/Activity;)Z
                move-result v0
                if-eqz v0, :zaxor_allow_finish
                return-void
                :zaxor_allow_finish
                invoke-super/range {p0 .. p0}, $superType->finish()V
                return-void
            """.trimIndent(),
        )
        mainActivity.methods.add(synthesized)
    }

    // Also guard moveTaskToBack(Z)Z because Android 12+ root Back invokes moveTaskToBack instead of finish().
    val existingMoveBack = mainActivity.methods.firstOrNull {
        it.name == "moveTaskToBack" && it.paramTypeStrings() == listOf("Z") &&
            it.returnType == "Z" && it.implementation != null
    }
    if (existingMoveBack != null) {
        if (ensureMinimumLocals(existingMoveBack, 1)) {
            existingMoveBack.addInstructionsWithLabels(
                0,
                """
                    invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->shouldBlockBackExit(Landroid/app/Activity;)Z
                    move-result v0
                    if-eqz v0, :zaxor_allow_move_back
                    const/4 v0, 0x0
                    return v0
                """.trimIndent(),
                ExternalLabel("zaxor_allow_move_back", existingMoveBack.getInstruction(0)),
            )
        }
    } else {
        val synthesizedMove = ImmutableMethod(
            mainActivity.type,
            "moveTaskToBack",
            listOf(ImmutableMethodParameter("Z", null, null)),
            "Z",
            AccessFlags.PUBLIC.value,
            null,
            null,
            MutableMethodImplementation(3),
        ).toMutable()
        synthesizedMove.addInstructions(
            0,
            """
                invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->shouldBlockBackExit(Landroid/app/Activity;)Z
                move-result v0
                if-eqz v0, :zaxor_allow_move_back
                const/4 v0, 0x0
                return v0
                :zaxor_allow_move_back
                invoke-super/range {p0 .. p1}, $superType->moveTaskToBack(Z)Z
                move-result v0
                return v0
            """.trimIndent(),
        )
        mainActivity.methods.add(synthesizedMove)
    }
    state.finishGuardHooked = true
}

internal fun markChatGptFeatureApplied(featureId: String) {
    ensureChatGptLifecycleHooked()
    val onCreate = resolveMainApplicationOnCreate()
    if (!ensureMinimumLocals(onCreate, 1)) {
        throw PatchException("ChatGPT: MainApplication.onCreate lacks a spare local register.")
    }
    onCreate.addInstructions(
        0,
        """
            const-string v0, "$featureId"
            invoke-static {v0}, $SETTINGS_CLASS->markApplied($STRING_TYPE)V
        """.trimIndent(),
    )
}

internal fun applyChatGptDefault(key: String, value: String) {
    ensureChatGptLifecycleHooked()
    val onCreate = resolveMainApplicationOnCreate()
    if (!ensureMinimumLocals(onCreate, 1)) {
        throw PatchException("ChatGPT: MainApplication.onCreate lacks a spare local register.")
    }
    val escaped = escapeSmaliString("$key=$value")
    onCreate.addInstructions(
        0,
        """
            const-string v0, "$escaped"
            invoke-static {v0}, $SETTINGS_CLASS->applyPatchDefault($STRING_TYPE)V
        """.trimIndent(),
    )
}

// ---------------------------------------------------------------- Compose & Valdi Hiding Helpers

internal fun composableFingerprint(tag: String, parameterCount: Int, static: Boolean = true) =
    composableFingerprint(tag, parameterCount..parameterCount, static)

internal fun composableFingerprint(tag: String, parameterRange: IntRange, static: Boolean = true) = Fingerprint(
    returnType = "V",
    strings = listOf(tag),
    custom = { method, _ ->
        AccessFlags.STATIC.isSet(method.accessFlags) == static && method.parameterTypes.size in parameterRange
    },
)

/**
 * Hides every composable matching [composables] behind a live [featureId] check.
 * Fails cleanly if a required composable disappears so broken builds never ship silently.
 */
internal fun hideComposables(featureId: String, vararg composables: Fingerprint) {
    composables.forEachIndexed { idx, fp ->
        val method = fp.method
        injectComposableGuard(method, featureId, "strict_$idx")
    }
}

/**
 * Best-effort composable hiding by Sentry tag (matches any void composable method containing [tags]
 * without hardcoding parameter count). Returns the number of methods guarded.
 */
internal fun hideComposablesByTagsSoft(featureId: String, tags: Set<String>): Int {
    val hits = mutableListOf<Pair<String, Method>>()
    classDefForEach { def ->
        if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        for (m in def.methods) {
            if (m.name == "<init>" || m.name == "<clinit>") continue
            if (m.returnType != "V" || m.implementation == null) continue
            val strings = m.stringConstants()
            if (strings.any { it in tags }) {
                hits += def.type to m
            }
        }
    }
    var count = 0
    hits.forEachIndexed { idx, (owner, method) ->
        val target = mutableClassDefBy(owner).methods.first {
            it.name == method.name && it.parameterTypes == method.parameterTypes && it.returnType == method.returnType
        }
        if (ensureMinimumLocals(target, 1)) {
            injectComposableGuard(target, featureId, "soft_$idx")
            count++
        }
    }
    return count
}

private fun injectComposableGuard(method: MutableMethod, featureId: String, suffix: String) {
    if (!ensureMinimumLocals(method, 1)) {
        throw PatchException("ChatGPT: no spare register in ${method.definingClass}->${method.name}")
    }
    val keepLabel = "zaxor_keep_${featureId}_$suffix"
    method.addInstructionsWithLabels(
        0,
        """
            const-string v0, "$featureId"
            invoke-static {v0}, $RUNTIME_CLASS->shouldHide($STRING_TYPE)Z
            move-result v0
            if-eqz v0, :$keepLabel
            return-void
        """.trimIndent(),
        ExternalLabel(keepLabel, method.getInstruction(0)),
    )
}

private fun findValdiGateCall(method: Method): MethodReference? {
    val code = method.implementation?.instructions?.toList() ?: return null
    val at = code.indexOfFirst { it.stringConstantOrNull() == "PromoTrialIntroSheet" }
    if (at < 0) return null
    return (at + 1 until minOf(at + 4, code.size)).firstNotNullOfOrNull { index ->
        val ref = (code[index] as? ReferenceInstruction)?.reference as? MethodReference
        ref?.takeIf {
            code[index].opcode == Opcode.INVOKE_STATIC &&
                it.returnType == "Z" &&
                it.parameterTypes.size == 3 &&
                it.parameterTypes[0].toString() == STRING_TYPE &&
                it.parameterTypes[1].toString() == "Z"
        }
    }
}

private val valdiGateCallerFingerprint = Fingerprint(
    strings = listOf("PromoTrialIntroSheet"),
    custom = { method, _ -> findValdiGateCall(method) != null },
)

internal fun resolveValdiGateMethodOrNull(): MutableMethod? {
    val caller = valdiGateCallerFingerprint.methodOrNull ?: return null
    val gate = findValdiGateCall(caller) ?: return null
    return mutableClassDefBy(gate.definingClass).methods.firstOrNull { m ->
        m.name == gate.name &&
            m.returnType == "Z" &&
            m.paramTypeStrings() == gate.parameterTypes.map { it.toString() }
    }
}

internal fun hideValdiComponents(featureId: String, vararg names: String, optional: Boolean = false): Boolean {
    val gate = resolveValdiGateMethodOrNull()
    if (gate == null) {
        if (optional) return false
        throw PatchException("ChatGPT: Valdi availability gate not found.")
    }
    val p0Raw = gate.localRegisterCount()
    val needLocals = if (p0Raw < 16) 1 else 2
    if (!ensureMinimumLocals(gate, needLocals)) {
        throw PatchException("ChatGPT: Valdi gate has no spare local register.")
    }
    val hideLabel = "zaxor_valdi_hide_$featureId"
    val keepLabel = "zaxor_valdi_keep_$featureId"
    val checks = names.joinToString("\n") { name ->
        if (p0Raw < 16) {
            """
                const-string v0, "$name"
                invoke-virtual {v0, p0}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-nez v0, :$hideLabel
            """.trimIndent()
        } else {
            """
                const-string v0, "$name"
                move-object/from16 v1, p0
                invoke-virtual {v0, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z
                move-result v0
                if-nez v0, :$hideLabel
            """.trimIndent()
        }
    }
    gate.addInstructionsWithLabels(
        0,
        checks + "\n" + """
            goto :$keepLabel
            :$hideLabel
            const-string v0, "$featureId"
            invoke-static {v0}, $RUNTIME_CLASS->shouldHide($STRING_TYPE)Z
            move-result v0
            if-eqz v0, :$keepLabel
            const/4 v0, 0x0
            return v0
        """.trimIndent(),
        ExternalLabel(keepLabel, gate.getInstruction(0)),
    )
    return true
}

// ---------------------------------------------------------------- Shape-Based ChatGPT Symbol Table

private fun ClassDef.ctorParamLists(): List<List<String>> =
    methods.filter { it.name == "<init>" }.map { it.paramTypeStrings() }

internal fun resolveChatGptSymbols(): Map<String, String> {
    val state = currentState()
    state.symbols?.let { return it }

    val sections = mutableSetOf<String>()
    var listType: String? = null
    val rows = mutableSetOf<Triple<String, String, String>>()
    val resources = mutableSetOf<String>()
    val sized = mutableSetOf<Pair<String, String>>()
    val composables = mutableSetOf<String>()
    val units = mutableSetOf<Pair<String, String>>()
    val menuItems = mutableSetOf<Pair<String, String>>()

    classDefForEach { def ->
        if (def.type.startsWith("Lapp/")) return@classDefForEach
        val own = isObfuscatedType(def.type)
        val ctors = def.ctorParamLists()
        if (own) {
            ctors.forEach { p ->
                if (p.size == 4 && p[0] == STRING_TYPE && p[1] == "Ljava/lang/Integer;" &&
                    p[2] == "Ljava/lang/Integer;" && isObfuscatedType(p[3]) && def.fields.count() == 4
                ) {
                    sections += def.type
                    listType = p[3]
                }
                if (p.size == 8 && p[0] == STRING_TYPE && isObfuscatedType(p[1]) && p[2] == "I" &&
                    isObfuscatedType(p[3]) && p[4] == "I" && p[5] == "Ljava/lang/Integer;" &&
                    p[6] == "Ljava/lang/Integer;" && p[7] == "I"
                ) {
                    rows += Triple(def.type, p[1], p[3])
                }
                if (p == listOf("Ljava/util/Set;", STRING_TYPE, "J", "J") &&
                    def.methods.any { "ResourceItem(qualifiers=" in it.stringConstants() }
                ) {
                    resources += def.type
                }
                if (p.size == 4 && isObfuscatedType(p[0]) && p[1] == "F" && p[2] == p[0] && p[3] == "I") {
                    sized += def.type to p[0]
                }
                if (p == listOf("I", "Ljava/lang/Object;", "Z") && "Lkotlin/jvm/functions/Function2;" in def.interfaces) {
                    composables += def.type
                }
            }
            def.fields.firstOrNull { isStaticMethod(it.accessFlags) && it.type == def.type }?.let { f ->
                if (def.fields.count() == 1 && def.interfaces.isEmpty() && def.methods.count() == 2 &&
                    def.methods.any { m -> m.name == "toString" && "kotlin.Unit" in m.stringConstants() }
                ) {
                    units += def.type to f.name
                }
            }
        }
        def.methods.forEach { m ->
            val p = m.paramTypeStrings()
            if (isStaticMethod(m.accessFlags) && m.returnType == "V" && p.size == 12 && p[1] == "I" &&
                p[2] == "Lkotlin/jvm/functions/Function0;" && p.subList(3, 8).all { it == "Z" } &&
                p[8] == "Lkotlin/jvm/functions/Function3;" && p[9] == "I" && p[11] == "I"
            ) {
                menuItems += def.type to m.name
            }
        }
    }

    fun <T> singleOrFail(what: String, found: Collection<T>): T =
        found.singleOrNull() ?: throw PatchException("ChatGPT: $what not uniquely resolved by shape (${found.size})")

    val section = singleOrFail("Settings section", sections)
    val (row, icon, action) = singleOrFail("Settings row", rows)
    val resource = singleOrFail("icon resource", resources)
    val (size, drawable) = singleOrFail("icon size", sized)
    val composable = singleOrFail("composable holder", composables)
    val (unit, unitField) = singleOrFail("kotlin.Unit", units)
    val (menuItem, menuItemMethod) = singleOrFail("menu item builder", menuItems)

    val emptyLists = mutableSetOf<Pair<String, String>>()
    val urlActions = sortedSetOf<String>()
    val holders = sortedSetOf<String>()
    val draws = mutableSetOf<Triple<String, String, String>>()

    classDefForEach { def ->
        if (!isObfuscatedType(def.type)) return@classDefForEach
        def.methods.forEach { m ->
            val p = m.paramTypeStrings()
            if (isStaticMethod(m.accessFlags) && p.isEmpty() && m.returnType == listType) {
                emptyLists += def.type to m.name
            }
            if (isStaticMethod(m.accessFlags) && m.returnType == "V" && p.size == 7 &&
                p[1] == icon && p[3] == "J" && p[5] == "I" && p[6] == "I" && isObfuscatedType(p[2])
            ) {
                draws += Triple(def.type, m.name, p[2])
            }
        }
        if (action in def.interfaces && def.ctorParamLists().any { it == listOf(STRING_TYPE) }) {
            urlActions += def.type
        }
        if (def.superclass == icon && def.fields.any { isStaticMethod(it.accessFlags) && it.type == def.type }) {
            holders += def.type
        }
    }

    val (emptyList, emptyListMethod) = singleOrFail("empty list helper", emptyLists)
    val (iconDraw, iconDrawMethod, modifierType) = singleOrFail("icon painter", draws)

    val branchLengths = mutableMapOf<String, Int>()
    classDefForEach { def ->
        if (!isObfuscatedType(def.type)) return@classDefForEach
        def.methods.forEach { m ->
            if (isStaticMethod(m.accessFlags) || m.returnType != "V" || m.paramTypeStrings() != listOf(action)) {
                return@forEach
            }
            val code = m.implementation?.instructions?.toList() ?: return@forEach
            code.forEachIndexed { i, ins ->
                if (ins.opcode != Opcode.INSTANCE_OF) return@forEachIndexed
                val t = ((ins as? ReferenceInstruction)?.reference as? TypeReference)?.type ?: return@forEachIndexed
                if (t !in urlActions) return@forEachIndexed
                val end = (i + 1 until code.size).firstOrNull { code[it].opcode == Opcode.RETURN_VOID }
                    ?: return@forEachIndexed
                branchLengths[t] = minOf(branchLengths[t] ?: Int.MAX_VALUE, end - i)
            }
        }
    }
    val urlAction = branchLengths.entries
        .sortedWith(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()?.key
        ?: urlActions.firstOrNull()
        ?: throw PatchException("ChatGPT: settings URL action not resolved (candidates=${urlActions.size})")

    val holder = holders.firstOrNull()
        ?: throw PatchException("ChatGPT: icon holder not resolved by shape")

    val modifiers = mutableSetOf<Pair<String, String>>()
    classDefForEach { def ->
        if (!isObfuscatedType(def.type) || modifierType !in def.interfaces) return@classDefForEach
        val field = def.fields.singleOrNull() ?: return@classDefForEach
        if (isStaticMethod(field.accessFlags) && field.type == def.type) {
            modifiers += def.type to field.name
        }
    }
    val (modifier, modifierField) = singleOrFail("empty modifier", modifiers)

    return mapOf(
        "section" to section,
        "list" to listType!!,
        "emptyList" to emptyList,
        "emptyListMethod" to emptyListMethod,
        "row" to row,
        "icon" to icon,
        "action" to action,
        "urlAction" to urlAction,
        "iconHolder" to holder,
        "sized" to size,
        "drawable" to drawable,
        "resource" to resource,
        "menuItem" to menuItem,
        "menuItemMethod" to menuItemMethod,
        "iconDraw" to iconDraw,
        "iconDrawMethod" to iconDrawMethod,
        "modifier" to modifier,
        "modifierField" to modifierField,
        "composable" to composable,
        "unit" to unit,
        "unitField" to unitField,
    ).mapValues { (key, value) ->
        if (key.endsWith("Method") || key.endsWith("Field")) value else smaliToJavaName(value)
    }.also { state.symbols = it }
}

internal fun bakeChatGptSymbolTable(names: Map<String, String>) {
    val tableMethod = mutableClassDefBy(NAMES_CLASS).methods.first { it.name == "table" }
    val index = tableMethod.implementation!!.instructions.indexOfFirst {
        it.stringConstantOrNull() == "ZAXOR_CHATGPT_NAMES"
    }
    if (index < 0) {
        return
    }
    val register = (tableMethod.getInstruction(index) as OneRegisterInstruction).registerA
    val encoded = names.entries.joinToString(";") { "${it.key}=${it.value}" }
    tableMethod.replaceInstruction(index, "const-string/jumbo v$register, \"$encoded\"")
}

// ---------------------------------------------------------------- Shared Idempotent Hooks

/**
 * Idempotently routes every `ClipboardManager.setPrimaryClip` call in ChatGPT through
 * `ChatGptRuntime.interceptClipboard` (shared by Plain Text Copy & Clean Tracking URLs).
 */
internal fun ensureClipboardInterceptHooked(): Int {
    val state = currentState()
    if (state.clipboardHooked) return 0

    val targetRef = ImmutableMethodReference(
        RUNTIME_CLASS,
        "interceptClipboard",
        listOf("Landroid/content/ClipboardManager;", "Landroid/content/ClipData;"),
        "V",
    )
    var changed = 0
    classDefForEach { def ->
        if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        val hits = def.methods.mapNotNull { m ->
            val indices = m.implementation?.instructions?.withIndex()?.filter { (_, ins) ->
                (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                    ((ins as ReferenceInstruction).reference as? MethodReference)?.let {
                        it.definingClass == "Landroid/content/ClipboardManager;" && it.name == "setPrimaryClip"
                    } == true
            }?.map { it.index }.orEmpty()
            if (indices.isEmpty()) null else m to indices
        }
        if (hits.isEmpty()) return@classDefForEach
        val mutable = mutableClassDefBy(def)
        hits.forEach { (m, indices) ->
            val target = mutable.methods.first {
                it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
            }
            indices.forEach { i ->
                if (target.replaceVirtualWithStatic(i, target.getInstruction(i), targetRef)) {
                    changed++
                }
            }
        }
    }
    if (changed == 0) {
        throw PatchException("ChatGPT: no ClipboardManager.setPrimaryClip call site found.")
    }
    state.clipboardHooked = true
    return changed
}

/**
 * Idempotently hooks ChatGPT's Custom Tabs builder (shared by External Browser & Clean Tracking URLs).
 */
internal fun ensureCustomTabsHooked() {
    val state = currentState()
    if (state.browserHooked) return

    val tabs = mutableListOf<Pair<String, Method>>()
    classDefForEach { def ->
        if (!isObfuscatedType(def.type)) return@classDefForEach
        def.methods.forEach { m ->
            if (m.parameterTypes.isEmpty() &&
                m.returnType.startsWith("L") &&
                "androidx.browser.customtabs.extra.SHARE_STATE" in m.stringConstants()
            ) {
                tabs += def.type to m
            }
        }
    }
    val (tabType, tabMethod) = tabs.singleOrNull()
        ?: throw PatchException("ChatGPT: Custom Tabs builder not uniquely found (${tabs.size}).")
    val target = mutableClassDefBy(tabType).methods.first {
        it.name == tabMethod.name && it.parameterTypes == tabMethod.parameterTypes
    }
    val returns = target.implementation!!.instructions.withIndex()
        .filter { it.value.opcode == Opcode.RETURN_OBJECT }
        .map { it.index }
        .reversed()
    returns.forEach { idx ->
        val reg = (target.getInstruction(idx) as OneRegisterInstruction).registerA
        val regName = target.smaliRegisterName(reg)
        // Replace RETURN_OBJECT in-place so existing branch labels targeting idx execute our hook.
        target.replaceInstruction(
            idx,
            "invoke-static/range {$regName .. $regName}, $RUNTIME_CLASS->openInExternalBrowser(Ljava/lang/Object;)V",
        )
        target.addInstruction(idx + 1, "return-object $regName")
    }

    // Also clean tracking query parameters at CustomTabsIntent.launchUrl(Context, Uri) where the Uri is supplied.
    mutableClassDefByOrNull(target.returnType)?.methods?.filter { m ->
        !isStaticMethod(m.accessFlags) &&
            m.returnType == "V" &&
            m.paramTypeStrings() == listOf("Landroid/content/Context;", "Landroid/net/Uri;") &&
            m.implementation != null
    }?.forEach { launchMethod ->
        launchMethod.addInstructions(
            0,
            """
                invoke-static/range {p2 .. p2}, $RUNTIME_CLASS->cleanUri(Landroid/net/Uri;)Landroid/net/Uri;
                move-result-object p2
            """.trimIndent(),
        )
    }
    state.browserHooked = true
}

internal fun findMethodByStrings(vararg required: String): MutableMethod {
    var found: Pair<String, Method>? = null
    classDefForEach { def ->
        if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        def.methods.forEach { m ->
            val loaded = m.stringConstants()
            if (required.all { it in loaded }) {
                found = def.type to m
            }
        }
    }
    val (type, m) = found
        ?: throw PatchException("ChatGPT: method containing strings ${required.toList()} not found.")
    return mutableClassDefBy(type).methods.first {
        it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
    }
}

internal fun findSettingsClickDispatcher(names: Map<String, String>): MutableMethod {
    val actionType = "L" + names.getValue("action").replace('.', '/') + ";"
    val urlActionType = "L" + names.getValue("urlAction").replace('.', '/') + ";"
    val candidates = mutableListOf<Pair<String, Method>>()
    classDefForEach { def ->
        if (!isObfuscatedType(def.type)) return@classDefForEach
        def.methods.forEach { m ->
            if (!isStaticMethod(m.accessFlags) && m.returnType == "V" && m.paramTypeStrings() == listOf(actionType)) {
                candidates += def.type to m
            }
        }
    }
    val dispatchers = candidates.filter { (type, m) ->
        val body = classDefBy(type).methods
            .first { it.name == m.name && it.parameterTypes == m.parameterTypes }
            .implementation?.instructions ?: return@filter false
        body.any { ins ->
            ins.opcode == Opcode.INSTANCE_OF &&
                ((ins as? ReferenceInstruction)?.reference as? TypeReference)?.type == urlActionType
        }
    }
    if (dispatchers.size != 1) {
        throw PatchException("ChatGPT: settings action dispatcher not found (${dispatchers.size} of ${candidates.size}).")
    }
    val (owner, method) = dispatchers.single()
    return mutableClassDefBy(owner).methods.first {
        it.name == method.name && it.parameterTypes == method.parameterTypes
    }
}
