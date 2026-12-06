// patches/src/main/kotlin/app/zaxor/patches/messenger/privacy/ShowRemoveContactPatch.kt
// Kotlin / Morphe Patcher 2.7 / Restore Remove Contact action on contact long-press menus

package app.zaxor.patches.messenger.privacy

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.classDefForEach
import app.morphe.patcher.patch.mutableClassDefBy
import app.zaxor.patches.messenger.settings.messengerSettingsMenuPatch
import app.zaxor.patches.messenger.shared.MessengerConstants.CATEGORY_PRIVACY
import app.zaxor.patches.messenger.shared.MessengerConstants.COMPATIBILITY_MESSENGER
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_FILE
import app.zaxor.patches.messenger.shared.MessengerConstants.EXTENSION_PREFIX
import app.zaxor.patches.messenger.shared.MessengerConstants.PRIVACY_CONTACTS_CLASS
import app.zaxor.patches.messenger.shared.MessengerFeatureId
import app.zaxor.patches.messenger.shared.hookId
import app.zaxor.patches.messenger.shared.markMessengerFeatureApplied
import app.zaxor.patches.messenger.shared.stringConstants
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

@Suppress("unused")
val showRemoveContactPatch = bytecodePatch(
    name = "Show Remove contact",
    description = "Restores Messenger's Remove Contact action for non-friend entries in People/Contacts menus using Messenger's intact DeleteContactParams backend. [Toggle in Settings: Live]",
    default = true,
) {
    compatibleWith(COMPATIBILITY_MESSENGER)
    category(CATEGORY_PRIVACY)
    dependsOn(messengerSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markMessengerFeatureApplied(MessengerFeatureId.SHOW_REMOVE_CONTACT)
        val menuTargets = LinkedHashSet<Pair<String, String>>()
        var hasDeletePipeline = false

        classDefForEach { cls ->
            if (cls.type.startsWith(EXTENSION_PREFIX)) return@classDefForEach
            for (m in cls.methods) {
                if (m.implementation == null) continue
                val strs = m.stringConstants()
                if (!hasDeletePipeline && "Unable to fetch contact for deletion." in strs) {
                    hasDeletePipeline = true
                }
                if (!AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.parameterTypes.isEmpty() &&
                    m.returnType == "Ljava/util/ArrayList;" &&
                    "getContactMenuItem" in strs &&
                    ("HideContactMenuItemImplementation" in strs ||
                        "BlockContactMenuItemImplementation" in strs ||
                        strs.any { it.contains("ContactMenuItemImplementation") })
                ) {
                    menuTargets.add(cls.type to m.hookId())
                }
            }
        }

        if (menuTargets.isEmpty() || !hasDeletePipeline) {
            throw PatchException(
                "Messenger showRemoveContact: Anchor check failed (contactMenus=${menuTargets.size}, deletePipeline=$hasDeletePipeline)",
            )
        }

        for ((clsType, methodId) in menuTargets) {
            val m = mutableClassDefBy(clsType).methods.first { it.hookId() == methodId }
            val code = m.implementation!!.instructions.toList()
            for (retIdx in code.indices.filter { code[it].opcode == Opcode.RETURN_OBJECT }.sortedDescending()) {
                val retReg = (code[retIdx] as OneRegisterInstruction).registerA
                m.addInstruction(
                    retIdx,
                    "invoke-static/range {v$retReg .. v$retReg}, $PRIVACY_CONTACTS_CLASS->onContactMenuRowsBuilt(Ljava/util/ArrayList;)V",
                )
            }
        }
    }
}
