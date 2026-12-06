// patches/src/main/kotlin/app/zaxor/patches/netflix/shared/NetflixHookEngine.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Shared bytecode helpers for Netflix

package app.zaxor.patches.netflix.shared

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.zaxor.patches.netflix.shared.NetflixConstants.RUNTIME_CLASS
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import java.util.WeakHashMap

private class NetflixPatchState {
    var applicationDescriptor: String? = null
    var appOnCreateHooked: Boolean = false
    var homeRowsHooked: Boolean = false
    val markedFeatures = mutableSetOf<String>()
    val appliedDefaults = mutableMapOf<String, String>()
}

private val states = WeakHashMap<Any, NetflixPatchState>()

private fun currentState(): NetflixPatchState = synchronized(states) {
    states.getOrPut(packageMetadata) { NetflixPatchState() }
}

internal var resolvedApplicationDescriptor: String?
    get() = null
    set(_) {}

private object AppDescHolder {
    val map = WeakHashMap<Any, String>()
}

internal fun setNetflixApplicationClass(descriptor: String) {
    synchronized(AppDescHolder) {
        AppDescHolder.map[packageMetadata] = descriptor
    }
}

internal fun getNetflixApplicationClass(): String {
    val cached = synchronized(AppDescHolder) { AppDescHolder.map[packageMetadata] }
    if (cached != null) return cached
    throw PatchException("Netflix Application class not resolved yet; ensure BypassTamperProtection / BundleTamperBypass ran first.")
}

internal fun ensureApplicationOnCreateHooked(): MutableMethod {
    val state = currentState()
    val appType = getNetflixApplicationClass()
    val cls = mutableClassDefByOrNull(appType)
        ?: throw PatchException("Netflix Application class $appType not found in DEX")
    val onCreate = cls.methods.firstOrNull {
        it.name == "onCreate" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
    } ?: throw PatchException("Netflix Application $appType missing onCreate()")

    if (!state.appOnCreateHooked) {
        val superIdx = onCreate.instructions.indexOfFirst {
            it.opcode == Opcode.INVOKE_SUPER &&
                ((it as? ReferenceInstruction)?.reference as? MethodReference)?.name == "onCreate"
        }
        val insertIdx = if (superIdx >= 0) superIdx + 1 else 0
        onCreate.addInstruction(
            insertIdx,
            "invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->onApplicationCreate(Landroid/content/Context;)V",
        )
        state.appOnCreateHooked = true
    }
    return onCreate
}

internal fun markNetflixFeatureApplied(featureId: String) {
    val state = currentState()
    if (!state.markedFeatures.add(featureId)) return
    val onCreate = ensureApplicationOnCreateHooked()
    val insertAt = onCreate.instructions.indexOfFirst {
        it.opcode == Opcode.INVOKE_STATIC_RANGE &&
            ((it as? ReferenceInstruction)?.reference as? MethodReference)?.name == "onApplicationCreate"
    }.let { if (it >= 0) it + 1 else 0 }
    onCreate.addInstructions(
        insertAt,
        """
            const-string v0, "${escapeSmali(featureId)}"
            invoke-static {v0}, $RUNTIME_CLASS->markApplied(Ljava/lang/String;)V
        """.trimIndent(),
    )
}

internal fun applyNetflixDefault(key: String, value: String) {
    val state = currentState()
    if (state.appliedDefaults[key] == value) return
    state.appliedDefaults[key] = value
    val onCreate = ensureApplicationOnCreateHooked()
    val insertAt = onCreate.instructions.indexOfFirst {
        it.opcode == Opcode.INVOKE_STATIC_RANGE &&
            ((it as? ReferenceInstruction)?.reference as? MethodReference)?.name == "onApplicationCreate"
    }.let { if (it >= 0) it + 1 else 0 }
    onCreate.addInstructions(
        insertAt,
        """
            const-string v0, "${escapeSmali("$key=$value")}"
            invoke-static {v0}, $RUNTIME_CLASS->applyPatchDefault(Ljava/lang/String;)V
        """.trimIndent(),
    )
}

