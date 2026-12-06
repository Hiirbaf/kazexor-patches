/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.profile;

import app.zaxor.extension.threads.settings.FamilyNames;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.diagnostics.HookStatus;

/** UI-only gate for hiding verified checkmark badges without altering User.isVerified(). */
public final class VerifiedBadges {
    private VerifiedBadges() {
    }

    public static boolean show(boolean isVerified) {
        if (!isVerified) return false;
        try {
            HookStatus.invoked(FamilyNames.HIDE_VERIFIED_BADGES);
            if (!Utils.settingsReady() || !Settings.HIDE_VERIFIED_BADGES.get()) return true;
            HookStatus.counted(FamilyNames.HIDE_VERIFIED_BADGES, "verified badges hidden");
            return false;
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.HIDE_VERIFIED_BADGES, "verified badge", t);
            return true;
        }
    }
}
