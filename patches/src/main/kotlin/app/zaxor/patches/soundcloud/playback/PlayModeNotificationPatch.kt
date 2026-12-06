// patches/src/main/kotlin/app/zaxor/patches/soundcloud/playback/PlayModeNotificationPatch.kt
// Kotlin / Morphe Patcher 2.7 (JVM 11, Android API 26) / Notification rate-limit pacing & 5-mode Play Mode controller
// Portions derived from Allvoid/arsound PlayModePatch (GPL-3.0).

package app.zaxor.patches.soundcloud.playback

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.patch.patch
import app.zaxor.patches.soundcloud.settings.soundCloudSettingsMenuPatch
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.CATEGORY_PLAYBACK
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.COMPATIBILITY_SOUNDCLOUD
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.PLAY_MODE_CLASS
import app.zaxor.patches.soundcloud.shared.SoundCloudConstants.SC_ROOT
import app.zaxor.patches.soundcloud.shared.SoundCloudFeatureId
import app.zaxor.patches.soundcloud.shared.ensurePlayQueueManagerCaptured
import app.zaxor.patches.soundcloud.shared.exactMethodOrNull
import app.zaxor.patches.soundcloud.shared.localRegisterCount
import app.zaxor.patches.soundcloud.shared.markSoundCloudFeatureApplied

@Suppress("unused")
val playModeNotificationPatch = patch(
    name = "Notification pacing & Play Mode control",
    description = "Paces media notification updates under Android's 5/sec drop limit when skipping rapidly and adds 5-mode Repeat/Shuffle cycling in SoundCloud X0R.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SOUNDCLOUD)
    category(CATEGORY_PLAYBACK)
    dependsOn(soundCloudSettingsMenuPatch)

    execute {
        markSoundCloudFeatureApplied(SoundCloudFeatureId.PLAY_MODE_NOTIFICATION)
        ensurePlayQueueManagerCaptured()

        val notifManager = "${SC_ROOT}playback/players/MediaNotificationManager;"

        // MediaNotificationManager.d() rebuilds & posts the notification; pace under Android's 5/sec cap.
        exactMethodOrNull(
            notifManager,
            name = "d",
            returnType = "V",
            parameters = emptyList(),
        )?.let { method ->
            if (method.localRegisterCount() >= 1) {
                method.addInstructionsWithLabels(
                    0,
                    """
                        invoke-static/range { p0 .. p0 }, $PLAY_MODE_CLASS->shouldDeferNotification(Ljava/lang/Object;)Z
                        move-result v0
                        if-eqz v0, :zaxor_sc_post_notif_now
                        return-void
                        :zaxor_sc_post_notif_now
                        nop
                    """.trimIndent(),
                )
            }
        }

        // MediaNotificationManager.b() starts foreground notification; c() stops it.
        exactMethodOrNull(
            notifManager,
            name = "b",
            returnType = "V",
            parameters = emptyList(),
        )?.addInstruction(0, "invoke-static {}, $PLAY_MODE_CLASS->onNotificationStart()V")

        exactMethodOrNull(
            notifManager,
            name = "c",
            returnType = "V",
            parameters = emptyList(),
        )?.addInstruction(0, "invoke-static {}, $PLAY_MODE_CLASS->onNotificationStop()V")
    }
}
