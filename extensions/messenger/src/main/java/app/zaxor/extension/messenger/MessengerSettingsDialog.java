package app.zaxor.extension.messenger;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.view.animation.PathInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.lang.ref.WeakReference;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Messenger X0R Hush-Grade Control Hub v4 (100% pure Vietnamese & 100% pure English).
 *
 * <p>Architecture:
 * <ul>
 *   <li>Full-screen edge-to-edge native Activity ({@link #mountOnActivity(Activity)}) with pitch-black
 *       AMOLED Dark mode and crisp Facebook/Messenger Light mode (manual or following system dark mode).</li>
 *   <li>2-tab segmented navigation ({@code Controls} / {@code App}) with scroll-linked shimmering brand title,
 *       custom Canvas vector {@code X0R} logo, and crisp monochrome outline vector icons on every row.</li>
 *   <li>Zero top-card clutter: per-feature sub-controls live inline inside their own feature rows,
 *       and overflow-safe wrapping chip bars prevent horizontal clipping on any screen width.</li>
 *   <li>Sticky bottom Restart bar appears smoothly whenever a restart-required control changes.</li>
 * </ul>
 */
public final class MessengerSettingsDialog {
    private static final PathInterpolator EASE_OUT_CUBIC = new PathInterpolator(0.22f, 1f, 0.36f, 1f);

    private static WeakReference<Dialog> activeFallbackDialog;
    private static WeakReference<Activity> activeFallbackOwner;
    private static WeakReference<Dialog> activeChildDialog;
    private static final Map<Object, AnimTracker> TRACKERS = new IdentityHashMap<>();

    private static final class AnimTracker {
        private final List<Animator> anims = new ArrayList<>();

        void start(Animator a) {
            if (a == null) return;
            anims.add(a);
            a.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) { anims.remove(animation); }
                @Override public void onAnimationCancel(Animator animation) { anims.remove(animation); }
            });
            a.start();
        }

        void cancelAll() {
            List<Animator> copy = new ArrayList<>(anims);
            anims.clear();
            for (Animator a : copy) {
                try { a.cancel(); } catch (Throwable ignored) {}
            }
        }
    }

    private static final class HubState {
        String activeTab = "controls";
        boolean enabledOnly = false;
        String searchQuery = "";
        int pendingRestarts = 0;
        int controlsScrollY = 0;
        int appScrollY = 0;
        final Set<String> openControlSections = new HashSet<>();
        final Set<String> openAppSections = new HashSet<>();
        boolean initializedSections = false;
    }

    private MessengerSettingsDialog() {}

    static void cancelAnimatorsFor(Object owner) {
        AnimTracker t = TRACKERS.remove(owner);
        if (t != null) t.cancelAll();
    }

    static void dismissActiveChildDialog() {
        Dialog c = activeChildDialog != null ? activeChildDialog.get() : null;
        activeChildDialog = null;
        if (c != null && c.isShowing()) {
            try { c.dismiss(); } catch (Throwable ignored) {}
        }
    }

    public static void dismissForActivity(Activity activity) {
        if (activity == null) return;
        cancelAnimatorsFor(activity);
        Activity owner = activeFallbackOwner != null ? activeFallbackOwner.get() : null;
        if (owner == activity) {
            Dialog d = activeFallbackDialog != null ? activeFallbackDialog.get() : null;
            if (d != null) {
                cancelAnimatorsFor(d);
                if (d.isShowing()) {
                    try {
                        d.setOnDismissListener(null);
                        d.dismiss();
                    } catch (Throwable ignored) {}
                }
            }
            activeFallbackDialog = null;
            activeFallbackOwner = null;
            dismissActiveChildDialog();
        } else if (activity instanceof MessengerSettingsActivity) {
            dismissActiveChildDialog();
        }
    }

    private static void showTrackedChildDialog(Dialog child) {
        dismissActiveChildDialog();
        activeChildDialog = new WeakReference<>(child);
        child.show();
    }

    /**
     * Opens the Messenger X0R Control Hub. Prefers launching the native full-screen
     * {@link MessengerSettingsActivity}; falls back seamlessly to a borderless full-screen Dialog.
     */
    public static Dialog show(final Activity activity) {
        return show(activity, null);
    }

    public static Dialog show(final Activity activity, final Runnable onDismissCallback) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            if (onDismissCallback != null) onDismissCallback.run();
            return null;
        }
        MessengerSettings.init(activity);
        if (!(activity instanceof MessengerSettingsActivity) && onDismissCallback == null && canLaunchSettingsActivity(activity)) {
            try {
                Intent i = new Intent(activity, MessengerSettingsActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
                activity.startActivity(i);
                return null;
            } catch (Throwable t) {
                MessengerLogger.w("MessengerSettingsActivity launch fallback: " + t.getMessage());
            }
        }
        return showFallbackFullscreenDialog(activity, onDismissCallback);
    }

    private static boolean canLaunchSettingsActivity(Context ctx) {
        try {
            Intent i = new Intent(ctx, MessengerSettingsActivity.class);
            return ctx.getPackageManager().resolveActivity(i, 0) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Mounts the full-screen Hush-grade Control Hub directly onto {@link MessengerSettingsActivity}. */
    static void mountOnActivity(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        MessengerSettings.init(activity);
        dismissActiveChildDialog();
        cancelAnimatorsFor(activity);

        final HubState state = new HubState();
        final AnimTracker tracker = new AnimTracker();
        TRACKERS.put(activity, tracker);

        final FrameLayout host = new FrameLayout(activity);
        activity.setContentView(host);

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            boolean light = MessengerSettings.resolveUiLight(activity);
            MessengerSettingsUi ui = new MessengerSettingsUi(activity, light);
            applySystemBars(activity.getWindow(), ui);
            host.removeAllViews();
            View content = buildHubRoot(activity, ui, state, tracker,
                    () -> {
                        if (!activity.isFinishing() && !activity.isDestroyed()) {
                            activity.finish();
                        }
                    },
                    () -> openMessengerHome(activity),
                    () -> renderRef[0].run());
            host.addView(content, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            applyEdgeToEdgeInsets(content, ui);
        };
        renderRef[0].run();
    }

    private static Dialog showFallbackFullscreenDialog(final Activity activity, final Runnable onDismissCallback) {
        Dialog prior = activeFallbackDialog != null ? activeFallbackDialog.get() : null;
        if (prior != null) {
            cancelAnimatorsFor(prior);
            if (prior.isShowing()) {
                try {
                    prior.setOnDismissListener(null);
                    prior.dismiss();
                } catch (Throwable ignored) {}
            }
        }
        dismissActiveChildDialog();

        final HubState state = new HubState();
        final AnimTracker tracker = new AnimTracker();
        boolean initLight = MessengerSettings.resolveUiLight(activity);

        final Dialog dialog = new Dialog(activity,
                initLight ? android.R.style.Theme_Material_Light_NoActionBar : android.R.style.Theme_Material_NoActionBar);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        TRACKERS.put(dialog, tracker);

        final FrameLayout host = new FrameLayout(activity);
        dialog.setContentView(host);
        dialog.setOnDismissListener(d -> {
            tracker.cancelAll();
            TRACKERS.remove(dialog);
            dismissActiveChildDialog();
            Dialog cur = activeFallbackDialog != null ? activeFallbackDialog.get() : null;
            if (cur == dialog) {
                activeFallbackDialog = null;
                activeFallbackOwner = null;
            }
            refreshHostPolicies();
            if (onDismissCallback != null) onDismissCallback.run();
        });

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] = () -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            boolean light = MessengerSettings.resolveUiLight(activity);
            MessengerSettingsUi ui = new MessengerSettingsUi(activity, light);
            applySystemBars(dialog.getWindow(), ui);
            host.removeAllViews();
            View content = buildHubRoot(activity, ui, state, tracker,
                    () -> {
                        try { if (dialog.isShowing()) dialog.dismiss(); } catch (Throwable ignored) {}
                    },
                    () -> {
                        try { if (dialog.isShowing()) dialog.dismiss(); } catch (Throwable ignored) {}
                    },
                    () -> renderRef[0].run());
            host.addView(content, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            applyEdgeToEdgeInsets(content, ui);
        };
        renderRef[0].run();

        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(new ColorDrawable(initLight ? 0xFFF0F2F5 : 0xFF000000));
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }

        activeFallbackDialog = new WeakReference<>(dialog);
        activeFallbackOwner = new WeakReference<>(activity);
        dialog.show();
        return dialog;
    }

    static void refreshHostPolicies() {
        Activity cur = MessengerRuntime.getCurrentActivity();
        if (cur != null && !(cur instanceof MessengerSettingsActivity)) {
            MessengerRuntime.applyActivityPolicies(cur);
            MessengerAppearanceWave3Helpers.refreshMonetPalette(cur);
            MessengerAppearanceWave3Helpers.applySmallerStoriesRowOnActivity(cur);
            MessengerAppearanceWave3Helpers.applyInvisibleButtonsOnActivity(cur);
            if (cur.getClass().getName().endsWith(".MainActivity")) {
                MessengerRuntime.attachQuickPill(cur);
                MessengerGlassTabBar.applyOrRestore(cur);
            }
        }
    }

    @SuppressWarnings("deprecation")
    static void applySystemBars(Window window, MessengerSettingsUi ui) {
        if (window == null) return;
        try {
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS
                    | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
            window.setStatusBarColor(ui.background);
            window.setNavigationBarColor(ui.background);
            window.setBackgroundDrawable(new ColorDrawable(ui.background));
            View decor = window.getDecorView();
            if (decor != null) {
                if (Build.VERSION.SDK_INT >= 30) {
                    WindowInsetsController ctrl = decor.getWindowInsetsController();
                    if (ctrl != null) {
                        int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                        ctrl.setSystemBarsAppearance(ui.light ? mask : 0, mask);
                    }
                } else {
                    int flags = decor.getSystemUiVisibility();
                    int lightFlags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                    flags = ui.light ? (flags | lightFlags) : (flags & ~lightFlags);
                    decor.setSystemUiVisibility(flags);
                }
            }
        } catch (Throwable ignored) {}
    }

    @SuppressWarnings("deprecation")
    private static void applyEdgeToEdgeInsets(final View root, final MessengerSettingsUi ui) {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int left = insets.getSystemWindowInsetLeft();
            int top = insets.getSystemWindowInsetTop();
            int right = insets.getSystemWindowInsetRight();
            int bottom = insets.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT >= 28) {
                DisplayCutout cutout = insets.getDisplayCutout();
                if (cutout != null) {
                    left = Math.max(left, cutout.getSafeInsetLeft());
                    top = Math.max(top, cutout.getSafeInsetTop());
                    right = Math.max(right, cutout.getSafeInsetRight());
                    bottom = Math.max(bottom, cutout.getSafeInsetBottom());
                }
            }
            v.setPadding(left, top, right, bottom);
            return insets;
        });
        root.requestApplyInsets();
    }

    // ── Main Hush-Grade Hub Builder ─────────────────────────────────────────

    private static View buildHubRoot(
            final Activity activity,
            final MessengerSettingsUi ui,
            final HubState state,
            final AnimTracker tracker,
            final Runnable onClose,
            final Runnable onOpenMessenger,
            final Runnable onFullRebuild
    ) {
        if (!state.initializedSections) {
            state.initializedSections = true;
            if (MessengerSettings.isUiListMode()) {
                for (MessengerPatchFeature.Section s : MessengerPatchFeature.Section.values()) {
                    state.openControlSections.add(s.name());
                }
            } else {
                // Open the first section containing installed patches (like Hush's INBOX) for an inviting landing view
                for (MessengerPatchFeature.Section s : MessengerPatchFeature.Section.values()) {
                    if (hasAppliedInSection(s)) {
                        state.openControlSections.add(s.name());
                        break;
                    }
                }
            }
            state.openAppSections.add("quick_access");
            state.openAppSections.add("quick_setups");
            state.openAppSections.add("appearance");
            state.openAppSections.add("choices");
            state.openAppSections.add("about");
        }

        final LinearLayout root = ui.column();
        root.setBackgroundColor(ui.background);
        final int screenWdp = activity.getResources().getConfiguration().screenWidthDp;
        final int sideGutterPx = screenWdp > 680 ? Math.max(0, (activity.getResources().getDisplayMetrics().widthPixels - ui.dp(620)) / 2) : 0;

        // ── 1. Sticky Header: Toolbar + 2-Tab Segmented Switcher ────────────
        LinearLayout header = ui.column();
        header.setBackgroundColor(ui.background);
        header.setPadding(ui.dp(16) + sideGutterPx, ui.dp(8), ui.dp(16) + sideGutterPx, ui.dp(4));
        header.setClipToPadding(false);

        LinearLayout toolbar = ui.row();

        ImageButton backBtn = new ImageButton(activity);
        backBtn.setImageDrawable(MessengerVectorIcons.icon(activity, MessengerVectorIcons.BACK, ui.heading));
        backBtn.setScaleType(ImageView.ScaleType.CENTER);
        backBtn.setPadding(0, 0, 0, 0);
        backBtn.setBackground(ui.interactive(ui.background, 0, 12, ui.heading, 0));
        backBtn.setContentDescription(MessengerI18n.t("Quay lại", "Back"));
        backBtn.setOnClickListener(v -> {
            hapticTick(v);
            onClose.run();
        });
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48));
        backLp.setMarginEnd(ui.dp(8));
        toolbar.addView(backBtn, backLp);

        final TextView barTitle = ui.shimmerTitle("Messenger X0R", 20f);
        barTitle.setMaxLines(1);
        barTitle.setAutoSizeTextTypeUniformWithConfiguration(15, 20, 1, TypedValue.COMPLEX_UNIT_SP);
        barTitle.setAlpha("app".equals(state.activeTab) ? 1f : 0f);
        toolbar.addView(barTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button openBtn = ui.button(MessengerI18n.t("Mở", "Open"));
        openBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
        openBtn.setTextColor(ui.heading);
        openBtn.setBackground(new InsetDrawable(ui.interactive(ui.background, ui.accent, 12, ui.heading, 1), 0, ui.dp(6), 0, ui.dp(6)));
        openBtn.setPadding(ui.dp(14), ui.dp(6), ui.dp(14), ui.dp(6));
        openBtn.setMinWidth(ui.dp(68));
        openBtn.setMinimumWidth(ui.dp(68));
        openBtn.setMinHeight(ui.dp(48));
        openBtn.setMinimumHeight(ui.dp(48));
        openBtn.setMaxLines(1);
        openBtn.setContentDescription(MessengerI18n.t("Mở Messenger", "Open Messenger"));
        openBtn.setOnClickListener(v -> {
            hapticTick(v);
            onOpenMessenger.run();
        });
        LinearLayout.LayoutParams openLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        openLp.setMarginStart(ui.dp(10));
        toolbar.addView(openBtn, openLp);
        LinearLayout.LayoutParams toolbarLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        toolbarLp.setMarginStart(-ui.dp(12));
        header.addView(toolbar, toolbarLp);

        // 2-Tab Segmented Control Pill (Controls | App)
        LinearLayout tabTrack = ui.row();
        tabTrack.setPadding(ui.dp(3), ui.dp(3), ui.dp(3), ui.dp(3));
        tabTrack.setBackground(ui.shape(ui.surface, ui.line, 13));

        final Button controlsTabBtn = ui.button(MessengerI18n.t("Điều khiển", "Controls"));
        final Button appTabBtn = ui.button(MessengerI18n.t("Ứng dụng", "App"));
        controlsTabBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        appTabBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        controlsTabBtn.setMinHeight(ui.dp(48));
        controlsTabBtn.setMinimumHeight(ui.dp(48));
        appTabBtn.setMinHeight(ui.dp(48));
        appTabBtn.setMinimumHeight(ui.dp(48));
        tabTrack.addView(controlsTabBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        tabTrack.addView(appTabBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams tabLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tabLp.topMargin = ui.dp(6);
        header.addView(tabTrack, tabLp);

        ui.add(root, header, 0);

        // ── 2. Pages Stack (Controls ScrollView + App ScrollView) ───────────
        final FrameLayout pageHost = new FrameLayout(activity);
        LinearLayout.LayoutParams pageLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(pageHost, pageLp);

        // Sticky Bottom Restart Bar (shown dynamically when any restartRequired patch changes)
        final LinearLayout restartBar = ui.row();
        restartBar.setBackground(ui.interactive(ui.card, ui.heading, 12, ui.heading, 1));
        restartBar.setPaddingRelative(ui.dp(14), ui.dp(10), ui.dp(16), ui.dp(10));
        restartBar.setMinimumHeight(ui.dp(52));
        restartBar.setClickable(true);
        restartBar.setOnClickListener(v -> {
            hapticTick(v);
            restartMessenger(activity);
        });
        final TextView restartWaitingTv = ui.text("", 14f, ui.text, false);
        restartWaitingTv.setGravity(Gravity.CENTER_VERTICAL);
        Drawable wrenchIcon = MessengerVectorIcons.icon(activity, MessengerVectorIcons.WRENCH, ui.heading);
        wrenchIcon.setBounds(0, 0, ui.dp(20), ui.dp(20));
        restartWaitingTv.setCompoundDrawablesRelative(wrenchIcon, null, null, null);
        restartWaitingTv.setCompoundDrawablePadding(ui.dp(10));
        restartBar.addView(restartWaitingTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView restartNowTv = ui.text(MessengerI18n.t("Khởi động lại", "Restart"), 14.5f, ui.heading, true);
        LinearLayout.LayoutParams rnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rnLp.setMarginStart(ui.dp(10));
        restartBar.addView(restartNowTv, rnLp);

        final LinearLayout restartWrap = ui.column();
        restartWrap.setBackgroundColor(ui.background);
        restartWrap.setPadding(ui.dp(16) + sideGutterPx, ui.dp(6), ui.dp(16) + sideGutterPx, ui.dp(10));
        restartWrap.addView(restartBar);
        restartWrap.setVisibility(state.pendingRestarts > 0 ? View.VISIBLE : View.GONE);
        root.addView(restartWrap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final Runnable updateRestartBar = () -> {
            if (state.pendingRestarts <= 0) {
                restartWrap.setVisibility(View.GONE);
                return;
            }
            restartWaitingTv.setText(MessengerI18n.t(
                    state.pendingRestarts + " thay đổi cần khởi động lại",
                    state.pendingRestarts + (state.pendingRestarts == 1 ? " change needs a restart" : " changes need a restart")));
            if (restartWrap.getVisibility() != View.VISIBLE) {
                restartWrap.setVisibility(View.VISIBLE);
                restartWrap.setAlpha(0f);
                restartWrap.setTranslationY(ui.dp(14));
                AnimatorSet in = new AnimatorSet();
                in.playTogether(
                        ObjectAnimator.ofFloat(restartWrap, View.ALPHA, 0f, 1f),
                        ObjectAnimator.ofFloat(restartWrap, View.TRANSLATION_Y, ui.dp(14), 0f));
                in.setDuration(200L);
                in.setInterpolator(EASE_OUT_CUBIC);
                tracker.start(in);
            }
        };
        updateRestartBar.run();

        // Build Controls Page
        final ScrollView controlsScroll = new ScrollView(activity);
        controlsScroll.setFillViewport(true);
        controlsScroll.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        controlsScroll.setFocusableInTouchMode(true);
        final LinearLayout controlsContent = ui.column();
        if (sideGutterPx > 0) {
            controlsContent.setPadding(sideGutterPx, 0, sideGutterPx, 0);
        }
        controlsScroll.addView(controlsContent, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pageHost.addView(controlsScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Build App Page
        final ScrollView appScroll = new ScrollView(activity);
        appScroll.setFillViewport(true);
        final LinearLayout appContent = ui.column();
        appContent.setPadding(ui.dp(16) + sideGutterPx, ui.dp(8), ui.dp(16) + sideGutterPx, ui.dp(24));
        appScroll.addView(appContent, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        pageHost.addView(appScroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final Runnable preservingRebuild = () -> {
            state.controlsScrollY = controlsScroll.getScrollY();
            state.appScrollY = appScroll.getScrollY();
            onFullRebuild.run();
        };

        // Populate Controls Page & wire exact descendant-bounds scroll-linked top-bar title fade
        final View[] heroTitleRef = new View[1];
        populateControlsPage(activity, ui, state, tracker, controlsContent, heroTitleRef, updateRestartBar, preservingRebuild);
        populateAppPage(activity, ui, state, tracker, appContent, preservingRebuild);

        final android.graphics.Rect heroRect = new android.graphics.Rect();
        final Runnable updateBarAlphaFromScroll = () -> {
            if (!"controls".equals(state.activeTab)) {
                barTitle.setAlpha(1f);
                return;
            }
            View heroTitle = heroTitleRef[0];
            if (heroTitle == null || heroTitle.getHeight() <= 0) {
                barTitle.setAlpha(0f);
                return;
            }
            heroRect.set(0, 0, heroTitle.getWidth(), heroTitle.getHeight());
            try {
                controlsContent.offsetDescendantRectToMyCoords(heroTitle, heroRect);
            } catch (Throwable ignored) {}
            int y = controlsScroll.getScrollY();
            float start = heroRect.bottom - ui.dp(6);
            float span = Math.max(1f, ui.dp(24));
            float progress = Math.max(0f, Math.min(1f, (y - start) / span));
            barTitle.setAlpha(progress);
        };
        controlsScroll.getViewTreeObserver().addOnScrollChangedListener(updateBarAlphaFromScroll::run);

        if (state.controlsScrollY > 0) {
            final int savedC = state.controlsScrollY;
            controlsScroll.post(() -> {
                controlsScroll.scrollTo(0, savedC);
                updateBarAlphaFromScroll.run();
            });
        }
        if (state.appScrollY > 0) {
            final int savedA = state.appScrollY;
            appScroll.post(() -> appScroll.scrollTo(0, savedA));
        }

        final Runnable[] syncTabUi = new Runnable[1];
        syncTabUi[0] = () -> {
            boolean isControls = "controls".equals(state.activeTab);
            controlsTabBtn.setSelected(isControls);
            appTabBtn.setSelected(!isControls);
            controlsTabBtn.setTextColor(isControls ? ui.onAccent : ui.muted);
            appTabBtn.setTextColor(!isControls ? ui.onAccent : ui.muted);
            controlsTabBtn.setBackground(ui.interactive(isControls ? ui.accentFill : ui.surface, 0, 10, ui.heading, 0));
            appTabBtn.setBackground(ui.interactive(!isControls ? ui.accentFill : ui.surface, 0, 10, ui.heading, 0));

            controlsScroll.setVisibility(isControls ? View.VISIBLE : View.GONE);
            appScroll.setVisibility(!isControls ? View.VISIBLE : View.GONE);
            if (!isControls) {
                barTitle.setAlpha(1f);
                hideKeyboard(activity, root);
            } else {
                updateBarAlphaFromScroll.run();
            }
        };
        syncTabUi[0].run();

        controlsTabBtn.setOnClickListener(v -> {
            hapticTick(v);
            if (!"controls".equals(state.activeTab)) {
                state.activeTab = "controls";
                syncTabUi[0].run();
                animatePageReveal(tracker, controlsScroll);
            }
        });
        appTabBtn.setOnClickListener(v -> {
            hapticTick(v);
            if (!"app".equals(state.activeTab)) {
                state.activeTab = "app";
                syncTabUi[0].run();
                animatePageReveal(tracker, appScroll);
            }
        });

        return root;
    }

    // ── TAB 1: CONTROLS PAGE ────────────────────────────────────────────────

    private static void populateControlsPage(
            final Activity activity,
            final MessengerSettingsUi ui,
            final HubState state,
            final AnimTracker tracker,
            final LinearLayout parent,
            final View[] heroTitleOut,
            final Runnable onRestartCountChanged,
            final Runnable onFullRebuild
    ) {
        parent.removeAllViews();

        // 1. Centered Hero Brand Header (Icon + Shimmering Name + Dynamic Version)
        LinearLayout hero = ui.column();
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(ui.dp(24), ui.dp(24), ui.dp(24), ui.dp(18));

        ImageView logo = new ImageView(activity);
        logo.setImageDrawable(MessengerVectorIcons.createLogoDrawable(activity));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hero.addView(logo, new LinearLayout.LayoutParams(ui.dp(64), ui.dp(64)));

        TextView heroName = ui.shimmerTitle("Messenger X0R", 32f);
        heroName.setGravity(Gravity.CENTER);
        heroName.setMaxLines(1);
        heroName.setAutoSizeTextTypeUniformWithConfiguration(20, 32, 1, TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams hnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hnLp.topMargin = ui.dp(12);
        hero.addView(heroName, hnLp);
        heroTitleOut[0] = heroName;

        String hostVer = getHostVersionName(activity);
        String verLine = hostVer != null && !hostVer.isEmpty()
                ? MessengerI18n.t(
                        "Phiên bản " + BuildConfig.BUNDLE_VERSION + " cho Messenger " + hostVer,
                        "Version " + BuildConfig.BUNDLE_VERSION + " for Messenger " + hostVer)
                : MessengerI18n.t(
                        "Phiên bản " + BuildConfig.BUNDLE_VERSION,
                        "Version " + BuildConfig.BUNDLE_VERSION);
        TextView verTv = ui.text(verLine, 13f, ui.muted, false);
        verTv.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        verLp.topMargin = ui.dp(4);
        hero.addView(verTv, verLp);
        ui.add(parent, hero, 0);

        // 2. Clean Search Field + Clear Button + Live Installed Count
        LinearLayout searchWrap = ui.column();
        searchWrap.setPadding(ui.dp(16), 0, ui.dp(16), ui.dp(10));

        LinearLayout searchRow = ui.row();
        final EditText searchEt = ui.field(
                MessengerI18n.t("Tìm tính năng", "Find a control"), 100, true);
        searchEt.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        if (!state.searchQuery.isEmpty()) {
            searchEt.setText(state.searchQuery);
            searchEt.setSelection(state.searchQuery.length());
        }
        searchEt.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                hideKeyboard(activity, searchEt);
                return true;
            }
            return false;
        });
        searchRow.addView(searchEt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Button clearBtn = ui.button(MessengerI18n.t("Xóa", "Clear"));
        clearBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        clearBtn.setMinWidth(ui.dp(56));
        clearBtn.setMinimumWidth(ui.dp(56));
        clearBtn.setVisibility(state.searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clrLp.setMarginStart(ui.dp(8));
        searchRow.addView(clearBtn, clrLp);
        ui.add(searchWrap, searchRow, 0);

        final TextView searchStatusTv = ui.text("", 12f, ui.muted, false);
        ui.add(searchWrap, searchStatusTv, 6);
        ui.add(parent, searchWrap, 0);

        // 3. Full-Bleed Hairline List/Category Toggle Row (Hush exact signature!)
        final LinearLayout viewToggleRow = ui.row();
        viewToggleRow.setMinimumHeight(ui.dp(48));
        viewToggleRow.setClickable(true);
        viewToggleRow.setFocusable(true);
        final TextView viewToggleTv = ui.text("", 15f, ui.text, true);
        LinearLayout.LayoutParams vtLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        vtLp.setMarginStart(ui.dp(52));
        vtLp.setMarginEnd(ui.dp(16));
        viewToggleRow.addView(viewToggleTv, vtLp);
        ui.add(parent, viewToggleRow, 0);

        // 4. Padded Body (Status Card + Collapsible Category Sections)
        final LinearLayout body = ui.column();
        body.setPadding(ui.dp(16), ui.dp(12), ui.dp(16), ui.dp(24));
        ui.add(parent, body, 0);

        // Status & Master Pause Card (tight Hush vertical proportions)
        LinearLayout statusCard = ui.panel();
        statusCard.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(2));

        LinearLayout statusTop = ui.row();
        LinearLayout statusLeft = ui.column();
        final TextView enabledCountTv = ui.text("", 15f, ui.text, true);
        ui.add(statusLeft, enabledCountTv, 0);
        final TextView statusNoteTv = ui.text(
                MessengerI18n.t("Mọi lựa chọn được tự động lưu.", "Your choices are saved automatically."),
                12f, ui.muted, false);
        ui.add(statusLeft, statusNoteTv, 4);
        statusTop.addView(statusLeft, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Button enabledOnlyChip = ui.compactChoice(
                MessengerI18n.t("Chỉ xem đang bật", "Enabled only"), state.enabledOnly);
        enabledOnlyChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        enabledOnlyChip.setMinHeight(ui.dp(30));
        enabledOnlyChip.setMinimumHeight(ui.dp(30));
        enabledOnlyChip.setPadding(ui.dp(10), ui.dp(4), ui.dp(10), ui.dp(4));
        LinearLayout.LayoutParams eoLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        eoLp.setMarginStart(ui.dp(8));
        eoLp.setMarginEnd(ui.dp(2));
        statusTop.addView(enabledOnlyChip, eoLp);
        ui.add(statusCard, statusTop, 0);

        if (MessengerLogger.isSafeMode()) {
            ui.add(statusCard, ui.notice(MessengerI18n.t(
                    "Chế độ An toàn CrashGuard đang bật. Mọi bản vá tùy chọn đang tạm ngưng để giữ ứng dụng ổn định.",
                    "CrashGuard Safe Mode is active. Optional controls are paused to keep Messenger stable."), true), 8);
            Button resumeSafeBtn = ui.button(MessengerI18n.t("Tắt Chế độ An toàn", "Exit Safe Mode"));
            resumeSafeBtn.setOnClickListener(v -> {
                hapticTick(v);
                MessengerLogger.clearSafeMode(activity);
                onFullRebuild.run();
            });
            ui.add(statusCard, resumeSafeBtn, 8);
        }

        ui.rule(statusCard, 8);

        LinearLayout pauseRow = buildSimpleSwitchRow(
                activity, ui,
                MessengerVectorIcons.PAUSE,
                MessengerI18n.t("Tạm dừng toàn bộ bản vá", "Pause all changes"),
                "",
                MessengerSettings.isMasterPausedFlag(),
                true,
                checked -> {
                    MessengerSettings.setPaused(checked);
                    onFullRebuild.run();
                });
        ui.add(statusCard, pauseRow, 0);
        ui.add(body, statusCard, 0);

        // Dynamic Sections Container
        final LinearLayout sectionsHost = ui.column();
        ui.add(body, sectionsHost, 4);

        final TextView footerNote = ui.text(
                MessengerI18n.t(
                        "Một số thay đổi áp dụng sau khi chọn Ứng dụng > Khởi động lại Messenger.",
                        "Some changes apply after App > Restart Messenger."),
                12f, ui.muted, false);
        ui.add(body, footerNote, 16);

        final Runnable updateStatusSummary = () -> {
            int applied = MessengerSettings.getAppliedCount();
            int active = MessengerSettings.getActiveFeatureCount();
            if (MessengerSettings.isPaused()) {
                enabledCountTv.setText(MessengerI18n.t("Đang tạm dừng toàn bộ bản vá", "All changes paused"));
                statusNoteTv.setText(MessengerI18n.t(
                        "Messenger đang chạy như bản gốc. Tắt tạm dừng để bật lại cấu hình của bạn.",
                        "Messenger is behaving like stock. Turn pause off to resume your choices."));
            } else {
                enabledCountTv.setText(MessengerI18n.t(
                        active + " tính năng đang bật",
                        active + (active == 1 ? " control enabled" : " controls enabled")));
                statusNoteTv.setText(MessengerI18n.t(
                        "Mọi lựa chọn được tự động lưu.",
                        "Your choices are saved automatically."));
            }
            if (state.searchQuery.isEmpty() && !state.enabledOnly) {
                searchStatusTv.setText(MessengerI18n.t(
                        applied + " / " + applied + " tính năng đã cài",
                        applied + " of " + applied + " installed controls"));
            }
        };

        final Runnable updateViewToggleVisual = () -> {
            boolean allOpen = isAllVisibleSectionsOpen(state);
            String label = allOpen
                    ? MessengerI18n.t("Thu gọn theo danh mục", "Show by category")
                    : MessengerI18n.t("Hiện tất cả tính năng dạng danh sách", "Show all settings as a list");
            viewToggleTv.setText(label);
            viewToggleRow.setContentDescription(label);
            int iconKind = allOpen ? MessengerVectorIcons.CATEGORIES : MessengerVectorIcons.MENU_LIST;
            viewToggleRow.setBackground(ui.rowWithIcon(ui.hairlineStrip(ui.surface), iconKind, 18, false, 0));
        };

        final Runnable[] populateSectionsRef = new Runnable[1];
        populateSectionsRef[0] = () -> {
            sectionsHost.removeAllViews();
            updateStatusSummary.run();
            String needle = MessengerI18n.fold(state.searchQuery);
            boolean searching = !needle.isEmpty();
            int totalMatched = 0;

            for (final MessengerPatchFeature.Section section : MessengerPatchFeature.Section.values()) {
                final List<MessengerPatchFeature> items = new ArrayList<>();
                int onCount = 0;
                for (MessengerPatchFeature f : MessengerPatchFeature.values()) {
                    if (f.section != section) continue;
                    if (!MessengerSettings.isApplied(f)) continue;
                    boolean active = MessengerSettings.isActive(f);
                    if (state.enabledOnly && !active) continue;
                    if (searching) {
                        String hay = MessengerI18n.fold(f.titleVi + " " + f.titleEn + " " + f.descVi + " " + f.descEn + " " + f.id);
                        if (!hay.contains(needle)) continue;
                    }
                    if (active) onCount++;
                    items.add(f);
                }
                if (items.isEmpty()) continue;
                totalMatched += items.size();

                final String secId = section.name();
                final boolean isOpen = searching || state.enabledOnly || state.openControlSections.contains(secId);

                LinearLayout group = ui.column();

                // Accordion Section Header (Hush style: uppercase blue label, tally, rotating chevron)
                LinearLayout secHdr = ui.row();
                secHdr.setMinimumHeight(ui.dp(48));
                secHdr.setBackground(ui.interactive(0, 0, 8, ui.heading, 0));
                secHdr.setPadding(ui.dp(4), ui.dp(20), ui.dp(4), ui.dp(8));
                secHdr.setClickable(true);
                secHdr.setFocusable(true);

                TextView secTitle = ui.heading(MessengerI18n.t(section.titleVi, section.titleEn));
                secHdr.addView(secTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                final TextView tallyTv = ui.text(onCount + "/" + items.size(), 12f, ui.muted, false);
                LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                tLp.setMarginEnd(ui.dp(8));
                secHdr.addView(tallyTv, tLp);

                final ImageView chevronIv = new ImageView(activity);
                chevronIv.setImageDrawable(MessengerVectorIcons.chevron(ui.muted, ui.dp(2), 1));
                chevronIv.setRotation(isOpen ? 180f : 0f);
                chevronIv.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                secHdr.addView(chevronIv, new LinearLayout.LayoutParams(ui.dp(20), ui.dp(20)));
                ui.add(group, secHdr, 0);

                // Section Card Body with clean 1dp middle hairline dividers ONLY between rows
                final LinearLayout cardBody = ui.column();
                cardBody.setBackground(ui.cardShape());
                cardBody.setPadding(ui.dp(1), ui.dp(4), ui.dp(1), ui.dp(4));
                GradientDrawable midDiv = ui.shape(ui.line, 0, 0);
                midDiv.setSize(1, ui.dp(1));
                cardBody.setDividerDrawable(midDiv);
                cardBody.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
                cardBody.setVisibility(isOpen ? View.VISIBLE : View.GONE);

                for (final MessengerPatchFeature f : items) {
                    View rowView = buildFeatureRowWithInlineExtras(
                            activity, ui, f,
                            () -> {
                                int nowOn = 0;
                                for (MessengerPatchFeature item : items) {
                                    if (MessengerSettings.isActive(item)) nowOn++;
                                }
                                tallyTv.setText(nowOn + "/" + items.size());
                                updateStatusSummary.run();
                            },
                            () -> {
                                state.pendingRestarts++;
                                onRestartCountChanged.run();
                            },
                            onFullRebuild);
                    ui.add(cardBody, rowView, 0);
                }
                ui.add(group, cardBody, 0);

                final boolean[] openState = new boolean[]{isOpen};
                secHdr.setOnClickListener(v -> {
                    hapticTick(v);
                    openState[0] = !openState[0];
                    if (openState[0]) {
                        state.openControlSections.add(secId);
                    } else {
                        state.openControlSections.remove(secId);
                    }
                    MessengerSettings.setUiListMode(isAllVisibleSectionsOpen(state));
                    animateSectionToggle(tracker, cardBody, chevronIv, openState[0], ui.dp(6));
                    updateViewToggleVisual.run();
                });

                ui.add(sectionsHost, group, 0);
            }

            if (searching || state.enabledOnly) {
                searchStatusTv.setText(MessengerI18n.t(
                        totalMatched + " tính năng phù hợp",
                        totalMatched + (totalMatched == 1 ? " matching control" : " matching controls")));
            }

            if (totalMatched == 0) {
                LinearLayout emptyCard = ui.panel();
                ui.add(emptyCard, ui.shimmerTitle(MessengerI18n.t(
                        "Không tìm thấy tính năng phù hợp", "No matching controls"), 17f), 0);
                ui.add(emptyCard, ui.text(MessengerI18n.t(
                        "Thử từ khóa khác (gõ không dấu vẫn khớp) hoặc xóa bộ lọc đang bật.",
                        "Try another keyword or clear your active filter."), 13.5f, ui.muted, false), 8);
                Button resetFilterBtn = ui.button(MessengerI18n.t("Xóa bộ lọc", "Clear filters"));
                resetFilterBtn.setOnClickListener(v -> {
                    hapticTick(v);
                    state.searchQuery = "";
                    state.enabledOnly = false;
                    searchEt.setText("");
                    onFullRebuild.run();
                });
                ui.add(emptyCard, resetFilterBtn, 14);
                ui.add(sectionsHost, emptyCard, 12);
            }
            updateViewToggleVisual.run();
        };

        viewToggleRow.setOnClickListener(v -> {
            hapticTick(v);
            boolean makeAllOpen = !isAllVisibleSectionsOpen(state);
            state.openControlSections.clear();
            if (makeAllOpen) {
                for (MessengerPatchFeature.Section s : MessengerPatchFeature.Section.values()) {
                    state.openControlSections.add(s.name());
                }
            }
            MessengerSettings.setUiListMode(makeAllOpen);
            populateSectionsRef[0].run();
        });

        enabledOnlyChip.setOnClickListener(v -> {
            hapticTick(v);
            state.enabledOnly = !state.enabledOnly;
            enabledOnlyChip.setBackground(ui.interactive(
                    state.enabledOnly ? ui.accentFill : ui.surface, state.enabledOnly ? 0 : ui.line, 9, ui.heading, 1));
            enabledOnlyChip.setTextColor(state.enabledOnly ? ui.onAccent : ui.text);
            populateSectionsRef[0].run();
        });

        clearBtn.setOnClickListener(v -> {
            hapticTick(v);
            searchEt.setText("");
            searchEt.requestFocus();
        });

        searchEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                state.searchQuery = s == null ? "" : s.toString();
                clearBtn.setVisibility(state.searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                populateSectionsRef[0].run();
            }
        });

        populateSectionsRef[0].run();
    }

    /**
     * Builds a Hush-style feature row with leading monochrome vector icon, title, subtle Restart pill,
     * description, crisp 40x24dp switch (or Active status badge), PLUS any contextual inline sub-controls!
     */
    private static View buildFeatureRowWithInlineExtras(
            final Activity activity,
            final MessengerSettingsUi ui,
            final MessengerPatchFeature f,
            final Runnable onCountsUpdated,
            final Runnable onRestartNeeded,
            final Runnable onFullRebuild
    ) {
        final boolean toggleable = f.isToggleable();
        LinearLayout row = ui.row();
        row.setMinimumHeight(ui.dp(64));
        row.setGravity(Gravity.TOP);

        LinearLayout labels = ui.column();
        MessengerSettingsUi.TitleLine titleLine = ui.titleLine();
        titleLine.setMinimumHeight(ui.dp(24));
        TextView titleTv = ui.text(MessengerI18n.t(f.titleVi, f.titleEn), 15.5f, ui.text, true);
        titleTv.setLineSpacing(0f, 1f);
        titleLine.addView(titleTv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        if (f.restartRequired) {
            TextView restartBadge = ui.text(
                    MessengerI18n.t("Khởi động lại", "Restart"),
                    11f, ui.warning, false);
            restartBadge.setBackground(ui.shape(ui.warningSurface, ui.warningBorder, 4));
            restartBadge.setPadding(ui.dp(6), ui.dp(2), ui.dp(6), ui.dp(2));
            titleLine.badge(restartBadge);
        }

        LinearLayout.LayoutParams tlLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        // Reserve room beside title for the overlaid 48dp switch (or Active pill) so description spans full card width below!
        tlLp.setMarginEnd(ui.dp(toggleable ? 56 : 74));
        labels.addView(titleLine, tlLp);

        String desc = MessengerI18n.t(f.descVi, f.descEn);
        if (desc != null && !desc.isEmpty()) {
            TextView descTv = ui.text(desc, 13f, ui.muted, false);
            descTv.setLineSpacing(ui.dp(1), 1f);
            ui.add(labels, descTv, 4);
        }

        LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lblLp.setMarginStart(ui.dp(38));
        row.addView(labels, lblLp);

        if (toggleable) {
            final Switch sw = ui.toggle(
                    MessengerI18n.t(f.titleVi, f.titleEn), desc, MessengerSettings.getFeatureEnabled(f));
            sw.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            sw.setOnCheckedChangeListener((btn, checked) -> {
                hapticTick(btn);
                boolean conflictDisabledOther =
                        (checked && f == MessengerPatchFeature.SECURE_CHAT
                                && MessengerSettings.isApplied(MessengerPatchFeature.ALLOW_SCREENSHOTS)
                                && MessengerSettings.getFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS))
                        || (checked && f == MessengerPatchFeature.ALLOW_SCREENSHOTS
                                && MessengerSettings.isApplied(MessengerPatchFeature.SECURE_CHAT)
                                && MessengerSettings.getFeatureEnabled(MessengerPatchFeature.SECURE_CHAT));
                MessengerSettings.setFeatureEnabled(f, checked);
                onCountsUpdated.run();
                if (f.restartRequired) {
                    onRestartNeeded.run();
                }
                if (conflictDisabledOther) {
                    String msg = (f == MessengerPatchFeature.SECURE_CHAT)
                            ? MessengerI18n.t(
                                    "Đã tự tắt 'Cho phép chụp màn hình' để tránh xung đột với 'Khóa riêng tư'.",
                                    "Auto-disabled 'Allow screenshots' because it conflicts with 'Secure chat'.")
                            : MessengerI18n.t(
                                    "Đã tự tắt 'Khóa riêng tư' để tránh xung đột với 'Cho phép chụp màn hình'.",
                                    "Auto-disabled 'Secure chat' because it conflicts with 'Allow screenshots'.");
                    Toast.makeText(activity, msg, Toast.LENGTH_SHORT).show();
                    onFullRebuild.run();
                }
            });
            LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(ui.dp(48), ViewGroup.LayoutParams.WRAP_CONTENT);
            swLp.setMarginStart(-ui.dp(48));
            row.addView(sw, swLp);
            row.setOnClickListener(v -> sw.toggle());
        } else {
            TextView pill = ui.text(MessengerI18n.t("Đã bật", "Active"), 11.5f, ui.accent, true);
            pill.setBackground(ui.shape(ui.infoSurface, ui.infoBorder, 6));
            pill.setPadding(ui.dp(8), ui.dp(3), ui.dp(8), ui.dp(3));
            pill.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(ui.dp(66), ViewGroup.LayoutParams.WRAP_CONTENT);
            pLp.setMarginStart(-ui.dp(66));
            row.addView(pill, pLp);
        }

        int iconKind = MessengerVectorIcons.forFeature(f);
        row.setBackground(ui.rowWithIcon(ui.interactive(0, 0, 6, ui.heading, 0), iconKind, 11, false, 0));
        row.setPadding(ui.dp(11), ui.dp(10), ui.dp(11), ui.dp(10));

        // Attach inline sub-controls directly under their parent feature, aligned to the 11dp icon edge like Hush
        LinearLayout extras = buildInlineExtrasForFeature(activity, ui, f, onFullRebuild);
        if (extras == null) {
            return row;
        }
        LinearLayout wrapper = ui.column();
        ui.add(wrapper, row, 0);
        extras.setPadding(ui.dp(11), 0, ui.dp(11), ui.dp(12));
        ui.add(wrapper, extras, 0);
        return wrapper;
    }

    private static LinearLayout buildInlineExtrasForFeature(
            final Activity activity,
            final MessengerSettingsUi ui,
            final MessengerPatchFeature f,
            final Runnable onFullRebuild
    ) {
        if (f == MessengerPatchFeature.MESSAGE_LOG || f == MessengerPatchFeature.KEEP_UNSENT_MESSAGES) {
            // Attach button to MESSAGE_LOG (or KEEP_UNSENT_MESSAGES if MESSAGE_LOG isn't applied)
            if (f == MessengerPatchFeature.KEEP_UNSENT_MESSAGES
                    && MessengerSettings.isApplied(MessengerPatchFeature.MESSAGE_LOG)) {
                return null;
            }
            LinearLayout box = ui.column();
            Button btn = ui.button(MessengerI18n.t("Mở Nhật ký tin nhắn & Tin thu hồi (", "Open Message & Unsent Log (")
                    + MessengerMessageLog.size() + ")");
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            btn.setOnClickListener(v -> {
                hapticTick(v);
                showMessageLogDialog(activity, ui, onFullRebuild);
            });
            ui.add(box, btn, 2);
            return box;
        }

        if (f == MessengerPatchFeature.WRITE_LONGER_NOTES) {
            LinearLayout box = ui.column();
            ui.add(box, ui.text(MessengerI18n.t("Giới hạn ký tự Ghi chú", "Notes character limit"), 12.5f, ui.muted, false), 0);
            MessengerSettingsUi.WrapFlowLayout flow = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(6), ui.dp(6));
            int cur = MessengerSettings.getNoteCharLimit();
            for (final int opt : new int[]{60, 120, 250, 500}) {
                Button chip = ui.compactChoice(opt + " " + MessengerI18n.t("ký tự", "chars"), opt == cur);
                chip.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerSettings.setNoteCharLimit(opt);
                    onFullRebuild.run();
                });
                flow.addView(chip);
            }
            ui.add(box, flow, 6);
            return box;
        }

        if (f == MessengerPatchFeature.SAVE_QUICKSNAP_VIEWONCE) {
            LinearLayout box = ui.column();
            LinearLayout sub = buildCompactSubSwitch(activity, ui,
                    MessengerI18n.t("Tự động lưu Quicksnap khi mở xem", "Auto-save Quicksnap on view"),
                    MessengerI18n.t("Tự động lưu vào MessengerX0R/Quicksnap (chống trùng).",
                            "Automatically saves to MessengerX0R/Quicksnap (deduplicated)."),
                    MessengerSettings.isQuicksnapAutoSaveEnabled(),
                    MessengerSettings::setQuicksnapAutoSaveEnabled);
            ui.add(box, sub, 0);
            return box;
        }

        if (f == MessengerPatchFeature.ENABLE_CHAT_HEADS_SPLIT) {
            LinearLayout box = ui.column();
            ui.add(box, ui.text(MessengerI18n.t("Chế độ Bong bóng nổi", "Floating chat mode"), 12.5f, ui.muted, false), 0);
            MessengerSettingsUi.WrapFlowLayout flow = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(6), ui.dp(6));
            String curMode = MessengerSettings.getBubblesMode();
            String[][] modes = {
                    {"chat_heads", MessengerI18n.t("Bong bóng chat", "Chat Heads")},
                    {"bubbles", MessengerI18n.t("Bong bóng Android", "Android Bubbles")},
                    {"stock", MessengerI18n.t("Mặc định gốc", "Stock")}
            };
            for (final String[] m : modes) {
                Button chip = ui.compactChoice(m[1], m[0].equals(curMode));
                chip.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerSettings.setBubblesMode(m[0]);
                    onFullRebuild.run();
                });
                flow.addView(chip);
            }
            ui.add(box, flow, 6);
            return box;
        }

        if (f == MessengerPatchFeature.SCREEN_REFRESH_RATE) {
            LinearLayout box = ui.column();
            ui.add(box, ui.text(MessengerI18n.t("Tần số quét màn hình", "Display refresh rate"), 12.5f, ui.muted, false), 0);
            MessengerSettingsUi.WrapFlowLayout flow = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(6), ui.dp(6));
            int curHz = MessengerSettings.getRefreshRateHz();
            for (final int hz : new int[]{-1, 120, 90, 60, 0}) {
                String lbl = hz < 0 ? MessengerI18n.t("Tối đa", "Max")
                        : hz == 0 ? MessengerI18n.t("Hệ thống", "System") : hz + "Hz";
                Button chip = ui.compactChoice(lbl, hz == curHz);
                chip.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerSettings.setRefreshRateHz(hz);
                    onFullRebuild.run();
                });
                flow.addView(chip);
            }
            ui.add(box, flow, 6);
            return box;
        }

        if (f == MessengerPatchFeature.THIN_STORY_RINGS) {
            LinearLayout box = ui.column();
            ui.add(box, ui.text(MessengerI18n.t("Độ mảnh vòng viền Tin", "Story ring thickness"), 12.5f, ui.muted, false), 0);
            MessengerSettingsUi.WrapFlowLayout flow = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(6), ui.dp(6));
            int curPct = MessengerSettings.getStoryRingPct();
            for (final int pct : new int[]{40, 55, 75}) {
                Button chip = ui.compactChoice(pct + "%", pct == curPct);
                chip.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerSettings.setStoryRingPct(pct);
                    onFullRebuild.run();
                });
                flow.addView(chip);
            }
            ui.add(box, flow, 6);
            return box;
        }

        if (f == MessengerPatchFeature.QUIET_MODE) {
            LinearLayout box = ui.column();
            ui.add(box, ui.text(MessengerI18n.t("Hẹn giờ Chế độ Yên lặng", "Quiet Mode timer"), 12.5f, ui.muted, false), 0);
            MessengerSettingsUi.WrapFlowLayout flow = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(6), ui.dp(6));
            boolean quietNow = MessengerSystemAndCallsHelpers.isQuietModeSilencingNow();
            Button offChip = ui.compactChoice(MessengerI18n.t("Tắt", "Off"),
                    !quietNow && !MessengerSettings.isQuietModeDaily());
            offChip.setOnClickListener(v -> {
                hapticTick(v);
                MessengerSettings.setQuietModeUntilMs(0L);
                MessengerSettings.setQuietModeDaily(false);
                onFullRebuild.run();
            });
            flow.addView(offChip);

            for (final int mins : new int[]{15, 60, 120, 480}) {
                final String lbl = mins < 60
                        ? mins + MessengerI18n.t(" phút", "m")
                        : (mins / 60) + MessengerI18n.t(" giờ", "h");
                Button chip = ui.compactChoice(lbl, false);
                chip.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerSettings.setFeatureEnabled(MessengerPatchFeature.QUIET_MODE, true);
                    MessengerSettings.setQuietModeUntilMs(System.currentTimeMillis() + mins * 60_000L);
                    Toast.makeText(activity, MessengerI18n.t("Đã bật Yên lặng " + lbl + "!", "Quiet Mode on for " + lbl + "!"),
                            Toast.LENGTH_SHORT).show();
                    onFullRebuild.run();
                });
                flow.addView(chip);
            }
            Button nightChip = ui.compactChoice(MessengerI18n.t("Đêm 23h-7h", "Night 23-7"),
                    MessengerSettings.isQuietModeDaily());
            nightChip.setOnClickListener(v -> {
                hapticTick(v);
                MessengerSettings.setFeatureEnabled(MessengerPatchFeature.QUIET_MODE, true);
                MessengerSettings.setQuietModeDaily(!MessengerSettings.isQuietModeDaily());
                onFullRebuild.run();
            });
            flow.addView(nightChip);
            ui.add(box, flow, 6);
            return box;
        }

        if (f == MessengerPatchFeature.SEE_THROUGH_TAB_BAR) {
            LinearLayout box = ui.column();
            ui.add(box, ui.text(MessengerI18n.t("Độ mờ thanh điều hướng", "Tab bar opacity"), 12.5f, ui.muted, false), 0);
            MessengerSettingsUi.WrapFlowLayout flow = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(6), ui.dp(6));
            int curOp = MessengerSettings.getTabBarOpacityPct();
            for (final int op : new int[]{30, 50, 70, 85}) {
                Button chip = ui.compactChoice(op + "%", op == curOp);
                chip.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerSettings.setTabBarOpacityPct(op);
                    onFullRebuild.run();
                });
                flow.addView(chip);
            }
            ui.add(box, flow, 6);
            return box;
        }

        if (f == MessengerPatchFeature.SQUARE_PROFILE_PICTURES) {
            LinearLayout box = ui.column();
            LinearLayout sub = buildCompactSubSwitch(activity, ui,
                    MessengerI18n.t("Bo góc ảnh đại diện", "Rounded square corners"),
                    MessengerI18n.t("Bo tròn nhẹ 4 góc thay vì vuông sắc cạnh.", "Uses soft rounded corners instead of sharp corners."),
                    MessengerSettings.isAvatarRoundedSquare(),
                    MessengerSettings::setAvatarRoundedSquare);
            ui.add(box, sub, 0);
            return box;
        }

        if (f == MessengerPatchFeature.SMALLER_STORIES_ROW) {
            LinearLayout box = ui.column();
            ui.add(box, ui.text(MessengerI18n.t("Tỷ lệ hàng Tin (Stories)", "Stories row scale"), 12.5f, ui.muted, false), 0);
            MessengerSettingsUi.WrapFlowLayout flow = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(6), ui.dp(6));
            int curSc = MessengerSettings.getStoryRowScalePct();
            for (final int sc : new int[]{75, 85, 100}) {
                Button chip = ui.compactChoice(sc + "%", sc == curSc);
                chip.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerSettings.setStoryRowScalePct(sc);
                    onFullRebuild.run();
                });
                flow.addView(chip);
            }
            ui.add(box, flow, 6);
            return box;
        }

        if (f == MessengerPatchFeature.HIDE_KEYWORD_MESSAGES) {
            LinearLayout box = ui.column();
            Button btn = ui.button(MessengerI18n.t("Cài đặt từ khóa ẩn tin nhắn", "Configure Hidden Words"));
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            btn.setOnClickListener(v -> { hapticTick(v); showHiddenWordsDialog(activity, ui); });
            ui.add(box, btn, 2);
            return box;
        }

        if (f == MessengerPatchFeature.AUTO_REPLY) {
            LinearLayout box = ui.column();
            Button btn = ui.button(MessengerI18n.t("Cài đặt Tự động trả lời", "Configure Auto Reply"));
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            btn.setOnClickListener(v -> { hapticTick(v); showAutoReplyDialog(activity, ui); });
            ui.add(box, btn, 2);
            return box;
        }

        if (f == MessengerPatchFeature.CUSTOM_HOME_HEADER) {
            LinearLayout box = ui.column();
            Button btn = ui.button(MessengerI18n.t("Tùy chỉnh chữ Tiêu đề Trang chủ", "Configure Custom Home Header"));
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            btn.setOnClickListener(v -> { hapticTick(v); showHomeHeaderDialog(activity, ui); });
            ui.add(box, btn, 2);
            return box;
        }

        if (f == MessengerPatchFeature.HIDE_CHOSEN_CHATS
                || f == MessengerPatchFeature.SPECIAL_CONTACTS
                || f == MessengerPatchFeature.SCHEDULED_MESSAGES) {
            LinearLayout box = ui.column();
            Button btn = ui.button(MessengerI18n.t("Quản lý Đoạn chat ẩn, Liên hệ & Hẹn giờ", "Manage Hidden Chats, Contacts & Schedule"));
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            btn.setOnClickListener(v -> { hapticTick(v); showWave3VaultDialog(activity, ui); });
            ui.add(box, btn, 2);
            return box;
        }

        if (f == MessengerPatchFeature.SEARCH_SAVED_MESSAGES) {
            LinearLayout box = ui.column();
            Button btn = ui.button(MessengerI18n.t("Mở tìm kiếm tin nhắn đã lưu cục bộ", "Open Offline Saved Message Search"));
            btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
            btn.setOnClickListener(v -> {
                hapticTick(v);
                try {
                    activity.startActivity(new Intent(activity, MessengerLocalSearchActivity.class));
                } catch (Throwable ignored) {}
            });
            ui.add(box, btn, 2);
            return box;
        }

        return null;
    }

    // ── TAB 2: APP PAGE (Hush Exact Structure) ──────────────────────────────

    private static void populateAppPage(
            final Activity activity,
            final MessengerSettingsUi ui,
            final HubState state,
            final AnimTracker tracker,
            final LinearLayout content,
            final Runnable onFullRebuild
    ) {
        content.removeAllViews();

        // 1. Full-Width Prominent Restart Messenger Button (#0866FF)
        Button restartBtn = ui.primaryButton(MessengerI18n.t("Khởi động lại Messenger", "Restart Messenger"));
        restartBtn.setOnClickListener(v -> {
            hapticTick(v);
            restartMessenger(activity);
        });
        ui.add(content, restartBtn, 2);

        // 2. Direct Message Log Vault Card (when applied)
        if (MessengerSettings.isApplied(MessengerPatchFeature.MESSAGE_LOG)
                || MessengerSettings.isApplied(MessengerPatchFeature.KEEP_UNSENT_MESSAGES)) {
            LinearLayout logLink = buildLinkRowCard(
                    activity, ui,
                    MessengerVectorIcons.HISTORY,
                    MessengerI18n.t("Nhật ký tin nhắn & Tin thu hồi (", "Message & Unsent Log (")
                            + MessengerMessageLog.size() + ")",
                    MessengerI18n.t("Xem tin nhắn đến và nội dung đã bị thu hồi ngay trên máy.",
                            "Browse captured incoming and unsent messages locally."),
                    () -> showMessageLogDialog(activity, ui, onFullRebuild));
            ui.add(content, logLink, 12);
        }

        // 3. QUICK ACCESS Section
        LinearLayout accessCard = ui.panel();
        accessCard.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        ui.add(accessCard, ui.text(MessengerI18n.t(
                "Mở cài đặt từ thanh Menu của Messenger, nhấn giữ biểu tượng ứng dụng hoặc nút nổi X0R.",
                "Open settings from Messenger's Menu, the home icon shortcut, or the floating X0R pill."),
                13f, ui.muted, false), 0);

        ui.rule(accessCard, 12);
        ui.add(accessCard, buildSimpleSwitchRow(
                activity, ui,
                MessengerVectorIcons.SLIDERS,
                MessengerI18n.t("Hiện nút nổi X0R trên màn hình chính", "Show floating X0R quick pill"),
                MessengerI18n.t("Nút mở nhanh ở góc trên phải màn hình Đoạn chat.",
                        "Compact 1-tap button on the top-right of the Chats screen."),
                MessengerSettings.isQuickPillEnabled(),
                true,
                MessengerSettings::setQuickPillEnabled), 6);

        ui.rule(accessCard, 8);
        LinearLayout langBlock = ui.column();
        langBlock.setPadding(ui.dp(2), ui.dp(10), ui.dp(2), ui.dp(2));
        LinearLayout langTitleRow = ui.row();
        ImageView globeIv = new ImageView(activity);
        globeIv.setImageDrawable(MessengerVectorIcons.icon(activity, MessengerVectorIcons.GLOBE, ui.heading));
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(ui.dp(22), ui.dp(22));
        gLp.setMarginEnd(ui.dp(12));
        langTitleRow.addView(globeIv, gLp);
        langTitleRow.addView(ui.text(MessengerI18n.t("Ngôn ngữ hiển thị", "Display language"), 15f, ui.text, true));
        ui.add(langBlock, langTitleRow, 0);

        MessengerSettingsUi.WrapFlowLayout langFlow = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(8), ui.dp(8));
        String curLang = MessengerSettings.getLanguage();
        String[][] langs = {
                {"auto", MessengerI18n.t("Tự động", "Auto")},
                {"vi", "Tiếng Việt"},
                {"en", "English"}
        };
        for (final String[] item : langs) {
            Button b = ui.compactChoice(item[1], item[0].equals(curLang));
            b.setOnClickListener(v -> {
                hapticTick(v);
                if (!item[0].equals(MessengerSettings.getLanguage())) {
                    MessengerSettings.setLanguage(item[0]);
                    MessengerRuntime.refreshLocalizedUi(activity);
                    onFullRebuild.run();
                }
            });
            langFlow.addView(b);
        }
        LinearLayout.LayoutParams lfLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lfLp.topMargin = ui.dp(10);
        lfLp.setMarginStart(ui.dp(34));
        langBlock.addView(langFlow, lfLp);
        ui.add(accessCard, langBlock, 0);

        addCollapsibleAppSection(activity, ui, state, tracker, content, "quick_access",
                MessengerI18n.t("Truy cập nhanh", "Quick access"), accessCard);

        // 4. QUICK SETUPS Section (1-Tap Presets — Hush clean outlined style!)
        LinearLayout presetCard = ui.panel();
        presetCard.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));
        ui.add(presetCard, ui.text(MessengerI18n.t(
                "Áp dụng nhanh bộ cấu hình tối ưu chỉ với một chạm.",
                "Apply a curated profile across all installed controls in one tap."),
                13f, ui.muted, false), 0);

        String[][] presets = {
                {"ghost", MessengerI18n.t("Tàng hình tối đa", "Max Ghost"),
                        MessengerI18n.t("Ẩn đã xem, đang gõ, trực tuyến, xem Tin ẩn danh và giữ tin thu hồi.",
                                "Hides read receipts, typing, presence, views stories anonymously and keeps unsent messages.")},
                {"smooth", MessengerI18n.t("Siêu mượt 120Hz", "Ultra Smooth 120Hz"),
                        MessengerI18n.t("Mở khóa tần số quét tối đa, cắt đo đạc MQTT và giữ hiệu ứng mượt mà.",
                                "Unlocks maximum refresh rate, strips MQTT telemetry and keeps animations responsive.")},
                {"clean", MessengerI18n.t("Siêu gọn gàng", "Ultra Clean"),
                        MessengerI18n.t("Loại bỏ quảng cáo, Meta AI, gợi ý kết bạn, kênh và các thẻ thừa.",
                                "Removes ads, Meta AI, People You May Know, channels and inbox clutter.")}
        };
        for (final String[] p : presets) {
            ui.rule(presetCard, 12);
            Button pb = ui.button(p[1]);
            pb.setOnClickListener(v -> {
                hapticTick(v);
                MessengerSettings.applyQuickPreset(p[0]);
                Toast.makeText(activity, MessengerI18n.t(
                        "Đã kích hoạt " + p[1] + "!",
                        "Applied " + p[1] + "!"), Toast.LENGTH_SHORT).show();
                onFullRebuild.run();
            });
            ui.add(presetCard, pb, 10);
            ui.add(presetCard, ui.text(p[2], 12.5f, ui.muted, false), 6);
        }
        addCollapsibleAppSection(activity, ui, state, tracker, content, "quick_setups",
                MessengerI18n.t("Cấu hình nhanh", "Quick setups"), presetCard);

        // 5. APPEARANCE Section (Light Theme + Follow Phone Dark Mode!)
        LinearLayout themeCard = ui.panel();
        themeCard.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10));
        boolean followPhone = MessengerSettings.isUiFollowPhoneTheme();
        ui.add(themeCard, buildSimpleSwitchRow(
                activity, ui,
                MessengerVectorIcons.SUN_MOON,
                MessengerI18n.t("Giao diện sáng", "Light theme"),
                followPhone
                        ? MessengerI18n.t("Đang theo chế độ tối của điện thoại.", "Following your phone's dark mode.")
                        : MessengerI18n.t("Chuyển bảng điều khiển Messenger X0R sang nền sáng.", "Uses a light look for Messenger X0R settings."),
                MessengerSettings.isUiLightTheme(),
                !followPhone,
                checked -> {
                    MessengerSettings.setUiLightTheme(checked);
                    onFullRebuild.run();
                }), 0);
        ui.rule(themeCard, 8);
        ui.add(themeCard, buildSimpleSwitchRow(
                activity, ui,
                MessengerVectorIcons.DEVICE,
                MessengerI18n.t("Theo chế độ tối của điện thoại", "Follow phone dark mode"),
                MessengerI18n.t("Tự động đổi sáng hoặc tối theo cài đặt hệ thống Android.",
                        "Automatically switches between light and dark with Android."),
                followPhone,
                true,
                checked -> {
                    MessengerSettings.setUiFollowPhoneTheme(checked);
                    onFullRebuild.run();
                }), 4);
        addCollapsibleAppSection(activity, ui, state, tracker, content, "appearance",
                MessengerI18n.t("Giao diện cài đặt", "Appearance"), themeCard);

        // 6. BACKUP, VAULT & RESET Section
        LinearLayout choicesCard = ui.panel();
        choicesCard.setPadding(ui.dp(12), ui.dp(12), ui.dp(12), ui.dp(12));

        Button exportBtn = ui.button(MessengerI18n.t("Sao chép bản sao lưu JSON", "Copy settings JSON"));
        exportBtn.setOnClickListener(v -> {
            hapticTick(v);
            copyText(activity, MessengerI18n.t("Sao lưu Messenger X0R", "Messenger X0R Backup"), MessengerSettings.exportJson());
            Toast.makeText(activity, MessengerI18n.t("Đã sao chép bản sao lưu JSON!", "Copied settings JSON!"), Toast.LENGTH_SHORT).show();
        });
        ui.add(choicesCard, exportBtn, 0);
        ui.add(choicesCard, ui.text(MessengerI18n.t(
                "Sao lưu an toàn mọi công tắc và tùy chỉnh để mang sang thiết bị khác.",
                "Safely copies all allowlisted toggles and preferences to your clipboard."), 12.5f, ui.muted, false), 6);

        ui.rule(choicesCard, 12);
        Button importBtn = ui.button(MessengerI18n.t("Khôi phục cấu hình từ JSON", "Import settings JSON"));
        importBtn.setOnClickListener(v -> { hapticTick(v); showImportDialog(activity, ui, onFullRebuild); });
        ui.add(choicesCard, importBtn, 10);

        if (MessengerSettings.isApplied(MessengerPatchFeature.HIDE_CHOSEN_CHATS)
                || MessengerSettings.isApplied(MessengerPatchFeature.SPECIAL_CONTACTS)
                || MessengerSettings.isApplied(MessengerPatchFeature.SCHEDULED_MESSAGES)) {
            ui.rule(choicesCard, 12);
            Button vaultBtn = ui.button(MessengerI18n.t(
                    "Quản lý Đoạn chat ẩn, Liên hệ & Hẹn giờ", "Manage Hidden Chats, Contacts & Schedule"));
            vaultBtn.setOnClickListener(v -> { hapticTick(v); showWave3VaultDialog(activity, ui); });
            ui.add(choicesCard, vaultBtn, 10);
        }

        ui.rule(choicesCard, 12);
        Button diagBtn = ui.button(MessengerI18n.t("Xem nhật ký chẩn đoán", "View diagnostic logs"));
        diagBtn.setOnClickListener(v -> { hapticTick(v); showDiagnosticLogsDialog(activity, ui); });
        ui.add(choicesCard, diagBtn, 10);

        ui.rule(choicesCard, 12);
        Button resetBtn = ui.destructiveButton(MessengerI18n.t("Đặt lại toàn bộ mặc định", "Reset all to defaults"));
        resetBtn.setOnClickListener(v -> { hapticTick(v); showResetConfirmDialog(activity, ui, onFullRebuild); });
        ui.add(choicesCard, resetBtn, 10);

        addCollapsibleAppSection(activity, ui, state, tracker, content, "choices",
                MessengerI18n.t("Sao lưu & khôi phục", "Your choices"), choicesCard);

        // 7. ABOUT Section
        LinearLayout aboutCard = ui.panel();
        aboutCard.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        addInfoRow(ui, aboutCard, MessengerI18n.t("Phiên bản Messenger X0R", "Messenger X0R version"), BuildConfig.BUNDLE_VERSION);
        String hostVer = getHostVersionName(activity);
        if (hostVer != null && !hostVer.isEmpty()) {
            ui.rule(aboutCard, 10);
            addInfoRow(ui, aboutCard, MessengerI18n.t("Phiên bản Messenger", "Messenger version"), hostVer);
        }
        ui.rule(aboutCard, 10);
        int applied = MessengerSettings.getAppliedCount();
        int active = MessengerSettings.getActiveFeatureCount();
        addInfoRow(ui, aboutCard, MessengerI18n.t("Bản vá đã cài", "Installed controls"), String.valueOf(applied));
        ui.rule(aboutCard, 10);
        addInfoRow(ui, aboutCard, MessengerI18n.t("Đang hoạt động", "Active controls"), active + " / " + applied);

        addCollapsibleAppSection(activity, ui, state, tracker, content, "about",
                MessengerI18n.t("Thông tin", "About"), aboutCard);

        TextView foot = ui.text(MessengerI18n.t(
                "Messenger X0R — hoạt động 100% không cần root. Mọi cài đặt lưu cục bộ trên máy.",
                "Messenger X0R — 100% non-root compatible. All preferences stay local on your device."),
                12f, ui.muted, false);
        ui.add(content, foot, 18);
    }

    private static void addCollapsibleAppSection(
            final Activity activity,
            final MessengerSettingsUi ui,
            final HubState state,
            final AnimTracker tracker,
            final LinearLayout parent,
            final String id,
            final String title,
            final View bodyCard
    ) {
        final boolean isOpen = state.openAppSections.contains(id);
        LinearLayout group = ui.column();

        LinearLayout hdr = ui.row();
        hdr.setMinimumHeight(ui.dp(48));
        hdr.setBackground(ui.interactive(0, 0, 8, ui.heading, 0));
        hdr.setPadding(ui.dp(4), ui.dp(20), ui.dp(4), ui.dp(8));
        hdr.setClickable(true);
        hdr.setFocusable(true);
        hdr.addView(ui.heading(title), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final ImageView chev = new ImageView(activity);
        chev.setImageDrawable(MessengerVectorIcons.chevron(ui.muted, ui.dp(2), 1));
        chev.setRotation(isOpen ? 180f : 0f);
        chev.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        hdr.addView(chev, new LinearLayout.LayoutParams(ui.dp(20), ui.dp(20)));
        ui.add(group, hdr, 0);

        bodyCard.setVisibility(isOpen ? View.VISIBLE : View.GONE);
        ui.add(group, bodyCard, 0);

        final boolean[] open = new boolean[]{isOpen};
        hdr.setOnClickListener(v -> {
            hapticTick(v);
            open[0] = !open[0];
            if (open[0]) state.openAppSections.add(id);
            else state.openAppSections.remove(id);
            animateSectionToggle(tracker, bodyCard, chev, open[0], ui.dp(6));
        });
        ui.add(parent, group, 0);
    }

    private static LinearLayout buildLinkRowCard(
            Context ctx,
            MessengerSettingsUi ui,
            int iconKind,
            String title,
            String subtitle,
            final Runnable onClick
    ) {
        LinearLayout col = ui.column();
        col.setClickable(true);
        col.setFocusable(true);
        col.setBackground(ui.rowWithIcon(ui.interactive(ui.card, ui.line, MessengerSettingsUi.CARD_RADIUS, ui.heading, 1),
                iconKind, 14, true, 14));
        col.setPadding(ui.dp(48), ui.dp(12), ui.dp(38), ui.dp(12));
        ui.add(col, ui.text(title, 15f, ui.text, true), 0);
        if (subtitle != null && !subtitle.isEmpty()) {
            ui.add(col, ui.text(subtitle, 12.5f, ui.muted, false), 3);
        }
        col.setOnClickListener(v -> {
            hapticTick(v);
            onClick.run();
        });
        return col;
    }

    private static LinearLayout buildSimpleSwitchRow(
            Context ctx,
            MessengerSettingsUi ui,
            int iconKind,
            String title,
            String description,
            boolean checked,
            boolean enabled,
            final OnToggle onToggle
    ) {
        LinearLayout row = ui.row();
        row.setMinimumHeight(ui.dp(50));
        row.setEnabled(enabled);

        LinearLayout labels = ui.column();
        TextView tTv = ui.text(title, 15f, ui.text, true);
        if (!enabled) tTv.setAlpha(0.42f);
        ui.add(labels, tTv, 0);
        if (description != null && !description.isEmpty()) {
            TextView dTv = ui.text(description, 12.5f, ui.muted, false);
            if (!enabled) dTv.setAlpha(0.75f);
            ui.add(labels, dTv, 3);
        }

        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lLp.setMarginStart(ui.dp(36));
        lLp.setMarginEnd(ui.dp(8));
        row.addView(labels, lLp);

        final Switch sw = ui.toggle(title, description, checked);
        sw.setEnabled(enabled);
        sw.setOnCheckedChangeListener((b, isChecked) -> {
            hapticTick(b);
            onToggle.onToggle(isChecked);
        });
        row.addView(sw, new LinearLayout.LayoutParams(ui.dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setBackground(ui.rowWithIcon(ui.interactive(0, 0, 8, ui.heading, 0), iconKind, 2, false, 0));
        row.setPadding(ui.dp(2), ui.dp(6), ui.dp(2), ui.dp(6));
        row.setOnClickListener(v -> {
            if (sw.isEnabled()) sw.toggle();
        });
        return row;
    }

    private static LinearLayout buildCompactSubSwitch(
            Context ctx,
            MessengerSettingsUi ui,
            String title,
            String desc,
            boolean checked,
            final OnToggle onToggle
    ) {
        LinearLayout row = ui.row();
        row.setPadding(ui.dp(10), ui.dp(6), ui.dp(6), ui.dp(6));
        row.setBackground(ui.shape(ui.surface, ui.line, 8));

        LinearLayout labels = ui.column();
        ui.add(labels, ui.text(title, 13.5f, ui.text, true), 0);
        if (desc != null && !desc.isEmpty()) {
            ui.add(labels, ui.text(desc, 12f, ui.muted, false), 2);
        }
        row.addView(labels, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Switch sw = ui.toggle(title, desc, checked);
        sw.setOnCheckedChangeListener((b, isChecked) -> {
            hapticTick(b);
            onToggle.onToggle(isChecked);
        });
        row.addView(sw, new LinearLayout.LayoutParams(ui.dp(48), ViewGroup.LayoutParams.WRAP_CONTENT));
        row.setOnClickListener(v -> sw.toggle());
        return row;
    }

    private static void addInfoRow(MessengerSettingsUi ui, LinearLayout parent, String label, String value) {
        LinearLayout row = ui.row();
        row.setPadding(0, ui.dp(4), 0, ui.dp(4));
        row.addView(ui.text(label, 14f, ui.muted, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView valTv = ui.text(value, 14f, ui.text, true);
        valTv.setGravity(Gravity.END);
        row.addView(valTv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ui.add(parent, row, 0);
    }

    // ── Hush-Styled Child Modals (100% Pure VI & EN, Adaptive Dark/Light) ───

    private static void showResetConfirmDialog(final Activity activity, final MessengerSettingsUi ui, final Runnable onReload) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        TextView msg = ui.text(MessengerI18n.t(
                "Toàn bộ tùy chỉnh Messenger X0R sẽ trở về mặc định ban đầu. Bạn có chắc muốn tiếp tục?",
                "All Messenger X0R preferences will be restored to defaults. Continue?"), 14f, ui.muted, false);

        final Dialog[] dlgRef = new Dialog[1];
        LinearLayout actions = ui.row();
        actions.setGravity(Gravity.END);
        Button cancel = ui.button(MessengerI18n.t("Hủy", "Cancel"));
        cancel.setOnClickListener(v -> { hapticTick(v); if (dlgRef[0] != null) dlgRef[0].dismiss(); });
        Button reset = ui.destructiveButton(MessengerI18n.t("Đặt lại", "Reset"));
        reset.setOnClickListener(v -> {
            hapticTick(v);
            MessengerSettings.resetAllToDefaults();
            MessengerRuntime.refreshLocalizedUi(activity);
            Toast.makeText(activity, MessengerI18n.t("Đã đặt lại toàn bộ mặc định!", "Reset to defaults!"), Toast.LENGTH_SHORT).show();
            if (dlgRef[0] != null) dlgRef[0].dismiss();
            onReload.run();
        });
        actions.addView(cancel);
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.setMarginStart(ui.dp(10));
        actions.addView(reset, rLp);

        dlgRef[0] = ui.createStyledDialog(activity,
                MessengerI18n.t("Xác nhận đặt lại mặc định", "Confirm Reset"), msg, actions);
        showTrackedChildDialog(dlgRef[0]);
    }

    private static void showMessageLogDialog(final Activity activity, final MessengerSettingsUi ui, final Runnable onReload) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout body = ui.column();

        final EditText filterEt = ui.field(
                MessengerI18n.t("Lọc tin nhắn hoặc gõ 'thu hoi'...", "Filter messages or 'unsent'..."), 120, true);
        ui.add(body, filterEt, 0);

        ScrollView sv = new ScrollView(activity);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ui.modalScrollMaxHeight(activity));
        svLp.topMargin = ui.dp(10);
        sv.setLayoutParams(svLp);
        sv.setBackground(ui.cardShape());
        sv.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10));

        final TextView logTv = ui.text("", 12.5f, ui.text, false);
        logTv.setTextIsSelectable(true);
        sv.addView(logTv);
        body.addView(sv);

        final Runnable refresh = () -> {
            List<MessengerMessageLog.Entry> entries = MessengerMessageLog.snapshotNewestFirst(filterEt.getText().toString());
            if (entries.isEmpty()) {
                logTv.setText(MessengerI18n.t("Chưa có tin nhắn nào được ghi nhận.", "No logged messages yet."));
                return;
            }
            StringBuilder sb = new StringBuilder();
            int limit = Math.min(entries.size(), 150);
            for (int i = 0; i < limit; i++) {
                sb.append(MessengerMessageLog.formatEntry(entries.get(i))).append("\n──────────────\n");
            }
            logTv.setText(sb.toString());
        };
        filterEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { refresh.run(); }
        });
        refresh.run();

        final Dialog[] dlgRef = new Dialog[1];
        MessengerSettingsUi.WrapFlowLayout actions = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(8), ui.dp(8), true);
        Button clearBtn = ui.destructiveButton(MessengerI18n.t("Xóa sạch", "Clear"));
        clearBtn.setOnClickListener(v -> {
            hapticTick(v);
            MessengerMessageLog.clear();
            Toast.makeText(activity, MessengerI18n.t("Đã xóa nhật ký tin nhắn!", "Cleared!"), Toast.LENGTH_SHORT).show();
            refresh.run();
            if (onReload != null) onReload.run();
        });
        Button copyBtn = ui.button(MessengerI18n.t("Sao chép", "Copy"));
        copyBtn.setOnClickListener(v -> {
            hapticTick(v);
            copyText(activity, MessengerI18n.t("Nhật ký Messenger X0R", "Messenger X0R Log"), logTv.getText().toString());
            Toast.makeText(activity, MessengerI18n.t("Đã sao chép nhật ký!", "Copied!"), Toast.LENGTH_SHORT).show();
        });
        Button closeBtn = ui.primaryButton(MessengerI18n.t("Đóng", "Close"));
        closeBtn.setOnClickListener(v -> { hapticTick(v); if (dlgRef[0] != null) dlgRef[0].dismiss(); });

        actions.addView(clearBtn);
        actions.addView(copyBtn);
        actions.addView(closeBtn);

        dlgRef[0] = ui.createStyledDialog(activity,
                MessengerI18n.t("Nhật ký tin nhắn & Tin thu hồi", "Message & Unsent Log"), body, actions);
        showTrackedChildDialog(dlgRef[0]);
    }

    private static void showImportDialog(final Activity activity, final MessengerSettingsUi ui, final Runnable onReload) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout body = ui.column();
        final EditText input = ui.field(
                MessengerI18n.t("Dán chuỗi JSON sao lưu vào đây...", "{\"schema\":\"zaxor-messenger-settings\",...}"),
                65_536, false);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        input.setMinLines(4);
        input.setMaxLines(10);
        input.setVerticalScrollBarEnabled(true);
        ui.add(body, input, 0);

        try {
            ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData primary = (cm != null && cm.hasPrimaryClip()) ? cm.getPrimaryClip() : null;
            if (primary != null && primary.getItemCount() > 0) {
                CharSequence clip = primary.getItemAt(0).coerceToText(activity);
                if (clip != null && clip.toString().contains("zaxor-messenger-settings")) {
                    input.setText(clip.toString());
                }
            }
        } catch (Throwable ignored) {}

        final Dialog[] dlgRef = new Dialog[1];
        LinearLayout actions = ui.row();
        actions.setGravity(Gravity.END);
        Button cancel = ui.button(MessengerI18n.t("Hủy", "Cancel"));
        cancel.setOnClickListener(v -> { hapticTick(v); if (dlgRef[0] != null) dlgRef[0].dismiss(); });
        Button apply = ui.primaryButton(MessengerI18n.t("Áp dụng", "Apply"));
        apply.setOnClickListener(v -> {
            hapticTick(v);
            int n = MessengerSettings.importJson(input.getText().toString());
            if (n >= 0) {
                MessengerRuntime.refreshLocalizedUi(activity);
                Toast.makeText(activity, MessengerI18n.t(
                        "Đã khôi phục " + n + " mục cấu hình!", "Imported " + n + " settings!"), Toast.LENGTH_SHORT).show();
                if (dlgRef[0] != null) dlgRef[0].dismiss();
                onReload.run();
            } else {
                Toast.makeText(activity, MessengerI18n.t(
                        "Dữ liệu JSON không hợp lệ hoặc sai định dạng!", "Invalid JSON schema!"), Toast.LENGTH_SHORT).show();
            }
        });
        actions.addView(cancel);
        LinearLayout.LayoutParams aLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        aLp.setMarginStart(ui.dp(10));
        actions.addView(apply, aLp);

        dlgRef[0] = ui.createStyledDialog(activity,
                MessengerI18n.t("Khôi phục cấu hình JSON", "Import Settings JSON"), body, actions);
        showTrackedChildDialog(dlgRef[0]);
    }

    private static void showDiagnosticLogsDialog(final Activity activity, final MessengerSettingsUi ui) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        String logs = MessengerLogger.dump();
        if (logs.isEmpty()) {
            logs = MessengerI18n.t("(Trống — chưa có nhật ký chẩn đoán)", "(Empty — no diagnostic logs yet)");
        }
        final String finalLogs = logs;

        ScrollView sv = new ScrollView(activity);
        sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.modalScrollMaxHeight(activity)));
        sv.setBackground(ui.cardShape());
        sv.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(10));
        TextView tv = ui.text(finalLogs, 11.5f, ui.text, false);
        tv.setTypeface(android.graphics.Typeface.MONOSPACE);
        tv.setTextIsSelectable(true);
        sv.addView(tv);

        final Dialog[] dlgRef = new Dialog[1];
        MessengerSettingsUi.WrapFlowLayout actions = new MessengerSettingsUi.WrapFlowLayout(activity, ui.dp(8), ui.dp(8), true);
        Button clearBtn = ui.destructiveButton(MessengerI18n.t("Xóa sạch", "Clear"));
        clearBtn.setOnClickListener(v -> {
            hapticTick(v);
            MessengerLogger.clear();
            tv.setText(MessengerI18n.t("(Trống — chưa có nhật ký chẩn đoán)", "(Empty — no diagnostic logs yet)"));
            Toast.makeText(activity, MessengerI18n.t("Đã xóa nhật ký chẩn đoán!", "Diagnostic logs cleared!"), Toast.LENGTH_SHORT).show();
        });
        Button copyBtn = ui.button(MessengerI18n.t("Sao chép", "Copy"));
        copyBtn.setOnClickListener(v -> {
            hapticTick(v);
            copyText(activity, MessengerI18n.t("Nhật ký chẩn đoán Messenger X0R", "Messenger X0R Diagnostics"), finalLogs);
            Toast.makeText(activity, MessengerI18n.t("Đã sao chép nhật ký chẩn đoán!", "Copied diagnostic logs!"), Toast.LENGTH_SHORT).show();
        });
        Button closeBtn = ui.primaryButton(MessengerI18n.t("Đóng", "Close"));
        closeBtn.setOnClickListener(v -> { hapticTick(v); if (dlgRef[0] != null) dlgRef[0].dismiss(); });

        actions.addView(clearBtn);
        actions.addView(copyBtn);
        actions.addView(closeBtn);

        dlgRef[0] = ui.createStyledDialog(activity,
                MessengerI18n.t("Nhật ký chẩn đoán Messenger X0R", "Messenger X0R Diagnostics"), sv, actions);
        showTrackedChildDialog(dlgRef[0]);
    }

    private static void showHiddenWordsDialog(final Activity activity, final MessengerSettingsUi ui) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout body = ui.column();
        ui.add(body, ui.text(MessengerI18n.t(
                "Nhập các từ khóa cách nhau bằng dấu phẩy (ví dụ: quảng cáo, vay vốn). Tin nhắn chứa từ khóa này sẽ bị che thành [đã ẩn] và tắt thông báo.",
                "Enter comma-separated keywords. Matching messages are masked as [hidden] locally and their notifications are muted."),
                13f, ui.muted, false), 0);

        final EditText input = ui.field(MessengerI18n.t("từ khóa 1, từ khóa 2...", "word1, word2..."), 4096, false);
        input.setText(MessengerSettings.getHiddenWordsCsv());
        input.setMinLines(2);
        ui.add(body, input, 10);

        final Dialog[] dlgRef = new Dialog[1];
        LinearLayout actions = ui.row();
        actions.setGravity(Gravity.END);
        Button cancel = ui.button(MessengerI18n.t("Hủy", "Cancel"));
        cancel.setOnClickListener(v -> { hapticTick(v); if (dlgRef[0] != null) dlgRef[0].dismiss(); });
        Button save = ui.primaryButton(MessengerI18n.t("Lưu lại", "Save"));
        save.setOnClickListener(v -> {
            hapticTick(v);
            MessengerSettings.setHiddenWordsCsv(input.getText().toString());
            Toast.makeText(activity, MessengerI18n.t("Đã lưu danh sách từ khóa ẩn!", "Saved hidden keywords!"), Toast.LENGTH_SHORT).show();
            if (dlgRef[0] != null) dlgRef[0].dismiss();
        });
        actions.addView(cancel);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.setMarginStart(ui.dp(10));
        actions.addView(save, sLp);

        dlgRef[0] = ui.createStyledDialog(activity,
                MessengerI18n.t("Từ khóa ẩn tin nhắn", "Hidden Message Keywords"), body, actions);
        showTrackedChildDialog(dlgRef[0]);
    }

    private static void showAutoReplyDialog(final Activity activity, final MessengerSettingsUi ui) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        ScrollView sv = new ScrollView(activity);
        LinearLayout body = ui.column();
        sv.addView(body);

        ui.add(body, ui.text(MessengerI18n.t(
                "Từ khóa kích hoạt (để trống = trả lời mọi tin nhắn):",
                "Trigger keywords (leave blank to match all messages):"), 13f, ui.muted, false), 0);
        final EditText kwInput = ui.field(MessengerI18n.t("đang đâu, ngủ chưa, alo...", "busy, hello, urgent..."), 1024, true);
        kwInput.setText(MessengerSettings.getAutoReplyKeywordsCsv());
        ui.add(body, kwInput, 6);

        ui.add(body, ui.text(MessengerI18n.t("Nội dung tự động trả lời:", "Auto-reply message text:"), 13f, ui.muted, false), 12);
        final EditText msgInput = ui.field(MessengerI18n.t("Mình đang bận chút, lát nhắn lại nhé!", "Busy right now, will reply soon!"), 1024, false);
        msgInput.setText(MessengerSettings.getAutoReplyText());
        msgInput.setMinLines(2);
        ui.add(body, msgInput, 6);

        ui.add(body, ui.text(MessengerI18n.t(
                "Thời gian giãn cách mỗi đoạn chat (giây, mặc định 300):",
                "Per-chat cooldown (seconds, default 300):"), 13f, ui.muted, false), 12);
        final EditText cdInput = ui.field("300", 8, true);
        cdInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        cdInput.setText(String.valueOf(MessengerSettings.getAutoReplyCooldownSec()));
        ui.add(body, cdInput, 6);

        final Dialog[] dlgRef = new Dialog[1];
        LinearLayout actions = ui.row();
        actions.setGravity(Gravity.END);
        Button cancel = ui.button(MessengerI18n.t("Hủy", "Cancel"));
        cancel.setOnClickListener(v -> { hapticTick(v); if (dlgRef[0] != null) dlgRef[0].dismiss(); });
        Button save = ui.primaryButton(MessengerI18n.t("Lưu lại", "Save"));
        save.setOnClickListener(v -> {
            hapticTick(v);
            MessengerSettings.setAutoReplyKeywordsCsv(kwInput.getText().toString());
            MessengerSettings.setAutoReplyText(msgInput.getText().toString());
            try {
                MessengerSettings.setAutoReplyCooldownSec(Integer.parseInt(cdInput.getText().toString().trim()));
            } catch (Throwable ignored) {}
            Toast.makeText(activity, MessengerI18n.t("Đã lưu quy tắc Tự động trả lời!", "Saved Auto Reply rules!"), Toast.LENGTH_SHORT).show();
            if (dlgRef[0] != null) dlgRef[0].dismiss();
        });
        actions.addView(cancel);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.setMarginStart(ui.dp(10));
        actions.addView(save, sLp);

        dlgRef[0] = ui.createStyledDialog(activity,
                MessengerI18n.t("Cài đặt Tự động trả lời", "Auto Reply Rules"), sv, actions);
        showTrackedChildDialog(dlgRef[0]);
    }

    private static void showHomeHeaderDialog(final Activity activity, final MessengerSettingsUi ui) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout body = ui.column();
        ui.add(body, ui.text(MessengerI18n.t(
                "Nhập chữ hiển thị thay cho biểu trưng Messenger (để trống = giữ nguyên gốc):",
                "Enter custom header text replacing the Messenger wordmark (blank = keep stock):"), 13f, ui.muted, false), 0);

        final EditText txtInput = ui.field(MessengerI18n.t("Ví dụ: Messenger X0R", "e.g., Messenger X0R"), 64, true);
        txtInput.setText(MessengerSettings.getHomeHeaderText());
        ui.add(body, txtInput, 8);

        final boolean[] centered = new boolean[]{MessengerSettings.isHomeHeaderCentered()};
        ui.add(body, buildCompactSubSwitch(activity, ui,
                MessengerI18n.t("Căn giữa tiêu đề", "Center header text"),
                MessengerI18n.t("Đưa dòng tiêu đề ra chính giữa thanh trên cùng.", "Centers the title horizontally."),
                centered[0],
                v -> centered[0] = v), 10);

        final Dialog[] dlgRef = new Dialog[1];
        LinearLayout actions = ui.row();
        actions.setGravity(Gravity.END);
        Button cancel = ui.button(MessengerI18n.t("Hủy", "Cancel"));
        cancel.setOnClickListener(v -> { hapticTick(v); if (dlgRef[0] != null) dlgRef[0].dismiss(); });
        Button save = ui.primaryButton(MessengerI18n.t("Lưu lại", "Save"));
        save.setOnClickListener(v -> {
            hapticTick(v);
            MessengerSettings.setHomeHeaderText(txtInput.getText().toString());
            MessengerSettings.setHomeHeaderCentered(centered[0]);
            Toast.makeText(activity, MessengerI18n.t("Đã lưu tiêu đề Trang chủ!", "Saved custom home header!"), Toast.LENGTH_SHORT).show();
            if (dlgRef[0] != null) dlgRef[0].dismiss();
        });
        actions.addView(cancel);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.setMarginStart(ui.dp(10));
        actions.addView(save, sLp);

        dlgRef[0] = ui.createStyledDialog(activity,
                MessengerI18n.t("Tiêu đề Trang chủ tùy chỉnh", "Custom Home Header"), body, actions);
        showTrackedChildDialog(dlgRef[0]);
    }

    private static void showWave3VaultDialog(final Activity activity, final MessengerSettingsUi ui) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        ScrollView sv = new ScrollView(activity);
        sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ui.modalScrollMaxHeight(activity)));
        final LinearLayout content = ui.column();
        sv.addView(content);

        final Runnable[] refreshVault = new Runnable[1];
        refreshVault[0] = () -> {
            content.removeAllViews();
            SimpleDateFormat fmt = new SimpleDateFormat("HH:mm dd/MM", Locale.US);

            // 1. Hidden chats
            Map<String, String> hidden = MessengerInboxAndChatHelpers.snapshotHiddenChats();
            ui.add(content, ui.heading(MessengerI18n.t("Đoạn chat đang ẩn (", "Hidden chats (") + hidden.size() + ")"), 2);
            if (hidden.isEmpty()) {
                ui.add(content, ui.text(MessengerI18n.t("Chưa có đoạn chat nào đang bị ẩn.", "No hidden chats."), 13f, ui.muted, false), 6);
            } else {
                for (final Map.Entry<String, String> e : hidden.entrySet()) {
                    ui.add(content, makeVaultItemRow(ui, e.getValue(),
                            MessengerI18n.t("Hiện lại", "Unhide"), () -> {
                                MessengerInboxAndChatHelpers.unhideChat(e.getKey());
                                refreshVault[0].run();
                            }), 6);
                }
            }

            ui.rule(content, 12);

            // 2. Special contacts
            Map<String, String> special = MessengerPrivacyAndContactsHelpers.snapshotSpecialContacts();
            ui.add(content, ui.heading(MessengerI18n.t("Liên hệ đặc biệt (", "Special Contacts (") + special.size() + ")"), 10);
            if (special.isEmpty()) {
                ui.add(content, ui.text(MessengerI18n.t("Chưa theo dõi liên hệ đặc biệt nào.", "No tracked contacts."), 13f, ui.muted, false), 6);
            } else {
                for (final Map.Entry<String, String> e : special.entrySet()) {
                    ui.add(content, makeVaultItemRow(ui, e.getValue(),
                            MessengerI18n.t("Bỏ theo dõi", "Untrack"), () -> {
                                MessengerPrivacyAndContactsHelpers.toggleSpecialContact(e.getKey(), e.getValue());
                                refreshVault[0].run();
                            }), 6);
                }
            }
            List<String> events = MessengerPrivacyAndContactsHelpers.snapshotSpecialEvents();
            if (!events.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                int cap = Math.min(events.size(), 25);
                for (int i = 0; i < cap; i++) {
                    if (i > 0) sb.append('\n');
                    sb.append(events.get(i));
                }
                TextView evTv = ui.text(sb.toString(), 12.5f, ui.muted, false);
                evTv.setTextIsSelectable(true);
                ui.add(content, evTv, 6);
                Button clrEv = ui.button(MessengerI18n.t("Xóa nhật ký hoạt động liên hệ", "Clear Contact Activity Log"));
                clrEv.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerPrivacyAndContactsHelpers.clearSpecialEvents();
                    refreshVault[0].run();
                });
                ui.add(content, clrEv, 8);
            }

            ui.rule(content, 12);

            // 3. Scheduled messages
            List<JSONObject> sched = MessengerInboxAndChatHelpers.listScheduledMessages();
            ui.add(content, ui.heading(MessengerI18n.t("Tin nhắn hẹn giờ (", "Scheduled Messages (") + sched.size() + ")"), 10);
            if (sched.isEmpty()) {
                ui.add(content, ui.text(MessengerI18n.t("Không có tin nhắn hẹn giờ nào đang chờ.", "No pending scheduled messages."), 13f, ui.muted, false), 6);
            } else {
                for (final JSONObject o : sched) {
                    final String sid = o.optString("id", "");
                    String line = "[" + fmt.format(new Date(o.optLong("sendAt"))) + "] "
                            + o.optString("chatName") + ": " + o.optString("text");
                    ui.add(content, makeVaultItemRow(ui, line,
                            MessengerI18n.t("Hủy", "Cancel"), () -> {
                                MessengerInboxAndChatHelpers.cancelScheduledMessage(activity, sid);
                                refreshVault[0].run();
                            }), 6);
                }
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.SEARCH_SAVED_MESSAGES)) {
                ui.rule(content, 12);
                Button localSearchBtn = ui.button(MessengerI18n.t(
                        "Mở tìm kiếm tin nhắn đã lưu cục bộ", "Open Offline Saved Message Search"));
                localSearchBtn.setOnClickListener(v -> {
                    hapticTick(v);
                    try {
                        activity.startActivity(new Intent(activity, MessengerLocalSearchActivity.class));
                    } catch (Throwable ignored) {}
                });
                ui.add(content, localSearchBtn, 10);
            }
        };
        refreshVault[0].run();

        final Dialog[] dlgRef = new Dialog[1];
        LinearLayout actions = ui.row();
        actions.setGravity(Gravity.END);
        Button closeBtn = ui.primaryButton(MessengerI18n.t("Đóng", "Close"));
        closeBtn.setOnClickListener(v -> { hapticTick(v); if (dlgRef[0] != null) dlgRef[0].dismiss(); });
        actions.addView(closeBtn);

        dlgRef[0] = ui.createStyledDialog(activity,
                MessengerI18n.t("Kho quản lý Đoạn chat & Liên hệ", "Chats, Contacts & Schedule Vault"), sv, actions);
        showTrackedChildDialog(dlgRef[0]);
    }

    private static LinearLayout makeVaultItemRow(MessengerSettingsUi ui, String label, String actionText, final Runnable onAction) {
        LinearLayout row = ui.row();
        row.setPadding(ui.dp(10), ui.dp(8), ui.dp(10), ui.dp(8));
        row.setBackground(ui.cardShape());
        row.addView(ui.text(label, 13.5f, ui.text, false),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Button btn = ui.compactChoice(actionText, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginStart(ui.dp(8));
        btn.setOnClickListener(v -> {
            hapticTick(v);
            onAction.run();
        });
        row.addView(btn, lp);
        return row;
    }

    // ── Utilities, Restart & Micro-Animations ───────────────────────────────

    private static boolean hasAppliedInSection(MessengerPatchFeature.Section section) {
        for (MessengerPatchFeature f : MessengerPatchFeature.values()) {
            if (f.section == section && MessengerSettings.isApplied(f)) return true;
        }
        return false;
    }

    private static boolean isAllVisibleSectionsOpen(HubState state) {
        boolean any = false;
        for (MessengerPatchFeature.Section s : MessengerPatchFeature.Section.values()) {
            if (!hasAppliedInSection(s)) continue;
            any = true;
            if (!state.openControlSections.contains(s.name())) return false;
        }
        return any;
    }

    private static void animateSectionToggle(AnimTracker tracker, final View body, View chevron, final boolean expand, int slidePx) {
        ObjectAnimator rot = ObjectAnimator.ofFloat(chevron, View.ROTATION, chevron.getRotation(), expand ? 180f : 0f);
        rot.setDuration(180L);
        rot.setInterpolator(EASE_OUT_CUBIC);
        tracker.start(rot);

        if (expand) {
            body.setVisibility(View.VISIBLE);
            body.setAlpha(0f);
            body.setTranslationY(-slidePx);
            AnimatorSet in = new AnimatorSet();
            in.playTogether(
                    ObjectAnimator.ofFloat(body, View.ALPHA, 0f, 1f),
                    ObjectAnimator.ofFloat(body, View.TRANSLATION_Y, -slidePx, 0f));
            in.setDuration(180L);
            in.setInterpolator(EASE_OUT_CUBIC);
            tracker.start(in);
        } else {
            ObjectAnimator out = ObjectAnimator.ofFloat(body, View.ALPHA, body.getAlpha(), 0f);
            out.setDuration(120L);
            out.setInterpolator(EASE_OUT_CUBIC);
            out.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    body.setVisibility(View.GONE);
                    body.setAlpha(1f);
                    body.setTranslationY(0f);
                }
            });
            tracker.start(out);
        }
    }

    private static void animatePageReveal(AnimTracker tracker, View page) {
        page.setAlpha(0f);
        ObjectAnimator fade = ObjectAnimator.ofFloat(page, View.ALPHA, 0f, 1f);
        fade.setDuration(160L);
        fade.setInterpolator(EASE_OUT_CUBIC);
        tracker.start(fade);
    }

    private static void openMessengerHome(Activity activity) {
        try {
            Intent launch = findMessengerLauncherIntent(activity);
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                activity.startActivity(launch);
            }
            if (!activity.isFinishing() && !activity.isDestroyed()) {
                activity.finish();
            }
        } catch (Throwable t) {
            MessengerLogger.w("openMessengerHome error: " + t.getMessage());
            if (!activity.isFinishing() && !activity.isDestroyed()) activity.finish();
        }
    }

    private static void restartMessenger(final Activity activity) {
        try {
            final Intent restartIntent = findMessengerLauncherIntent(activity);
            if (restartIntent == null) {
                Toast.makeText(activity, MessengerI18n.t(
                        "Không thể tự khởi động lại — vui lòng đóng và mở lại Messenger.",
                        "Unable to restart automatically — please reopen Messenger."), Toast.LENGTH_SHORT).show();
                return;
            }
            MessengerSettings.commitForRestart();
            Intent taskIntent = Intent.makeRestartActivityTask(restartIntent.getComponent())
                    .setPackage(activity.getPackageName());
            activity.startActivity(taskIntent);
            if (activity instanceof MessengerSettingsActivity) {
                try {
                    ActivityManager am = activity.getSystemService(ActivityManager.class);
                    if (am != null) {
                        for (ActivityManager.AppTask task : am.getAppTasks()) {
                            ActivityManager.RecentTaskInfo info = task.getTaskInfo();
                            @SuppressWarnings("deprecation")
                            int id = Build.VERSION.SDK_INT >= 29 ? info.taskId : info.persistentId;
                            if (id == activity.getTaskId()) {
                                task.finishAndRemoveTask();
                                break;
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }
            activity.finish();
            System.exit(0);
        } catch (Throwable t) {
            MessengerLogger.e("restartMessenger failed", t);
            Toast.makeText(activity, MessengerI18n.t(
                    "Không thể khởi động lại tự động.", "Could not restart automatically."), Toast.LENGTH_SHORT).show();
        }
    }

    private static Intent findMessengerLauncherIntent(Context ctx) {
        try {
            String pkg = ctx.getPackageName();
            PackageManager pm = ctx.getPackageManager();
            Intent q = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(pkg);
            List<ResolveInfo> list = pm.queryIntentActivities(q, 0);
            if (list != null) {
                for (ResolveInfo ri : list) {
                    ActivityInfo ai = ri.activityInfo;
                    if (ai == null || !pkg.equals(ai.packageName) || ai.name == null) continue;
                    if (ai.name.startsWith("app.zaxor.extension.")) continue;
                    return new Intent(Intent.ACTION_MAIN)
                            .addCategory(Intent.CATEGORY_LAUNCHER)
                            .setComponent(new ComponentName(pkg, ai.name))
                            .setPackage(pkg);
                }
            }
            return pm.getLaunchIntentForPackage(pkg);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String getHostVersionName(Context ctx) {
        try {
            PackageInfo pi = ctx.getPackageManager().getPackageInfo(ctx.getPackageName(), 0);
            return pi != null ? pi.versionName : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void hideKeyboard(Context ctx, View tokenView) {
        try {
            InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && tokenView != null) {
                imm.hideSoftInputFromWindow(tokenView.getWindowToken(), 0);
            }
        } catch (Throwable ignored) {}
    }

    private static void hapticTick(View v) {
        if (v != null) {
            try { v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK); } catch (Throwable ignored) {}
        }
    }

    private static void copyText(Context ctx, String label, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(label, text));
            }
        } catch (Throwable ignored) {}
    }

    private interface OnToggle {
        void onToggle(boolean checked);
    }
}
