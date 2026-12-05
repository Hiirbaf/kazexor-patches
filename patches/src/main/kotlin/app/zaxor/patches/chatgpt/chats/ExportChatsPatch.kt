// patches/src/main/kotlin/app/zaxor/patches/chatgpt/chats/ExportChatsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Multi-format chat exporter (MD/HTML/JSON/TXT) & bulk backup
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0), upgraded with dynamic string-ID resolution & 4 formats. Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.chats

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourceIds
import app.morphe.patcher.patch.stringOption
import app.morphe.patcher.resource.ResourceType
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_CHATS
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXPORTER_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.applyChatGptDefault
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.WideLiteralInstruction
import org.w3c.dom.Element

/** Verified 1.2026.328 fallback resource IDs when strings.xml lookup is unavailable. */
private const val FALLBACK_FIND_IN_CHAT = 0x7f130bbfL
private const val FALLBACK_UPLOADED_FILES = 0x7f130c2dL

private val defaultExportFormatOption = stringOption(
    key = "defaultExportFormat",
    default = "ask",
    values = mapOf(
        "Ask every time" to "ask",
        "Markdown (.md)" to "md",
        "Styled HTML (.html)" to "html",
        "Structured JSON (.json)" to "json",
        "Plain Text (.txt)" to "txt",
    ),
    title = "Default export format",
    description = "Format used when tapping 'Export chat' in a conversation's ⋮ menu (changeable live in Settings).",
    required = true,
) { it in setOf("ask", "md", "html", "json", "txt") }

private val shareAfterExportOption = booleanOption(
    key = "shareAfterExport",
    default = true,
    title = "Open Share sheet after export",
    description = "Automatically opens Android's Share sheet after saving the exported chat to Downloads/ChatGPT.",
)

@Suppress("unused")
val exportChatsPatch = patch(
    name = "Export chats (MD / HTML / JSON / TXT & Bulk)",
    description = "Adds 'Export chat' to every conversation's ⋮ menu supporting Markdown, print-ready HTML, JSON, and Plain Text, plus offline Local Chat Search and Bulk Backup in Zaxor ChatGPT Settings. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_CHATS)
    dependsOn(chatGptSettingsMenuPatch)
    defaultExportFormatOption()
    shareAfterExportOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.EXPORT_CHATS)
        applyChatGptDefault("cg_export_format", defaultExportFormatOption.value ?: "ask")
        applyChatGptDefault("cg_export_share_after", (shareAfterExportOption.value ?: true).toString())

        val findInChatNames = mutableSetOf<String>()
        val uploadedFilesNames = mutableSetOf<String>()

        document("res/values/strings.xml").use { doc ->
            val root = doc.documentElement
            var hasExportLabel = false
            for (i in 0 until root.childNodes.length) {
                val node = root.childNodes.item(i) as? Element ?: continue
                if (node.tagName != "string") continue
                val name = node.getAttribute("name")
                val text = node.textContent?.trim().orEmpty()
                if (name == "zaxor_export_chat") hasExportLabel = true
                if (text.equals("Find in chat", ignoreCase = true)) {
                    findInChatNames += name
                }
                if (text.equals("Uploaded files", ignoreCase = true)) {
                    uploadedFilesNames += name
                }
            }
            if (!hasExportLabel) {
                root.appendChild(doc.createElement("string").apply {
                    setAttribute("name", "zaxor_export_chat")
                    textContent = "Export chat"
                })
            }
        }

        val findInChatIds = findInChatNames
            .mapNotNull { resourceIds.getOrNull(ResourceType.STRING, it) }
            .toMutableSet()
            .apply { if (isEmpty()) add(FALLBACK_FIND_IN_CHAT) }
        val uploadedFilesIds = uploadedFilesNames
            .mapNotNull { resourceIds.getOrNull(ResourceType.STRING, it) }
            .toMutableSet()
            .apply { if (isEmpty()) add(FALLBACK_UPLOADED_FILES) }

        val builders = mutableListOf<Pair<ClassDef, Method>>()
        classDefForEach { def ->
            def.methods.forEach { method ->
                if (method.name != "invoke" || method.parameterTypes.size != 1) return@forEach
                val literals = method.implementation?.instructions
                    ?.mapNotNull { (it as? WideLiteralInstruction)?.wideLiteral }
                    ?.toSet() ?: return@forEach
                if (findInChatIds.any { it in literals } && uploadedFilesIds.any { it in literals }) {
                    builders += def to method
                }
            }
        }
        if (builders.size != 1) {
            throw PatchException(
                "ChatGPT: conversation ⋮ menu builder not uniquely found (${builders.size}; " +
                    "findInChat=${findInChatIds.map { "0x${it.toString(16)}" }}, " +
                    "uploadedFiles=${uploadedFilesIds.map { "0x${it.toString(16)}" }}).",
            )
        }
        val (builderDef, builderMethod) = builders.single()
        mutableClassDefBy(builderDef).methods
            .first {
                it.name == builderMethod.name &&
                    it.parameterTypes == builderMethod.parameterTypes &&
                    it.returnType == builderMethod.returnType
            }
            .addInstructions(
                0,
                "invoke-static/range {p0 .. p1}, $EXPORTER_CLASS->injectMenuItem(Ljava/lang/Object;Ljava/lang/Object;)V",
            )
    }
}
