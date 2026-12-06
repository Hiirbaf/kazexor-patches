// patches/src/main/kotlin/app/zaxor/patches/instagram/shared/InstagramHookEngine.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Shared structural hook engine & Redex pool resolver

package app.zaxor.patches.instagram.shared

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.mutableClassDefByOrNull
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.instagram.shared.InstagramConstants.APP_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.COMPONENT_FACTORY_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.EXTENSION_PREFIX
import app.zaxor.patches.instagram.shared.InstagramConstants.LIVE_TREE_JNI
import app.zaxor.patches.instagram.shared.InstagramConstants.MEDIA_CLASS_IG
import app.zaxor.patches.instagram.shared.InstagramConstants.NETWORK_FEED_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.PRIVACY_DM_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.RUNTIME_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.SETTINGS_CLASS
import app.zaxor.patches.instagram.shared.InstagramConstants.TIGON_SERVICE_LAYER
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
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.value.StringEncodedValue
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import java.util.WeakHashMap

internal class InstagramRunState {
    var lifecycleHooked = false
    var factoryHooked = false
    var tigonHooked = false
    var feedItemParserHooked = false
    var mediaParserHooked = false
    var quickPromotionHooked = false
    var pandoBoolHooked = false
    var shareLinksHooked = false
    var tabListHooked = false
    var reelPagerHooked = false
    var storySwipeUpHooked = false
    var dmSeenHooked = false
    var screenshotDetectorsHooked = false
    var secureWindowHooked = false
    var appOnCreateMethod: MutableMethod? = null
    val markedFeatures = LinkedHashSet<String>()
    val appliedDefaults = LinkedHashSet<String>()
    val pooledStringCache = HashMap<String, Map<Int, String>>()
}

private val igRunStates = WeakHashMap<Any, InstagramRunState>()

internal fun igRunState(): InstagramRunState =
    synchronized(igRunStates) {
        igRunStates.getOrPut(packageMetadata) { InstagramRunState() }
    }

internal fun Method.igParamWordCount(): Int =
    parameterTypes.sumOf { if (it.toString() == "J" || it.toString() == "D") 2 else 1 } +
        if (AccessFlags.STATIC.isSet(accessFlags)) 0 else 1

internal fun Method.igLocalCount(): Int {
    val impl = implementation ?: return 0
    return (impl.registerCount - igParamWordCount()).coerceAtLeast(0)
}

internal fun Method.igParamPReg(paramIndexZeroBased: Int): Int =
    (if (AccessFlags.STATIC.isSet(accessFlags)) 0 else 1) +
        parameterTypes.take(paramIndexZeroBased).sumOf { if (it.toString() == "J" || it.toString() == "D") 2 else 1 }

internal fun Method.igParamVReg(paramIndexZeroBased: Int): Int {
    val impl = implementation ?: return 0
    return (impl.registerCount - igParamWordCount()) + igParamPReg(paramIndexZeroBased)
}

internal fun ClassDef.igRedexOriginalName(): String? {
    val f = fields.firstOrNull { it.name == "__redex_internal_original_name" } ?: return null
    return (f.initialValue as? StringEncodedValue)?.value
}

