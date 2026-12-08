package app.zaxor.extension.zalo.chat;

import android.app.Activity;
import android.app.Application;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

import app.zaxor.extension.zalo.buglog.Hits;
import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.buglog.ZaxorLog;
import app.zaxor.extension.zalo.media.VoiceNoteTools;
import app.zaxor.extension.zalo.settings.ZaxorPrefs;
import app.zaxor.extension.zalo.shared.ZaloEnv;

/**
 * Wave V non-root runtime enhancements for Zalo X0R (+10 modular features).
 * Zero root, zero native ZRTC hooks, API 26+ compile-clean, and 100% live ON/OFF reversible.
 */
public final class WaveVZaloSuite {
    private static final String TAG = "WaveVZaloSuite";
    private static final int MAX_SWEEP_NODES = 180;
    private static final int MAX_DRAFT_ENTRIES = 64;
    private static final long DESTRUCTIVE_CONFIRM_WINDOW_MS = 4_000L;
    private static final String CALL_HUD_TAG = "zaxor_call_net_hud";
    private static final Pattern TIMESTAMP_PATTERN = Pattern.compile(
            "^(?:\\d{1,2}:\\d{2}(?:\\s?[AaPp][Mm])?|(?:T2|T3|T4|T5|T6|T7|CN|Mon|Tue|Wed|Thu|Fri|Sat|Sun)\\s+\\d{1,2}:\\d{2})$"
    );

    private static volatile boolean installed;
    private static final Object INSTALL_LOCK = new Object();

