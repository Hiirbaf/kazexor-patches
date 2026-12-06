// patches/src/main/kotlin/app/zaxor/patches/netflix/ads/HideGamesRowsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Filter Games rows from Home feed

package app.zaxor.patches.netflix.ads

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.zaxor.patches.netflix.settings.netflixSettingsMenuPatch
import app.zaxor.patches.netflix.shared.NetflixConstants.CATEGORY_ADS
import app.zaxor.patches.netflix.shared.NetflixConstants.COMPATIBILITY_NETFLIX
import app.zaxor.patches.netflix.shared.NetflixConstants.EXTENSION_FILE
import app.zaxor.patches.netflix.shared.NetflixConstants.RUNTIME_CLASS
import app.zaxor.patches.netflix.shared.NetflixFeatureId
import app.zaxor.patches.netflix.shared.markNetflixFeatureApplied
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val GRAPHQL_LOMO_ON_DEPP =
    "Lcom/netflix/mediaclient/ui/home/impl/repository/graphql/transformers/depp/GraphQLLomoOnDepp;"

@Suppress("unused")
val hideGamesRowsPatch = bytecodePatch(
    name = "Hide games rows",
    description = "Removes Netflix Games carousels and billboards from the Home feed. [Toggle in Settings: Live (pull-to-refresh)]",
    default = false,
) {
    category(CATEGORY_ADS)
    compatibleWith(COMPATIBILITY_NETFLIX)
    dependsOn(netflixSettingsMenuPatch)
    extendWith(EXTENSION_FILE)

    execute {
        markNetflixFeatureApplied(NetflixFeatureId.HIDE_GAMES_ROWS)

        var patchedCount = 0
        classDefForEach { classDef ->
            for (method in classDef.methods) {
                if (method.returnType != "Ljava/util/List;") continue
                val impl = method.implementation ?: continue
                val createsLomoOnDepp = impl.instructions.any { ins ->
                    if (ins.opcode != Opcode.INVOKE_DIRECT && ins.opcode != Opcode.INVOKE_DIRECT_RANGE) return@any false
                    val ref = (ins as? ReferenceInstruction)?.reference as? MethodReference ?: return@any false
                    ref.definingClass == GRAPHQL_LOMO_ON_DEPP && ref.name == "<init>"
                }
                if (!createsLomoOnDepp) continue

                val mutableMethod = mutableClassDefBy(classDef).methods.first {
                    it.name == method.name && it.parameterTypes == method.parameterTypes && it.returnType == method.returnType
                }
                val insns = mutableMethod.implementation!!.instructions.toList()
                for (i in insns.indices.reversed()) {
                    val ins = insns[i]
                    if (ins.opcode != Opcode.RETURN_OBJECT) continue
                    val reg = (ins as OneRegisterInstruction).registerA
                    mutableMethod.addInstructions(
                        i,
                        """
                            invoke-static/range {v$reg .. v$reg}, $RUNTIME_CLASS->filterHomeRows(Ljava/util/List;)Ljava/util/List;
                            move-result-object v$reg
                        """.trimIndent(),
                    )
                    patchedCount++
                }
            }
        }

        if (patchedCount == 0) {
            throw PatchException("Netflix home LoMo transformer methods not found")
        }
    }
}
