/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.system;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.os.Build;
import android.view.Display;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

import java.lang.reflect.Method;
import java.util.WeakHashMap;

import app.zaxor.extension.threads.settings.FamilyNames;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.settings.SettingsStatus;
import app.zaxor.extension.threads.shared.Logger;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.diagnostics.HookStatus;

/**
 * Central non-root Activity & Window lifecycle controller for Threads X0R display, orientation,
 * keep-awake, privacy shield, HDR headroom, high refresh rate, and OLED night dimmer features.
 * Invoked automatically from {@code SettingsEntry.OpenWhenResumed}.
 */
public final class ThreadsWindowController {
    private static final String DIMMER_TAG = "zaxor_threads_night_dimmer";
    private static final WeakHashMap<Activity, Boolean> APPLIED_ORIENTATION = new WeakHashMap<>();

    private ThreadsWindowController() {
    }

    public static void onApplicationStart() {
        try {
            if (SettingsStatus.perAppProxy()) ThreadsProxy.applyFromSettings();
        } catch (Throwable t) {
            Logger.printException(() -> "ThreadsWindowController: proxy start failed", t);
        }
    }

    public static void onActivityCreated(Activity activity) {
        if (activity == null) return;
        applyAll(activity);
    }

    public static void onActivityStarted(Activity activity) {
        if (activity == null) return;
        if (SettingsStatus.appLock()) ThreadsAppLock.onActivityStarted(activity);
    }

    public static void onActivityResumed(Activity activity) {
        if (activity == null) return;
        applyAll(activity);
        if (SettingsStatus.appLock()) ThreadsAppLock.onActivityResumed(activity);
    }

    public static void onActivityStopped(Activity activity) {
        if (activity == null) return;
        if (SettingsStatus.appLock()) ThreadsAppLock.onActivityStopped(activity);
    }

    public static void onActivityDestroyed(Activity activity) {
        if (activity == null) return;
        APPLIED_ORIENTATION.remove(activity);
        if (SettingsStatus.appLock()) ThreadsAppLock.onActivityDestroyed(activity);
    }

    /** Re-applies all active window features immediately (called when a user toggles a switch). */
    public static void applyAll(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (!Utils.settingsReady()) return;
        applyPrivacyAndScreenshots(activity);
        applyKeepScreenAwake(activity);
        applyRefreshRate(activity);
        applyHdrDisable(activity);
        applyNightDimmer(activity);
        applyLandscapeOrientation(activity);
    }