    private static final Map<String, Long> DESTRUCTIVE_LAST_TAP =
            Collections.synchronizedMap(new LinkedHashMap<>());
    private static final Map<String, String> CHAT_DRAFTS =
            Collections.synchronizedMap(new LinkedHashMap<String, String>(32, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, String> eldest) {
                    return size() > MAX_DRAFT_ENTRIES;
                }
            });
    private static final Map<View, Integer> SAVED_STICKER_BAR_HEIGHTS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<TextView, SavedTimestampStyle> SAVED_TIMESTAMP_STYLES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Activity, TextView> CALL_HUD_VIEWS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile float lastNonDefaultVoiceSpeed = 1.0f;

    private static final class SavedTimestampStyle {
        final int color;
        final float alpha;

        SavedTimestampStyle(int color, float alpha) {
            this.color = color;
            this.alpha = alpha;
        }
    }

    public static final class CacheBreakdown {
        public final long imageBytes;
        public final long videoBytes;
        public final long voiceBytes;
        public final long stickerBytes;
        public final long otherBytes;
        public final int fileCount;

        public CacheBreakdown(long imageBytes, long videoBytes, long voiceBytes,
                long stickerBytes, long otherBytes, int fileCount) {
            this.imageBytes = imageBytes;
            this.videoBytes = videoBytes;
            this.voiceBytes = voiceBytes;
            this.stickerBytes = stickerBytes;
            this.otherBytes = otherBytes;
            this.fileCount = fileCount;
        }

        public long totalBytes() {
            return imageBytes + videoBytes + voiceBytes + stickerBytes + otherBytes;
        }
    }

    private WaveVZaloSuite() { }

    /** Installed idempotently from {@code MainApplication.attachBaseContext(Context)}. */
    public static void install(Context context) {
        if (installed || context == null) return;
        Application app = context instanceof Application
                ? (Application) context
                : (context.getApplicationContext() instanceof Application
                    ? (Application) context.getApplicationContext() : null);
        if (app == null) return;
        synchronized (INSTALL_LOCK) {
            if (installed) return;
            installed = true;
        }
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity activity, Bundle savedInstanceState) { }
            @Override public void onActivityStarted(Activity activity) { }

            @Override
            public void onActivityResumed(Activity activity) {
                onActivityResumedInternal(activity);
            }

            @Override
            public void onActivityPaused(Activity activity) {
                captureActiveDraftIfEnabled(activity);
            }

            @Override public void onActivityStopped(Activity activity) { }
            @Override public void onActivitySaveInstanceState(Activity activity, Bundle outState) { }

            @Override
            public void onActivityDestroyed(Activity activity) {
                CALL_HUD_VIEWS.remove(activity);
            }
        });
    }

    // ── 1. Confirm Unfriend / Leave Group ───────────────────────────────────

    public static boolean isConfirmUnfriendLeaveEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_CONFIRM_UNFRIEND_LEAVE, true);
    }

    public static boolean isDestructiveRelationshipAction(CharSequence rawLabel) {
        if (rawLabel == null) return false;
        String lower = rawLabel.toString().trim().toLowerCase(Locale.ROOT);
        if (lower.isEmpty()) return false;
        return lower.contains("unfriend")
                || lower.contains("xóa bạn")
                || lower.contains("hủy kết bạn")
                || lower.contains("leave group")
                || lower.contains("rời nhóm")
                || lower.contains("delete chat")
                || lower.contains("xóa lịch sử trò chuyện");
    }

    /**
     * Two-tap confirmation guard: returns {@code true} on the first tap (caller should pause and
     * warn), and {@code false} on a confirming second tap within 4 seconds.
     */
    public static boolean shouldInterceptDestructiveAction(
            boolean featureEnabled,
            String actionKey,
            long nowElapsedMs
    ) {
        if (!featureEnabled || actionKey == null || actionKey.isEmpty()) return false;
        Long prev = DESTRUCTIVE_LAST_TAP.get(actionKey);
        if (prev != null && nowElapsedMs >= prev && (nowElapsedMs - prev) <= DESTRUCTIVE_CONFIRM_WINDOW_MS) {
            DESTRUCTIVE_LAST_TAP.remove(actionKey);
            return false;
        }
        DESTRUCTIVE_LAST_TAP.put(actionKey, nowElapsedMs);
        return true;
    }

    // ── 2. Voice Playback Speed Memory ──────────────────────────────────────

    public static boolean isVoiceSpeedMemoryEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_VOICE_SPEED_MEMORY, true);
    }

    /**
     * Remembers the last non-default voice speed (1.25x / 1.5x / 2.0x) and supplies it whenever
     * a voice message player resets back to 1.0x.
     */
    public static float resolveRememberedVoiceSpeed(Context ctx, float requestedSpeed) {
        if (!isVoiceSpeedMemoryEnabled(ctx)) {
            return VoiceNoteTools.normalizeSpeed(requestedSpeed);
        }
        float norm = VoiceNoteTools.normalizeSpeed(requestedSpeed);
        if (norm > 1.05f) {
            lastNonDefaultVoiceSpeed = norm;
            VoiceNoteTools.setPlaybackSpeed(ctx, norm);
            Hits.voicePlaybackSpeedMemory();
            return norm;
        }
        float persisted = VoiceNoteTools.playbackSpeed(ctx);
        if (persisted > 1.05f) {
            lastNonDefaultVoiceSpeed = persisted;
            return persisted;
        }
        return lastNonDefaultVoiceSpeed > 1.05f ? lastNonDefaultVoiceSpeed : 1.0f;
    }

    public static float resolveRememberedVoiceSpeedPure(
            boolean featureEnabled,
            float requestedSpeed,
            float storedSpeed
    ) {
        float normReq = VoiceNoteTools.normalizeSpeed(requestedSpeed);
        if (!featureEnabled) return normReq;
        if (normReq > 1.05f) return normReq;
        float normStored = VoiceNoteTools.normalizeSpeed(storedSpeed);
        return normStored > 1.05f ? normStored : 1.0f;
    }

    // ── 3. Auto-Save Chat Drafts ────────────────────────────────────────────

    public static boolean isAutoSaveDraftsEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_AUTO_SAVE_DRAFTS, true);
    }

    public static void saveDraft(String chatKey, String text) {
        if (chatKey == null || chatKey.isEmpty()) return;
        if (text == null || text.trim().isEmpty()) {
            CHAT_DRAFTS.remove(chatKey);
            return;
        }
        String bounded = text.length() > 4096 ? text.substring(0, 4096) : text;
        CHAT_DRAFTS.put(chatKey, bounded);
    }

    public static String getDraft(String chatKey) {
        if (chatKey == null || chatKey.isEmpty()) return null;
        return CHAT_DRAFTS.get(chatKey);
    }

    public static void clearDraft(String chatKey) {
        if (chatKey != null) CHAT_DRAFTS.remove(chatKey);
    }

    private static void captureActiveDraftIfEnabled(Activity activity) {
        if (activity == null || !isAutoSaveDraftsEnabled(activity)) return;
        Window window = activity.getWindow();
        if (window == null || window.getDecorView() == null) return;
        try {
            EditText composer = findComposerEditText(window.getDecorView(), new int[]{0});
            if (composer != null) {
                String key = activity.getClass().getName() + "#" + String.valueOf(activity.getTitle());
                CharSequence txt = composer.getText();
                saveDraft(key, txt != null ? txt.toString() : null);
            }
        } catch (Throwable ignored) { }
    }

    private static EditText findComposerEditText(View node, int[] visited) {
        if (node == null || visited[0] >= MAX_SWEEP_NODES) return null;
        visited[0]++;
        if (node instanceof EditText) {
            String resName = safeResName(node);
            if (resName.contains("chat") || resName.contains("input") || resName.contains("msg")) {
                return (EditText) node;
            }
        }
        if (node instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) node;
            for (int i = 0; i < vg.getChildCount() && visited[0] < MAX_SWEEP_NODES; i++) {
                EditText found = findComposerEditText(vg.getChildAt(i), visited);
                if (found != null) return found;
            }
        }
        return null;
    }

    // ── 4. Clean Text Quick Copy ────────────────────────────────────────────

    public static boolean isCleanTextCopyEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_CLEAN_TEXT_COPY, true);
    }

    /**
     * Strips zero-width tracking characters, trailing whitespace per line, and redundant blank
     * lines from copied chat messages while preserving meaningful line breaks and Unicode text.
     */
    public static String cleanCopiedChatText(String raw, boolean enabled) {
        if (raw == null || !enabled) return raw;
        String stripped = raw
                .replace("\u200B", "")
                .replace("\u200C", "")
                .replace("\u200D", "")
                .replace("\uFEFF", "")
                .replace("\r\n", "\n");
        String[] lines = stripped.split("\n", -1);
        StringBuilder sb = new StringBuilder(stripped.length());
        boolean pendingBlank = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].replaceAll("[ \\t]+$", "");
            if (line.isEmpty()) {
                if (sb.length() > 0) {
                    pendingBlank = true;
                }
            } else {
                if (sb.length() > 0) {
                    sb.append(pendingBlank ? "\n\n" : "\n");
                }
                pendingBlank = false;
                sb.append(line);
            }
        }
        return sb.toString().trim();
    }

    public static void copyCleanTextToClipboard(Context ctx, String rawText) {
        if (ctx == null || rawText == null) return;
        String out = cleanCopiedChatText(rawText, isCleanTextCopyEnabled(ctx));
        try {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("Zalo", out));
                Hits.cleanTextQuickCopy();
            }
        } catch (Throwable ignored) { }
    }

    // ── 5. Quick Jump Pinned Messages ───────────────────────────────────────

    public static boolean isQuickJumpPinnedEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_QUICK_JUMP_PINNED, true);
    }

    public static boolean isPinnedBannerCandidate(String resName, CharSequence text) {
        if (resName != null && (resName.contains("pin_board") || resName.contains("pinned_msg")
                || resName.contains("pin_banner"))) {
            return true;
        }
        if (text == null) return false;
        String lower = text.toString().toLowerCase(Locale.ROOT);
        return lower.startsWith("tin nhắn đã ghim") || lower.startsWith("pinned message");
    }

    // ── 6. Compact Sticker Picker Bar ───────────────────────────────────────

    public static boolean isCompactStickerBarEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_COMPACT_STICKER_BAR, false);
    }

    public static int computeCompactTrayHeightPx(int currentHeightPx, float density, boolean enabled) {
        if (!enabled || currentHeightPx <= 0) return currentHeightPx;
        int capPx = Math.max(72, Math.round(92f * Math.max(1f, density)));
        return Math.min(currentHeightPx, capPx);
    }

    // ── 7. Call Network Quality HUD ─────────────────────────────────────────

    public static boolean isCallNetworkHudEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_CALL_NETWORK_HUD, false);
    }

    public static String classifyCallNetworkLabel(boolean isWifi, boolean isCellular, int downKbps, boolean metered) {
        String transport = isWifi ? "Wi-Fi" : (isCellular ? "4G/5G" : "Net");
        String tier;
        if (downKbps >= 15_000) {
            tier = "HD";
        } else if (downKbps >= 2_500) {
            tier = "OK";
        } else if (downKbps > 0) {
            tier = "LOW";
        } else {
            tier = "--";
        }
        return transport + " • " + tier + (metered ? " (M)" : "");
    }

    private static String buildLiveNetworkLabel(Context ctx) {
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return "Net • --";
            Network net = cm.getActiveNetwork();
            if (net == null) return "Offline";
            NetworkCapabilities caps = cm.getNetworkCapabilities(net);
            if (caps == null) return "Net • --";
            boolean wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI);
            boolean cell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
            int downKbps = caps.getLinkDownstreamBandwidthKbps();
            boolean metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED);
            return classifyCallNetworkLabel(wifi, cell, downKbps, metered);
        } catch (Throwable ignored) {
            return "Net • --";
        }
    }

    // ── 8. Chat Media Cache Breakdown ───────────────────────────────────────

    public static boolean isCacheBreakdownEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_CACHE_BREAKDOWN, true);
    }

    public static CacheBreakdown computeCacheBreakdown(File... roots) {
        long img = 0L;
        long vid = 0L;
        long voice = 0L;
        long stk = 0L;
        long other = 0L;
        int[] count = { 0 };
        long[] buckets = { 0L, 0L, 0L, 0L, 0L };
        if (roots != null) {
            for (File root : roots) {
                walkCacheTree(root, 0, buckets, count);
            }
        }
        img = buckets[0];
        vid = buckets[1];
        voice = buckets[2];
        stk = buckets[3];
        other = buckets[4];
        return new CacheBreakdown(img, vid, voice, stk, other, count[0]);
    }

    private static void walkCacheTree(File dir, int depth, long[] buckets, int[] count) {
        if (dir == null || !dir.exists() || depth > 6 || count[0] > 5000) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File f : children) {
            if (count[0] > 5000) break;
            if (f.isDirectory()) {
                walkCacheTree(f, depth + 1, buckets, count);
            } else if (f.isFile()) {
                count[0]++;
                long len = Math.max(0L, f.length());
                String name = f.getName().toLowerCase(Locale.ROOT);
                String parent = dir.getName().toLowerCase(Locale.ROOT);
                if (parent.contains("sticker") || name.endsWith(".webp") || name.endsWith(".tgs")) {
                    buckets[3] += len;
                } else if (name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".heic")) {
                    buckets[0] += len;
                } else if (name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".mov") || name.endsWith(".webm")) {
                    buckets[1] += len;
                } else if (name.endsWith(".m4a") || name.endsWith(".aac") || name.endsWith(".ogg") || name.endsWith(".amr") || name.endsWith(".mp3")) {
                    buckets[2] += len;
                } else {
                    buckets[4] += len;
                }
            }
        }
    }

    public static String formatByteSize(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }

    public static String formatCacheSummary(Context ctx, boolean vietnamese) {
        if (ctx == null) return "";
        CacheBreakdown b = computeCacheBreakdown(ctx.getCacheDir(), ctx.getExternalCacheDir());
        Hits.chatMediaCacheBreakdown();
        if (vietnamese) {
            return "Tổng bộ nhớ đệm: " + formatByteSize(b.totalBytes()) + " (" + b.fileCount + " tệp)\n"
                    + "• Ảnh: " + formatByteSize(b.imageBytes) + "\n"
                    + "• Video: " + formatByteSize(b.videoBytes) + "\n"
                    + "• Thoại: " + formatByteSize(b.voiceBytes) + "\n"
                    + "• Sticker/GIF: " + formatByteSize(b.stickerBytes) + "\n"
                    + "• Khác: " + formatByteSize(b.otherBytes);
        }
        return "Total cache: " + formatByteSize(b.totalBytes()) + " (" + b.fileCount + " files)\n"
                + "• Images: " + formatByteSize(b.imageBytes) + "\n"
                + "• Videos: " + formatByteSize(b.videoBytes) + "\n"
                + "• Voice: " + formatByteSize(b.voiceBytes) + "\n"
                + "• Stickers/GIFs: " + formatByteSize(b.stickerBytes) + "\n"
                + "• Other: " + formatByteSize(b.otherBytes);
    }

    // ── 9. High-Contrast Chat Timestamps ────────────────────────────────────

    public static boolean isHighContrastTimestampsEnabled(Context ctx) {
        return ctx != null && ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_HIGH_CONTRAST_TIMESTAMPS, false);
    }

    public static boolean isTimestampCandidate(String resName, CharSequence text) {
        if (resName != null && (resName.contains("timestamp") || resName.contains("time_header")
                || resName.contains("chat_time") || resName.contains("date_divider"))) {
            return true;
        }
        if (text == null) return false;
        String s = text.toString().trim();
        return s.length() >= 4 && s.length() <= 16 && TIMESTAMP_PATTERN.matcher(s).matches();
    }

    // ── 10. Mini Chat Bounds & Rotation Guard ───────────────────────────────

    public static boolean isMiniChatBoundsGuardEnabled(Context ctx) {
        return ctx == null || ZaxorPrefs.bool(ctx, ZaxorPrefs.WAVE_V_MINICHAT_BOUNDS_GUARD, true);
    }

    /**
     * Clamps floating Mini Chat coordinates inside current screen dimensions so portrait/landscape
     * rotation or foldable hinge resizes never push the bubble off-screen.
     */
    public static int[] clampOverlayCoordinates(
            int x,
            int y,
            int width,
            int height,
            int displayW,
            int displayH,
            int minVisiblePx
    ) {
        if (displayW <= 0 || displayH <= 0) return new int[]{x, y};
        if (width == ViewGroup.LayoutParams.MATCH_PARENT || height == ViewGroup.LayoutParams.MATCH_PARENT) {
            return new int[]{x, y};
        }
        int visibleMin = Math.max(24, Math.min(minVisiblePx, Math.min(displayW, displayH) / 2));
        int effW = width > 0 ? width : visibleMin;
        int effH = height > 0 ? height : visibleMin;
        int minX = -(effW / 2);
        int maxX = Math.max(minX, displayW - visibleMin);
        int minY = 0;
        int maxY = Math.max(0, displayH - Math.min(effH, visibleMin));
        return new int[]{
                Math.max(minX, Math.min(x, maxX)),
                Math.max(minY, Math.min(y, maxY))
        };
    }

    // ── Live Activity Sweep (Compact Sticker Bar, High-Contrast Timestamps, Call HUD, Drafts) ──

    private static void onActivityResumedInternal(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        Window window = activity.getWindow();
        if (window == null || window.getDecorView() == null) return;
        final View decor = window.getDecorView();
        final String actName = activity.getClass().getName().toLowerCase(Locale.ROOT);
        final boolean isCallActivity = actName.contains("call") || actName.contains("voip");
        final boolean hudOn = isCallActivity && isCallNetworkHudEnabled(activity);
        final boolean compactSticker = isCompactStickerBarEnabled(activity);
        final boolean hiContrast = isHighContrastTimestampsEnabled(activity);
        final boolean restoreDraft = isAutoSaveDraftsEnabled(activity);
        final boolean darkMode = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        final float density = activity.getResources().getDisplayMetrics().density;

        decor.post(() -> {
            try {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                syncCallNetworkHud(activity, decor, hudOn, density);
                if (compactSticker || hiContrast || !SAVED_STICKER_BAR_HEIGHTS.isEmpty()
                        || !SAVED_TIMESTAMP_STYLES.isEmpty()) {
                    sweepViews(decor, compactSticker, hiContrast, darkMode, density, new int[]{0});
                }
                if (restoreDraft) {
                    EditText composer = findComposerEditText(decor, new int[]{0});
                    if (composer != null && TextUtils.isEmpty(composer.getText())) {
                        String key = activity.getClass().getName() + "#" + String.valueOf(activity.getTitle());
                        String saved = getDraft(key);
                        if (saved != null && !saved.isEmpty()) {
                            composer.setText(saved);
                            composer.setSelection(saved.length());
                            Hits.autoSaveChatDrafts();
                        }
                    }
                }
            } catch (Throwable failure) {
                ZaxorLog.swallowedOnce(Patch.HIGH_CONTRAST_CHAT_TIMESTAMPS, TAG, "activity sweep skipped", failure);
            }
        });
    }

    private static void syncCallNetworkHud(Activity activity, View decor, boolean show, float density) {
        TextView existing = CALL_HUD_VIEWS.get(activity);
        if (!show) {
            if (existing != null && existing.getParent() instanceof ViewGroup) {
                ((ViewGroup) existing.getParent()).removeView(existing);
            }
            CALL_HUD_VIEWS.remove(activity);
            return;
        }
        if (!(decor instanceof ViewGroup)) return;
        ViewGroup root = (ViewGroup) decor;
        if (existing == null) {
            TextView pill = new TextView(activity);
            pill.setTag(CALL_HUD_TAG);
            pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            pill.setTextColor(0xFFF8FAFC);
            int padH = Math.round(10f * density);
            int padV = Math.round(4f * density);
            pill.setPadding(padH, padV, padH, padV);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xB30F172A);
            bg.setCornerRadius(14f * density);
            bg.setStroke(Math.max(1, Math.round(density)), 0x6638BDF8);
            pill.setBackground(bg);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.END
            );
            lp.topMargin = Math.round(44f * density);
            lp.rightMargin = Math.round(12f * density);
            root.addView(pill, lp);
            CALL_HUD_VIEWS.put(activity, pill);
            existing = pill;
            Hits.callNetworkQualityHud();
        }
        existing.setText(buildLiveNetworkLabel(activity));
    }

    private static void sweepViews(
            View node,
            boolean compactSticker,
            boolean hiContrast,
            boolean darkMode,
            float density,
            int[] visited
    ) {
        if (node == null || visited[0] >= MAX_SWEEP_NODES) return;
        visited[0]++;

        String resName = safeResName(node);
        if (resName.contains("sticker_suggest") || resName.contains("sticker_bar")
                || SAVED_STICKER_BAR_HEIGHTS.containsKey(node)) {
            ViewGroup.LayoutParams lp = node.getLayoutParams();
            if (lp != null) {
                if (compactSticker) {
                    if (!SAVED_STICKER_BAR_HEIGHTS.containsKey(node)) {
                        SAVED_STICKER_BAR_HEIGHTS.put(node, lp.height);
                    }
                    int compactH = computeCompactTrayHeightPx(lp.height, density, true);
                    if (compactH > 0 && compactH != lp.height) {
                        lp.height = compactH;
                        node.setLayoutParams(lp);
                        Hits.compactStickerPickerBar();
                    }
                } else {
                    Integer savedH = SAVED_STICKER_BAR_HEIGHTS.remove(node);
                    if (savedH != null && lp.height != savedH) {
                        lp.height = savedH;
                        node.setLayoutParams(lp);
                    }
                }
            }
        }

        if (node instanceof TextView) {
            TextView tv = (TextView) node;
            if (SAVED_TIMESTAMP_STYLES.containsKey(tv) || isTimestampCandidate(resName, tv.getText())) {
                if (hiContrast) {
                    if (!SAVED_TIMESTAMP_STYLES.containsKey(tv)) {
                        SAVED_TIMESTAMP_STYLES.put(tv, new SavedTimestampStyle(tv.getCurrentTextColor(), tv.getAlpha()));
                    }
                    tv.setAlpha(1.0f);
                    tv.setTextColor(darkMode ? 0xFFE2E8F0 : 0xFF1E293B);
                    Hits.highContrastChatTimestamps();
                } else {
                    SavedTimestampStyle saved = SAVED_TIMESTAMP_STYLES.remove(tv);
                    if (saved != null) {
                        tv.setTextColor(saved.color);
                        tv.setAlpha(saved.alpha);
                    }
                }
            }
        }

        if (node instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) node;
            for (int i = 0; i < vg.getChildCount() && visited[0] < MAX_SWEEP_NODES; i++) {
                sweepViews(vg.getChildAt(i), compactSticker, hiContrast, darkMode, density, visited);
            }
        }
    }

    private static String safeResName(View view) {
        int id = view.getId();
        if (id == View.NO_ID || id <= 0) return "";
        try {
            return view.getResources().getResourceEntryName(id).toLowerCase(Locale.ROOT);
        } catch (Throwable ignored) {
            return "";
        }
    }

    static void clearTestState() {
        DESTRUCTIVE_LAST_TAP.clear();
        CHAT_DRAFTS.clear();
        SAVED_STICKER_BAR_HEIGHTS.clear();
        SAVED_TIMESTAMP_STYLES.clear();
        CALL_HUD_VIEWS.clear();
        lastNonDefaultVoiceSpeed = 1.0f;
    }
}
