// patches/src/main/kotlin/app/zaxor/patches/netflix/settings/NetflixSettingsMenuPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Zaxor Netflix bilingual Settings hub & shortcuts

package app.zaxor.patches.netflix.settings

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.netflix.setup.bypassTamperProtectionPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_SETTINGS
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.SETTINGS_ACTIVITY_NAME
import app.zaxor.patches.netflix.shared.applyNetflixDefault
import app.zaxor.patches.netflix.shared.ensureApplicationOnCreateHooked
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
    description = "Adds the bilingual (Vietnamese/English) 'Netflix X0R' settings hub via launcher shortcut and zaxor-netflix://settings with live toggles, Master Pause, Sleep Timer, Hidden Categories, JSON Backup, and Diagnostic Logs.",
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
