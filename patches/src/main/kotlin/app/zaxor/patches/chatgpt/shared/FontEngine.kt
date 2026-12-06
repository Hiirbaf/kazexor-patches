// patches/src/main/kotlin/app/zaxor/patches/chatgpt/shared/FontEngine.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Compose, Valdi & Spaces font hook engine
// Portions derived from ch3thanhs/stylus (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.shared

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.util.smali.ExternalLabel
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.decode
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.util.proxy.mutableTypes.MutableClass
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CUSTOM_FONT_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_FILE
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Field
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import java.io.File
import java.util.Base64

private const val TYPEFACE = "Landroid/graphics/Typeface;"
private const val STRING = "Ljava/lang/String;"
private const val TEXT_PAINT = "Landroid/text/TextPaint;"
private const val PAINT = "Landroid/graphics/Paint;"
private const val TEXT_VIEW = "Landroid/widget/TextView;"
private const val ASSET_MANAGER = "Landroid/content/res/AssetManager;"
private const val CONTEXT = "Landroid/content/Context;"
private const val TYPE_LIST = "Ljava/util/List;"
private const val DESIGN_FONT_BUILDER =
    "Landroid/graphics/Typeface\$Builder;-><init>(Landroid/content/res/AssetManager;Ljava/lang/String;)V"
private const val TYPEFACE_CREATE_STRING = "$TYPEFACE->create(Ljava/lang/String;I)$TYPEFACE"
private const val TYPEFACE_CREATE_WEIGHTED = "$TYPEFACE->create(${TYPEFACE}IZ)$TYPEFACE"
private const val MONOSPACE_FIELD = "$TYPEFACE->MONOSPACE:$TYPEFACE"
private const val SET_PAINT_TYPEFACE = "$PAINT->setTypeface($TYPEFACE)$TYPEFACE"
private const val SET_PAINT_FEATURES = "$PAINT->setFontFeatureSettings($STRING)V"
private const val SET_VIEW_TYPEFACE = "$TEXT_VIEW->setTypeface($TYPEFACE)V"
private const val SET_VIEW_FEATURES = "$TEXT_VIEW->setFontFeatureSettings($STRING)V"

private val PAINT_CALLS = setOf(
    SET_PAINT_TYPEFACE,
    SET_PAINT_FEATURES,
    SET_VIEW_TYPEFACE,
    SET_VIEW_FEATURES,
)

private const val ELEMENT_FONT = "Lcom/snap/valdi/attributes/impl/fonts/ElementFont;"
private const val ELEMENT_TEXT_LAYOUT_BUILDER =
    "Lcom/snap/valdi/attributes/impl/richtext/ElementTextLayoutBuilder;"

internal const val SPACES_VISUALIZE_CSS = "assets/spaces/visualize.css"

internal enum class ChatGptFontSlot(
    val assetName: String,
    val previewFamily: String,
    val previewVariable: String,
    val previewFallback: String,
) {
    UI("ui-font", "zaxor-chatgpt-ui", "--font-sans", "system-ui,sans-serif"),
    MONOSPACE("mono-font", "zaxor-chatgpt-mono", "--font-mono", "monospace"),
}

internal data class FontAxes(
    val hasWeight: Boolean,
    val hasItalic: Boolean,
)

private val fontFeaturePartRegex = Regex("""^['"]?([A-Za-z0-9]{4})['"]?(?:\s+([01]))?$""")

