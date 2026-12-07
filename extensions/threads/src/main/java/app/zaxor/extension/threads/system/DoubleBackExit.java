/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.system;

import android.app.Activity;
import android.os.SystemClock;
import android.widget.Toast;

import java.lang.reflect.Method;

import app.zaxor.extension.threads.settings.FamilyNames;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.settings.SettingsStatus;
import app.zaxor.extension.threads.shared.L10n;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.diagnostics.HookStatus;

/**
 * Guards against accidental exit on the root BarcelonaActivity by requiring a double back press
 * ONLY when no nested Fragment or AndroidX/Compose OnBackPressedDispatcher callback will handle
 * in-app back navigation.
 */
public final class DoubleBackExit {
    private static final String MAIN_ACTIVITY = "com.instagram.barcelona.mainactivity.BarcelonaActivity";
    private static final long WINDOW_MS = 2000L;
    private static volatile long lastPressMs;

    private DoubleBackExit() {
    }

    /** Returns true if this back press should be consumed instead of exiting. */
    public static boolean consumeBackPress(Activity activity) {
        if (activity == null) return false;
        try {
            if (!SettingsStatus.doubleBackToExit()) return false;
            if (!MAIN_ACTIVITY.equals(activity.getClass().getName())) return false;
            HookStatus.invoked(FamilyNames.DOUBLE_BACK_TO_EXIT);
            if (!Utils.settingsReady() || !Settings.DOUBLE_BACK_TO_EXIT.get()) return false;
            if (!activity.isTaskRoot()) return false;
            if (hasInAppBackNavigation(activity)) {
                lastPressMs = 0L;
                return false;
            }
            long now = SystemClock.elapsedRealtime();
            if (now - lastPressMs <= WINDOW_MS) {
                lastPressMs = 0L;
                return false;
            }
            lastPressMs = now;
            HookStatus.counted(FamilyNames.DOUBLE_BACK_TO_EXIT, "accidental exits prevented");
            Toast.makeText(activity, L10n.t(activity, "Press back again to exit Threads"), Toast.LENGTH_SHORT).show();
            return true;
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.DOUBLE_BACK_TO_EXIT, "onBackPressed", t);
            return false;
        }
    }

    /**
     * Checks framework FragmentManager, AndroidX SupportFragmentManager, and AndroidX
     * ComponentActivity OnBackPressedDispatcher (Compose BackHandler) via reflection so nested
     * screens (post permalinks, profiles, DMs, search) navigate back on a single press.
     */
    @SuppressWarnings("deprecation")
    static boolean hasInAppBackNavigation(Activity activity) {
        try {
            android.app.FragmentManager fm = activity.getFragmentManager();
            if (fm != null && fm.getBackStackEntryCount() > 0) return true;
        } catch (Throwable ignored) {
        }
        try {
            Method getSupportFm = activity.getClass().getMethod("getSupportFragmentManager");
            Object sfm = getSupportFm.invoke(activity);
            if (sfm != null) {
                Method getCount = sfm.getClass().getMethod("getBackStackEntryCount");
                Object count = getCount.invoke(sfm);
                if (count instanceof Integer && (Integer) count > 0) return true;
            }
        } catch (Throwable ignored) {
        }
        try {
            Method getDispatcher = activity.getClass().getMethod("getOnBackPressedDispatcher");
            Object dispatcher = getDispatcher.invoke(activity);
            if (dispatcher != null) {
                Method hasEnabled = dispatcher.getClass().getMethod("hasEnabledCallbacks");
                Object enabled = hasEnabled.invoke(dispatcher);
                if (Boolean.TRUE.equals(enabled)) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }
}
