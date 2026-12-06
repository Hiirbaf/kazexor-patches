// patches/src/main/kotlin/app/zaxor/patches/netflix/playback/KeepScreenAwakePatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Keep screen awake + Sleep Timer lifecycle

package app.zaxor.patches.netflix.playback

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.mutableClassDefBy
import app.zaxor.patches.netflix.settings.netflixSettingsMenuPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_PLAYBACK
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.RUNTIME_CLASS
import app.zaxor.patches.netflix.shared.NetflixFeatureId
import app.zaxor.patches.netflix.shared.indexAfterSuperCall
import app.zaxor.patches.netflix.shared.markNetflixFeatureApplied
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable

internal object PlayerActivityFingerprint : Fingerprint(
    definingClass = "Lcom/netflix/mediaclient/ui/player/PlayerActivity;",
    name = "onCreate",
)

@Suppress("unused")
val keepScreenAwakePatch = bytecodePatch(
    name = "Keep screen awake & Sleep timer",
    description = "Applies FLAG_KEEP_SCREEN_ON during playback and connects the in-app Sleep Timer to PlayerActivity. [Toggle in Settings: Live]",
    default = false,
) {
    category(CATEGORY_PLAYBACK)
    compatibleWith(COMPATIBILITY_NETFLIX)
    dependsOn(netflixSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markNetflixFeatureApplied(NetflixFeatureId.KEEP_SCREEN_AWAKE)

        val playerOnCreate = PlayerActivityFingerprint.methodOrNull
            ?: throw PatchException("Netflix PlayerActivity not found")
        val playerCls = mutableClassDefBy(playerOnCreate.definingClass)
        val superType = playerCls.superclass ?: "Landroid/app/Activity;"

        val onResume = playerCls.methods.firstOrNull {
            it.name == "onResume" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
        }
        if (onResume != null) {
            onResume.addInstruction(
                onResume.indexAfterSuperCall("onResume"),
                "invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->onPlayerResume(Landroid/app/Activity;)V",
            )
        } else {
            val synthesized = ImmutableMethod(
                playerCls.type,
                "onResume",
                emptyList(),
                "V",
                AccessFlags.PUBLIC.value,
                null,
                null,
                MutableMethodImplementation(2),
            ).toMutable()
            synthesized.addInstruction(0, "return-void")
            synthesized.addInstruction(0, "invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->onPlayerResume(Landroid/app/Activity;)V")
            synthesized.addInstruction(0, "invoke-super {p0}, $superType->onResume()V")
            playerCls.methods.add(synthesized)
        }

        val onDestroy = playerCls.methods.firstOrNull {
            it.name == "onDestroy" && it.parameterTypes.isEmpty() && it.returnType == "V" && it.implementation != null
        }
        if (onDestroy != null) {
            onDestroy.addInstruction(
                onDestroy.indexAfterSuperCall("onDestroy"),
                "invoke-static/range {p0 .. p0}, $RUNTIME_CLASS->onPlayerDestroy(Landroid/app/Activity;)V",
            )
        }
    }
}
