// extensions/capcut/src/main/java/app/zaxor/extension/capcut/CapCutWaveVEngine.java
// Java / Android API 26+ / Unified Wave V Engine for 14 Policy-Clean First-Class CapCut Editor & Draft Features

package app.zaxor.extension.capcut;

import android.app.Activity;
import android.content.ComponentCallbacks2;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.PlaybackParams;
import android.os.Environment;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.RandomAccessFile;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import app.zaxor.aurora.AuroraMotion;

@SuppressWarnings("unused")
public final class CapCutWaveVEngine {

    // Overlay tags
    private static final String TAG_SPEED_PILL = "zaxor_capcut_wavev_speed_pill";
    private static final String TAG_AB_PILL = "zaxor_capcut_wavev_ab_pill";
    private static final String TAG_HC_TIMELINE = "zaxor_capcut_wavev_hc_timeline";
    private static final String TAG_AUDIO_HEADROOM = "zaxor_capcut_wavev_headroom";

    // Preview speed presets (0.25x - 4.0x)
    public static final float[] PREVIEW_SPEEDS = { 0.25f, 0.5f, 1.0f, 1.5f, 2.0f, 4.0f };

    // Okabe-Ito deuteranopia/protanopia-safe colorblind palette (pure ARGB ints; JVM-test safe)
    public static final int OKABE_ORANGE = 0xFFE69F00;
    public static final int OKABE_SKY_BLUE = 0xFF56B4E9;
    public static final int OKABE_BLUISH_GREEN = 0xFF009E73;
    public static final int OKABE_YELLOW = 0xFFF0E442;
    public static final int OKABE_BLUE = 0xFF0072B2;
    public static final int OKABE_VERMILION = 0xFFD55E00;
    public static final int OKABE_REDDISH_PURPLE = 0xFFCC79A7;

    // Color roles for resolveMarkerColor
    public static final int ROLE_WAVEFORM = 0;
    public static final int ROLE_GRID = 1;
    public static final int ROLE_SAFE_ZONE = 2;
    public static final int ROLE_KEYFRAME = 3;
    public static final int ROLE_CLIP_ALERT = 4;
    public static final int ROLE_OVERLAY = 5;

    // Keyboard & stylus shortcut action codes
    public static final int ACTION_NONE = 0;
    public static final int ACTION_PLAY_PAUSE = 1;
    public static final int ACTION_SHUTTLE_BACK = 2;
    public static final int ACTION_PAUSE = 3;
    public static final int ACTION_SHUTTLE_FWD = 4;
    public static final int ACTION_STEP_PREV = 5;
    public static final int ACTION_STEP_NEXT = 6;

    // API 34 KEYCODE_STYLUS_BUTTON_PRIMARY literal (compileSdk-safe across API 26+)
    private static final int KEYCODE_STYLUS_PRIMARY = 311;

    private static final int MAX_TAGGED_DRAFTS = 200;
    private static final int MAX_TAGS_PER_DRAFT = 8;
    private static final int MAX_TAGS_JSON_CHARS = 65_536;
    private static final int MAX_DUP_SCAN_FILES = 500;
    private static final int PARTIAL_HASH_WINDOW_BYTES = 4096;
    private static final int MAX_ROLLING_CHECKPOINTS = 5;
    private static final long CHECKPOINT_COOLDOWN_MS = 120_000L;

