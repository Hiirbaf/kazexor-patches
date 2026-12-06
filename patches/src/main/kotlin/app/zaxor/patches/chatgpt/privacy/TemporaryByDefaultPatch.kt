// patches/src/main/kotlin/app/zaxor/patches/chatgpt/privacy/TemporaryByDefaultPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Start every new chat in Temporary mode by default
// Portions derived from lokesh-sparrow/loki-patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.patches.chatgpt.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.zaxor.patches.chatgpt.settings.chatGptSettingsMenuPatch
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.CATEGORY_PRIVACY
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.COMPATIBILITY_CHATGPT
import app.zaxor.patches.chatgpt.shared.ChatGptConstants.RUNTIME_CLASS
import app.zaxor.patches.chatgpt.shared.ChatGptFeatureId
import app.zaxor.patches.chatgpt.shared.isObfuscatedType
import app.zaxor.patches.chatgpt.shared.isStaticMethod
import app.zaxor.patches.chatgpt.shared.markChatGptFeatureApplied
import com.android.tools.smali.dexlib2.iface.Method

@Suppress("unused")
val temporaryByDefaultPatch = patch(
    name = "Temporary chats by default",
    description = "Starts every new ChatGPT conversation in Temporary Chat mode so chats are not saved to history or used for model training. [Toggle in Settings: Live, default OFF]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_CHATGPT)
    category(CATEGORY_PRIVACY)
    dependsOn(chatGptSettingsMenuPatch)

    execute {
        markChatGptFeatureApplied(ChatGptFeatureId.TEMPORARY_BY_DEFAULT)

        // New-conversation builder shape: 40 parameters, param[9] is isTemporaryChat (Z), param[38] is bitmask (I).
        val builders = mutableListOf<Pair<String, Method>>()
        classDefForEach { def ->
            if (!isObfuscatedType(def.type)) return@classDefForEach
            def.methods.forEach { m ->
                if (m.parameterTypes.size == 40 &&
                    m.parameterTypes[9].toString() == "Z" &&
                    m.parameterTypes[38].toString() == "I" &&
                    isObfuscatedType(m.returnType)
                ) {
                    builders += def.type to m
                }
            }
        }
        val (owner, method) = builders.singleOrNull()
            ?: throw PatchException("ChatGPT: new-conversation builder not uniquely found (${builders.size}).")
        val target = mutableClassDefBy(owner).methods.first {
            it.name == method.name && it.parameterTypes == method.parameterTypes && it.returnType == method.returnType
        }
        fun paramSlot(paramIndex: Int): Int {
            var slot = if (isStaticMethod(target.accessFlags)) 0 else 1
            for (i in 0 until paramIndex) {
                val t = target.parameterTypes[i].toString()
                slot += if (t == "J" || t == "D") 2 else 1
            }
            return slot
        }
        val tempSlot = paramSlot(9)
        val maskSlot = paramSlot(38)
        target.addInstructions(
            0,
            """
                invoke-static/range {p$tempSlot .. p$tempSlot}, $RUNTIME_CLASS->temporaryChat(Z)Z
                move-result p$tempSlot
                invoke-static/range {p$maskSlot .. p$maskSlot}, $RUNTIME_CLASS->temporaryMask(I)I
                move-result p$maskSlot
            """.trimIndent(),
        )
    }
}