internal fun detectFontAxes(bytes: ByteArray): FontAxes? {
    if (bytes.size < 12) return null

    fun u16(offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

    fun u32(offset: Int): Long =
        ((bytes[offset].toLong() and 0xFF) shl 24) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 8) or
            (bytes[offset + 3].toLong() and 0xFF)

    val tableCount = u16(4)
    var fvarOffset = -1
    for (index in 0 until tableCount) {
        val recordOffset = 12 + index * 16
        if (recordOffset + 16 > bytes.size) return null
        if (String(bytes, recordOffset, 4, Charsets.US_ASCII) == "fvar") {
            val offset = u32(recordOffset + 8)
            if (offset > bytes.size.toLong() - 12) return null
            fvarOffset = offset.toInt()
            break
        }
    }

    if (fvarOffset < 0 || fvarOffset + 12 > bytes.size) return null
    val axesArrayOffset = u16(fvarOffset + 4)
    val axisCount = u16(fvarOffset + 8)
    val axisSize = u16(fvarOffset + 10)
    if (axisSize < 20) return null

    var hasWeight = false
    var hasItalic = false
    for (index in 0 until axisCount) {
        val axisOffset = fvarOffset.toLong() + axesArrayOffset + index.toLong() * axisSize
        if (axisOffset + 4 > bytes.size) break
        when (String(bytes, axisOffset.toInt(), 4, Charsets.US_ASCII)) {
            "wght" -> hasWeight = true
            "ital" -> hasItalic = true
        }
    }
    return if (hasWeight || hasItalic) FontAxes(hasWeight, hasItalic) else null
}

internal fun normalizeFontFeatureSettings(raw: String?): String? {
    var value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null

    if (value.startsWith("font-feature-settings", ignoreCase = true)) {
        val colonIndex = value.indexOf(':')
        if (colonIndex < 0) {
            throw PatchException(
                "Invalid font feature settings. Use e.g. 'ss01' 1 or font-feature-settings: \"ss01\" 1;.",
            )
        }
        value = value.substring(colonIndex + 1)
    }

    value = value.trim().removeSuffix(";").trim()
    val parts = value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    if (parts.isEmpty()) {
        throw PatchException("Font feature settings cannot be empty.")
    }
    return parts.joinToString(", ") { part ->
        val match = fontFeaturePartRegex.matchEntire(part)
            ?: throw PatchException(
                "Invalid OpenType feature '$part'. Use four-character tags such as 'ss01' 1.",
            )
        val tag = match.groupValues[1]
        val enabled = match.groupValues[2].ifEmpty { "1" }
        "'$tag' $enabled"
    }
}

internal val chatGptFontBaseHooksPatch = patch {
    extendWith(EXTENSION_FILE)

    execute {
        decode(SPACES_VISUALIZE_CSS)
        resolveMainApplicationAttachBaseContext().addInstructions(
            0,
            "invoke-static/range {p1 .. p1}, $CUSTOM_FONT_CLASS->initialize($CONTEXT)V",
        )
        patchComposeTypeface()
        patchValdiTypeface()
    }
}

private object ComposeDesignTypefaceFingerprint : Fingerprint(
    returnType = TYPEFACE,
    custom = { method, _ ->
        AccessFlags.STATIC.isSet(method.accessFlags) &&
            method.parameters.size == 4 &&
            method.parameters[0].type == ASSET_MANAGER &&
            method.parameters[1].type == STRING &&
            method.parameters[2].type == CONTEXT &&
            method.callsSmali(DESIGN_FONT_BUILDER)
    },
)

private object ValdiWeightedTypefaceFingerprint : Fingerprint(
    returnType = TYPEFACE,
    custom = { method, _ ->
        method.parameters.size == 2 &&
            method.parameters[0].type == "F" &&
            method.parameters[1].type == "Z" &&
            method.callsSmali(TYPEFACE_CREATE_WEIGHTED)
    },
)

private object ComposeParagraphFingerprint : Fingerprint(
    returnType = "V",
    custom = { method, _ ->
        method.name == "<init>" &&
            method.parameters.size >= 4 &&
            method.parameters[0].type == STRING &&
            method.parameters[2].type == TYPE_LIST &&
            method.parameters[3].type == TYPE_LIST &&
            method.parameters.last().type == "Z" &&
            method.paintCallCount() > 0
    },
)

