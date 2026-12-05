// patches/src/main/kotlin/app/zaxor/patches/soundcloud/ui/HideFeedRepostsPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Filter reposts from Feed & GraphQL Following feed
// Portions derived from Allvoid/arsound (GPL-3.0).

package app.zaxor.patches.soundcloud.ui

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.zaxor.patches.soundcloud.settings.soundCloudSettingsMenuPatch
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.CATEGORY_INTERFACE
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.COMPATIBILITY_SOUNDCLOUD
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.REPOSTS_CLASS
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.SC_ROOT
import app.zaxor.patches.soundcloud.shared.SoundCloudFeatureId
import app.zaxor.patches.soundcloud.shared.exactMethod
import app.zaxor.patches.soundcloud.shared.exactMethodOrNull
import app.zaxor.patches.soundcloud.shared.fieldRefOrNull
import app.zaxor.patches.soundcloud.shared.indexOfFirstOrThrow
import app.zaxor.patches.soundcloud.shared.markSoundCloudFeatureApplied
import app.zaxor.patches.soundcloud.shared.methodRefOrNull
import com.android.tools.smali.dexlib2.Opcode

@Suppress("unused")
val hideFeedRepostsPatch = patch(
    name = "Hide reposts in Feed",
    description = "Optional runtime toggle (off by default) that filters reposted tracks and playlists out of Feed and Following so only original artist uploads appear.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SOUNDCLOUD)
    category(CATEGORY_INTERFACE)
    dependsOn(soundCloudSettingsMenuPatch)

    execute {
        markSoundCloudFeatureApplied(SoundCloudFeatureId.HIDE_FEED_REPOSTS)

        val apiCollection = "${SC_ROOT}foundation/api/ApiCollection;"
        val streamExt = "${SC_ROOT}stream/ApiStreamItemExtensions;"

        exactMethod(
            "${SC_ROOT}stream/SoundStreamSyncer;",
            name = "a",
            returnType = "Lio/reactivex/rxjava3/core/Completable;",
            parameters = listOf(apiCollection),
        ).apply {
            indexOfFirstOrThrow(what = "ApiStreamItemExtensions usage") { insn ->
                ((insn.opcode == Opcode.INVOKE_STATIC || insn.opcode == Opcode.INVOKE_STATIC_RANGE) &&
                    insn.methodRefOrNull()?.definingClass == streamExt) ||
                    (insn.opcode == Opcode.SGET_OBJECT && insn.fieldRefOrNull()?.definingClass == streamExt)
            }
            addInstructions(
                0,
                """
                    invoke-static/range { p1 .. p1 }, $REPOSTS_CLASS->hideReposts(Ljava/lang/Object;)Ljava/lang/Object;
                    move-result-object p1
                    check-cast p1, $apiCollection
                """.trimIndent(),
            )
        }

        exactMethodOrNull(
            "${SC_ROOT}features/feed/data/models/following/ApiFollowingFeed;",
            name = "<init>",
            returnType = "V",
            parameters = listOf("Ljava/util/List;", "${SC_ROOT}features/feed/data/models/following/ApiPage;"),
        )?.addInstructions(
            0,
            """
                invoke-static/range { p1 .. p1 }, $REPOSTS_CLASS->hideFollowingReposts(Ljava/util/List;)Ljava/util/List;
                move-result-object p1
            """.trimIndent(),
        )
    }
}
