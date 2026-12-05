// patches/src/main/kotlin/app/zaxor/patches/chatgpt/appearance/AmoledDarkThemePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Compose + XML + Window AMOLED & Dark Theme Studio

package app.zaxor.patches.chatgpt.appearance

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.classDefByOrNull
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.isObfuscatedType
import app.zaxor.patches.chatgpt.shared.isStaticMethod
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.replaceVirtualWithStatic
import app.zaxor.patches.chatgpt.shared.smaliRegisterName
import app.zaxor.patches.chatgpt.shared.stringConstants
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference
import org.w3c.dom.Element

private const val VIEW_SET_BG_COLOR = "Landroid/view/View;->setBackgroundColor(I)V"
private val COMPOSE_DARK_SURFACE_21 = 0xFF212121_00000000uL.toLong()
private val COMPOSE_DARK_SURFACE_0D = 0xFF0D0D0D_00000000uL.toLong()

/** ChatGPT dark theme hex values (Compose & XML dark slate surfaces) mapped to OLED true black. */
private val DARK_XML_SURFACE_VALUES = setOf(
    "#212121", "#ff212121",
    "#171717", "#ff171717",
    "#181818", "#ff181818",
    "#121212", "#ff121212",
    "#0d0d0d", "#ff0d0d0d",
)

private val DARK_XML_ELEVATED_VALUES = setOf(
    "#2f2f2f", "#ff2f2f2f",
    "#2a2a2a", "#ff2a2a2a",
    "#303030", "#ff303030",
)

private val amoledPresetOption = stringOption(
    key = "amoledPreset",
    default = "pure_black",
    values = mapOf(
        "Pure Black (#000000)" to "pure_black",
        "Midnight Navy (#050914)" to "midnight",
        "Obsidian Charcoal (#0A0A0D)" to "obsidian",
    ),
    title = "AMOLED dark theme preset",
    description = "Initial dark-mode OLED palette applied to Jetpack Compose surfaces and windows (changeable live in Settings).",
    required = true,
) { it in setOf("pure_black", "midnight", "obsidian") }

private val amoledElevatedOption = booleanOption(
    key = "amoledElevated",
    default = true,
    title = "Keep elevated cards slightly lifted (#0E0E0E)",
    description = "Keeps bottom sheets, cards, and user chat bubbles subtly lifted above pure #000000 black for contrast.",
)