private fun patchComposeTypeface() {
    val classes = allDexClasses()
    val platformMethods = mutableListOf<Method>()
    for (cls in classes) {
        for (m in cls.methods) {
            if (!AccessFlags.STATIC.isSet(m.accessFlags) || m.returnType != TYPEFACE) continue
            val p = m.paramTypes()
            if (p.size == 3 && p[0] == STRING && p[1].startsWith("L") && p[2] == "I" &&
                m.callsSmali(TYPEFACE_CREATE_STRING)
            ) {
                platformMethods += m
            }
        }
    }
    if (platformMethods.isEmpty()) {
        throw PatchException("ChatGPT: Compose platform typeface resolver not found.")
    }

    val weightFields = platformMethods.map { it.paramTypes()[1] }.distinct().associateWith { type ->
        val cls = classDefByOrNull(type)
            ?: throw PatchException("ChatGPT: typeface weight enum $type not found.")
        cls.instanceIntField() ?: throw PatchException("ChatGPT: weight int field on $type not found.")
    }

    for (m in platformMethods) {
        val weightField = weightFields.getValue(m.paramTypes()[1])
        m.toMutableMethod().returnCustomTypeface(
            requiredLocals = 1,
            loadSmali = """
                const/4 v0, 0x0
                if-eqz p1, :zaxor_f_pf_skip
                iget v0, p1, ${weightField.definingClass}->${weightField.name}:I
                invoke-static {p0, v0, p2}, $CUSTOM_FONT_CLASS->composeTypeface(${STRING}II)$TYPEFACE
                move-result-object v0
                :zaxor_f_pf_skip
            """.trimIndent(),
            alreadyMovedToV0 = true,
        )
    }

    val weightTypes = weightFields.keys
    val genericMethods = mutableListOf<Method>()
    for (cls in classes) {
        for (m in cls.methods) {
            if (AccessFlags.STATIC.isSet(m.accessFlags) || AccessFlags.ABSTRACT.isSet(m.accessFlags)) continue
            if (m.returnType != TYPEFACE) continue
            val p = m.paramTypes()
            if (p.size == 3 && p[0].startsWith("L") && p[1] in weightTypes && p[2] == "I" &&
                m.readStringFields(p[0]).size == 1
            ) {
                genericMethods += m
            }
        }
    }
    if (genericMethods.isEmpty()) {
        throw PatchException("ChatGPT: Compose generic typeface branch not found.")
    }
    for (m in genericMethods) {
        val familyField = m.readStringFields(m.paramTypes()[0]).single()
        val weightField = weightFields.getValue(m.paramTypes()[1])
        m.toMutableMethod().returnCustomTypeface(
            requiredLocals = 2,
            loadSmali = """
                const/4 v0, 0x0
                if-eqz p1, :zaxor_f_gen_skip
                if-eqz p2, :zaxor_f_gen_skip
                iget-object v0, p1, ${familyField.definingClass}->${familyField.name}:$STRING
                iget v1, p2, ${weightField.definingClass}->${weightField.name}:I
                invoke-static {v0, v1, p3}, $CUSTOM_FONT_CLASS->composeTypeface(${STRING}II)$TYPEFACE
                move-result-object v0
                :zaxor_f_gen_skip
            """.trimIndent(),
            alreadyMovedToV0 = true,
        )
    }
}

internal fun patchComposeDesignTypeface() {
    ComposeDesignTypefaceFingerprint.method.returnCustomTypeface(
        requiredLocals = 1,
        loadSmali = "invoke-static/range {p1 .. p1}, $CUSTOM_FONT_CLASS->composeDesignTypeface($STRING)$TYPEFACE",
    )
}