    private static void applyPrivacyAndScreenshots(Activity activity) {
        Window window = activity.getWindow();
        if (window == null) return;
        try {
            boolean shield = (SettingsStatus.recentsPrivacyShield() && Settings.RECENTS_PRIVACY_SHIELD.get())
                    || (SettingsStatus.appLock() && Settings.APP_LOCK.get());
            if (SettingsStatus.recentsPrivacyShield()) HookStatus.invoked(FamilyNames.RECENTS_PRIVACY_SHIELD);
            if (shield) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    activity.setRecentsScreenshotEnabled(false);
                }
                if (SettingsStatus.recentsPrivacyShield() && Settings.RECENTS_PRIVACY_SHIELD.get()) {
                    HookStatus.counted(FamilyNames.RECENTS_PRIVACY_SHIELD, "windows shielded");
                }
            } else {
                if (SettingsStatus.recentsPrivacyShield() || WindowSecurityHook.shouldStripSecureFlag()) {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && SettingsStatus.recentsPrivacyShield()) {
                    activity.setRecentsScreenshotEnabled(true);
                }
            }
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.RECENTS_PRIVACY_SHIELD, "window shield", t);
        }
    }

    private static void applyKeepScreenAwake(Activity activity) {
        if (!SettingsStatus.keepScreenAwake()) return;
        Window window = activity.getWindow();
        if (window == null) return;
        try {
            HookStatus.invoked(FamilyNames.KEEP_SCREEN_AWAKE);
            if (Settings.KEEP_SCREEN_AWAKE.get()) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                HookStatus.counted(FamilyNames.KEEP_SCREEN_AWAKE, "windows kept awake");
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.KEEP_SCREEN_AWAKE, "keep awake", t);
        }
    }

    private static void applyRefreshRate(Activity activity) {
        if (!SettingsStatus.highRefreshRate()) return;
        Window window = activity.getWindow();
        if (window == null) return;
        try {
            HookStatus.invoked(FamilyNames.HIGH_REFRESH_RATE);
            WindowManager.LayoutParams lp = window.getAttributes();
            if (!Settings.HIGH_REFRESH_RATE.get()) {
                if (lp.preferredDisplayModeId != 0 || lp.preferredRefreshRate != 0f) {
                    lp.preferredDisplayModeId = 0;
                    lp.preferredRefreshRate = 0f;
                    window.setAttributes(lp);
                }
                return;
            }
            Display display = getDisplaySafe(activity);
            if (display == null) return;
            Display.Mode current = display.getMode();
            Display.Mode[] modes = display.getSupportedModes();
            if (current == null || modes == null || modes.length == 0) return;

            String target = ThreadsX0rSettings.REFRESH_RATE_TARGET.get();
            Display.Mode chosen = pickDisplayMode(current, modes, target);
            if (chosen != null) {
                boolean changed = lp.preferredDisplayModeId != chosen.getModeId()
                        || Math.abs(lp.preferredRefreshRate - chosen.getRefreshRate()) > 0.5f;
                if (changed) {
                    lp.preferredDisplayModeId = chosen.getModeId();
                    lp.preferredRefreshRate = chosen.getRefreshRate();
                    window.setAttributes(lp);
                    HookStatus.counted(FamilyNames.HIGH_REFRESH_RATE, "display mode applied");
                }
            }
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.HIGH_REFRESH_RATE, "refresh rate", t);
        }
    }

    static Display.Mode pickDisplayMode(Display.Mode current, Display.Mode[] modes, String target) {
        int curW = current.getPhysicalWidth();
        int curH = current.getPhysicalHeight();
        boolean wantMax = target == null || target.isEmpty() || "max".equalsIgnoreCase(target);
        float targetHz = 120f;
        if (!wantMax) {
            try {
                targetHz = Float.parseFloat(target.trim());
            } catch (NumberFormatException ignored) {
                wantMax = true;
            }
        }
        Display.Mode best = current;
        float bestScore = wantMax ? current.getRefreshRate() : -Math.abs(current.getRefreshRate() - targetHz);
        for (Display.Mode m : modes) {
            if (m.getPhysicalWidth() != curW || m.getPhysicalHeight() != curH) continue;
            float score = wantMax ? m.getRefreshRate() : -Math.abs(m.getRefreshRate() - targetHz);
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
        }
        return best;
    }

    private static Display getDisplaySafe(Activity activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Display d = activity.getDisplay();
            if (d != null) return d;
        }
        WindowManager wm = activity.getWindowManager();
        //noinspection deprecation
        return wm == null ? null : wm.getDefaultDisplay();
    }

    private static void applyHdrDisable(Activity activity) {
        if (!SettingsStatus.disableHdrBoost()) return;
        Window window = activity.getWindow();
        if (window == null) return;
        try {
            HookStatus.invoked(FamilyNames.DISABLE_HDR_BOOST);
            boolean disable = Settings.DISABLE_HDR_BOOST.get();
            if (disable) {
                window.setColorMode(ActivityInfo.COLOR_MODE_DEFAULT);
                setDesiredHdrHeadroomReflect(window, 1.0f);
                HookStatus.counted(FamilyNames.DISABLE_HDR_BOOST, "HDR clamped to SDR");
            } else {
                setDesiredHdrHeadroomReflect(window, 0.0f);
            }
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.DISABLE_HDR_BOOST, "HDR clamp", t);
        }
    }

    private static void setDesiredHdrHeadroomReflect(Window window, float headroom) {
        if (Build.VERSION.SDK_INT < 34) return;
        try {
            WindowManager.LayoutParams lp = window.getAttributes();
            Method setter = WindowManager.LayoutParams.class.getMethod("setDesiredHdrHeadroom", float.class);
            setter.invoke(lp, headroom);
            window.setAttributes(lp);
        } catch (Throwable ignored) {
            // Optional API 34+ headroom control; COLOR_MODE_DEFAULT already applied above.
        }
    }

    private static void applyNightDimmer(Activity activity) {
        if (!SettingsStatus.oledNightDimmer()) return;
        Window window = activity.getWindow();
        if (window == null) return;
        try {
            HookStatus.invoked(FamilyNames.OLED_NIGHT_DIMMER);
            View decor = window.getDecorView();
            if (!(decor instanceof ViewGroup)) return;
            ViewGroup root = (ViewGroup) decor;
            View existing = root.findViewWithTag(DIMMER_TAG);
            if (!Settings.OLED_NIGHT_DIMMER.get()) {
                if (existing != null) root.removeView(existing);
                return;
            }
            int color = computeNightOverlayColor(
                    parseIntClamped(ThreadsX0rSettings.NIGHT_DIM_LEVEL.get(), 30, 0, 75),
                    parseIntClamped(ThreadsX0rSettings.NIGHT_WARM_LEVEL.get(), 25, 0, 65));
            if (color == 0) {
                if (existing != null) root.removeView(existing);
                return;
            }
            View overlay = existing;
            if (overlay == null) {
                overlay = new View(activity);
                overlay.setTag(DIMMER_TAG);
                overlay.setClickable(false);
                overlay.setFocusable(false);
                overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
                root.addView(overlay, params);
            }
            overlay.setBackgroundColor(color);
            overlay.bringToFront();
            HookStatus.counted(FamilyNames.OLED_NIGHT_DIMMER, "night overlay active");
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.OLED_NIGHT_DIMMER, "night dimmer", t);
        }
    }

    public static int computeNightOverlayColor(int dimPercent, int warmPercent) {
        int dim = Math.max(0, Math.min(75, dimPercent));
        int warm = Math.max(0, Math.min(65, warmPercent));
        if (dim == 0 && warm == 0) return 0;
        // Blend black dimming + amber warmth (255, 130, 20) into a single translucent scrim.
        float dimA = dim / 100f;
        float warmA = (warm / 100f) * 0.45f;
        float totalA = Math.min(0.82f, dimA + warmA * (1f - dimA));
        if (totalA <= 0.005f) return 0;
        int alpha = Math.round(totalA * 255f);
        float warmShare = warmA / Math.max(0.001f, dimA + warmA);
        int r = Math.round(255f * warmShare);
        int g = Math.round(132f * warmShare);
        int b = Math.round(22f * warmShare);
        return ((alpha & 0xFF) << 24) | ((r & 0xFF) << 16) | ((g & 0xFF) << 8) | (b & 0xFF);
    }

    private static void applyLandscapeOrientation(Activity activity) {
        if (!SettingsStatus.allowLandscapeSplitScreen()) return;
        try {
            HookStatus.invoked(FamilyNames.ALLOW_LANDSCAPE_SPLIT_SCREEN);
            if (Settings.ALLOW_LANDSCAPE_SPLIT_SCREEN.get()) {
                if (activity.getRequestedOrientation() != ActivityInfo.SCREEN_ORIENTATION_FULL_USER) {
                    activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_USER);
                    APPLIED_ORIENTATION.put(activity, Boolean.TRUE);
                    HookStatus.counted(FamilyNames.ALLOW_LANDSCAPE_SPLIT_SCREEN, "rotation unlocked");
                }
            } else if (Boolean.TRUE.equals(APPLIED_ORIENTATION.remove(activity))) {
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            }
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.ALLOW_LANDSCAPE_SPLIT_SCREEN, "orientation", t);
        }
    }

    static int parseIntClamped(String raw, int fallback, int min, int max) {
        if (raw == null || raw.isEmpty()) return fallback;
        try {
            int v = Integer.parseInt(raw.trim());
            return Math.max(min, Math.min(max, v));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
