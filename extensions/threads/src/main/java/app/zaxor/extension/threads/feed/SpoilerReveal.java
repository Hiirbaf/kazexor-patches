/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.feed;

import app.zaxor.extension.threads.settings.FamilyNames;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.diagnostics.HookStatus;

/** Automatically skips spoiler concealment annotations so spoiler text is immediately readable. */
public final class SpoilerReveal {
    private SpoilerReveal() {
    }

    public static boolean shouldAutoReveal() {
        try {
            HookStatus.invoked(FamilyNames.AUTO_REVEAL_SPOILERS);
            if (!Utils.settingsReady() || !Settings.AUTO_REVEAL_SPOILERS.get()) return false;
            HookStatus.counted(FamilyNames.AUTO_REVEAL_SPOILERS, "spoilers auto-revealed");
            return true;
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.AUTO_REVEAL_SPOILERS, "spoiler annotation", t);
            return false;
        }
    }
}