private fun patchValdiTypeface() {
    val weightedMethod = ValdiWeightedTypefaceFingerprint.method
    val weightedClass = classDefByOrNull(weightedMethod.definingClass)
        ?: throw PatchException("ChatGPT: Valdi weighted typeface class not found.")
    val descriptorField = weightedClass.fields.singleOrNull { field ->
        if (!field.type.startsWith("L")) return@singleOrNull false
        val desc = classDefByOrNull(field.type) ?: return@singleOrNull false
        desc.stringFields().size >= 2 && desc.enumField() != null
    } ?: throw PatchException("ChatGPT: Valdi font descriptor field not found.")

    val descriptorType = descriptorField.type
    val descriptor = classDefByOrNull(descriptorType)
        ?: throw PatchException("ChatGPT: Valdi font descriptor $descriptorType not found.")
    val enumField = descriptor.enumField()
        ?: throw PatchException("ChatGPT: Valdi font weight enum field not found.")
    val weightField = classDefByOrNull(enumField.type)?.shortField()
        ?: throw PatchException("ChatGPT: Valdi font weight short field not found.")
    val styleField = descriptor.instanceIntField()
        ?: throw PatchException("ChatGPT: Valdi font style field not found.")

    val classes = allDexClasses()
    val registryLookup = classes.asSequence()
        .flatMap { it.methods.asSequence() }
        .singleOrNull { m ->
            m.paramTypes() == listOf(descriptorType, "F") &&
                m.returnType == weightedMethod.definingClass &&
                m.readStringFields(descriptorType).size >= 2
        } ?: throw PatchException("ChatGPT: Valdi font registry lookup not found.")

    val stringFields = registryLookup.readStringFields(descriptorType)
    val nameField = stringFields[0]
    val familyField = stringFields[1]

    val lookupRef = registryLookup.referenceString()
    val namedMethod = classes.asSequence()
        .flatMap { it.methods.asSequence() }
        .singleOrNull { m ->
            !AccessFlags.STATIC.isSet(m.accessFlags) &&
                !AccessFlags.ABSTRACT.isSet(m.accessFlags) &&
                m.returnType == TYPEFACE &&
                m.paramTypes() == listOf(descriptorType) &&
                m.callsSmali(lookupRef)
        }?.toMutableMethod() ?: throw PatchException("ChatGPT: Valdi named typeface lookup not found.")

    weightedMethod.returnCustomTypeface(
        requiredLocals = 2,
        loadSmali = """
            const/4 v0, 0x0
            iget-object v1, p0, ${descriptorField.definingClass}->${descriptorField.name}:$descriptorType
            if-eqz v1, :zaxor_f_vw_skip
            iget-object v0, v1, $descriptorType->${nameField.name}:$STRING
            iget-object v1, v1, $descriptorType->${familyField.name}:$STRING
            invoke-static {v0, v1, p1, p2}, $CUSTOM_FONT_CLASS->valdiTypeface(${STRING}${STRING}FZ)$TYPEFACE
            move-result-object v0
            :zaxor_f_vw_skip
        """.trimIndent(),
        alreadyMovedToV0 = true,
    )

    namedMethod.returnCustomTypeface(
        requiredLocals = 3,
        loadSmali = """
            const/4 v0, 0x0
            if-eqz p1, :zaxor_f_vn_skip
            iget-object v1, p1, $descriptorType->${enumField.name}:${enumField.type}
            if-eqz v1, :zaxor_f_vn_skip
            iget-object v0, p1, $descriptorType->${nameField.name}:$STRING
            iget-short v1, v1, ${weightField.definingClass}->${weightField.name}:S
            iget v2, p1, $descriptorType->${styleField.name}:I
            invoke-static {v0, v1, v2}, $CUSTOM_FONT_CLASS->valdiNamedTypeface(${STRING}II)$TYPEFACE
            move-result-object v0
            :zaxor_f_vn_skip
        """.trimIndent(),
        alreadyMovedToV0 = true,
    )
}

