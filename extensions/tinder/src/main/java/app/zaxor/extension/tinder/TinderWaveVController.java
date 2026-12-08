// extensions/tinder/src/main/java/app/zaxor/extension/tinder/TinderWaveVController.java
// Java / Android API 26+ / Wave V Non-Root Innovations for Tinder X0R:
// 1. Accidental Super Like & swipe-up confirmation guard
// 2. Conscious session swipe budget guard (75% / 100% reminders + extension)
// 3. High-contrast profile bio scrim (WCAG AA/AAA) with reversible WeakHashMap restore
// 4. Pure-Java lossless JPEG pre-upload EXIF / GPS / XMP / IPTC / trailing payload stripper
// 5. Private offline date safety & meeting checklist notes vault (zero cloud sync)

package app.zaxor.extension.tinder;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@SuppressWarnings("unused")
public final class TinderWaveVController {

    private static final String SAFETY_VAULT_PREFS = "zaxor_tinder_safety_vault";
    private static final String KEY_SAFETY_ITEMS = "date_safety_checklist_v1";
    private static final String KEY_SESSION_BUDGET = "tinder_wave_v_session_budget";

    public static final int DEFAULT_SESSION_SWIPE_BUDGET = 40;
    public static final int MIN_SESSION_SWIPE_BUDGET = 10;
    public static final int MAX_SESSION_SWIPE_BUDGET = 200;
    public static final int MAX_SAFETY_ITEMS = 50;
    public static final int MAX_SAFETY_TITLE_LEN = 120;
    public static final int MAX_SAFETY_NOTE_LEN = 280;

    // WCAG AAA high-contrast scrim palette: #FFFFFF on #D9101218 (~15.8:1 contrast ratio)
    public static final int BIO_SCRIM_BG_ARGB = 0xD9101218;
    public static final int BIO_SCRIM_STROKE_ARGB = 0x55FFFFFF;
    public static final int BIO_SCRIM_FG_ARGB = 0xFFFFFFFF;
    public static final int BIO_SCRIM_SHADOW_ARGB = 0xCC000000;

    private static final float MIN_SWIPE_UP_DP = 48f;
    private static final float SWIPE_UP_VERTICAL_RATIO = 1.5f;
    private static final float MIN_SWIPE_UP_VELOCITY_PX_SEC = 650f;
    private static final int MAX_VIEW_SCAN_NODES = 240;

    private static final AtomicBoolean BYPASS_NEXT_SUPERLIKE_GUARD = new AtomicBoolean(false);
    private static final AtomicInteger SESSION_SWIPE_COUNT = new AtomicInteger(0);
    private static final AtomicInteger SESSION_EXTRA_ALLOWANCE = new AtomicInteger(0);
    private static final AtomicInteger LAST_SESSION_MILESTONE = new AtomicInteger(0);
    private static final AtomicLong SAFETY_SEQ = new AtomicLong(1L);

    private static final WeakHashMap<TextView, BioOrigin> OWNED_BIO_VIEWS = new WeakHashMap<>();
    private static volatile SharedPreferences safetyPrefs;

    public enum SessionBudgetDecision {
        DISABLED,
        ALLOWED,
        WARNING_75,
        LIMIT_REACHED
    }

    public static final class ExifAuditResult {
        public final boolean validJpeg;
        public final boolean hasExifApp1;
        public final boolean hasGpsTag;
        public final boolean hasXmpOrIptc;
        public final boolean hasComment;
        public final boolean hasTrailingPayload;
        public final int originalBytes;
        public final int strippedBytes;

        public ExifAuditResult(
                boolean validJpeg,
                boolean hasExifApp1,
                boolean hasGpsTag,
                boolean hasXmpOrIptc,
                boolean hasComment,
                boolean hasTrailingPayload,
                int originalBytes,
                int strippedBytes
        ) {
            this.validJpeg = validJpeg;
            this.hasExifApp1 = hasExifApp1;
            this.hasGpsTag = hasGpsTag;
            this.hasXmpOrIptc = hasXmpOrIptc;
            this.hasComment = hasComment;
            this.hasTrailingPayload = hasTrailingPayload;
            this.originalBytes = originalBytes;
            this.strippedBytes = strippedBytes;
        }

        public boolean hasPrivacyMetadata() {
            return hasExifApp1 || hasGpsTag || hasXmpOrIptc || hasComment || hasTrailingPayload;
        }
    }

