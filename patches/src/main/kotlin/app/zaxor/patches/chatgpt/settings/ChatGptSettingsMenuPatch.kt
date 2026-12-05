// patches/src/main/kotlin/app/zaxor/patches/chatgpt/settings/ChatGptSettingsMenuPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Zaxor ChatGPT bilingual Settings menu & launcher hub

package app.zaxor.patches.chatgpt.settings

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.stringOption
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_SETTINGS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_FILE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.SETTINGS_ACTIVITY_NAME
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.bakeChatGptSymbolTable
import app.zaxor.patches.chatgpt.shared.ensureChatGptLifecycleHooked
import app.zaxor.patches.chatgpt.shared.ensureMinimumLocals
import app.zaxor.patches.chatgpt.shared.findMethodByStrings
import app.zaxor.patches.chatgpt.shared.findSettingsClickDispatcher
import app.zaxor.patches.chatgpt.shared.recordOriginalIdentity
import app.zaxor.patches.chatgpt.shared.resolveChatGptSymbols
import app.zaxor.patches.chatgpt.shared.stringConstantOrNull
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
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
    description = "Initial language for the ChatGPT X0R in-app settings menu (switchable live anytime).",
    required = true,
) { it in setOf("auto", "vi", "en") }

/**
 * Base settings menu patch for ChatGPT. Injects the "Zaxor ChatGPT" card right below Account
 * inside ChatGPT Settings, registers a deep-link Activity (`zaxor-chatgpt://settings`) + dynamic
 * launcher shortcut, and bakes ChatGPT's shape-resolved R8 symbol table into the extension.
 */