internal fun installChatGptFontAsset(slot: ChatGptFontSlot, path: String?, features: String? = null) {
    val font = path?.trim()?.takeIf { it.isNotEmpty() }?.let(::File)
        ?: throw PatchException("No custom font file was provided.")
    if (!font.isFile || font.extension.lowercase() !in setOf("ttf", "otf")) {
        throw PatchException("Select an existing TTF or OTF font file.")
    }
    val bytes = font.readBytes()
    val webFormat = when {
        bytes.startsWithBytes(byteArrayOf(0, 1, 0, 0)) || bytes.startsWithBytes("true".encodeToByteArray()) -> "ttf"
        bytes.startsWithBytes("OTTO".encodeToByteArray()) -> "otf"
        else -> throw PatchException("Selected file is not a valid TrueType or OpenType font.")
    }
    val axes = detectFontAxes(bytes)

    val fontDir = resourceFile("assets/zaxor/chatgpt/fonts").apply { mkdirs() }
    fontDir.resolve(slot.assetName).writeBytes(bytes)
    fontDir.resolve("${slot.assetName}-config.txt").writeText(
        listOf(if (axes?.hasWeight == true) "1" else "0", if (axes?.hasItalic == true) "1" else "0", features)
            .filterNotNull()
            .joinToString("\n"),
    )

    val stylesheet = resourceFile(SPACES_VISUALIZE_CSS)
    if (stylesheet.isFile && "var(${slot.previewVariable})" in stylesheet.readText()) {
        val dataFont = Base64.getEncoder().encodeToString(bytes)
        val source = "font-family:${slot.previewFamily};src:url(data:font/$webFormat;base64,$dataFont);"
        val weight = if (axes?.hasWeight == true) "1 1000" else "400"
        val italicCss = if (axes?.hasItalic == true) "@font-face{$source font-weight:$weight;font-style:italic;}\n" else ""
        val featureCss = features?.let {
            if (slot == ChatGptFontSlot.MONOSPACE) {
                ":where(pre,code,kbd,samp){font-feature-settings:$it;}\n"
            } else {
                "body{font-feature-settings:$it;}\n"
            }
        }.orEmpty()
        stylesheet.appendText("\n@font-face{$source font-weight:$weight;}\n$italicCss$featureCss")
        patchSpacesVisualizationFont(slot)
    }
}

private fun patchSpacesVisualizationFont(slot: ChatGptFontSlot) {
    val methods = mutableListOf<Method>()
    classDefForEach { cls ->
        for (m in cls.methods) {
            val strings = m.stringConstants()
            if (slot.previewVariable in strings && slot.previewFallback in strings) {
                methods += m
            }
        }
    }
    val target = methods.singleOrNull()?.toMutableMethod() ?: return
    val fontValue = target.implementation!!.instructions.withIndex().singleOrNull { (_, ins) ->
        ins.stringConstantOrNull() == slot.previewFallback
    } ?: return
    val reg = (fontValue.value as OneRegisterInstruction).registerA
    target.replaceInstruction(
        fontValue.index,
        BuilderInstruction31c(
            Opcode.CONST_STRING_JUMBO,
            reg,
            ImmutableStringReference("${slot.previewFamily},${slot.previewFallback}"),
        ),
    )
}

internal fun patchDirectMonospaceSpans() {
    val getMono = ImmutableMethodReference(CUSTOM_FONT_CLASS, "monospaceTypeface", emptyList(), TYPEFACE)
    val methods = mutableListOf<Method>()
    classDefForEach { cls ->
        for (m in cls.methods) {
            if (m.isTextPaintStateMethod() && m.callsSmali(MONOSPACE_FIELD)) {
                methods += m
            }
        }
    }
    if (methods.isEmpty()) {
        throw PatchException("ChatGPT: direct monospace text spans not found.")
    }
    for (span in methods.map { it.toMutableMethod() }) {
        val fields = span.implementation!!.instructions.withIndex()
            .filter { (_, ins) ->
                ins.opcode == Opcode.SGET_OBJECT &&
                    (ins as? ReferenceInstruction)?.reference.toString() == MONOSPACE_FIELD
            }
            .map { (i, ins) -> i to (ins as OneRegisterInstruction).registerA }
        for ((index, reg) in fields.asReversed()) {
            span.replaceInstruction(index, BuilderInstruction35c(Opcode.INVOKE_STATIC, 0, 0, 0, 0, 0, 0, getMono))
            span.addInstruction(index + 1, BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, reg))
        }
    }
}

internal fun patchFontFeatureCalls() {
    val paragraph = ComposeParagraphFingerprint.method
    if (paragraph.replacePaintCalls() == 0) {
        throw PatchException("ChatGPT: Compose paragraph font operations not found.")
    }
    classDefForEach { cls ->
        for (m in cls.methods) {
            if (m.isTextPaintStateMethod() && m.paintCallCount() > 0) {
                m.toMutableMethod().replacePaintCalls()
            }
        }
    }
    for (cls in resolveValdiPaintClasses()) {
        cls.methods.forEach { it.replacePaintCalls() }
    }
}

