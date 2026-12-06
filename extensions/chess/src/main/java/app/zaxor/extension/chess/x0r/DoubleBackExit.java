package app.zaxor.extension.chess.x0r;

import android.app.Activity;

import app.zaxor.extension.chess.ChessI18n;
import app.zaxor.extension.chess.Features;
import app.zaxor.extension.chess.Utils;

/**
 * Requires pressing Back twice within 2 seconds on guarded screens (Home / active game boards)
 * so an accidental edge-swipe never kicks the player out mid-game.
 */
public final class DoubleBackExit {
    private static final long WINDOW_MS = 2000L;
    private static volatile long lastBackMs = 0L;
    private static volatile String lastActivityName = "";

    private DoubleBackExit() {}

    public static boolean enabled() {
        return Features.doubleBackExitPatched() && Features.isEnabled(Features.DOUBLE_BACK_EXIT);
    }

    private static final java.util.Set<String> GUARDED_SCREENS = new java.util.HashSet<>(java.util.Arrays.asList(
        "com.chess.home.HomeActivity",
        "com.chess.features.gameplayv6.LiveGameV6Activity",
        "com.chess.features.daily.DailyGameActivity"
    ));

    /** Called by OnBackPressedDispatcher hook — only guards Home and active live/daily game screens. */
    public static boolean shouldInterceptGuarded(Activity activity) {
        if (activity == null || !enabled()) return false;
        String cls = activity.getClass().getName();
        if (!GUARDED_SCREENS.contains(cls)) return false;
        return shouldInterceptAt(cls, System.currentTimeMillis(), true);
    }

    /**
     * Returns true if the first Back press should be consumed (waiting for confirmation);
     * returns false to proceed with normal back navigation.
     */
    public static boolean shouldIntercept(Activity activity) {
        if (activity == null || !enabled()) return false;
        return shouldInterceptAt(activity.getClass().getName(), System.currentTimeMillis(), true);
    }

    /** Deterministic testable state machine. */
    public static boolean shouldInterceptAt(String screenName, long nowMs, boolean showToast) {
        if (screenName == null) return false;
        if (screenName.equals(lastActivityName) && (nowMs - lastBackMs) <= WINDOW_MS) {
            lastBackMs = 0L;
            return false;
        }
        lastActivityName = screenName;
        lastBackMs = nowMs;
        if (showToast) {
            Utils.toast(ChessI18n.t("Nhấn Quay lại lần nữa để thoát", "Press Back again to leave"));
        }
        return true;
    }

    public static void reset() {
        lastBackMs = 0L;
        lastActivityName = "";
    }
}
