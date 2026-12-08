// extensions/spotify/src/main/java/app/zaxor/extension/spotify/ui/SpotifyWaveVHelpers.java
// Java / Android API 26+ / Unified Wave V Helpers for 6 Policy-Clean Spotify X0R Features
// Zero DRM, zero ad-bypass, zero Premium spoofing, zero hardcoded obfuscated class names.

package app.zaxor.extension.spotify.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import app.zaxor.extension.spotify.SpotifyI18n;
import app.zaxor.extension.spotify.SpotifyLogger;
import app.zaxor.extension.spotify.SpotifySettings;
import app.zaxor.extension.spotify.SpotifySettingsActivity;
import app.zaxor.extension.spotify.playback.SpotifyEsperanto;
import app.zaxor.extension.spotify.playback.SpotifyPlaybackExtras;
import app.zaxor.extension.spotify.playback.SpotifyPlayerBridge;

@SuppressWarnings("unused")
public final class SpotifyWaveVHelpers {

    public static final String KEY_PINNED_HOME_SHORTCUTS = "sp_wavev_pinned_shortcuts";
    public static final String KEY_QUEUE_SNAPSHOT_JSON = "sp_wavev_queue_snapshot_v1";

    public static final long GENTLE_FADE_WINDOW_MS = 15_000L;
    public static final long LEGACY_FADE_WINDOW_MS = 30_000L;
    public static final long BT_AUTO_RESUME_GUARD_WINDOW_MS = 6_000L;
    public static final double WCAG_AA_CONTRAST_RATIO = 4.5;

    private static final String TAG_HC_NPV_SCRIM = "zaxor_spotify_wavev_hc_scrim";
    private static final int MAX_PINNED_SHORTCUTS = 8;
    private static final int MAX_HISTORY_ENTRIES = 100;
    private static final int MAX_QUEUE_ITEMS = 200;
    private static final int TYPE_BLE_SPEAKER_CONST = 27; // API 31 constant value (API 26 compile/runtime safe)

    private static final Object LOCK = new Object();

    // Reflection caches for subtype-preserving list copies & R8-safe text scanning
    private static final ConcurrentHashMap<Class<?>, Method> MUTABLE_COPY_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<Class<?>, Field[]> FIELDS_CACHE = new ConcurrentHashMap<>();
    private static final Method NO_COPY_SENTINEL;
    static {
        Method m = null;
        try {
            m = Object.class.getMethod("toString");
        } catch (NoSuchMethodException ignored) { }
        NO_COPY_SENTINEL = m;
    }

    // Metered network test override (null in production)
    private static volatile Boolean meteredOverrideForTests;

    // Queue & tracklist snapshot state
    public static final class SnapshotTrack {
        public final String uri;
        public final String title;
        public final String artist;
        public final long durationMs;
        public final long capturedAtMs;

        public SnapshotTrack(String uri, String title, String artist, long durationMs, long capturedAtMs) {
            this.uri = sanitizeText(uri, 160);
            this.title = sanitizeText(title, 160);
            this.artist = sanitizeText(artist, 120);
            this.durationMs = Math.max(0L, durationMs);
            this.capturedAtMs = Math.max(0L, capturedAtMs);
        }
    }

    private static SnapshotTrack lastActiveTrack;
    private static String lastRecordedUid;
    private static final List<SnapshotTrack> LATEST_QUEUE = new ArrayList<>();
    private static final ArrayDeque<SnapshotTrack> SESSION_HISTORY = new ArrayDeque<>(MAX_HISTORY_ENTRIES);

    // Bluetooth auto-resume guard state
    private static volatile boolean btWatcherRegistered;
    private static volatile long btGuardUntilMs;
    private static volatile boolean wasPausedBeforeBtConnect = true;

    private SpotifyWaveVHelpers() { }

    // =========================================================================
    // 1. PIN_HOME_SHORTCUTS (Structural list reordering — zero obfuscated names, zero ad touching)
    // =========================================================================

    public static final class PinnedShortcut {
        public final String uriOrKey;
        public final String label;

        public PinnedShortcut(String uriOrKey, String label) {
            this.uriOrKey = uriOrKey;
            this.label = label;
        }
    }