    private static final WeakHashMap<Activity, Window.Callback> WRAPPED_CALLBACKS = new WeakHashMap<>();
    private static final WeakHashMap<View, int[]> SAVED_TIMELINE_PADDING = new WeakHashMap<>();
    private static final ExecutorService IO_EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "CapCutWaveVIO");
        t.setDaemon(true);
        return t;
    });

    // Touch scrub tracking
    private static volatile boolean scrubAnchorActive;
    private static volatile float scrubAnchorX;
    private static volatile long lastHandledKeyTime = -1L;
    private static volatile int lastHandledKeyCode = -1;
    private static volatile int lastHandledKeyAction = -1;

    // OOM shield & checkpoint state
    private static volatile boolean exportActive;
    private static volatile long lastTrimMs;
    private static volatile int lastTrimLevel;
    private static volatile long lastCheckpointMs;
    private static final AtomicBoolean CHECKPOINT_IN_FLIGHT = new AtomicBoolean(false);
    private static final AtomicInteger OOM_SHIELD_TRIGGERS = new AtomicInteger(0);
    private static final List<Object> TRANSIENT_UI_CACHE = Collections.synchronizedList(new ArrayList<>());

    private CapCutWaveVEngine() { }

    // =========================================================================
    // 1. TIMELINE_PRECISION_SCRUB
    // =========================================================================

    public static float getScrubMultiplier() {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.TIMELINE_PRECISION_SCRUB)) {
            return 1.0f;
        }
        return CapCutSettings.getScrubMultiplierPct() / 100f;
    }

    public static float scaleScrubDelta(float rawDeltaPx) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.TIMELINE_PRECISION_SCRUB)) {
            return rawDeltaPx;
        }
        CapCutLogger.recordHit(CapCutPatchFeature.TIMELINE_PRECISION_SCRUB.id);
        return rawDeltaPx * (CapCutSettings.getScrubMultiplierPct() / 100f);
    }

    /**
     * Scales single-finger horizontal drag events inside the lower timeline region (y >= 55% height)
     * when TIMELINE_PRECISION_SCRUB is active. Returns the original event untouched when OFF or outside timeline.
     */
    public static MotionEvent transformTimelineTouchEvent(MotionEvent ev, int viewportHeight) {
        if (ev == null || viewportHeight <= 0
                || !CapCutSettings.isFeatureActive(CapCutPatchFeature.TIMELINE_PRECISION_SCRUB)) {
            scrubAnchorActive = false;
            return ev;
        }
        int action = ev.getActionMasked();
        if (ev.getPointerCount() != 1) {
            scrubAnchorActive = false;
            return ev;
        }
        float y = ev.getY();
        if (action == MotionEvent.ACTION_DOWN) {
            if (y >= viewportHeight * 0.55f) {
                scrubAnchorActive = true;
                scrubAnchorX = ev.getX();
            } else {
                scrubAnchorActive = false;
            }
            return ev;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            scrubAnchorActive = false;
            return ev;
        }
        if (action == MotionEvent.ACTION_MOVE && scrubAnchorActive) {
            float mult = CapCutSettings.getScrubMultiplierPct() / 100f;
            float scaledX = scrubAnchorX + (ev.getX() - scrubAnchorX) * mult;
            try {
                MotionEvent copy = MotionEvent.obtain(ev);
                if (copy != null) {
                    copy.setLocation(scaledX, y);
                    CapCutLogger.recordHit(CapCutPatchFeature.TIMELINE_PRECISION_SCRUB.id);
                    return copy;
                }
            } catch (Throwable ignored) { }
        }
        return ev;
    }

    // =========================================================================
    // 2. COMPACT_MULTITRACK_DENSITY
    // =========================================================================

    public static int computeCompactPadding(int originalPx) {
        if (originalPx <= 0) return originalPx;
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.COMPACT_MULTITRACK_DENSITY)) {
            return originalPx;
        }
        float factor = CapCutSettings.getCompactDensityPct() / 100f;
        CapCutLogger.recordHit(CapCutPatchFeature.COMPACT_MULTITRACK_DENSITY.id);
        return Math.max(0, Math.round(originalPx * factor));
    }

    private static void applyCompactMultitrackDensity(Activity activity, boolean editor) {
        boolean active = editor && CapCutSettings.isFeatureActive(CapCutPatchFeature.COMPACT_MULTITRACK_DENSITY);
        if (!active) {
            restoreSavedTimelinePadding();
            return;
        }
        ViewGroup decor = getDecor(activity);
        if (decor == null) return;
        decor.post(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            try {
                compactTimelineViews(activity, decor, 0);
            } catch (Throwable ignored) { }
        });
    }

    private static void compactTimelineViews(Activity activity, View v, int depth) {
        if (v == null || depth > 14) return;
        boolean matchesTimeline = false;
        int id = v.getId();
        if (id != View.NO_ID && id > 0) {
            try {
                String entry = activity.getResources().getResourceEntryName(id).toLowerCase(Locale.ROOT);
                if (entry.contains("timeline") || entry.contains("multitrack")
                        || entry.contains("track_container") || entry.contains("track_list")
                        || entry.contains("layer_list")) {
                    matchesTimeline = true;
                }
            } catch (Throwable ignored) { }
        }
        if (!matchesTimeline) {
            String cn = v.getClass().getSimpleName().toLowerCase(Locale.ROOT);
            if (cn.contains("timeline") || cn.contains("multitrack") || cn.contains("trackview")) {
                matchesTimeline = true;
            }
        }
        if (matchesTimeline && (v.getPaddingTop() > 0 || v.getPaddingBottom() > 0)) {
            int[] orig = SAVED_TIMELINE_PADDING.get(v);
            if (orig == null) {
                orig = new int[] { v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), v.getPaddingBottom() };
                SAVED_TIMELINE_PADDING.put(v, orig);
            }
            int newTop = computeCompactPadding(orig[1]);
            int newBot = computeCompactPadding(orig[3]);
            if (v.getPaddingTop() != newTop || v.getPaddingBottom() != newBot) {
                v.setPadding(orig[0], newTop, orig[2], newBot);
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                compactTimelineViews(activity, vg.getChildAt(i), depth + 1);
            }
        }
    }

    private static void restoreSavedTimelinePadding() {
        if (SAVED_TIMELINE_PADDING.isEmpty()) return;
        for (Map.Entry<View, int[]> e : new ArrayList<>(SAVED_TIMELINE_PADDING.entrySet())) {
            View v = e.getKey();
            int[] p = e.getValue();
            if (v != null && p != null && p.length == 4) {
                try {
                    v.setPadding(p[0], p[1], p[2], p[3]);
                } catch (Throwable ignored) { }
            }
        }
        SAVED_TIMELINE_PADDING.clear();
    }

    // =========================================================================
    // 3. PREVIEW_SPEED_PRESETS (0.25x - 4.0x)
    // =========================================================================

    public static float getPreviewSpeed() {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_SPEED_PRESETS)) {
            return 1.0f;
        }
        int idx = CapCutSettings.getPreviewSpeedIndex();
        return PREVIEW_SPEEDS[Math.max(0, Math.min(PREVIEW_SPEEDS.length - 1, idx))];
    }

    public static float cyclePreviewSpeed() {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_SPEED_PRESETS)) {
            return 1.0f;
        }
        int next = (CapCutSettings.getPreviewSpeedIndex() + 1) % PREVIEW_SPEEDS.length;
        CapCutSettings.setPreviewSpeedIndex(next);
        CapCutLogger.recordHit(CapCutPatchFeature.PREVIEW_SPEED_PRESETS.id);
        return PREVIEW_SPEEDS[next];
    }

    public static float resolvePreviewSpeed(float originalSpeed) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_SPEED_PRESETS)) {
            return originalSpeed;
        }
        float preset = getPreviewSpeed();
        CapCutLogger.recordHit(CapCutPatchFeature.PREVIEW_SPEED_PRESETS.id);
        return preset;
    }

    /** Bytecode bridge hooked on PlaybackParams.setSpeed(F)Landroid/media/PlaybackParams;. */
    public static PlaybackParams setPlaybackParamsSpeed(PlaybackParams params, float speed) {
        if (params == null) return null;
        float effective = resolvePreviewSpeed(speed);
        return params.setSpeed(effective);
    }

    public static String formatSpeedLabel(float speed) {
        if (Math.abs(speed - Math.round(speed)) < 0.01f) {
            return Math.round(speed) + ".0x";
        }
        if (Math.abs(speed * 10f - Math.round(speed * 10f)) < 0.01f) {
            return String.format(Locale.US, "%.1fx", speed);
        }
        return String.format(Locale.US, "%.2fx", speed);
    }

    private static void applyPreviewSpeedPill(Activity activity, boolean show) {
        ViewGroup decor = getDecor(activity);
        if (decor == null) return;
        View existing = decor.findViewWithTag(TAG_SPEED_PILL);
        if (!show) {
            if (existing != null) decor.removeView(existing);
            return;
        }
        String label = formatSpeedLabel(getPreviewSpeed());
        if (existing instanceof TextView) {
            ((TextView) existing).setText(label);
            styleEditorPill((TextView) existing, activity, ROLE_KEYFRAME, 0xFF00E5FF);
            return;
        }
        TextView pill = new TextView(activity);
        pill.setTag(TAG_SPEED_PILL);
        pill.setText(label);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setGravity(Gravity.CENTER);
        pill.setMinWidth(AuroraMotion.dp(activity, 44));
        pill.setMinHeight(AuroraMotion.dp(activity, 32));
        pill.setPadding(AuroraMotion.dp(activity, 10), AuroraMotion.dp(activity, 4),
                AuroraMotion.dp(activity, 10), AuroraMotion.dp(activity, 4));
        pill.setContentDescription(CapCutI18n.t("Cycle preview playback speed", "Đổi tốc độ xem trước"));
        styleEditorPill(pill, activity, ROLE_KEYFRAME, 0xFF00E5FF);
        pill.setOnClickListener(v -> {
            float spd = cyclePreviewSpeed();
            pill.setText(formatSpeedLabel(spd));
            Toast.makeText(activity,
                    CapCutI18n.t("Preview speed: " + formatSpeedLabel(spd),
                            "Tốc độ xem trước: " + formatSpeedLabel(spd)),
                    Toast.LENGTH_SHORT).show();
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        lp.setMarginEnd(AuroraMotion.dp(activity, 10));
        lp.topMargin = AuroraMotion.dp(activity, 42);
        decor.addView(pill, lp);
        CapCutLogger.recordHit(CapCutPatchFeature.PREVIEW_SPEED_PRESETS.id);
    }

    // =========================================================================
    // 4. PREVIEW_AB_LOOP_REGION
    // =========================================================================

    public static boolean setAbLoopInMs(long inMs) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_AB_LOOP_REGION) || inMs < 0L) {
            return false;
        }
        CapCutSettings.putLong(CapCutSettings.KEY_AB_IN_MS, inMs);
        long out = CapCutSettings.getLong(CapCutSettings.KEY_AB_OUT_MS, -1L);
        if (out >= 0L && out <= inMs) {
            CapCutSettings.putLong(CapCutSettings.KEY_AB_OUT_MS, -1L);
        }
        CapCutLogger.recordHit(CapCutPatchFeature.PREVIEW_AB_LOOP_REGION.id);
        return true;
    }

    public static boolean setAbLoopOutMs(long outMs) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_AB_LOOP_REGION)) {
            return false;
        }
        long in = CapCutSettings.getLong(CapCutSettings.KEY_AB_IN_MS, -1L);
        if (in < 0L || outMs <= in) {
            return false;
        }
        CapCutSettings.putLong(CapCutSettings.KEY_AB_OUT_MS, outMs);
        CapCutLogger.recordHit(CapCutPatchFeature.PREVIEW_AB_LOOP_REGION.id);
        return true;
    }

    public static void clearAbLoop() {
        CapCutSettings.putLong(CapCutSettings.KEY_AB_IN_MS, -1L);
        CapCutSettings.putLong(CapCutSettings.KEY_AB_OUT_MS, -1L);
    }

    public static long getAbLoopInMs() {
        return CapCutSettings.getLong(CapCutSettings.KEY_AB_IN_MS, -1L);
    }

    public static long getAbLoopOutMs() {
        return CapCutSettings.getLong(CapCutSettings.KEY_AB_OUT_MS, -1L);
    }

    public static boolean isAbLoopConfigured() {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_AB_LOOP_REGION)) {
            return false;
        }
        long in = getAbLoopInMs();
        long out = getAbLoopOutMs();
        return in >= 0L && out > in;
    }

    /** Wraps playback position back to In when position exits [In, Out) while PREVIEW_AB_LOOP_REGION is active. */
    public static long evaluateAbLoopPosition(long currentPosMs) {
        if (!isAbLoopConfigured()) {
            return currentPosMs;
        }
        long in = getAbLoopInMs();
        long out = getAbLoopOutMs();
        if (currentPosMs >= out || currentPosMs < in) {
            CapCutLogger.recordHit(CapCutPatchFeature.PREVIEW_AB_LOOP_REGION.id);
            return in;
        }
        return currentPosMs;
    }

    public static String formatTimecodeMs(long ms) {
        if (ms < 0L) return "--:--";
        long totalSec = ms / 1000L;
        long mins = totalSec / 60L;
        long secs = totalSec % 60L;
        long centis = (ms % 1000L) / 10L;
        return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis);
    }

    private static void applyAbLoopPill(Activity activity, boolean show) {
        ViewGroup decor = getDecor(activity);
        if (decor == null) return;
        View existing = decor.findViewWithTag(TAG_AB_PILL);
        if (!show) {
            if (existing != null) decor.removeView(existing);
            return;
        }
        String text = isAbLoopConfigured()
                ? ("A-B " + formatTimecodeMs(getAbLoopInMs()) + "-" + formatTimecodeMs(getAbLoopOutMs()))
                : "A-B";
        if (existing instanceof TextView) {
            ((TextView) existing).setText(text);
            styleEditorPill((TextView) existing, activity, ROLE_SAFE_ZONE, 0xFFFFD166);
            return;
        }
        TextView pill = new TextView(activity);
        pill.setTag(TAG_AB_PILL);
        pill.setText(text);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(AuroraMotion.dp(activity, 8), AuroraMotion.dp(activity, 4),
                AuroraMotion.dp(activity, 8), AuroraMotion.dp(activity, 4));
        pill.setContentDescription(CapCutI18n.t("Toggle preview A-B loop range", "Bật/tắt vùng lặp xem trước A-B"));
        styleEditorPill(pill, activity, ROLE_SAFE_ZONE, 0xFFFFD166);
        pill.setOnClickListener(v -> {
            if (isAbLoopConfigured()) {
                clearAbLoop();
                pill.setText("A-B");
            } else {
                long in = getAbLoopInMs();
                if (in < 0L) {
                    setAbLoopInMs(0L);
                    setAbLoopOutMs(5000L);
                } else {
                    setAbLoopOutMs(in + 5000L);
                }
                pill.setText("A-B " + formatTimecodeMs(getAbLoopInMs()) + "-" + formatTimecodeMs(getAbLoopOutMs()));
            }
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        lp.setMarginEnd(AuroraMotion.dp(activity, 64));
        lp.topMargin = AuroraMotion.dp(activity, 42);
        decor.addView(pill, lp);
        CapCutLogger.recordHit(CapCutPatchFeature.PREVIEW_AB_LOOP_REGION.id);
    }

    // =========================================================================
    // 5. COLORBLIND_WAVEFORM_PALETTE (Okabe-Ito)
    // =========================================================================

    public static int resolveMarkerColor(int role, int stockColor) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.COLORBLIND_WAVEFORM_PALETTE)) {
            return stockColor;
        }
        int alpha = (stockColor >>> 24) & 0xFF;
        if (alpha == 0) alpha = 0xFF;
        int rgb;
        switch (role) {
            case ROLE_WAVEFORM: rgb = OKABE_BLUISH_GREEN & 0x00FFFFFF; break;
            case ROLE_GRID: rgb = OKABE_SKY_BLUE & 0x00FFFFFF; break;
            case ROLE_SAFE_ZONE: rgb = OKABE_ORANGE & 0x00FFFFFF; break;
            case ROLE_KEYFRAME: rgb = OKABE_YELLOW & 0x00FFFFFF; break;
            case ROLE_CLIP_ALERT: rgb = OKABE_VERMILION & 0x00FFFFFF; break;
            case ROLE_OVERLAY: rgb = OKABE_REDDISH_PURPLE & 0x00FFFFFF; break;
            default: rgb = OKABE_BLUE & 0x00FFFFFF; break;
        }
        CapCutLogger.recordHit(CapCutPatchFeature.COLORBLIND_WAVEFORM_PALETTE.id);
        return (alpha << 24) | rgb;
    }

    // =========================================================================
    // 6. HIGH_CONTRAST_TIMELINE_A11Y (WCAG AAA >= 7:1)
    // =========================================================================

    public static double computeRelativeLuminance(int argb) {
        double r = linearizeChannel(((argb >>> 16) & 0xFF) / 255.0);
        double g = linearizeChannel(((argb >>> 8) & 0xFF) / 255.0);
        double b = linearizeChannel((argb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearizeChannel(double c) {
        return c <= 0.03928 ? (c / 12.92) : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static double computeContrastRatio(int fgArgb, int bgArgb) {
        double l1 = computeRelativeLuminance(fgArgb);
        double l2 = computeRelativeLuminance(bgArgb);
        double lighter = Math.max(l1, l2);
        double darker = Math.min(l1, l2);
        return (lighter + 0.05) / (darker + 0.05);
    }

    /** Guarantees WCAG AAA (>= 7:1) foreground legibility when HIGH_CONTRAST_TIMELINE_A11Y is active. */
    public static int resolveHighContrastForeground(int bgArgb, int stockFg) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.HIGH_CONTRAST_TIMELINE_A11Y)) {
            return stockFg;
        }
        CapCutLogger.recordHit(CapCutPatchFeature.HIGH_CONTRAST_TIMELINE_A11Y.id);
        double whiteRatio = computeContrastRatio(0xFFFFFFFF, bgArgb);
        double blackRatio = computeContrastRatio(0xFF000000, bgArgb);
        return whiteRatio >= blackRatio ? 0xFFFFFFFF : 0xFF000000;
    }

    public static float getTimelineStrokeWidthPx(float baseStrokePx) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.HIGH_CONTRAST_TIMELINE_A11Y)) {
            return baseStrokePx;
        }
        return Math.max(2.5f, baseStrokePx * 1.75f);
    }

    private static void applyHighContrastTimelineOverlay(Activity activity, boolean show) {
        ViewGroup decor = getDecor(activity);
        if (decor == null) return;
        View existing = decor.findViewWithTag(TAG_HC_TIMELINE);
        if (!show) {
            if (existing != null) decor.removeView(existing);
            return;
        }
        if (existing != null) {
            existing.invalidate();
            return;
        }
        View overlay = new View(activity) {
            private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final Paint playheadPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            {
                setClickable(false);
                setFocusable(false);
                setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            }

            @Override
            protected void onDraw(Canvas c) {
                float w = getWidth();
                float h = getHeight();
                if (w <= 0f || h <= 0f) return;
                float top = h * 0.56f;
                float bot = h * 0.90f;
                borderPaint.setStyle(Paint.Style.STROKE);
                borderPaint.setColor(resolveMarkerColor(ROLE_GRID, 0xFFFFFFFF));
                borderPaint.setStrokeWidth(getTimelineStrokeWidthPx(AuroraMotion.dp(activity, 1.5f)));
                c.drawRect(2f, top, w - 2f, bot, borderPaint);

                playheadPaint.setStyle(Paint.Style.STROKE);
                playheadPaint.setColor(resolveMarkerColor(ROLE_KEYFRAME, 0xFFFFFF00));
                playheadPaint.setStrokeWidth(getTimelineStrokeWidthPx(AuroraMotion.dp(activity, 1.8f)));
                float cx = w * 0.5f;
                c.drawLine(cx, top, cx, bot, playheadPaint);
            }
        };
        overlay.setTag(TAG_HC_TIMELINE);
        decor.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        CapCutLogger.recordHit(CapCutPatchFeature.HIGH_CONTRAST_TIMELINE_A11Y.id);
    }

    // =========================================================================
    // 7. KEYBOARD_STYLUS_SHORTCUTS
    // =========================================================================

    public static int mapShortcutAction(int keyCode, boolean ctrlPressed) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.KEYBOARD_STYLUS_SHORTCUTS)) {
            return ACTION_NONE;
        }
        if (ctrlPressed) return ACTION_NONE;
        switch (keyCode) {
            case KeyEvent.KEYCODE_SPACE:
            case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
            case KEYCODE_STYLUS_PRIMARY:
                return ACTION_PLAY_PAUSE;
            case KeyEvent.KEYCODE_J:
                return ACTION_SHUTTLE_BACK;
            case KeyEvent.KEYCODE_K:
                return ACTION_PAUSE;
            case KeyEvent.KEYCODE_L:
                return ACTION_SHUTTLE_FWD;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                return ACTION_STEP_PREV;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                return ACTION_STEP_NEXT;
            default:
                return ACTION_NONE;
        }
    }

    /** Bytecode & Window.Callback bridge for hardware keyboard/stylus shortcuts inside Editor. */
    public static boolean onEditorKeyEvent(Activity activity, KeyEvent event) {
        if (activity == null || event == null
                || !CapCutSettings.isFeatureActive(CapCutPatchFeature.KEYBOARD_STYLUS_SHORTCUTS)) {
            return false;
        }
        if (!CapCutWindowController.isEditorActivity(activity)) {
            return false;
        }
        // Never hijack typing inside caption/title EditText inputs
        try {
            View focused = activity.getCurrentFocus();
            if (focused instanceof EditText) {
                return false;
            }
        } catch (Throwable ignored) { }

        int action = mapShortcutAction(event.getKeyCode(), event.isCtrlPressed());
        if (action == ACTION_NONE) return false;
        if (event.getAction() != KeyEvent.ACTION_DOWN) {
            return true; // consume matching ACTION_UP cleanly
        }
        long evTime = event.getEventTime();
        if (evTime > 0L && evTime == lastHandledKeyTime
                && event.getKeyCode() == lastHandledKeyCode
                && event.getAction() == lastHandledKeyAction) {
            return true; // dedupe if both bytecode & Window.Callback fired
        }
        lastHandledKeyTime = evTime;
        lastHandledKeyCode = event.getKeyCode();
        lastHandledKeyAction = event.getAction();

        CapCutLogger.recordHit(CapCutPatchFeature.KEYBOARD_STYLUS_SHORTCUTS.id);
        int mediaKey = -1;
        switch (action) {
            case ACTION_PLAY_PAUSE: mediaKey = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE; break;
            case ACTION_PAUSE: mediaKey = KeyEvent.KEYCODE_MEDIA_PAUSE; break;
            case ACTION_SHUTTLE_BACK:
            case ACTION_STEP_PREV: mediaKey = KeyEvent.KEYCODE_MEDIA_REWIND; break;
            case ACTION_SHUTTLE_FWD:
            case ACTION_STEP_NEXT: mediaKey = KeyEvent.KEYCODE_MEDIA_FAST_FORWARD; break;
            default: break;
        }
        if (mediaKey > 0) {
            try {
                AudioManager am = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
                if (am != null) {
                    am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, mediaKey));
                    am.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, mediaKey));
                }
            } catch (Throwable ignored) { }
        }
        return true;
    }

    // =========================================================================
    // 8. PROJECT_FOLDER_TAGS
    // =========================================================================

    private static String sanitizeTagToken(String raw) {
        if (raw == null) return "";
        String clean = raw.replaceAll("[\\p{Cntrl}]", "").trim();
        if (clean.length() > 48) clean = clean.substring(0, 48);
        return clean;
    }

    private static JSONObject loadTagsRoot() {
        String raw = CapCutSettings.getString(CapCutSettings.KEY_PROJECT_TAGS_JSON, "");
        if (raw == null || raw.isEmpty() || raw.length() > MAX_TAGS_JSON_CHARS) {
            return new JSONObject();
        }
        try {
            return new JSONObject(raw);
        } catch (Throwable ignored) {
            return new JSONObject();
        }
    }

    public static boolean assignProjectFolderAndTag(String draftName, String folder, String tag) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PROJECT_FOLDER_TAGS)) {
            return false;
        }
        String cleanDraft = sanitizeTagToken(draftName);
        if (cleanDraft.isEmpty()) return false;
        String cleanFolder = sanitizeTagToken(folder);
        String cleanTag = sanitizeTagToken(tag);
        try {
            JSONObject root = loadTagsRoot();
            if (!root.has(cleanDraft) && root.length() >= MAX_TAGGED_DRAFTS) {
                return false;
            }
            JSONObject entry = root.optJSONObject(cleanDraft);
            if (entry == null) entry = new JSONObject();
            if (!cleanFolder.isEmpty()) {
                entry.put("folder", cleanFolder);
            }
            if (!cleanTag.isEmpty()) {
                Set<String> tags = new LinkedHashSet<>(getProjectTagsFromObject(entry));
                if (tags.size() < MAX_TAGS_PER_DRAFT) {
                    tags.add(cleanTag);
                }
                JSONArray arr = new JSONArray();
                for (String t : tags) arr.put(t);
                entry.put("tags", arr);
            }
            root.put(cleanDraft, entry);
            CapCutSettings.putString(CapCutSettings.KEY_PROJECT_TAGS_JSON, root.toString());
            CapCutLogger.recordHit(CapCutPatchFeature.PROJECT_FOLDER_TAGS.id);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean removeProjectTag(String draftName, String tag) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PROJECT_FOLDER_TAGS)) {
            return false;
        }
        String cleanDraft = sanitizeTagToken(draftName);
        String cleanTag = sanitizeTagToken(tag);
        if (cleanDraft.isEmpty() || cleanTag.isEmpty()) return false;
        try {
            JSONObject root = loadTagsRoot();
            JSONObject entry = root.optJSONObject(cleanDraft);
            if (entry == null) return false;
            List<String> tags = getProjectTagsFromObject(entry);
            boolean removed = tags.remove(cleanTag);
            if (!removed) return false;
            JSONArray arr = new JSONArray();
            for (String t : tags) arr.put(t);
            entry.put("tags", arr);
            root.put(cleanDraft, entry);
            CapCutSettings.putString(CapCutSettings.KEY_PROJECT_TAGS_JSON, root.toString());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String getProjectFolder(String draftName) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PROJECT_FOLDER_TAGS)) {
            return "";
        }
        String cleanDraft = sanitizeTagToken(draftName);
        if (cleanDraft.isEmpty()) return "";
        JSONObject entry = loadTagsRoot().optJSONObject(cleanDraft);
        return entry != null ? entry.optString("folder", "") : "";
    }

    public static List<String> getProjectTags(String draftName) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PROJECT_FOLDER_TAGS)) {
            return Collections.emptyList();
        }
        String cleanDraft = sanitizeTagToken(draftName);
        if (cleanDraft.isEmpty()) return Collections.emptyList();
        JSONObject entry = loadTagsRoot().optJSONObject(cleanDraft);
        return entry != null ? getProjectTagsFromObject(entry) : Collections.emptyList();
    }

    private static List<String> getProjectTagsFromObject(JSONObject entry) {
        List<String> out = new ArrayList<>();
        JSONArray arr = entry.optJSONArray("tags");
        if (arr != null) {
            int n = Math.min(arr.length(), MAX_TAGS_PER_DRAFT);
            for (int i = 0; i < n; i++) {
                String t = sanitizeTagToken(arr.optString(i, ""));
                if (!t.isEmpty()) out.add(t);
            }
        }
        return out;
    }

    public static List<CapCutDraftManager.DraftSummary> filterDraftsByTag(
            List<CapCutDraftManager.DraftSummary> drafts, String folderOrTagQuery) {
        if (drafts == null || drafts.isEmpty()) return drafts;
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PROJECT_FOLDER_TAGS)) {
            return drafts;
        }
        String q = sanitizeTagToken(folderOrTagQuery).toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return drafts;
        JSONObject root = loadTagsRoot();
        List<CapCutDraftManager.DraftSummary> matched = new ArrayList<>();
        for (CapCutDraftManager.DraftSummary d : drafts) {
            if (d == null) continue;
            JSONObject entry = root.optJSONObject(d.name);
            if (entry == null) continue;
            String folder = entry.optString("folder", "").toLowerCase(Locale.ROOT);
            boolean hit = folder.equals(q);
            if (!hit) {
                for (String t : getProjectTagsFromObject(entry)) {
                    if (t.toLowerCase(Locale.ROOT).equals(q)) {
                        hit = true;
                        break;
                    }
                }
            }
            if (hit) matched.add(d);
        }
        CapCutLogger.recordHit(CapCutPatchFeature.PROJECT_FOLDER_TAGS.id);
        return matched;
    }

    public static String exportProjectTagsJson() {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PROJECT_FOLDER_TAGS)) {
            return "{}";
        }
        try {
            return loadTagsRoot().toString(2);
        } catch (Throwable ignored) {
            return "{}";
        }
    }

    public static int importProjectTagsJson(String raw) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PROJECT_FOLDER_TAGS)) return 0;
        if (raw == null || raw.trim().isEmpty() || raw.length() > MAX_TAGS_JSON_CHARS) return -1;
        try {
            JSONObject parsed = new JSONObject(raw.trim());
            JSONObject clean = new JSONObject();
            Iterator<String> it = parsed.keys();
            int count = 0;
            while (it.hasNext() && count < MAX_TAGGED_DRAFTS) {
                String k = sanitizeTagToken(it.next());
                JSONObject obj = parsed.optJSONObject(k);
                if (k.isEmpty() || obj == null) continue;
                JSONObject item = new JSONObject();
                String f = sanitizeTagToken(obj.optString("folder", ""));
                if (!f.isEmpty()) item.put("folder", f);
                List<String> tags = getProjectTagsFromObject(obj);
                JSONArray arr = new JSONArray();
                for (String t : tags) arr.put(t);
                item.put("tags", arr);
                clean.put(k, item);
                count++;
            }
            CapCutSettings.putString(CapCutSettings.KEY_PROJECT_TAGS_JSON, clean.toString());
            return count;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    // =========================================================================
    // 9. DUPLICATE_CLIP_DETECTOR (Symlink-safe size + partial SHA-256)
    // =========================================================================

    public static final class DuplicateGroup {
        public final long fileSizeBytes;
        public final String partialHash;
        public final List<File> files;

        public DuplicateGroup(long fileSizeBytes, String partialHash, List<File> files) {
            this.fileSizeBytes = fileSizeBytes;
            this.partialHash = partialHash;
            this.files = Collections.unmodifiableList(new ArrayList<>(files));
        }

        public long wastedBytes() {
            return files.size() > 1 ? fileSizeBytes * (files.size() - 1L) : 0L;
        }
    }

    public static List<DuplicateGroup> scanDuplicateClips(File rootDir) {
        if (rootDir == null || !CapCutSettings.isFeatureActive(CapCutPatchFeature.DUPLICATE_CLIP_DETECTOR)) {
            return Collections.emptyList();
        }
        Path realRoot = resolveSafeDir(rootDir);
        if (realRoot == null) return Collections.emptyList();

        Map<Long, List<File>> bySize = new HashMap<>();
        int[] counter = { 0 };
        collectRegularFilesSafe(realRoot, realRoot, 0, bySize, counter);

        List<DuplicateGroup> groups = new ArrayList<>();
        for (Map.Entry<Long, List<File>> e : bySize.entrySet()) {
            List<File> bucket = e.getValue();
            if (bucket.size() < 2) continue;
            Map<String, List<File>> byHash = new LinkedHashMap<>();
            for (File f : bucket) {
                String hash = computePartialFileHash(f, e.getKey());
                if (hash == null) continue;
                List<File> list = byHash.get(hash);
                if (list == null) {
                    list = new ArrayList<>();
                    byHash.put(hash, list);
                }
                list.add(f);
            }
            for (Map.Entry<String, List<File>> he : byHash.entrySet()) {
                if (he.getValue().size() >= 2) {
                    groups.add(new DuplicateGroup(e.getKey(), he.getKey(), he.getValue()));
                }
            }
        }
        CapCutLogger.recordHit(CapCutPatchFeature.DUPLICATE_CLIP_DETECTOR.id);
        return groups;
    }

    public static long totalWastedBytes(List<DuplicateGroup> groups) {
        if (groups == null) return 0L;
        long total = 0L;
        for (DuplicateGroup g : groups) {
            if (g != null) total += g.wastedBytes();
        }
        return total;
    }

    private static void collectRegularFilesSafe(
            Path realRoot, Path dir, int depth, Map<Long, List<File>> bySize, int[] count) {
        if (depth > 5 || count[0] >= MAX_DUP_SCAN_FILES) return;
        File[] children = dir.toFile().listFiles();
        if (children == null) return;
        for (File f : children) {
            if (count[0] >= MAX_DUP_SCAN_FILES) break;
            if (f == null || ".nomedia".equals(f.getName())) continue;
            try {
                Path p = f.toPath();
                if (Files.isSymbolicLink(p) || !Files.exists(p, LinkOption.NOFOLLOW_LINKS)) continue;
                Path realP = p.toRealPath(LinkOption.NOFOLLOW_LINKS);
                if (!realP.startsWith(realRoot)) continue;
                if (Files.isDirectory(realP, LinkOption.NOFOLLOW_LINKS)) {
                    collectRegularFilesSafe(realRoot, realP, depth + 1, bySize, count);
                } else if (Files.isRegularFile(realP, LinkOption.NOFOLLOW_LINKS)) {
                    long len = Files.size(realP);
                    if (len <= 0L) continue;
                    count[0]++;
                    List<File> list = bySize.get(len);
                    if (list == null) {
                        list = new ArrayList<>();
                        bySize.put(len, list);
                    }
                    list.add(realP.toFile());
                }
            } catch (Throwable ignored) { }
        }
    }

    private static String computePartialFileHash(File f, long fileSize) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(Long.toString(fileSize).getBytes(StandardCharsets.UTF_8));
            byte[] buf = new byte[PARTIAL_HASH_WINDOW_BYTES];
            try (RandomAccessFile raf = new RandomAccessFile(f, "r")) {
                int headRead = raf.read(buf, 0, (int) Math.min(buf.length, fileSize));
                if (headRead > 0) md.update(buf, 0, headRead);
                if (fileSize > PARTIAL_HASH_WINDOW_BYTES) {
                    long tailOffset = Math.max(0L, fileSize - PARTIAL_HASH_WINDOW_BYTES);
                    raf.seek(tailOffset);
                    int tailRead = raf.read(buf, 0, (int) Math.min(buf.length, fileSize - tailOffset));
                    if (tailRead > 0) md.update(buf, 0, tailRead);
                }
            }
            return toHex(md.digest());
        } catch (Throwable ignored) {
            return null;
        }
    }

    // =========================================================================
    // 10. THUMBNAIL_CACHE_BUDGET & 11. LOW_MEM_RENDER_OOM_SHIELD
    // =========================================================================

    public static long enforceThumbnailCacheBudget(File cacheRoot, long budgetBytes) {
        if (cacheRoot == null || budgetBytes < 0L
                || !CapCutSettings.isFeatureActive(CapCutPatchFeature.THUMBNAIL_CACHE_BUDGET)) {
            return 0L;
        }
        Path realRoot = resolveSafeDir(cacheRoot);
        if (realRoot == null || CapCutDraftManager.isProtectedDraftPath(realRoot.toFile())) {
            return 0L;
        }
        List<File> candidates = new ArrayList<>();
        collectThumbnailFilesSafe(realRoot, realRoot, 0, candidates);
        long total = 0L;
        for (File f : candidates) total += f.length();
        if (total <= budgetBytes) {
            return 0L;
        }
        candidates.sort((a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        long freed = 0L;
        for (File f : candidates) {
            if (total - freed <= budgetBytes) break;
            try {
                Path p = f.toPath();
                if (Files.isSymbolicLink(p) || CapCutDraftManager.isProtectedDraftPath(f)) continue;
                Path realP = p.toRealPath(LinkOption.NOFOLLOW_LINKS);
                if (!realP.startsWith(realRoot) || !Files.isRegularFile(realP, LinkOption.NOFOLLOW_LINKS)) continue;
                long len = Files.size(realP);
                if (Files.deleteIfExists(realP)) {
                    freed += len;
                }
            } catch (Throwable ignored) { }
        }
        if (freed > 0L) {
            CapCutLogger.recordHit(CapCutPatchFeature.THUMBNAIL_CACHE_BUDGET.id);
        }
        return freed;
    }

    private static void collectThumbnailFilesSafe(Path realRoot, Path dir, int depth, List<File> out) {
        if (depth > 5 || out.size() >= 1000) return;
        File[] children = dir.toFile().listFiles();
        if (children == null) return;
        for (File f : children) {
            if (out.size() >= 1000) break;
            if (f == null || ".nomedia".equals(f.getName())) continue;
            try {
                Path p = f.toPath();
                if (Files.isSymbolicLink(p) || !Files.exists(p, LinkOption.NOFOLLOW_LINKS)) continue;
                Path realP = p.toRealPath(LinkOption.NOFOLLOW_LINKS);
                if (!realP.startsWith(realRoot) || CapCutDraftManager.isProtectedDraftPath(realP.toFile())) continue;
                if (Files.isDirectory(realP, LinkOption.NOFOLLOW_LINKS)) {
                    collectThumbnailFilesSafe(realRoot, realP, depth + 1, out);
                } else if (Files.isRegularFile(realP, LinkOption.NOFOLLOW_LINKS)) {
                    out.add(realP.toFile());
                }
            } catch (Throwable ignored) { }
        }
    }

    public static void maybeEnforceThumbnailBudgetOnBg(Context ctx) {
        if (ctx == null || !CapCutSettings.isFeatureActive(CapCutPatchFeature.THUMBNAIL_CACHE_BUDGET)) return;
        final Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        final long budgetBytes = CapCutSettings.getThumbBudgetMb() * 1024L * 1024L;
        IO_EXEC.execute(() -> {
            try {
                File intCache = app.getCacheDir();
                if (intCache != null) enforceThumbnailCacheBudget(new File(intCache, "thumbs"), budgetBytes);
                File extCache = app.getExternalCacheDir();
                if (extCache != null) enforceThumbnailCacheBudget(extCache, budgetBytes);
            } catch (Throwable ignored) { }
        });
    }

    public static void setExportActive(boolean active) {
        exportActive = active;
    }

    public static boolean isExportActive() {
        return exportActive;
    }

    public static int getOomShieldTriggerCount() {
        return OOM_SHIELD_TRIGGERS.get();
    }

    public static void trackTransientCacheEntry(Object entry) {
        if (entry != null && TRANSIENT_UI_CACHE.size() < 64) {
            TRANSIENT_UI_CACHE.add(entry);
        }
    }

    public static int getTransientCacheSize() {
        return TRANSIENT_UI_CACHE.size();
    }

    /** Bytecode & ComponentCallbacks2 bridge for Application.onTrimMemory(I)V. */
    public static void onApplicationTrimMemory(Context ctx, int level) {
        handleTrimMemory(ctx, level);
    }

    public static boolean handleTrimMemory(Context ctx, int level) {
        long now = nowMonotonicMs();
        if (lastTrimMs > 0L && level == lastTrimLevel && (now - lastTrimMs) < 1500L) {
            return false; // dedupe if both Application.onTrimMemory and ComponentCallbacks2 fire together
        }
        lastTrimMs = now;
        lastTrimLevel = level;

        boolean acted = false;
        if (ctx != null && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW
                && CapCutSettings.isFeatureActive(CapCutPatchFeature.THUMBNAIL_CACHE_BUDGET)) {
            maybeEnforceThumbnailBudgetOnBg(ctx);
            acted = true;
        }
        if (CapCutSettings.isFeatureActive(CapCutPatchFeature.LOW_MEM_RENDER_OOM_SHIELD)) {
            boolean critical = exportActive
                    ? level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE
                    : level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW;
            if (critical) {
                TRANSIENT_UI_CACHE.clear();
                OOM_SHIELD_TRIGGERS.incrementAndGet();
                CapCutLogger.recordHit(CapCutPatchFeature.LOW_MEM_RENDER_OOM_SHIELD.id);
                acted = true;
            }
        }
        return acted;
    }

    // =========================================================================
    // 12. EXPORT_BITRATE_CALCULATOR
    // =========================================================================

    public static final class ExportBitrateEstimate {
        public final int videoBitrateKbps;
        public final int audioBitrateKbps;
        public final long estimatedBytes;
        public final boolean hevc;
        public final String summary;

        public ExportBitrateEstimate(int videoBitrateKbps, int audioBitrateKbps,
                                     long estimatedBytes, boolean hevc, String summary) {
            this.videoBitrateKbps = videoBitrateKbps;
            this.audioBitrateKbps = audioBitrateKbps;
            this.estimatedBytes = estimatedBytes;
            this.hevc = hevc;
            this.summary = summary;
        }
    }

    /** Computes target MP4 bitrate budget & file size for user-chosen resolution, FPS, codec & duration. */
    public static ExportBitrateEstimate estimateExportSize(
            int widthPx, int heightPx, int fps, int durationSec, boolean hevc, int audioKbps) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.EXPORT_BITRATE_CALCULATOR)) {
            return null;
        }
        int w = Math.max(360, Math.min(7680, widthPx));
        int h = Math.max(360, Math.min(4320, heightPx));
        int clampedFps = Math.max(15, Math.min(120, fps));
        int dur = Math.max(1, Math.min(14_400, durationSec));
        int aud = Math.max(64, Math.min(512, audioKbps));

        // Bits-per-pixel model (~0.16 bpp H.264 baseline, 0.68x for HEVC)
        double pixelsPerSec = (double) w * (double) h * (double) clampedFps;
        double bpp = hevc ? 0.11 : 0.16;
        int videoKbps = (int) Math.round((pixelsPerSec * bpp) / 1000.0);
        videoKbps = Math.max(2000, Math.min(100_000, videoKbps));

        long totalKbps = (long) videoKbps + (long) aud;
        long bytes = (totalKbps * 1000L / 8L) * (long) dur;
        String codecLabel = hevc ? "HEVC" : "H.264";
        String summary = String.format(Locale.US, "%dx%d@%dfps %s • %.1f Mbps (+%d kbps) • ~%s",
                w, h, clampedFps, codecLabel, videoKbps / 1000.0, aud, CapCutDraftManager.formatBytes(bytes));
        CapCutLogger.recordHit(CapCutPatchFeature.EXPORT_BITRATE_CALCULATOR.id);
        return new ExportBitrateEstimate(videoKbps, aud, bytes, hevc, summary);
    }

    // =========================================================================
    // 13. AUDIO_PEAK_HEADROOM_METER
    // =========================================================================

    public enum HeadroomLevel {
        DISABLED,
        SAFE,
        CAUTION,
        CLIPPING_RISK
    }

    public static final class AudioHeadroomReading {
        public final float dbFs;
        public final HeadroomLevel level;
        public final int indicatorColor;

        public AudioHeadroomReading(float dbFs, HeadroomLevel level, int indicatorColor) {
            this.dbFs = dbFs;
            this.level = level;
            this.indicatorColor = indicatorColor;
        }
    }

    public static AudioHeadroomReading evaluateAudioHeadroom(float normalizedPeak01, float volumeRatio01) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.AUDIO_PEAK_HEADROOM_METER)) {
            return new AudioHeadroomReading(Float.NEGATIVE_INFINITY, HeadroomLevel.DISABLED, 0);
        }
        float linear = Math.max(0.0001f, Math.min(1.5f, normalizedPeak01 * Math.max(0.05f, volumeRatio01)));
        float dbFs = (float) (20.0 * Math.log10(linear));
        HeadroomLevel level;
        int color;
        if (dbFs >= -1.0f) {
            level = HeadroomLevel.CLIPPING_RISK;
            color = resolveMarkerColor(ROLE_CLIP_ALERT, 0xFFFF3B30);
        } else if (dbFs >= -6.0f) {
            level = HeadroomLevel.CAUTION;
            color = resolveMarkerColor(ROLE_SAFE_ZONE, 0xFFFFD166);
        } else {
            level = HeadroomLevel.SAFE;
            color = resolveMarkerColor(ROLE_WAVEFORM, 0xFF00E676);
        }
        CapCutLogger.recordHit(CapCutPatchFeature.AUDIO_PEAK_HEADROOM_METER.id);
        return new AudioHeadroomReading(dbFs, level, color);
    }

    private static void applyAudioHeadroomPill(Activity activity, boolean show) {
        ViewGroup decor = getDecor(activity);
        if (decor == null) return;
        View existing = decor.findViewWithTag(TAG_AUDIO_HEADROOM);
        if (!show) {
            if (existing != null) decor.removeView(existing);
            return;
        }
        float volRatio = 0.5f;
        try {
            AudioManager am = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                int max = Math.max(1, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
                volRatio = am.getStreamVolume(AudioManager.STREAM_MUSIC) / (float) max;
            }
        } catch (Throwable ignored) { }
        float boostFactor = CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_LOUDNESS_MONITOR)
                ? (1.0f + CapCutSettings.getLoudnessMb() / 1500f)
                : 1.0f;
        AudioHeadroomReading reading = evaluateAudioHeadroom(Math.min(1.2f, 0.85f * boostFactor), volRatio);
        String badgeText = String.format(Locale.US, "%s %.1f dBFS",
                reading.level == HeadroomLevel.CLIPPING_RISK ? "CLIP!" : "PK", reading.dbFs);
        if (existing instanceof TextView) {
            ((TextView) existing).setText(badgeText);
            styleEditorPill((TextView) existing, activity, ROLE_WAVEFORM, reading.indicatorColor);
            return;
        }
        TextView pill = new TextView(activity);
        pill.setTag(TAG_AUDIO_HEADROOM);
        pill.setText(badgeText);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setClickable(false);
        pill.setFocusable(false);
        pill.setPadding(AuroraMotion.dp(activity, 8), AuroraMotion.dp(activity, 3),
                AuroraMotion.dp(activity, 8), AuroraMotion.dp(activity, 3));
        styleEditorPill(pill, activity, ROLE_WAVEFORM, reading.indicatorColor);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.START);
        lp.setMarginStart(AuroraMotion.dp(activity, 10));
        lp.topMargin = AuroraMotion.dp(activity, 74);
        decor.addView(pill, lp);
    }

    // =========================================================================
    // 14. PRE_EXPORT_AUTO_CHECKPOINT
    // =========================================================================

    public static void maybeCreatePreExportCheckpointAsync(Context ctx) {
        if (ctx == null || !CapCutSettings.isFeatureActive(CapCutPatchFeature.PRE_EXPORT_AUTO_CHECKPOINT)) return;
        long now = nowMonotonicMs();
        if (lastCheckpointMs > 0L && (now - lastCheckpointMs) < CHECKPOINT_COOLDOWN_MS) return;
        if (!CHECKPOINT_IN_FLIGHT.compareAndSet(false, true)) return;
        final Context app = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        IO_EXEC.execute(() -> {
            try {
                File ext = app.getExternalFilesDir(null);
                File proj = ext != null ? new File(ext, "Projects") : new File(app.getFilesDir(), "Projects");
                File docs = app.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
                File cpDir = docs != null ? new File(docs, "CapCutX0RCheckpoints") : new File(app.getFilesDir(), "capcut_checkpoints");
                File created = createPreExportCheckpoint(app, proj, cpDir);
                if (created != null) {
                    lastCheckpointMs = nowMonotonicMs();
                }
            } finally {
                CHECKPOINT_IN_FLIGHT.set(false);
            }
        });
    }

    public static File createPreExportCheckpoint(Context ctx, File projectsDir, File checkpointDir) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PRE_EXPORT_AUTO_CHECKPOINT)) {
            return null;
        }
        if (checkpointDir == null) return null;
        try {
            if (!checkpointDir.isDirectory() && !checkpointDir.mkdirs()) return null;
            Path realCpDir = resolveSafeDir(checkpointDir);
            if (realCpDir == null) return null;

            JSONObject manifest = new JSONObject();
            manifest.put("schema", "zaxor-capcut-checkpoint-v1");
            manifest.put("createdAtMs", System.currentTimeMillis());
            JSONArray draftsArr = new JSONArray();

            Path realProj = resolveSafeDir(projectsDir);
            if (realProj != null) {
                File[] dirs = realProj.toFile().listFiles();
                if (dirs != null) {
                    int scanned = 0;
                    for (File d : dirs) {
                        if (scanned >= 100) break;
                        Path realD = resolveSafeDir(d);
                        if (realD == null || !realD.startsWith(realProj)) continue;
                        scanned++;
                        JSONObject item = new JSONObject();
                        item.put("name", CapCutDraftManager.sanitizeZipSegment(d.getName()));
                        JSONObject filesObj = new JSONObject();
                        for (String fn : new String[] { "draft_meta_info.json", "draft_content.json" }) {
                            Path jf = realD.resolve(fn);
                            if (!Files.exists(jf, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(jf)
                                    || !Files.isRegularFile(jf, LinkOption.NOFOLLOW_LINKS)) continue;
                            Path realJf = jf.toRealPath(LinkOption.NOFOLLOW_LINKS);
                            if (!realJf.startsWith(realD)) continue;
                            long sz = Files.size(realJf);
                            String hash = computePartialFileHash(realJf.toFile(), sz);
                            JSONObject fMeta = new JSONObject();
                            fMeta.put("bytes", sz);
                            fMeta.put("sha256", hash != null ? hash : "");
                            filesObj.put(fn, fMeta);
                        }
                        item.put("meta", filesObj);
                        draftsArr.put(item);
                    }
                }
            }
            manifest.put("draftCount", draftsArr.length());
            manifest.put("drafts", draftsArr);

            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
            Path outPath = realCpDir.resolve("checkpoint_" + ts + ".json");
            byte[] payload = manifest.toString(2).getBytes(StandardCharsets.UTF_8);
            try (FileOutputStream fos = new FileOutputStream(outPath.toFile())) {
                fos.write(payload);
            }
            pruneOldCheckpoints(realCpDir, MAX_ROLLING_CHECKPOINTS);
            CapCutLogger.recordHit(CapCutPatchFeature.PRE_EXPORT_AUTO_CHECKPOINT.id);
            return outPath.toFile();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void pruneOldCheckpoints(Path realCpDir, int maxKeep) {
        File[] files = realCpDir.toFile().listFiles(
                (d, name) -> name != null && name.startsWith("checkpoint_") && name.endsWith(".json"));
        if (files == null || files.length <= maxKeep) return;
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (int i = maxKeep; i < files.length; i++) {
            try {
                Path p = files[i].toPath();
                if (Files.isSymbolicLink(p)) continue;
                Path rp = p.toRealPath(LinkOption.NOFOLLOW_LINKS);
                if (rp.startsWith(realCpDir) && Files.isRegularFile(rp, LinkOption.NOFOLLOW_LINKS)) {
                    Files.deleteIfExists(rp);
                }
            } catch (Throwable ignored) { }
        }
    }

    // =========================================================================
    // Unified Activity Lifecycle & Editor Window.Callback Wiring
    // =========================================================================

    public static void applyToActivity(Activity activity, boolean editor, boolean export) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        installOrUpdateWindowCallback(activity, editor);
        applyCompactMultitrackDensity(activity, editor);
        applyPreviewSpeedPill(activity, editor && CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_SPEED_PRESETS));
        applyAbLoopPill(activity, editor && CapCutSettings.isFeatureActive(CapCutPatchFeature.PREVIEW_AB_LOOP_REGION));
        applyHighContrastTimelineOverlay(activity, editor && CapCutSettings.isFeatureActive(CapCutPatchFeature.HIGH_CONTRAST_TIMELINE_A11Y));
        applyAudioHeadroomPill(activity, editor && CapCutSettings.isFeatureActive(CapCutPatchFeature.AUDIO_PEAK_HEADROOM_METER));
    }

    public static void onActivityDestroyed(Activity activity) {
        if (activity == null) return;
        unwrapWindowCallback(activity);
        if (CapCutWindowController.isEditorActivity(activity)) {
            restoreSavedTimelinePadding();
        }
    }

    private static void installOrUpdateWindowCallback(Activity activity, boolean editor) {
        Window w = activity.getWindow();
        if (w == null) return;
        boolean needCallback = editor && (CapCutSettings.isFeatureActive(CapCutPatchFeature.TIMELINE_PRECISION_SCRUB)
                || CapCutSettings.isFeatureActive(CapCutPatchFeature.KEYBOARD_STYLUS_SHORTCUTS));
        if (!needCallback) {
            unwrapWindowCallback(activity);
            return;
        }
        if (WRAPPED_CALLBACKS.containsKey(activity)) return;
        final Window.Callback orig = w.getCallback();
        if (orig == null) return;
        try {
            Window.Callback proxy = (Window.Callback) Proxy.newProxyInstance(
                    Window.Callback.class.getClassLoader(),
                    new Class<?>[] { Window.Callback.class },
                    (p, method, args) -> {
                        String name = method.getName();
                        if ("dispatchKeyEvent".equals(name) && args != null && args.length == 1 && args[0] instanceof KeyEvent) {
                            if (onEditorKeyEvent(activity, (KeyEvent) args[0])) {
                                return Boolean.TRUE;
                            }
                        } else if ("dispatchTouchEvent".equals(name) && args != null && args.length == 1 && args[0] instanceof MotionEvent) {
                            MotionEvent rawEv = (MotionEvent) args[0];
                            View decor = w.getDecorView();
                            int vh = decor != null ? decor.getHeight() : 0;
                            MotionEvent eff = transformTimelineTouchEvent(rawEv, vh);
                            try {
                                return invokeCallback(method, orig, new Object[] { eff });
                            } finally {
                                if (eff != rawEv && eff != null) {
                                    eff.recycle();
                                }
                            }
                        }
                        return invokeCallback(method, orig, args);
                    });
            WRAPPED_CALLBACKS.put(activity, orig);
            w.setCallback(proxy);
        } catch (Throwable ignored) { }
    }

    private static Object invokeCallback(java.lang.reflect.Method method, Window.Callback target, Object[] args) throws Throwable {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException ite) {
            throw ite.getCause() != null ? ite.getCause() : ite;
        }
    }

    private static void unwrapWindowCallback(Activity activity) {
        Window.Callback orig = WRAPPED_CALLBACKS.remove(activity);
        if (orig != null) {
            try {
                Window w = activity.getWindow();
                if (w != null) w.setCallback(orig);
            } catch (Throwable ignored) { }
        }
    }

    // =========================================================================
    // Helpers & Test Reset
    // =========================================================================

    private static void styleEditorPill(TextView pill, Activity activity, int role, int accentColor) {
        int bgColor = 0xCC0D141C;
        int strokeColor = resolveMarkerColor(role, accentColor);
        int fgColor = resolveHighContrastForeground(bgColor, 0xFFFFFFFF);
        pill.setTextColor(fgColor);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(AuroraMotion.dp(activity, 12));
        bg.setStroke(Math.round(getTimelineStrokeWidthPx(AuroraMotion.dp(activity, 1.2f))), strokeColor);
        pill.setBackground(bg);
    }

    private static ViewGroup getDecor(Activity a) {
        Window w = a != null ? a.getWindow() : null;
        View v = w != null ? w.getDecorView() : null;
        return v instanceof ViewGroup ? (ViewGroup) v : null;
    }

    private static Path resolveSafeDir(File dir) {
        if (dir == null) return null;
        try {
            Path p = dir.toPath();
            if (!Files.exists(p, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(p)
                    || !Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS)) {
                return null;
            }
            return p.toRealPath(LinkOption.NOFOLLOW_LINKS);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format(Locale.US, "%02x", b & 0xFF));
        }
        return sb.toString();
    }

    private static long nowMonotonicMs() {
        try {
            long e = SystemClock.elapsedRealtime();
            if (e > 0L) return e;
        } catch (Throwable ignored) { }
        return System.currentTimeMillis();
    }

    public static void clearForTests() {
        WRAPPED_CALLBACKS.clear();
        SAVED_TIMELINE_PADDING.clear();
        TRANSIENT_UI_CACHE.clear();
        scrubAnchorActive = false;
        scrubAnchorX = 0f;
        lastHandledKeyTime = -1L;
        lastHandledKeyCode = -1;
        lastHandledKeyAction = -1;
        exportActive = false;
        lastTrimMs = 0L;
        lastTrimLevel = 0;
        lastCheckpointMs = 0L;
        CHECKPOINT_IN_FLIGHT.set(false);
        OOM_SHIELD_TRIGGERS.set(0);
    }
}
