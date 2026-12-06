/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.system;

import android.view.View;

import app.zaxor.extension.threads.settings.FamilyNames;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.diagnostics.HookStatus;

/** Intercepts View.performHapticFeedback calls across Threads (Compose + Views + RCTextView). */
public final class HapticBlocker {
    private HapticBlocker() {
    }

    public static boolean perform(View view, int feedbackConstant) {
        if (shouldBlock()) return false;
        return view != null && view.performHapticFeedback(feedbackConstant);
    }

    public static boolean perform(View view, int feedbackConstant, int flags) {
        if (shouldBlock()) return false;
        return view != null && view.performHapticFeedback(feedbackConstant, flags);
    }

    private static boolean shouldBlock() {
        try {
            HookStatus.invoked(FamilyNames.DISABLE_HAPTIC_FEEDBACK);
            if (!Utils.settingsReady() || !Settings.DISABLE_HAPTIC_FEEDBACK.get()) return false;
            HookStatus.counted(FamilyNames.DISABLE_HAPTIC_FEEDBACK, "haptic events blocked");
            return true;
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.DISABLE_HAPTIC_FEEDBACK, "performHapticFeedback", t);
            return false;
        }
    }
}
