// patches/src/main/kotlin/app/zaxor/patches/messenger/shared/MessengerHookEngine.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Shared bytecode hook engine & Redex scanner

package app.zaxor.patches.messenger.shared

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.messenger.shared.MessengerConstants.APP_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.APPEARANCE_NAV_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPONENT_FACTORY_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.FB_USER_SESSION
import app.zaxor.patches.messenger.shared.MessengerConstants.IMMUTABLE_LIST
import app.zaxor.patches.messenger.shared.MessengerConstants.MEDIA_VIEW_FRAGMENT_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.PRIVACY_SAFETY_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.QUICKSNAP_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.RUNTIME_CLASS
import app.zaxor.patches.messenger.shared.MessengerConstants.THREAD_KEY_TYPE
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.instruction.SwitchPayload
import com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference
import com.android.tools.smali.dexlib2.iface.value.StringEncodedValue
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import java.util.WeakHashMap

internal class MessengerRunState {
    var lifecycleHooked = false
    var factoryHooked = false
    var mediaViewFragmentHooked = false
    var ephemeralMediaActionHooked = false
    var tabConfigHooked = false
    var callButtonsHooked = false
    var storyRingHooked = false
    var searchSectionsHooked = false
    val markedFeatures = LinkedHashSet<String>()
    val appliedDefaults = LinkedHashSet<String>()
    var appOnCreateMethod: MutableMethod? = null
    var redexStringTables: Map<String, Map<Int, String>>? = null
    val hookedPluginGateMethods = LinkedHashSet<String>()
}

private val runStates = WeakHashMap<Any, MessengerRunState>()

internal fun messengerRunState(): MessengerRunState =
    synchronized(runStates) {
        runStates.getOrPut(packageMetadata) { MessengerRunState() }
    }

internal fun Method.hookId(): String =
    "$definingClass->$name(${parameterTypes.joinToString("")})$returnType"

internal fun Method.entrySignature(): String =
    "$name(${parameterTypes.joinToString("")})$returnType"

internal fun Method.parameterWordCount(): Int =
    parameterTypes.sumOf { if (it.toString() == "J" || it.toString() == "D") 2 else 1 } +
        if (AccessFlags.STATIC.isSet(accessFlags)) 0 else 1

internal fun Method.localRegisterCount(): Int {
    val impl = implementation ?: return 0
    return (impl.registerCount - parameterWordCount()).coerceAtLeast(0)
}

internal fun Method.parameterRegister(oneBasedParamIndex: Int): Int {
    val impl = implementation ?: return 0
    var reg = impl.registerCount - parameterWordCount()
    if (!AccessFlags.STATIC.isSet(accessFlags)) {
        if (oneBasedParamIndex == 0) return reg
        reg += 1
    }
    for (i in 0 until parameterTypes.size) {
        val paramNum = if (AccessFlags.STATIC.isSet(accessFlags)) i else i + 1
        if (paramNum == oneBasedParamIndex) return reg
        val t = parameterTypes[i].toString()
        reg += if (t == "J" || t == "D") 2 else 1
    }
    return reg
}

internal fun Method.stringConstants(): Set<String> {
    val impl = implementation ?: return emptySet()
    val out = LinkedHashSet<String>()
    for (ins in impl.instructions) {
        if (ins.opcode == Opcode.CONST_STRING || ins.opcode == Opcode.CONST_STRING_JUMBO) {
            val ref = (ins as? ReferenceInstruction)?.reference as? StringReference
            if (ref != null) out.add(ref.string)
        }
    }
    return out
}

internal fun ClassDef.redexOriginalName(): String? {
    val f = fields.firstOrNull { it.name == "__redex_internal_original_name" } ?: return null
    return (f.initialValue as? StringEncodedValue)?.value
}

internal fun Method.jumpTargets(): Set<Int> {
    val code = implementation?.instructions?.toList() ?: return emptySet()
    val addresses = IntArray(code.size + 1)
    for (i in code.indices) addresses[i + 1] = addresses[i] + code[i].codeUnits
    val indexAt = HashMap<Int, Int>(code.size * 2)
    for (i in code.indices) indexAt[addresses[i]] = i
    val targets = LinkedHashSet<Int>()
    for (i in code.indices) {
        val ins = code[i]
        if (ins is OffsetInstruction && ins.opcode != Opcode.FILL_ARRAY_DATA) {
            val landing = indexAt[addresses[i] + ins.codeOffset]
            if (landing != null) {
                if (ins.opcode == Opcode.PACKED_SWITCH || ins.opcode == Opcode.SPARSE_SWITCH) {
                    val payload = code[landing] as? SwitchPayload
                    payload?.switchElements?.forEach { el ->
                        indexAt[addresses[i] + el.offset]?.let(targets::add)
                    }
                } else {
                    targets.add(landing)
                }
            }
        }
    }
    return targets
}