    public static List<PinnedShortcut> getPinnedHomeShortcuts() {
        List<PinnedShortcut> out = new ArrayList<>();
        String raw = SpotifySettings.getString(KEY_PINNED_HOME_SHORTCUTS, "");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            int limit = Math.min(arr.length(), MAX_PINNED_SHORTCUTS);
            for (int i = 0; i < limit; i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;
                String key = sanitizeText(obj.optString("key", ""), 160);
                String lbl = sanitizeText(obj.optString("label", ""), 100);
                if (!key.isEmpty()) {
                    out.add(new PinnedShortcut(key, lbl));
                }
            }
        } catch (Throwable ignored) { }
        return out;
    }

    public static boolean pinHomeShortcut(String uriOrKey, String label) {
        if (!SpotifySettings.isActive("pin_home_shortcuts")) return false;
        String cleanKey = sanitizeText(uriOrKey, 160);
        if (cleanKey.isEmpty()) return false;
        String cleanLabel = sanitizeText(label, 100);
        List<PinnedShortcut> cur = getPinnedHomeShortcuts();
        for (int i = 0; i < cur.size(); i++) {
            if (cur.get(i).uriOrKey.equalsIgnoreCase(cleanKey)) {
                cur.remove(i);
                break;
            }
        }
        cur.add(0, new PinnedShortcut(cleanKey, cleanLabel));
        while (cur.size() > MAX_PINNED_SHORTCUTS) {
            cur.remove(cur.size() - 1);
        }
        return savePinnedShortcuts(cur);
    }

    public static boolean unpinHomeShortcut(String uriOrKey) {
        String cleanKey = sanitizeText(uriOrKey, 160);
        if (cleanKey.isEmpty()) return false;
        List<PinnedShortcut> cur = getPinnedHomeShortcuts();
        boolean removed = false;
        for (int i = cur.size() - 1; i >= 0; i--) {
            if (cur.get(i).uriOrKey.equalsIgnoreCase(cleanKey)) {
                cur.remove(i);
                removed = true;
            }
        }
        if (removed) savePinnedShortcuts(cur);
        return removed;
    }

    private static boolean savePinnedShortcuts(List<PinnedShortcut> list) {
        try {
            JSONArray arr = new JSONArray();
            for (PinnedShortcut ps : list) {
                JSONObject o = new JSONObject();
                o.put("key", ps.uriOrKey);
                o.put("label", ps.label);
                arr.put(o);
            }
            SpotifySettings.putString(KEY_PINNED_HOME_SHORTCUTS, arr.toString());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final class ShortcutScan {
        boolean hasAd;
        final List<String> tokens = new ArrayList<>();
        int visited;
    }

    private static void collectItemTokens(
            Object obj, int depth, IdentityHashMap<Object, Boolean> seen, ShortcutScan out) {
        if (obj == null || out.hasAd || out.visited >= 48) return;
        if (obj instanceof String) {
            String s = ((String) obj).trim();
            if (s.isEmpty()) return;
            String lower = s.toLowerCase(Locale.ROOT);
            if (lower.contains("brand_ad") || lower.contains("display_ad")
                    || lower.contains("sponsored") || lower.contains("sponsorship")
                    || lower.contains("spotify:ad:")) {
                out.hasAd = true;
                return;
            }
            out.tokens.add(lower);
            return;
        }
        if (depth > 3 || obj instanceof Number || obj instanceof Boolean || obj instanceof Enum<?>) return;
        String simpleName = obj.getClass().getSimpleName();
        if (simpleName.contains("BrandAd") || simpleName.contains("DisplayAd")
                || simpleName.contains("Sponsored") || simpleName.endsWith("Ad")) {
            out.hasAd = true;
            return;
        }
        if (seen.put(obj, Boolean.TRUE) != null) return;
        out.visited++;
        if (obj instanceof Iterable<?>) {
            int n = 0;
            for (Object elem : (Iterable<?>) obj) {
                if (++n > 12 || out.hasAd || out.visited >= 48) break;
                collectItemTokens(elem, depth + 1, seen, out);
            }
            return;
        }
        for (Field f : getCachedFields(obj.getClass())) {
            if (out.hasAd || out.visited >= 48) break;
            try {
                collectItemTokens(f.get(obj), depth + 1, seen, out);
            } catch (Throwable ignored) { }
        }
    }

    private static int matchPinnedIndex(Object item, List<PinnedShortcut> pins) {
        if (item == null || pins.isEmpty()) return -1;
        ShortcutScan scan = new ShortcutScan();
        collectItemTokens(item, 0, new IdentityHashMap<>(), scan);
        if (scan.hasAd) return -1; // strict ad guard: never reorder ad items
        if (scan.tokens.isEmpty()) {
            String ts = item.toString();
            if (ts != null) {
                String lower = ts.toLowerCase(Locale.ROOT);
                if (lower.contains("brand_ad") || lower.contains("sponsored") || lower.contains("spotify:ad:")) {
                    return -1;
                }
                scan.tokens.add(lower);
            }
        }
        for (int pIdx = 0; pIdx < pins.size(); pIdx++) {
            String keyLower = pins.get(pIdx).uriOrKey.toLowerCase(Locale.ROOT);
            String labelLower = pins.get(pIdx).label.toLowerCase(Locale.ROOT);
            for (String tok : scan.tokens) {
                if (tok.contains(keyLower) || (!labelLower.isEmpty() && tok.contains(labelLower))) {
                    return pIdx;
                }
            }
        }
        return -1;
    }

    /**
     * Reorders Home shortcuts or sections so user-pinned items appear first in pin order while
     * preserving concrete ProtobufList subtypes and strictly leaving ad placements untouched.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static List<?> reorderPinnedHomeItems(List<?> items) {
        if (items == null || items.size() <= 1 || !SpotifySettings.isActive("pin_home_shortcuts")) {
            return items;
        }
        List<PinnedShortcut> pins = getPinnedHomeShortcuts();
        if (pins.isEmpty()) return items;

        Map<Integer, List<Object>> pinnedBuckets = new LinkedHashMap<>();
        List<Object> rest = new ArrayList<>(items.size());
        boolean anyPinned = false;
        for (Object item : items) {
            int pIdx = matchPinnedIndex(item, pins);
            if (pIdx >= 0) {
                anyPinned = true;
                List<Object> bucket = pinnedBuckets.get(pIdx);
                if (bucket == null) {
                    bucket = new ArrayList<>();
                    pinnedBuckets.put(pIdx, bucket);
                }
                bucket.add(item);
            } else {
                rest.add(item);
            }
        }
        if (!anyPinned) return items;

        List<Object> reordered = new ArrayList<>(items.size());
        for (int i = 0; i < pins.size(); i++) {
            List<Object> bucket = pinnedBuckets.get(i);
            if (bucket != null) reordered.addAll(bucket);
        }
        reordered.addAll(rest);

        // Check if order actually changed
        boolean changed = false;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i) != reordered.get(i)) {
                changed = true;
                break;
            }
        }
        if (!changed) return items;

        try {
            Method copyMethod = findMutableCopyMethod(items.getClass());
            if (copyMethod != null) {
                Object copy = copyMethod.invoke(items, Math.max(items.size(), reordered.size()));
                if (copy instanceof List && copy != items && items.getClass().isInstance(copy)) {
                    List listCopy = (List) copy;
                    listCopy.clear();
                    listCopy.addAll(reordered);
                    return listCopy;
                }
            }
        } catch (Throwable ignored) {
            return items;
        }
        return items.getClass() == ArrayList.class ? reordered : items;
    }

    // =========================================================================
    // 2. METERED_DATA_ARTWORK_GUARD
    // =========================================================================

    public static void setMeteredOverrideForTests(Boolean metered) {
        meteredOverrideForTests = metered;
    }

    public static boolean isActiveNetworkMetered(Context ctx) {
        Boolean ov = meteredOverrideForTests;
        if (ov != null) return ov;
        if (ctx == null) return false;
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.isActiveNetworkMetered();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean shouldThrottleArtworkOnMetered(Context ctx) {
        return SpotifySettings.isActive("metered_data_artwork_guard") && isActiveNetworkMetered(ctx);
    }

    public static boolean shouldBlockMeteredCanvas(Context ctx) {
        return shouldThrottleArtworkOnMetered(ctx);
    }

    /** Downsamples hi-res cover decodes (inSampleSize >= 2) when on metered cellular data. */
    public static boolean applyMeteredDecodeOptions(BitmapFactory.Options opts, Context ctx) {
        if (opts == null || opts.inJustDecodeBounds) return false;
        if (!shouldThrottleArtworkOnMetered(ctx)) return false;
        if (opts.inSampleSize < 2) {
            opts.inSampleSize = 2;
        }
        return true;
    }

    public static BitmapFactory.Options buildMeteredOptionsIfNeeded(Context ctx) {
        if (!shouldThrottleArtworkOnMetered(ctx)) return null;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = 2;
        return opts;
    }

    // =========================================================================
    // 3. SLEEP_TIMER_GENTLE_FADEOUT (15-second cosine volume ramp + clean restore)
    // =========================================================================

    public static long getEffectiveFadeWindowMs() {
        return SpotifySettings.isActive("sleep_timer_gentle_fadeout")
                ? GENTLE_FADE_WINDOW_MS
                : LEGACY_FADE_WINDOW_MS;
    }

    /**
     * Smooth 15-second cosine volume gain curve when SLEEP_TIMER_GENTLE_FADEOUT is active:
     * gain(t) = 0.5 * (1 + cos(pi * progress)), monotonically transitioning 1.0 -> 0.0.
     * Falls back cleanly to linear 30s curve when feature is OFF.
     */
    public static float computeGentleCosineGain(long remainingMs) {
        if (remainingMs <= 0L) return 0.0f;
        if (!SpotifySettings.isActive("sleep_timer_gentle_fadeout")) {
            if (remainingMs >= LEGACY_FADE_WINDOW_MS) return 1.0f;
            return Math.max(0.0f, Math.min(1.0f, remainingMs / (float) LEGACY_FADE_WINDOW_MS));
        }
        if (remainingMs >= GENTLE_FADE_WINDOW_MS) return 1.0f;
        double progress = 1.0 - (remainingMs / (double) GENTLE_FADE_WINDOW_MS);
        double cosineGain = 0.5 * (1.0 + Math.cos(Math.PI * progress));
        return (float) Math.max(0.0, Math.min(1.0, cosineGain));
    }

    public static int computeFadeTargetVolume(int originalVolume, long remainingMs) {
        if (originalVolume <= 0) return 0;
        float gain = computeGentleCosineGain(remainingMs);
        return Math.max(0, Math.min(originalVolume, Math.round(originalVolume * gain)));
    }

    // =========================================================================
    // 4. QUEUE_SNAPSHOT_EXPORT (Local sanitized JSON & plain-text tracklist backup)
    // =========================================================================

    public static void onPlayerState(SpotifyEsperanto.PlayerState state) {
        if (state == null) return;
        recordPlayerStateForSnapshot(state);
        onPlayerStateForBluetoothGuard(state, nowElapsedMs());
    }

    public static int recordPlayerStateForSnapshot(SpotifyEsperanto.PlayerState state) {
        if (state == null || state.advertisement || !SpotifySettings.isActive("queue_snapshot_export")) {
            return 0;
        }
        long now = System.currentTimeMillis();
        synchronized (LOCK) {
            if (state.trackUri != null && !state.trackUri.isEmpty()) {
                SnapshotTrack cur = new SnapshotTrack(
                        state.trackUri,
                        state.trackTitle != null ? state.trackTitle : state.trackUri,
                        state.artistName != null ? state.artistName : "",
                        state.durationMs,
                        now);
                lastActiveTrack = cur;
                String dedupeKey = state.trackUid != null ? state.trackUid : state.trackUri;
                if (!dedupeKey.equals(lastRecordedUid)) {
                    lastRecordedUid = dedupeKey;
                    if (SESSION_HISTORY.size() >= MAX_HISTORY_ENTRIES) {
                        SESSION_HISTORY.removeLast();
                    }
                    SESSION_HISTORY.addFirst(cur);
                }
            }
            if (state.next != null && !state.next.isEmpty()) {
                LATEST_QUEUE.clear();
                for (SpotifyEsperanto.QueuedTrack q : state.next) {
                    if (LATEST_QUEUE.size() >= MAX_QUEUE_ITEMS) break;
                    if (q == null || q.uri == null || "spotify:delimiter".equals(q.uri)) break;
                    if (q.uri.startsWith("spotify:ad:")) continue;
                    LATEST_QUEUE.add(new SnapshotTrack(q.uri, q.uri, "", q.durationMs, now));
                }
            }
            persistSnapshotLocked();
            return (lastActiveTrack != null ? 1 : 0) + LATEST_QUEUE.size();
        }
    }

    public static String exportQueueSnapshotJson() {
        if (!SpotifySettings.isActive("queue_snapshot_export")) {
            return "";
        }
        synchronized (LOCK) {
            String json = buildSnapshotJsonLocked();
            if (!json.isEmpty()) return json;
            return SpotifySettings.getString(KEY_QUEUE_SNAPSHOT_JSON, "");
        }
    }

    public static String exportQueueSnapshotText() {
        if (!SpotifySettings.isActive("queue_snapshot_export")) {
            return "";
        }
        synchronized (LOCK) {
            StringBuilder sb = new StringBuilder("# Spotify X0R Queue Snapshot\n");
            if (lastActiveTrack != null) {
                sb.append("Now Playing: ").append(formatSnapshotLine(lastActiveTrack)).append('\n');
            }
            if (!LATEST_QUEUE.isEmpty()) {
                sb.append("\nUp Next (").append(LATEST_QUEUE.size()).append("):\n");
                for (int i = 0; i < LATEST_QUEUE.size(); i++) {
                    sb.append(i + 1).append(". ").append(formatSnapshotLine(LATEST_QUEUE.get(i))).append('\n');
                }
            }
            if (!SESSION_HISTORY.isEmpty()) {
                sb.append("\nSession History (").append(SESSION_HISTORY.size()).append("):\n");
                int idx = 1;
                for (SnapshotTrack t : SESSION_HISTORY) {
                    sb.append(idx++).append(". ").append(formatSnapshotLine(t)).append('\n');
                }
            }
            return sb.toString().trim();
        }
    }

    public static void clearQueueSnapshot() {
        synchronized (LOCK) {
            lastActiveTrack = null;
            lastRecordedUid = null;
            LATEST_QUEUE.clear();
            SESSION_HISTORY.clear();
            SpotifySettings.putString(KEY_QUEUE_SNAPSHOT_JSON, "");
        }
    }

    private static void persistSnapshotLocked() {
        String json = buildSnapshotJsonLocked();
        if (!json.isEmpty() && json.length() <= 131_072) {
            SpotifySettings.putString(KEY_QUEUE_SNAPSHOT_JSON, json);
        }
    }

    private static String buildSnapshotJsonLocked() {
        try {
            JSONObject root = new JSONObject();
            root.put("schema", "zaxor-spotify-queue-snapshot-v1");
            root.put("capturedAtMs", System.currentTimeMillis());
            if (lastActiveTrack != null) {
                root.put("current", trackToJson(lastActiveTrack));
            }
            JSONArray qArr = new JSONArray();
            for (SnapshotTrack t : LATEST_QUEUE) qArr.put(trackToJson(t));
            root.put("queue", qArr);
            JSONArray hArr = new JSONArray();
            for (SnapshotTrack t : SESSION_HISTORY) hArr.put(trackToJson(t));
            root.put("history", hArr);
            return root.toString(2);
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static JSONObject trackToJson(SnapshotTrack t) throws Exception {
        JSONObject o = new JSONObject();
        o.put("uri", t.uri);
        o.put("title", t.title);
        if (!t.artist.isEmpty()) o.put("artist", t.artist);
        if (t.durationMs > 0L) o.put("durationMs", t.durationMs);
        return o;
    }

    private static String formatSnapshotLine(SnapshotTrack t) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.title.isEmpty() ? t.uri : t.title);
        if (!t.artist.isEmpty()) sb.append(" — ").append(t.artist);
        if (t.durationMs > 0L) {
            long sec = t.durationMs / 1000L;
            sb.append(String.format(Locale.US, " (%d:%02d)", sec / 60L, sec % 60L));
        }
        return sb.toString();
    }

    // =========================================================================
    // 5. HIGH_CONTRAST_NOW_PLAYING (WCAG AA >= 4.5:1 backdrop darkening + adaptive scrim)
    // =========================================================================

    public static double relativeLuminance(int argb) {
        double r = linearizeChannel(((argb >>> 16) & 0xFF) / 255.0);
        double g = linearizeChannel(((argb >>> 8) & 0xFF) / 255.0);
        double b = linearizeChannel((argb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearizeChannel(double c) {
        return c <= 0.03928 ? (c / 12.92) : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static double contrastRatio(int fgArgb, int bgArgb) {
        double l1 = relativeLuminance(fgArgb);
        double l2 = relativeLuminance(bgArgb);
        double hi = Math.max(l1, l2);
        double lo = Math.min(l1, l2);
        return (hi + 0.05) / (lo + 0.05);
    }

    /**
     * Ensures white Now Playing controls achieve >= 4.5:1 (WCAG AA) contrast over any album backdrop.
     * Returns originalColor untouched when HIGH_CONTRAST_NOW_PLAYING is OFF.
     */
    public static int ensureWcagAaBackdropColor(int originalColor) {
        if (!SpotifySettings.isActive("high_contrast_now_playing")) {
            return originalColor;
        }
        int opaque = originalColor | 0xFF000000;
        if (contrastRatio(0xFFFFFFFF, opaque) >= WCAG_AA_CONTRAST_RATIO) {
            return originalColor;
        }
        int r = (opaque >>> 16) & 0xFF;
        int g = (opaque >>> 8) & 0xFF;
        int b = opaque & 0xFF;
        int alpha = (originalColor >>> 24) & 0xFF;
        if (alpha == 0) alpha = 0xFF;
        for (int step = 1; step <= 16; step++) {
            double scale = 1.0 - (step / 16.0);
            int nr = Math.max(12, (int) Math.round(r * scale));
            int ng = Math.max(14, (int) Math.round(g * scale));
            int nb = Math.max(14, (int) Math.round(b * scale));
            int candidate = (0xFF << 24) | (nr << 16) | (ng << 8) | nb;
            if (contrastRatio(0xFFFFFFFF, candidate) >= WCAG_AA_CONTRAST_RATIO) {
                return (alpha << 24) | (nr << 16) | (ng << 8) | nb;
            }
        }
        return (alpha << 24) | 0x0E1110;
    }

    /** Attaches or cleanly removes a touch-passthrough WCAG AA bottom contrast scrim behind Now Playing controls. */
    public static void applyHighContrastNowPlayingScrim(Activity activity) {
        if (activity == null || activity.isFinishing() || activity instanceof SpotifySettingsActivity) return;
        Window w = activity.getWindow();
        if (w == null) return;
        View decor = w.getDecorView();
        if (!(decor instanceof FrameLayout)) return;
        FrameLayout fl = (FrameLayout) decor;
        View existing = fl.findViewWithTag(TAG_HC_NPV_SCRIM);
        boolean active = SpotifySettings.isActive("high_contrast_now_playing");
        if (!active) {
            if (existing != null) fl.removeView(existing);
            return;
        }
        if (existing != null) return;
        try {
            DisplayMetrics dm = activity.getResources().getDisplayMetrics();
            int scrimH = dm != null && dm.heightPixels > 0 ? Math.round(dm.heightPixels * 0.36f) : 420;
            View scrim = new View(activity);
            scrim.setTag(TAG_HC_NPV_SCRIM);
            scrim.setClickable(false);
            scrim.setFocusable(false);
            scrim.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            GradientDrawable grad = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[] { 0x00000000, 0x8C000000, 0xCC000000 });
            scrim.setBackground(grad);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, scrimH, Gravity.BOTTOM);
            fl.addView(scrim, lp);
        } catch (Throwable ignored) { }
    }

    // =========================================================================
    // 6. BLUETOOTH_AUTO_RESUME_GUARD (Zero-permission API 26+ AudioDeviceCallback)
    // =========================================================================

    public static void registerBluetoothAudioWatcher(Context ctx) {
        if (ctx == null || btWatcherRegistered) return;
        synchronized (LOCK) {
            if (btWatcherRegistered) return;
            try {
                Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
                AudioManager am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
                if (am == null) return;
                am.registerAudioDeviceCallback(new AudioDeviceCallback() {
                    @Override
                    public void onAudioDevicesAdded(AudioDeviceInfo[] addedDevices) {
                        if (addedDevices == null) return;
                        for (AudioDeviceInfo dev : addedDevices) {
                            if (dev != null && isBluetoothAudioOutput(dev.getType())) {
                                onBluetoothDeviceConnected(nowElapsedMs());
                                break;
                            }
                        }
                    }
                }, new Handler(Looper.getMainLooper()));
                btWatcherRegistered = true;
            } catch (Throwable ignored) { }
        }
    }

    public static boolean isBluetoothAudioOutput(int deviceType) {
        return deviceType == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                || deviceType == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                || deviceType == AudioDeviceInfo.TYPE_BLE_HEADSET
                || deviceType == TYPE_BLE_SPEAKER_CONST;
    }

    /** Arms the short suppression window when Bluetooth connects while playback was idle/paused. */
    public static boolean onBluetoothDeviceConnected(long nowMs) {
        if (!SpotifySettings.isActive("bluetooth_auto_resume_guard")) {
            btGuardUntilMs = 0L;
            return false;
        }
        SpotifyEsperanto.PlayerState st = SpotifyPlayerBridge.lastState();
        boolean currentlyPaused = (st == null) || st.paused || wasPausedBeforeBtConnect;
        if (!currentlyPaused) {
            return false;
        }
        btGuardUntilMs = Math.max(0L, nowMs) + BT_AUTO_RESUME_GUARD_WINDOW_MS;
        SpotifyLogger.info("Bluetooth auto-resume guard armed for 6s after BT connect");
        return true;
    }

    /** Clears guard immediately when user explicitly presses Play. */
    public static void markUserPlayIntent() {
        btGuardUntilMs = 0L;
        wasPausedBeforeBtConnect = false;
    }

    public static boolean isBluetoothGuardArmed(long nowMs) {
        return SpotifySettings.isActive("bluetooth_auto_resume_guard")
                && btGuardUntilMs > 0L
                && nowMs <= btGuardUntilMs;
    }

    public static boolean shouldSuppressBluetoothResumeKey(KeyEvent event) {
        return shouldSuppressBluetoothResumeKey(event, nowElapsedMs());
    }

    public static boolean shouldSuppressBluetoothResumeKey(KeyEvent event, long nowMs) {
        if (event == null) return false;
        return shouldSuppressBluetoothResumeKeyCode(event.getKeyCode(), event.getDeviceId(), nowMs);
    }

    public static boolean shouldSuppressBluetoothResumeKeyCode(int keyCode, int deviceId, long nowMs) {
        if (!isBluetoothGuardArmed(nowMs)) return false;
        if (keyCode != KeyEvent.KEYCODE_MEDIA_PLAY && keyCode != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
            return false;
        }
        if (deviceId == KeyCharacterMap.VIRTUAL_KEYBOARD) {
            markUserPlayIntent();
            return false;
        }
        SpotifyLogger.info("Suppressed Bluetooth auto-resume key burst (" + keyCode + ")");
        return true;
    }

    /** Evaluates Esperanto playback transition right after BT connect; pauses unwanted auto-resume once. */
    public static boolean onPlayerStateForBluetoothGuard(SpotifyEsperanto.PlayerState state, long nowMs) {
        if (state == null) return false;
        if (!SpotifySettings.isActive("bluetooth_auto_resume_guard")) {
            btGuardUntilMs = 0L;
            wasPausedBeforeBtConnect = state.paused;
            return false;
        }
        if (isBluetoothGuardArmed(nowMs) && !state.paused && !state.advertisement) {
            btGuardUntilMs = 0L; // disarm after blocking the burst so manual Play works immediately
            wasPausedBeforeBtConnect = true;
            SpotifyPlaybackExtras.pausePlayback(SpotifySettings.getAppContext());
            SpotifyLogger.info("Bluetooth auto-resume guard paused unsolicited playback burst");
            return true;
        }
        wasPausedBeforeBtConnect = state.paused;
        return false;
    }

    // =========================================================================
    // Interactive Quick Modal for Spotify X0R Hub (Pinned Shortcuts & Queue Snapshot)
    // =========================================================================

    public static void showWaveVDialog(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        float d = activity.getResources().getDisplayMetrics().density;
        int pad = Math.round(16 * d);
        body.setPadding(pad, Math.round(10 * d), pad, Math.round(10 * d));

        TextView pinHeader = new TextView(activity);
        pinHeader.setText(SpotifyI18n.t("Pinned Home Shortcuts (" + getPinnedHomeShortcuts().size() + "/8)",
                "Lối tắt Trang chủ đã ghim (" + getPinnedHomeShortcuts().size() + "/8)"));
        pinHeader.setTextColor(0xFF1ED760);
        body.addView(pinHeader);

        EditText pinInput = new EditText(activity);
        pinInput.setHint(SpotifyI18n.t("Playlist / Artist name or spotify:uri", "Tên Playlist / Nghệ sĩ hoặc spotify:uri"));
        pinInput.setTextColor(0xFFFFFFFF);
        pinInput.setHintTextColor(0xFF9CB0A5);
        body.addView(pinInput);

        AlertDialog dlg = new AlertDialog.Builder(activity, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(SpotifyI18n.t("Pinned Shortcuts & Queue Snapshot", "Ghim Trang chủ & Ảnh chụp Hàng đợi"))
                .setView(body)
                .setPositiveButton(SpotifyI18n.t("Pin Shortcut", "Ghim lối tắt"), (di, which) -> {
                    String val = pinInput.getText().toString().trim();
                    if (!val.isEmpty()) {
                        boolean ok = pinHomeShortcut(val, val);
                        Toast.makeText(activity, ok
                                ? SpotifyI18n.t("Pinned: " + val, "Đã ghim: " + val)
                                : SpotifyI18n.t("Enable 'Pin custom shortcuts on Home' first",
                                        "Hãy bật 'Ghim lối tắt tùy chỉnh' trước"), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNeutralButton(SpotifyI18n.t("Copy Queue Backup", "Chép ảnh chụp Hàng đợi"), (di, which) -> {
                    String text = exportQueueSnapshotText();
                    if (text.isEmpty()) {
                        Toast.makeText(activity, SpotifyI18n.t("Queue snapshot empty or disabled",
                                "Ảnh chụp hàng đợi đang trống hoặc đã tắt"), Toast.LENGTH_SHORT).show();
                    } else {
                        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("Spotify X0R Queue", text));
                            Toast.makeText(activity, SpotifyI18n.t("Queue snapshot copied", "Đã sao chép ảnh chụp hàng đợi"),
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNegativeButton(SpotifyI18n.t("Close", "Đóng"), null)
                .create();
        SpotifyAppLock.secureDialog(dlg);
        dlg.show();
    }

    // =========================================================================
    // Internal Utilities & Test Reset
    // =========================================================================

    private static String sanitizeText(String raw, int maxLen) {
        if (raw == null) return "";
        String clean = raw.replaceAll("[\\p{Cntrl}]", " ").trim();
        return clean.length() > maxLen ? clean.substring(0, maxLen) : clean;
    }

    private static long nowElapsedMs() {
        try {
            long e = SystemClock.elapsedRealtime();
            if (e > 0L) return e;
        } catch (Throwable ignored) { }
        return System.currentTimeMillis();
    }

    private static Method findMutableCopyMethod(Class<?> cls) {
        Method cached = MUTABLE_COPY_CACHE.get(cls);
        if (cached != null) return cached == NO_COPY_SENTINEL ? null : cached;
        Method found = null;
        for (Method m : cls.getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 1 && p[0] == int.class && List.class.isAssignableFrom(m.getReturnType())) {
                found = m;
                break;
            }
        }
        if (NO_COPY_SENTINEL != null) {
            MUTABLE_COPY_CACHE.put(cls, found != null ? found : NO_COPY_SENTINEL);
        }
        return found;
    }

    private static Field[] getCachedFields(Class<?> cls) {
        Field[] cached = FIELDS_CACHE.get(cls);
        if (cached != null) return cached;
        List<Field> list = new ArrayList<>();
        for (Class<?> cur = cls; cur != null && cur != Object.class; cur = cur.getSuperclass()) {
            String cn = cur.getName();
            if (cn.startsWith("java.") || cn.startsWith("android.") || cn.startsWith("com.google.protobuf.")) break;
            for (Field f : cur.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                try {
                    f.setAccessible(true);
                    list.add(f);
                } catch (Throwable ignored) { }
            }
        }
        Field[] arr = list.toArray(new Field[0]);
        FIELDS_CACHE.put(cls, arr);
        return arr;
    }

    public static void clearForTests() {
        synchronized (LOCK) {
            meteredOverrideForTests = null;
            lastActiveTrack = null;
            lastRecordedUid = null;
            LATEST_QUEUE.clear();
            SESSION_HISTORY.clear();
            btWatcherRegistered = false;
            btGuardUntilMs = 0L;
            wasPausedBeforeBtConnect = true;
        }
    }
}
