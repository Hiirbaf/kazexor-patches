// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptSafeVibrator.java
// Java / Android API 26+ / Crash-proof Vibrator proxy + airtight live Disable Haptics gate
// Portions derived from nguoimegame/ApkPatches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 1:1 static drop-in wrapper for every {@code android.os.Vibrator} virtual call in ChatGPT.
 * <ol>
 *   <li>When "Disable haptic feedback" is active, silences all vibrations cleanly.</li>
 *   <li>Prevents crashes on tablets, car head units, or custom ROMs where
 *       {@code getSystemService(Vibrator)} is null or its binder throws {@code RuntimeException}.</li>
 * </ol>
 */
@SuppressWarnings({"unused", "deprecation"})
public final class ChatGptSafeVibrator {

    private static final AtomicBoolean LOGGED_FAILURE = new AtomicBoolean(false);

    private ChatGptSafeVibrator() {
    }

    private static void logOnce(String method, Throwable t) {
        if (LOGGED_FAILURE.compareAndSet(false, true)) {
            ChatGptLogger.warn("SafeVibrator", "Vibrator." + method + " failed safely: " + t.getMessage());
        }
    }

    public static void vibrate(Vibrator vibrator, long milliseconds) {
        if (vibrator == null || ChatGptRuntime.shouldBlockHaptics()) {
            return;
        }
        try {
            vibrator.vibrate(milliseconds);
        } catch (Throwable t) {
            logOnce("vibrate(J)", t);
        }
    }

    public static void vibrate(Vibrator vibrator, long milliseconds, AudioAttributes attributes) {
        if (vibrator == null || ChatGptRuntime.shouldBlockHaptics()) {
            return;
        }
        try {
            vibrator.vibrate(milliseconds, attributes);
        } catch (Throwable t) {
            logOnce("vibrate(J,AudioAttributes)", t);
        }
    }

    public static void vibrate(Vibrator vibrator, long[] pattern, int repeat) {
        if (vibrator == null || ChatGptRuntime.shouldBlockHaptics()) {
            return;
        }
        try {
            vibrator.vibrate(pattern, repeat);
        } catch (Throwable t) {
            logOnce("vibrate([JI)", t);
        }
    }

    public static void vibrate(Vibrator vibrator, long[] pattern, int repeat, AudioAttributes attributes) {
        if (vibrator == null || ChatGptRuntime.shouldBlockHaptics()) {
            return;
        }
        try {
            vibrator.vibrate(pattern, repeat, attributes);
        } catch (Throwable t) {
            logOnce("vibrate([JI,AudioAttributes)", t);
        }
    }

    public static void vibrate(Vibrator vibrator, VibrationEffect vibe) {
        if (vibrator == null || vibe == null || ChatGptRuntime.shouldBlockHaptics()) {
            return;
        }
        try {
            vibrator.vibrate(vibe);
        } catch (Throwable t) {
            logOnce("vibrate(VibrationEffect)", t);
        }
    }

    public static void vibrate(Vibrator vibrator, VibrationEffect vibe, AudioAttributes attributes) {
        if (vibrator == null || vibe == null || ChatGptRuntime.shouldBlockHaptics()) {
            return;
        }
        try {
            vibrator.vibrate(vibe, attributes);
        } catch (Throwable t) {
            logOnce("vibrate(VibrationEffect,AudioAttributes)", t);
        }
    }

    public static void vibrate(Vibrator vibrator, VibrationEffect vibe, VibrationAttributes attributes) {
        if (vibrator == null || vibe == null || ChatGptRuntime.shouldBlockHaptics()) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                vibrator.vibrate(vibe, attributes);
            } else {
                vibrator.vibrate(vibe);
            }
        } catch (Throwable t) {
            logOnce("vibrate(VibrationEffect,VibrationAttributes)", t);
        }
    }

    public static void cancel(Vibrator vibrator) {
        if (vibrator == null) {
            return;
        }
        try {
            vibrator.cancel();
        } catch (Throwable t) {
            logOnce("cancel", t);
        }
    }

    public static boolean hasVibrator(Vibrator vibrator) {
        if (vibrator == null) {
            return false;
        }
        try {
            return vibrator.hasVibrator();
        } catch (Throwable t) {
            logOnce("hasVibrator", t);
            return false;
        }
    }

    public static boolean hasAmplitudeControl(Vibrator vibrator) {
        if (vibrator == null) {
            return false;
        }
        try {
            return vibrator.hasAmplitudeControl();
        } catch (Throwable t) {
            logOnce("hasAmplitudeControl", t);
            return false;
        }
    }

    public static boolean areAllPrimitivesSupported(Vibrator vibrator, int... primitiveIds) {
        if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return false;
        }
        try {
            return vibrator.areAllPrimitivesSupported(primitiveIds);
        } catch (Throwable t) {
            logOnce("areAllPrimitivesSupported", t);
            return false;
        }
    }

    public static boolean[] arePrimitivesSupported(Vibrator vibrator, int... primitiveIds) {
        int len = primitiveIds == null ? 0 : primitiveIds.length;
        if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return new boolean[len];
        }
        try {
            boolean[] res = vibrator.arePrimitivesSupported(primitiveIds);
            return res != null ? res : new boolean[len];
        } catch (Throwable t) {
            logOnce("arePrimitivesSupported", t);
            return new boolean[len];
        }
    }

    public static int areAllEffectsSupported(Vibrator vibrator, int... effectIds) {
        if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return Vibrator.VIBRATION_EFFECT_SUPPORT_NO;
        }
        try {
            return vibrator.areAllEffectsSupported(effectIds);
        } catch (Throwable t) {
            logOnce("areAllEffectsSupported", t);
            return Vibrator.VIBRATION_EFFECT_SUPPORT_NO;
        }
    }

    public static int[] areEffectsSupported(Vibrator vibrator, int... effectIds) {
        int len = effectIds == null ? 0 : effectIds.length;
        int[] fallback = new int[len];
        Arrays.fill(fallback, Vibrator.VIBRATION_EFFECT_SUPPORT_NO);
        if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return fallback;
        }
        try {
            int[] res = vibrator.areEffectsSupported(effectIds);
            return res != null ? res : fallback;
        } catch (Throwable t) {
            logOnce("areEffectsSupported", t);
            return fallback;
        }
    }

    public static int[] getPrimitiveDurations(Vibrator vibrator, int... primitiveIds) {
        int len = primitiveIds == null ? 0 : primitiveIds.length;
        if (vibrator == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return new int[len];
        }
        try {
            int[] res = vibrator.getPrimitiveDurations(primitiveIds);
            return res != null ? res : new int[len];
        } catch (Throwable t) {
            logOnce("getPrimitiveDurations", t);
            return new int[len];
        }
    }
}