internal fun List<Instruction>.branchTarget(index: Int): Int {
    val addresses = IntArray(size + 1)
    for (i in indices) addresses[i + 1] = addresses[i] + this[i].codeUnits
    val ins = this[index] as? OffsetInstruction ?: return -1
    val targetAddr = addresses[index] + ins.codeOffset
    for (i in indices) {
        if (addresses[i] == targetAddr) return i
    }
    return -1
}

internal fun Instruction.invokeRegisters(): List<Int> = when (this) {
    is FiveRegisterInstruction -> listOf(registerC, registerD, registerE, registerF, registerG).take(registerCount)
    is RegisterRangeInstruction -> (startRegister until startRegister + registerCount).toList()
    else -> emptyList()
}

internal fun MutableMethod.indexAfterSuperCall(methodName: String): Int {
    val insns = implementation?.instructions?.toList().orEmpty()
    if (methodName == "<init>") {
        val selfReg = parameterRegister(0)
        for (i in insns.indices) {
            val ins = insns[i]
            if (ins.opcode == Opcode.INVOKE_DIRECT || ins.opcode == Opcode.INVOKE_DIRECT_RANGE) {
                val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference
                if (ref?.name == "<init>" && ins.invokeRegisters().firstOrNull() == selfReg) {
                    return i + 1
                }
            }
        }
        return 0
    }
    for (i in insns.indices) {
        val ins = insns[i]
        if (ins.opcode == Opcode.INVOKE_SUPER || ins.opcode == Opcode.INVOKE_SUPER_RANGE) {
            val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference
            if (ref?.name == methodName) return i + 1
        }
    }
    return 0
}

/**
 * Walks up the class hierarchy from [startClass] to find the first concrete implementation
 * of [methodName] with matching [paramTypes].
 */
internal fun declaredInHierarchy(
    startClass: String,
    methodName: String,
    vararg paramTypes: String,
): MutableMethod {
    val wanted = paramTypes.toList()
    var current: String? = startClass
    var depth = 0
    while (current != null && depth++ < 20) {
        val cls = classDefByOrNull(current) ?: break
        val match = cls.methods.firstOrNull { m ->
            m.name == methodName &&
                m.parameterTypes.map { it.toString() } == wanted &&
                m.implementation != null
        }
        if (match != null) {
            return mutableClassDefBy(cls).methods.first { it.hookId() == match.hookId() }
        }
        current = cls.superclass
    }
    throw PatchException("Messenger: Could not find $methodName(${wanted.joinToString("")}) in hierarchy of $startClass")
}

/**
 * Ensures MessengerApplication.onCreate (or its concrete Application superclass onCreate) invokes
 * MessengerRuntime.onApplicationCreate(Application) once, and ensures M4aAppComponentFactory
 * lets app.zaxor.extension.messenger.* activities launch even during cold start.
 */
internal fun ensureMessengerLifecycleHooked(): MutableMethod {
    val state = messengerRunState()
    ensureComponentFactoryBypassed()
    state.appOnCreateMethod?.let { return it }

    val appCls = mutableClassDefByOrNull(APP_CLASS)
        ?: throw PatchException("Messenger: Missing $APP_CLASS")

    val existingOnCreate = appCls.methods.firstOrNull {
        it.name == "onCreate" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
    }
    val targetMethod: MutableMethod = if (existingOnCreate != null) {
        existingOnCreate
    } else {
        // Synthesize MessengerApplication.onCreate() calling super.onCreate() with 2 registers (v0 + p0).
        val superType = appCls.superclass ?: "Landroid/app/Application;"
        val impl = MutableMethodImplementation(2)
        val synthesized = ImmutableMethod(
            APP_CLASS,
            "onCreate",
            emptyList(),
            "V",
            AccessFlags.PUBLIC.value,
            null,
            null,
            impl,
        ).toMutable()
        synthesized.addInstructions(
            0,
            """
                invoke-super {p0}, $superType->onCreate()V
                return-void
            """.trimIndent(),
        )
        appCls.methods.add(synthesized)
        synthesized
    }

    if (!state.lifecycleHooked) {
        val insertIdx = targetMethod.indexAfterSuperCall("onCreate")
        targetMethod.addInstruction(
            insertIdx,
            "invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->onApplicationCreate(Landroid/app/Application;)V",
        )
        state.lifecycleHooked = true
    }
    state.appOnCreateMethod = targetMethod
    return targetMethod
}

/**
 * Hooks M4aAppComponentFactory.instantiateActivity so launching MessengerSettingsActivity on a cold
 * process never gets hijacked into Meta's FbMainActivity splash screen.
 */
