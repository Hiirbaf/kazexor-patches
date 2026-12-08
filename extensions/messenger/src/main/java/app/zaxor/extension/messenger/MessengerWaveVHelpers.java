package app.zaxor.extension.messenger;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.net.ConnectivityManager;
import android.os.Build;
import android.os.PowerManager;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import app.zaxor.aurora.AuroraPerformanceGovernor;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

/**
 * Wave V runtime helpers for Messenger X0R:
 * <ul>
 *   <li>Mini Chat display-bounds rotation clamping & detach state safety</li>
 *   <li>Lossless pre-send JPEG GPS/EXIF/XMP/IPTC/COM metadata scrubber (preserving Orientation)</li>
 *   <li>Voice message playback speed persistence</li>
 *   <li>Metered cellular heavy media prefetch guard</li>
 *   <li>Compact quoted reply previews (reversible 2-line clamp)</li>
 *   <li>High-contrast WCAG AA chat timestamps (reversible)</li>
 *   <li>Double-back exit confirmation guard on MainActivity</li>
 *   <li>Adaptive thermal & battery scroll governor powered by AuroraPerformanceGovernor</li>
 * </ul>
 * 100% Non-Root, Android API 26+ compile-clean, zero hardcoded Redex identifiers.
 */
@SuppressWarnings("unused")
public final class MessengerWaveVHelpers {
    private static final long DOUBLE_BACK_WINDOW_MS = 2_000L;
    private static final int MAX_EXIF_SCRUB_BYTES = 25 * 1024 * 1024;
    private static final int MAX_SWEEP_NODES = 180;
    private static final Pattern TIMESTAMP_PATTERN = Pattern.compile(
            "^(?:\\d{1,2}:\\d{2}(?:\\s?[AaPp][Mm])?|(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun|T2|T3|T4|T5|T6|T7|CN)\\s+\\d{1,2}:\\d{2})$"
    );

    private static volatile long lastMainBackPressMs;
    private static volatile float lastAppliedVoiceSpeed = 1.0f;

    private static final class SavedQuoteStyle {
        final int maxLines;
        final TextUtils.TruncateAt ellipsize;

        SavedQuoteStyle(int maxLines, TextUtils.TruncateAt ellipsize) {
            this.maxLines = maxLines;
            this.ellipsize = ellipsize;
        }
    }

    private static final class SavedTimestampStyle {
        final int textColor;
        final float alpha;

        SavedTimestampStyle(int textColor, float alpha) {
            this.textColor = textColor;
            this.alpha = alpha;
        }
    }

    private static final Map<TextView, SavedQuoteStyle> SAVED_QUOTE_STYLES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<TextView, SavedTimestampStyle> SAVED_TIMESTAMP_STYLES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Activity, Float> SAVED_THERMAL_REFRESH =
            Collections.synchronizedMap(new WeakHashMap<>());

    private MessengerWaveVHelpers() {}

    public static void resetCaches() {
        lastMainBackPressMs = 0L;
        lastAppliedVoiceSpeed = MessengerSettings.getVoiceSpeedX100() / 100.0f;
    }

    static void clearTestState() {
        lastMainBackPressMs = 0L;
        lastAppliedVoiceSpeed = 1.0f;
        SAVED_QUOTE_STYLES.clear();
        SAVED_TIMESTAMP_STYLES.clear();
        SAVED_THERMAL_REFRESH.clear();
    }

    // ── 1. Mini Chat Rotation & Detach Bounds Guard ─────────────────────────

    public static boolean isMiniChatBoundsGuardActive() {
        return MessengerSettings.isActive(MessengerPatchFeature.MINICHAT_BOUNDS_ROTATION_GUARD);
    }

    /**
     * Clamps floating Chat Head window coordinates into current display bounds so portrait/landscape
     * rotation or foldable hinge resizes never strand the bubble off-screen.
     */
    public static int[] clampChatHeadCoordinates(
            int x,
            int y,
            int width,
            int height,
            int displayW,
            int displayH,
            int minVisiblePx
    ) {
        if (displayW <= 0 || displayH <= 0) {
            return new int[]{x, y};
        }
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
        int clampedX = Math.max(minX, Math.min(x, maxX));
        int clampedY = Math.max(minY, Math.min(y, maxY));
        return new int[]{clampedX, clampedY};
    }