@Suppress("unused")
val chatGptSettingsMenuPatch = patch(
    name = "Settings menu",
    description = "Adds a bilingual (Vietnamese/English) 'ChatGPT X0R' settings hub right inside ChatGPT Settings with live toggles, Master Pause, Prompt Library, Local Chat Search, Bulk Export, and JSON Backup.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_SETTINGS)
    extendWith(EXTENSION_FILE)
    settingsLanguageOption()

    execute {
        recordOriginalIdentity()
        ensureChatGptLifecycleHooked()
        applyChatGptDefault("cg_language", settingsLanguageOption.value ?: "auto")

        // 1. Add custom vector icon to ChatGPT's Compose design resources (when folder exists).
        val iconsDir = resourceFile("assets/composeResources/com.openai.kmp.platform.design.resources/drawable")
        if (iconsDir.isDirectory) {
            iconsDir.resolve("zaxor_settings_24.xml").writeText(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <vector xmlns:android="http://schemas.android.com/apk/res/android"
                    android:width="24dp"
                    android:height="24dp"
                    android:viewportWidth="24"
                    android:viewportHeight="24">
                    <path
                        android:fillColor="#FF000000"
                        android:pathData="M19.14,12.94c0.04,-0.3 0.06,-0.61 0.06,-0.94c0,-0.32 -0.02,-0.64 -0.07,-0.94l2.03,-1.58c0.18,-0.14 0.23,-0.41 0.12,-0.61l-1.92,-3.32c-0.12,-0.22 -0.37,-0.29 -0.59,-0.22l-2.39,0.96c-0.5,-0.38 -1.03,-0.7 -1.62,-0.94L14.4,2.81c-0.04,-0.24 -0.24,-0.41 -0.48,-0.41h-3.84c-0.24,0 -0.43,0.17 -0.47,0.41L9.25,5.35C8.66,5.59 8.12,5.92 7.63,6.29L5.24,5.33c-0.22,-0.08 -0.47,0 -0.59,0.22L2.74,8.87C2.62,9.08 2.66,9.34 2.86,9.48l2.03,1.58C4.84,11.36 4.8,11.69 4.8,12s0.02,0.64 0.07,0.94l-2.03,1.58c-0.18,0.14 -0.23,0.41 -0.12,0.61l1.92,3.32c0.12,0.22 0.37,0.29 0.59,0.22l2.39,-0.96c0.5,0.38 1.03,0.7 1.62,0.94l0.36,2.54c0.05,0.24 0.24,0.41 0.48,0.41h3.84c0.24,0 0.44,-0.17 0.47,-0.41l0.36,-2.54c0.59,-0.24 1.13,-0.56 1.62,-0.94l2.39,0.96c0.22,0.08 0.47,0 0.59,-0.22l1.92,-3.32c0.12,-0.22 0.07,-0.47 -0.12,-0.61L19.14,12.94zM12,15.6c-1.98,0 -3.6,-1.62 -3.6,-3.6s1.62,-3.6 3.6,-3.6s3.6,1.62 3.6,3.6S13.98,15.6 12,15.6z" />
                </vector>
                """.trimIndent() + "\n",
            )
        }

        // 2. Add label string resource.
        document("res/values/strings.xml").use { doc ->
            val root = doc.documentElement
            var exists = false
            for (i in 0 until root.childNodes.length) {
                val node = root.childNodes.item(i)
                if (node is Element && node.getAttribute("name") == "zaxor_chatgpt_settings_row") {
                    exists = true
                    break
                }
            }
            if (!exists) {
                root.appendChild(doc.createElement("string").apply {
                    setAttribute("name", "zaxor_chatgpt_settings_row")
                    textContent = "ChatGPT X0R"
                })
            }
        }

        // 3. Register non-exported internal Settings Activity + non-BROWSABLE MainActivity deep link.
        // Removing android:exported and BROWSABLE prevents web-link / third-party bypass of App Lock.
        document("AndroidManifest.xml").use { manifest ->
            val application = manifest.getElementsByTagName("application").item(0) as? Element
                ?: throw PatchException("ChatGPT: AndroidManifest.xml missing <application> element.")
            val activities = application.getElementsByTagName("activity")
            var settingsPresent = false
            var mainActivityEl: Element? = null
            for (i in 0 until activities.length) {
                val el = activities.item(i) as? Element ?: continue
                val actName = el.getAttribute("android:name")
                if (actName == SETTINGS_ACTIVITY_NAME) {
                    settingsPresent = true
                }
                if (actName == "com.openai.chatgpt.MainActivity" || actName == ".MainActivity") {
                    mainActivityEl = el
                }
            }
            if (!settingsPresent) {
                application.appendChild(
                    manifest.el(
                        "activity",
                        "android:name" to SETTINGS_ACTIVITY_NAME,
                        "android:exported" to "false",
                        "android:label" to "Zaxor ChatGPT",
                        "android:theme" to "@android:style/Theme.Translucent.NoTitleBar",
                    ),
                )
            }
            if (mainActivityEl != null) {
                val hasScheme = (0 until mainActivityEl.getElementsByTagName("data").length).any { idx ->
                    (mainActivityEl.getElementsByTagName("data").item(idx) as? Element)
                        ?.getAttribute("android:scheme") == "zaxor-chatgpt"
                }
                if (!hasScheme) {
                    mainActivityEl.appendChild(
                        manifest.el(
                            "intent-filter",
                            children = listOf(
                                manifest.el("action", "android:name" to "android.intent.action.VIEW"),
                                manifest.el("category", "android:name" to "android.intent.category.DEFAULT"),
                                manifest.el("data", "android:scheme" to "zaxor-chatgpt", "android:host" to "settings"),
                            ),
                        ),
                    )
                }
            }
        }

        // 4. Resolve shape-based R8 symbol table & inject Settings card + click dispatcher.
        val symbols = resolveChatGptSymbols()
        bakeChatGptSymbolTable(symbols)

        val buildSettingsList = findMethodByStrings("misc_section", "data_controls")
        val code = buildSettingsList.implementation!!.instructions.toList()
        val miscIdx = code.indexOfFirst { it.stringConstantOrNull() == "misc_section" }
        val addIdx = (miscIdx + 1 until code.size).first {
            (code[it].opcode == Opcode.INVOKE_INTERFACE || code[it].opcode == Opcode.INVOKE_VIRTUAL) &&
                ((code[it] as ReferenceInstruction).reference as MethodReference).name == "add"
        }
        val sectionsReg = (buildSettingsList.getInstruction(addIdx) as FiveRegisterInstruction).registerC
        val after = if (code.getOrNull(addIdx + 1)?.opcode == Opcode.MOVE_RESULT) addIdx + 2 else addIdx + 1
        buildSettingsList.addInstruction(
            after,
            "invoke-static/range {v$sectionsReg .. v$sectionsReg}, $RUNTIME_CLASS->settingsSection(Ljava/util/List;)V",
        )

        val clickDispatcher = findSettingsClickDispatcher(symbols)
        if (!ensureMinimumLocals(clickDispatcher, 1)) {
            throw PatchException("ChatGPT: settings click dispatcher lacks a spare local register.")
        }
        clickDispatcher.addInstructionsWithLabels(
            0,
            """
                invoke-static/range {p1 .. p1}, $RUNTIME_CLASS->settingsAction(Ljava/lang/Object;)Z
                move-result v0
                if-eqz v0, :zaxor_settings_keep
                return-void
            """.trimIndent(),
            ExternalLabel("zaxor_settings_keep", clickDispatcher.getInstruction(0)),
        )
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