internal fun ensureComponentFactoryBypassed() {
    val state = messengerRunState()
    if (state.factoryHooked) return
    val factoryCls = mutableClassDefByOrNull(COMPONENT_FACTORY_CLASS) ?: return
    val instAct = factoryCls.methods.firstOrNull { m ->
        m.name == "instantiateActivity" &&
            m.parameterTypes.map { it.toString() } == listOf(
                "Ljava/lang/ClassLoader;",
                "Ljava/lang/String;",
                "Landroid/content/Intent;",
            ) &&
            m.returnType == "Landroid/app/Activity;" &&
            m.implementation != null
    } ?: return

    if (instAct.localRegisterCount() < 1) return
    val origFirst = instAct.getInstruction(0)
    instAct.addInstructionsWithLabels(
        0,
        """
            invoke-static/range {p1 .. p3}, $RUNTIME_CLASS->tryInstantiateExtensionActivity(Ljava/lang/ClassLoader;Ljava/lang/String;Landroid/content/Intent;)Landroid/app/Activity;
            move-result-object v0
            if-eqz v0, :stock_instantiate
            return-object v0
        """.trimIndent(),
        ExternalLabel("stock_instantiate", origFirst),
    )
    state.factoryHooked = true
}

internal fun markMessengerFeatureApplied(featureId: String) {
    val state = messengerRunState()
    if (!state.markedFeatures.add(featureId)) return
    val onCreate = ensureMessengerLifecycleHooked()
    if (onCreate.localRegisterCount() < 1) {
        throw PatchException("Messenger: Application.onCreate needs at least 1 local register")
    }
    // Insert at index 0 (before super.onCreate) so no post-super local register can ever be clobbered
    onCreate.addInstructions(
        0,
        """
            const-string v0, "$featureId"
            invoke-static {v0}, $RUNTIME_CLASS->markApplied(Ljava/lang/String;)V
        """.trimIndent(),
    )
}

internal fun applyMessengerDefault(key: String, value: String) {
    val pair = "$key=$value"
    val state = messengerRunState()
    if (!state.appliedDefaults.add(pair)) return
    val onCreate = ensureMessengerLifecycleHooked()
    if (onCreate.localRegisterCount() < 1) {
        throw PatchException("Messenger: Application.onCreate needs at least 1 local register")
    }
    onCreate.addInstructions(
        0,
        """
            const-string v0, "$pair"
            invoke-static {v0}, $RUNTIME_CLASS->applyPatchDefault(Ljava/lang/String;)V
        """.trimIndent(),
    )
}

/**
 * Decodes Redex static `(I)String` switch tables once per patching run so plugin kill-switches stored
 * in Redex string pools are discovered identically to literal `const-string` loads.
 */
internal fun redexStringTables(): Map<String, Map<Int, String>> {
    val state = messengerRunState()
    state.redexStringTables?.let { return it }
    val tables = LinkedHashMap<String, Map<Int, String>>()
    classDefForEach { cls ->
        if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        for (method in cls.methods) {
            if (!AccessFlags.STATIC.isSet(method.accessFlags) ||
                method.returnType != "Ljava/lang/String;" ||
                method.parameterTypes.size != 1 ||
                method.parameterTypes[0].toString() != "I"
            ) continue
            val code = method.implementation?.instructions?.toList() ?: continue
            val first = code.firstOrNull() ?: continue
            if (first.opcode != Opcode.PACKED_SWITCH && first.opcode != Opcode.SPARSE_SWITCH) continue
            val switchIns = first as? OffsetInstruction ?: continue
            val addresses = IntArray(code.size + 1)
            for (i in code.indices) addresses[i + 1] = addresses[i] + code[i].codeUnits
            val indexAt = HashMap<Int, Int>(code.size * 2)
            for (i in code.indices) indexAt[addresses[i]] = i
            val payload = indexAt[switchIns.codeOffset]?.let(code::get) as? SwitchPayload ?: continue
            val cases = HashMap<Int, String>(payload.switchElements.size * 2)
            for (el in payload.switchElements) {
                val at = indexAt[el.offset] ?: continue
                val load = code[at]
                val ret = code.getOrNull(at + 1) ?: continue
                if ((load.opcode == Opcode.CONST_STRING || load.opcode == Opcode.CONST_STRING_JUMBO) &&
                    ret.opcode == Opcode.RETURN_OBJECT &&
                    (ret as OneRegisterInstruction).registerA == (load as OneRegisterInstruction).registerA
                ) {
                    val str = ((load as ReferenceInstruction).reference as? StringReference)?.string
                    if (str != null) cases[el.key] = str
                }
            }
            if (cases.isNotEmpty()) {
                tables[method.hookId()] = cases
            }
        }
    }
    state.redexStringTables = tables
    return tables
}

