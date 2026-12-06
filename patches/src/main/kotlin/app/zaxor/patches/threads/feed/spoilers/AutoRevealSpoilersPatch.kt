/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.patches.threads.feed.spoilers

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsWithLabels
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.string
import app.morphe.patcher.util.smali.ExternalLabel
import app.zaxor.patches.threads.compat.AppCompatibilities
import app.zaxor.patches.threads.misc.extension.EXTENSION_PACKAGE
import app.zaxor.patches.threads.misc.extension.enableStatus
import app.zaxor.patches.threads.misc.extension.requireLocals
import app.zaxor.patches.threads.misc.extension.requireStatusMethod
import app.zaxor.patches.threads.misc.extension.threadsExtensionPatch
import app.zaxor.patches.threads.misc.settings.settingsPatch

private const val PATCH = "Auto-reveal spoiler text"
private const val SPOILER_HOOK = "$EXTENSION_PACKAGE/feed/SpoilerReveal;"

internal object AddSpoilerAnnotationFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(string("SpanUtil::addSpoilerAnnotation")),
)

@Suppress("unused")
val autoRevealSpoilersPatch = bytecodePatch(
    name = PATCH,
    description = "Automatically reveals hidden spoiler text in posts and replies without requiring a tap. Starts off. Turn it on in Threads X0R settings > Posts.",
    default = true,
) {
    category("Posts")
    dependsOn(settingsPatch)
    dependsOn(threadsExtensionPatch)
    compatibleWith(*AppCompatibilities.threads())

    execute {
        requireStatusMethod("autoRevealSpoilers")

        val method = AddSpoilerAnnotationFingerprint.method
        method.requireLocals(PATCH, 1)
        method.addInstructionsWithLabels(
            0,
            """
                invoke-static { }, $SPOILER_HOOK->shouldAutoReveal()Z
                move-result v0
                if-eqz v0, :keep_spoiler
                return-void
            """,
            ExternalLabel("keep_spoiler", method.getInstruction(0)),
        )

        enableStatus("autoRevealSpoilers")
    }
}
