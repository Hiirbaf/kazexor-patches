// patches/src/main/kotlin/app/zaxor/patches/chatgpt/system/SpoofRegionPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Live-configurable Locale, Telephony & TimeZone region spoofing
// Portions derived from Kydaix/Patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.system

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.REGION_SPOOF_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.replaceStaticWithStatic
import app.zaxor.patches.chatgpt.shared.replaceVirtualWithStatic
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

private const val LOCALE = "Ljava/util/Locale;"
private const val LOCALE_CATEGORY = "Ljava/util/Locale\$Category;"
private const val LOCALE_LIST = "Landroid/os/LocaleList;"
private const val TELEPHONY = "Landroid/telephony/TelephonyManager;"
private const val TIMEZONE = "Ljava/util/TimeZone;"
private const val ZONE_ID = "Ljava/time/ZoneId;"
private const val STRING = "Ljava/lang/String;"

private val STATIC_SPOOF_MAP: Map<String, ImmutableMethodReference> = mapOf(
    "$LOCALE->getDefault()$LOCALE" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getDefault", emptyList(), LOCALE),
    "$LOCALE->getDefault($LOCALE_CATEGORY)$LOCALE" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getDefault", listOf(LOCALE_CATEGORY), LOCALE),
    "$LOCALE_LIST->getDefault()$LOCALE_LIST" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getDefaultLocaleList", emptyList(), LOCALE_LIST),
    "$LOCALE_LIST->getAdjustedDefault()$LOCALE_LIST" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getAdjustedDefaultLocaleList", emptyList(), LOCALE_LIST),
    "$TIMEZONE->getDefault()$TIMEZONE" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getDefaultTimeZone", emptyList(), TIMEZONE),
    "$ZONE_ID->systemDefault()$ZONE_ID" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "systemDefaultZone", emptyList(), ZONE_ID),
)

private val VIRTUAL_SPOOF_MAP: Map<String, ImmutableMethodReference> = mapOf(
    "$TELEPHONY->getSimCountryIso()$STRING" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getSimCountryIso", listOf(TELEPHONY), STRING),
    "$TELEPHONY->getNetworkCountryIso()$STRING" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getNetworkCountryIso", listOf(TELEPHONY), STRING),
    "$TELEPHONY->getNetworkCountryIso(I)$STRING" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getNetworkCountryIso", listOf(TELEPHONY, "I"), STRING),
    "$TELEPHONY->getSimOperator()$STRING" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getSimOperator", listOf(TELEPHONY), STRING),
    "$TELEPHONY->getNetworkOperator()$STRING" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getNetworkOperator", listOf(TELEPHONY), STRING),
    "$TELEPHONY->getSimOperatorName()$STRING" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getSimOperatorName", listOf(TELEPHONY), STRING),
    "$TELEPHONY->getNetworkOperatorName()$STRING" to
        ImmutableMethodReference(REGION_SPOOF_CLASS, "getNetworkOperatorName", listOf(TELEPHONY), STRING),
)

private val regionCountryOption = stringOption(
    key = "regionCountry",
    default = "US",
    title = "Default spoofed country (ISO 2-letter)",
    description = "Country code reported when Spoof Region is enabled in ChatGPT X0R Settings (e.g. US, GB, JP, SG).",
    required = true,
) { it != null && it.trim().length == 2 && it.trim().all { ch -> ch.isLetter() } }

private val regionKeepLanguageOption = booleanOption(
    key = "keepLanguage",
    default = true,
    title = "Keep system UI language",
    description = "Preserves your UI language (e.g. Vietnamese) while replacing only the region/country code.",
)

private val regionTimeZoneOption = stringOption(
    key = "regionTimeZone",
    default = "",
    title = "Default spoofed timezone (optional)",
    description = "Optional IANA timezone ID (e.g. America/New_York). Leave blank to keep your system timezone.",
    required = false,
)

@Suppress("unused")
val spoofRegionPatch = patch(
    name = "Spoof region & locale",
    description = "Overrides Locale, LocaleList, TelephonyManager SIM/network country & carrier, and optional TimeZone reported inside ChatGPT. Change country/timezone anytime in ChatGPT X0R Settings. [Toggle in Settings: Restart, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)
    regionCountryOption()
    regionKeepLanguageOption()
    regionTimeZoneOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.SPOOF_REGION)
        applyChatGptDefault("cg_region_country", (regionCountryOption.value ?: "US").trim().uppercase())
        applyChatGptDefault("cg_region_keep_lang", (regionKeepLanguageOption.value ?: true).toString())
        applyChatGptDefault("cg_region_timezone", (regionTimeZoneOption.value ?: "").trim())

        val owners = mutableListOf<String>()
        classDefForEach { def ->
            if (def.type.startsWith(EXTENSION_PREFIX) ||
                def.type.startsWith("Landroidx/") ||
                def.type.startsWith("Lkotlin/") ||
                def.type.startsWith("Lkotlinx/")
            ) {
                return@classDefForEach
            }
            val hits = def.methods.any { m ->
                m.implementation?.instructions?.any { ins ->
                    val ref = ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.toString()
                        ?: return@any false
                    ((ins.opcode == Opcode.INVOKE_STATIC || ins.opcode == Opcode.INVOKE_STATIC_RANGE) &&
                        ref in STATIC_SPOOF_MAP) ||
                        ((ins.opcode == Opcode.INVOKE_VIRTUAL || ins.opcode == Opcode.INVOKE_VIRTUAL_RANGE) &&
                            ref in VIRTUAL_SPOOF_MAP)
                } == true
            }
            if (hits) owners += def.type
        }

        var rewritten = 0
        for (owner in owners) {
            val mutable = mutableClassDefBy(owner)
            for (method in mutable.methods) {
                val code = method.implementation?.instructions?.toList() ?: continue
                code.indices.reversed().forEach { idx ->
                    val ins = code[idx]
                    val ref = ((ins as? ReferenceInstruction)?.reference as? MethodReference)?.toString()
                        ?: return@forEach
                    when (ins.opcode) {
                        Opcode.INVOKE_STATIC, Opcode.INVOKE_STATIC_RANGE -> {
                            val target = STATIC_SPOOF_MAP[ref] ?: return@forEach
                            if (method.replaceStaticWithStatic(idx, method.getInstruction(idx), target)) {
                                rewritten++
                            }
                        }
                        Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE -> {
                            val target = VIRTUAL_SPOOF_MAP[ref] ?: return@forEach
                            if (method.replaceVirtualWithStatic(idx, method.getInstruction(idx), target)) {
                                rewritten++
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
        if (rewritten == 0) {
            throw PatchException("ChatGPT: no Locale, TelephonyManager, or TimeZone call site found.")
        }
    }
}