internal fun Method.allResolvedStrings(tables: Map<String, Map<Int, String>>): Set<String> {
    val code = implementation?.instructions?.toList() ?: return emptySet()
    val out = LinkedHashSet<String>()
    for (i in code.indices) {
        val ins = code[i]
        if (ins.opcode == Opcode.CONST_STRING || ins.opcode == Opcode.CONST_STRING_JUMBO) {
            ((ins as? ReferenceInstruction)?.reference as? StringReference)?.string?.let(out::add)
        } else if (ins.opcode == Opcode.INVOKE_STATIC && i > 0) {
            val call = ins as? FiveRegisterInstruction ?: continue
            if (call.registerCount != 1) continue
            val ref = ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.toString() ?: continue
            val table = tables[ref] ?: continue
            val prev = code[i - 1]
            if (prev.opcode in setOf(Opcode.CONST_4, Opcode.CONST_16, Opcode.CONST) &&
                (prev as? OneRegisterInstruction)?.registerA == call.registerC
            ) {
                val key = (prev as? NarrowLiteralInstruction)?.narrowLiteral ?: continue
                table[key]?.let(out::add)
            }
        }
    }
    return out
}

/**
 * Dynamically discovers and hooks Meta plugin composite kill-switch boolean gates matching [anchors]
 * (both direct string literals and Redex string-table lookups) WITHOUT hardcoding any obfuscated
 * sentinel class name! Reads the composite's own cached field & disabled sentinel directly from each
 * gate's validated bytecode structure.
 *
 * @return number of plugin gate methods hooked
 */
internal fun hookPluginGates(
    featureId: String,
    anchors: Set<String>,
    required: Boolean = true,
): Int {
    val tables = redexStringTables()
    val state = messengerRunState()
    val matches = mutableListOf<Pair<ClassDef, Method>>()

    classDefForEach { cls ->
        if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        for (method in cls.methods) {
            val isStatic = AccessFlags.STATIC.isSet(method.accessFlags)
            val isPluginGateSig = method.returnType == "Z" &&
                method.implementation != null &&
                (method.parameterTypes.isEmpty() ||
                    (isStatic && method.parameterTypes.size == 1 && method.parameterTypes[0].toString() == cls.type))
            if (!isPluginGateSig) continue
            val strings = method.allResolvedStrings(tables)
            if (strings.any { it in anchors }) {
                matches.add(cls to method)
            }
        }
    }

    var hooked = 0
    for ((cls, method) in matches) {
        val id = method.hookId()
        if (!state.hookedPluginGateMethods.add("$featureId::$id")) continue
        val mutable = mutableClassDefBy(cls).methods.first { it.hookId() == id }
        if (mutable.injectDynamicPluginGate(featureId)) {
            hooked++
        }
    }

    if (required && hooked == 0) {
        throw PatchException("Messenger [$featureId]: No plugin gate matched anchors $anchors")
    }
    return hooked
}

/**
 * Validates the composite plugin cache gate shape (head IGET_OBJECT cache read + tail
 * IGET_OBJECT / SGET_OBJECT sentinel / IF_EQ / RETURN / RETURN) and injects a live toggle check.
 * Falls back cleanly to a simple boolean return guard for non-cached `()Z` kill-switch methods.
 */
internal fun MutableMethod.injectDynamicPluginGate(featureId: String): Boolean {
    if (localRegisterCount() < 1) return false
    val code = implementation?.instructions?.toList() ?: return false
    if (code.isEmpty()) return false

    val head = if (code.first().opcode == Opcode.MOVE_OBJECT_FROM16) 1 else 0
    val tail = if (code.size >= 5) code.takeLast(5) else emptyList()
    val hasSelf = !AccessFlags.STATIC.isSet(accessFlags) || parameterTypes.size == 1
    val isCachedComposite = hasSelf && tail.size == 5 &&
        code.getOrNull(head)?.opcode == Opcode.IGET_OBJECT &&
        tail.map { it.opcode } == listOf(
            Opcode.IGET_OBJECT,
            Opcode.SGET_OBJECT,
            Opcode.IF_EQ,
            Opcode.RETURN,
            Opcode.RETURN,
        ) &&
        (tail[0] as? ReferenceInstruction)?.reference == (code[head] as? ReferenceInstruction)?.reference

    val self = implementation!!.registerCount - 1
    val requiredLocals = if (self < 16) 1 else 2
    if (isCachedComposite && localRegisterCount() >= requiredLocals) {
        val cacheField = (code[head] as ReferenceInstruction).reference
        val disabledSentinel = (tail[1] as ReferenceInstruction).reference
        val (readCache, writeCache) = if (self < 16) {
            "iget-object v0, v$self, $cacheField" to "iput-object v0, v$self, $cacheField"
        } else {
            "move-object/from16 v0, v$self\niget-object v0, v0, $cacheField" to
                "move-object/from16 v1, v$self\niput-object v0, v1, $cacheField"
        }
        addInstructionsWithLabels(
            0,
            """
                $readCache
                if-nez v0, :stock_gate
                const-string v0, "$featureId"
                invoke-static {v0}, $RUNTIME_CLASS->isFeatureEnabled(Ljava/lang/String;)Z
                move-result v0
                if-eqz v0, :stock_gate
                sget-object v0, $disabledSentinel
                $writeCache
                const/4 v0, 0x0
                return v0
            """.trimIndent(),
            ExternalLabel("stock_gate", getInstruction(0)),
        )
        return true
    }

    // Standard non-cached boolean kill switch
    addInstructionsWithLabels(
        0,
        """
            const-string v0, "$featureId"
            invoke-static {v0}, $RUNTIME_CLASS->isFeatureEnabled(Ljava/lang/String;)Z
            move-result v0
            if-eqz v0, :stock_gate
            const/4 v0, 0x0
            return v0
        """.trimIndent(),
        ExternalLabel("stock_gate", getInstruction(0)),
    )
    return true
}