@Suppress("unused")
val amoledDarkThemePatch = patch(
    name = "AMOLED dark theme",
    description = "Remaps ChatGPT's Jetpack Compose dark theme palette, XML night colors, Activity window background, status/navigation bars, and View dark fills to Pure Black (#000000), Midnight Navy, or Obsidian while leaving Light mode untouched. [Toggle in Settings: Restart, opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)
    amoledPresetOption()
    amoledElevatedOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.AMOLED_DARK_THEME)
        val preset = amoledPresetOption.value ?: "pure_black"
        val elevated = amoledElevatedOption.value ?: true
        applyChatGptDefault("cg_amoled_preset", preset)
        applyChatGptDefault("cg_amoled_elevated", elevated.toString())

        val baseHex = when (preset) {
            "midnight" -> "#ff050914"
            "obsidian" -> "#ff0a0a0d"
            else -> "#ff000000"
        }
        val liftedHex = when {
            !elevated -> baseHex
            preset == "midnight" -> "#ff0d1526"
            preset == "obsidian" -> "#ff15151b"
            else -> "#ff0e0e0e"
        }

        // 1. XML colors.xml night/dark overrides.
        for (colorsPath in listOf("res/values-night/colors.xml", "res/values/colors.xml")) {
            if (!resourceFile(colorsPath).isFile) continue
            document(colorsPath).use { doc ->
                val nodes = doc.getElementsByTagName("color")
                for (i in 0 until nodes.length) {
                    val el = nodes.item(i) as Element
                    val raw = el.textContent?.trim()?.lowercase() ?: continue
                    val name = el.getAttribute("name").lowercase()
                    val isNightFile = colorsPath.contains("values-night")
                    val isDarkNamed = isNightFile || name.contains("dark") || name.contains("night")
                    if (!isDarkNamed) continue
                    when {
                        raw in DARK_XML_SURFACE_VALUES -> el.textContent = baseHex
                        raw in DARK_XML_ELEVATED_VALUES -> el.textContent = liftedHex
                    }
                }
            }
        }

        // 2. Structural Jetpack Compose ThemeColors factory hook (e.g. Lr1e0;->C(Lq9r;)Lher;).
        val darkModeEnums = mutableSetOf<String>()
        classDefForEach { def ->
            if (!isObfuscatedType(def.type) || def.superclass != "Ljava/lang/Enum;") return@classDefForEach
            val strs = def.methods.flatMap { it.stringConstants() }.toSet()
            if ("Light" in strs && "Dark" in strs && "DarkHighContrast" in strs) {
                darkModeEnums += def.type
            }
        }
        val themeFactories = mutableListOf<Pair<String, Method>>()
        classDefForEach { def ->
            if (!isObfuscatedType(def.type)) return@classDefForEach
            for (m in def.methods) {
                if (!isStaticMethod(m.accessFlags)) continue
                if (m.parameterTypes.size != 1) continue
                if (m.parameterTypes[0].toString() !in darkModeEnums) continue
                if (!isObfuscatedType(m.returnType)) continue
                val wideLiterals = m.implementation?.instructions
                    ?.mapNotNull { (it as? WideLiteralInstruction)?.wideLiteral }
                    ?.toSet() ?: continue
                if (COMPOSE_DARK_SURFACE_21 in wideLiterals && COMPOSE_DARK_SURFACE_0D in wideLiterals) {
                    themeFactories += def.type to m
                }
            }
        }
        if (themeFactories.isEmpty()) {
            throw PatchException(
                "ChatGPT AMOLED: Compose theme palette factory not found (enums=${darkModeEnums.size}).",
            )
        }
        for ((owner, m) in themeFactories) {
            val target = mutableClassDefBy(owner).methods.first {
                it.name == m.name && it.parameterTypes == m.parameterTypes && it.returnType == m.returnType
            }
            val returns = target.implementation!!.instructions.withIndex()
                .filter { it.value.opcode == Opcode.RETURN_OBJECT }
                .map { it.index }
                .reversed()
            for (idx in returns) {
                val reg = (target.getInstruction(idx) as OneRegisterInstruction).registerA
                val regName = target.smaliRegisterName(reg)
                // Replace RETURN_OBJECT in-place so existing branch labels targeting idx execute our remap.
                target.replaceInstruction(
                    idx,
                    "invoke-static/range {$regName .. $regName}, $RUNTIME_CLASS->transformComposeTheme(Ljava/lang/Object;)Ljava/lang/Object;",
                )
                target.addInstructions(
                    idx + 1,
                    """
                        move-result-object $regName
                        check-cast $regName, ${target.returnType}
                        return-object $regName
                    """.trimIndent(),
                )
            }
        }

        // 3. Route View.setBackgroundColor(int) through ChatGptRuntime.setViewBackgroundColor for legacy Views.
        val replacementRef = ImmutableMethodReference(
            RUNTIME_CLASS,
            "setViewBackgroundColor",
            listOf("Landroid/view/View;", "I"),
            "V",
        )
        val owners = mutableListOf<String>()
        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val hits = def.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    (ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                        ((ins as ReferenceInstruction).reference as? MethodReference)?.toString() == VIEW_SET_BG_COLOR
                } == true
            }
            if (hits) owners += def.type
        }
        for (owner in owners) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                val code = method.implementation?.instructions?.toList() ?: continue
                code.indices.reversed().forEach { idx ->
                    val ins = code[idx]
                    if (ins.opcode != Opcode.INVOKE_VIRTUAL && ins.opcode != Opcode.INVOKE_VIRTUAL_RANGE) return@forEach
                    val ref = ((ins as ReferenceInstruction).reference as? MethodReference)?.toString()
                    if (ref == VIEW_SET_BG_COLOR) {
                        method.replaceVirtualWithStatic(idx, method.getInstruction(idx), replacementRef)
                    }
                }
            }
        }
    }
}
