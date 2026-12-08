// extensions/netflix/src/main/java/app/zaxor/extension/netflix/NetflixWaveVController.java
// Java / Android API 26+ / Wave V Runtime Engine (Widevine L1 & official playback licensing 100% intact):
// Night-Mode Dialogue Leveler, Binge Session Eye-Break Guard, High-Contrast WCAG AA Subtitle Box,
// Thermal-Aware Playback Refresh Governor & Offline Episode Timecode Watch-Notes Vault

package app.zaxor.extension.netflix;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

@SuppressWarnings("unused")
public final class NetflixWaveVController {

    // WCAG AAA high-contrast subtitle styling (#FFFFF8E7 on #E605070A -> ~19.4:1 contrast)
    public static final int SUBTITLE_HC_TEXT_ARGB = 0xFFFFF8E7;
    public static final int SUBTITLE_HC_BG_ARGB = 0xE605070A;

    public static final int DEFAULT_BINGE_LIMIT_MIN = 45;
    public static final long BINGE_COOLDOWN_MS = 15L * 60L * 1000L;
    public static final int MAX_WATCH_NOTES = 100;

    private static final WeakHashMap<TextView, SavedSubtitleStyle> OWNED_SUBTITLE_VIEWS = new WeakHashMap<>();

    private static volatile long playerStartElapsedMs;
    private static volatile long accumulatedPlayerMs;
    private static volatile long lastBreakNoticeElapsedMs;

    private NetflixWaveVController() {
    }

    // ---- 1. Night-Mode Dynamic Audio Range Leveler ----

    public static String resolveNightDialoguePreset(String basePreset) {
        if (!NetflixSettings.isActive(NetflixPatchFeature.NF_NIGHT_DIALOGUE_LEVELER)) {
            return basePreset != null ? basePreset : NetflixAudioDsp.PRESET_OFF;
        }
        return NetflixAudioDsp.PRESET_NIGHT_DRC;
    }

    // ---- 2. Binge-Watch Session Timer & Eye-Break Notice ----

    public static boolean isEyeBreakDue(long continuousWatchMs, int limitMinutes, long nowMs, long lastNoticeMs) {
        if (!NetflixSettings.isActive(NetflixPatchFeature.NF_BINGE_SESSION_BREAK_GUARD)) {
            return false;
        }
        int clamped = Math.max(15, Math.min(180, limitMinutes));
        if (continuousWatchMs < clamped * 60_000L) return false;
        return lastNoticeMs <= 0L || (nowMs - lastNoticeMs) >= BINGE_COOLDOWN_MS;
    }

