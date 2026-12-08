// patches/src/main/kotlin/app/zaxor/patches/capcut/shared/CapCutHookEngine.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Zero-hardcoded-R8 structural CapCut hook engine (JNI NATIVE-safe)

package app.zaxor.patches.capcut.shared

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.capcut.shared.CapCutConstants.EXTENSION_PREFIX
import app.zaxor.patches.capcut.shared.CapCutConstants.HOOKS_CLASS
import app.zaxor.patches.capcut.shared.CapCutConstants.RUNTIME_CLASS
import app.zaxor.patches.capcut.shared.CapCutConstants.SETTINGS_CLASS
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.util.WeakHashMap

private const val MAIN_ACTIVITY_DESC = "Lcom/vega/main/MainActivity;"

private class CapCutRunState {
    var applicationOnCreateClass: String? = null
    var lifecycleHooked = false
    var originalVersionCode = 0
    val appliedFeatures = mutableSetOf<String>()
    val appliedDefaults = mutableSetOf<String>()
}

private val capcutRunStates = WeakHashMap<Any, CapCutRunState>()

private fun currentCapCutState(): CapCutRunState = synchronized(capcutRunStates) {
    capcutRunStates.getOrPut(packageMetadata) { CapCutRunState() }
}

internal fun setCapCutOriginalVersionCode(vc: Int) {
    currentCapCutState().originalVersionCode = vc
}

internal fun getCapCutOriginalVersionCode(): Int = currentCapCutState().originalVersionCode

internal fun Instruction.capcutMethodRef(): MethodReference? =
    (this as? ReferenceInstruction)?.reference as? MethodReference

internal fun Instruction.capcutFieldRef(): FieldReference? =
    (this as? ReferenceInstruction)?.reference as? FieldReference

internal fun Instruction.capcutStringRef(): String? =
    ((this as? ReferenceInstruction)?.reference as? StringReference)?.string

internal fun Instruction.capcutIntLiteral(): Int? =
    (this as? NarrowLiteralInstruction)?.narrowLiteral

internal fun Method.isPatchableBytecode(): Boolean =
    implementation != null && !AccessFlags.NATIVE.isSet(accessFlags) && !AccessFlags.ABSTRACT.isSet(accessFlags)

internal fun MutableMethod.capcutLocalRegisterCount(): Int {
    val impl = implementation ?: return 0
    val thisSlot = if (AccessFlags.STATIC.isSet(accessFlags)) 0 else 1
    val paramWords = parameterTypes.sumOf { p -> if (p.toString() == "J" || p.toString() == "D") 2 else 1 }
    return (impl.registerCount - (thisSlot + paramWords)).coerceAtLeast(0)
}

internal fun capcutInvokeArgs(insn: Instruction): String? = when (insn) {
    is FiveRegisterInstruction -> {
        val regs = listOf(insn.registerC, insn.registerD, insn.registerE, insn.registerF, insn.registerG)
            .take(insn.registerCount)
        "{ ${regs.joinToString(", ") { "v$it" }} }"
    }
    is RegisterRangeInstruction -> {
        val start = insn.startRegister
        val end = start + insn.registerCount - 1
        "{ v$start .. v$end }"
    }
    else -> null
}

internal fun isCapCutSubtypeOf(typeDesc: String, targetBase: String): Boolean {
    if (typeDesc == targetBase) return true
    var cursor: String? = typeDesc
    var hops = 0
    while (cursor != null && cursor != "Ljava/lang/Object;" && hops++ < 16) {
        if (cursor == targetBase) return true
        val def = classDefByOrNull(cursor) ?: break
        cursor = def.superclass
    }
    val stopped = cursor ?: typeDesc
    if (targetBase == "Landroid/view/View;") {
        return stopped == "Landroid/view/View;" || stopped == "Landroid/view/ViewGroup;" ||
            stopped.startsWith("Landroid/widget/") || stopped.startsWith("Landroid/webkit/WebView")
    }
    return false
}

internal fun Document.capcutEl(
    tag: String,
    vararg attrs: Pair<String, String>,
    children: List<Element> = emptyList(),
): Element = createElement(tag).apply {
    for ((k, v) in attrs) setAttribute(k, v)
    for (c in children) appendChild(c)
}

