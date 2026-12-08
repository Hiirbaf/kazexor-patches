package app.zaxor.extension.instagram;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wave V runtime engine and DEX bridge helpers for all 16 Instagram X0R Wave V capabilities:
 * <ol>
 *   <li>Ambient light backdrop (static 4x4 sampled glow, zero bitmap allocation/leak)</li>
 *   <li>Blur letterbox bars around Reels (API 31+ reflective RenderEffect, API 26-30 gradient fill)</li>
 *   <li>Hide Followers and Following counts on profiles</li>
 *   <li>Hide hidden DM requests button</li>
 *   <li>Hide pinned author comments on Reels</li>
 *   <li>Hide Reels bottom comment bar</li>
 *   <li>Hide Reels Follow button</li>
 *   <li>Hide Save buttons on posts and Reels</li>
 *   <li>Resume Reels after scrolling back (bounded LRU position cache)</li>
 *   <li>Find the Reel you came from (originating Reel ID tracker &amp; highlight)</li>
 *   <li>Explore without personalization (Tigon URI &amp; URL query sanitizer)</li>
 *   <li>Keep Story buttons below the Story (font-scale layout margin stabilization)</li>
 *   <li>Swipe left on Reels to open profile (horizontal gesture shortcut)</li>
 *   <li>Swipe through photos and posts in chat (bounded per-thread non-ephemeral media ring buffer)</li>
 *   <li>Customize three-dot overflow menu items (clutter filtering + optional move-Save-to-overflow)</li>
 *   <li>Reels quick Interested and Not Interested pills (inline feedback pills + local suppression)</li>
 * </ol>
 *
 * Strictly Android API 26+ clean (zero direct API 27+ calls without reflection/SDK guards),
 * zero hardcoded obfuscated class names, zero hardcoded resource hex IDs, and fully reversible
 * when any feature is toggled OFF or Master Pause is active.
 */
public final class InstagramWaveVHelpers {
    private static final String PREFS_NAME = "zaxor_instagram_wavev";
    private static final String PREF_HIDDEN_OVERFLOW_CSV = "ig_wv_hidden_overflow_csv";
    private static final String PREF_MOVE_SAVE_TO_OVERFLOW = "ig_wv_move_save_to_overflow";
    private static final String PREF_NOT_INTERESTED_REELS = "ig_wv_not_interested_reels";

    // Unique view tags ("ZXV*") so every UI modification is idempotent and cleanly reversible.
    private static final int TAG_AMBIENT_ORIG_BG = 0x5A585631;      // "ZXV1"
    private static final int TAG_AMBIENT_APPLIED = 0x5A585632;      // "ZXV2"
    private static final int TAG_LETTERBOX_BLUR_VIEW = 0x5A585633;  // "ZXV3"
    private static final int TAG_ORIG_VISIBILITY = 0x5A585634;      // "ZXV4"
    private static final int TAG_STORY_ORIG_MARGIN = 0x5A585635;    // "ZXV5"
    private static final int TAG_ORIGIN_REEL_PILL = 0x5A585636;     // "ZXV6"
    private static final int TAG_INTEREST_PILLS_BAR = 0x5A585637;   // "ZXV7"

    private static final int MAX_REEL_RESUME_ENTRIES = 128;
    private static final int MIN_RESUME_POSITION_MS = 1_500;
    private static final int END_OF_REEL_MARGIN_MS = 1_200;
    private static final long ORIGINATING_REEL_TTL_MS = 15L * 60_000L;
    private static final int MAX_CHAT_THREADS = 16;
    private static final int MAX_CHAT_MEDIA_PER_THREAD = 64;
    private static final int MAX_FEEDBACK_ENTRIES = 256;

    // Verified Pando LiveTreeJNI field hashCodes
    private static final int HASH_HAS_PINNED_COMMENTS = "has_pinned_comments".hashCode();
    private static final int HASH_IS_PINNED_BY_CREATOR = "is_pinned_by_creator".hashCode();
    private static final int HASH_CAN_VIEWER_SAVE = "can_viewer_save".hashCode();

    private static final Pattern MEDIA_PK_PATTERN =
            Pattern.compile("(?:media_id|reel_id|pk|id)[=:\"]+(\\d{8,24})");

