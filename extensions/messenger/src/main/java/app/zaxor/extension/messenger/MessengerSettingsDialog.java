package app.zaxor.extension.messenger;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.animation.PathInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Ultra-Premium Animated Bilingual (100% Vietnamese / 100% English) Control Hub for Messenger X0R.
 *
 * <p>Obsidian Aurora Glass aesthetic with hardware-accelerated spring entrance/exit transitions,
 * live active-count pill animation, interactive category filter chips, collapsible animated
 * accordion sections, 1-tap quick presets, tactile glowing switches with haptic feedback,
 * and strict zero-leak animator & dialog lifecycle tracking (0% idle CPU, 0 WindowLeaked).
 */
@SuppressWarnings("unused")
public final class MessengerSettingsDialog {
    // ── Obsidian Aurora Glass Palette ───────────────────────────────────────
    private static final int BG_VOID_TOP = 0xFF060914;
    private static final int BG_VOID_MID = 0xFF0B1224;
    private static final int BG_VOID_BOT = 0xFF080D1B;
    private static final int BG_CARD = 0xFF121A2E;
    private static final int BG_CARD_ELEVATED = 0xFF162038;
    private static final int BG_CHIP = 0xFF1E2942;
    private static final int BORDER_GLASS = 0x24FFFFFF;
    private static final int BORDER_ACCENT = 0x5538BDF8;
    private static final int ACCENT_BLUE = 0xFF0A66FF;
    private static final int ACCENT_CYAN = 0xFF00B4FF;
    private static final int ACCENT_EMERALD = 0xFF10B981;
    private static final int ACCENT_WARN = 0xFFF59E0B;
    private static final int ACCENT_DANGER = 0xFFEF4444;
    private static final int TEXT_PRIMARY = 0xFFF8FAFC;
    private static final int TEXT_SECONDARY = 0xFF94A3B8;

    private static final PathInterpolator EASE_OUT_EXPO = new PathInterpolator(0.22f, 1f, 0.36f, 1f);
    private static final PathInterpolator EASE_SPRING = new PathInterpolator(0.34f, 1.38f, 0.64f, 1f);

    private static final class DialogAnimTracker {
        private final Set<Animator> all = Collections.synchronizedSet(new HashSet<>());
        private final Set<Animator> body = Collections.synchronizedSet(new HashSet<>());

