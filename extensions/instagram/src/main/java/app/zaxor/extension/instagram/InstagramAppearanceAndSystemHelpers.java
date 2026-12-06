package app.zaxor.extension.instagram;

import android.app.Activity;
import android.app.Notification;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.SystemClock;
import android.view.Display;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Appearance, AMOLED Pure Black, Liquid Glass Tab Bar, High Refresh Rate, Night Dimmer,
 * Navigation Tab Filtering, Reels Pager Controls, Conscious Scroll Gate, Offline Usage Insights,
 * and Clean Notification Grouping for Instagram X0R.
 *
 * Hardened guarantees:
 * - Zero RenderEffect blur over Conscious Gate warning text (crisp readability).
 * - Persisted daily usage (yyyyMMdd) + 15-minute Conscious Gate snooze.
 * - Reversible SCREEN_REFRESH_RATE (resets preferredDisplayModeId = 0) and LIQUID_GLASS_TAB_BAR.
 * - Static void notification helpers (zero register type widening or check-cast VerifyErrors).
 * - Static void setKeepScreenOn(View, boolean) bridge (zero ConstZero register clobbering).
 */
public final class InstagramAppearanceAndSystemHelpers {
    private static final int NIGHT_DIMMER_TAG = 0x5A584E44;   // "ZXND"
    private static final int CONSCIOUS_GATE_TAG = 0x5A584347; // "ZXCG"
    private static final int TAB_BAR_ORIG_BG_TAG = 0x5A585442; // "ZXTB"
    private static final int TAB_BAR_ORIG_EL_TAG = 0x5A585445; // "ZXTE"
    private static final int HEADER_ORIG_TXT_TAG = 0x5A584844; // "ZXHD"
    private static final long CONSCIOUS_SNOOZE_MS = 15L * 60_000L;

    private static volatile long foregroundSessionStartElapsedMs = 0L;
    private static volatile long consciousSnoozedUntilElapsedMs = 0L;

    private InstagramAppearanceAndSystemHelpers() {
    }

    private static long nowElapsed() {
        try {
            return SystemClock.elapsedRealtime();
        } catch (Throwable ignored) {
            return System.currentTimeMillis();
        }
    }

    // ── 1. True AMOLED Pure Black (Compose + Reversible Activity Window) ───────