internal fun Method.stringConstants(): Set<String> = implementation?.instructions?.mapNotNull {
    ((it as? ReferenceInstruction)?.reference as? StringReference)?.string
}?.toSet().orEmpty()

internal fun Instruction.stringConstantOrNull(): String? =
    if (opcode != Opcode.CONST_STRING && opcode != Opcode.CONST_STRING_JUMBO) null
    else ((this as? ReferenceInstruction)?.reference as? StringReference)?.string

internal fun Method.paramTypeStrings(): List<String> = parameterTypes.map { it.toString() }

internal fun escapeSmali(raw: String): String = buildString(raw.length + 8) {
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
 * Wraps a `Z` (boolean) 0-arg instance method so its original return value is passed through
 * `NetflixRuntime.<runtimeMethod>(Z)Z`.
 */
internal fun MutableMethod.wrapBooleanReturn(runtimeMethod: String) {
    val insns = implementation?.instructions?.toList()
        ?: throw PatchException("Method $definingClass->$name has no implementation")
    for (i in insns.indices.reversed()) {
        val ins = insns[i]
        if (ins.opcode == Opcode.RETURN) {
            val reg = (ins as com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction).registerA
            addInstructions(
                i,
                """
                    invoke-static/range {v$reg .. v$reg}, $RUNTIME_CLASS->$runtimeMethod(Z)Z
                    move-result v$reg
                """.trimIndent(),
            )
        }
    }
}

internal fun MutableMethod.indexAfterSuperCall(superName: String): Int {
    val idx = instructions.indexOfFirst { insn ->
        insn.opcode == Opcode.INVOKE_SUPER &&
            ((insn as? ReferenceInstruction)?.reference as? MethodReference)?.name == superName
    }
    return if (idx >= 0) idx + 1 else 0
}

private const val GRAPHQL_LOMO_ON_DEPP =
    "Lcom/netflix/mediaclient/ui/home/impl/repository/graphql/transformers/depp/GraphQLLomoOnDepp;"

/**
 * Idempotently hooks Netflix's Home LoMo transformer methods (returning {@code List} of rows constructed
 * from {@code GraphQLLomoOnDepp}) through {@code NetflixRuntime.filterHomeRows(List)List}.
 * Safe to invoke from both HideGamesRowsPatch and DeclutterHomeFeedPatch without double-hooking.
 */
internal fun ensureHomeRowsFiltered() {
    val state = currentState()
    if (state.homeRowsHooked) return

    var patchedCount = 0
    classDefForEach { classDef ->
        for (method in classDef.methods) {
            if (method.returnType != "Ljava/util/List;") continue
            val impl = method.implementation ?: continue
            val createsLomoOnDepp = impl.instructions.any { ins ->
                if (ins.opcode != Opcode.INVOKE_DIRECT && ins.opcode != Opcode.INVOKE_DIRECT_RANGE) return@any false
                val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference ?: return@any false
                ref.definingClass == GRAPHQL_LOMO_ON_DEPP && ref.name == "<init>"
            }
            if (!createsLomoOnDepp) continue

            val mutableMethod = mutableClassDefBy(classDef).methods.first {
                it.name == method.name && it.parameterTypes == method.parameterTypes && it.returnType == method.returnType
            }
            val insns = mutableMethod.implementation!!.instructions.toList()
            for (i in insns.indices.reversed()) {
                val ins = insns[i]
                if (ins.opcode != Opcode.RETURN_OBJECT) continue
                val reg = (ins as OneRegisterInstruction).registerA
                mutableMethod.addInstructions(
                    i,
                    """
                        invoke-static/range {v$reg .. v$reg}, $RUNTIME_CLASS->filterHomeRows(Ljava/util/List;)Ljava/util/List;
                        move-result-object v$reg
                    """.trimIndent(),
                )
                patchedCount++
            }
        }
    }
    if (patchedCount == 0) {
        throw PatchException("Netflix home LoMo transformer methods not found")
    }
    state.homeRowsHooked = true
}