    // ── 2. Pre-Send Photo GPS & EXIF Metadata Scrubber (Lossless) ───────────

    public static byte[] scrubJpegBytesIfEnabled(byte[] jpegBytes) {
        if (jpegBytes == null || jpegBytes.length < 16) return jpegBytes;
        if (!MessengerSettings.isActive(MessengerPatchFeature.PRE_SEND_EXIF_SCRUBBER)) {
            return jpegBytes;
        }
        return scrubJpegBytesLossless(jpegBytes);
    }

    public static void scrubJpegFileIfEnabled(File file) {
        if (file == null || !file.isFile() || !file.canRead() || !file.canWrite()) return;
        if (!MessengerSettings.isActive(MessengerPatchFeature.PRE_SEND_EXIF_SCRUBBER)) return;
        long len = file.length();
        if (len < 16L || len > MAX_EXIF_SCRUB_BYTES) return;
        try {
            byte[] raw = readFileBytes(file, MAX_EXIF_SCRUB_BYTES);
            if (raw == null) return;
            byte[] cleaned = scrubJpegBytesLossless(raw);
            if (cleaned != null && cleaned != raw) {
                try (FileOutputStream fos = new FileOutputStream(file)) {
                    fos.write(cleaned);
                    fos.flush();
                }
            }
        } catch (Throwable t) {
            MessengerLogger.w("scrubJpegFileIfEnabled skipped: " + t.getClass().getSimpleName());
        }
    }