    public static final class SafetyChecklistItem {
        public final String id;
        public final String title;
        public final String note;
        public final boolean checked;
        public final long updatedAtMs;

        public SafetyChecklistItem(String id, String title, String note, boolean checked, long updatedAtMs) {
            this.id = id;
            this.title = title;
            this.note = note;
            this.checked = checked;
            this.updatedAtMs = updatedAtMs;
        }
    }

    private static final class BioOrigin {
        final Drawable background;
        final int textColor;
        final float shadowRadius;
        final float shadowDx;
        final float shadowDy;
        final int shadowColor;
        final int padL;
        final int padT;
        final int padR;
        final int padB;

        BioOrigin(TextView tv) {
            this.background = tv.getBackground();
            this.textColor = tv.getCurrentTextColor();
            this.shadowRadius = tv.getShadowRadius();
            this.shadowDx = tv.getShadowDx();
            this.shadowDy = tv.getShadowDy();
            this.shadowColor = tv.getShadowColor();
            this.padL = tv.getPaddingLeft();
            this.padT = tv.getPaddingTop();
            this.padR = tv.getPaddingRight();
            this.padB = tv.getPaddingBottom();
        }
    }

    private TinderWaveVController() {
    }

    public static void init(Context context) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        Context target = app != null ? app : context;
        safetyPrefs = target.getSharedPreferences(SAFETY_VAULT_PREFS, Context.MODE_PRIVATE);
    }

    static void initSafetyVaultForTests(SharedPreferences testPrefs) {
        safetyPrefs = testPrefs;
    }

    static void resetRuntimeStateForTests() {
        BYPASS_NEXT_SUPERLIKE_GUARD.set(false);
        SESSION_SWIPE_COUNT.set(0);
        SESSION_EXTRA_ALLOWANCE.set(0);
        LAST_SESSION_MILESTONE.set(0);
        synchronized (OWNED_BIO_VIEWS) {
            OWNED_BIO_VIEWS.clear();
        }
        safetyPrefs = null;
    }

    // =========================================================================
    // 1. TINDER_ACCIDENTAL_SUPERLIKE_GUARD — Accidental Super Like / Swipe-Up Guard
    // =========================================================================

    public static boolean isAccidentalSuperLikeGuardActive() {
        return TinderSettings.isFeatureActive(TinderPatchFeature.TINDER_ACCIDENTAL_SUPERLIKE_GUARD);
    }

    /**
     * Evaluates whether an upward swipe gesture or Super Like trigger should pause for user confirmation.
     * Returns false immediately when the feature is OFF or when a one-shot confirmation bypass is armed.
     */
    public static boolean shouldInterceptSuperLikeAction(boolean isSwipeUpGesture, float dragDistanceDp, float upwardVelocityPxPerSec) {
        if (!isAccidentalSuperLikeGuardActive()) {
            BYPASS_NEXT_SUPERLIKE_GUARD.set(false);
            return false;
        }
        if (BYPASS_NEXT_SUPERLIKE_GUARD.compareAndSet(true, false)) {
            return false;
        }
        if (!isSwipeUpGesture) {
            TinderHooks.recordHit(TinderPatchFeature.TINDER_ACCIDENTAL_SUPERLIKE_GUARD.featureId);
            return true;
        }
        boolean triggersSwipeUp = dragDistanceDp >= MIN_SWIPE_UP_DP
                || upwardVelocityPxPerSec >= MIN_SWIPE_UP_VELOCITY_PX_SEC;
        if (triggersSwipeUp) {
            TinderHooks.recordHit(TinderPatchFeature.TINDER_ACCIDENTAL_SUPERLIKE_GUARD.featureId);
            return true;
        }
        return false;
    }

    /**
     * Pure coordinate helper for swipe-up gesture detection (dy negative, dominant vertical axis).
     */
    public static boolean isAccidentalSwipeUpGesture(float startX, float startY, float endX, float endY, float density) {
        if (!isAccidentalSuperLikeGuardActive()) return false;
        float safeDensity = density > 0f ? density : 1f;
        float dyDp = (startY - endY) / safeDensity;
        float dxDp = Math.abs(endX - startX) / safeDensity;
        return dyDp >= MIN_SWIPE_UP_DP && dyDp >= dxDp * SWIPE_UP_VERTICAL_RATIO;
    }

    public static void armOneShotSuperLikeConfirm() {
        BYPASS_NEXT_SUPERLIKE_GUARD.set(true);
    }

    public static void clearOneShotSuperLikeConfirm() {
        BYPASS_NEXT_SUPERLIKE_GUARD.set(false);
    }

    // =========================================================================
    // 2. TINDER_SESSION_SWIPE_BUDGET — Conscious Daily Swipe Session Budget Guard
    // =========================================================================

    public static boolean isSessionSwipeBudgetActive() {
        return TinderSettings.isFeatureActive(TinderPatchFeature.TINDER_SESSION_SWIPE_BUDGET);
    }

    public static int getSessionSwipeBudget() {
        SharedPreferences p = TinderSettings.getPrefs();
        int raw = p != null ? p.getInt(KEY_SESSION_BUDGET, DEFAULT_SESSION_SWIPE_BUDGET) : DEFAULT_SESSION_SWIPE_BUDGET;
        return Math.max(MIN_SESSION_SWIPE_BUDGET, Math.min(MAX_SESSION_SWIPE_BUDGET, raw));
    }

    public static void setSessionSwipeBudget(int cap) {
        int clamped = Math.max(MIN_SESSION_SWIPE_BUDGET, Math.min(MAX_SESSION_SWIPE_BUDGET, cap));
        SharedPreferences p = TinderSettings.getPrefs();
        if (p != null) {
            p.edit().putInt(KEY_SESSION_BUDGET, clamped).commit();
        }
    }

    public static int getEffectiveSessionSwipeBudget() {
        return getSessionSwipeBudget() + Math.max(0, SESSION_EXTRA_ALLOWANCE.get());
    }

    public static int getCurrentSessionSwipeCount() {
        return SESSION_SWIPE_COUNT.get();
    }

    public static int getRemainingSessionSwipes() {
        if (!isSessionSwipeBudgetActive()) return Integer.MAX_VALUE;
        return Math.max(0, getEffectiveSessionSwipeBudget() - SESSION_SWIPE_COUNT.get());
    }

    public static int extendSessionSwipeBudget(int extraSwipes) {
        int delta = Math.max(5, Math.min(50, extraSwipes));
        SESSION_EXTRA_ALLOWANCE.addAndGet(delta);
        if (LAST_SESSION_MILESTONE.get() >= 100) {
            LAST_SESSION_MILESTONE.set(75);
        }
        return getEffectiveSessionSwipeBudget();
    }

    public static void resetSessionSwipeBudgetCounter() {
        SESSION_SWIPE_COUNT.set(0);
        SESSION_EXTRA_ALLOWANCE.set(0);
        LAST_SESSION_MILESTONE.set(0);
    }

    /**
     * Records a swipe against the active session budget and returns whether a 75% or 100%
     * mindful milestone was reached. When OFF, does nothing and resets milestone state cleanly.
     */
    public static SessionBudgetDecision recordSessionSwipe(Activity host) {
        if (!isSessionSwipeBudgetActive()) {
            LAST_SESSION_MILESTONE.set(0);
            return SessionBudgetDecision.DISABLED;
        }
        int count = SESSION_SWIPE_COUNT.incrementAndGet();
        int cap = getEffectiveSessionSwipeBudget();
        int pct = cap > 0 ? (count * 100) / cap : 100;
        SessionBudgetDecision decision = SessionBudgetDecision.ALLOWED;

        if (pct >= 100 && LAST_SESSION_MILESTONE.get() < 100) {
            LAST_SESSION_MILESTONE.set(100);
            decision = SessionBudgetDecision.LIMIT_REACHED;
            TinderHooks.recordHit(TinderPatchFeature.TINDER_SESSION_SWIPE_BUDGET.featureId);
            postBudgetNotice(host, TinderI18n.t(
                    "Session swipe budget reached (" + count + "/" + cap + "). Pause and review your matches.",
                    "Đã đạt ngân sách quẹt phiên này (" + count + "/" + cap + "). Hãy tạm nghỉ và xem lại các tương hợp."));
        } else if (pct >= 75 && LAST_SESSION_MILESTONE.get() < 75) {
            LAST_SESSION_MILESTONE.set(75);
            decision = SessionBudgetDecision.WARNING_75;
            TinderHooks.recordHit(TinderPatchFeature.TINDER_SESSION_SWIPE_BUDGET.featureId);
            postBudgetNotice(host, TinderI18n.t(
                    "75% of conscious session swipe budget used (" + count + "/" + cap + ").",
                    "Đã dùng 75% ngân sách quẹt có ý thức trong phiên (" + count + "/" + cap + ")."));
        } else if (pct >= 100) {
            decision = SessionBudgetDecision.LIMIT_REACHED;
        }
        return decision;
    }

    private static void postBudgetNotice(Activity host, String message) {
        if (host == null || host.isFinishing() || host.isDestroyed() || message == null) return;
        try {
            host.runOnUiThread(() -> {
                try {
                    Toast.makeText(host, message, Toast.LENGTH_LONG).show();
                } catch (Throwable ignored) {
                }
            });
        } catch (Throwable ignored) {
        }
    }

    // =========================================================================
    // 3. TINDER_HIGH_CONTRAST_BIO_TEXT — High-Contrast Profile Bio Scrim (WCAG AA)
    // =========================================================================

    public static boolean isHighContrastBioActive() {
        return TinderSettings.isFeatureActive(TinderPatchFeature.TINDER_HIGH_CONTRAST_BIO_TEXT);
    }

    /**
     * Returns [foregroundArgb, backgroundArgb] when active, or [0, 0] when disabled.
     */
    public static int[] resolveBioScrimColors() {
        if (!isHighContrastBioActive()) {
            return new int[]{0, 0};
        }
        return new int[]{BIO_SCRIM_FG_ARGB, BIO_SCRIM_BG_ARGB};
    }

    /**
     * Pure-JVM WCAG 2.1 contrast ratio helper (opaque RGB channels; zero Android Color stub dependency).
     */
    public static double computeWcagContrastRatio(int fgArgb, int bgArgb) {
        double l1 = relativeLuminance(fgArgb);
        double l2 = relativeLuminance(bgArgb);
        double lighter = Math.max(l1, l2);
        double darker = Math.min(l1, l2);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double relativeLuminance(int argb) {
        double r = linearizeChannel(((argb >>> 16) & 0xFF) / 255.0);
        double g = linearizeChannel(((argb >>> 8) & 0xFF) / 255.0);
        double b = linearizeChannel((argb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearizeChannel(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static void applyHighContrastBioScrim(Activity activity) {
        if (activity == null || activity instanceof TinderSettingsActivity) return;
        Window w = activity.getWindow();
        if (w == null) return;
        View decor = w.getDecorView();
        if (decor == null) return;

        if (!isHighContrastBioActive()) {
            restoreBioViewsForActivity(activity);
            return;
        }
        try {
            int[] budget = new int[]{MAX_VIEW_SCAN_NODES};
            int applied = boostBioViewsRecursive(activity, decor, 0, budget);
            if (applied > 0) {
                TinderHooks.recordHit(TinderPatchFeature.TINDER_HIGH_CONTRAST_BIO_TEXT.featureId);
            }
        } catch (Throwable ignored) {
        }
    }

    private static int boostBioViewsRecursive(Activity activity, View view, int depth, int[] budget) {
        if (view == null || depth > 14 || budget[0]-- <= 0 || view.getVisibility() != View.VISIBLE) return 0;
        Object tag = view.getTag();
        if (tag instanceof String && ((String) tag).startsWith("zaxor_tinder_")) {
            return 0;
        }
        int hits = 0;
        if (view instanceof TextView && !(view instanceof Button)) {
            TextView tv = (TextView) view;
            if (looksLikeProfileBioText(tv)) {
                applyScrimToTextView(activity, tv);
                hits++;
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                hits += boostBioViewsRecursive(activity, vg.getChildAt(i), depth + 1, budget);
            }
        }
        return hits;
    }

    private static boolean looksLikeProfileBioText(TextView tv) {
        CharSequence text = tv.getText();
        if (text == null) return false;
        String s = text.toString().trim();
        if (s.length() < 12 || s.length() > 800 || "X0R".equals(s)) return false;
        int id = tv.getId();
        if (id != View.NO_ID) {
            try {
                String entry = tv.getResources().getResourceEntryName(id).toLowerCase(Locale.ROOT);
                if (entry.contains("bio") || entry.contains("about") || entry.contains("prompt")
                        || entry.contains("teaser") || entry.contains("card") || entry.contains("profile")
                        || entry.contains("descriptor")) {
                    return true;
                }
            } catch (Throwable ignored) {
            }
        }
        return s.length() >= 24 || tv.getLineCount() >= 2;
    }

    private static void applyScrimToTextView(Activity activity, TextView tv) {
        synchronized (OWNED_BIO_VIEWS) {
            if (!OWNED_BIO_VIEWS.containsKey(tv)) {
                OWNED_BIO_VIEWS.put(tv, new BioOrigin(tv));
            }
        }
        GradientDrawable scrim = new GradientDrawable();
        scrim.setColor(BIO_SCRIM_BG_ARGB);
        scrim.setCornerRadius(dp(activity, 10));
        scrim.setStroke(dp(activity, 1), BIO_SCRIM_STROKE_ARGB);
        tv.setBackground(scrim);
        tv.setTextColor(BIO_SCRIM_FG_ARGB);
        tv.setShadowLayer(2f, 0f, 1f, BIO_SCRIM_SHADOW_ARGB);
        int hPad = Math.max(tv.getPaddingLeft(), dp(activity, 8));
        int vPad = Math.max(tv.getPaddingTop(), dp(activity, 4));
        tv.setPadding(hPad, vPad, Math.max(tv.getPaddingRight(), dp(activity, 8)),
                Math.max(tv.getPaddingBottom(), dp(activity, 4)));
    }

    public static void restoreBioViewsForActivity(Activity activity) {
        if (activity == null) return;
        synchronized (OWNED_BIO_VIEWS) {
            Iterator<Map.Entry<TextView, BioOrigin>> it = OWNED_BIO_VIEWS.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<TextView, BioOrigin> entry = it.next();
                TextView tv = entry.getKey();
                BioOrigin orig = entry.getValue();
                if (tv == null) {
                    it.remove();
                    continue;
                }
                if (tv.getContext() == activity || isDescendantOfActivity(tv, activity)) {
                    try {
                        tv.setBackground(orig.background);
                        tv.setTextColor(orig.textColor);
                        tv.setShadowLayer(orig.shadowRadius, orig.shadowDx, orig.shadowDy, orig.shadowColor);
                        tv.setPadding(orig.padL, orig.padT, orig.padR, orig.padB);
                    } catch (Throwable ignored) {
                    }
                    it.remove();
                }
            }
        }
    }

    private static boolean isDescendantOfActivity(View view, Activity activity) {
        try {
            Window w = activity.getWindow();
            return w != null && view.getRootView() == w.getDecorView();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static void onActivityDestroyed(Activity activity) {
        if (activity == null) return;
        synchronized (OWNED_BIO_VIEWS) {
            Iterator<Map.Entry<TextView, BioOrigin>> it = OWNED_BIO_VIEWS.entrySet().iterator();
            while (it.hasNext()) {
                TextView tv = it.next().getKey();
                if (tv == null || tv.getContext() == activity || isDescendantOfActivity(tv, activity)) {
                    it.remove();
                }
            }
        }
    }

    // =========================================================================
    // 4. TINDER_PRE_UPLOAD_EXIF_STRIP — Lossless JPEG EXIF / GPS / XMP Stripper
    // =========================================================================

    public static boolean isPreUploadExifStripActive() {
        return TinderSettings.isFeatureActive(TinderPatchFeature.TINDER_PRE_UPLOAD_EXIF_STRIP);
    }

    /**
     * Inspects a JPEG byte buffer for EXIF APP1, GPS IFD markers, XMP/IPTC, COM comments, or trailing payloads.
     */
    public static ExifAuditResult inspectJpegMetadata(byte[] jpegBytes) {
        if (!isValidJpegHeader(jpegBytes)) {
            int len = jpegBytes != null ? jpegBytes.length : 0;
            return new ExifAuditResult(false, false, false, false, false, false, len, len);
        }
        boolean hasExif = false;
        boolean hasGps = false;
        boolean hasXmpOrIptc = false;
        boolean hasCom = false;
        boolean hasTrailing = false;

        int pos = 2;
        int n = jpegBytes.length;
        int eoiEnd = n;
        while (pos + 1 < n) {
            if ((jpegBytes[pos] & 0xFF) != 0xFF) break;
            while (pos < n && (jpegBytes[pos] & 0xFF) == 0xFF) pos++;
            if (pos >= n) break;
            int marker = jpegBytes[pos++] & 0xFF;
            if (marker == 0xD9) { // EOI
                eoiEnd = pos;
                if (pos < n) hasTrailing = true;
                break;
            }
            if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD8)) {
                continue;
            }
            if (pos + 2 > n) break;
            int segLen = ((jpegBytes[pos] & 0xFF) << 8) | (jpegBytes[pos + 1] & 0xFF);
            if (segLen < 2 || pos + segLen > n) break;
            int payloadStart = pos + 2;
            int payloadLen = segLen - 2;

            if (marker == 0xE1) { // APP1 (EXIF or XMP)
                if (startsWithAscii(jpegBytes, payloadStart, payloadLen, "Exif\0\0")) {
                    hasExif = true;
                    if (containsGpsHint(jpegBytes, payloadStart, payloadLen)) {
                        hasGps = true;
                    }
                } else if (startsWithAscii(jpegBytes, payloadStart, payloadLen, "http://ns.adobe.com/xap/")) {
                    hasXmpOrIptc = true;
                } else {
                    hasExif = true;
                }
            } else if (marker == 0xED) { // APP13 IPTC
                hasXmpOrIptc = true;
            } else if (marker == 0xFE) { // COM comment
                hasCom = true;
            } else if (marker == 0xDA) { // SOS — scan to EOI
                int scanPos = pos + segLen;
                int foundEoi = findEoiOffset(jpegBytes, scanPos);
                if (foundEoi > 0) {
                    eoiEnd = foundEoi;
                    if (foundEoi < n) hasTrailing = true;
                }
                break;
            }
            pos += segLen;
        }
        byte[] cleaned = stripJpegMetadataUnconditional(jpegBytes);
        return new ExifAuditResult(true, hasExif, hasGps, hasXmpOrIptc, hasCom, hasTrailing,
                jpegBytes.length, cleaned.length);
    }

    /**
     * Strips EXIF/GPS/XMP/IPTC/COM and trailing bytes before upload ONLY when the feature is ON.
     * When OFF, returns the original byte array completely untouched.
     */
    public static byte[] stripJpegExifIfEnabled(byte[] jpegBytes) {
        if (jpegBytes == null || !isPreUploadExifStripActive()) {
            return jpegBytes;
        }
        if (!isValidJpegHeader(jpegBytes)) {
            return jpegBytes;
        }
        byte[] cleaned = stripJpegMetadataUnconditional(jpegBytes);
        if (cleaned.length < jpegBytes.length) {
            TinderHooks.recordHit(TinderPatchFeature.TINDER_PRE_UPLOAD_EXIF_STRIP.featureId);
        }
        return cleaned;
    }

    public static byte[] stripStreamIfEnabled(InputStream in) throws IOException {
        if (in == null) return new byte[0];
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int read;
        while ((read = in.read(buf)) != -1) {
            raw.write(buf, 0, read);
        }
        return stripJpegExifIfEnabled(raw.toByteArray());
    }

    private static byte[] stripJpegMetadataUnconditional(byte[] data) {
        if (!isValidJpegHeader(data)) return data;
        int n = data.length;
        ByteArrayOutputStream out = new ByteArrayOutputStream(n);
        out.write(0xFF);
        out.write(0xD8);

        int pos = 2;
        while (pos + 1 < n) {
            if ((data[pos] & 0xFF) != 0xFF) {
                out.write(data, pos, n - pos);
                break;
            }
            while (pos < n && (data[pos] & 0xFF) == 0xFF) pos++;
            if (pos >= n) break;
            int marker = data[pos++] & 0xFF;

            if (marker == 0xD9) {
                out.write(0xFF);
                out.write(0xD9);
                break;
            }
            if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD8)) {
                out.write(0xFF);
                out.write(marker);
                continue;
            }
            if (pos + 2 > n) return data;
            int segLen = ((data[pos] & 0xFF) << 8) | (data[pos + 1] & 0xFF);
            if (segLen < 2 || pos + segLen > n) return data;

            boolean drop = (marker == 0xE1) || (marker == 0xED) || (marker == 0xFE);
            if (marker == 0xDA) { // Start of Scan — copy through EOI, drop trailing payload
                out.write(0xFF);
                out.write(marker);
                int eoiEnd = findEoiOffset(data, pos + segLen);
                int copyEnd = eoiEnd > 0 ? eoiEnd : n;
                out.write(data, pos, copyEnd - pos);
                break;
            }
            if (!drop) {
                out.write(0xFF);
                out.write(marker);
                out.write(data, pos, segLen);
            }
            pos += segLen;
        }
        return out.toByteArray();
    }

    private static boolean isValidJpegHeader(byte[] data) {
        return data != null && data.length >= 4
                && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8;
    }

    private static int findEoiOffset(byte[] data, int from) {
        for (int i = Math.max(0, from); i + 1 < data.length; i++) {
            if ((data[i] & 0xFF) == 0xFF && (data[i + 1] & 0xFF) == 0xD9) {
                return i + 2;
            }
        }
        return -1;
    }

    private static boolean startsWithAscii(byte[] data, int offset, int len, String prefix) {
        byte[] p = prefix.getBytes(StandardCharsets.US_ASCII);
        if (len < p.length || offset + p.length > data.length) return false;
        for (int i = 0; i < p.length; i++) {
            if (data[offset + i] != p[i]) return false;
        }
        return true;
    }

    private static boolean containsGpsHint(byte[] data, int offset, int len) {
        // Check for GPS IFD pointer tag (0x8825 in BE or LE) or ASCII "GPS" marker inside APP1
        int end = Math.min(data.length, offset + len);
        for (int i = offset; i + 1 < end; i++) {
            int b0 = data[i] & 0xFF;
            int b1 = data[i + 1] & 0xFF;
            if ((b0 == 0x88 && b1 == 0x25) || (b0 == 0x25 && b1 == 0x88)) {
                return true;
            }
            if (i + 2 < end && b0 == 'G' && b1 == 'P' && (data[i + 2] & 0xFF) == 'S') {
                return true;
            }
        }
        return false;
    }

    // =========================================================================
    // 5. TINDER_OFFLINE_SAFETY_CHECKLIST — Offline Date Safety & Meeting Checklist
    // =========================================================================

    public static boolean isSafetyChecklistActive() {
        return TinderSettings.isFeatureActive(TinderPatchFeature.TINDER_OFFLINE_SAFETY_CHECKLIST);
    }

    public static List<String> getBuiltInSafetyTips(boolean vietnamese) {
        if (vietnamese) {
            return Arrays.asList(
                    "Chia sẻ địa điểm & giờ hẹn cho bạn thân hoặc người nhà",
                    "Chọn quán công cộng đông người, đủ ánh sáng cho buổi gặp đầu",
                    "Chủ động phương tiện đi lại cả chiều đi và chiều về",
                    "Gọi video ngắn xác nhận trước khi gặp trực tiếp",
                    "Giữ pin điện thoại đầy và hẹn tin nhắn kiểm tra an toàn"
            );
        }
        return Arrays.asList(
                "Share live location, venue & check-in time with a trusted friend",
                "Choose a busy, well-lit public venue for the first meeting",
                "Arrange your own transportation both to and from the date",
                "Do a quick video call before meeting in person",
                "Keep phone charged and schedule a safety check-in text"
        );
    }

    public static synchronized List<SafetyChecklistItem> getSafetyChecklist() {
        List<SafetyChecklistItem> out = new ArrayList<>();
        if (!isSafetyChecklistActive()) return out;
        SharedPreferences p = safetyPrefs;
        if (p == null) return out;
        String raw = p.getString(KEY_SAFETY_ITEMS, "");
        if (raw == null || raw.isEmpty()) return out;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && out.size() < MAX_SAFETY_ITEMS; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = TinderVaultStore.sanitizeNoteId(o.optString("id", ""));
                String title = TinderVaultStore.sanitizeText(o.optString("title", ""), MAX_SAFETY_TITLE_LEN, false);
                String note = TinderVaultStore.sanitizeText(o.optString("note", ""), MAX_SAFETY_NOTE_LEN, true);
                boolean checked = o.optBoolean("checked", false);
                long ts = o.optLong("ts", 0L);
                if (!id.isEmpty() && !title.isEmpty()) {
                    out.add(new SafetyChecklistItem(id, title, note, checked, ts));
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    public static synchronized boolean addSafetyItem(String rawTitle, String rawNote) {
        if (!isSafetyChecklistActive()) return false;
        SharedPreferences p = safetyPrefs;
        if (p == null) return false;
        String title = TinderVaultStore.sanitizeText(rawTitle, MAX_SAFETY_TITLE_LEN, false);
        String note = TinderVaultStore.sanitizeText(rawNote, MAX_SAFETY_NOTE_LEN, true);
        if (title.isEmpty()) return false;

        List<SafetyChecklistItem> items = getSafetyChecklist();
        long now = System.currentTimeMillis();
        String id = "safe_" + now + "_" + SAFETY_SEQ.getAndIncrement();
        items.add(0, new SafetyChecklistItem(id, title, note, false, now));
        while (items.size() > MAX_SAFETY_ITEMS) {
            items.remove(items.size() - 1);
        }
        boolean saved = saveSafetyItemsLocked(p, items);
        if (saved) {
            TinderHooks.recordHit(TinderPatchFeature.TINDER_OFFLINE_SAFETY_CHECKLIST.featureId);
        }
        return saved;
    }

    public static synchronized boolean toggleSafetyItemChecked(String id) {
        if (!isSafetyChecklistActive()) return false;
        SharedPreferences p = safetyPrefs;
        if (p == null || id == null || id.isEmpty()) return false;
        List<SafetyChecklistItem> items = getSafetyChecklist();
        boolean changed = false;
        for (int i = 0; i < items.size(); i++) {
            SafetyChecklistItem cur = items.get(i);
            if (id.equals(cur.id)) {
                items.set(i, new SafetyChecklistItem(
                        cur.id, cur.title, cur.note, !cur.checked, System.currentTimeMillis()));
                changed = true;
                break;
            }
        }
        if (changed) {
            TinderHooks.recordHit(TinderPatchFeature.TINDER_OFFLINE_SAFETY_CHECKLIST.featureId);
            return saveSafetyItemsLocked(p, items);
        }
        return false;
    }

    public static synchronized boolean deleteSafetyItem(String id) {
        if (!isSafetyChecklistActive()) return false;
        SharedPreferences p = safetyPrefs;
        if (p == null || id == null || id.isEmpty()) return false;
        List<SafetyChecklistItem> items = getSafetyChecklist();
        boolean removed = false;
        for (int i = items.size() - 1; i >= 0; i--) {
            if (id.equals(items.get(i).id)) {
                items.remove(i);
                removed = true;
            }
        }
        return removed && saveSafetyItemsLocked(p, items);
    }

    public static synchronized void clearSafetyChecklist() {
        SharedPreferences p = safetyPrefs;
        if (p != null) {
            p.edit().remove(KEY_SAFETY_ITEMS).apply();
        }
    }

    public static void openSafetyChecklistDialog(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (!isSafetyChecklistActive()) return;
        try {
            boolean vi = TinderI18n.isVietnamese();
            StringBuilder sb = new StringBuilder();
            sb.append(TinderI18n.t("Quick Date Safety Steps:\n", "Các bước an toàn khi gặp mặt:\n"));
            for (String tip : getBuiltInSafetyTips(vi)) {
                sb.append("• ").append(tip).append('\n');
            }
            List<SafetyChecklistItem> saved = getSafetyChecklist();
            if (!saved.isEmpty()) {
                sb.append('\n').append(TinderI18n.t("Your Offline Meeting Notes:\n", "Ghi chú buổi hẹn ngoại tuyến của bạn:\n"));
                for (SafetyChecklistItem item : saved) {
                    sb.append(item.checked ? "[x] " : "[ ] ").append(item.title);
                    if (!item.note.isEmpty()) {
                        sb.append(" — ").append(item.note);
                    }
                    sb.append('\n');
                }
            }
            AlertDialog d = new AlertDialog.Builder(activity)
                    .setTitle(TinderI18n.t("Offline Date Safety Checklist", "Danh mục an toàn hẹn hò"))
                    .setMessage(sb.toString().trim())
                    .setPositiveButton(TinderI18n.t("Close", "Đóng"), null)
                    .create();
            TinderAppLock.secureDialog(d);
            TinderAppLock.trackOwnedDialog(d);
            d.show();
            TinderHooks.recordHit(TinderPatchFeature.TINDER_OFFLINE_SAFETY_CHECKLIST.featureId);
        } catch (Throwable e) {
            TinderLogger.warn("Failed to open Date Safety Checklist dialog", e);
        }
    }

    private static boolean saveSafetyItemsLocked(SharedPreferences p, List<SafetyChecklistItem> items) {
        try {
            JSONArray arr = new JSONArray();
            for (SafetyChecklistItem item : items) {
                JSONObject o = new JSONObject();
                o.put("id", item.id);
                o.put("title", item.title);
                o.put("note", item.note);
                o.put("checked", item.checked);
                o.put("ts", item.updatedAtMs);
                arr.put(o);
            }
            p.edit().putString(KEY_SAFETY_ITEMS, arr.toString()).commit();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static int dp(Context ctx, int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, ctx.getResources().getDisplayMetrics()));
    }
}