private fun resolveValdiPaintClasses(): List<MutableClass> {
    val elementFont = classDefByOrNull(ELEMENT_FONT) ?: return emptyList()
    val elementLayout = classDefByOrNull(ELEMENT_TEXT_LAYOUT_BUILDER) ?: return emptyList()
    val result = mutableListOf(elementFont, elementLayout)
    val attributesType = elementLayout.fields
        .filter { it.type.startsWith("L") }
        .mapNotNull { f -> classDefByOrNull(f.type)?.takeIf { it.hasPaintCalls() }?.type }
        .singleOrNull()
    if (attributesType != null) {
        val attributes = classDefByOrNull(attributesType)
        if (attributes != null) {
            result += attributes
            val binderType = attributes.methods.flatMap { it.paramTypes() }
                .filter { it.startsWith("L") }
                .distinct()
                .mapNotNull { t -> classDefByOrNull(t)?.takeIf { it.hasPaintCalls() }?.type }
                .filter { it != elementFont.type && it != elementLayout.type && it != attributesType }
                .singleOrNull()
            if (binderType != null) {
                classDefByOrNull(binderType)?.let { result += it }
            }
        }
    }
    return result.map(::mutableClassDefBy)
}

private fun MutableMethod.replacePaintCalls(): Int {
    val instructions = implementation?.instructions ?: return 0
    var count = 0
    for ((index, ins) in instructions.withIndex()) {
        val call = (ins as? ReferenceInstruction)?.reference as? MethodReference ?: continue
        val target = when (call.toString()) {
            SET_PAINT_TYPEFACE -> ImmutableMethodReference(CUSTOM_FONT_CLASS, "setTypeface", listOf(PAINT, TYPEFACE), TYPEFACE)
            SET_PAINT_FEATURES -> ImmutableMethodReference(CUSTOM_FONT_CLASS, "setFontFeatureSettings", listOf(PAINT, STRING), "V")
            SET_VIEW_TYPEFACE -> ImmutableMethodReference(CUSTOM_FONT_CLASS, "setViewTypeface", listOf(TEXT_VIEW, TYPEFACE), "V")
            SET_VIEW_FEATURES -> ImmutableMethodReference(CUSTOM_FONT_CLASS, "setViewFontFeatureSettings", listOf(TEXT_VIEW, STRING), "V")
            else -> continue
        }
        val replacement = when (ins.opcode) {
            Opcode.INVOKE_VIRTUAL -> (ins as FiveRegisterInstruction).run {
                BuilderInstruction35c(Opcode.INVOKE_STATIC, registerCount, registerC, registerD, registerE, registerF, registerG, target)
            }
            Opcode.INVOKE_VIRTUAL_RANGE -> (ins as RegisterRangeInstruction).run {
                BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE, startRegister, registerCount, target)
            }
            else -> continue
        }
        replaceInstruction(index, replacement)
        count++
    }
    return count
}

private var fontTrampolineCounter = 0