internal fun Method.igDirectStrings(): Set<String> {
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

internal fun Method.igJumpTargets(): Set<Int> {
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

internal fun Method.igBranchesToEntry(): Boolean = 0 in igJumpTargets()

internal fun Instruction.igMethodRef(): MethodReference? =
    (this as? ReferenceInstruction)?.reference as? MethodReference

internal fun Instruction.igFieldRef(): FieldReference? =
    (this as? ReferenceInstruction)?.reference as? FieldReference

internal fun Instruction.igStringRef(): String? =
    ((this as? ReferenceInstruction)?.reference as? StringReference)?.string

internal fun Instruction.igRegisterList(): String = when (this) {
    is RegisterRangeInstruction -> "v$startRegister .. v${startRegister + registerCount - 1}"
    is FiveRegisterInstruction ->
        listOf(registerC, registerD, registerE, registerF, registerG).take(registerCount).joinToString { "v$it" }
    else -> throw PatchException("Unexpected invoke register format: $opcode")
}

// ── Redex (I)String Pool Resolver (450–457+ merged-switch goto safe) ──────────

internal fun igDecodeStringPool(poolRef: MethodReference): Map<Int, String> {
    val state = igRunState()
    val key = "${poolRef.definingClass}->${poolRef.name}"
    state.pooledStringCache[key]?.let { return it }

    val cls = classDefByOrNull(poolRef.definingClass)
    val method = cls?.methods?.singleOrNull {
        it.name == poolRef.name && it.parameterTypes.map(Any::toString) == listOf("I") && it.returnType == "Ljava/lang/String;"
    }
    val map = HashMap<Int, String>()
    if (method != null) {
        val code = method.implementation?.instructions?.toList().orEmpty()
        val addr = IntArray(code.size + 1)
        for (i in code.indices) addr[i + 1] = addr[i] + code[i].codeUnits
        val idxAt = HashMap<Int, Int>(code.size * 2)
        for (i in code.indices) idxAt[addr[i]] = i
        for (i in code.indices) {
            if (code[i].opcode == Opcode.PACKED_SWITCH || code[i].opcode == Opcode.SPARSE_SWITCH) {
                val payloadIdx = idxAt[addr[i] + (code[i] as OffsetInstruction).codeOffset] ?: continue
                val payload = code[payloadIdx] as? SwitchPayload ?: continue
                for (el in payload.switchElements) {
                    val loadIdx = idxAt[addr[i] + el.offset] ?: continue
                    val load = code[loadIdx]
                    if (load.opcode == Opcode.CONST_STRING || load.opcode == Opcode.CONST_STRING_JUMBO) {
                        load.igStringRef()?.let { map[el.key] = it }
                    }
                }
            }
        }
    }
    state.pooledStringCache[key] = map
    return map
}

internal fun Method.igLoadsString(target: String): Boolean {
    if (target in igDirectStrings()) return true
    val code = implementation?.instructions?.toList() ?: return false
    val calls = code.indices.filter { at ->
        val ref = code[at].igMethodRef()
        code[at].opcode == Opcode.INVOKE_STATIC && ref != null &&
            ref.returnType == "Ljava/lang/String;" && ref.parameterTypes.map(Any::toString) == listOf("I")
    }
    if (calls.isEmpty()) return false
    fun argFor(loadIdx: Int, callIdx: Int): Int? {
        val lit = code.getOrNull(loadIdx) as? NarrowLiteralInstruction ?: return null
        val regA = (lit as? OneRegisterInstruction)?.registerA ?: return null
        val callRegC = (code[callIdx] as? Instruction35c)?.registerC ?: return null
        return if (regA == callRegC) lit.narrowLiteral else null
    }
    for (at in calls) {
        val num = argFor(at - 1, at) ?: continue
        val ref = code[at].igMethodRef() ?: continue
        if (igDecodeStringPool(ref)[num] == target) return true
    }
    // 457+ merged switch goto sharing
    val gotos = code.indices.filter {
        code[it].opcode == Opcode.GOTO || code[it].opcode == Opcode.GOTO_16 || code[it].opcode == Opcode.GOTO_32
    }
    if (gotos.isNotEmpty()) {
        val addr = IntArray(code.size + 1)
        for (i in code.indices) addr[i + 1] = addr[i] + code[i].codeUnits
        val callAtAddr = calls.associateBy { addr[it] }
        for (g in gotos) {
            val targetCall = callAtAddr[addr[g] + (code[g] as OffsetInstruction).codeOffset] ?: continue
            val num = argFor(g - 1, targetCall) ?: continue
            val ref = code[targetCall].igMethodRef() ?: continue
            if (igDecodeStringPool(ref)[num] == target) return true
        }
    }
    return false
}

// ── Core Application Lifecycle & ComponentFactory Cold-Start Bypass ──────────

internal fun ensureComponentFactoryBypassed() {
    val state = igRunState()
    if (state.factoryHooked) return
    val cls = mutableClassDefByOrNull(COMPONENT_FACTORY_CLASS) ?: return
    val method = cls.methods.firstOrNull {
        it.name == "instantiateActivity" &&
            it.parameterTypes.map(Any::toString) == listOf(
                "Ljava/lang/ClassLoader;",
                "Ljava/lang/String;",
                "Landroid/content/Intent;",
            )
    } ?: return
    if (method.igLocalCount() < 1) {
        // Fallback: safe range check requires >= 1 local; Ig4aAppComponentFactory.instantiateActivity has ample locals.
        return
    }
    method.addInstructionsWithLabels(
        0,
        """
            invoke-static/range { p1 .. p3 }, $RUNTIME_CLASS->tryInstantiateExtensionActivity(Ljava/lang/ClassLoader;Ljava/lang/String;Landroid/content/Intent;)Landroid/app/Activity;
            move-result-object v0
            if-eqz v0, :ig_orig_factory
            return-object v0
        """.trimIndent(),
        ExternalLabel("ig_orig_factory", method.getInstruction(0)),
    )
    state.factoryHooked = true
}

internal fun ensureInstagramLifecycleHooked(): MutableMethod {
    val state = igRunState()
    state.appOnCreateMethod?.let { return it }

    ensureComponentFactoryBypassed()

    val appClass = mutableClassDefByOrNull(APP_CLASS)
        ?: throw PatchException("Instagram: $APP_CLASS not found in APK DEX.")

    var onCreate = appClass.methods.firstOrNull {
        it.name == "onCreate" && it.parameterTypes.isEmpty() && it.returnType == "V"
    }
    if (onCreate == null) {
        val superType = appClass.superclass ?: "Landroid/app/Application;"
        val synth = ImmutableMethod(
            appClass.type,
            "onCreate",
            emptyList(),
            "V",
            AccessFlags.PUBLIC.value,
            null,
            null,
            MutableMethodImplementation(3),
        ).toMutable()
        synth.addInstructions(
            0,
            """
                invoke-super { p0 }, $superType->onCreate()V
                invoke-static { p0 }, $RUNTIME_CLASS->onApplicationCreate(Landroid/app/Application;)V
                return-void
            """.trimIndent(),
        )
        appClass.methods.add(synth)
        onCreate = synth
    } else {
        val code = onCreate.instructions.toList()
        val superIdx = code.indexOfFirst {
            (it.opcode == Opcode.INVOKE_SUPER || it.opcode == Opcode.INVOKE_SUPER_RANGE) &&
                it.igMethodRef()?.name == "onCreate"
        }
        val injectIdx = if (superIdx >= 0) superIdx + 1 else 0
        onCreate.addInstructions(
            injectIdx,
            "invoke-static/range { p0 .. p0 }, $RUNTIME_CLASS->onApplicationCreate(Landroid/app/Application;)V",
        )
    }

    state.lifecycleHooked = true
    state.appOnCreateMethod = onCreate
    return onCreate
}

internal fun markInstagramFeatureApplied(featureId: String) {
    val state = igRunState()
    if (!state.markedFeatures.add(featureId)) return
    val onCreate = ensureInstagramLifecycleHooked()
    val reg = if (onCreate.igLocalCount() >= 1) "v0" else throw PatchException("InstagramAppShell.onCreate lacks local v0")
    onCreate.addInstructions(
        0,
        """
            const-string $reg, "$featureId"
            invoke-static { $reg }, $SETTINGS_CLASS->markApplied(Ljava/lang/String;)V
        """.trimIndent(),
    )
}

internal fun applyInstagramDefault(key: String, value: String) {
    val state = igRunState()
    val pair = "$key=$value"
    if (!state.appliedDefaults.add(pair)) return
    val onCreate = ensureInstagramLifecycleHooked()
    if (onCreate.igLocalCount() < 1) {
        throw PatchException("InstagramAppShell.onCreate lacks local v0 for applyInstagramDefault")
    }
    onCreate.addInstructions(
        0,
        """
            const-string v0, "$pair"
            invoke-static { v0 }, $SETTINGS_CLASS->applyPatchDefault(Ljava/lang/String;)V
        """.trimIndent(),
    )
}

// ── Reusable Register-Safe Bytecode Injection Primitives ─────────────────────

internal fun MutableMethod.igReturnVoidIf(helperClass: String, predicateMethod: String) {
    if (igLocalCount() < 1) return
    addInstructionsWithLabels(
        0,
        """
            invoke-static { }, $helperClass->$predicateMethod()Z
            move-result v0
            if-eqz v0, :ig_continue
            return-void
        """.trimIndent(),
        ExternalLabel("ig_continue", getInstruction(0)),
    )
}

internal fun MutableMethod.igReturnFalseIf(helperClass: String, predicateMethod: String) {
    if (igLocalCount() < 1) return
    addInstructionsWithLabels(
        0,
        """
            invoke-static { }, $helperClass->$predicateMethod()Z
            move-result v0
            if-eqz v0, :ig_continue
            const/4 v0, 0x0
            return v0
        """.trimIndent(),
        ExternalLabel("ig_continue", getInstruction(0)),
    )
}

internal fun MutableMethod.igReturnNullIf(helperClass: String, predicateMethod: String) {
    if (igLocalCount() < 1) return
    addInstructionsWithLabels(
        0,
        """
            invoke-static { }, $helperClass->$predicateMethod()Z
            move-result v0
            if-eqz v0, :ig_continue
            const/4 v0, 0x0
            return-object v0
        """.trimIndent(),
        ExternalLabel("ig_continue", getInstruction(0)),
    )
}

internal fun MutableMethod.igReturnStringIf(helperClass: String, predicateMethod: String, value: String) {
    if (igLocalCount() < 1) return
    addInstructionsWithLabels(
        0,
        """
            invoke-static { }, $helperClass->$predicateMethod()Z
            move-result v0
            if-eqz v0, :ig_continue
            const-string v0, "$value"
            return-object v0
        """.trimIndent(),
        ExternalLabel("ig_continue", getInstruction(0)),
    )
}

/**
 * Branch-safe return-object interception: replaces RETURN_OBJECT at index i so branches jumping
 * directly to i execute the hook before returning.
 */
internal fun MutableMethod.igHookReturnedObject(helperCall: String, castType: String? = null) {
    val code = instructions.toList()
    val returns = code.indices.filter { code[it].opcode == Opcode.RETURN_OBJECT }.reversed()
    for (idx in returns) {
        val reg = (code[idx] as OneRegisterInstruction).registerA
        val cast = if (castType != null) "\ncheck-cast v$reg, $castType" else ""
        replaceInstruction(idx, "invoke-static/range { v$reg .. v$reg }, $helperCall")
        addInstructions(
            idx + 1,
            """
                move-result-object v$reg$cast
                return-object v$reg
            """.trimIndent(),
        )
    }
}

// ── Shared Idempotent Subsystem Hook Installers (Zero Double-Hooking!) ───────

internal fun ensureTigonNetworkBlockedHook() {
    val state = igRunState()
    if (state.tigonHooked) return
    val method = Fingerprint(
        definingClass = TIGON_SERVICE_LAYER,
        custom = { m, _ ->
            m.name.startsWith("startRequest") &&
                m.implementation?.instructions?.any {
                    it.opcode == Opcode.IGET_OBJECT && it.igFieldRef()?.type == "Ljava/net/URI;"
                } == true
        },
    ).method
    val uriLoad = method.instructions.first {
        it.opcode == Opcode.IGET_OBJECT && it.igFieldRef()?.type == "Ljava/net/URI;"
    }
    val reg = (uriLoad as OneRegisterInstruction).registerA
    method.addInstructions(
        uriLoad.location.index + 1,
        "invoke-static/range { v$reg .. v$reg }, $NETWORK_FEED_CLASS->throwIfBlocked(Ljava/net/URI;)V",
    )
    state.tigonHooked = true
}

internal fun ensureFeedItemJsonFilterHook() {
    val state = igRunState()
    if (state.feedItemParserHooked) return

    val feedMethod = Fingerprint(
        strings = listOf("media_or_ad", "clips_netego", "stories_netego", "ad4ad"),
        custom = { m, _ -> m.name.lowercase().contains("parsefromjson") },
    ).method

    val insns = feedMethod.instructions.toList()
    val firstKeyAnchor = insns.firstOrNull {
        (it.opcode == Opcode.CONST_STRING || it.opcode == Opcode.CONST_STRING_JUMBO) &&
            it.igStringRef() in setOf("media_or_ad", "clips_netego", "stories_netego", "ad4ad")
    }?.location?.index ?: return
    val keyLoad = insns.lastOrNull { it.opcode == Opcode.MOVE_RESULT_OBJECT && it.location.index < firstKeyAnchor } ?: return
    val keyReg = (keyLoad as OneRegisterInstruction).registerA

    feedMethod.addInstructions(
        keyLoad.location.index + 1,
        """
            invoke-static/range { v$keyReg .. v$keyReg }, $NETWORK_FEED_CLASS->replaceFeedItemType(Ljava/lang/String;)Ljava/lang/String;
            move-result-object v$keyReg
        """.trimIndent(),
    )

    // Filter wrapped Media returns (walk backwards)
    val postInsns = feedMethod.instructions.toList()
    postInsns.indices
        .filter { i ->
            val ref = postInsns[i].igMethodRef()
            postInsns[i].opcode == Opcode.INVOKE_STATIC && ref?.returnType == MEDIA_CLASS_IG &&
                postInsns.getOrNull(i + 1)?.opcode == Opcode.MOVE_RESULT_OBJECT
        }
        .reversed()
        .forEach { i ->
            val moveIdx = i + 1
            val reg = (postInsns[moveIdx] as OneRegisterInstruction).registerA
            feedMethod.addInstructions(
                moveIdx + 1,
                """
                    invoke-static/range { v$reg .. v$reg }, $NETWORK_FEED_CLASS->filterFeedMedia(Ljava/lang/Object;)Ljava/lang/Object;
                    move-result-object v$reg
                    check-cast v$reg, $MEDIA_CLASS_IG
                """.trimIndent(),
            )
        }

    state.feedItemParserHooked = true
    ensureMediaFieldParserHook()
}

internal fun ensureMediaFieldParserHook() {
    val state = igRunState()
    if (state.mediaParserHooked) return

    fun Instruction.isStringHash(): Boolean {
        val ref = igMethodRef() ?: return false
        return (opcode == Opcode.INVOKE_VIRTUAL || opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
            ref.definingClass == "Ljava/lang/String;" && ref.name == "hashCode"
    }

    fun Instruction.isMediaFieldDispatch(): Boolean {
        if (opcode != Opcode.INVOKE_STATIC) return false
        val ref = igMethodRef() ?: return false
        return ref.returnType == "V" && ref.parameterTypes.size == 3 &&
            ref.parameterTypes[1].toString() == "Ljava/lang/String;" &&
            ref.parameterTypes[2].toString() == "Ljava/util/Map;"
    }

    fun Instruction.isMediaCodecCall(wrapper: Method): Boolean {
        if (opcode != Opcode.INVOKE_VIRTUAL) return false
        val ref = igMethodRef() ?: return false
        val p0 = wrapper.parameterTypes.firstOrNull()?.toString() ?: return false
        return ref.parameterTypes.map { it.toString() } == listOf(InstagramConstants.USER_SESSION, p0, "Z") &&
            ref.returnType.startsWith("L")
    }

    fun MutableMethod.hookHash() {
        val list = instructions.toList()
        val hash = list.firstOrNull { it.isStringHash() } ?: return
        val keyReg = when (hash) {
            is FiveRegisterInstruction -> hash.registerC
            is com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction -> hash.startRegister
            else -> return
        }
        val keyLoad = list.take(hash.location.index).lastOrNull {
            it.opcode == Opcode.MOVE_RESULT_OBJECT && (it as OneRegisterInstruction).registerA == keyReg
        } ?: return
        addInstructions(
            keyLoad.location.index + 1,
            "invoke-static/range { v$keyReg .. v$keyReg }, $NETWORK_FEED_CLASS->onMediaField(Ljava/lang/String;)V",
        )
    }

    val legacy = Fingerprint(
        returnType = MEDIA_CLASS_IG,
        strings = listOf("Media:null_pointer_exception", "Media:array_out_of_bounds_exception"),
        custom = { m, _ -> m.implementation?.instructions?.any { it.isMediaFieldDispatch() } == true },
    ).methodOrNull

    val wrapper = if (legacy == null) Fingerprint(
        returnType = MEDIA_CLASS_IG,
        strings = listOf("Media:null_pointer_exception", "Media:array_out_of_bounds_exception"),
        custom = { m, _ -> m.implementation?.instructions?.any { it.isMediaCodecCall(m) } == true },
    ).methodOrNull else null

    val inline = if (legacy == null && wrapper == null) Fingerprint(
        returnType = MEDIA_CLASS_IG,
        strings = listOf("Media:null_pointer_exception", "Media:array_out_of_bounds_exception"),
        custom = { m, _ ->
            m.parameterTypes.size == 2 && m.parameterTypes[1].toString() == "Z" &&
                m.implementation?.instructions?.any { it.isStringHash() } == true
        },
    ).methodOrNull else null

    when {
        legacy != null -> {
            val dispatch = legacy.instructions.first { it.isMediaFieldDispatch() }
            val reg = (dispatch as FiveRegisterInstruction).registerD
            legacy.addInstructions(
                dispatch.location.index,
                "invoke-static/range { v$reg .. v$reg }, $NETWORK_FEED_CLASS->onMediaField(Ljava/lang/String;)V",
            )
        }
        wrapper != null -> {
            val ref = wrapper.instructions.first { it.isMediaCodecCall(wrapper) }.igMethodRef()!!
            Fingerprint(
                definingClass = ref.definingClass,
                name = ref.name,
                parameters = ref.parameterTypes.map { it.toString() },
                returnType = ref.returnType,
            ).method.hookHash()
            Fingerprint(
                definingClass = ref.definingClass,
                name = "unsafeParseFromJson",
            ).methodOrNull?.hookHash()
        }
        inline != null -> {
            inline.hookHash()
            inline.addInstructions(0, "invoke-static { }, $NETWORK_FEED_CLASS->onMediaParseStart()V")
            inline.igHookReturnedObject(
                "$NETWORK_FEED_CLASS->onMediaParseEnd(Ljava/lang/Object;)Ljava/lang/Object;",
                MEDIA_CLASS_IG,
            )
        }
    }
    state.mediaParserHooked = true
}

internal fun ensureQuickPromotionFilterHook() {
    val state = igRunState()
    if (state.quickPromotionHooked) return
    val qpMethod = Fingerprint(
        custom = { m, _ ->
            !AccessFlags.STATIC.isSet(m.accessFlags) && m.returnType.startsWith("L") &&
                m.parameterTypes.size == 2 &&
                listOf(
                    "fixed_banner_ig",
                    "social_context_condensed_megaphone_ig",
                    "inline_editing_standard_megaphone_ig",
                ).all { tok -> m.igDirectStrings().any { it.endsWith(tok) } }
        },
    ).methodOrNull
    if (qpMethod != null && qpMethod.igLocalCount() >= 1 && qpMethod.parameterTypes[1].toString().startsWith("L")) {
        val promoP = qpMethod.igParamPReg(1)
        qpMethod.addInstructionsWithLabels(
            0,
            """
                invoke-static/range { p$promoP .. p$promoP }, $NETWORK_FEED_CLASS->shouldDropQuickPromotion(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :ig_build_qp
                const/4 v0, 0x0
                return-object v0
            """.trimIndent(),
            ExternalLabel("ig_build_qp", qpMethod.getInstruction(0)),
        )
    }
    state.quickPromotionHooked = true
}

internal fun ensurePandoBooleanHook() {
    val state = igRunState()
    if (state.pandoBoolHooked) return
    val cls = mutableClassDefByOrNull(LIVE_TREE_JNI)
    val method = cls?.methods?.firstOrNull {
        it.name == "getOptionalBooleanValueByHashCode" &&
            it.parameterTypes.map(Any::toString) == listOf("I") &&
            it.returnType == "Ljava/lang/Boolean;" &&
            it.implementation != null
    }
    if (method != null) {
        val code = method.instructions.toList()
        val p1Reg = method.igParamVReg(0)
        val p1Clobbered = code.any { ins ->
            ins.opcode.setsRegister() && ins is OneRegisterInstruction &&
                (ins.registerA == p1Reg || (ins.opcode.setsWideRegister() && ins.registerA + 1 == p1Reg))
        }
        if (!p1Clobbered && p1Reg < 16) {
            val returns = code.indices.filter { code[it].opcode == Opcode.RETURN_OBJECT }.reversed()
            for (idx in returns) {
                val retReg = (code[idx] as OneRegisterInstruction).registerA
                if (retReg < 16 && retReg != p1Reg) {
                    method.replaceInstruction(
                        idx,
                        "invoke-static { v$p1Reg, v$retReg }, $NETWORK_FEED_CLASS->filterPandoBoolean(ILjava/lang/Boolean;)Ljava/lang/Boolean;",
                    )
                    method.addInstructions(
                        idx + 1,
                        """
                            move-result-object v$retReg
                            return-object v$retReg
                        """.trimIndent(),
                    )
                }
            }
        }
    }
    state.pandoBoolHooked = true
}

internal fun ensureShareLinksHook() {
    val state = igRunState()
    if (state.shareLinksHooked) return

    val clipboardRedirects = mapOf(
        "Landroid/content/ClipData;->newPlainText(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Landroid/content/ClipData;"
            to "$PRIVACY_DM_CLASS->newPlainText(Ljava/lang/CharSequence;Ljava/lang/CharSequence;)Landroid/content/ClipData;",
        "Landroid/text/ClipboardManager;->setText(Ljava/lang/CharSequence;)V"
            to "$PRIVACY_DM_CLASS->setClipboardText(Landroid/text/ClipboardManager;Ljava/lang/CharSequence;)V",
        "Landroid/content/ClipboardManager;->setText(Ljava/lang/CharSequence;)V"
            to "$PRIVACY_DM_CLASS->setClipboardTextCompat(Landroid/content/ClipboardManager;Ljava/lang/CharSequence;)V",
    )

    classDefForEach { classDef ->
        if (classDef.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
        val hasTarget = classDef.methods.any { m ->
            m.implementation?.instructions?.any { it.igMethodRef()?.toString() in clipboardRedirects } == true
        }
        if (!hasTarget) return@classDefForEach
        mutableClassDefBy(classDef).methods.forEach { method ->
            val insns = method.implementation?.instructions?.toList() ?: return@forEach
            insns.forEachIndexed { idx, insn ->
                if (insn.opcode == Opcode.INVOKE_SUPER || insn.opcode == Opcode.INVOKE_SUPER_RANGE) return@forEachIndexed
                val target = insn.igMethodRef()?.toString()?.let(clipboardRedirects::get) ?: return@forEachIndexed
                val isRange = insn.opcode.name.endsWith("_RANGE")
                method.replaceInstruction(
                    idx,
                    "invoke-static${if (isRange) "/range" else ""} { ${insn.igRegisterList()} }, $target",
                )
            }
        }
    }

    // ShareIntent Bundle hook
    Fingerprint(
        strings = listOf("android.intent.extra.EXCLUDE_COMPONENTS", "image/jpeg"),
        custom = { m, _ -> m.parameterTypes.any { it.toString() == "Landroid/os/Bundle;" } },
    ).methodOrNull?.apply {
        val p = igParamPReg(parameterTypes.indexOfFirst { it.toString() == "Landroid/os/Bundle;" })
        addInstructions(0, "invoke-static/range { p$p .. p$p }, $PRIVACY_DM_CLASS->cleanShareBundle(Landroid/os/Bundle;)V")
    }

    // ShareVideo Intent String hook
    Fingerprint(
        returnType = "V",
        strings = listOf("android.intent.extra.TEXT", "media_id", "ranking_token"),
    ).methodOrNull?.apply {
        val strParams = parameterTypes.indices.filter { parameterTypes[it].toString() == "Ljava/lang/String;" }
        if (strParams.size >= 2) {
            val p = igParamPReg(strParams[strParams.size - 2])
            addInstructions(
                0,
                """
                    invoke-static/range { p$p .. p$p }, $PRIVACY_DM_CLASS->cleanLinkText(Ljava/lang/String;)Ljava/lang/String;
                    move-result-object p$p
                """.trimIndent(),
            )
        }
    }

    state.shareLinksHooked = true
}

internal fun ensureTabListHook() {
    val state = igRunState()
    if (state.tabListHooked) return

    val tabListFp = Fingerprint(
        returnType = "Ljava/util/List;",
        parameters = listOf(InstagramConstants.USER_SESSION, "Z"),
        custom = { m, _ ->
            val code = m.implementation?.instructions?.toList() ?: return@Fingerprint false
            var has5 = false
            var hasContains = false
            var hasAdd = false
            var hasSlot = false
            for (ins in code) {
                if ((ins as? NarrowLiteralInstruction)?.narrowLiteral == 5) has5 = true
                val ref = ins.igMethodRef() ?: continue
                if (ref.name == "contains") hasContains = true
                if (ref.name == "add") hasAdd = true
                if (ref.returnType == "Ljava/lang/String;" &&
                    ref.parameterTypes.map(Any::toString) == listOf(InstagramConstants.USER_SESSION, "I")
                ) hasSlot = true
            }
            has5 && hasContains && hasAdd && hasSlot
        },
    )
    tabListFp.methodOrNull?.let { m ->
        m.igHookReturnedObject("${InstagramConstants.APPEARANCE_CLASS}->filterTabs(Ljava/util/List;)Ljava/util/List;")
        val startTab = Fingerprint(
            classFingerprint = tabListFp,
            returnType = "L",
            custom = { sm, _ ->
                val types = sm.parameterTypes.map(Any::toString)
                types.firstOrNull() == InstagramConstants.USER_SESSION &&
                    types.lastOrNull() == "Ljava/util/List;" &&
                    types.count { it == "Ljava/lang/String;" } == 2 &&
                    types.size <= 5
            },
        ).methodOrNull
        startTab?.igHookReturnedObject(
            "${InstagramConstants.APPEARANCE_CLASS}->startTab(Ljava/lang/Object;)Ljava/lang/Object;",
            startTab.returnType,
        )
    }
    state.tabListHooked = true
}

internal fun ensureReelPagerHook() {
    val state = igRunState()
    if (state.reelPagerHooked) return

    val vp2 = "Landroidx/viewpager2/widget/ViewPager2;"
    Fingerprint(
        returnType = "V",
        custom = { m, _ ->
            val p = m.parameterTypes.map(Any::toString)
            AccessFlags.STATIC.isSet(m.accessFlags) && p.size >= 2 &&
                p[0] == "Landroid/os/BaseBundle;" && p[1] == "Landroid/view/View;" &&
                m.implementation?.instructions?.any {
                    it.opcode == Opcode.IPUT_OBJECT && it.igFieldRef()?.type == vp2
                } == true
        },
    ).methodOrNull?.apply {
        val store = instructions.first { it.opcode == Opcode.IPUT_OBJECT && it.igFieldRef()?.type == vp2 }
        val reg = (store as TwoRegisterInstruction).registerA
        addInstructions(
            store.location.index + 1,
            "invoke-static/range { v$reg .. v$reg }, ${InstagramConstants.APPEARANCE_CLASS}->onReelPager(Ljava/lang/Object;)V",
        )
    }

    Fingerprint(
        returnType = "V",
        parameters = emptyList(),
        custom = { m, cls ->
            val own = m.definingClass
            val insns = m.implementation?.instructions?.toList().orEmpty()
            fun letsInput(mm: Method) = mm.implementation?.instructions?.any {
                it.igMethodRef()?.toString() == "$vp2->setUserInputEnabled(Z)V"
            } == true
            !AccessFlags.STATIC.isSet(m.accessFlags) && insns.zipWithNext().any { (a, b) ->
                a.opcode == Opcode.CONST_4 && (a as NarrowLiteralInstruction).narrowLiteral == 1 &&
                    b.opcode == Opcode.IPUT_BOOLEAN && b.igFieldRef()?.definingClass == own
            } && cls.methods.any { mm ->
                AccessFlags.STATIC.isSet(mm.accessFlags) && mm.returnType == "V" &&
                    mm.parameterTypes.map(Any::toString) == listOf(own) && letsInput(mm) &&
                    insns.any { it.opcode == Opcode.INVOKE_STATIC && it.igMethodRef()?.name == mm.name }
            }
        },
    ).methodOrNull?.igReturnVoidIf(InstagramConstants.APPEARANCE_CLASS, "isEndlessScrollBlocked")

    state.reelPagerHooked = true
}

internal fun ensureStorySwipeUpHook() {
    val state = igRunState()
    if (state.storySwipeUpHooked) return

    Fingerprint(
        returnType = "Z",
        parameters = listOf("Landroid/view/MotionEvent;", "Landroid/view/MotionEvent;", "Ljava/lang/Object;", "F", "F", "Z"),
        custom = { _, cls ->
            cls.fields.any { it.type == "Ljava/util/Set;" } &&
                cls.methods.any { m ->
                    AccessFlags.PRIVATE.isSet(m.accessFlags) && m.returnType == "Z" &&
                        m.parameterTypes.map(Any::toString) == listOf("Lkotlin/jvm/functions/Function1;")
                }
        },
    ).methodOrNull?.igReturnFalseIf(InstagramConstants.APPEARANCE_CLASS, "isStorySwipeUpBlocked")

    state.storySwipeUpHooked = true
}
