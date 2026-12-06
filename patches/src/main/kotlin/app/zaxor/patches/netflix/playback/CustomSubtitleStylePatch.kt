// patches/src/main/kotlin/app/zaxor/patches/netflix/playback/CustomSubtitleStylePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / In-app custom subtitle appearance override

package app.zaxor.patches.netflix.playback

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.intOption
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.netflix.settings.netflixSettingsMenuPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_PLAYBACK
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_PREFIX
import app.zaxor.patches.netflix.shared.NetflixConstants.RUNTIME_CLASS
import app.zaxor.patches.netflix.shared.NetflixFeatureId
import app.zaxor.patches.netflix.shared.applyNetflixDefault
import app.zaxor.patches.netflix.shared.markNetflixFeatureApplied
import app.zaxor.patches.netflix.shared.paramTypeStrings
import app.zaxor.patches.netflix.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

@Suppress("unused")
val customSubtitleStylePatch = bytecodePatch(
    name = "Custom subtitle styling",
    description = "Overrides subtitle text color, font size (75%–175%), drop shadow / outline edge, and background opacity directly inside Netflix X0R Settings without using the website. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_PLAYBACK)
    compatibleWith(COMPATIBILITY_NETFLIX)
    dependsOn(netflixSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    val defaultColor by stringOption(
        key = "defaultSubtitleColor",
        default = "white",
        values = mapOf(
            "White" to "white",
            "Yellow" to "yellow",
            "Cyan" to "cyan",
            "Lime" to "lime",
        ),
        title = "Default subtitle color",
        description = "Initial subtitle text color when enabled (changeable live in Settings).",
        required = true,
    ) { it in setOf("white", "yellow", "cyan", "lime") }

    val defaultSizePercent by intOption(
        key = "defaultSubtitleSizePercent",
        default = 125,
        values = mapOf("75%" to 75, "100%" to 100, "125%" to 125, "150%" to 150, "175%" to 175),
        title = "Default subtitle font size (%)",
        description = "Initial subtitle size percentage when enabled (changeable live in Settings).",
        required = true,
    ) { it in 50..220 }

    execute {
        markNetflixFeatureApplied(NetflixFeatureId.CUSTOM_SUBTITLE_STYLE)
        applyNetflixDefault("nf_sub_color", defaultColor ?: "white")
        applyNetflixDefault("nf_sub_size_pct", (defaultSizePercent ?: 125).toString())

        var subtitlePrefClassName: String? = null
        var textStyleHooked = 0

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach

            // 1. Locate JSON-backed SubtitlePreference implementation (o.laL)
            if (subtitlePrefClassName == null) {
                val hasStringCtor = cls.methods.any { m ->
                    m.name == "<init>" &&
                        m.paramTypeStrings() == listOf("Ljava/lang/String;") &&
                        m.stringConstants().let { s ->
                            "charEdgeAttrs" in s && "backgroundOpacity" in s && "windowOpacity" in s && "charColor" in s
                        }
                }
                if (hasStringCtor && cls.type.startsWith("L") && cls.type.endsWith(";")) {
                    subtitlePrefClassName = cls.type.substring(1, cls.type.length - 1).replace('/', '.')
                }
            }

            // 2. Locate TextStyle builder class (o.kWr) via its diagnostic toString() labels
            val isTextStyleClass = cls.methods.any { m ->
                m.name == "toString" &&
                    m.parameterTypes.isEmpty() &&
                    m.stringConstants().let { s ->
                        "TextStyle [" in s && ", FontSize=" in s && ", BackgroundOpacity=" in s
                    }
            }
            if (!isTextStyleClass) return@classDefForEach

            val mutCls = mutableClassDefBy(cls.type)
            val factory = mutCls.methods.firstOrNull { m ->
                AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.parameterTypes.size == 1 &&
                    m.returnType == cls.type &&
                    m.implementation != null
            } ?: return@classDefForEach

            val prefInterfaceType = factory.parameterTypes[0].toString()

            // Wrap returns FIRST (reverse order) so index 0 insertion does not shift indices
            val insns = factory.implementation!!.instructions.toList()
            for (i in insns.indices.reversed()) {
                if (insns[i].opcode != Opcode.RETURN_OBJECT) continue
                val reg = (insns[i] as OneRegisterInstruction).registerA
                factory.addInstructions(
                    i,
                    """
                        invoke-static/range { v$reg .. v$reg }, $RUNTIME_CLASS->overrideSubtitleTextStyle(Ljava/lang/Object;)Ljava/lang/Object;
                        move-result-object v$reg
                        check-cast v$reg, ${cls.type}
                    """.trimIndent(),
                )
            }

            // Override input SubtitlePreference at method entry (works even if original pref is null)
            factory.addInstructions(
                0,
                """
                    invoke-static/range { p0 .. p0 }, $RUNTIME_CLASS->overrideSubtitlePref(Ljava/lang/Object;)Ljava/lang/Object;
                    move-result-object p0
                    check-cast p0, $prefInterfaceType
                """.trimIndent(),
            )
            textStyleHooked++
        }

        val prefClass = subtitlePrefClassName
            ?: throw PatchException("Netflix SubtitlePreference JSON class not found")
        if (textStyleHooked == 0) {
            throw PatchException("Netflix subtitle TextStyle factory method not found")
        }
        applyNetflixDefault("nf_subtitle_pref_class", prefClass)
    }
}
