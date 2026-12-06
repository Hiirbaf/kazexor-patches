package app.zaxor.extension.chess.x0r;

import android.app.Activity;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import app.zaxor.extension.chess.ChessI18n;
import app.zaxor.extension.chess.Features;
import app.zaxor.extension.chess.Utils;

/**
 * 100% offline local chess session time tracker & configurable Tilt-Guard break reminder.
 * Zero network calls, zero telemetry — all counters live strictly in local SharedPreferences.
 */
public final class SessionStats {
    public static final String PREF_TILT_MINUTES = "x0r_tilt_guard_minutes";
    private static final String PREF_TODAY_KEY = "x0r_stats_day";
    private static final String PREF_TODAY_MS = "x0r_stats_today_ms";
    private static final String PREF_TOTAL_MS = "x0r_stats_total_ms";
    private static final String PREF_GAMES_STARTED = "x0r_stats_games_started";
    private static final String PREF_PUZZLE_SESSIONS = "x0r_stats_puzzle_sessions";
    private static final String PREF_REVIEW_SESSIONS = "x0r_stats_review_sessions";

    private static volatile long resumedAtMs = 0L;
    private static volatile long continuousMs = 0L;
    private static volatile boolean tiltNotifiedThisStretch = false;
    private static volatile String lastCountedActivity = "";

    private SessionStats() {}

    public static boolean enabled() {
        return Features.sessionStatsPatched() && Features.isEnabled(Features.SESSION_STATS);
    }

    public static int tiltGuardMinutes() {
        SharedPreferences p = Features.preferences();
        return p == null ? 45 : Math.max(0, p.getInt(PREF_TILT_MINUTES, 45));
    }

    public static void setTiltGuardMinutes(int minutes) {
        SharedPreferences p = Features.preferences();
        if (p != null) p.edit().putInt(PREF_TILT_MINUTES, Math.max(0, minutes)).apply();
        tiltNotifiedThisStretch = false;
    }

    public static void onActivityResumed(Activity activity) {
        if (activity == null || !enabled()) return;
        String cls = activity.getClass().getName();
        resumedAtMs = System.currentTimeMillis();
        if (!cls.equals(lastCountedActivity)) {
            lastCountedActivity = cls;
            if (ZenMode.isGameScreen(cls)) {
                incrementCounter(PREF_GAMES_STARTED);
            } else if (cls.contains("PuzzlesGameActivity")) {
                incrementCounter(PREF_PUZZLE_SESSIONS);
            } else if (cls.contains("GameReviewActivity")) {
                incrementCounter(PREF_REVIEW_SESSIONS);
            }
        }
    }

    public static void onActivityPaused(Activity activity) {
        if (resumedAtMs <= 0L || !enabled()) return;
        long delta = System.currentTimeMillis() - resumedAtMs;
        resumedAtMs = 0L;
        if (delta <= 0L || delta > 6 * 3600_000L) return;
        addDurationMs(delta);
        continuousMs += delta;
        int limitMin = tiltGuardMinutes();
        if (limitMin > 0 && !tiltNotifiedThisStretch && continuousMs >= limitMin * 60_000L) {
            tiltNotifiedThisStretch = true;
            Utils.toast(ChessI18n.t(
                "Tilt Guard: Bạn đã chơi liên tục " + limitMin + " phút. Nghỉ tay vài phút nhé!",
                "Tilt Guard: You have played for " + limitMin + " mins straight. Consider a quick break!"
            ));
        }
    }

    public static void resetContinuousTimer() {
        continuousMs = 0L;
        tiltNotifiedThisStretch = false;
    }

    public static void resetAllStats() {
        SharedPreferences p = Features.preferences();
        if (p != null) {
            p.edit()
                .putLong(PREF_TODAY_MS, 0L)
                .putLong(PREF_TOTAL_MS, 0L)
                .putInt(PREF_GAMES_STARTED, 0)
                .putInt(PREF_PUZZLE_SESSIONS, 0)
                .putInt(PREF_REVIEW_SESSIONS, 0)
                .apply();
        }
        resetContinuousTimer();
    }

    public static long todayMs() {
        SharedPreferences p = Features.preferences();
        if (p == null) return 0L;
        if (!todayKey().equals(p.getString(PREF_TODAY_KEY, ""))) return 0L;
        return p.getLong(PREF_TODAY_MS, 0L);
    }

    public static long totalMs() {
        SharedPreferences p = Features.preferences();
        return p == null ? 0L : p.getLong(PREF_TOTAL_MS, 0L);
    }

    public static int gamesStarted() {
        SharedPreferences p = Features.preferences();
        return p == null ? 0 : p.getInt(PREF_GAMES_STARTED, 0);
    }

    public static int puzzleSessions() {
        SharedPreferences p = Features.preferences();
        return p == null ? 0 : p.getInt(PREF_PUZZLE_SESSIONS, 0);
    }

    public static int reviewSessions() {
        SharedPreferences p = Features.preferences();
        return p == null ? 0 : p.getInt(PREF_REVIEW_SESSIONS, 0);
    }

    public static String formatDuration(long ms) {
        long totalSec = Math.max(0L, ms / 1000L);
        long hours = totalSec / 3600L;
        long mins = (totalSec % 3600L) / 60L;
        if (hours > 0) return hours + "h " + mins + "m";
        if (mins > 0) return mins + "m";
        return totalSec + "s";
    }

    private static void addDurationMs(long deltaMs) {
        SharedPreferences p = Features.preferences();
        if (p == null) return;
        String today = todayKey();
        long prevToday = today.equals(p.getString(PREF_TODAY_KEY, "")) ? p.getLong(PREF_TODAY_MS, 0L) : 0L;
        long prevTotal = p.getLong(PREF_TOTAL_MS, 0L);
        p.edit()
            .putString(PREF_TODAY_KEY, today)
            .putLong(PREF_TODAY_MS, prevToday + deltaMs)
            .putLong(PREF_TOTAL_MS, prevTotal + deltaMs)
            .apply();
    }

    private static void incrementCounter(String key) {
        SharedPreferences p = Features.preferences();
        if (p == null) return;
        p.edit().putInt(key, p.getInt(key, 0) + 1).apply();
    }

    private static String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
    }
}