/**
 * Prepends a live toggle guard at index 0 of a void, boolean, or object-returning method.
 */
internal fun MutableMethod.injectRuntimeGuard(
    runtimeBooleanMethod: String,
    earlyReturnSmali: String,
) {
    injectStaticGuard(RUNTIME_CLASS, runtimeBooleanMethod, earlyReturnSmali)
}

/**
 * Prepends a live toggle guard calling any 0-arg boolean static helper on [helperClass].
 */
internal fun MutableMethod.injectStaticGuard(
    helperClass: String,
    booleanMethodName: String,
    earlyReturnSmali: String,
) {
    if (localRegisterCount() < 1) {
        throw PatchException("Messenger: Method ${hookId()} has no scratch local register for guard")
    }
    addInstructionsWithLabels(
        0,
        """
            invoke-static {}, $helperClass->$booleanMethodName()Z
            move-result v0
            if-eqz v0, :stock_behavior
            $earlyReturnSmali
        """.trimIndent(),
        ExternalLabel("stock_behavior", getInstruction(0)),
    )
}

/**
 * Hooks MediaViewFragment's View Once factory methods (containing "is_view_once_message" & "should_block_screenshots")
 * exactly once per patch run so both AllowScreenshotsPatch and SaveQuicksnapViewOncePatch can sanitize arguments cleanly.
 */
internal fun ensureMediaViewFragmentHooked(): Boolean {
    val state = messengerRunState()
    if (state.mediaViewFragmentHooked) return true
    val cls = mutableClassDefByOrNull(MEDIA_VIEW_FRAGMENT_CLASS) ?: return false
    var hooked = 0
    for (m in cls.methods) {
        if (!AccessFlags.STATIC.isSet(m.accessFlags)) continue
        if (m.returnType != MEDIA_VIEW_FRAGMENT_CLASS || m.implementation == null) continue
        val strings = m.stringConstants()
        if ("is_view_once_message" !in strings || "should_block_screenshots" !in strings) continue
        val code = m.implementation!!.instructions.toList()
        val retIndices = code.indices.filter { code[it].opcode == Opcode.RETURN_OBJECT }
        for (retIdx in retIndices.sortedDescending()) {
            val retReg = (code[retIdx] as OneRegisterInstruction).registerA
            m.replaceInstruction(
                retIdx,
                "invoke-static/range {v$retReg .. v$retReg}, $QUICKSNAP_CLASS->onMediaViewFragmentCreated(Ljava/lang/Object;)V",
            )
            m.addInstruction(retIdx + 1, "return-object v$retReg")
            hooked++
        }
    }
    if (hooked > 0) {
        state.mediaViewFragmentHooked = true
        return true
    }
    return false
}

/**
 * Hooks ExecuteEphemeralMediaAction GraphQL reporter (e.g. X.82M.A00(FbUserSession, 82M, String msgId, String actionType)V)
 * once per patch run so both QuicksnapViewOnceReplayPatch ("SEEN"/"REPLAY") and AllowScreenshotsPatch ("SCREENSHOT")
 * neutralize server notifications cleanly without duplicate hooks.
 */
internal fun ensureEphemeralMediaActionHooked(): Boolean {
    val state = messengerRunState()
    if (state.ephemeralMediaActionHooked) return true
    val targets = LinkedHashSet<Pair<String, String>>()
    classDefForEach { cls ->
        if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        for (m in cls.methods) {
            if (m.returnType != "V" || m.implementation == null) continue
            if (m.localRegisterCount() < 1) continue
            val strings = m.stringConstants()
            if ("ExecuteEphemeralMediaAction" in strings && "action_type" in strings) {
                targets.add(cls.type to m.hookId())
            }
        }
    }
    var hooked = 0
    for ((clsType, methodId) in targets) {
        val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
        val isStatic = AccessFlags.STATIC.isSet(m.accessFlags)
        val lastStringPos = m.parameterTypes.indexOfLast { it.toString() == "Ljava/lang/String;" }
        if (lastStringPos < 0) continue
        val paramIndex = if (isStatic) lastStringPos else lastStringPos + 1
        val actionReg = m.parameterRegister(paramIndex)
        m.addInstructionsWithLabels(
            0,
            """
                move-object/from16 v0, v$actionReg
                invoke-static {v0}, $QUICKSNAP_CLASS->shouldBlockEphemeralAction(Ljava/lang/String;)Z
                move-result v0
                if-eqz v0, :stock_ephemeral_action
                return-void
            """.trimIndent(),
            ExternalLabel("stock_ephemeral_action", m.getInstruction(0)),
        )
        hooked++
    }
    if (hooked > 0) {
        state.ephemeralMediaActionHooked = true
        return true
    }
    return false
}