internal fun resolveCapCutApplicationOnCreate(): MutableMethod {
    val state = currentCapCutState()
    state.applicationOnCreateClass?.let { cached ->
        return mutableClassDefBy(cached).methods.single {
            it.name == "onCreate" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.isPatchableBytecode()
        }
    }

    var appClassName = "com.vega.launcher.ScaffoldApplication"
    document("AndroidManifest.xml").use { manifest ->
        val app = manifest.getElementsByTagName("application").item(0) as? Element
        val declared = app?.getAttribute("android:name").orEmpty().trim()
        if (declared.isNotEmpty()) {
            val pkg = (manifest.getElementsByTagName("manifest").item(0) as? Element)?.getAttribute("package")
                ?: CapCutConstants.PACKAGE_NAME
            appClassName = when {
                declared.startsWith(".") -> pkg + declared
                !declared.contains('.') -> "$pkg.$declared"
                else -> declared
            }
        }
    }

    var cursor: String? = "L${appClassName.replace('.', '/')};"
    while (cursor != null && cursor != "Landroid/app/Application;" && cursor != "Ljava/lang/Object;") {
        val def = classDefByOrNull(cursor) ?: break
        val onCreate = def.methods.firstOrNull {
            it.name == "onCreate" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.isPatchableBytecode()
        }
        if (onCreate != null) {
            state.applicationOnCreateClass = def.type
            return mutableClassDefBy(def.type).methods.single {
                it.name == "onCreate" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.isPatchableBytecode()
            }
        }
        cursor = def.superclass
    }

    throw PatchException("CapCut: Could not locate patchable Application.onCreate() starting from $appClassName")
}

internal fun ensureCapCutLifecycleHooked() {
    val state = currentCapCutState()
    if (state.lifecycleHooked) return

    val appOnCreate = resolveCapCutApplicationOnCreate()
    appOnCreate.addInstruction(
        0,
        "invoke-static/range { p0 .. p0 }, $RUNTIME_CLASS->onApplicationCreate(Landroid/app/Application;)V",
    )

    classDefByOrNull(MAIN_ACTIVITY_DESC)?.let { def ->
        val mutCls = mutableClassDefBy(def.type)
        mutCls.methods.firstOrNull {
            it.name == "onNewIntent" &&
                it.parameterTypes.map(CharSequence::toString) == listOf("Landroid/content/Intent;") &&
                it.returnType == "V" &&
                it.isPatchableBytecode()
        }?.addInstruction(
            0,
            "invoke-static/range { p0 .. p1 }, $RUNTIME_CLASS->onActivityNewIntent(Landroid/app/Activity;Landroid/content/Intent;)V",
        )
    }

    state.lifecycleHooked = true
}

internal fun markCapCutFeatureApplied(featureId: String) {
    ensureCapCutLifecycleHooked()
    val state = currentCapCutState()
    if (!state.appliedFeatures.add(featureId)) return
    val onCreate = resolveCapCutApplicationOnCreate()
    if (onCreate.capcutLocalRegisterCount() < 1) {
        throw PatchException("CapCut: Application.onCreate has no local register for markApplied($featureId)")
    }
    val escaped = featureId.replace("\\", "\\\\").replace("\"", "\\\"")
    onCreate.addInstructions(
        0,
        """
            const-string v0, "$escaped"
            invoke-static { v0 }, $SETTINGS_CLASS->markApplied(Ljava/lang/String;)V
        """.trimIndent(),
    )
}

internal fun applyCapCutDefault(key: String, value: String) {
    ensureCapCutLifecycleHooked()
    val pair = "$key=$value"
    val state = currentCapCutState()
    if (!state.appliedDefaults.add(pair)) return
    val onCreate = resolveCapCutApplicationOnCreate()
    if (onCreate.capcutLocalRegisterCount() < 1) {
        throw PatchException("CapCut: Application.onCreate has no local register for applyCapCutDefault($key)")
    }
    val escaped = pair.replace("\\", "\\\\").replace("\"", "\\\"")
    onCreate.addInstructions(
        0,
        """
            const-string v0, "$escaped"
            invoke-static { v0 }, $SETTINGS_CLASS->applyPatchDefault(Ljava/lang/String;)V
        """.trimIndent(),
    )
}

internal fun hookCapCutEarlyReturnVoid(method: MutableMethod, hooksBoolMethod: String): Boolean {
    if (!method.isPatchableBytecode() || method.capcutLocalRegisterCount() < 1) return false
    val original = method.getInstruction(0)
    method.addInstructionsWithLabels(
        0,
        """
            invoke-static {}, $HOOKS_CLASS->$hooksBoolMethod()Z
            move-result v0
            if-eqz v0, :capcut_x0r_continue
            return-void
        """.trimIndent(),
        ExternalLabel("capcut_x0r_continue", original),
    )
    return true
}

internal fun hookCapCutEarlyReturnFalse(method: MutableMethod, hooksBoolMethod: String): Boolean {
    if (!method.isPatchableBytecode() || method.capcutLocalRegisterCount() < 1) return false
    val original = method.getInstruction(0)
    method.addInstructionsWithLabels(
        0,
        """
            invoke-static {}, $HOOKS_CLASS->$hooksBoolMethod()Z
            move-result v0
            if-eqz v0, :capcut_x0r_continue
            const/4 v0, 0x0
            return v0
        """.trimIndent(),
        ExternalLabel("capcut_x0r_continue", original),
    )
    return true
}

internal fun findCapCutClasses(predicate: (ClassDef) -> Boolean): List<String> {
    val result = mutableListOf<String>()
    classDefForEach { cls ->
        if (!cls.type.startsWith(EXTENSION_PREFIX) && predicate(cls)) {
            result += cls.type
        }
    }
    return result
}
