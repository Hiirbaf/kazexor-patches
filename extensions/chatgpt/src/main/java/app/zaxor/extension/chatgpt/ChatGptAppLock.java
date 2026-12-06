// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptAppLock.java
// Java / Android API 26+ / Standard non-root Biometric / Device Credential App Lock controller

package app.zaxor.extension.chatgpt;

import android.app.Activity;
import android.app.Application;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;

import java.lang.ref.WeakReference;

/**
 * Pure non-root App Lock state machine backed by Android's standard {@link KeyguardManager}
 * device credentials (Fingerprint, Face, PIN, Pattern, or Password). Requires zero root or
 * privileged permissions.
 */
@SuppressWarnings("unused")
public final class ChatGptAppLock {

    private static volatile boolean installed;
    private static volatile boolean unlocked;
    private static volatile WeakReference<ChatGptLockActivity> activeLockRef = new WeakReference<>(null);
    private static volatile long backgroundAtElapsedMs;
    private static int startedActivities;

    private ChatGptAppLock() {
    }

    public static void install(Context context) {
        if (installed || context == null) {
            return;
        }
        Context app = context.getApplicationContext();
        if (!(app instanceof Application)) {
            return;
        }
        installed = true;
        ((Application) app).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(Activity activity) {
                if (activity instanceof ChatGptLockActivity) {
                    return;
                }
                boolean returningFromBg = (startedActivities == 0);
                startedActivities++;
                if (returningFromBg) {
                    onForegroundEntry(activity);
                }
            }

            @Override
            public void onActivityResumed(Activity activity) {
                if (activity instanceof ChatGptLockActivity) {
                    return;
                }
                if (shouldPromptNow(SystemClock.elapsedRealtime())) {
                    launchLockScreen(activity);
                }
            }

            @Override
            public void onActivityPaused(Activity activity) {
            }

            @Override
            public void onActivityStopped(Activity activity) {
                if (activity instanceof ChatGptLockActivity) {
                    return;
                }
                startedActivities = Math.max(0, startedActivities - 1);
                if (startedActivities == 0) {
                    backgroundAtElapsedMs = SystemClock.elapsedRealtime();
                }
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
            }
        });
    }

    private static void onForegroundEntry(Activity activity) {
        if (shouldRequireLock(unlocked, backgroundAtElapsedMs, SystemClock.elapsedRealtime(),
                ChatGptSettings.getLockTimeoutSec() * 1000L)) {
            unlocked = false;
        }
        if (shouldPromptNow(SystemClock.elapsedRealtime())) {
            launchLockScreen(activity);
        }
    }

    static boolean shouldRequireLock(boolean currentlyUnlocked, long bgElapsedMs, long nowElapsedMs, long timeoutMs) {
        if (!currentlyUnlocked) {
            return true;
        }
        if (bgElapsedMs <= 0L) {
            return false;
        }
        if (timeoutMs <= 0L) {
            return true;
        }
        return (nowElapsedMs - bgElapsedMs) >= timeoutMs;
    }

    public static boolean isLocked(Context context) {
        if (!ChatGptSettings.isApplied(ChatGptPatchFeature.BIOMETRIC_APP_LOCK)
                || !ChatGptSettings.isActive(ChatGptPatchFeature.BIOMETRIC_APP_LOCK)) {
            return false;
        }
        if (unlocked) {
            return false;
        }
        if (context == null) {
            return true;
        }
        try {
            KeyguardManager km = (KeyguardManager) context.getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isDeviceSecure();
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static boolean shouldPromptNow(long nowElapsedMs) {
        if (!ChatGptSettings.isApplied(ChatGptPatchFeature.BIOMETRIC_APP_LOCK)) {
            return false;
        }
        if (!ChatGptSettings.isActive(ChatGptPatchFeature.BIOMETRIC_APP_LOCK)) {
            return false;
        }
        return !unlocked;
    }

    public static void launchLockScreen(Activity host) {
        if (host == null || host.isFinishing() || host.isDestroyed() || host instanceof ChatGptLockActivity) {
            return;
        }
        try {
            KeyguardManager km = (KeyguardManager) host.getSystemService(Context.KEYGUARD_SERVICE);
            if (km == null || !km.isDeviceSecure()) {
                unlocked = true;
                return;
            }
            Intent intent = new Intent(host, ChatGptLockActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP
                    | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            host.startActivity(intent);
        } catch (Throwable t) {
            ChatGptLogger.warn("AppLock", "Failed launching lock screen: " + t.getMessage());
        }
    }

    public static void triggerManualLock(Activity host) {
        unlocked = false;
        backgroundAtElapsedMs = 0L;
        launchLockScreen(host);
    }

    static void registerLockActivity(ChatGptLockActivity lockActivity) {
        activeLockRef = new WeakReference<>(lockActivity);
    }

    static void unregisterLockActivity(ChatGptLockActivity lockActivity) {
        if (activeLockRef.get() == lockActivity) {
            activeLockRef = new WeakReference<>(null);
        }
    }

    static boolean isLockScreenActive() {
        ChatGptLockActivity lock = activeLockRef.get();
        return lock != null && !lock.isFinishing() && !lock.isDestroyed();
    }

    static void markUnlocked() {
        unlocked = true;
        ChatGptLockActivity lock = activeLockRef.get();
        activeLockRef = new WeakReference<>(null);
        backgroundAtElapsedMs = 0L;
        if (lock != null && !lock.isFinishing() && !lock.isDestroyed()) {
            lock.finish();
        }
    }

    static void markDismissedLocked() {
        unlocked = false;
        activeLockRef = new WeakReference<>(null);
    }

    static void markSessionUnlockedWithoutPrompt() {
        unlocked = true;
        activeLockRef = new WeakReference<>(null);
        backgroundAtElapsedMs = 0L;
    }

    static void resetForTest() {
        installed = false;
        unlocked = false;
        activeLockRef = new WeakReference<>(null);
        backgroundAtElapsedMs = 0L;
        startedActivities = 0;
    }
}
