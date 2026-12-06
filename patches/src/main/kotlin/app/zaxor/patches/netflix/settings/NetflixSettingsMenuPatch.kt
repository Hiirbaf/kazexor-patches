// patches/src/main/kotlin/app/zaxor/patches/netflix/settings/NetflixSettingsMenuPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Zaxor Netflix bilingual Settings hub & shortcuts

package app.zaxor.patches.netflix.settings

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.netflix.setup.bypassTamperProtectionPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_SETTINGS
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_PREFIX
import app.zaxor.patches.netflix.shared.NetflixConstants.RUNTIME_CLASS
import app.zaxor.patches.netflix.shared.NetflixConstants.SETTINGS_ACTIVITY_NAME
import app.zaxor.patches.netflix.shared.applyNetflixDefault
import app.zaxor.patches.netflix.shared.ensureApplicationOnCreateHooked
import app.zaxor.patches.netflix.shared.stringConstants
import com.android.tools.smali.dexlib2.Opcode
import org.w3c.dom.Document
import org.w3c.dom.Element

private val settingsLanguageOption = stringOption(
    key = "defaultLanguage",
    default = "auto",
    values = mapOf(
        "Auto (Follow System)" to "auto",
        "Tiếng Việt" to "vi",
        "English" to "en",
    ),
    title = "Default settings language",
    description = "Initial language for the Netflix X0R in-app settings hub (switchable live anytime).",
    required = true,
) { it in setOf("auto", "vi", "en") }

private val settingsManifestPatch = resourcePatch {
    execute {
        document("AndroidManifest.xml").use { manifest ->
            val application = manifest.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("Netflix: AndroidManifest.xml missing <application> element.")
            val activities = application.getElementsByTagName("activity")
            val exists = (0 until activities.length).any {
                (activities.item(it) as? Element)?.getAttribute("android:name") == SETTINGS_ACTIVITY_NAME
            }
            if (!exists) {
                application.appendChild(
                    manifest.el(
                        "activity",
                        "android:name" to SETTINGS_ACTIVITY_NAME,
                        "android:exported" to "true",
                        "android:label" to "Netflix X0R",
                        "android:theme" to "@android:style/Theme.Translucent.NoTitleBar",
                        children = listOf(
                            manifest.el(
                                "intent-filter",
                                children = listOf(
                                    manifest.el("action", "android:name" to "android.intent.action.VIEW"),
                                    manifest.el("category", "android:name" to "android.intent.category.DEFAULT"),
                                    manifest.el("category", "android:name" to "android.intent.category.BROWSABLE"),
                                    manifest.el("data", "android:scheme" to "zaxor-netflix", "android:host" to "settings"),
                                ),
                            ),
                        ),
                    ),
                )
            }
        }
    }
}

@Suppress("unused")
val netflixSettingsMenuPatch = bytecodePatch(
    name = "Settings menu",
    description = "Adds the bilingual (Vietnamese/English) 'Netflix X0R' settings hub directly inside Netflix App Settings, launcher shortcuts, and zaxor-netflix://settings with live toggles, Master Pause, Sleep Timer, Hidden Categories, JSON Backup, and Diagnostic Logs.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_NETFLIX)
    category(CATEGORY_SETTINGS)
    dependsOn(bypassTamperProtectionPatch, settingsManifestPatch)
    extendWith(EXTENSION_FILE)
    settingsLanguageOption()

    execute {
        ensureApplicationOnCreateHooked()
        applyNetflixDefault("nf_language", settingsLanguageOption.value ?: "auto")

        // Inject native "Netflix X0R" entry banner into Netflix's own App Settings screen (SettingsFragment).
        // Structurally identified by "pref.screen" + "nf_play_no_wifi_warning" and onViewCreated(View, Bundle).
        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            val strings = cls.methods.flatMap { it.stringConstants() }.toSet()
            if ("pref.screen" !in strings || "nf_play_no_wifi_warning" !in strings) return@classDefForEach

            val mutableCls = mutableClassDefBy(cls)
            val onViewCreated = mutableCls.methods.firstOrNull { m ->
                m.returnType == "V" &&
                    m.parameterTypes.size == 2 &&
                    m.parameterTypes[0].toString() == "Landroid/view/View;" &&
                    m.parameterTypes[1].toString() == "Landroid/os/Bundle;" &&
                    m.implementation != null
            } ?: return@classDefForEach

            val insns = onViewCreated.implementation!!.instructions.toList()
            val retIdx = insns.indexOfLast { it.opcode == Opcode.RETURN_VOID }
            if (retIdx >= 0) {
                onViewCreated.addInstruction(
                    retIdx,
                    "invoke-static/range {p1 .. p1}, $RUNTIME_CLASS->attachSettingsBanner(Landroid/view/View;)V",
                )
            }
        }
    }
}

private fun Document.el(
    tag: String,
    vararg attrs: Pair<String, String>,
    children: List<Element> = emptyList(),
): Element = createElement(tag).apply {
    for ((k, v) in attrs) setAttribute(k, v)
    children.forEach(::appendChild)
}