    /**
     * Pure-Java lossless JPEG segment scrubber:
     * removes GPS/Camera/Serial/DateTime/Thumbnail Exif APP1, XMP APP1, IPTC APP13, and COM comments
     * while preserving JPEG image entropy, ICC color profiles (APP2), JFIF (APP0), and EXIF Orientation.
     */
    static byte[] scrubJpegBytesLossless(byte[] data) {
        if (data == null || data.length < 4) return data;
        if ((data[0] & 0xFF) != 0xFF || (data[1] & 0xFF) != 0xD8) {
            return data; // Not a JPEG
        }
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream(data.length);
            out.write(0xFF);
            out.write(0xD8);

            int pos = 2;
            boolean modified = false;
            int preservedOrientation = 1;
            boolean orientationEmitted = false;

            while (pos + 1 < data.length) {
                // Skip fill 0xFF bytes
                while (pos < data.length && (data[pos] & 0xFF) == 0xFF) {
                    pos++;
                }
                if (pos >= data.length) break;
                int marker = data[pos++] & 0xFF;

                // Start of Scan (0xDA) or End of Image (0xD9): copy remainder verbatim
                if (marker == 0xDA || marker == 0xD9) {
                    if (preservedOrientation != 1 && !orientationEmitted) {
                        writeMinimalOrientationApp1(out, preservedOrientation);
                        orientationEmitted = true;
                    }
                    out.write(0xFF);
                    out.write(marker);
                    if (pos < data.length) {
                        out.write(data, pos, data.length - pos);
                    }
                    return modified ? out.toByteArray() : data;
                }

                // Standalone restart/TEM markers have no length payload
                if ((marker >= 0xD0 && marker <= 0xD7) || marker == 0x01) {
                    out.write(0xFF);
                    out.write(marker);
                    continue;
                }

                if (pos + 2 > data.length) {
                    return data; // Malformed JPEG — fail-safe untouched
                }
                int segLen = ((data[pos] & 0xFF) << 8) | (data[pos + 1] & 0xFF);
                if (segLen < 2 || pos + segLen > data.length) {
                    return data; // Malformed segment length — fail-safe untouched
                }

                int payloadStart = pos + 2;
                int payloadLen = segLen - 2;

                if (marker == 0xE1) { // APP1: Exif or XMP
                    if (isExifPayload(data, payloadStart, payloadLen)) {
                        int orient = extractExifOrientation(data, payloadStart + 6, payloadLen - 6);
                        if (orient >= 2 && orient <= 8) {
                            preservedOrientation = orient;
                        }
                    }
                    modified = true;
                } else if (marker == 0xED || marker == 0xFE) { // APP13 (IPTC) or COM (comment)
                    modified = true;
                } else {
                    out.write(0xFF);
                    out.write(marker);
                    out.write(data, pos, segLen);
                }
                pos += segLen;
            }
            return modified ? out.toByteArray() : data;
        } catch (Throwable ignored) {
            return data;
        }
    }

    private static boolean isExifPayload(byte[] data, int off, int len) {
        return len >= 14
                && data[off] == 'E' && data[off + 1] == 'x'
                && data[off + 2] == 'i' && data[off + 3] == 'f'
                && data[off + 4] == 0 && data[off + 5] == 0;
    }

    private static int extractExifOrientation(byte[] data, int tiffStart, int tiffLen) {
        if (tiffLen < 8 || tiffStart + tiffLen > data.length) return 1;
        boolean littleEndian;
        if (data[tiffStart] == 'I' && data[tiffStart + 1] == 'I') {
            littleEndian = true;
        } else if (data[tiffStart] == 'M' && data[tiffStart + 1] == 'M') {
            littleEndian = false;
        } else {
            return 1;
        }
        int magic = readU16(data, tiffStart + 2, littleEndian);
        if (magic != 0x002A) return 1;
        int ifdOffset = readU32(data, tiffStart + 4, littleEndian);
        if (ifdOffset < 8 || ifdOffset + 2 > tiffLen) return 1;
        int entryCount = readU16(data, tiffStart + ifdOffset, littleEndian);
        int cursor = tiffStart + ifdOffset + 2;
        for (int i = 0; i < entryCount && i < 128; i++) {
            if (cursor + 12 > tiffStart + tiffLen) break;
            int tag = readU16(data, cursor, littleEndian);
            if (tag == 0x0112) { // Orientation tag
                int type = readU16(data, cursor + 2, littleEndian);
                if (type == 3) { // SHORT
                    return readU16(data, cursor + 8, littleEndian);
                }
            }
            cursor += 12;
        }
        return 1;
    }

    private static void writeMinimalOrientationApp1(ByteArrayOutputStream out, int orientation) {
        // Minimal 32-byte Exif APP1 holding ONLY IFD0 tag 0x0112 (Orientation), zero GPS/camera/serial tags
        byte[] app1 = new byte[]{
                (byte) 0xFF, (byte) 0xE1,
                0x00, 0x22, // length = 34 bytes (2 length + 6 Exif\0\0 + 8 TIFF header + 2 count + 12 entry + 4 nextIFD)
                'E', 'x', 'i', 'f', 0x00, 0x00,
                'M', 'M', 0x00, 0x2A, 0x00, 0x00, 0x00, 0x08, // Big-endian TIFF, IFD0 at offset 8
                0x00, 0x01, // 1 IFD entry
                0x01, 0x12, // Tag: Orientation (0x0112)
                0x00, 0x03, // Type: SHORT
                0x00, 0x00, 0x00, 0x01, // Count: 1
                0x00, (byte) (orientation & 0xFF), 0x00, 0x00, // Value
                0x00, 0x00, 0x00, 0x00 // Next IFD offset = 0
        };
        out.write(app1, 0, app1.length);
    }

    private static int readU16(byte[] b, int off, boolean le) {
        if (le) {
            return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8);
        }
        return ((b[off] & 0xFF) << 8) | (b[off + 1] & 0xFF);
    }

    private static int readU32(byte[] b, int off, boolean le) {
        if (le) {
            return (b[off] & 0xFF)
                    | ((b[off + 1] & 0xFF) << 8)
                    | ((b[off + 2] & 0xFF) << 16)
                    | ((b[off + 3] & 0xFF) << 24);
        }
        return ((b[off] & 0xFF) << 24)
                | ((b[off + 1] & 0xFF) << 16)
                | ((b[off + 2] & 0xFF) << 8)
                | (b[off + 3] & 0xFF);
    }

    private static byte[] readFileBytes(File f, int maxBytes) throws IOException {
        long len = f.length();
        if (len <= 0 || len > maxBytes) return null;
        try (FileInputStream fis = new FileInputStream(f);
             ByteArrayOutputStream baos = new ByteArrayOutputStream((int) len)) {
            byte[] buf = new byte[8192];
            int n;
            int total = 0;
            while ((n = fis.read(buf)) != -1) {
                total += n;
                if (total > maxBytes) return null;
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        }
    }

    // ── 3. Voice Message Playback Speed Memory ──────────────────────────────

    public static float clampVoiceSpeed(float speed) {
        if (Float.isNaN(speed) || Float.isInfinite(speed) || speed <= 0.0f) return 1.0f;
        return Math.max(0.5f, Math.min(2.5f, speed));
    }

    /**
     * Remembers non-default user speed selections (e.g. 1.25x, 1.5x, 2.0x) and reapplies the saved
     * speed when a newly started voice note initializes at stock 1.0x.
     */
    public static float resolvePlaybackSpeed(float requestedSpeed) {
        if (!MessengerSettings.isActive(MessengerPatchFeature.VOICE_SPEED_MEMORY)) {
            return requestedSpeed;
        }
        float clean = clampVoiceSpeed(requestedSpeed);
        if (Math.abs(clean - 1.0f) > 0.04f) {
            int pct = Math.round(clean * 100.0f);
            MessengerSettings.setVoiceSpeedX100(pct);
            lastAppliedVoiceSpeed = pct / 100.0f;
            return clean;
        }
        float saved = clampVoiceSpeed(MessengerSettings.getVoiceSpeedX100() / 100.0f);
        lastAppliedVoiceSpeed = saved;
        return saved;
    }

    public static void setRememberedVoiceSpeed(float speed) {
        float clean = clampVoiceSpeed(speed);
        int pct = Math.round(clean * 100.0f);
        MessengerSettings.setVoiceSpeedX100(pct);
        lastAppliedVoiceSpeed = pct / 100.0f;
    }

    public static float getRememberedVoiceSpeed() {
        return clampVoiceSpeed(MessengerSettings.getVoiceSpeedX100() / 100.0f);
    }

    // ── 4. Metered Cellular Media Preload Guard ─────────────────────────────

    public static boolean shouldThrottleMeteredPrefetch(Context ctx, boolean isUserInitiated) {
        if (!MessengerSettings.isActive(MessengerPatchFeature.METERED_MEDIA_PRELOAD_GUARD)) {
            return false;
        }
        return shouldThrottleMeteredPrefetch(true, isActiveNetworkMetered(ctx), isUserInitiated);
    }

    public static boolean shouldThrottleMeteredPrefetch(
            boolean featureActive,
            boolean isMetered,
            boolean isUserInitiated
    ) {
        return featureActive && isMetered && !isUserInitiated;
    }

    public static boolean overridePrefetchAllowed(boolean stockAllowed) {
        if (!stockAllowed) return false;
        Context ctx = MessengerSettings.getAppContext();
        return !shouldThrottleMeteredPrefetch(ctx, false);
    }

    private static boolean isActiveNetworkMetered(Context ctx) {
        if (ctx == null) return false;
        try {
            ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.isActiveNetworkMetered();
        } catch (Throwable ignored) {
            return false;
        }
    }

    // ── 5 & 6. Compact Quoted Reply Previews & High-Contrast Chat Timestamps ──

    public static void onActivityResumed(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (activity instanceof MessengerSettingsActivity
                || activity instanceof MessengerCameraActivity
                || activity instanceof MessengerGalleryActivity
                || activity instanceof MessengerLocalSearchActivity) {
            return;
        }
        applyThermalGovernor(activity);

        boolean compactQuotes = MessengerSettings.isActive(MessengerPatchFeature.COMPACT_REPLY_QUOTE_PREVIEW);
        boolean hiContrastTs = MessengerSettings.isActive(MessengerPatchFeature.HIGH_CONTRAST_CHAT_TIMESTAMPS);
        if (!compactQuotes && !hiContrastTs && SAVED_QUOTE_STYLES.isEmpty() && SAVED_TIMESTAMP_STYLES.isEmpty()) {
            return;
        }
        Window window = activity.getWindow();
        if (window == null) return;
        final View decor = window.getDecorView();
        if (decor == null) return;
        final boolean darkMode = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        decor.post(() -> {
            try {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                sweepChatDecorViews(decor, compactQuotes, hiContrastTs, darkMode, new int[]{0});
            } catch (Throwable ignored) {}
        });
    }

    public static void onActivityDestroyed(Activity activity) {
        if (activity == null) return;
        SAVED_THERMAL_REFRESH.remove(activity);
    }

    private static void sweepChatDecorViews(
            View node,
            boolean compactQuotes,
            boolean hiContrastTs,
            boolean darkMode,
            int[] visited
    ) {
        if (node == null || visited[0] >= MAX_SWEEP_NODES) return;
        visited[0]++;

        if (node instanceof TextView) {
            TextView tv = (TextView) node;
            String resName = safeResourceEntryName(tv);
            if (isReplyQuotePreview(resName, tv)) {
                if (compactQuotes) {
                    if (!SAVED_QUOTE_STYLES.containsKey(tv)) {
                        SAVED_QUOTE_STYLES.put(tv, new SavedQuoteStyle(tv.getMaxLines(), tv.getEllipsize()));
                    }
                    tv.setMaxLines(2);
                    tv.setEllipsize(TextUtils.TruncateAt.END);
                } else {
                    SavedQuoteStyle saved = SAVED_QUOTE_STYLES.remove(tv);
                    if (saved != null) {
                        tv.setMaxLines(saved.maxLines);
                        tv.setEllipsize(saved.ellipsize);
                    }
                }
            }
            if (isChatTimestampView(resName, tv)) {
                if (hiContrastTs) {
                    if (!SAVED_TIMESTAMP_STYLES.containsKey(tv)) {
                        SAVED_TIMESTAMP_STYLES.put(tv, new SavedTimestampStyle(tv.getCurrentTextColor(), tv.getAlpha()));
                    }
                    tv.setAlpha(1.0f);
                    tv.setTextColor(darkMode ? 0xFFE2E8F0 : 0xFF1E293B);
                } else {
                    SavedTimestampStyle saved = SAVED_TIMESTAMP_STYLES.remove(tv);
                    if (saved != null) {
                        tv.setTextColor(saved.textColor);
                        tv.setAlpha(saved.alpha);
                    }
                }
            }
        }

        if (node instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) node;
            int count = vg.getChildCount();
            for (int i = 0; i < count && visited[0] < MAX_SWEEP_NODES; i++) {
                sweepChatDecorViews(vg.getChildAt(i), compactQuotes, hiContrastTs, darkMode, visited);
            }
        }
    }

    private static String safeResourceEntryName(View view) {
        int id = view.getId();
        if (id == View.NO_ID || id <= 0) return "";
        try {
            return view.getResources().getResourceEntryName(id).toLowerCase(Locale.ROOT);
        } catch (Throwable ignored) {
            return "";
        }
    }

    static boolean isReplyQuoteResName(String resName) {
        if (resName == null || resName.isEmpty()) return false;
        return (resName.contains("reply") && (resName.contains("quote") || resName.contains("snippet") || resName.contains("preview")))
                || resName.contains("quoted_message");
    }

    private static boolean isReplyQuotePreview(String resName, TextView tv) {
        if (SAVED_QUOTE_STYLES.containsKey(tv)) return true;
        return isReplyQuoteResName(resName);
    }

    static boolean isTimestampCandidateText(String resName, CharSequence text) {
        if (resName != null && (resName.contains("timestamp") || resName.contains("time_divider")
                || resName.contains("date_divider") || resName.contains("message_time"))) {
            return true;
        }
        if (text == null) return false;
        String s = text.toString().trim();
        return s.length() >= 4 && s.length() <= 16 && TIMESTAMP_PATTERN.matcher(s).matches();
    }

    private static boolean isChatTimestampView(String resName, TextView tv) {
        if (SAVED_TIMESTAMP_STYLES.containsKey(tv)) return true;
        return isTimestampCandidateText(resName, tv.getText());
    }

    // ── 7. Double-Back Exit Confirmation Guard ──────────────────────────────

    public static boolean shouldInterceptMainBackPress(Activity activity) {
        if (activity == null) return false;
        boolean active = MessengerSettings.isActive(MessengerPatchFeature.DOUBLE_BACK_EXIT_GUARD);
        boolean isMain = activity.getClass().getName().endsWith(".MainActivity");
        boolean isRoot = activity.isTaskRoot();
        boolean intercept = shouldInterceptBackPressAt(active, isMain, isRoot, SystemClock.elapsedRealtime());
        if (intercept) {
            try {
                Toast.makeText(
                        activity,
                        MessengerI18n.t(
                                "Nhấn quay lại lần nữa để thoát Messenger",
                                "Press back again to exit Messenger"
                        ),
                        Toast.LENGTH_SHORT
                ).show();
            } catch (Throwable ignored) {}
        }
        return intercept;
    }

    static boolean shouldInterceptBackPressAt(
            boolean featureActive,
            boolean isMainActivity,
            boolean isTaskRoot,
            long nowElapsedMs
    ) {
        if (!featureActive || !isMainActivity || !isTaskRoot) {
            return false;
        }
        long prev = lastMainBackPressMs;
        if (prev > 0L && nowElapsedMs >= prev && (nowElapsedMs - prev) <= DOUBLE_BACK_WINDOW_MS) {
            lastMainBackPressMs = 0L;
            return false; // Second press within window: allow normal exit
        }
        lastMainBackPressMs = nowElapsedMs;
        return true;
    }

    // ── 8. Adaptive Thermal & Battery Scroll Governor ───────────────────────

    public static int evaluateThermalThrottleTier(boolean featureActive, boolean powerSave, int thermalStatus) {
        if (!featureActive) return 0;
        if (thermalStatus >= 3) return 2; // SEVERE+
        if (powerSave || thermalStatus >= 2) return 1; // MODERATE or Battery Saver
        return 0;
    }

    public static void applyThermalGovernor(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        Window window = activity.getWindow();
        if (window == null) return;
        boolean active = MessengerSettings.isActive(MessengerPatchFeature.THERMAL_SCROLL_GOVERNOR);
        try {
            if (!active) {
                Float savedRate = SAVED_THERMAL_REFRESH.remove(activity);
                if (savedRate != null) {
                    WindowManager.LayoutParams lp = window.getAttributes();
                    if (lp != null) {
                        lp.preferredRefreshRate = savedRate;
                        window.setAttributes(lp);
                    }
                }
                return;
            }
            boolean powerSave = false;
            int thermal = 0;
            PowerManager pm = (PowerManager) activity.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                powerSave = pm.isPowerSaveMode();
                if (Build.VERSION.SDK_INT >= 29) {
                    thermal = Api29ThermalReader.readThermalStatus(pm);
                }
            }
            // Also consult AuroraPerformanceGovernor for unified visual-budget tracking (non-destructive)
            AuroraPerformanceGovernor.adapt(
                    activity,
                    app.zaxor.aurora.AuroraConfig.load(activity)
            );
            int govTier = AuroraPerformanceGovernor.getLastResolvedTier();
            int tier = Math.max(evaluateThermalThrottleTier(true, powerSave, thermal), govTier);
            if (tier > 0) {
                WindowManager.LayoutParams lp = window.getAttributes();
                if (lp != null) {
                    if (!SAVED_THERMAL_REFRESH.containsKey(activity)) {
                        SAVED_THERMAL_REFRESH.put(activity, lp.preferredRefreshRate);
                    }
                    float targetHz = tier >= 2 ? 60.0f : 60.0f;
                    if (lp.preferredRefreshRate != targetHz) {
                        lp.preferredRefreshRate = targetHz;
                        window.setAttributes(lp);
                    }
                }
            } else {
                Float savedRate = SAVED_THERMAL_REFRESH.remove(activity);
                if (savedRate != null) {
                    WindowManager.LayoutParams lp = window.getAttributes();
                    if (lp != null) {
                        lp.preferredRefreshRate = savedRate;
                        window.setAttributes(lp);
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static final class Api29ThermalReader {
        static int readThermalStatus(PowerManager pm) {
            return pm.getCurrentThermalStatus();
        }
    }
}