        void start(final Animator anim, final boolean isBodyAnim) {
            if (anim == null) return;
            all.add(anim);
            if (isBodyAnim) body.add(anim);
            anim.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    all.remove(animation);
                    if (isBodyAnim) body.remove(animation);
                }
                @Override public void onAnimationCancel(Animator animation) {
                    all.remove(animation);
                    if (isBodyAnim) body.remove(animation);
                }
            });
            anim.start();
        }

        void cancelBody() {
            List<Animator> snap;
            synchronized (body) {
                snap = new ArrayList<>(body);
                body.clear();
            }
            for (Animator a : snap) {
                try { a.cancel(); } catch (Throwable ignored) {}
            }
        }

        void cancelAll() {
            List<Animator> snap;
            synchronized (all) {
                snap = new ArrayList<>(all);
                all.clear();
                body.clear();
            }
            for (Animator a : snap) {
                try { a.cancel(); } catch (Throwable ignored) {}
            }
        }
    }

    private static final Map<AlertDialog, DialogAnimTracker> DIALOG_TRACKERS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile java.lang.ref.WeakReference<AlertDialog> activeChildDialog =
            new java.lang.ref.WeakReference<>(null);
    private static java.lang.ref.WeakReference<AlertDialog> activeMainDialog;
    private static java.lang.ref.WeakReference<Activity> activeMainOwner;

    private MessengerSettingsDialog() {}

    private static void cancelAnimatorsFor(AlertDialog dlg) {
        if (dlg == null) return;
        DialogAnimTracker tr = DIALOG_TRACKERS.remove(dlg);
        if (tr != null) tr.cancelAll();
    }

    static void dismissActiveChildDialog() {
        AlertDialog child = activeChildDialog.get();
        activeChildDialog = new java.lang.ref.WeakReference<>(null);
        if (child != null) {
            try {
                if (child.isShowing()) child.dismiss();
            } catch (Throwable ignored) {}
        }
    }

    public static void dismissForActivity(Activity activity) {
        if (activity == null) return;
        Activity owner = activeMainOwner != null ? activeMainOwner.get() : null;
        if (owner == activity) {
            dismissActiveChildDialog();
            AlertDialog main = activeMainDialog != null ? activeMainDialog.get() : null;
            if (main != null) {
                cancelAnimatorsFor(main);
                if (main.isShowing()) {
                    try {
                        main.setOnDismissListener(null);
                        main.dismiss();
                    } catch (Throwable ignored) {}
                }
            }
            activeMainDialog = null;
            activeMainOwner = null;
        }
    }

    private static void showTrackedChildDialog(AlertDialog child) {
        dismissActiveChildDialog();
        activeChildDialog = new java.lang.ref.WeakReference<>(child);
        child.show();
    }

    public static AlertDialog show(final Activity activity) {
        return show(activity, null);
    }

    public static AlertDialog show(final Activity activity, final Runnable onDismissCallback) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            if (onDismissCallback != null) onDismissCallback.run();
            return null;
        }
        AlertDialog prior = activeMainDialog != null ? activeMainDialog.get() : null;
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
        MessengerSettings.init(activity);
        final Context ctx = activity;
        final DialogAnimTracker tracker = new DialogAnimTracker();

        // UI state scoped to this dialog instance
        final String[] activeFilter = new String[]{"ALL"};
        final Set<MessengerPatchFeature.Section> collapsedSections = new HashSet<>();
        final boolean[] isClosing = new boolean[]{false};

        final LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(makeAuroraBackdrop(ctx));
        int pad = dp(ctx, 14);
        root.setPadding(pad, dp(ctx, 14), pad, pad);

        // ── Premium Hero Header ─────────────────────────────────────────────
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackground(makeGlassCardDrawable(ctx, BG_CARD_ELEVATED, BORDER_ACCENT, 16));
        header.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 10), dp(ctx, 10));
        if (Build.VERSION.SDK_INT >= 21) header.setElevation(dp(ctx, 6));

        // Glowing X0R monogram badge
        TextView badgeTv = new TextView(ctx);
        badgeTv.setText("X0R");
        badgeTv.setTextColor(Color.WHITE);
        badgeTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        badgeTv.setTypeface(Typeface.DEFAULT_BOLD);
        badgeTv.setGravity(Gravity.CENTER);
        badgeTv.setBackground(makeAccentGradient(ctx, ACCENT_BLUE, ACCENT_CYAN, 12));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(dp(ctx, 38), dp(ctx, 38));
        badgeLp.rightMargin = dp(ctx, 10);
        badgeTv.setLayoutParams(badgeLp);
        header.addView(badgeTv);

        LinearLayout titleCol = new LinearLayout(ctx);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleTv = new TextView(ctx);
        titleTv.setText("Messenger X0R");
        titleTv.setTextColor(TEXT_PRIMARY);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(titleTv);

        final TextView subTv = new TextView(ctx);
        subTv.setTextColor(TEXT_SECONDARY);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        titleCol.addView(subTv);

        final TextView activePillTv = new TextView(ctx);
        activePillTv.setTextColor(0xFF7DD3FC);
        activePillTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        activePillTv.setTypeface(Typeface.DEFAULT_BOLD);
        activePillTv.setPadding(dp(ctx, 7), dp(ctx, 2), dp(ctx, 7), dp(ctx, 2));
        activePillTv.setBackground(makeGlassCardDrawable(ctx, 0x260A66FF, 0x5538BDF8, 10));
        LinearLayout.LayoutParams apLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        apLp.topMargin = dp(ctx, 3);
        activePillTv.setLayoutParams(apLp);
        titleCol.addView(activePillTv);
        header.addView(titleCol);

        final Button langBtn = makeChipButton(ctx, langLabel());
        header.addView(langBtn);

        final Button closeBtn = makeChipButton(ctx, "✕");
        closeBtn.setContentDescription(MessengerI18n.t("Đóng", "Close"));
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        closeLp.leftMargin = dp(ctx, 6);
        closeBtn.setLayoutParams(closeLp);
        header.addView(closeBtn);
        root.addView(header);

        // ── Glass Live Search Box ───────────────────────────────────────────
        final EditText searchEt = new EditText(ctx);
        searchEt.setHint(MessengerI18n.t("Tìm tính năng (không dấu vẫn khớp)...", "Search features..."));
        searchEt.setHintTextColor(TEXT_SECONDARY);
        searchEt.setTextColor(TEXT_PRIMARY);
        searchEt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        searchEt.setSingleLine(true);
        searchEt.setBackground(makeGlassCardDrawable(ctx, BG_CARD, BORDER_GLASS, 14));
        searchEt.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 10));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.topMargin = dp(ctx, 10);
        searchEt.setLayoutParams(searchLp);
        root.addView(searchEt);

        // ── Animated Category Filter Pill Bar ───────────────────────────────
        HorizontalScrollView filterScroll = new HorizontalScrollView(ctx);
        filterScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams fsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fsLp.topMargin = dp(ctx, 8);
        filterScroll.setLayoutParams(fsLp);
        final LinearLayout filterBar = new LinearLayout(ctx);
        filterBar.setOrientation(LinearLayout.HORIZONTAL);
        filterScroll.addView(filterBar);
        root.addView(filterScroll);

        // ── Scrollable Animated Body ────────────────────────────────────────
        final ScrollView scroll = new ScrollView(ctx);
        scroll.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        scroll.setFocusableInTouchMode(true);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(ctx, 8);
        scroll.setLayoutParams(scrollLp);

        final LinearLayout listContainer = new LinearLayout(ctx);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        root.addView(scroll);

        final AlertDialog dialog = new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog)
                .setView(root)
                .create();
        DIALOG_TRACKERS.put(dialog, tracker);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnDismissListener(d -> {
            tracker.cancelAll();
            DIALOG_TRACKERS.remove(dialog);
            dismissActiveChildDialog();
            AlertDialog curMain = activeMainDialog != null ? activeMainDialog.get() : null;
            if (curMain == dialog) {
                activeMainDialog = null;
                activeMainOwner = null;
            }
            Activity cur = MessengerRuntime.getCurrentActivity();
            if (cur != null) {
                MessengerRuntime.applyActivityPolicies(cur);
                MessengerAppearanceWave3Helpers.refreshMonetPalette(cur);
                MessengerAppearanceWave3Helpers.applySmallerStoriesRowOnActivity(cur);
                MessengerAppearanceWave3Helpers.applyInvisibleButtonsOnActivity(cur);
                if (cur.getClass().getName().endsWith(".MainActivity")) {
                    MessengerRuntime.attachQuickPill(cur);
                    MessengerGlassTabBar.applyOrRestore(cur);
                }
            }
            if (onDismissCallback != null) onDismissCallback.run();
        });

        final Runnable updateCounters = () -> {
            int applied = MessengerSettings.getAppliedCount();
            int active = MessengerSettings.getActiveFeatureCount();
            subTv.setText("v" + BuildConfig.BUNDLE_VERSION + " • "
                    + applied + " "
                    + MessengerI18n.t("bản vá đã cài", "patches applied"));
            activePillTv.setText(MessengerSettings.isPaused()
                    ? MessengerI18n.t("⏸ Đang tạm dừng toàn bộ", "⏸ All Paused")
                    : active + " / " + applied + " " + MessengerI18n.t("đang bật", "active"));
            pulseView(tracker, activePillTv, 1.09f);
        };

        final Runnable[] rebuildRef = new Runnable[1];
        final Runnable rebuildFilterBar = () -> {
            final int savedScrollX = filterScroll.getScrollX();
            filterBar.removeAllViews();
            String[][] tabs = {
                    {"ALL", MessengerI18n.t("Tất cả", "All")},
                    {"ON", MessengerI18n.t("Đang bật", "Enabled")},
                    {MessengerPatchFeature.Section.PRIVACY.name(), MessengerI18n.t("Riêng tư", "Privacy")},
                    {MessengerPatchFeature.Section.ADS_AI.name(), MessengerI18n.t("Quảng cáo & AI", "Ads & AI")},
                    {MessengerPatchFeature.Section.DECLUTTER.name(), MessengerI18n.t("Dọn dẹp", "Declutter")},
                    {MessengerPatchFeature.Section.MEDIA.name(), MessengerI18n.t("Ảnh & Video", "Media")},
                    {MessengerPatchFeature.Section.CONVERSATIONS.name(), MessengerI18n.t("Trò chuyện", "Chats")},
                    {MessengerPatchFeature.Section.APPEARANCE.name(), MessengerI18n.t("Giao diện", "Appearance")},
                    {MessengerPatchFeature.Section.TRACKING.name(), MessengerI18n.t("Hệ thống", "Tracking")},
                    {MessengerPatchFeature.Section.SETUP.name(), MessengerI18n.t("Nền tảng", "Setup")}
            };
            for (final String[] tab : tabs) {
                boolean selected = tab[0].equals(activeFilter[0]);
                Button pill = makeChipButton(ctx, tab[1]);
                pill.setBackground(selected
                        ? makeAccentGradient(ctx, ACCENT_BLUE, ACCENT_CYAN, 18)
                        : makeGlassCardDrawable(ctx, BG_CHIP, BORDER_GLASS, 18));
                pill.setTextColor(selected ? Color.WHITE : TEXT_SECONDARY);
                pill.setPadding(dp(ctx, 12), dp(ctx, 6), dp(ctx, 12), dp(ctx, 6));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                lp.rightMargin = dp(ctx, 6);
                pill.setLayoutParams(lp);
                attachSpringTouch(pill);
                pill.setOnClickListener(v -> {
                    hapticTick(v);
                    if (!tab[0].equals(activeFilter[0])) {
                        activeFilter[0] = tab[0];
                        rebuildRef[0].run();
                        animateCrossfade(tracker, listContainer);
                        scroll.smoothScrollTo(0, 0);
                    }
                });
                filterBar.addView(pill);
            }
            if (savedScrollX > 0) {
                filterScroll.post(() -> filterScroll.scrollTo(savedScrollX, 0));
            }
        };

        rebuildRef[0] = () -> {
            updateCounters.run();
            langBtn.setText(langLabel());
            closeBtn.setContentDescription(MessengerI18n.t("Đóng", "Close"));
            searchEt.setHint(MessengerI18n.t("Tìm tính năng (không dấu vẫn khớp)...", "Search features..."));
            rebuildFilterBar.run();
            populateBody(activity, tracker, listContainer, searchEt.getText().toString(), activeFilter[0],
                    collapsedSections, rebuildRef[0], updateCounters);
        };

        attachSpringTouch(langBtn);
        langBtn.setOnClickListener(v -> {
            hapticTick(v);
            String cur = MessengerSettings.getLanguage();
            String next = "auto".equals(cur) ? "vi" : "vi".equals(cur) ? "en" : "auto";
            MessengerSettings.setLanguage(next);
            MessengerRuntime.refreshLocalizedUi(activity);
            pulseView(tracker, v, 1.08f);
            rebuildRef[0].run();
            animateCrossfade(tracker, listContainer);
        });

        attachSpringTouch(closeBtn);
        closeBtn.setOnClickListener(v -> {
            hapticTick(v);
            if (isClosing[0]) return;
            isClosing[0] = true;
            final boolean[] canceled = new boolean[]{false};
            AnimatorSet out = new AnimatorSet();
            out.playTogether(
                    ObjectAnimator.ofFloat(root, View.ALPHA, 1f, 0f),
                    ObjectAnimator.ofFloat(root, View.TRANSLATION_Y, 0f, dp(ctx, 22)),
                    ObjectAnimator.ofFloat(root, View.SCALE_X, 1f, 0.96f),
                    ObjectAnimator.ofFloat(root, View.SCALE_Y, 1f, 0.96f)
            );
            out.setDuration(150L);
            out.setInterpolator(EASE_OUT_EXPO);
            out.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationCancel(Animator animation) {
                    canceled[0] = true;
                }
                @Override public void onAnimationEnd(Animator animation) {
                    if (canceled[0] || activity.isFinishing() || activity.isDestroyed()) return;
                    try { if (dialog.isShowing()) dialog.dismiss(); } catch (Throwable ignored) {}
                }
            });
            tracker.start(out, false);
        });

        searchEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                populateBody(activity, tracker, listContainer, s == null ? "" : s.toString(), activeFilter[0],
                        collapsedSections, rebuildRef[0], updateCounters);
            }
        });

        rebuildRef[0].run();
        activeMainDialog = new java.lang.ref.WeakReference<>(dialog);
        activeMainOwner = new java.lang.ref.WeakReference<>(activity);
        dialog.show();
        scroll.post(() -> scroll.scrollTo(0, 0));

        // Silky spring entrance animation
        root.setAlpha(0f);
        root.setTranslationY(dp(ctx, 26));
        root.setScaleX(0.95f);
        root.setScaleY(0.95f);
        AnimatorSet enter = new AnimatorSet();
        enter.playTogether(
                ObjectAnimator.ofFloat(root, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(root, View.TRANSLATION_Y, dp(ctx, 26), 0f),
                ObjectAnimator.ofFloat(root, View.SCALE_X, 0.95f, 1f),
                ObjectAnimator.ofFloat(root, View.SCALE_Y, 0.95f, 1f)
        );
        enter.setDuration(260L);
        enter.setInterpolator(EASE_OUT_EXPO);
        tracker.start(enter, false);

        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(makeAuroraBackdrop(ctx));
        }
        return dialog;
    }

    private static void populateBody(
            final Activity activity,
            final DialogAnimTracker tracker,
            final LinearLayout container,
            final String query,
            final String activeFilter,
            final Set<MessengerPatchFeature.Section> collapsedSections,
            final Runnable onReload,
            final Runnable onCounterUpdate
    ) {
        tracker.cancelBody();
        container.removeAllViews();
        final Context ctx = activity;
        final String needle = MessengerI18n.fold(query);
        final boolean showAllView = needle.isEmpty() && "ALL".equals(activeFilter);

        // CrashGuard Safe Mode Banner
        if (MessengerLogger.isSafeMode()) {
            LinearLayout card = makeCard(ctx, 0xFF38161C, 0x66EF4444);
            card.addView(makeTitle(ctx, MessengerI18n.t(
                    "⚠ Chế độ An toàn CrashGuard đang bật",
                    "⚠ CrashGuard Safe Mode Active")));
            card.addView(makeDesc(ctx, MessengerI18n.t(
                    "Phát hiện lỗi khởi động liên tiếp. Mọi bản vá tùy chọn đang tạm ngưng để giữ ứng dụng chạy ổn định.",
                    "Repeated startup crashes detected. Optional patches are paused to keep Messenger stable.")));
            Button clearBtn = makeAccentButton(ctx, MessengerI18n.t("Tắt Chế độ An toàn", "Exit Safe Mode"), ACCENT_WARN);
            clearBtn.setOnClickListener(v -> {
                hapticTick(v);
                MessengerLogger.clearSafeMode(ctx);
                onReload.run();
            });
            card.addView(clearBtn);
            container.addView(card);
        }

        if (showAllView) {
            LinearLayout topCard = makeCard(ctx, BG_CARD, BORDER_GLASS);

            // 1-Tap Quick Profile Presets
            TextView presetLbl = makeDesc(ctx, MessengerI18n.t("Cấu hình nhanh 1 chạm:", "1-Tap Quick Presets:"));
            presetLbl.setTextColor(0xFF7DD3FC);
            presetLbl.setTypeface(Typeface.DEFAULT_BOLD);
            topCard.addView(presetLbl);

            HorizontalScrollView hsvPreset = new HorizontalScrollView(ctx);
            hsvPreset.setHorizontalScrollBarEnabled(false);
            LinearLayout presetRow = new LinearLayout(ctx);
            presetRow.setOrientation(LinearLayout.HORIZONTAL);
            addPresetChip(ctx, presetRow, MessengerI18n.t("👻 Tàng hình tối đa", "👻 Max Ghost"), "ghost", onReload);
            addPresetChip(ctx, presetRow, MessengerI18n.t("⚡ Siêu mượt 120Hz", "⚡ Ultra Smooth 120Hz"), "smooth", onReload);
            addPresetChip(ctx, presetRow, MessengerI18n.t("🧹 Siêu gọn gàng", "🧹 Ultra Clean"), "clean", onReload);
            hsvPreset.addView(presetRow);
            topCard.addView(hsvPreset);

            addDivider(ctx, topCard);

            addSwitchRow(ctx, tracker, topCard,
                    MessengerI18n.t("Tạm dừng toàn bộ bản vá", "Master Pause (Stock Behavior)"),
                    MessengerI18n.t("Trả Messenger về trạng thái gốc ngay lập tức mà không làm mất cấu hình.",
                            "Instantly restores stock behavior without losing your preferences."),
                    MessengerSettings.isMasterPausedFlag(),
                    checked -> {
                        MessengerSettings.setPaused(checked);
                        onReload.run();
                    });

            addDivider(ctx, topCard);

            addSwitchRow(ctx, tracker, topCard,
                    MessengerI18n.t("Hiện nút nổi ⚙ X0R trên màn hình chính", "Show compact ⚙ X0R quick pill"),
                    MessengerI18n.t("Nút mở nhanh ở góc trên phải màn hình Đoạn chat.",
                            "Compact 1-tap button on the top-right of the Chats screen."),
                    MessengerSettings.isQuickPillEnabled(),
                    checked -> MessengerSettings.setQuickPillEnabled(checked));

            if (MessengerSettings.isApplied(MessengerPatchFeature.MESSAGE_LOG)
                    || MessengerSettings.isApplied(MessengerPatchFeature.KEEP_UNSENT_MESSAGES)) {
                addDivider(ctx, topCard);
                Button logBtn = makeGradientAccentButton(ctx,
                        MessengerI18n.t("📜 Mở Nhật ký tin nhắn & Tin thu hồi (", "📜 Open Message & Unsent Log (")
                                + MessengerMessageLog.size() + ")",
                        ACCENT_BLUE, ACCENT_CYAN);
                logBtn.setOnClickListener(v -> {
                    hapticTick(v);
                    showMessageLogDialog(activity, onReload);
                });
                topCard.addView(logBtn);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.WRITE_LONGER_NOTES)) {
                addDivider(ctx, topCard);
                topCard.addView(makeDesc(ctx, MessengerI18n.t("Giới hạn ký tự Ghi chú:", "Notes character limit:")));
                HorizontalScrollView hsv = new HorizontalScrollView(ctx);
                hsv.setHorizontalScrollBarEnabled(false);
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                int curLimit = MessengerSettings.getNoteCharLimit();
                for (final int opt : new int[]{60, 120, 250, 500}) {
                    addChoiceChip(ctx, row, opt + " " + MessengerI18n.t("ký tự", "chars"), opt == curLimit, () -> {
                        MessengerSettings.setNoteCharLimit(opt);
                        onReload.run();
                    });
                }
                hsv.addView(row);
                topCard.addView(hsv);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.SAVE_QUICKSNAP_VIEWONCE)) {
                addDivider(ctx, topCard);
                addSwitchRow(ctx, tracker, topCard,
                        MessengerI18n.t("Tự động lưu Quicksnap khi mở xem", "Auto-save Quicksnap on view"),
                        MessengerI18n.t("Tự động lưu ảnh/video Quicksnap mới mở vào thư viện MessengerX0R/Quicksnap (chống lưu trùng).",
                                "Automatically saves each newly viewed Quicksnap to MessengerX0R/Quicksnap (deduplicated)."),
                        MessengerSettings.isQuicksnapAutoSaveEnabled(),
                        checked -> MessengerSettings.setQuicksnapAutoSaveEnabled(checked));
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.ENABLE_CHAT_HEADS_SPLIT)) {
                addDivider(ctx, topCard);
                topCard.addView(makeDesc(ctx, MessengerI18n.t("Chế độ Bong bóng nổi:", "Floating chat mode:")));
                HorizontalScrollView hsvBub = new HorizontalScrollView(ctx);
                hsvBub.setHorizontalScrollBarEnabled(false);
                LinearLayout bubRow = new LinearLayout(ctx);
                bubRow.setOrientation(LinearLayout.HORIZONTAL);
                String curMode = MessengerSettings.getBubblesMode();
                String[][] modes = {
                        {"chat_heads", MessengerI18n.t("Bong bóng chat", "Chat Heads")},
                        {"bubbles", MessengerI18n.t("Bong bóng Android", "Android Bubbles")},
                        {"stock", MessengerI18n.t("Mặc định gốc", "Stock")}
                };
                for (final String[] m : modes) {
                    addChoiceChip(ctx, bubRow, m[1], m[0].equals(curMode), () -> {
                        MessengerSettings.setBubblesMode(m[0]);
                        onReload.run();
                    });
                }
                hsvBub.addView(bubRow);
                topCard.addView(hsvBub);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.SCREEN_REFRESH_RATE)) {
                addDivider(ctx, topCard);
                topCard.addView(makeDesc(ctx, MessengerI18n.t("Tần số quét màn hình:", "Display refresh rate:")));
                HorizontalScrollView hsvHz = new HorizontalScrollView(ctx);
                hsvHz.setHorizontalScrollBarEnabled(false);
                LinearLayout hzRow = new LinearLayout(ctx);
                hzRow.setOrientation(LinearLayout.HORIZONTAL);
                int curHz = MessengerSettings.getRefreshRateHz();
                for (final int hz : new int[]{-1, 120, 90, 60, 0}) {
                    String lbl = hz < 0 ? MessengerI18n.t("Tối đa", "Max")
                            : hz == 0 ? MessengerI18n.t("Mặc định", "System") : hz + "Hz";
                    addChoiceChip(ctx, hzRow, lbl, hz == curHz, () -> {
                        MessengerSettings.setRefreshRateHz(hz);
                        onReload.run();
                    });
                }
                hsvHz.addView(hzRow);
                topCard.addView(hsvHz);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.THIN_STORY_RINGS)) {
                addDivider(ctx, topCard);
                topCard.addView(makeDesc(ctx, MessengerI18n.t("Độ mảnh vòng viền Tin:", "Story ring thickness:")));
                HorizontalScrollView hsvRing = new HorizontalScrollView(ctx);
                hsvRing.setHorizontalScrollBarEnabled(false);
                LinearLayout ringRow = new LinearLayout(ctx);
                ringRow.setOrientation(LinearLayout.HORIZONTAL);
                int curPct = MessengerSettings.getStoryRingPct();
                for (final int pct : new int[]{40, 55, 75}) {
                    addChoiceChip(ctx, ringRow, pct + "%", pct == curPct, () -> {
                        MessengerSettings.setStoryRingPct(pct);
                        onReload.run();
                    });
                }
                hsvRing.addView(ringRow);
                topCard.addView(hsvRing);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.QUIET_MODE)) {
                addDivider(ctx, topCard);
                topCard.addView(makeDesc(ctx, MessengerI18n.t("Hẹn giờ Chế độ Yên lặng:", "Quiet Mode timer:")));
                HorizontalScrollView hsvQ = new HorizontalScrollView(ctx);
                hsvQ.setHorizontalScrollBarEnabled(false);
                LinearLayout qRow = new LinearLayout(ctx);
                qRow.setOrientation(LinearLayout.HORIZONTAL);
                boolean quietNow = MessengerSystemAndCallsHelpers.isQuietModeSilencingNow();
                addChoiceChip(ctx, qRow, MessengerI18n.t("Tắt", "Off"),
                        !quietNow && !MessengerSettings.isQuietModeDaily(), () -> {
                    MessengerSettings.setQuietModeUntilMs(0L);
                    MessengerSettings.setQuietModeDaily(false);
                    onReload.run();
                });
                int[][] durations = {{15, 0}, {60, 1}, {120, 2}, {480, 3}};
                for (final int[] d : durations) {
                    String lbl = d[0] < 60
                            ? d[0] + MessengerI18n.t(" phút", "m")
                            : (d[0] / 60) + MessengerI18n.t(" giờ", "h");
                    addChoiceChip(ctx, qRow, lbl, false, () -> {
                        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.QUIET_MODE, true);
                        MessengerSettings.setQuietModeUntilMs(System.currentTimeMillis() + d[0] * 60_000L);
                        Toast.makeText(ctx, MessengerI18n.t("Đã bật Yên lặng " + lbl + "!", "Quiet Mode on for " + lbl + "!"), Toast.LENGTH_SHORT).show();
                        onReload.run();
                    });
                }
                addChoiceChip(ctx, qRow, MessengerI18n.t("Đêm 23h-7h", "Night 23-7"),
                        MessengerSettings.isQuietModeDaily(), () -> {
                            boolean next = !MessengerSettings.isQuietModeDaily();
                            MessengerSettings.setFeatureEnabled(MessengerPatchFeature.QUIET_MODE, true);
                            MessengerSettings.setQuietModeDaily(next);
                            onReload.run();
                        });
                hsvQ.addView(qRow);
                topCard.addView(hsvQ);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.SEE_THROUGH_TAB_BAR)
                    || MessengerSettings.isApplied(MessengerPatchFeature.SMALLER_STORIES_ROW)
                    || MessengerSettings.isApplied(MessengerPatchFeature.SQUARE_PROFILE_PICTURES)) {
                addDivider(ctx, topCard);
                topCard.addView(makeDesc(ctx, MessengerI18n.t("Độ mờ thanh điều hướng & Bo góc ảnh đại diện:", "Tab bar opacity & avatar corners:")));
                HorizontalScrollView hsvA = new HorizontalScrollView(ctx);
                hsvA.setHorizontalScrollBarEnabled(false);
                LinearLayout aRow = new LinearLayout(ctx);
                aRow.setOrientation(LinearLayout.HORIZONTAL);
                int curOp = MessengerSettings.getTabBarOpacityPct();
                for (final int op : new int[]{30, 50, 70, 85}) {
                    addChoiceChip(ctx, aRow, op + "%", op == curOp, () -> {
                        MessengerSettings.setTabBarOpacityPct(op);
                        onReload.run();
                    });
                }
                addChoiceChip(ctx, aRow, MessengerI18n.t("Bo góc ảnh", "Rounded avatars"),
                        MessengerSettings.isAvatarRoundedSquare(), () -> {
                            MessengerSettings.setAvatarRoundedSquare(!MessengerSettings.isAvatarRoundedSquare());
                            onReload.run();
                        });
                hsvA.addView(aRow);
                topCard.addView(hsvA);

                if (MessengerSettings.isApplied(MessengerPatchFeature.SMALLER_STORIES_ROW)) {
                    topCard.addView(makeDesc(ctx, MessengerI18n.t("Tỷ lệ hàng Tin (Stories):", "Stories row scale:")));
                    HorizontalScrollView hsvS = new HorizontalScrollView(ctx);
                    hsvS.setHorizontalScrollBarEnabled(false);
                    LinearLayout sRow = new LinearLayout(ctx);
                    sRow.setOrientation(LinearLayout.HORIZONTAL);
                    int curScale = MessengerSettings.getStoryRowScalePct();
                    for (final int sc : new int[]{75, 85, 100}) {
                        addChoiceChip(ctx, sRow, sc + "%", sc == curScale, () -> {
                            MessengerSettings.setStoryRowScalePct(sc);
                            onReload.run();
                        });
                    }
                    hsvS.addView(sRow);
                    topCard.addView(hsvS);
                }
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.HIDE_KEYWORD_MESSAGES)) {
                addDivider(ctx, topCard);
                Button kwBtn = makeAccentButton(ctx,
                        MessengerI18n.t("🔇 Cài đặt từ khóa ẩn tin nhắn", "🔇 Configure Hidden Words"), BG_CHIP);
                kwBtn.setOnClickListener(v -> { hapticTick(v); showHiddenWordsDialog(activity); });
                topCard.addView(kwBtn);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.AUTO_REPLY)) {
                addDivider(ctx, topCard);
                Button arBtn = makeAccentButton(ctx,
                        MessengerI18n.t("💬 Cài đặt Tự động trả lời", "💬 Configure Auto Reply"), BG_CHIP);
                arBtn.setOnClickListener(v -> { hapticTick(v); showAutoReplyDialog(activity); });
                topCard.addView(arBtn);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.CUSTOM_HOME_HEADER)) {
                addDivider(ctx, topCard);
                Button hdrBtn = makeAccentButton(ctx,
                        MessengerI18n.t("✏ Tùy chỉnh chữ Tiêu đề Trang chủ", "✏ Configure Custom Home Header"), BG_CHIP);
                hdrBtn.setOnClickListener(v -> { hapticTick(v); showHomeHeaderDialog(activity); });
                topCard.addView(hdrBtn);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.HIDE_CHOSEN_CHATS)
                    || MessengerSettings.isApplied(MessengerPatchFeature.SPECIAL_CONTACTS)
                    || MessengerSettings.isApplied(MessengerPatchFeature.SCHEDULED_MESSAGES)) {
                addDivider(ctx, topCard);
                Button mgrBtn = makeAccentButton(ctx,
                        MessengerI18n.t("🗂 Quản lý Đoạn chat ẩn, Liên hệ & Hẹn giờ", "🗂 Manage Hidden Chats, Contacts & Schedule"), BG_CHIP);
                mgrBtn.setOnClickListener(v -> { hapticTick(v); showWave3VaultDialog(activity); });
                topCard.addView(mgrBtn);
            }

            container.addView(topCard);
        }

        // ── Categorized Collapsible Animated Accordion Sections ─────────────
        int rendered = 0;
        int sectionIdx = 0;
        for (final MessengerPatchFeature.Section section : MessengerPatchFeature.Section.values()) {
            if (!"ALL".equals(activeFilter) && !"ON".equals(activeFilter) && !section.name().equals(activeFilter)) {
                continue;
            }
            List<MessengerPatchFeature> items = new ArrayList<>();
            int activeInSec = 0;
            for (MessengerPatchFeature f : MessengerPatchFeature.values()) {
                if (f.section != section) continue;
                if (!MessengerSettings.isApplied(f)) continue;
                boolean isOn = MessengerSettings.isActive(f);
                if ("ON".equals(activeFilter) && !isOn) continue;
                if (!needle.isEmpty()) {
                    String hay = MessengerI18n.fold(f.titleVi + " " + f.titleEn + " " + f.descVi + " " + f.descEn + " " + f.id);
                    if (!hay.contains(needle)) continue;
                }
                if (isOn) activeInSec++;
                items.add(f);
            }
            if (items.isEmpty()) continue;

            final boolean isCollapsed = needle.isEmpty() && collapsedSections.contains(section);

            // Clickable animated accordion header
            LinearLayout secHeader = new LinearLayout(ctx);
            secHeader.setOrientation(LinearLayout.HORIZONTAL);
            secHeader.setGravity(Gravity.CENTER_VERTICAL);
            secHeader.setPadding(dp(ctx, 4), dp(ctx, 10), dp(ctx, 4), dp(ctx, 6));
            LinearLayout.LayoutParams shLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            shLp.topMargin = dp(ctx, 4);
            secHeader.setLayoutParams(shLp);

            View dot = new View(ctx);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(sectionAccentColor(section));
            dot.setBackground(dotBg);
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(ctx, 8), dp(ctx, 8));
            dotLp.rightMargin = dp(ctx, 8);
            dot.setLayoutParams(dotLp);
            secHeader.addView(dot);

            TextView secTv = new TextView(ctx);
            Locale uiLocale = MessengerI18n.isVietnamese() ? new Locale("vi", "VN") : Locale.US;
            secTv.setText(MessengerI18n.t(section.titleVi, section.titleEn).toUpperCase(uiLocale));
            secTv.setTextColor(0xFF7DD3FC);
            secTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            secTv.setTypeface(Typeface.DEFAULT_BOLD);
            secTv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            secHeader.addView(secTv);

            final TextView cntTv = new TextView(ctx);
            cntTv.setText(activeInSec + "/" + items.size());
            cntTv.setTextColor(TEXT_SECONDARY);
            cntTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
            cntTv.setPadding(dp(ctx, 7), dp(ctx, 2), dp(ctx, 7), dp(ctx, 2));
            cntTv.setBackground(makeGlassCardDrawable(ctx, BG_CHIP, BORDER_GLASS, 10));
            LinearLayout.LayoutParams cntLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cntLp.rightMargin = dp(ctx, 6);
            cntTv.setLayoutParams(cntLp);
            secHeader.addView(cntTv);

            final TextView chevron = new TextView(ctx);
            chevron.setText("▾");
            chevron.setTextColor(TEXT_SECONDARY);
            chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            chevron.setRotation(isCollapsed ? -90f : 0f);
            secHeader.addView(chevron);
            container.addView(secHeader);

            final LinearLayout secCard = makeCard(ctx, BG_CARD, BORDER_GLASS);
            secCard.setVisibility(isCollapsed ? View.GONE : View.VISIBLE);
            final List<MessengerPatchFeature> secItems = items;
            for (int i = 0; i < items.size(); i++) {
                final MessengerPatchFeature f = items.get(i);
                if (i > 0) addDivider(ctx, secCard);
                String title = MessengerI18n.t(f.titleVi, f.titleEn)
                        + (f.restartRequired ? "  [" + MessengerI18n.t("Khởi động lại", "Restart") + "]" : "");
                String desc = MessengerI18n.t(f.descVi, f.descEn);
                if (f.isToggleable()) {
                    addSwitchRow(ctx, tracker, secCard, title, desc, MessengerSettings.getFeatureEnabled(f), checked -> {
                        boolean conflictDisabledOther =
                                (checked && f == MessengerPatchFeature.SECURE_CHAT
                                        && MessengerSettings.isApplied(MessengerPatchFeature.ALLOW_SCREENSHOTS)
                                        && MessengerSettings.getFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS))
                                || (checked && f == MessengerPatchFeature.ALLOW_SCREENSHOTS
                                        && MessengerSettings.isApplied(MessengerPatchFeature.SECURE_CHAT)
                                        && MessengerSettings.getFeatureEnabled(MessengerPatchFeature.SECURE_CHAT));
                        MessengerSettings.setFeatureEnabled(f, checked);
                        int curActive = 0;
                        for (MessengerPatchFeature item : secItems) {
                            if (MessengerSettings.isActive(item)) curActive++;
                        }
                        cntTv.setText(curActive + "/" + secItems.size());
                        onCounterUpdate.run();
                        if (conflictDisabledOther) {
                            String msg = (f == MessengerPatchFeature.SECURE_CHAT)
                                    ? MessengerI18n.t(
                                            "Đã tự tắt 'Cho phép chụp màn hình' để tránh xung đột với 'Khóa riêng tư'.",
                                            "Auto-disabled 'Allow screenshots' because it conflicts with 'Secure chat'.")
                                    : MessengerI18n.t(
                                            "Đã tự tắt 'Khóa riêng tư' để tránh xung đột với 'Cho phép chụp màn hình'.",
                                            "Auto-disabled 'Secure chat' because it conflicts with 'Allow screenshots'.");
                            Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show();
                        }
                        if (f == MessengerPatchFeature.ALLOW_SCREENSHOTS || f == MessengerPatchFeature.SECURE_CHAT) {
                            onReload.run();
                        }
                    });
                } else {
                    addBadgeRow(ctx, secCard, title, desc, MessengerI18n.t("ĐÃ BẬT", "ACTIVE"));
                }
                rendered++;
            }
            container.addView(secCard);

            final boolean[] cardCollapsed = new boolean[]{isCollapsed};
            final Animator[] cardAnim = new Animator[]{null};
            secHeader.setClickable(true);
            secHeader.setOnClickListener(v -> {
                hapticTick(v);
                if (cardAnim[0] != null) {
                    try { cardAnim[0].cancel(); } catch (Throwable ignored) {}
                    cardAnim[0] = null;
                }
                if (cardCollapsed[0]) {
                    cardCollapsed[0] = false;
                    collapsedSections.remove(section);
                    animateChevron(tracker, chevron, chevron.getRotation(), 0f);
                    secCard.setVisibility(View.VISIBLE);
                    secCard.setAlpha(0f);
                    secCard.setTranslationY(-dp(ctx, 8));
                    AnimatorSet exp = new AnimatorSet();
                    exp.playTogether(
                            ObjectAnimator.ofFloat(secCard, View.ALPHA, 0f, 1f),
                            ObjectAnimator.ofFloat(secCard, View.TRANSLATION_Y, -dp(ctx, 8), 0f)
                    );
                    exp.setDuration(200L);
                    exp.setInterpolator(EASE_OUT_EXPO);
                    cardAnim[0] = exp;
                    tracker.start(exp, true);
                } else {
                    cardCollapsed[0] = true;
                    collapsedSections.add(section);
                    animateChevron(tracker, chevron, chevron.getRotation(), -90f);
                    ObjectAnimator fadeOut = ObjectAnimator.ofFloat(secCard, View.ALPHA, secCard.getAlpha(), 0f);
                    fadeOut.setDuration(140L);
                    fadeOut.setInterpolator(EASE_OUT_EXPO);
                    fadeOut.addListener(new AnimatorListenerAdapter() {
                        @Override public void onAnimationEnd(Animator animation) {
                            if (cardCollapsed[0]) {
                                secCard.setVisibility(View.GONE);
                                secCard.setAlpha(1f);
                            }
                        }
                    });
                    cardAnim[0] = fadeOut;
                    tracker.start(fadeOut, true);
                }
            });

            if (needle.isEmpty() && sectionIdx < 3 && !isCollapsed) {
                secCard.setAlpha(0f);
                secCard.setTranslationY(dp(ctx, 10));
                AnimatorSet cardIn = new AnimatorSet();
                cardIn.playTogether(
                        ObjectAnimator.ofFloat(secCard, View.ALPHA, 0f, 1f),
                        ObjectAnimator.ofFloat(secCard, View.TRANSLATION_Y, dp(ctx, 10), 0f)
                );
                cardIn.setStartDelay(sectionIdx * 30L);
                cardIn.setDuration(210L);
                cardIn.setInterpolator(EASE_OUT_EXPO);
                tracker.start(cardIn, true);
            }
            sectionIdx++;
        }

        if (rendered == 0 && (!needle.isEmpty() || !"ALL".equals(activeFilter))) {
            TextView empty = makeDesc(ctx, MessengerI18n.t(
                    "Không tìm thấy tính năng phù hợp.", "No matching features found."));
            empty.setPadding(dp(ctx, 8), dp(ctx, 18), dp(ctx, 8), dp(ctx, 18));
            container.addView(empty);
        }

        // Bottom Backup, Diagnostic Logs & Reset Card
        if (showAllView) {
            TextView toolsHdr = new TextView(ctx);
            toolsHdr.setText(MessengerI18n.t("SAO LƯU, NHẬT KÝ & ĐẶT LẠI", "BACKUP, DIAGNOSTICS & RESET"));
            toolsHdr.setTextColor(0xFF7DD3FC);
            toolsHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
            toolsHdr.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams hdrLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hdrLp.topMargin = dp(ctx, 14);
            hdrLp.bottomMargin = dp(ctx, 6);
            toolsHdr.setLayoutParams(hdrLp);
            container.addView(toolsHdr);

            LinearLayout toolsCard = makeCard(ctx, BG_CARD, BORDER_GLASS);
            Button exportBtn = makeAccentButton(ctx, MessengerI18n.t("Sao chép bản sao lưu JSON", "Copy Settings JSON"), BG_CHIP);
            exportBtn.setOnClickListener(v -> {
                hapticTick(v);
                copyText(ctx, MessengerI18n.t("Sao lưu Messenger X0R", "Messenger X0R Backup"), MessengerSettings.exportJson());
                Toast.makeText(ctx, MessengerI18n.t("Đã sao chép bản sao lưu JSON!", "Copied settings JSON!"), Toast.LENGTH_SHORT).show();
            });
            toolsCard.addView(exportBtn);

            Button importBtn = makeAccentButton(ctx, MessengerI18n.t("Khôi phục cấu hình từ JSON", "Import Settings JSON"), BG_CHIP);
            importBtn.setOnClickListener(v -> { hapticTick(v); showImportDialog(activity, onReload); });
            toolsCard.addView(importBtn);

            Button diagBtn = makeAccentButton(ctx, MessengerI18n.t("Xem nhật ký chẩn đoán", "View Diagnostic Logs"), BG_CHIP);
            diagBtn.setOnClickListener(v -> { hapticTick(v); showDiagnosticLogsDialog(activity); });
            toolsCard.addView(diagBtn);

            Button resetBtn = makeAccentButton(ctx, MessengerI18n.t("Đặt lại toàn bộ mặc định", "Reset All to Defaults"), ACCENT_DANGER);
            resetBtn.setOnClickListener(v -> { hapticTick(v); showResetConfirmDialog(activity, onReload); });
            toolsCard.addView(resetBtn);
            container.addView(toolsCard);
        }
    }

    // ── Child Modals (100% Pure VI & EN) ────────────────────────────────────

    private static void showResetConfirmDialog(final Activity activity, final Runnable onReload) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        showTrackedChildDialog(new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(MessengerI18n.t("Xác nhận đặt lại mặc định", "Confirm Reset"))
                .setMessage(MessengerI18n.t(
                        "Toàn bộ tùy chỉnh Messenger X0R sẽ trở về mặc định ban đầu. Bạn có chắc muốn tiếp tục?",
                        "All Messenger X0R preferences will be restored to defaults. Continue?"))
                .setPositiveButton(MessengerI18n.t("Đặt lại", "Reset"), (d, w) -> {
                    MessengerSettings.resetAllToDefaults();
                    MessengerRuntime.refreshLocalizedUi(activity);
                    Toast.makeText(activity, MessengerI18n.t("Đã đặt lại toàn bộ mặc định!", "Reset to defaults!"), Toast.LENGTH_SHORT).show();
                    onReload.run();
                })
                .setNegativeButton(MessengerI18n.t("Hủy", "Cancel"), null)
                .create());
    }

    private static void showMessageLogDialog(final Activity activity, final Runnable onReload) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout layout = new LinearLayout(activity);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBackgroundColor(BG_VOID_MID);
        layout.setPadding(dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));

        final EditText filterEt = new EditText(activity);
        filterEt.setHint(MessengerI18n.t("Lọc tin nhắn hoặc gõ 'thu hoi'...", "Filter messages or 'unsent'..."));
        filterEt.setHintTextColor(TEXT_SECONDARY);
        filterEt.setTextColor(TEXT_PRIMARY);
        filterEt.setSingleLine(true);
        filterEt.setBackground(makeGlassCardDrawable(activity, BG_CARD, BORDER_GLASS, 10));
        filterEt.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        layout.addView(filterEt);

        ScrollView sv = new ScrollView(activity);
        LinearLayout.LayoutParams svLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 360));
        svLp.topMargin = dp(activity, 10);
        sv.setLayoutParams(svLp);

        final TextView body = new TextView(activity);
        body.setTextColor(TEXT_PRIMARY);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        body.setTextIsSelectable(true);
        sv.addView(body);
        layout.addView(sv);

        final Runnable refresh = () -> {
            List<MessengerMessageLog.Entry> entries = MessengerMessageLog.snapshotNewestFirst(filterEt.getText().toString());
            if (entries.isEmpty()) {
                body.setText(MessengerI18n.t("Chưa có tin nhắn nào được ghi nhận.", "No logged messages yet."));
                return;
            }
            StringBuilder sb = new StringBuilder();
            int limit = Math.min(entries.size(), 150);
            for (int i = 0; i < limit; i++) {
                sb.append(MessengerMessageLog.formatEntry(entries.get(i))).append("\n──────────────\n");
            }
            body.setText(sb.toString());
        };
        filterEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { refresh.run(); }
        });
        refresh.run();

        showTrackedChildDialog(new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(MessengerI18n.t("Nhật ký tin nhắn & Tin thu hồi", "Message & Unsent Log"))
                .setView(layout)
                .setPositiveButton(MessengerI18n.t("Sao chép", "Copy"), (d, w) -> {
                    copyText(activity, MessengerI18n.t("Nhật ký Messenger X0R", "Messenger X0R Log"), body.getText().toString());
                    Toast.makeText(activity, MessengerI18n.t("Đã sao chép nhật ký!", "Copied!"), Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton(MessengerI18n.t("Xóa sạch", "Clear"), (d, w) -> {
                    MessengerMessageLog.clear();
                    Toast.makeText(activity, MessengerI18n.t("Đã xóa nhật ký tin nhắn!", "Cleared!"), Toast.LENGTH_SHORT).show();
                    if (onReload != null) onReload.run();
                })
                .setNegativeButton(MessengerI18n.t("Đóng", "Close"), null)
                .create());
    }

    private static void showImportDialog(final Activity activity, final Runnable onReload) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(BG_VOID_MID);
        wrap.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));

        final EditText input = new EditText(activity);
        input.setHint(MessengerI18n.t("Dán chuỗi JSON sao lưu vào đây...", "{\"schema\":\"zaxor-messenger-settings\",...}"));
        input.setTextColor(TEXT_PRIMARY);
        input.setHintTextColor(TEXT_SECONDARY);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        input.setMinLines(4);
        input.setMaxLines(12);
        input.setVerticalScrollBarEnabled(true);
        input.setBackground(makeGlassCardDrawable(activity, BG_CARD, BORDER_GLASS, 10));
        input.setPadding(dp(activity, 10), dp(activity, 10), dp(activity, 10), dp(activity, 10));
        wrap.addView(input);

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

        showTrackedChildDialog(new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(MessengerI18n.t("Khôi phục cấu hình JSON", "Import Settings JSON"))
                .setView(wrap)
                .setPositiveButton(MessengerI18n.t("Áp dụng", "Apply"), (d, w) -> {
                    int n = MessengerSettings.importJson(input.getText().toString());
                    if (n >= 0) {
                        MessengerRuntime.refreshLocalizedUi(activity);
                        Toast.makeText(activity, MessengerI18n.t("Đã khôi phục " + n + " mục cấu hình!", "Imported " + n + " settings!"), Toast.LENGTH_SHORT).show();
                        onReload.run();
                    } else {
                        Toast.makeText(activity, MessengerI18n.t("Dữ liệu JSON không hợp lệ hoặc sai định dạng!", "Invalid JSON schema!"), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(MessengerI18n.t("Hủy", "Cancel"), null)
                .create());
    }

    private static void showDiagnosticLogsDialog(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        String logs = MessengerLogger.dump();
        if (logs.isEmpty()) {
            logs = MessengerI18n.t("(Trống — chưa có nhật ký chẩn đoán)", "(Empty — no diagnostic logs yet)");
        }
        final String finalLogs = logs;

        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(BG_VOID_MID);
        wrap.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));

        ScrollView sv = new ScrollView(activity);
        sv.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 340)));
        TextView body = new TextView(activity);
        body.setText(finalLogs);
        body.setTextColor(TEXT_PRIMARY);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        body.setTypeface(Typeface.MONOSPACE);
        body.setTextIsSelectable(true);
        sv.addView(body);
        wrap.addView(sv);

        showTrackedChildDialog(new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(MessengerI18n.t("Nhật ký chẩn đoán Messenger X0R", "Messenger X0R Diagnostics"))
                .setView(wrap)
                .setPositiveButton(MessengerI18n.t("Sao chép", "Copy"), (d, w) -> {
                    copyText(activity, MessengerI18n.t("Nhật ký chẩn đoán Messenger X0R", "Messenger X0R Diagnostics"), finalLogs);
                    Toast.makeText(activity, MessengerI18n.t("Đã sao chép nhật ký chẩn đoán!", "Copied diagnostic logs!"), Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton(MessengerI18n.t("Xóa sạch", "Clear"), (d, w) -> {
                    MessengerLogger.clear();
                    Toast.makeText(activity, MessengerI18n.t("Đã xóa nhật ký chẩn đoán!", "Diagnostic logs cleared!"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(MessengerI18n.t("Đóng", "Close"), null)
                .create());
    }

    private static void showHiddenWordsDialog(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(BG_VOID_MID);
        wrap.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));

        wrap.addView(makeDesc(activity, MessengerI18n.t(
                "Nhập các từ khóa cách nhau bằng dấu phẩy (ví dụ: quảng cáo, vay vốn). Tin nhắn chứa từ khóa này sẽ bị che thành [đã ẩn] và tắt thông báo.",
                "Enter comma-separated keywords. Matching messages are masked as [hidden] locally and their notifications are muted.")));

        final EditText input = new EditText(activity);
        input.setText(MessengerSettings.getHiddenWordsCsv());
        input.setHint(MessengerI18n.t("từ khóa 1, từ khóa 2...", "word1, word2..."));
        input.setTextColor(TEXT_PRIMARY);
        input.setHintTextColor(TEXT_SECONDARY);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        input.setMinLines(2);
        input.setBackground(makeGlassCardDrawable(activity, BG_CARD, BORDER_GLASS, 10));
        input.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(activity, 8);
        input.setLayoutParams(lp);
        wrap.addView(input);

        ScrollView sv = new ScrollView(activity);
        sv.addView(wrap);
        showTrackedChildDialog(new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(MessengerI18n.t("Từ khóa ẩn tin nhắn", "Hidden Message Keywords"))
                .setView(sv)
                .setPositiveButton(MessengerI18n.t("Lưu lại", "Save"), (d, w) -> {
                    MessengerSettings.setHiddenWordsCsv(input.getText().toString());
                    Toast.makeText(activity, MessengerI18n.t("Đã lưu danh sách từ khóa ẩn!", "Saved hidden keywords!"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(MessengerI18n.t("Hủy", "Cancel"), null)
                .create());
    }

    private static void showAutoReplyDialog(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(BG_VOID_MID);
        wrap.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));

        wrap.addView(makeDesc(activity, MessengerI18n.t(
                "Từ khóa kích hoạt (để trống = trả lời mọi tin nhắn):",
                "Trigger keywords (leave blank to match all messages):")));
        final EditText kwInput = new EditText(activity);
        kwInput.setText(MessengerSettings.getAutoReplyKeywordsCsv());
        kwInput.setHint(MessengerI18n.t("đang đâu, ngủ chưa, alo...", "busy, hello, urgent..."));
        kwInput.setTextColor(TEXT_PRIMARY);
        kwInput.setHintTextColor(TEXT_SECONDARY);
        kwInput.setSingleLine(true);
        kwInput.setBackground(makeGlassCardDrawable(activity, BG_CARD, BORDER_GLASS, 10));
        kwInput.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        wrap.addView(kwInput);

        TextView replyLbl = makeDesc(activity, MessengerI18n.t("Nội dung tự động trả lời:", "Auto-reply message text:"));
        replyLbl.setPadding(0, dp(activity, 10), 0, 0);
        wrap.addView(replyLbl);
        final EditText msgInput = new EditText(activity);
        msgInput.setText(MessengerSettings.getAutoReplyText());
        msgInput.setHint(MessengerI18n.t("Mình đang bận chút, lát nhắn lại nhé!", "Busy right now, will reply soon!"));
        msgInput.setTextColor(TEXT_PRIMARY);
        msgInput.setHintTextColor(TEXT_SECONDARY);
        msgInput.setMinLines(2);
        msgInput.setBackground(makeGlassCardDrawable(activity, BG_CARD, BORDER_GLASS, 10));
        msgInput.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        wrap.addView(msgInput);

        TextView cdLbl = makeDesc(activity, MessengerI18n.t(
                "Thời gian giãn cách mỗi đoạn chat (giây, mặc định 300):",
                "Per-chat cooldown (seconds, default 300):"));
        cdLbl.setPadding(0, dp(activity, 10), 0, 0);
        wrap.addView(cdLbl);
        final EditText cdInput = new EditText(activity);
        cdInput.setText(String.valueOf(MessengerSettings.getAutoReplyCooldownSec()));
        cdInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        cdInput.setTextColor(TEXT_PRIMARY);
        cdInput.setSingleLine(true);
        cdInput.setBackground(makeGlassCardDrawable(activity, BG_CARD, BORDER_GLASS, 10));
        cdInput.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        wrap.addView(cdInput);

        ScrollView sv = new ScrollView(activity);
        sv.addView(wrap);
        showTrackedChildDialog(new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(MessengerI18n.t("Cài đặt Tự động trả lời", "Auto Reply Rules"))
                .setView(sv)
                .setPositiveButton(MessengerI18n.t("Lưu lại", "Save"), (d, w) -> {
                    MessengerSettings.setAutoReplyKeywordsCsv(kwInput.getText().toString());
                    MessengerSettings.setAutoReplyText(msgInput.getText().toString());
                    try {
                        MessengerSettings.setAutoReplyCooldownSec(Integer.parseInt(cdInput.getText().toString().trim()));
                    } catch (Throwable ignored) {}
                    Toast.makeText(activity, MessengerI18n.t("Đã lưu quy tắc Tự động trả lời!", "Saved Auto Reply rules!"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(MessengerI18n.t("Hủy", "Cancel"), null)
                .create());
    }

    private static void showHomeHeaderDialog(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(BG_VOID_MID);
        wrap.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));

        wrap.addView(makeDesc(activity, MessengerI18n.t(
                "Nhập chữ hiển thị thay cho biểu trưng Messenger (để trống = giữ nguyên gốc):",
                "Enter custom header text replacing the Messenger wordmark (blank = keep stock):")));
        final EditText txtInput = new EditText(activity);
        txtInput.setText(MessengerSettings.getHomeHeaderText());
        txtInput.setHint(MessengerI18n.t("Ví dụ: Messenger X0R", "e.g., Messenger X0R"));
        txtInput.setTextColor(TEXT_PRIMARY);
        txtInput.setHintTextColor(TEXT_SECONDARY);
        txtInput.setSingleLine(true);
        txtInput.setBackground(makeGlassCardDrawable(activity, BG_CARD, BORDER_GLASS, 10));
        txtInput.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        wrap.addView(txtInput);

        final boolean[] centered = new boolean[]{MessengerSettings.isHomeHeaderCentered()};
        addSwitchRow(activity, null, wrap,
                MessengerI18n.t("Căn giữa tiêu đề", "Center header text"),
                MessengerI18n.t("Đưa dòng tiêu đề ra chính giữa thanh trên cùng.", "Centers the title horizontally."),
                centered[0],
                v -> centered[0] = v);

        ScrollView sv = new ScrollView(activity);
        sv.addView(wrap);
        showTrackedChildDialog(new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(MessengerI18n.t("Tiêu đề Trang chủ tùy chỉnh", "Custom Home Header"))
                .setView(sv)
                .setPositiveButton(MessengerI18n.t("Lưu lại", "Save"), (d, w) -> {
                    MessengerSettings.setHomeHeaderText(txtInput.getText().toString());
                    MessengerSettings.setHomeHeaderCentered(centered[0]);
                    Toast.makeText(activity, MessengerI18n.t("Đã lưu tiêu đề Trang chủ!", "Saved custom home header!"), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(MessengerI18n.t("Hủy", "Cancel"), null)
                .create());
    }

    private static void showWave3VaultDialog(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(BG_VOID_MID);
        wrap.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));

        final LinearLayout content = new LinearLayout(activity);
        content.setOrientation(LinearLayout.VERTICAL);
        ScrollView sv = new ScrollView(activity);
        sv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 340)));
        sv.addView(content);
        wrap.addView(sv);

        final Runnable[] refreshVault = new Runnable[1];
        refreshVault[0] = () -> {
            content.removeAllViews();
            SimpleDateFormat fmt = new SimpleDateFormat("HH:mm dd/MM", Locale.US);

            // 1. Hidden chats
            Map<String, String> hidden = MessengerInboxAndChatHelpers.snapshotHiddenChats();
            content.addView(makeTitle(activity, MessengerI18n.t("Đoạn chat đang ẩn (", "Hidden chats (") + hidden.size() + ")"));
            if (hidden.isEmpty()) {
                content.addView(makeDesc(activity, MessengerI18n.t("Chưa có đoạn chat nào đang bị ẩn.", "No hidden chats.")));
            } else {
                for (final Map.Entry<String, String> e : hidden.entrySet()) {
                    LinearLayout row = makeVaultItemRow(activity, e.getValue(),
                            MessengerI18n.t("Hiện lại", "Unhide"), () -> {
                                MessengerInboxAndChatHelpers.unhideChat(e.getKey());
                                refreshVault[0].run();
                            });
                    content.addView(row);
                }
            }

            addDivider(activity, content);

            // 2. Special contacts & activity events
            Map<String, String> special = MessengerPrivacyAndContactsHelpers.snapshotSpecialContacts();
            content.addView(makeTitle(activity, MessengerI18n.t("Liên hệ đặc biệt (", "Special Contacts (") + special.size() + ")"));
            if (special.isEmpty()) {
                content.addView(makeDesc(activity, MessengerI18n.t("Chưa theo dõi liên hệ đặc biệt nào.", "No tracked contacts.")));
            } else {
                for (final Map.Entry<String, String> e : special.entrySet()) {
                    LinearLayout row = makeVaultItemRow(activity, e.getValue(),
                            MessengerI18n.t("Bỏ theo dõi", "Untrack"), () -> {
                                MessengerPrivacyAndContactsHelpers.toggleSpecialContact(e.getKey(), e.getValue());
                                refreshVault[0].run();
                            });
                    content.addView(row);
                }
            }
            List<String> events = MessengerPrivacyAndContactsHelpers.snapshotSpecialEvents();
            if (!events.isEmpty()) {
                StringBuilder evSb = new StringBuilder();
                int cap = Math.min(events.size(), 25);
                for (int i = 0; i < cap; i++) {
                    if (i > 0) evSb.append("\n");
                    evSb.append(events.get(i));
                }
                TextView evTv = makeDesc(activity, evSb.toString());
                evTv.setTextIsSelectable(true);
                evTv.setPadding(0, dp(activity, 6), 0, dp(activity, 4));
                content.addView(evTv);

                Button clearEvBtn = makeAccentButton(activity,
                        MessengerI18n.t("Xóa nhật ký hoạt động liên hệ", "Clear Contact Activity Log"), BG_CHIP);
                clearEvBtn.setOnClickListener(v -> {
                    hapticTick(v);
                    MessengerPrivacyAndContactsHelpers.clearSpecialEvents();
                    refreshVault[0].run();
                });
                content.addView(clearEvBtn);
            }

            addDivider(activity, content);

            // 3. Scheduled messages
            List<JSONObject> sched = MessengerInboxAndChatHelpers.listScheduledMessages();
            content.addView(makeTitle(activity, MessengerI18n.t("Tin nhắn hẹn giờ (", "Scheduled Messages (") + sched.size() + ")"));
            if (sched.isEmpty()) {
                content.addView(makeDesc(activity, MessengerI18n.t("Không có tin nhắn hẹn giờ nào đang chờ.", "No pending scheduled messages.")));
            } else {
                for (final JSONObject o : sched) {
                    final String sid = o.optString("id", "");
                    String line = "[" + fmt.format(new Date(o.optLong("sendAt"))) + "] "
                            + o.optString("chatName") + ": " + o.optString("text");
                    LinearLayout row = makeVaultItemRow(activity, line,
                            MessengerI18n.t("Hủy", "Cancel"), () -> {
                                MessengerInboxAndChatHelpers.cancelScheduledMessage(activity, sid);
                                refreshVault[0].run();
                            });
                    content.addView(row);
                }
            }
            if (MessengerSettings.isApplied(MessengerPatchFeature.SEARCH_SAVED_MESSAGES)) {
                addDivider(activity, content);
                Button localSearchBtn = makeAccentButton(activity,
                        MessengerI18n.t("🔍 Mở tìm kiếm tin nhắn đã lưu cục bộ", "🔍 Open Offline Saved Message Search"), BG_CHIP);
                localSearchBtn.setOnClickListener(v -> {
                    hapticTick(v);
                    try {
                        activity.startActivity(new android.content.Intent(activity, MessengerLocalSearchActivity.class));
                    } catch (Throwable ignored) {}
                });
                content.addView(localSearchBtn);
            }
        };
        refreshVault[0].run();

        showTrackedChildDialog(new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog)
                .setTitle(MessengerI18n.t("Kho quản lý Đoạn chat & Liên hệ", "Chats, Contacts & Schedule Vault"))
                .setView(wrap)
                .setNegativeButton(MessengerI18n.t("Đóng", "Close"), null)
                .create());
    }

    private static LinearLayout makeVaultItemRow(Context ctx, String label, String actionText, final Runnable onAction) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 5), 0, dp(ctx, 5));

        TextView tv = makeDesc(ctx, label);
        tv.setTextColor(TEXT_PRIMARY);
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        Button btn = makeChipButton(ctx, actionText);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.leftMargin = dp(ctx, 8);
        btn.setLayoutParams(lp);
        attachSpringTouch(btn);
        btn.setOnClickListener(v -> {
            hapticTick(v);
            onAction.run();
        });
        row.addView(btn);
        return row;
    }

    // ── Tactile Animation & Styling Helpers ─────────────────────────────────

    private static void addPresetChip(Context ctx, LinearLayout row, String label, final String preset, final Runnable onReload) {
        Button b = makeChipButton(ctx, label);
        b.setBackground(makeGlassCardDrawable(ctx, 0xFF1A2542, BORDER_ACCENT, 16));
        b.setPadding(dp(ctx, 11), dp(ctx, 7), dp(ctx, 11), dp(ctx, 7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(ctx, 8);
        lp.topMargin = dp(ctx, 6);
        b.setLayoutParams(lp);
        attachSpringTouch(b);
        b.setOnClickListener(v -> {
            hapticTick(v);
            MessengerSettings.applyQuickPreset(preset);
            Toast.makeText(ctx, MessengerI18n.t("Đã áp dụng cấu hình: " + label, "Applied preset: " + label), Toast.LENGTH_SHORT).show();
            onReload.run();
        });
        row.addView(b);
    }

    private static void addChoiceChip(Context ctx, LinearLayout row, String label, boolean selected, final Runnable onClick) {
        Button chip = makeChipButton(ctx, label);
        if (selected) {
            chip.setBackground(makeAccentGradient(ctx, ACCENT_BLUE, ACCENT_CYAN, 10));
            chip.setTextColor(Color.WHITE);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(ctx, 8);
        lp.topMargin = dp(ctx, 6);
        chip.setLayoutParams(lp);
        attachSpringTouch(chip);
        chip.setOnClickListener(v -> {
            hapticTick(v);
            onClick.run();
        });
        row.addView(chip);
    }

    private static void attachSpringTouch(final View v) {
        v.setOnTouchListener((view, ev) -> {
            if (ev == null) return false;
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90L).setInterpolator(EASE_OUT_EXPO).start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(150L).setInterpolator(EASE_SPRING).start();
            }
            return false;
        });
    }

    private static void pulseView(DialogAnimTracker tracker, View v, float peakScale) {
        if (v == null) return;
        AnimatorSet set = new AnimatorSet();
        set.playSequentially(
                ObjectAnimator.ofFloat(v, View.SCALE_X, 1f, peakScale).setDuration(95L),
                ObjectAnimator.ofFloat(v, View.SCALE_X, peakScale, 1f).setDuration(140L)
        );
        AnimatorSet setY = new AnimatorSet();
        setY.playSequentially(
                ObjectAnimator.ofFloat(v, View.SCALE_Y, 1f, peakScale).setDuration(95L),
                ObjectAnimator.ofFloat(v, View.SCALE_Y, peakScale, 1f).setDuration(140L)
        );
        AnimatorSet both = new AnimatorSet();
        both.playTogether(set, setY);
        both.setInterpolator(EASE_OUT_EXPO);
        if (tracker != null) tracker.start(both, false); else both.start();
    }

    private static void animateChevron(DialogAnimTracker tracker, View chevron, float fromDeg, float toDeg) {
        ObjectAnimator rot = ObjectAnimator.ofFloat(chevron, View.ROTATION, fromDeg, toDeg);
        rot.setDuration(200L);
        rot.setInterpolator(EASE_OUT_EXPO);
        if (tracker != null) tracker.start(rot, true); else rot.start();
    }

    private static void animateCrossfade(DialogAnimTracker tracker, View target) {
        target.setAlpha(0f);
        target.setTranslationY(dp(target.getContext(), 8));
        AnimatorSet set = new AnimatorSet();
        set.playTogether(
                ObjectAnimator.ofFloat(target, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(target, View.TRANSLATION_Y, dp(target.getContext(), 8), 0f)
        );
        set.setDuration(170L);
        set.setInterpolator(EASE_OUT_EXPO);
        if (tracker != null) tracker.start(set, true); else set.start();
    }

    private static void flashRowHighlight(DialogAnimTracker tracker, final View row, boolean turnedOn) {
        if (row == null) return;
        final int peak = turnedOn ? 0x260A66FF : 0x1694A3B8;
        ValueAnimator va = ValueAnimator.ofFloat(1f, 0f);
        va.setDuration(260L);
        va.setInterpolator(EASE_OUT_EXPO);
        va.addUpdateListener(a -> {
            float f = (Float) a.getAnimatedValue();
            int alpha = Math.round(((peak >>> 24) & 0xFF) * f);
            row.setBackgroundColor((alpha << 24) | (peak & 0x00FFFFFF));
        });
        if (tracker != null) tracker.start(va, true); else va.start();
    }

    private static void hapticTick(View v) {
        if (v == null) return;
        try {
            v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        } catch (Throwable ignored) {}
    }

    private static int sectionAccentColor(MessengerPatchFeature.Section s) {
        switch (s) {
            case SETUP: return 0xFF38BDF8;
            case PRIVACY: return 0xFF10B981;
            case ADS_AI: return 0xFFF43F5E;
            case DECLUTTER: return 0xFFF59E0B;
            case MEDIA: return 0xFFA855F7;
            case CONVERSATIONS: return 0xFF0A66FF;
            case APPEARANCE: return 0xFFEC4899;
            case TRACKING: return 0xFF14B8A6;
            default: return ACCENT_BLUE;
        }
    }

    private static void copyText(Context ctx, String label, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(label, text));
        } catch (Throwable ignored) {}
    }

    private static void addSwitchRow(
            Context ctx,
            final DialogAnimTracker tracker,
            LinearLayout parent,
            String title,
            String desc,
            boolean checked,
            final OnToggle onToggle
    ) {
        final LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 4), dp(ctx, 7), dp(ctx, 4), dp(ctx, 7));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        textCol.addView(makeTitle(ctx, title));
        textCol.addView(makeDesc(ctx, desc));
        row.addView(textCol);

        final Switch sw = new Switch(ctx);
        sw.setShowText(false);
        sw.setTextOn("");
        sw.setTextOff("");
        sw.setContentDescription(title);
        sw.setThumbDrawable(makePremiumSwitchThumb(ctx));
        sw.setTrackDrawable(makePremiumSwitchTrack(ctx));
        sw.setSwitchMinWidth(dp(ctx, 50));
        sw.setMinWidth(dp(ctx, 50));
        sw.setMinHeight(dp(ctx, 28));
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            hapticTick(buttonView);
            flashRowHighlight(tracker, row, isChecked);
            onToggle.onChanged(isChecked);
        });
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swLp.leftMargin = dp(ctx, 12);
        sw.setLayoutParams(swLp);
        row.addView(sw);
        row.setClickable(true);
        row.setOnTouchListener((view, ev) -> {
            if (ev == null) return false;
            int a = ev.getActionMasked();
            if (a == MotionEvent.ACTION_DOWN) {
                view.animate().scaleX(0.985f).scaleY(0.985f).setDuration(80L).start();
            } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                view.animate().scaleX(1f).scaleY(1f).setDuration(140L).setInterpolator(EASE_SPRING).start();
            }
            return false;
        });
        row.setOnClickListener(v -> sw.toggle());
        parent.addView(row);
    }

    private static Drawable makePremiumSwitchThumb(Context ctx) {
        int size = dp(ctx, 22);
        GradientDrawable shadow = new GradientDrawable();
        shadow.setShape(GradientDrawable.OVAL);
        shadow.setColor(0x44000000);
        shadow.setSize(size + dp(ctx, 2), size + dp(ctx, 2));

        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setColor(0xFFFFFFFF);
        thumb.setSize(size, size);
        thumb.setStroke(dp(ctx, 2), Color.TRANSPARENT);

        LayerDrawable ld = new LayerDrawable(new Drawable[]{shadow, thumb});
        ld.setLayerInset(1, dp(ctx, 1), 0, dp(ctx, 1), dp(ctx, 2));
        return ld;
    }

    private static StateListDrawable makePremiumSwitchTrack(Context ctx) {
        int w = dp(ctx, 50);
        int h = dp(ctx, 28);
        int r = dp(ctx, 14);

        GradientDrawable on = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, new int[]{ACCENT_BLUE, ACCENT_CYAN});
        on.setShape(GradientDrawable.RECTANGLE);
        on.setCornerRadius(r);
        on.setStroke(dp(ctx, 1), 0x667DD3FC);
        on.setSize(w, h);

        GradientDrawable off = new GradientDrawable();
        off.setShape(GradientDrawable.RECTANGLE);
        off.setCornerRadius(r);
        off.setColor(0xFF283349);
        off.setStroke(dp(ctx, 1), 0x26FFFFFF);
        off.setSize(w, h);

        StateListDrawable track = new StateListDrawable();
        track.addState(new int[]{android.R.attr.state_checked}, on);
        track.addState(new int[]{}, off);
        return track;
    }

    private static void addBadgeRow(Context ctx, LinearLayout parent, String title, String desc, String badgeText) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(ctx, 4), dp(ctx, 7), dp(ctx, 4), dp(ctx, 7));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        textCol.addView(makeTitle(ctx, title));
        textCol.addView(makeDesc(ctx, desc));
        row.addView(textCol);

        TextView badge = new TextView(ctx);
        badge.setText(badgeText);
        badge.setTextColor(Color.WHITE);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setBackground(makeAccentGradient(ctx, ACCENT_BLUE, ACCENT_EMERALD, 8));
        badge.setPadding(dp(ctx, 9), dp(ctx, 4), dp(ctx, 9), dp(ctx, 4));
        row.addView(badge);
        parent.addView(row);
    }

    private interface OnToggle {
        void onChanged(boolean checked);
    }

    private static LinearLayout makeCard(Context ctx, int bgColor, int strokeColor) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(makeGlassCardDrawable(ctx, bgColor, strokeColor, 16));
        if (Build.VERSION.SDK_INT >= 21) card.setElevation(dp(ctx, 3));
        int p = dp(ctx, 12);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 10);
        card.setLayoutParams(lp);
        return card;
    }

    private static void addDivider(Context ctx, LinearLayout parent) {
        View v = new View(ctx);
        v.setBackgroundColor(0x18FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        lp.topMargin = dp(ctx, 5);
        lp.bottomMargin = dp(ctx, 5);
        v.setLayoutParams(lp);
        parent.addView(v);
    }

    private static TextView makeTitle(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(TEXT_PRIMARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.8f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private static TextView makeDesc(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(TEXT_SECONDARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.8f);
        return tv;
    }

    private static Button makeChipButton(Context ctx, String text) {
        Button b = new Button(ctx);
        b.setText(text);
        b.setTextColor(TEXT_PRIMARY);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setAllCaps(false);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 10), dp(ctx, 6));
        b.setBackground(makeGlassCardDrawable(ctx, BG_CHIP, BORDER_GLASS, 10));
        return b;
    }

    private static Button makeAccentButton(Context ctx, String text, int color) {
        Button b = makeChipButton(ctx, text);
        b.setBackground(makeGlassCardDrawable(ctx, color, color == ACCENT_DANGER ? 0x66FCA5A5 : BORDER_GLASS, 12));
        b.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 6);
        b.setLayoutParams(lp);
        attachSpringTouch(b);
        return b;
    }

    private static Button makeGradientAccentButton(Context ctx, String text, int cStart, int cEnd) {
        Button b = makeChipButton(ctx, text);
        b.setBackground(makeAccentGradient(ctx, cStart, cEnd, 12));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setPadding(dp(ctx, 12), dp(ctx, 11), dp(ctx, 12), dp(ctx, 11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 6);
        b.setLayoutParams(lp);
        attachSpringTouch(b);
        return b;
    }

    private static GradientDrawable makeAuroraBackdrop(Context ctx) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{BG_VOID_TOP, BG_VOID_MID, BG_VOID_BOT});
        d.setCornerRadius(dp(ctx, 18));
        d.setStroke(dp(ctx, 1), BORDER_ACCENT);
        return d;
    }

    private static GradientDrawable makeGlassCardDrawable(Context ctx, int fill, int stroke, int radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(ctx, radiusDp));
        d.setStroke(dp(ctx, 1), stroke);
        return d;
    }

    private static GradientDrawable makeAccentGradient(Context ctx, int cStart, int cEnd, int radiusDp) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT, new int[]{cStart, cEnd});
        d.setCornerRadius(dp(ctx, radiusDp));
        return d;
    }

    private static String langLabel() {
        String l = MessengerSettings.getLanguage();
        if ("vi".equalsIgnoreCase(l)) return "Tiếng Việt";
        if ("en".equalsIgnoreCase(l)) return "English";
        return MessengerI18n.t("Tự động", "Auto");
    }

    private static int dp(Context ctx, int dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }
}