    private static final Set<String> PROFILE_COUNT_VIEW_NAMES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "profile_header_followers_stacked_familiar",
            "profile_header_following_stacked_familiar",
            "profile_header_familiar_followers_value",
            "profile_header_familiar_following_value",
            "row_profile_header_textview_followers_count",
            "row_profile_header_textview_following_count",
            "row_profile_header_followers_container",
            "row_profile_header_following_container"
    )));

    private static final Set<String> EXPLORE_PERSONALIZATION_PARAMS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "seed_media_id",
            "seed_author_id",
            "personalized",
            "personalization_seed",
            "recommendation_seed",
            "rec_seed",
            "interest_seed",
            "client_seen_media_ids",
            "seen_media_ids",
            "rank_token",
            "ranking_session_id",
            "affinity_seed"
    )));

    private static final Set<String> DEFAULT_CLUTTER_OVERFLOW_OPTIONS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "WHY_YOU_ARE_SEEING_THIS",
            "ABOUT_THIS_ACCOUNT",
            "QR_CODE",
            "MANAGE_INTERESTS",
            "REMIX",
            "SEQUENCE",
            "BOOST_POST"
    )));

    private static final Set<String> PROTECTED_OVERFLOW_OPTIONS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "REPORT",
            "BLOCK",
            "UNFOLLOW",
            "DELETE",
            "DOWNLOAD",
            "SAVE",
            "UNSAVE"
    )));

    private static final Handler MAIN_HANDLER = createMainHandler();
    private static final Object PREF_LOCK = new Object();

    // 1. Ambient backdrop state (sampled ARGB int only — zero Bitmap references held!)
    private static volatile int lastSampledAmbientGlowArgb = 0x441E293B;

    // 2. Reflective API 31+ RenderEffect lookup cache (AnimalSniffer API 26 safe)
    private static volatile boolean renderEffectResolved = false;
    private static volatile Method mCreateBlurEffect = null;
    private static volatile Method mSetRenderEffect = null;
    private static volatile Object tileModeClamp = null;

    // 9. Resume Reels after scroll LRU cache (reelId -> positionMs)
    private static final Map<String, Integer> REEL_RESUME_LRU = Collections.synchronizedMap(
            new LinkedHashMap<String, Integer>(32, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
                    return size() > MAX_REEL_RESUME_ENTRIES;
                }
            });
    private static final Map<Object, String> PLAYER_TO_REEL_ID = Collections.synchronizedMap(new WeakHashMap<Object, String>());
    private static final Map<Object, Long> PLAYER_START_ELAPSED = Collections.synchronizedMap(new WeakHashMap<Object, Long>());

    // 10. Find originating Reel state
    private static volatile String currentActiveReelId = null;
    private static volatile String currentActiveReelCreator = null;
    private static volatile String originatingReelId = null;
    private static volatile String originatingReelCreator = null;
    private static volatile long originatingReelRecordedAtMs = 0L;

    // 13. Swipe-left on Reels gesture tracking
    private static volatile float swipeDownX = -1f;
    private static volatile float swipeDownY = -1f;
    private static volatile long swipeDownElapsedMs = 0L;
    private static volatile boolean swipeTrackingActive = false;

    // 14. Bounded per-thread non-ephemeral chat media gallery ring buffers
    private static final Map<String, List<ChatMediaItem>> CHAT_MEDIA_BUFFERS = Collections.synchronizedMap(
            new LinkedHashMap<String, List<ChatMediaItem>>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, List<ChatMediaItem>> eldest) {
                    return size() > MAX_CHAT_THREADS;
                }
            });

    // 15. Optional in-memory overrides (backed by SharedPreferences when app context exists)
    private static volatile Boolean moveSaveToOverflowOverride = null;
    private static volatile Set<String> hiddenOverflowOverride = null;

    // 16. Quick Interested / Not Interested feedback ledgers
    private static final Set<String> INTERESTED_REELS = Collections.synchronizedSet(new LinkedHashSet<String>());
    private static final Set<String> NOT_INTERESTED_REELS = Collections.synchronizedSet(new LinkedHashSet<String>());
    private static volatile boolean notInterestedHydrated = false;

    /** Immutable record of a single permanent (non-ephemeral) media item shared in a DM thread. */
    public static final class ChatMediaItem {
        public final String mediaId;
        public final String mediaUrl;
        public final boolean isVideo;

        public ChatMediaItem(String mediaId, String mediaUrl, boolean isVideo) {
            this.mediaId = mediaId;
            this.mediaUrl = mediaUrl;
            this.isVideo = isVideo;
        }
    }

    private InstagramWaveVHelpers() {
    }

    private static Handler createMainHandler() {
        try {
            Looper looper = Looper.getMainLooper();
            return looper != null ? new Handler(looper) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static SharedPreferences prefs() {
        Context ctx = InstagramRuntime.getAppContext();
        if (ctx == null) return null;
        try {
            return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static long nowElapsedMs() {
        try {
            long v = SystemClock.elapsedRealtime();
            if (v > 0L) return v;
        } catch (Throwable ignored) {
        }
        return System.currentTimeMillis();
    }

    private static void toastOnMain(final String message) {
        final Context ctx = InstagramRuntime.getAppContext();
        if (ctx == null || message == null || message.isEmpty() || MAIN_HANDLER == null) return;
        MAIN_HANDLER.post(new Runnable() {
            @Override
            public void run() {
                try {
                    Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private static String resolveEntryName(Context ctx, int id) {
        if (ctx == null || id == View.NO_ID || id <= 0) return "";
        try {
            String name = ctx.getResources().getResourceEntryName(id);
            return name != null ? name.toLowerCase(Locale.ROOT) : "";
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static boolean isReelsScreenActive(Activity activity) {
        if (activity == null) return false;
        String cls = activity.getClass().getName().toLowerCase(Locale.ROOT);
        if (cls.contains("clips") || cls.contains("reel")) return true;
        try {
            View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
            if (decor instanceof ViewGroup) {
                View clipsView = findViewByNameContains(activity, (ViewGroup) decor, "clips_viewer", 0);
                if (clipsView != null && clipsView.isShown()) return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static View findViewByNameContains(Context ctx, ViewGroup root, String needle, int depth) {
        if (root == null || depth > 10) return null;
        int count = root.getChildCount();
        for (int i = 0; i < count; i++) {
            View child = root.getChildAt(i);
            if (child == null) continue;
            String name = resolveEntryName(ctx, child.getId());
            if (!name.isEmpty() && name.contains(needle)) {
                return child;
            }
            if (child instanceof ViewGroup) {
                View found = findViewByNameContains(ctx, (ViewGroup) child, needle, depth + 1);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void setViewHiddenReversibly(View view, boolean hide) {
        if (view == null) return;
        try {
            if (hide) {
                if (view.getTag(TAG_ORIG_VISIBILITY) == null) {
                    view.setTag(TAG_ORIG_VISIBILITY, Integer.valueOf(view.getVisibility()));
                }
                if (view.getVisibility() != View.GONE) {
                    view.setVisibility(View.GONE);
                }
            } else {
                Object saved = view.getTag(TAG_ORIG_VISIBILITY);
                if (saved instanceof Integer) {
                    view.setVisibility((Integer) saved);
                    view.setTag(TAG_ORIG_VISIBILITY, null);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // ── 1. AMBIENT_LIGHT_BACKDROP ──────────────────────────────────────────────

    /**
     * Pure static ARGB glow computation from sampled pixel integers (zero Bitmap copies, zero native calls).
     * Clamps luminance to a subtle ambient tint when ON; returns 0 (transparent / stock) when OFF.
     */
    public static int computeAmbientGlowColor(int[] sampleArgbPixels) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.AMBIENT_LIGHT_BACKDROP)) {
            return 0;
        }
        if (sampleArgbPixels == null || sampleArgbPixels.length == 0) {
            return lastSampledAmbientGlowArgb;
        }
        long sumR = 0L;
        long sumG = 0L;
        long sumB = 0L;
        int count = 0;
        int limit = Math.min(sampleArgbPixels.length, 64);
        for (int i = 0; i < limit; i++) {
            int argb = sampleArgbPixels[i];
            int a = (argb >>> 24) & 0xFF;
            if (a < 16) continue;
            sumR += (argb >>> 16) & 0xFF;
            sumG += (argb >>> 8) & 0xFF;
            sumB += argb & 0xFF;
            count++;
        }
        if (count == 0) {
            return lastSampledAmbientGlowArgb;
        }
        int avgR = (int) (sumR / count);
        int avgG = (int) (sumG / count);
        int avgB = (int) (sumB / count);
        // Attenuate into a dark tasteful ambient glow (max channel ~96) so foreground UI remains crisp
        int glowR = Math.min(96, Math.max(12, (avgR * 38) / 100));
        int glowG = Math.min(96, Math.max(12, (avgG * 38) / 100));
        int glowB = Math.min(96, Math.max(12, (avgB * 38) / 100));
        int glowArgb = (0x58 << 24) | (glowR << 16) | (glowG << 8) | glowB;
        lastSampledAmbientGlowArgb = glowArgb;
        return glowArgb;
    }

    /**
     * DEX bridge invoked when an IgImageView receives a Bitmap. Samples a 4x4 grid directly
     * without allocating or retaining any Bitmap copy, then updates the ambient glow tint.
     */
    public static void sampleBitmapForAmbientBackdrop(View view, Bitmap bitmap) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.AMBIENT_LIGHT_BACKDROP)) {
            if (view != null) {
                applyAmbientBackdropToView(view);
            }
            return;
        }
        if (bitmap == null || bitmap.isRecycled()) return;
        try {
            int w = bitmap.getWidth();
            int h = bitmap.getHeight();
            if (w <= 0 || h <= 0) return;
            int[] samples = new int[16];
            int idx = 0;
            for (int gy = 0; gy < 4; gy++) {
                int y = Math.min(h - 1, ((gy * 2 + 1) * h) / 8);
                for (int gx = 0; gx < 4; gx++) {
                    int x = Math.min(w - 1, ((gx * 2 + 1) * w) / 8);
                    samples[idx++] = bitmap.getPixel(x, y);
                }
            }
            computeAmbientGlowColor(samples);
            if (view != null) {
                applyAmbientBackdropToView(view);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * DEX bridge invoked on RoundedCornerMediaFrameLayout attach and activity decor pass.
     * Applies a subtle static sampled-color radial/vertical ambient glow when ON, and restores
     * the exact saved stock background when OFF.
     */
    public static void applyAmbientBackdropToView(View view) {
        if (view == null) return;
        try {
            boolean active = InstagramSettings.isActive(InstagramPatchFeature.AMBIENT_LIGHT_BACKDROP);
            if (!active) {
                if (Boolean.TRUE.equals(view.getTag(TAG_AMBIENT_APPLIED))) {
                    Object orig = view.getTag(TAG_AMBIENT_ORIG_BG);
                    view.setBackground(orig instanceof Drawable ? (Drawable) orig : null);
                    view.setTag(TAG_AMBIENT_ORIG_BG, null);
                    view.setTag(TAG_AMBIENT_APPLIED, null);
                }
                return;
            }
            if (!Boolean.TRUE.equals(view.getTag(TAG_AMBIENT_APPLIED))) {
                view.setTag(TAG_AMBIENT_ORIG_BG, view.getBackground());
                view.setTag(TAG_AMBIENT_APPLIED, Boolean.TRUE);
            }
            int glow = lastSampledAmbientGlowArgb;
            int outer = glow & 0x00FFFFFF; // fade to transparent
            GradientDrawable bg = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{glow, outer, glow}
            );
            view.setBackground(bg);
        } catch (Throwable ignored) {
        }
    }

    public static int getLastSampledAmbientGlowArgb() {
        return lastSampledAmbientGlowArgb;
    }

    // ── 2. BLUR_REELS_LETTERBOX_BARS ───────────────────────────────────────────

    /**
     * Resolves the letterbox blur strategy for the given Android SDK level:
     * "render_effect" on API 31+, "gradient_fallback" on API 26-30, or "stock" when OFF.
     */
    public static String resolveLetterboxBlurStrategy(int sdkInt) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.BLUR_REELS_LETTERBOX_BARS)) {
            return "stock";
        }
        return sdkInt >= 31 ? "render_effect" : "gradient_fallback";
    }

    /** Returns true when container and video content aspect ratios leave visible >= 4% letterbox bars. */
    public static boolean shouldApplyLetterboxBlur(int containerW, int containerH, int contentW, int contentH) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.BLUR_REELS_LETTERBOX_BARS)) {
            return false;
        }
        if (containerW <= 0 || containerH <= 0 || contentW <= 0 || contentH <= 0) {
            return false;
        }
        float containerRatio = (float) containerW / (float) containerH;
        float contentRatio = (float) contentW / (float) contentH;
        float delta = Math.abs(containerRatio - contentRatio) / Math.max(containerRatio, contentRatio);
        return delta >= 0.04f;
    }

    private static void ensureRenderEffectReflection() {
        if (renderEffectResolved) return;
        synchronized (InstagramWaveVHelpers.class) {
            if (renderEffectResolved) return;
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    Class<?> reCls = Class.forName("android.graphics.RenderEffect");
                    Class<?> tmCls = Class.forName("android.graphics.Shader$TileMode");
                    mCreateBlurEffect = reCls.getMethod("createBlurEffect", float.class, float.class, tmCls);
                    mSetRenderEffect = View.class.getMethod("setRenderEffect", reCls);
                    tileModeClamp = tmCls.getField("CLAMP").get(null);
                } catch (Throwable ignored) {
                    mCreateBlurEffect = null;
                    mSetRenderEffect = null;
                    tileModeClamp = null;
                }
            }
            renderEffectResolved = true;
        }
    }

    private static boolean applyReflectiveRenderEffectBlur(View target, float radiusPx) {
        if (target == null || Build.VERSION.SDK_INT < 31) return false;
        ensureRenderEffectReflection();
        if (mCreateBlurEffect == null || mSetRenderEffect == null || tileModeClamp == null) {
            return false;
        }
        try {
            Object effect = radiusPx > 0f
                    ? mCreateBlurEffect.invoke(null, radiusPx, radiusPx, tileModeClamp)
                    : null;
            mSetRenderEffect.invoke(target, effect);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * DEX bridge invoked from IgFragmentActivity window focus / activity resume.
     * Installs or removes a lightweight letterbox blur backdrop behind the Reels viewer surface.
     */
    public static void applyReelsLetterboxBlur(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        try {
            View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
            if (!(decor instanceof ViewGroup)) return;
            ViewGroup root = (ViewGroup) decor;
            View existing = root.findViewWithTag(TAG_LETTERBOX_BLUR_VIEW);
            boolean active = InstagramSettings.isActive(InstagramPatchFeature.BLUR_REELS_LETTERBOX_BARS);
            if (!active || !isReelsScreenActive(activity)) {
                if (existing != null) {
                    applyReflectiveRenderEffectBlur(existing, 0f);
                    if (existing.getParent() instanceof ViewGroup) {
                        ((ViewGroup) existing.getParent()).removeView(existing);
                    }
                }
                return;
            }
            View clipsContainer = findViewByNameContains(activity, root, "clips_viewer", 0);
            ViewGroup host = (clipsContainer instanceof ViewGroup) ? (ViewGroup) clipsContainer : root;
            View backdrop = host.findViewWithTag(TAG_LETTERBOX_BLUR_VIEW);
            if (backdrop == null) {
                backdrop = new View(activity);
                backdrop.setTag(TAG_LETTERBOX_BLUR_VIEW);
                backdrop.setClickable(false);
                backdrop.setFocusable(false);
                host.addView(backdrop, 0, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                ));
            }
            int glow = lastSampledAmbientGlowArgb;
            int mid = (0x88 << 24) | (glow & 0x00FFFFFF);
            int edge = (0xCC << 24) | (glow & 0x00FFFFFF);
            GradientDrawable grad = new GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{edge, mid, edge}
            );
            backdrop.setBackground(grad);
            if ("render_effect".equals(resolveLetterboxBlurStrategy(Build.VERSION.SDK_INT))) {
                applyReflectiveRenderEffectBlur(backdrop, 28f);
            }
        } catch (Throwable ignored) {
        }
    }

    // ── 3. HIDE_PROFILE_FOLLOWER_COUNTS ────────────────────────────────────────

    public static boolean shouldHideProfileFollowerCounts() {
        return InstagramSettings.isActive(InstagramPatchFeature.HIDE_PROFILE_FOLLOWER_COUNTS);
    }

    public static boolean shouldHideProfileFollowerCountView(String entryName) {
        if (!shouldHideProfileFollowerCounts() || entryName == null || entryName.isEmpty()) {
            return false;
        }
        String lower = entryName.toLowerCase(Locale.ROOT);
        return PROFILE_COUNT_VIEW_NAMES.contains(lower)
                || (lower.contains("profile_header") && (lower.contains("followers") || lower.contains("following")));
    }

    public static CharSequence filterProfileCountText(String entryName, CharSequence stockText) {
        if (shouldHideProfileFollowerCountView(entryName)) {
            return "";
        }
        return stockText;
    }

    /**
     * DEX bridge invoked safely on ProfileHeaderBinderGroup.bindView row views and activity decor pass.
     * Hides Followers/Following stat views when ON and restores their original visibility when OFF.
     */
    public static void applyProfileFollowerCountsVisibility(View headerView) {
        if (headerView == null) return;
        Context ctx = headerView.getContext();
        boolean hide = shouldHideProfileFollowerCounts();
        walkProfileCounts(ctx, headerView, hide, 0);
    }

    private static void walkProfileCounts(Context ctx, View view, boolean hide, int depth) {
        if (view == null || depth > 8) return;
        String entry = resolveEntryName(ctx, view.getId());
        if (!entry.isEmpty() && (PROFILE_COUNT_VIEW_NAMES.contains(entry)
                || (entry.contains("profile_header") && (entry.contains("followers") || entry.contains("following"))))) {
            setViewHiddenReversibly(view, hide);
        }
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                walkProfileCounts(ctx, vg.getChildAt(i), hide, depth + 1);
            }
        }
    }

    // ── 4. HIDE_HIDDEN_DM_REQUESTS ─────────────────────────────────────────────

    public static boolean shouldHideHiddenDmRequests() {
        return InstagramSettings.isActive(InstagramPatchFeature.HIDE_HIDDEN_DM_REQUESTS);
    }

    /** Used by Direct Inbox section filter hook to drop hidden/spam message request sections. */
    public static boolean shouldHideInboxSectionName(String sectionName) {
        if (!shouldHideHiddenDmRequests() || sectionName == null || sectionName.isEmpty()) {
            return false;
        }
        String upper = sectionName.toUpperCase(Locale.ROOT);
        return upper.contains("HIDDEN_REQUEST")
                || upper.contains("SPAM_REQUEST")
                || upper.contains("FILTERED_REQUEST")
                || "HIDDEN_WORDS_REQUESTS".equals(upper);
    }

    public static boolean shouldHideHiddenRequestsEntryName(String entryName) {
        if (!shouldHideHiddenDmRequests() || entryName == null || entryName.isEmpty()) {
            return false;
        }
        String lower = entryName.toLowerCase(Locale.ROOT);
        return lower.contains("hidden_requests")
                || lower.contains("hidden_words_requests")
                || lower.contains("spam_requests")
                || lower.contains("filtered_requests");
    }

    // ── 5. HIDE_REEL_AUTHOR_COMMENTS ───────────────────────────────────────────

    public static boolean shouldHideReelAuthorComments() {
        return InstagramSettings.isActive(InstagramPatchFeature.HIDE_REEL_AUTHOR_COMMENTS);
    }

    /**
     * Filters pinned creator / author comment overlays from Reels overlay comment lists.
     * Preserves regular viewer comments and returns the original list untouched when OFF.
     */
    @SuppressWarnings("unchecked")
    public static List filterReelOverlayComments(List comments, String reelAuthorHandle) {
        if (comments == null || comments.isEmpty() || !shouldHideReelAuthorComments()) {
            return comments;
        }
        String authorNorm = normalizeHandle(reelAuthorHandle);
        List<Object> kept = new ArrayList<>(comments.size());
        boolean dropped = false;
        for (Object item : comments) {
            if (isPinnedAuthorCommentEntry(item, authorNorm)) {
                dropped = true;
                continue;
            }
            kept.add(item);
        }
        return dropped ? kept : comments;
    }

    private static boolean isPinnedAuthorCommentEntry(Object entry, String authorNorm) {
        if (entry == null) return false;
        String desc = entry.toString().toLowerCase(Locale.ROOT);
        if (desc.contains("is_pinned=true")
                || desc.contains("pinned_by_creator=true")
                || desc.contains("author_comment")
                || desc.contains("creator_pinned")) {
            return true;
        }
        if (authorNorm != null && !authorNorm.isEmpty()) {
            if (desc.contains("author=" + authorNorm)
                    || desc.contains("username=" + authorNorm)
                    || desc.contains("@" + authorNorm)) {
                return true;
            }
        }
        return false;
    }

    // ── 6. HIDE_REELS_COMMENT_BAR ──────────────────────────────────────────────

    public static boolean shouldHideReelsCommentBar() {
        return InstagramSettings.isActive(InstagramPatchFeature.HIDE_REELS_COMMENT_BAR);
    }

    public static boolean isReelsCommentBarEntryName(String entryName) {
        if (entryName == null || entryName.isEmpty()) return false;
        String lower = entryName.toLowerCase(Locale.ROOT);
        return lower.contains("clips_comment_composer")
                || lower.contains("clips_bottom_comment")
                || lower.contains("clips_inline_comment_bar")
                || lower.contains("reel_comment_input_bar");
    }

    // ── 7. HIDE_REELS_FOLLOW_BUTTON ────────────────────────────────────────────

    public static boolean shouldHideReelsFollowButton() {
        return InstagramSettings.isActive(InstagramPatchFeature.HIDE_REELS_FOLLOW_BUTTON);
    }

    /**
     * MobileConfig flag answer bridge for Reels inline Follow button (0x81126f00006726L).
     * Active when either HIDE_REELS_FOLLOW_BUTTON or CLEAN_UP_REELS is enabled; restores stock when OFF.
     */
    public static boolean hideReelsFollowButtonFlag(int stock) {
        if (shouldHideReelsFollowButton()
                || InstagramSettings.isActive(InstagramPatchFeature.CLEAN_UP_REELS)) {
            return false;
        }
        return stock != 0;
    }

    public static boolean isReelsFollowButtonEntryName(String entryName) {
        if (entryName == null || entryName.isEmpty()) return false;
        String lower = entryName.toLowerCase(Locale.ROOT);
        return lower.contains("clips_author_follow_button")
                || lower.contains("clips_follow_button")
                || lower.contains("reel_follow_button")
                || lower.contains("clips_inline_follow");
    }

    // ── 8. HIDE_SAVE_BUTTONS ───────────────────────────────────────────────────

    public static boolean shouldHideSaveButtons() {
        return InstagramSettings.isActive(InstagramPatchFeature.HIDE_SAVE_BUTTONS);
    }

    public static boolean isSaveButtonEntryName(String entryName) {
        if (entryName == null || entryName.isEmpty()) return false;
        String lower = entryName.toLowerCase(Locale.ROOT);
        return "row_feed_button_save".equals(lower)
                || "clips_ufi_save_button".equals(lower)
                || "reel_save_button".equals(lower)
                || "ufi_save_button".equals(lower)
                || lower.endsWith("_button_save");
    }

    /**
     * Shared Pando LiveTreeJNI boolean filter extension for Wave V features
     * (pinned creator comments + save button capability when Save isn't relocated to overflow).
     */
    public static Boolean filterWaveVPandoBoolean(int hashCode, Boolean original) {
        if (InstagramSettings.isMasterPaused()) {
            return original;
        }
        if ((hashCode == HASH_HAS_PINNED_COMMENTS || hashCode == HASH_IS_PINNED_BY_CREATOR)
                && shouldHideReelAuthorComments()) {
            return Boolean.FALSE;
        }
        if (hashCode == HASH_CAN_VIEWER_SAVE
                && shouldHideSaveButtons()
                && !shouldMoveSaveToOverflowMenu()) {
            return Boolean.FALSE;
        }
        return original;
    }

    // ── 9. RESUME_REELS_AFTER_SCROLL ───────────────────────────────────────────

    /** Patch-rewritable DEX stub to seek IgVideoPlayerImpl to a saved millisecond timestamp. */
    public static void seekPlayerToMs(Object player, int positionMs) {
        // Rewritten by resumeReelsAfterScrollPatch when IgVideoPlayerImpl.seekTo is present.
    }

    /** Patch-rewritable DEX stub to read IgVideoPlayerImpl current playback position in ms. */
    public static int getPlayerCurrentPositionMs(Object player) {
        if (player == null) return 0;
        Long started = PLAYER_START_ELAPSED.get(player);
        if (started == null) return 0;
        long delta = nowElapsedMs() - started;
        return delta > 0L && delta < 3_600_000L ? (int) delta : 0;
    }

    public static void recordReelPosition(String reelId, int positionMs, int durationMs) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.RESUME_REELS_AFTER_SCROLL)) return;
        if (reelId == null || reelId.trim().isEmpty()) return;
        String cleanId = reelId.trim();
        if (durationMs > 0 && positionMs >= Math.max(0, durationMs - END_OF_REEL_MARGIN_MS)) {
            REEL_RESUME_LRU.remove(cleanId);
            return;
        }
        if (positionMs >= MIN_RESUME_POSITION_MS) {
            REEL_RESUME_LRU.put(cleanId, Integer.valueOf(positionMs));
        }
    }

    public static int getSavedReelResumePositionMs(String reelId) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.RESUME_REELS_AFTER_SCROLL)) {
            return 0;
        }
        if (reelId == null || reelId.trim().isEmpty()) return 0;
        Integer pos = REEL_RESUME_LRU.get(reelId.trim());
        return pos != null ? pos.intValue() : 0;
    }

    public static void clearReelResumePosition(String reelId) {
        if (reelId != null && !reelId.trim().isEmpty()) {
            REEL_RESUME_LRU.remove(reelId.trim());
        }
    }

    /** DEX bridge invoked at entry of IgVideoPlayerImpl.playInternal(player, reason, ...). */
    public static void onReelPlayInternal(Object player, String reason) {
        if (player == null) return;
        String reelId = extractStableReelKey(player, reason);
        PLAYER_START_ELAPSED.put(player, Long.valueOf(nowElapsedMs()));
        if (reelId != null) {
            PLAYER_TO_REEL_ID.put(player, reelId);
            recordActiveReel(reelId, currentActiveReelCreator);
            int savedMs = getSavedReelResumePositionMs(reelId);
            if (savedMs >= MIN_RESUME_POSITION_MS && (reason == null || !reason.contains("user_replay"))) {
                seekPlayerToMs(player, savedMs);
            }
        }
    }

    public static void onReelPlayerPaused(Object player) {
        if (player == null || !InstagramSettings.isActive(InstagramPatchFeature.RESUME_REELS_AFTER_SCROLL)) return;
        String reelId = PLAYER_TO_REEL_ID.get(player);
        if (reelId == null) reelId = currentActiveReelId;
        int posMs = getPlayerCurrentPositionMs(player);
        if (reelId != null && posMs >= MIN_RESUME_POSITION_MS) {
            recordReelPosition(reelId, posMs, 0);
        }
    }

    public static void onReelPlayerEnded(Object player) {
        if (player == null) return;
        PLAYER_START_ELAPSED.remove(player);
        String reelId = PLAYER_TO_REEL_ID.remove(player);
        if (reelId != null) {
            REEL_RESUME_LRU.remove(reelId);
        }
    }

    private static String extractStableReelKey(Object obj, String fallbackReason) {
        if (obj != null) {
            String s = obj.toString();
            if (s != null) {
                Matcher m = MEDIA_PK_PATTERN.matcher(s);
                if (m.find()) {
                    return "reel_" + m.group(1);
                }
            }
        }
        if (fallbackReason != null) {
            Matcher m = MEDIA_PK_PATTERN.matcher(fallbackReason);
            if (m.find()) {
                return "reel_" + m.group(1);
            }
        }
        return currentActiveReelId;
    }

    // ── 10. FIND_ORIGINATING_REEL ──────────────────────────────────────────────

    public static void recordActiveReel(String reelId, String creatorHandle) {
        if (reelId != null && !reelId.trim().isEmpty()) {
            currentActiveReelId = reelId.trim();
        }
        String norm = normalizeHandle(creatorHandle);
        if (norm != null && !norm.isEmpty()) {
            currentActiveReelCreator = norm;
        }
    }

    /**
     * DEX bridge invoked when a profile screen loads (UserDetailFragment.onUserUpdatedFromNetworkCallback)
     * or right before swipe-left profile navigation. Snapshots the currently active Reel ID so the user
     * can find and return to the exact Reel they came from.
     */
    public static void onProfileOpenedFromNavigation(Object profileHost) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.FIND_ORIGINATING_REEL)) {
            originatingReelId = null;
            originatingReelCreator = null;
            originatingReelRecordedAtMs = 0L;
            return;
        }
        String activeId = currentActiveReelId;
        if (activeId != null && !activeId.isEmpty()) {
            originatingReelId = activeId;
            originatingReelCreator = currentActiveReelCreator;
            originatingReelRecordedAtMs = nowElapsedMs();
        }
    }

    public static String getOriginatingReelId() {
        if (!InstagramSettings.isActive(InstagramPatchFeature.FIND_ORIGINATING_REEL)) {
            return null;
        }
        String id = originatingReelId;
        if (id == null || id.isEmpty()) return null;
        long age = nowElapsedMs() - originatingReelRecordedAtMs;
        if (age < 0L || age > ORIGINATING_REEL_TTL_MS) {
            originatingReelId = null;
            return null;
        }
        return id;
    }

    public static String getOriginatingReelCreator() {
        return getOriginatingReelId() != null ? originatingReelCreator : null;
    }

    public static boolean isOriginatingReel(String candidateReelId) {
        if (candidateReelId == null || candidateReelId.trim().isEmpty()) return false;
        String orig = getOriginatingReelId();
        return orig != null && orig.equals(candidateReelId.trim());
    }

    public static void clearOriginatingReel() {
        originatingReelId = null;
        originatingReelCreator = null;
        originatingReelRecordedAtMs = 0L;
    }

    private static void syncOriginatingReelPill(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
        if (!(decor instanceof ViewGroup)) return;
        final ViewGroup root = (ViewGroup) decor;
        final View existing = root.findViewWithTag(TAG_ORIGIN_REEL_PILL);
        final String origId = getOriginatingReelId();
        boolean show = origId != null && !isReelsScreenActive(activity)
                && activity.getClass().getName().toLowerCase(Locale.ROOT).contains("instagram");
        if (!show) {
            if (existing != null && existing.getParent() instanceof ViewGroup) {
                ((ViewGroup) existing.getParent()).removeView(existing);
            }
            return;
        }
        if (existing != null) return;
        try {
            float dp = activity.getResources().getDisplayMetrics().density;
            TextView pill = new TextView(activity);
            pill.setTag(TAG_ORIGIN_REEL_PILL);
            pill.setText(InstagramI18n.t("↩ Quay lại Thước phim", "↩ Originating Reel"));
            pill.setTextColor(0xFFFFFFFF);
            pill.setTextSize(11.5f);
            pill.setPadding((int) (14 * dp), (int) (7 * dp), (int) (14 * dp), (int) (7 * dp));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xD8111827);
            bg.setCornerRadius(20 * dp);
            bg.setStroke((int) Math.max(1f, dp), 0x8838BDF8);
            pill.setBackground(bg);
            pill.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    clearOriginatingReel();
                    try {
                        if (v.getParent() instanceof ViewGroup) {
                            ((ViewGroup) v.getParent()).removeView(v);
                        }
                        activity.onBackPressed();
                    } catch (Throwable ignored) {
                    }
                }
            });
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.START
            );
            lp.leftMargin = (int) (14 * dp);
            lp.bottomMargin = (int) (78 * dp);
            root.addView(pill, lp);
        } catch (Throwable ignored) {
        }
    }

    // ── 11. EXPLORE_WITHOUT_PERSONALIZATION ────────────────────────────────────

    public static boolean shouldUseNonPersonalizedExplore() {
        return InstagramSettings.isActive(InstagramPatchFeature.EXPLORE_WITHOUT_PERSONALIZATION);
    }

    private static boolean isExplorePath(String path) {
        if (path == null || path.isEmpty()) return false;
        String lower = path.toLowerCase(Locale.ROOT);
        return lower.contains("/discover/topical_explore")
                || lower.contains("/discover/explore_clips")
                || lower.contains("/discover/grid")
                || lower.contains("/discover/chaining");
    }

    /**
     * DEX bridge invoked on TigonServiceLayer.startRequest URI load.
     * Strips personalization/recommendation seed query parameters from Explore endpoints and
     * adds is_nonpersonalized_explore=true while keeping pagination cursors intact.
     * Returns the exact input URI untouched when OFF or for non-Explore paths.
     */
    public static URI stripExplorePersonalizationUri(URI uri) {
        if (uri == null || !shouldUseNonPersonalizedExplore()) {
            return uri;
        }
        String path = uri.getRawPath();
        if (!isExplorePath(path)) {
            return uri;
        }
        try {
            String sanitizedQuery = sanitizeExploreQuery(uri.getRawQuery());
            return new URI(
                    uri.getScheme(),
                    uri.getRawAuthority(),
                    path,
                    sanitizedQuery,
                    uri.getRawFragment()
            );
        } catch (Throwable ignored) {
            return uri;
        }
    }

    /** String-URL counterpart for Explore URL builders and unit testing. */
    public static String filterExploreRequestUrl(String url) {
        if (url == null || url.isEmpty() || !shouldUseNonPersonalizedExplore()) {
            return url;
        }
        try {
            URI parsed = URI.create(url);
            URI updated = stripExplorePersonalizationUri(parsed);
            return updated != null ? updated.toString() : url;
        } catch (Throwable ignored) {
            return url;
        }
    }

    private static String sanitizeExploreQuery(String rawQuery) {
        StringBuilder sb = new StringBuilder();
        boolean hasNonPersonalizedFlag = false;
        if (rawQuery != null && !rawQuery.isEmpty()) {
            String[] pairs = rawQuery.split("&");
            for (String pair : pairs) {
                if (pair == null || pair.isEmpty()) continue;
                int eq = pair.indexOf('=');
                String key = (eq >= 0 ? pair.substring(0, eq) : pair).trim().toLowerCase(Locale.ROOT);
                if (EXPLORE_PERSONALIZATION_PARAMS.contains(key)) {
                    continue;
                }
                if ("is_nonpersonalized_explore".equals(key)) {
                    if (sb.length() > 0) sb.append('&');
                    sb.append("is_nonpersonalized_explore=true");
                    hasNonPersonalizedFlag = true;
                    continue;
                }
                if (sb.length() > 0) sb.append('&');
                sb.append(pair);
            }
        }
        if (!hasNonPersonalizedFlag) {
            if (sb.length() > 0) sb.append('&');
            sb.append("is_nonpersonalized_explore=true");
        }
        return sb.toString();
    }

    // ── 12. KEEP_STORY_BUTTONS_BELOW ───────────────────────────────────────────

    /**
     * Pure margin stabilization calculation for Story bottom action bars under elevated system fontScale.
     * Returns stockBottomMarginPx untouched when OFF.
     */
    public static int computeStabilizedStoryBottomMarginPx(int stockBottomMarginPx, float fontScale, float density) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.KEEP_STORY_BUTTONS_BELOW)) {
            return stockBottomMarginPx;
        }
        float safeDensity = density > 0f ? density : 2.75f;
        float safeScale = fontScale > 0f ? fontScale : 1.0f;
        if (safeScale <= 1.05f) {
            return Math.max(0, stockBottomMarginPx);
        }
        int minMargin = Math.round(6f * safeDensity);
        int maxMargin = Math.round(16f * safeDensity);
        int scaledDown = Math.round(stockBottomMarginPx / safeScale);
        return Math.max(minMargin, Math.min(maxMargin, scaledDown));
    }

    /**
     * DEX bridge invoked on IgFragmentActivity.onConfigurationChanged and activity resume.
     * Stabilizes bottom Story toolbar margins when fontScale > 1.05x and restores original margins when OFF.
     */
    public static void stabilizeStoryActionBarLayout(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        try {
            View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
            if (!(decor instanceof ViewGroup)) return;
            Configuration cfg = activity.getResources().getConfiguration();
            float fontScale = cfg != null ? cfg.fontScale : 1.0f;
            float density = activity.getResources().getDisplayMetrics().density;
            boolean active = InstagramSettings.isActive(InstagramPatchFeature.KEEP_STORY_BUTTONS_BELOW);
            walkStoryActionBar(activity, (ViewGroup) decor, active, fontScale, density, 0);
        } catch (Throwable ignored) {
        }
    }

    private static void walkStoryActionBar(
            Context ctx, ViewGroup root, boolean active, float fontScale, float density, int depth) {
        if (root == null || depth > 9) return;
        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            if (child == null) continue;
            String entry = resolveEntryName(ctx, child.getId());
            if (!entry.isEmpty() && (entry.contains("reel_viewer_toolbar")
                    || entry.contains("story_viewer_bottom_toolbar")
                    || entry.contains("reel_viewer_message_composer"))) {
                ViewGroup.LayoutParams rawLp = child.getLayoutParams();
                if (rawLp instanceof ViewGroup.MarginLayoutParams) {
                    ViewGroup.MarginLayoutParams mlp = (ViewGroup.MarginLayoutParams) rawLp;
                    if (active) {
                        if (child.getTag(TAG_STORY_ORIG_MARGIN) == null) {
                            child.setTag(TAG_STORY_ORIG_MARGIN, Integer.valueOf(mlp.bottomMargin));
                        }
                        int stabilized = computeStabilizedStoryBottomMarginPx(mlp.bottomMargin, fontScale, density);
                        if (mlp.bottomMargin != stabilized) {
                            mlp.bottomMargin = stabilized;
                            child.setLayoutParams(mlp);
                        }
                    } else {
                        Object saved = child.getTag(TAG_STORY_ORIG_MARGIN);
                        if (saved instanceof Integer) {
                            mlp.bottomMargin = (Integer) saved;
                            child.setLayoutParams(mlp);
                            child.setTag(TAG_STORY_ORIG_MARGIN, null);
                        }
                    }
                }
            }
            if (child instanceof ViewGroup) {
                walkStoryActionBar(ctx, (ViewGroup) child, active, fontScale, density, depth + 1);
            }
        }
    }

    // ── 13. SWIPE_LEFT_OPEN_PROFILE ────────────────────────────────────────────

    /**
     * Pure gesture recognizer for horizontal left-swipe on Reels to open creator profile.
     * Requires clear horizontal travel >= 72dp, 2:1 horizontal-to-vertical ratio, and brisk duration.
     */
    public static boolean isValidLeftSwipeToProfile(
            float startX, float startY, float endX, float endY, long durationMs, float density) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.SWIPE_LEFT_OPEN_PROFILE)) {
            return false;
        }
        if (durationMs <= 0L || durationMs > 650L) {
            return false;
        }
        float safeDensity = density > 0f ? density : 2.75f;
        float leftDelta = startX - endX; // positive means right-to-left swipe
        float minHorizontalPx = 72f * safeDensity;
        if (leftDelta < minHorizontalPx) {
            return false;
        }
        float verticalDelta = Math.abs(endY - startY);
        return leftDelta >= verticalDelta * 2.0f;
    }

    /** Direct DEX bridge from IgFragmentActivity.dispatchTouchEvent. */
    public static void onTouchDispatchWaveV(MotionEvent event) {
        if (event == null) return;
        onReelsSwipeLeftTouch(InstagramRuntime.getCurrentResumedActivity(), event);
    }

    public static boolean onReelsSwipeLeftTouch(Activity activity, MotionEvent event) {
        if (activity == null || event == null
                || !InstagramSettings.isActive(InstagramPatchFeature.SWIPE_LEFT_OPEN_PROFILE)) {
            swipeTrackingActive = false;
            return false;
        }
        if (event.getPointerCount() > 1) {
            swipeTrackingActive = false;
            return false;
        }
        try {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                int width = activity.getResources().getDisplayMetrics().widthPixels;
                float rawX = event.getRawX();
                // Exclude right system-edge back gesture band (outer 8%)
                if (width > 0 && rawX < width * 0.92f && isReelsScreenActive(activity)) {
                    swipeDownX = rawX;
                    swipeDownY = event.getRawY();
                    swipeDownElapsedMs = nowElapsedMs();
                    swipeTrackingActive = true;
                } else {
                    swipeTrackingActive = false;
                }
                return false;
            }
            if (action == MotionEvent.ACTION_CANCEL) {
                swipeTrackingActive = false;
                return false;
            }
            if (action == MotionEvent.ACTION_UP && swipeTrackingActive) {
                swipeTrackingActive = false;
                float density = activity.getResources().getDisplayMetrics().density;
                long dur = Math.max(1L, nowElapsedMs() - swipeDownElapsedMs);
                if (isValidLeftSwipeToProfile(swipeDownX, swipeDownY, event.getRawX(), event.getRawY(), dur, density)) {
                    String handle = resolveActiveReelCreatorHandle(activity);
                    if (handle != null && InstagramMediaAndCreationHelpers.isSafeInstagramUsername(handle)) {
                        onProfileOpenedFromNavigation(activity);
                        openCreatorProfileInApp(activity, handle);
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
            swipeTrackingActive = false;
        }
        return false;
    }

    private static String resolveActiveReelCreatorHandle(Activity activity) {
        if (currentActiveReelCreator != null && !currentActiveReelCreator.isEmpty()) {
            return currentActiveReelCreator;
        }
        try {
            View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
            if (decor instanceof ViewGroup) {
                View authorView = findViewByNameContains(activity, (ViewGroup) decor, "clips_author", 0);
                if (authorView instanceof TextView) {
                    CharSequence text = ((TextView) authorView).getText();
                    return normalizeHandle(text != null ? text.toString() : null);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void openCreatorProfileInApp(Activity activity, String handle) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com/" + handle + "/"));
            intent.setPackage(activity.getPackageName());
            activity.startActivity(intent);
        } catch (Throwable ignored) {
        }
    }

    // ── 14. SWIPE_CHAT_MEDIA_GALLERY ───────────────────────────────────────────

    /**
     * Records a non-ephemeral shared photo/post into a per-thread bounded ring buffer (max 64 items)
     * so users can swipe seamlessly across photos/posts in a DM conversation.
     * Strictly rejects ephemeral / view-once media.
     */
    public static boolean recordChatMediaItem(String threadKey, String mediaId, String mediaUrl, boolean isEphemeral) {
        return recordChatMediaItem(threadKey, mediaId, mediaUrl, false, isEphemeral);
    }

    public static boolean recordChatMediaItem(
            String threadKey, String mediaId, String mediaUrl, boolean isVideo, boolean isEphemeral) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.SWIPE_CHAT_MEDIA_GALLERY)) {
            return false;
        }
        if (isEphemeral || threadKey == null || threadKey.trim().isEmpty()
                || mediaId == null || mediaId.trim().isEmpty()) {
            return false;
        }
        String tKey = threadKey.trim();
        String mId = mediaId.trim();
        String url = mediaUrl != null ? mediaUrl.trim() : "";
        synchronized (CHAT_MEDIA_BUFFERS) {
            List<ChatMediaItem> ring = CHAT_MEDIA_BUFFERS.get(tKey);
            if (ring == null) {
                ring = new ArrayList<>();
                CHAT_MEDIA_BUFFERS.put(tKey, ring);
            }
            for (int i = 0; i < ring.size(); i++) {
                if (mId.equals(ring.get(i).mediaId)) {
                    ring.remove(i);
                    break;
                }
            }
            ring.add(new ChatMediaItem(mId, url, isVideo));
            while (ring.size() > MAX_CHAT_MEDIA_PER_THREAD) {
                ring.remove(0);
            }
        }
        return true;
    }

    public static List<ChatMediaItem> getChatMediaGallery(String threadKey) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.SWIPE_CHAT_MEDIA_GALLERY)
                || threadKey == null || threadKey.trim().isEmpty()) {
            return Collections.emptyList();
        }
        synchronized (CHAT_MEDIA_BUFFERS) {
            List<ChatMediaItem> ring = CHAT_MEDIA_BUFFERS.get(threadKey.trim());
            if (ring == null || ring.isEmpty()) return Collections.emptyList();
            return Collections.unmodifiableList(new ArrayList<>(ring));
        }
    }

    /**
     * Resolves the previous (direction = -1) or next (direction = +1) shared media item in the
     * conversation gallery buffer. Returns null when OFF or at boundary.
     */
    public static ChatMediaItem resolveAdjacentChatMedia(String threadKey, String currentMediaId, int direction) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.SWIPE_CHAT_MEDIA_GALLERY)
                || threadKey == null || currentMediaId == null || direction == 0) {
            return null;
        }
        List<ChatMediaItem> items = getChatMediaGallery(threadKey);
        int idx = -1;
        for (int i = 0; i < items.size(); i++) {
            if (currentMediaId.equals(items.get(i).mediaId)) {
                idx = i;
                break;
            }
        }
        if (idx < 0) return null;
        int nextIdx = idx + (direction > 0 ? 1 : -1);
        if (nextIdx < 0 || nextIdx >= items.size()) return null;
        return items.get(nextIdx);
    }

    public static void clearChatMediaThread(String threadKey) {
        if (threadKey != null) {
            CHAT_MEDIA_BUFFERS.remove(threadKey.trim());
        }
    }

    /** DEX bridge invoked when a Direct media viewer opens. */
    public static void onDirectMediaViewerOpened(Object viewer) {
        if (viewer == null || !InstagramSettings.isActive(InstagramPatchFeature.SWIPE_CHAT_MEDIA_GALLERY)) {
            return;
        }
        String threadKey = InstagramWaveODmProfileHelpers.getActiveThreadKey();
        if (threadKey == null || threadKey.isEmpty()) return;
        String desc = viewer.toString();
        if (desc == null) return;
        String lower = desc.toLowerCase(Locale.ROOT);
        boolean isEphemeral = lower.contains("view_once") || lower.contains("replayable")
                || lower.contains("vanish") || lower.contains("expiring_media");
        if (isEphemeral) return;
        Matcher m = MEDIA_PK_PATTERN.matcher(desc);
        if (m.find()) {
            recordChatMediaItem(threadKey, m.group(1), "", lower.contains("video"), false);
        }
    }

    // ── 15. CUSTOMIZE_THREE_DOT_MENU ───────────────────────────────────────────

    public static boolean shouldMoveSaveToOverflowMenu() {
        if (!InstagramSettings.isActive(InstagramPatchFeature.CUSTOMIZE_THREE_DOT_MENU)) {
            return false;
        }
        Boolean override = moveSaveToOverflowOverride;
        if (override != null) {
            return override.booleanValue();
        }
        SharedPreferences p = prefs();
        boolean defaultMove = InstagramSettings.isActive(InstagramPatchFeature.HIDE_SAVE_BUTTONS);
        return p != null ? p.getBoolean(PREF_MOVE_SAVE_TO_OVERFLOW, defaultMove) : defaultMove;
    }

    public static void setMoveSaveToOverflowMenu(boolean move) {
        moveSaveToOverflowOverride = Boolean.valueOf(move);
        SharedPreferences p = prefs();
        if (p != null) {
            p.edit().putBoolean(PREF_MOVE_SAVE_TO_OVERFLOW, move).apply();
        }
    }

    public static void setHiddenOverflowOptions(Set<String> optionNames) {
        if (optionNames == null) {
            hiddenOverflowOverride = null;
            SharedPreferences p = prefs();
            if (p != null) p.edit().remove(PREF_HIDDEN_OVERFLOW_CSV).apply();
            return;
        }
        Set<String> normalized = new LinkedHashSet<>();
        StringBuilder csv = new StringBuilder();
        for (String raw : optionNames) {
            if (raw == null) continue;
            String up = raw.trim().toUpperCase(Locale.ROOT);
            if (up.isEmpty() || PROTECTED_OVERFLOW_OPTIONS.contains(up)) continue;
            if (normalized.add(up)) {
                if (csv.length() > 0) csv.append(',');
                csv.append(up);
            }
        }
        hiddenOverflowOverride = Collections.unmodifiableSet(normalized);
        SharedPreferences p = prefs();
        if (p != null) {
            p.edit().putString(PREF_HIDDEN_OVERFLOW_CSV, csv.toString()).apply();
        }
    }

    private static Set<String> getActiveHiddenOverflowOptions() {
        Set<String> ov = hiddenOverflowOverride;
        if (ov != null) return ov;
        SharedPreferences p = prefs();
        if (p != null && p.contains(PREF_HIDDEN_OVERFLOW_CSV)) {
            String raw = p.getString(PREF_HIDDEN_OVERFLOW_CSV, "");
            Set<String> out = new LinkedHashSet<>();
            if (raw != null && !raw.trim().isEmpty()) {
                for (String tok : raw.split(",")) {
                    String up = tok.trim().toUpperCase(Locale.ROOT);
                    if (!up.isEmpty() && !PROTECTED_OVERFLOW_OPTIONS.contains(up)) {
                        out.add(up);
                    }
                }
            }
            return out;
        }
        return DEFAULT_CLUTTER_OVERFLOW_OPTIONS;
    }

    /**
     * DEX bridge invoked on Feed / Reels three-dot overflow option list builders.
     * Filters configured clutter items (never removing protected safety items) and optionally
     * ensures the SAVE option is included when move-Save-to-overflow is active.
     */
    @SuppressWarnings("unchecked")
    public static List filterThreeDotMenuOptions(List options) {
        if (options == null || !InstagramSettings.isActive(InstagramPatchFeature.CUSTOMIZE_THREE_DOT_MENU)) {
            return options;
        }
        try {
            Set<String> hidden = getActiveHiddenOverflowOptions();
            boolean ensureSave = shouldMoveSaveToOverflowMenu();
            ArrayList<Object> out = new ArrayList<>(options.size() + 1);
            boolean hasSave = false;
            Class<? extends Enum> enumClass = null;

            for (Object item : options) {
                if (item == null) continue;
                String name;
                if (item instanceof Enum) {
                    Enum<?> e = (Enum<?>) item;
                    name = e.name().toUpperCase(Locale.ROOT);
                    if (enumClass == null) {
                        enumClass = e.getDeclaringClass();
                    }
                } else {
                    name = item.toString().trim().toUpperCase(Locale.ROOT);
                }
                if ("SAVE".equals(name) || "UNSAVE".equals(name)) {
                    hasSave = true;
                }
                if (!PROTECTED_OVERFLOW_OPTIONS.contains(name) && hidden.contains(name)) {
                    continue;
                }
                out.add(item);
            }

            if (ensureSave && !hasSave) {
                if (enumClass != null) {
                    try {
                        Object saveConst = Enum.valueOf((Class) enumClass, "SAVE");
                        out.add(saveConst);
                    } catch (Throwable ignored) {
                    }
                } else if (!out.isEmpty() && out.get(0) instanceof String) {
                    out.add("SAVE");
                }
            }
            return out;
        } catch (Throwable ignored) {
            return options;
        }
    }

    /** Typed ArrayList variant for Reels ReducedOptionsOverflowBottomSheet builders. */
    @SuppressWarnings("unchecked")
    public static ArrayList filterThreeDotMenuArrayList(ArrayList options) {
        if (options == null || !InstagramSettings.isActive(InstagramPatchFeature.CUSTOMIZE_THREE_DOT_MENU)) {
            return options;
        }
        List filtered = filterThreeDotMenuOptions(options);
        if (filtered instanceof ArrayList) {
            return (ArrayList) filtered;
        }
        return new ArrayList(filtered);
    }

    // ── 16. REELS_QUICK_INTEREST_PILLS ─────────────────────────────────────────

    private static void hydrateNotInterestedLocked() {
        if (notInterestedHydrated) return;
        SharedPreferences p = prefs();
        if (p != null) {
            Set<String> stored = p.getStringSet(PREF_NOT_INTERESTED_REELS, null);
            if (stored != null) {
                NOT_INTERESTED_REELS.addAll(stored);
            }
            notInterestedHydrated = true;
        }
    }

    public static void recordReelInterestFeedback(String reelId, boolean interested) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.REELS_QUICK_INTEREST_PILLS)) {
            return;
        }
        if (reelId == null || reelId.trim().isEmpty()) return;
        String clean = reelId.trim();
        synchronized (NOT_INTERESTED_REELS) {
            hydrateNotInterestedLocked();
            if (interested) {
                NOT_INTERESTED_REELS.remove(clean);
                addBounded(INTERESTED_REELS, clean, MAX_FEEDBACK_ENTRIES);
            } else {
                INTERESTED_REELS.remove(clean);
                addBounded(NOT_INTERESTED_REELS, clean, MAX_FEEDBACK_ENTRIES);
            }
            SharedPreferences p = prefs();
            if (p != null) {
                synchronized (PREF_LOCK) {
                    p.edit().putStringSet(PREF_NOT_INTERESTED_REELS, new LinkedHashSet<>(NOT_INTERESTED_REELS)).apply();
                }
            }
        }
    }

    /** Returns +1 if Interested, -1 if Not Interested, or 0 if neutral / feature OFF. */
    public static int getReelInterestFeedback(String reelId) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.REELS_QUICK_INTEREST_PILLS)
                || reelId == null || reelId.trim().isEmpty()) {
            return 0;
        }
        String clean = reelId.trim();
        synchronized (NOT_INTERESTED_REELS) {
            hydrateNotInterestedLocked();
            if (NOT_INTERESTED_REELS.contains(clean)) return -1;
            if (INTERESTED_REELS.contains(clean)) return 1;
        }
        return 0;
    }

    public static boolean isReelMarkedNotInterested(String reelId) {
        return getReelInterestFeedback(reelId) == -1;
    }

    /** Called from InstagramNetworkAndFeedHelpers.filterReelsPage for Wave V filtering. */
    public static boolean shouldDropReelWaveV(Object entry, Object media) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.REELS_QUICK_INTEREST_PILLS)) {
            return false;
        }
        String id = extractStableReelKey(media != null ? media : entry, null);
        return id != null && isReelMarkedNotInterested(id);
    }

    /** DEX bridge invoked when a Reels overlay view binds, attaching/removing quick interest pills. */
    public static void onReelsOverlayBound(View overlayView) {
        if (overlayView == null) return;
        if (overlayView instanceof ViewGroup) {
            syncQuickInterestPillsOnHost(overlayView.getContext(), (ViewGroup) overlayView);
        }
    }

    private static void syncQuickInterestPillsOnHost(final Context ctx, final ViewGroup host) {
        if (ctx == null || host == null) return;
        View existing = host.findViewWithTag(TAG_INTEREST_PILLS_BAR);
        boolean active = InstagramSettings.isActive(InstagramPatchFeature.REELS_QUICK_INTEREST_PILLS);
        if (!active) {
            if (existing != null && existing.getParent() instanceof ViewGroup) {
                ((ViewGroup) existing.getParent()).removeView(existing);
            }
            return;
        }
        if (existing != null) return;
        try {
            float dp = ctx.getResources().getDisplayMetrics().density;
            LinearLayout bar = new LinearLayout(ctx);
            bar.setTag(TAG_INTEREST_PILLS_BAR);
            bar.setOrientation(LinearLayout.HORIZONTAL);
            bar.setGravity(Gravity.CENTER_VERTICAL);

            TextView interestedBtn = buildInterestChip(ctx, dp,
                    InstagramI18n.t("Quan tâm", "Interested"), 0xCC10B981, true);
            TextView notInterestedBtn = buildInterestChip(ctx, dp,
                    InstagramI18n.t("Không quan tâm", "Not Interested"), 0xCCF43F5E, false);
            LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            gap.leftMargin = (int) (8 * dp);
            notInterestedBtn.setLayoutParams(gap);
            bar.addView(interestedBtn);
            bar.addView(notInterestedBtn);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.END
            );
            lp.topMargin = (int) (54 * dp);
            lp.rightMargin = (int) (12 * dp);
            host.addView(bar, lp);
        } catch (Throwable ignored) {
        }
    }

    private static TextView buildInterestChip(
            Context ctx, float dp, String label, int strokeColor, final boolean interested) {
        TextView chip = new TextView(ctx);
        chip.setText(label);
        chip.setTextColor(0xFFFFFFFF);
        chip.setTextSize(11f);
        chip.setPadding((int) (10 * dp), (int) (5 * dp), (int) (10 * dp), (int) (5 * dp));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xC0111827);
        bg.setCornerRadius(16 * dp);
        bg.setStroke((int) Math.max(1f, dp), strokeColor);
        chip.setBackground(bg);
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String targetId = currentActiveReelId != null ? currentActiveReelId : ("reel_active_" + nowElapsedMs());
                recordReelInterestFeedback(targetId, interested);
                toastOnMain(interested
                        ? InstagramI18n.t("Đã đánh dấu Quan tâm", "Marked Interested")
                        : InstagramI18n.t("Đã đánh dấu Không quan tâm", "Marked Not Interested"));
            }
        });
        return chip;
    }

    // ── Unified Activity Resume Decor Coordinator ──────────────────────────────

    /**
     * Unified reversible UI decor pass called from InstagramWaveOSystemInnovationsHelpers.onActivityResumed.
     * Applies enabled Wave V UI overlays/hiders and cleanly restores stock views when toggled OFF.
     */
    public static void onActivityResumed(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        final View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
        if (!(decor instanceof ViewGroup)) return;
        decor.post(new Runnable() {
            @Override
            public void run() {
                if (activity.isFinishing() || activity.isDestroyed()) return;
                try {
                    applyReelsLetterboxBlur(activity);
                    stabilizeStoryActionBarLayout(activity);
                    syncOriginatingReelPill(activity);
                    walkWaveVDecor(activity, (ViewGroup) decor, 0);
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private static void walkWaveVDecor(Activity act, ViewGroup root, int depth) {
        if (root == null || depth > 9) return;
        boolean hideProfileCounts = shouldHideProfileFollowerCounts();
        boolean hideHiddenReqs = shouldHideHiddenDmRequests();
        boolean hideAuthorComments = shouldHideReelAuthorComments();
        boolean hideCommentBar = shouldHideReelsCommentBar();
        boolean hideFollowBtn = shouldHideReelsFollowButton();
        boolean hideSaveBtns = shouldHideSaveButtons();

        for (int i = 0; i < root.getChildCount(); i++) {
            View child = root.getChildAt(i);
            if (child == null) continue;
            String entry = resolveEntryName(act, child.getId());
            if (!entry.isEmpty()) {
                if (PROFILE_COUNT_VIEW_NAMES.contains(entry)
                        || (entry.contains("profile_header") && (entry.contains("followers") || entry.contains("following")))) {
                    setViewHiddenReversibly(child, hideProfileCounts);
                } else if (entry.contains("hidden_requests") || entry.contains("hidden_words_requests")
                        || entry.contains("spam_requests") || entry.contains("filtered_requests")) {
                    setViewHiddenReversibly(child, hideHiddenReqs);
                } else if (entry.contains("clips_pinned_comment") || entry.contains("reel_author_comment")
                        || entry.contains("pinned_comment_container")) {
                    setViewHiddenReversibly(child, hideAuthorComments);
                } else if (isReelsCommentBarEntryName(entry)) {
                    setViewHiddenReversibly(child, hideCommentBar);
                } else if (isReelsFollowButtonEntryName(entry)) {
                    setViewHiddenReversibly(child, hideFollowBtn);
                } else if (isSaveButtonEntryName(entry)) {
                    setViewHiddenReversibly(child, hideSaveBtns);
                } else if (entry.contains("clips_viewer_overlay") || entry.contains("clips_ufi_container")) {
                    if (child instanceof ViewGroup) {
                        syncQuickInterestPillsOnHost(act, (ViewGroup) child);
                    }
                } else if (entry.contains("media_group") || entry.contains("clips_video_container")) {
                    applyAmbientBackdropToView(child);
                }
            }
            if (child instanceof ViewGroup) {
                walkWaveVDecor(act, (ViewGroup) child, depth + 1);
            }
        }
    }

    // ── Utilities & Test Reset ─────────────────────────────────────────────────

    private static String normalizeHandle(String raw) {
        if (raw == null) return null;
        String clean = raw.trim().toLowerCase(Locale.ROOT);
        if (clean.startsWith("@")) clean = clean.substring(1);
        return clean.isEmpty() ? null : clean;
    }

    private static void addBounded(Set<String> set, String value, int maxSize) {
        set.add(value);
        while (set.size() > maxSize) {
            Iterator<String> it = set.iterator();
            if (it.hasNext()) {
                it.next();
                it.remove();
            } else {
                break;
            }
        }
    }

    static void resetForTests() {
        lastSampledAmbientGlowArgb = 0x441E293B;
        REEL_RESUME_LRU.clear();
        PLAYER_TO_REEL_ID.clear();
        PLAYER_START_ELAPSED.clear();
        currentActiveReelId = null;
        currentActiveReelCreator = null;
        originatingReelId = null;
        originatingReelCreator = null;
        originatingReelRecordedAtMs = 0L;
        swipeDownX = -1f;
        swipeDownY = -1f;
        swipeDownElapsedMs = 0L;
        swipeTrackingActive = false;
        CHAT_MEDIA_BUFFERS.clear();
        moveSaveToOverflowOverride = null;
        hiddenOverflowOverride = null;
        INTERESTED_REELS.clear();
        NOT_INTERESTED_REELS.clear();
        notInterestedHydrated = false;
    }
}