    public static long composeBlack(long original) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.AMOLED_PURE_BLACK)) {
            return original;
        }
        return 0xFF00000000000000L;
    }

    public static void applyAmoledOverlay(Context ctx) {
        if (!(ctx instanceof Activity)) {
            return;
        }
        Window win = ((Activity) ctx).getWindow();
        if (win == null) {
            return;
        }
        if (InstagramSettings.isActive(InstagramPatchFeature.AMOLED_PURE_BLACK)) {
            win.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
            win.setNavigationBarColor(Color.BLACK);
            win.setStatusBarColor(Color.BLACK);
        }
    }

    // ── 2. Force SDR Display Mode ──────────────────────────────────────────────

    public static void setColorMode(Window window, int mode) {
        if (window == null) {
            return;
        }
        int safeMode = mode;
        if (InstagramSettings.isActive(InstagramPatchFeature.FORCE_SDR_DISPLAY)) {
            safeMode = 0; // ActivityInfo.COLOR_MODE_DEFAULT (SDR)
        }
        if (Build.VERSION.SDK_INT >= 26) {
            window.setColorMode(safeMode);
        }
    }

    // ── 3. Reversible High Refresh Rate Lock ───────────────────────────────────

    @SuppressWarnings("deprecation")
    public static void applyRefreshRate(Activity activity) {
        if (activity == null) {
            return;
        }
        Window win = activity.getWindow();
        if (win == null) {
            return;
        }
        try {
            WindowManager.LayoutParams lp = win.getAttributes();
            if (!InstagramSettings.isActive(InstagramPatchFeature.SCREEN_REFRESH_RATE)) {
                if (lp.preferredDisplayModeId != 0) {
                    lp.preferredDisplayModeId = 0;
                    win.setAttributes(lp);
                }
                return;
            }
            Display display = Build.VERSION.SDK_INT >= 30
                    ? activity.getDisplay()
                    : activity.getWindowManager().getDefaultDisplay();
            if (display == null) {
                return;
            }
            Display.Mode best = null;
            Display.Mode current = display.getMode();
            int curW = current != null ? current.getPhysicalWidth() : 0;
            int curH = current != null ? current.getPhysicalHeight() : 0;
            for (Display.Mode m : display.getSupportedModes()) {
                if (curW > 0 && (m.getPhysicalWidth() != curW || m.getPhysicalHeight() != curH)) {
                    continue;
                }
                if (best == null || m.getRefreshRate() > best.getRefreshRate()) {
                    best = m;
                }
            }
            if (best != null && lp.preferredDisplayModeId != best.getModeId()) {
                lp.preferredDisplayModeId = best.getModeId();
                win.setAttributes(lp);
            }
        } catch (Throwable ignored) {
        }
    }

    // ── 4. Reversible AMOLED Night Dimmer & Blue-Light Filter ──────────────────

    public static void applyNightDimmer(Activity activity) {
        if (activity == null) {
            return;
        }
        Window win = activity.getWindow();
        if (win == null) {
            return;
        }
        View decor = win.getDecorView();
        if (!(decor instanceof ViewGroup)) {
            return;
        }
        ViewGroup root = (ViewGroup) decor;
        View existing = root.findViewWithTag(NIGHT_DIMMER_TAG);
        boolean active = InstagramSettings.isActive(InstagramPatchFeature.AMOLED_NIGHT_DIMMER);
        int alpha = InstagramSettings.getNightDimmerAlpha();
        if (!active || alpha <= 0) {
            if (existing != null) {
                root.removeView(existing);
            }
            return;
        }
        int tint = Color.argb(alpha, 28, 12, 0);
        if (existing != null) {
            existing.setBackgroundColor(tint);
            return;
        }
        View overlay = new View(activity);
        overlay.setTag(NIGHT_DIMMER_TAG);
        overlay.setBackgroundColor(tint);
        overlay.setClickable(false);
        overlay.setFocusable(false);
        root.addView(overlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
    }

    // ── 5. Reversible Liquid Glass Bottom Tab Bar ──────────────────────────────

    public static boolean shouldForceTextureView(boolean original) {
        if (InstagramSettings.isActive(InstagramPatchFeature.LIQUID_GLASS_TAB_BAR)) {
            return true;
        }
        return original;
    }

    public static void applyLiquidGlassToTabBar(Activity activity) {
        if (activity == null) {
            return;
        }
        View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
        if (decor == null) {
            return;
        }
        int tabBarId = activity.getResources().getIdentifier("tab_bar", "id", activity.getPackageName());
        if (tabBarId == 0) {
            return;
        }
        View tabBar = decor.findViewById(tabBarId);
        if (tabBar == null) {
            return;
        }
        if (!InstagramSettings.isActive(InstagramPatchFeature.LIQUID_GLASS_TAB_BAR)) {
            if (tabBar.getTag(TAB_BAR_ORIG_EL_TAG) instanceof Float) {
                Object origBg = tabBar.getTag(TAB_BAR_ORIG_BG_TAG);
                tabBar.setBackground(origBg instanceof Drawable ? (Drawable) origBg : null);
                tabBar.setElevation((Float) tabBar.getTag(TAB_BAR_ORIG_EL_TAG));
                tabBar.setTag(TAB_BAR_ORIG_BG_TAG, null);
                tabBar.setTag(TAB_BAR_ORIG_EL_TAG, null);
            }
            return;
        }
        if (!(tabBar.getTag(TAB_BAR_ORIG_EL_TAG) instanceof Float)) {
            tabBar.setTag(TAB_BAR_ORIG_BG_TAG, tabBar.getBackground());
            tabBar.setTag(TAB_BAR_ORIG_EL_TAG, tabBar.getElevation());
        }
        float dp = activity.getResources().getDisplayMetrics().density;
        GradientDrawable glass = new GradientDrawable();
        glass.setShape(GradientDrawable.RECTANGLE);
        glass.setCornerRadius(24f * dp);
        glass.setColor(0xCC0D1322);
        glass.setStroke((int) Math.max(1f, dp), 0x33FFFFFF);
        tabBar.setBackground(glass);
        tabBar.setElevation(8f * dp);
    }

    // ── 6. Reversible Custom Home Header Title ─────────────────────────────────

    public static void maybeReplaceHomeHeader(Activity activity) {
        if (activity == null) {
            return;
        }
        View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
        if (decor == null) {
            return;
        }
        int titleId = activity.getResources().getIdentifier("action_bar_title", "id", activity.getPackageName());
        if (titleId == 0) {
            return;
        }
        View v = decor.findViewById(titleId);
        if (!(v instanceof TextView)) {
            return;
        }
        TextView tv = (TextView) v;
        if (!InstagramSettings.isActive(InstagramPatchFeature.CUSTOM_HOME_HEADER)) {
            Object orig = tv.getTag(HEADER_ORIG_TXT_TAG);
            if (orig instanceof CharSequence) {
                tv.setText((CharSequence) orig);
                tv.setTag(HEADER_ORIG_TXT_TAG, null);
            }
            return;
        }
        String custom = InstagramSettings.getCustomHomeHeader();
        if (custom != null && !custom.isEmpty()) {
            if (tv.getTag(HEADER_ORIG_TXT_TAG) == null) {
                tv.setTag(HEADER_ORIG_TXT_TAG, tv.getText());
            }
            tv.setText(custom);
        }
    }

    // ── 7. Bottom Navigation Tabs & Startup Tab ────────────────────────────────

    private static volatile List<?> lastFilteredTabs = null;

    @SuppressWarnings("unchecked")
    public static List filterTabs(List original) {
        if (original == null || InstagramSettings.isMasterPaused()) {
            return original;
        }
        boolean chatOnly = InstagramSettings.isActive(InstagramPatchFeature.CHAT_ONLY_MODE);
        boolean hideReels = InstagramSettings.isActive(InstagramPatchFeature.DISABLE_REELS_COMPLETELY);
        boolean customTabs = InstagramSettings.isActive(InstagramPatchFeature.CUSTOMIZE_NAV_TABS);
        if (!chatOnly && !hideReels && !customTabs) {
            return original;
        }
        Set<String> hidden = new HashSet<>();
        if (customTabs) {
            for (String token : InstagramSettings.getHiddenTabsCsv().split(",")) {
                String clean = token.trim().toLowerCase(Locale.US);
                if (!clean.isEmpty()) {
                    hidden.add(clean);
                }
            }
        }
        ArrayList<Object> out = new ArrayList<>();
        for (Object tab : original) {
            if (tab == null) {
                continue;
            }
            String name = tab.toString().toLowerCase(Locale.US);
            if (chatOnly && !name.contains("direct") && !name.contains("profile")) {
                continue;
            }
            if (hideReels && (name.contains("clips") || name.contains("reel"))) {
                continue;
            }
            if (customTabs && matchesAnyTabToken(name, hidden)) {
                continue;
            }
            out.add(tab);
        }
        List<?> result = out.isEmpty() ? original : out;
        lastFilteredTabs = result;
        return result;
    }

    private static boolean matchesAnyTabToken(String tabName, Set<String> hidden) {
        for (String h : hidden) {
            if (tabName.contains(h)) {
                return true;
            }
        }
        return false;
    }

    public static Object startTab(Object chosen) {
        if (InstagramSettings.isMasterPaused()) {
            return chosen;
        }
        String desired = null;
        if (InstagramSettings.isActive(InstagramPatchFeature.CHAT_ONLY_MODE)) {
            desired = "direct";
        } else if (InstagramSettings.isActive(InstagramPatchFeature.CUSTOMIZE_NAV_TABS)) {
            String pref = InstagramSettings.getDefaultTab();
            if (pref != null && !pref.isEmpty() && !"feed".equals(pref)) {
                desired = pref;
            }
        }
        if (desired == null) {
            return chosen;
        }
        List<?> tabs = lastFilteredTabs;
        if (tabs != null) {
            for (Object tab : tabs) {
                if (tab != null && tab.toString().toLowerCase(Locale.US).contains(desired)) {
                    return tab;
                }
            }
        }
        return chosen;
    }

    // ── 8. Reels Pager, Story Swipe-Up & Safe Keep-Screen-On Bridge ────────────

    public static void onReelPager(Object viewPager2) {
        if (viewPager2 == null) {
            return;
        }
        if (InstagramSettings.isActive(InstagramPatchFeature.DISABLE_ENDLESS_REELS_SCROLL)
                || InstagramSettings.isActive(InstagramPatchFeature.DISABLE_REELS_COMPLETELY)) {
            try {
                Method m = viewPager2.getClass().getMethod("setUserInputEnabled", boolean.class);
                m.invoke(viewPager2, false);
            } catch (Throwable ignored) {
            }
        }
    }

    public static boolean isEndlessScrollBlocked() {
        return InstagramSettings.isActive(InstagramPatchFeature.DISABLE_ENDLESS_REELS_SCROLL)
                || InstagramSettings.isActive(InstagramPatchFeature.DISABLE_REELS_COMPLETELY);
    }

    public static boolean isStorySwipeUpBlocked() {
        return InstagramSettings.isActive(InstagramPatchFeature.DISABLE_STORY_SWIPE_UP);
    }

    /**
     * Static void replacement for View.setKeepScreenOn(boolean).
     * Never clobbers caller registers and keeps the screen awake only when requested (or preserves false when paused).
     */
    public static void setKeepScreenOnBridge(View view, boolean keepOn) {
        if (view == null) {
            return;
        }
        boolean finalKeep = keepOn;
        if (InstagramSettings.isActive(InstagramPatchFeature.KEEP_SCREEN_ON_VIDEO) && keepOn) {
            finalKeep = true;
        }
        view.setKeepScreenOn(finalKeep);
    }

    // ── 9. Clean Notification Grouping (Void Helpers — Zero Type Widening!) ────

    public static void applyNotificationBuilder(Notification.Builder builder) {
        if (builder == null || !InstagramSettings.isActive(InstagramPatchFeature.FORCE_NOTIFICATION_GROUPING)) {
            return;
        }
        try {
            String mode = InstagramSettings.getNotificationGroupMode();
            builder.setGroup("unified".equals(mode) ? "zaxor_instagram_unified" : "zaxor_instagram_account");
        } catch (Throwable ignored) {
        }
    }

    public static void applyCompatNotificationBuilder(Object compatBuilder) {
        if (compatBuilder == null || !InstagramSettings.isActive(InstagramPatchFeature.FORCE_NOTIFICATION_GROUPING)) {
            return;
        }
        try {
            Method setGroup = compatBuilder.getClass().getMethod("setGroup", String.class);
            String mode = InstagramSettings.getNotificationGroupMode();
            setGroup.invoke(compatBuilder, "unified".equals(mode) ? "zaxor_instagram_unified" : "zaxor_instagram_account");
        } catch (Throwable ignored) {
        }
    }

    public static void beforeNotify(Notification notification) {
        // Notification grouping is applied at builder stage; keep hook side-effect free and type-safe.
    }

    // ── 10. Offline Usage Insights & Crisp Non-Blurred Conscious Scroll Gate ───

    public static void onActivityForegroundResumed(Activity activity) {
        if (foregroundSessionStartElapsedMs == 0L) {
            foregroundSessionStartElapsedMs = nowElapsed();
            InstagramSettings.addPersistedForegroundMs(0L, true);
        }
        checkConsciousGateOverlay(activity);
    }

    public static void onActivityForegroundPaused() {
        long start = foregroundSessionStartElapsedMs;
        if (start > 0L) {
            long delta = Math.max(0L, nowElapsed() - start);
            InstagramSettings.addPersistedForegroundMs(delta, false);
            foregroundSessionStartElapsedMs = 0L;
        }
    }

    public static long getTodayForegroundMinutes() {
        long total = InstagramSettings.getPersistedTodayMs();
        if (foregroundSessionStartElapsedMs > 0L) {
            total += Math.max(0L, nowElapsed() - foregroundSessionStartElapsedMs);
        }
        return total / 60_000L;
    }

    public static String getOfflineUsageSummary() {
        long mins = getTodayForegroundMinutes();
        int sessions = InstagramSettings.getPersistedTodaySessions();
        long lockMin = InstagramSettings.getFocusLockRemainingMinutes();
        String base = InstagramI18n.t(
                "Hôm nay: " + mins + " phút (" + sessions + " phiên) • Hạn mức tỉnh táo: "
                        + InstagramSettings.getConsciousLimitMinutes() + " phút",
                "Today: " + mins + " min (" + sessions + " sessions) • Conscious limit: "
                        + InstagramSettings.getConsciousLimitMinutes() + " min"
        );
        if (lockMin > 0L) {
            base += "\n" + InstagramI18n.t(
                    "Khóa tập trung đang bật (còn " + lockMin + " phút)",
                    "Focus Lock active (" + lockMin + " min remaining)"
            );
        }
        return base;
    }

    public static void checkConsciousGateOverlay(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
        if (!(decor instanceof ViewGroup)) {
            return;
        }
        final ViewGroup root = (ViewGroup) decor;
        View existing = root.findViewWithTag(CONSCIOUS_GATE_TAG);
        boolean active = InstagramSettings.isActive(InstagramPatchFeature.CONSCIOUS_SCROLL_GATE);
        boolean snoozed = nowElapsed() < consciousSnoozedUntilElapsedMs;
        if (!active || snoozed || getTodayForegroundMinutes() < InstagramSettings.getConsciousLimitMinutes()) {
            if (existing != null) {
                root.removeView(existing);
            }
            return;
        }
        if (existing != null) {
            return;
        }
        float dp = activity.getResources().getDisplayMetrics().density;
        final LinearLayout gate = new LinearLayout(activity);
        gate.setTag(CONSCIOUS_GATE_TAG);
        gate.setOrientation(LinearLayout.VERTICAL);
        gate.setGravity(Gravity.CENTER);
        gate.setBackgroundColor(0xEB070B16);
        gate.setPadding((int) (28 * dp), (int) (32 * dp), (int) (28 * dp), (int) (32 * dp));
        gate.setClickable(true);
        gate.setFocusable(true);

        TextView tv = new TextView(activity);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(17f);
        tv.setGravity(Gravity.CENTER);
        tv.setText(InstagramI18n.t(
                "Đã đến hạn mức tỉnh táo hôm nay (" + getTodayForegroundMinutes()
                        + " phút).\nHít thở sâu một nhịp nhé!\n\nChạm vào đây để tạm nghỉ 15 phút.",
                "Daily Conscious Limit reached (" + getTodayForegroundMinutes()
                        + " min).\nTake a mindful breath!\n\nTap here to snooze for 15 minutes."
        ));
        gate.addView(tv);
        gate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                consciousSnoozedUntilElapsedMs = nowElapsed() + CONSCIOUS_SNOOZE_MS;
                root.removeView(gate);
            }
        });
        root.addView(gate, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
    }
}