/**
 * Hooks MessengerTabConfigurationCreator.createTabConfiguration once per run so HideStoriesTab,
 * ShowHiddenTabs, HidePeopleTab, HideNotificationsTab, and RemoveMetaAi all filter/inject tabs cleanly.
 */
internal fun ensureTabConfigHooked(): Boolean {
    val state = messengerRunState()
    if (state.tabConfigHooked) return true
    var target: Pair<String, String>? = null
    classDefForEach { cls ->
        if (target != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        for (m in cls.methods) {
            if (AccessFlags.STATIC.isSet(m.accessFlags) || m.implementation == null) continue
            if (m.parameterTypes.map { it.toString() } != listOf("Landroid/content/Context;", FB_USER_SESSION)) continue
            if ("MessengerTabConfigurationCreator.createTabConfiguration" in m.stringConstants()) {
                target = cls.type to m.hookId()
                break
            }
        }
    }
    val (clsType, methodId) = target ?: return false
    val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
    val code = m.implementation!!.instructions.toList()
    // Find trailing invoke-direct <Config>-><init>(Ljava/util/List;Ljava/util/List;)V
    val ctorIdx = code.indexOfLast { ins ->
        ins.opcode == Opcode.INVOKE_DIRECT &&
            ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.let { ref ->
                ref.name == "<init>" && ref.parameterTypes.map { it.toString() } ==
                    listOf("Ljava/util/List;", "Ljava/util/List;")
            } == true
    }
    if (ctorIdx < 0) return false
    val regs = code[ctorIdx].invokeRegisters()
    if (regs.size < 3) return false
    val listReg = regs[1]
    // Find new-instance right before or preceding ctorIdx so we insert safely before it
    var insertAt = ctorIdx
    for (i in (ctorIdx - 1) downTo 0) {
        if (code[i].opcode == Opcode.NEW_INSTANCE &&
            (code[i] as OneRegisterInstruction).registerA == regs[0]
        ) {
            insertAt = i
            break
        }
    }
    m.addInstructions(
        insertAt,
        """
            invoke-static/range {v$listReg .. v$listReg}, $APPEARANCE_NAV_CLASS->filterAndInjectTabs(Ljava/util/List;)Ljava/util/List;
            move-result-object v$listReg
        """.trimIndent(),
    )
    state.tabConfigHooked = true
    return true
}

/**
 * Hooks the 2 call-button builders ("audio_call_button", "video_call_button") and all their list callers
 * once per run so HideCallButtonsPatch and ConfirmBeforeCallPatch coexist with zero duplicate hooks.
 */
internal fun ensureCallButtonsHooked(): Boolean {
    val state = messengerRunState()
    if (state.callButtonsHooked) return true
    var audioBuilder: Pair<String, String>? = null
    var videoBuilder: Pair<String, String>? = null
    classDefForEach { cls ->
        if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        for (m in cls.methods) {
            if (m.implementation == null || m.returnType == "V" || m.returnType.length <= 1) continue
            val params = m.parameterTypes.map { it.toString() }
            if (THREAD_KEY_TYPE !in params) continue
            val strs = m.stringConstants()
            if (audioBuilder == null && "audio_call_button" in strs && "video_call_button" !in strs) {
                audioBuilder = cls.type to m.hookId()
            } else if (videoBuilder == null && "video_call_button" in strs && "audio_call_button" !in strs) {
                videoBuilder = cls.type to m.hookId()
            }
        }
    }
    val audio = audioBuilder ?: return false
    val video = videoBuilder ?: return false
    val audioMethodId = audio.second
    val videoMethodId = video.second

    // 1) Hook both builders at return-object to wrap click listeners for ConfirmBeforeCall
    var hooked = 0
    for ((pair, isVideo) in listOf(audio to false, video to true)) {
        val m = mutableClassDefBy(pair.first).methods.first { it.hookId() == pair.second }
        if (m.localRegisterCount() < 1) continue
        val code = m.implementation!!.instructions.toList()
        val rets = code.indices.filter { code[it].opcode == Opcode.RETURN_OBJECT }
        val vidFlag = if (isVideo) "0x1" else "0x0"
        val retType = m.returnType
        for (retIdx in rets.sortedDescending()) {
            val retReg = (code[retIdx] as OneRegisterInstruction).registerA
            if (retReg < 16) {
                val scratch = if (retReg != 0) 0 else if (m.localRegisterCount() >= 2) 1 else continue
                m.replaceInstruction(retIdx, "const/4 v$scratch, $vidFlag")
                m.addInstructions(
                    retIdx + 1,
                    """
                        invoke-static {v$retReg, v$scratch}, $PRIVACY_SAFETY_CLASS->wrapCallButtonConfirm(Ljava/lang/Object;Z)Ljava/lang/Object;
                        move-result-object v$retReg
                        check-cast v$retReg, $retType
                        return-object v$retReg
                    """.trimIndent(),
                )
                hooked++
            } else if (m.localRegisterCount() >= 2) {
                m.replaceInstruction(retIdx, "move-object/from16 v0, v$retReg")
                m.addInstructions(
                    retIdx + 1,
                    """
                        const/4 v1, $vidFlag
                        invoke-static {v0, v1}, $PRIVACY_SAFETY_CLASS->wrapCallButtonConfirm(Ljava/lang/Object;Z)Ljava/lang/Object;
                        move-result-object v0
                        check-cast v0, $retType
                        return-object v0
                    """.trimIndent(),
                )
                hooked++
            }
        }
    }

    // 2) Hook every caller of BOTH builders that returns a List / ImmutableList to filter call buttons
    val listCallers = LinkedHashSet<Pair<String, String>>()
    classDefForEach { cls ->
        if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        for (m in cls.methods) {
            if (m.implementation == null) continue
            if (m.returnType != IMMUTABLE_LIST && m.returnType != "Ljava/util/List;") continue
            val called = m.implementation!!.instructions.mapNotNull { ins ->
                val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference ?: return@mapNotNull null
                "${ref.definingClass}->${ref.name}(${ref.parameterTypes.joinToString("")})${ref.returnType}"
            }.toSet()
            if (audioMethodId in called && videoMethodId in called) {
                listCallers.add(cls.type to m.hookId())
            }
        }
    }
    for ((clsType, methodId) in listCallers) {
        val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
        val retType = m.returnType
        val code = m.implementation!!.instructions.toList()
        val rets = code.indices.filter { code[it].opcode == Opcode.RETURN_OBJECT }
        for (retIdx in rets.sortedDescending()) {
            val retReg = (code[retIdx] as OneRegisterInstruction).registerA
            m.replaceInstruction(
                retIdx,
                "invoke-static/range {v$retReg .. v$retReg}, $PRIVACY_SAFETY_CLASS->filterCallButtonsFromList(Ljava/lang/Object;)Ljava/lang/Object;",
            )
            m.addInstructions(
                retIdx + 1,
                """
                    move-result-object v$retReg
                    check-cast v$retReg, $retType
                    return-object v$retReg
                """.trimIndent(),
            )
            hooked++
        }
    }
    if (hooked > 0) {
        state.callButtonsHooked = true
        return true
    }
    return false
}

/**
 * Hooks the 4-color story ring mount spec and its Drawable.draw(Canvas) drawArc call once per run.
 */
internal fun ensureStoryRingHooked(): Boolean {
    val state = messengerRunState()
    if (state.storyRingHooked) return true
    val ringColors = setOf("#0099FF", "#A033FF", "#FF5280", "#FF7061")
    var mountSpec: Pair<String, String>? = null
    var drawableType: String? = null
    classDefForEach { cls ->
        if (mountSpec != null || cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        val allStrs = cls.methods.flatMap { it.stringConstants() }.toSet()
        if (!ringColors.all { it in allStrs }) return@classDefForEach
        val create = cls.methods.firstOrNull {
            it.name == "onCreateMountContent" &&
                it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/content/Context;") &&
                it.implementation != null
        } ?: return@classDefForEach
        val newIns = create.implementation!!.instructions.firstOrNull { it.opcode == Opcode.NEW_INSTANCE }
            ?: return@classDefForEach
        val dType = ((newIns as ReferenceInstruction).reference as? TypeReference)?.type ?: return@classDefForEach
        mountSpec = cls.type to create.hookId()
        drawableType = dType
    }
    val (specCls, specMethodId) = mountSpec ?: return false
    val dType = drawableType ?: return false
    val drawableCls = mutableClassDefByOrNull(dType) ?: return false
    val drawMethod = drawableCls.methods.firstOrNull {
        it.name == "draw" && it.parameterTypes.map { p -> p.toString() } == listOf("Landroid/graphics/Canvas;") &&
            it.implementation != null
    } ?: return false

    // Hook mount spec return-object to register created drawable
    val createM = mutableClassDefBy(specCls).methods.first { it.hookId() == specMethodId }
    val createCode = createM.implementation!!.instructions.toList()
    val retIdx = createCode.indexOfLast { it.opcode == Opcode.RETURN_OBJECT }
    if (retIdx < 0) return false
    val retReg = (createCode[retIdx] as OneRegisterInstruction).registerA
    createM.replaceInstruction(
        retIdx,
        "invoke-static/range {v$retReg .. v$retReg}, $APPEARANCE_NAV_CLASS->registerStoryRingDrawable(Ljava/lang/Object;)V",
    )
    createM.addInstruction(retIdx + 1, "return-object v$retReg")

    // Replace Canvas.drawArc range call inside Drawable.draw(Canvas) with 7-arg static wrapper
    val drawCode = drawMethod.implementation!!.instructions.toList()
    val arcIdx = drawCode.indexOfFirst { ins ->
        ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE &&
            ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.toString() ==
            "Landroid/graphics/Canvas;->drawArc(Landroid/graphics/RectF;FFZLandroid/graphics/Paint;)V"
    }
    if (arcIdx < 0) return false
    val range = drawCode[arcIdx] as RegisterRangeInstruction
    val selfReg = drawMethod.parameterRegister(0)
    if (range.startRegister + range.registerCount != selfReg) return false
    drawMethod.replaceInstruction(
        arcIdx,
        "invoke-static/range {v${range.startRegister} .. v$selfReg}, $APPEARANCE_NAV_CLASS->drawStoryRingArc(Landroid/graphics/Canvas;Landroid/graphics/RectF;FFZLandroid/graphics/Paint;Ljava/lang/Object;)V",
    )
    state.storyRingHooked = true
    return true
}

/**
 * Hooks Messenger's Search Section constructor (flexible 7/8-param for 588/589+) and PYMK result constructor once per run.
 */
internal fun ensureSearchSectionsHooked(): Boolean {
    val state = messengerRunState()
    if (state.searchSectionsHooked) return true
    var sectionEnumType: String? = null
    var pymkResultType: String? = null
    classDefForEach { cls ->
        if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        if (sectionEnumType == null && cls.superclass == "Ljava/lang/Enum;") {
            val clinit = cls.methods.firstOrNull { it.name == "<clinit>" }
            val strs = clinit?.stringConstants().orEmpty()
            if ("NULL_STATE_AI_BOTS" in strs && "NULL_STATE_SUGGESTIONS" in strs) {
                sectionEnumType = cls.type
            }
        }
        if (pymkResultType == null) {
            for (m in cls.methods) {
                val strs = m.stringConstants()
                if ("PeopleYouMayKnowSectionDataSource" in strs && "Failed to load people you may know" in strs) {
                    val ret = m.returnType
                    if (ret.startsWith("L") && ret != "Ljava/lang/Object;") {
                        pymkResultType = ret
                    }
                }
            }
        }
    }
    var hooked = 0
    val enumType = sectionEnumType
    if (enumType != null) {
        val ctors = mutableListOf<Pair<String, String>>()
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.name != "<init>" || m.implementation == null) continue
                val pts = m.parameterTypes.map { it.toString() }
                if (pts.size >= 6 && pts[0] == enumType && pts[1] == IMMUTABLE_LIST) {
                    ctors.add(cls.type to m.hookId())
                }
            }
        }
        for ((clsType, methodId) in ctors) {
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            val enumReg = m.parameterRegister(1)
            val listReg = m.parameterRegister(2)
            val afterSuper = m.indexAfterSuperCall("<init>")
            if (enumReg < 16 && listReg < 16) {
                m.addInstructions(
                    afterSuper,
                    """
                        invoke-static {v$enumReg, v$listReg}, $APPEARANCE_NAV_CLASS->filterSearchSectionItems(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;
                        move-result-object v$listReg
                        check-cast v$listReg, $IMMUTABLE_LIST
                    """.trimIndent(),
                )
                hooked++
            }
        }
    }
    val pymkType = pymkResultType
    if (pymkType != null) {
        val pymkCls = mutableClassDefByOrNull(pymkType)
        val ctor = pymkCls?.methods?.firstOrNull {
            it.name == "<init>" && it.implementation != null &&
                it.parameterTypes.firstOrNull()?.toString() == IMMUTABLE_LIST
        }
        if (ctor != null) {
            val listReg = ctor.parameterRegister(1)
            val afterSuper = ctor.indexAfterSuperCall("<init>")
            ctor.addInstructions(
                afterSuper,
                """
                    invoke-static/range {v$listReg .. v$listReg}, $APPEARANCE_NAV_CLASS->filterPymkSearchList(Ljava/lang/Object;)Ljava/lang/Object;
                    move-result-object v$listReg
                    check-cast v$listReg, $IMMUTABLE_LIST
                """.trimIndent(),
            )
            hooked++
        }
    }
    if (hooked > 0) {
        state.searchSectionsHooked = true
        return true
    }
    return false
}