private fun MutableMethod.returnCustomTypeface(
    requiredLocals: Int,
    loadSmali: String,
    alreadyMovedToV0: Boolean = false,
) {
    val moveLine = if (alreadyMovedToV0) "" else "move-result-object v0\n"
    val totalRegs = implementation?.registerCount ?: 0
    if (ensureMinimumLocals(this, requiredLocals) && totalRegs <= 16) {
        addInstructionsWithLabels(
            0,
            """
                $loadSmali
                ${moveLine}if-eqz v0, :zaxor_font_original
                return-object v0
            """.trimIndent(),
            ExternalLabel("zaxor_font_original", getInstruction(0)),
        )
        return
    }

    // Method has fewer local registers than needed or >16 total registers:
    // preserve the original body verbatim as a private helper and replace the entry with a clean trampoline.
    val owner = mutableClassDefBy(definingClass)
    val isStatic = AccessFlags.STATIC.isSet(accessFlags)
    val helperName = "zaxor_font_orig_${name}_${fontTrampolineCounter++}"
    val helperFlags = if (isStatic) {
        AccessFlags.PRIVATE.value or AccessFlags.STATIC.value
    } else {
        AccessFlags.PRIVATE.value
    }
    val paramsCopy = parameters.map { ImmutableMethodParameter(it.type, it.annotations, it.name) }
    val origImpl = ImmutableMethodImplementation.of(implementation!!)
    val helperMethod = ImmutableMethod(
        definingClass,
        helperName,
        paramsCopy,
        returnType,
        helperFlags,
        null,
        null,
        origImpl,
    ).toMutable()

    val paramWords = parameterWordCount()
    val invokeOp = if (isStatic) "invoke-static/range" else "invoke-direct/range"
    val lastParam = paramWords - 1
    val wrapperImpl = MutableMethodImplementation(paramWords + requiredLocals)
    val wrapperMethod = ImmutableMethod(
        definingClass,
        name,
        paramsCopy,
        returnType,
        accessFlags,
        annotations,
        hiddenApiRestrictions,
        wrapperImpl,
    ).toMutable()

    wrapperMethod.addInstructions(
        0,
        """
            $loadSmali
            ${moveLine}if-eqz v0, :zaxor_font_original
            return-object v0
            :zaxor_font_original
            $invokeOp {p0 .. p$lastParam}, $definingClass->$helperName(${paramTypes().joinToString("")})$returnType
            move-result-object v0
            return-object v0
        """.trimIndent(),
    )

    owner.methods.remove(this)
    owner.methods.add(helperMethod)
    owner.methods.add(wrapperMethod)
}

private fun allDexClasses(): List<ClassDef> {
    val out = mutableListOf<ClassDef>()
    classDefForEach { out += it }
    return out
}

private fun Method.isTextPaintStateMethod(): Boolean =
    (name == "updateDrawState" || name == "updateMeasureState") && paramTypes() == listOf(TEXT_PAINT)

private fun Method.callsSmali(smali: String): Boolean =
    implementation?.instructions?.any { (it as? ReferenceInstruction)?.reference?.toString() == smali } == true

private fun Method.paintCallCount(): Int =
    implementation?.instructions?.count {
        val ref = (it as? ReferenceInstruction)?.reference as? MethodReference ?: return@count false
        ref.toString() in PAINT_CALLS
    } ?: 0

private fun Method.readStringFields(owner: String): List<FieldReference> {
    val map = LinkedHashMap<String, FieldReference>()
    implementation?.instructions?.forEach { ins ->
        val f = (ins as? ReferenceInstruction)?.reference as? FieldReference ?: return@forEach
        if (f.definingClass == owner && f.type == STRING) {
            map["${f.definingClass}->${f.name}:${f.type}"] = f
        }
    }
    return map.values.toList()
}

private fun Method.referenceString(): String = "$definingClass->$name(${paramTypes().joinToString("")})$returnType"
private fun ClassDef.hasPaintCalls(): Boolean = methods.any { it.paintCallCount() > 0 }
private fun ClassDef.stringFields(): List<Field> = fields.filter { !AccessFlags.STATIC.isSet(it.accessFlags) && it.type == STRING }
private fun ClassDef.instanceIntField(): Field? = fields.singleOrNull { !AccessFlags.STATIC.isSet(it.accessFlags) && it.type == "I" }
private fun ClassDef.shortField(): Field? = fields.singleOrNull { !AccessFlags.STATIC.isSet(it.accessFlags) && it.type == "S" }
private fun ClassDef.enumField(): Field? = fields.singleOrNull { f ->
    !AccessFlags.STATIC.isSet(f.accessFlags) && f.type.startsWith("L") && classDefByOrNull(f.type)?.shortField() != null
}
private fun Method.paramTypes(): List<String> = parameters.map { it.type }
private fun Method.descriptor(): String = paramTypes().joinToString("", "(", ")") + returnType
private fun Method.toMutableMethod(): MutableMethod {
    val desc = descriptor()
    return mutableClassDefBy(definingClass).methods.singleOrNull { it.name == name && it.descriptor() == desc }
        ?: throw PatchException("ChatGPT: failed resolving mutable method $definingClass->$name$desc")
}
private fun ByteArray.startsWithBytes(prefix: ByteArray): Boolean =
    size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
