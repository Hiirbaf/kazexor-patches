// patches/src/main/kotlin/app/zaxor/patches/chatgpt/system/ClonePackagePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Install patched ChatGPT alongside stock Play Store app
// Portions derived from lokesh-sparrow/loki-patches & KazeXor Zalo ClonePackagePatch (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.system

import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringOption
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_APPEARANCE
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.EXTENSION_PREFIX
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.PACKAGE_NAME
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import app.zaxor.patches.chatgpt.shared.recordOriginalIdentity
import app.zaxor.patches.chatgpt.shared.stringConstantOrNull
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c
import com.android.tools.smali.dexlib2.iface.ClassDef
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import org.w3c.dom.Element

private val CLASS_ATTRIBUTES = listOf(
    "android:name",
    "android:targetActivity",
    "android:parentActivityName",
    "android:backupAgent",
    "android:appComponentFactory",
    "android:zygotePreloadName",
)

private val clonePackageOption = stringOption(
    key = "packageName",
    default = "$PACKAGE_NAME.zaxor",
    title = "Clone package name",
    description = "Unique Android package ID so patched ChatGPT installs alongside the official Play Store app.",
    required = true,
) { value ->
    value != null && value != PACKAGE_NAME && value.length <= 200 &&
        Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+$").matches(value)
}

private val cloneAppNameOption = stringOption(
    key = "appName",
    default = "ChatGPT X0R",
    title = "Clone launcher app name",
    description = "Display name shown under the cloned ChatGPT icon on your home screen.",
    required = true,
) { value -> !value.isNullOrBlank() && value.trim().length <= 40 && value.none(Char::isISOControl) }

@Suppress("unused")
val cloneChatGptPackagePatch = patch(
    name = "Clone package",
    description = "Changes ChatGPT's package ID, provider authorities, custom permissions, and launcher label so you can install patched ChatGPT side-by-side with the stock app. [Patch-time opt-in]",
    default = false,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_APPEARANCE)
    dependsOn(chatGptSettingsMenuPatch)
    clonePackageOption()
    cloneAppNameOption()

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.CLONE_PACKAGE)
        recordOriginalIdentity()

        val clonePkg = clonePackageOption.value?.trim()
            ?: throw PatchException("Clone package name is required.")
        val cloneLabel = cloneAppNameOption.value?.trim()
            ?: throw PatchException("Clone app name is required.")

        val renamedMap = linkedMapOf<String, String>()

        fun renameValue(value: String): String =
            if (value == PACKAGE_NAME || value.startsWith("$PACKAGE_NAME.")) {
                clonePkg + value.removePrefix(PACKAGE_NAME)
            } else {
                value
            }

        document("AndroidManifest.xml").use { doc ->
            val root = doc.documentElement
            val currentPkg = root.getAttribute("package")
            if (currentPkg != PACKAGE_NAME) {
                throw PatchException("Clone package expects stock package $PACKAGE_NAME (got $currentPkg).")
            }
            val nodes = doc.getElementsByTagName("*")
            val elements = (0 until nodes.length).map { nodes.item(it) as Element }

            for (el in elements) {
                for (attr in CLASS_ATTRIBUTES) {
                    val v = el.getAttribute(attr)
                    if (v.startsWith(".")) {
                        el.setAttribute(attr, PACKAGE_NAME + v)
                    }
                }
            }

            for (el in elements) {
                when (el.tagName) {
                    "provider" -> {
                        val authorities = el.getAttribute("android:authorities")
                        if (authorities.isNotEmpty()) {
                            el.setAttribute(
                                "android:authorities",
                                authorities.split(';').joinToString(";") { auth ->
                                    val replaced = if (auth == PACKAGE_NAME || auth.startsWith("$PACKAGE_NAME.")) {
                                        clonePkg + auth.removePrefix(PACKAGE_NAME)
                                    } else {
                                        "$clonePkg.$auth"
                                    }
                                    if (auth != PACKAGE_NAME) {
                                        renamedMap[auth] = replaced
                                    }
                                    renamedMap["content://$auth"] = "content://$replaced"
                                    replaced
                                },
                            )
                        }
                    }
                    "permission", "uses-permission", "uses-permission-sdk-23" -> {
                        val name = el.getAttribute("android:name")
                        val replaced = renameValue(name)
                        if (replaced != name) {
                            el.setAttribute("android:name", replaced)
                            renamedMap[name] = replaced
                        }
                    }
                }
                val permGuard = el.getAttribute("android:permission")
                if (permGuard.isNotEmpty()) {
                    val replaced = renameValue(permGuard)
                    if (replaced != permGuard) el.setAttribute("android:permission", replaced)
                }
                val affinity = el.getAttribute("android:taskAffinity")
                if (affinity.isNotEmpty()) {
                    val replaced = renameValue(affinity)
                    if (replaced != affinity) el.setAttribute("android:taskAffinity", replaced)
                }
                if (el.tagName == "application") {
                    val existingLabel = el.getAttribute("android:label")
                    if (existingLabel.isEmpty() || existingLabel.startsWith("@string/") || existingLabel == "ChatGPT") {
                        el.setAttribute("android:label", cloneLabel)
                    }
                }
            }
            root.setAttribute("package", clonePkg)
        }

        // Rewrite matching authority & custom-permission string constants in DEX.
        if (renamedMap.isNotEmpty()) {
            val owners = mutableListOf<ClassDef>()
            classDefForEach { def ->
                if (def.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
                val hits = def.methods.any { m ->
                    m.implementation?.instructions?.any { ins ->
                        ins.stringConstantOrNull() in renamedMap
                    } == true
                }
                if (hits) owners += def
            }
            for (def in owners) {
                mutableClassDefBy(def).methods.forEach { method ->
                    val code = method.implementation?.instructions?.toList() ?: return@forEach
                    code.indices.reversed().forEach { idx ->
                        val ins = code[idx]
                        val old = ins.stringConstantOrNull() ?: return@forEach
                        val replacement = renamedMap[old] ?: return@forEach
                        val reg = (ins as OneRegisterInstruction).registerA
                        method.replaceInstruction(
                            idx,
                            BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, reg, ImmutableStringReference(replacement)),
                        )
                    }
                }
            }
        }
    }
}