    public static void onPlayerResumed(Activity activity) {
        if (activity == null) return;
        applyHighContrastSubtitleOverlay(activity);
        if (!NetflixSettings.isActive(NetflixPatchFeature.NF_BINGE_SESSION_BREAK_GUARD)) {
            playerStartElapsedMs = 0L;
            accumulatedPlayerMs = 0L;
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (playerStartElapsedMs <= 0L) {
            playerStartElapsedMs = now;
        } else {
            long total = accumulatedPlayerMs + Math.max(0L, now - playerStartElapsedMs);
            if (isEyeBreakDue(total, DEFAULT_BINGE_LIMIT_MIN, now, lastBreakNoticeElapsedMs)) {
                lastBreakNoticeElapsedMs = now;
                try {
                    Toast.makeText(activity,
                            NetflixI18n.t(
                                    "Bạn đã xem phim liên tục " + DEFAULT_BINGE_LIMIT_MIN + " phút — hãy thư giãn mắt vài phút nhé!",
                                    "You have been watching for " + DEFAULT_BINGE_LIMIT_MIN + " min — take a quick eye break!"),
                            Toast.LENGTH_LONG).show();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    public static void onPlayerPaused() {
        long start = playerStartElapsedMs;
        if (start > 0L) {
            long now = SystemClock.elapsedRealtime();
            accumulatedPlayerMs += Math.max(0L, now - start);
            playerStartElapsedMs = 0L;
        }
    }

    // ---- 3. High-Contrast WCAG AA Subtitle Backdrop Enhancer ----

    private static final class SavedSubtitleStyle {
        final ColorStateList colors;
        final Drawable background;

        SavedSubtitleStyle(TextView tv) {
            this.colors = tv.getTextColors();
            this.background = tv.getBackground();
        }
    }

    public static double computeContrastRatio(int fgArgb, int bgArgb) {
        double l1 = relativeLuminance(fgArgb);
        double l2 = relativeLuminance(bgArgb);
        return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
    }

    private static double relativeLuminance(int argb) {
        double r = linearize(((argb >>> 16) & 0xFF) / 255.0);
        double g = linearize(((argb >>> 8) & 0xFF) / 255.0);
        double b = linearize((argb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearize(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static int resolveSubtitleBackdropColor() {
        return NetflixSettings.isActive(NetflixPatchFeature.NF_HIGH_CONTRAST_SUBTITLE_BOX)
                ? SUBTITLE_HC_BG_ARGB
                : 0;
    }

    public static boolean isSubtitleViewCandidate(String className, String idName) {
        String c = className != null ? className.toLowerCase(Locale.ROOT) : "";
        String i = idName != null ? idName.toLowerCase(Locale.ROOT) : "";
        return c.contains("subtitle") || c.contains("caption")
                || i.contains("subtitle") || i.contains("caption");
    }

    private static void applyHighContrastSubtitleOverlay(Activity activity) {
        if (activity == null) return;
        if (!NetflixSettings.isActive(NetflixPatchFeature.NF_HIGH_CONTRAST_SUBTITLE_BOX)) {
            restoreOwnedSubtitleViews();
            return;
        }
        Window w = activity.getWindow();
        if (w == null) return;
        View decor = w.getDecorView();
        if (!(decor instanceof ViewGroup)) return;
        float density = activity.getResources().getDisplayMetrics().density;
        decor.post(() -> {
            if (!NetflixSettings.isActive(NetflixPatchFeature.NF_HIGH_CONTRAST_SUBTITLE_BOX)) {
                restoreOwnedSubtitleViews();
                return;
            }
            walkSubtitleViews(activity, (ViewGroup) decor, density, 0);
        });
    }

    private static void walkSubtitleViews(Context ctx, ViewGroup root, float density, int depth) {
        if (root == null || depth > 14) return;
        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            if (child instanceof TextView) {
                TextView tv = (TextView) child;
                String idName = "";
                try {
                    if (tv.getId() != View.NO_ID) {
                        idName = ctx.getResources().getResourceEntryName(tv.getId());
                    }
                } catch (Throwable ignored) {
                }
                if (isSubtitleViewCandidate(tv.getClass().getName(), idName)) {
                    synchronized (OWNED_SUBTITLE_VIEWS) {
                        if (!OWNED_SUBTITLE_VIEWS.containsKey(tv)) {
                            OWNED_SUBTITLE_VIEWS.put(tv, new SavedSubtitleStyle(tv));
                        }
                    }
                    tv.setTextColor(SUBTITLE_HC_TEXT_ARGB);
                    GradientDrawable bg = new GradientDrawable();
                    bg.setColor(SUBTITLE_HC_BG_ARGB);
                    bg.setCornerRadius(6f * density);
                    tv.setBackground(bg);
                }
            } else if (child instanceof ViewGroup) {
                walkSubtitleViews(ctx, (ViewGroup) child, density, depth + 1);
            }
        }
    }

    private static void restoreOwnedSubtitleViews() {
        synchronized (OWNED_SUBTITLE_VIEWS) {
            Iterator<Map.Entry<TextView, SavedSubtitleStyle>> it = OWNED_SUBTITLE_VIEWS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<TextView, SavedSubtitleStyle> e = it.next();
                TextView tv = e.getKey();
                SavedSubtitleStyle orig = e.getValue();
                if (tv != null && orig != null) {
                    try {
                        if (orig.colors != null) tv.setTextColor(orig.colors);
                        tv.setBackground(orig.background);
                    } catch (Throwable ignored) {
                    }
                }
                it.remove();
            }
        }
    }

    // ---- 4. Thermal-Aware UI Refresh Governor During Playback ----

    public static boolean shouldCapRefreshTo60Hz(boolean isPlayer, int thermalStatus) {
        if (!NetflixSettings.isActive(NetflixPatchFeature.NF_THERMAL_PLAYBACK_GOVERNOR)) {
            return false;
        }
        return isPlayer && thermalStatus >= 2 /* PowerManager.THERMAL_STATUS_MODERATE */;
    }

    public static int readThermalStatus(Context ctx) {
        if (ctx == null || Build.VERSION.SDK_INT < 29) return 0;
        try {
            PowerManager pm = (PowerManager) ctx.getSystemService(Context.POWER_SERVICE);
            return pm != null ? pm.getCurrentThermalStatus() : 0;
        } catch (Throwable ignored) {
            return 0;
        }
    }

    // ---- 5. Offline Episode Timecode & Watch-Notes Vault ----

    public static final class WatchTimecodeNote {
        public final long id;
        public final String showTitle;
        public final String episodeLabel;
        public final long timecodeMs;
        public final String noteText;

        public WatchTimecodeNote(long id, String showTitle, String episodeLabel, long timecodeMs, String noteText) {
            this.id = id;
            this.showTitle = showTitle;
            this.episodeLabel = episodeLabel;
            this.timecodeMs = Math.max(0L, timecodeMs);
            this.noteText = noteText;
        }
    }

    public static String formatTimecode(long ms) {
        long totalSec = Math.max(0L, ms) / 1000L;
        long h = totalSec / 3600L;
        long m = (totalSec % 3600L) / 60L;
        long s = totalSec % 60L;
        if (h > 0L) {
            return String.format(Locale.ROOT, "%02d:%02d:%02d", h, m, s);
        }
        return String.format(Locale.ROOT, "%02d:%02d", m, s);
    }

    public static String sanitizeNote(String raw, int maxLen) {
        if (raw == null) return "";
        StringBuilder sb = new StringBuilder(Math.min(raw.length(), maxLen));
        for (int i = 0; i < raw.length() && sb.length() < maxLen; i++) {
            char c = raw.charAt(i);
            if (c < 0x20 && c != '\n' && c != '\t') continue;
            if ((c >= 0x202A && c <= 0x202E) || (c >= 0x2066 && c <= 0x2069)) continue;
            sb.append(c);
        }
        return sb.toString().trim();
    }

    public static List<WatchTimecodeNote> addWatchNote(
            List<WatchTimecodeNote> current,
            String showTitle,
            String episodeLabel,
            long timecodeMs,
            String noteText,
            long nowMs
    ) {
        if (!NetflixSettings.isActive(NetflixPatchFeature.NF_LOCAL_WATCH_NOTES_VAULT)) {
            return current != null ? current : Collections.emptyList();
        }
        String cleanTitle = sanitizeNote(showTitle, 80);
        String cleanNote = sanitizeNote(noteText, 320);
        if (cleanTitle.isEmpty() || cleanNote.isEmpty()) {
            return current != null ? current : Collections.emptyList();
        }
        List<WatchTimecodeNote> next = new ArrayList<>(current != null ? current : Collections.emptyList());
        long id = nowMs > 0L ? nowMs : System.currentTimeMillis();
        next.add(0, new WatchTimecodeNote(id, cleanTitle, sanitizeNote(episodeLabel, 32), timecodeMs, cleanNote));
        while (next.size() > MAX_WATCH_NOTES) {
            next.remove(next.size() - 1);
        }
        return next;
    }

    public static String exportWatchNotesJson(List<WatchTimecodeNote> notes) {
        if (!NetflixSettings.isActive(NetflixPatchFeature.NF_LOCAL_WATCH_NOTES_VAULT)) {
            return "";
        }
        try {
            JSONObject root = new JSONObject();
            root.put("schema", "zaxor-nf-watch-notes-v1");
            JSONArray arr = new JSONArray();
            if (notes != null) {
                int count = 0;
                for (WatchTimecodeNote n : notes) {
                    if (n == null || count >= MAX_WATCH_NOTES) break;
                    JSONObject o = new JSONObject();
                    o.put("id", n.id);
                    o.put("title", n.showTitle);
                    o.put("ep", n.episodeLabel);
                    o.put("tcMs", n.timecodeMs);
                    o.put("note", n.noteText);
                    arr.put(o);
                    count++;
                }
            }
            root.put("notes", arr);
            return root.toString(2);
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static List<WatchTimecodeNote> parseWatchNotesJson(String json) {
        if (json == null || json.trim().isEmpty()) return Collections.emptyList();
        List<WatchTimecodeNote> out = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(json);
            if (!"zaxor-nf-watch-notes-v1".equals(root.optString("schema", ""))) return Collections.emptyList();
            JSONArray arr = root.optJSONArray("notes");
            if (arr == null) return Collections.emptyList();
            int limit = Math.min(arr.length(), MAX_WATCH_NOTES);
            for (int i = 0; i < limit; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String title = sanitizeNote(o.optString("title", ""), 80);
                String note = sanitizeNote(o.optString("note", ""), 320);
                if (title.isEmpty() || note.isEmpty()) continue;
                out.add(new WatchTimecodeNote(
                        o.optLong("id", i + 1L),
                        title,
                        sanitizeNote(o.optString("ep", ""), 32),
                        o.optLong("tcMs", 0L),
                        note
                ));
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static void onPlayerDestroyed() {
        if (!NetflixSettings.isActive(NetflixPatchFeature.NF_HIGH_CONTRAST_SUBTITLE_BOX)) {
            restoreOwnedSubtitleViews();
        }
    }

    public static void resetForTesting() {
        playerStartElapsedMs = 0L;
        accumulatedPlayerMs = 0L;
        lastBreakNoticeElapsedMs = 0L;
        synchronized (OWNED_SUBTITLE_VIEWS) {
            OWNED_SUBTITLE_VIEWS.clear();
        }
    }
}
