package app.zaxor.extension.messenger;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Programmatic bilingual (Vietnamese / English) Control Hub for Zaxor Messenger X0R patches.
 * Zero XML resources -> zero Resources$NotFoundException risk on any Messenger version.
 */
@SuppressWarnings("unused")
public final class MessengerSettingsDialog {
    private static final int BG_DARK = 0xFF0E1117;
    private static final int BG_CARD = 0xFF171C26;
    private static final int BG_CHIP = 0xFF232B3A;
    private static final int ACCENT_BLUE = 0xFF0A66FF;
    private static final int ACCENT_WARN = 0xFFE67E22;
    private static final int ACCENT_DANGER = 0xFFD93025;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFAAB4C4;
    private static volatile java.lang.ref.WeakReference<AlertDialog> activeChildDialog =
            new java.lang.ref.WeakReference<>(null);

    private MessengerSettingsDialog() {}

    static void dismissActiveChildDialog() {
        AlertDialog child = activeChildDialog.get();
        activeChildDialog = new java.lang.ref.WeakReference<>(null);
        if (child != null) {
            try {
                if (child.isShowing()) child.dismiss();
            } catch (Throwable ignored) {}
        }
    }

    private static java.lang.ref.WeakReference<AlertDialog> activeMainDialog;
    private static java.lang.ref.WeakReference<Activity> activeMainOwner;

    public static void dismissForActivity(Activity activity) {
        if (activity == null) return;
        Activity owner = activeMainOwner != null ? activeMainOwner.get() : null;
        if (owner == activity) {
            dismissActiveChildDialog();
            AlertDialog main = activeMainDialog != null ? activeMainDialog.get() : null;
            if (main != null && main.isShowing()) {
                try {
                    main.dismiss();
                } catch (Throwable ignored) {}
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
        // Prevent stacked duplicate Settings dialogs on rapid taps
        AlertDialog prior = activeMainDialog != null ? activeMainDialog.get() : null;
        if (prior != null && prior.isShowing()) {
            try {
                prior.dismiss();
            } catch (Throwable ignored) {}
        }
        MessengerSettings.init(activity);
        final Context ctx = activity;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_DARK);
        int pad = dp(ctx, 16);
        root.setPadding(pad, dp(ctx, 14), pad, pad);

        // ── Header ──────────────────────────────────────────────────────────
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(ctx);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleTv = new TextView(ctx);
        titleTv.setText("Messenger X0R");
        titleTv.setTextColor(TEXT_PRIMARY);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(titleTv);

        final TextView subTv = new TextView(ctx);
        subTv.setText("v" + BuildConfig.BUNDLE_VERSION + " • "
                + MessengerSettings.getAppliedCount() + " "
                + MessengerI18n.t("bản vá đã cài", "patches applied"));
        subTv.setTextColor(TEXT_SECONDARY);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        titleCol.addView(subTv);

        header.addView(titleCol);

        final Button langBtn = makeChipButton(ctx, langLabel());
        header.addView(langBtn);

        final Button closeBtn = makeChipButton(ctx, "✕");
        closeBtn.setContentDescription(MessengerI18n.t("Đóng", "Close"));
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        closeLp.leftMargin = dp(ctx, 8);
        closeBtn.setLayoutParams(closeLp);
        header.addView(closeBtn);
        root.addView(header);

        // ── Live Search Box ─────────────────────────────────────────────────
        final EditText searchEt = new EditText(ctx);
        searchEt.setHint(MessengerI18n.t("Tìm tính năng (không dấu vẫn khớp)...", "Search features..."));
        searchEt.setHintTextColor(TEXT_SECONDARY);
        searchEt.setTextColor(TEXT_PRIMARY);
        searchEt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        searchEt.setSingleLine(true);
        searchEt.setBackground(roundedRect(BG_CARD, dp(ctx, 10)));
        searchEt.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.topMargin = dp(ctx, 10);
        searchEt.setLayoutParams(searchLp);
        root.addView(searchEt);

        // ── Scrollable Body ─────────────────────────────────────────────────
        final ScrollView scroll = new ScrollView(ctx);
        scroll.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        scroll.setFocusableInTouchMode(true);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(ctx, 10);
        scroll.setLayoutParams(scrollLp);

        final LinearLayout listContainer = new LinearLayout(ctx);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        root.addView(scroll);

        final AlertDialog dialog = new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog)
                .setView(root)
                .create();
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setOnDismissListener(d -> {
            dismissActiveChildDialog();
            AlertDialog curMain = activeMainDialog != null ? activeMainDialog.get() : null;
            if (curMain == dialog) {
                activeMainDialog = null;
                activeMainOwner = null;
            }
            Activity cur = MessengerRuntime.getCurrentActivity();
            if (cur != null) {
                MessengerRuntime.applyActivityPolicies(cur);
                if (cur.getClass().getName().endsWith(".MainActivity")) {
                    MessengerRuntime.attachQuickPill(cur);
                    MessengerGlassTabBar.applyOrRestore(cur);
                }
            }
            if (onDismissCallback != null) onDismissCallback.run();
        });

        final Runnable[] rebuildRef = new Runnable[1];
        rebuildRef[0] = () -> {
            subTv.setText("v" + BuildConfig.BUNDLE_VERSION + " • "
                    + MessengerSettings.getAppliedCount() + " "
                    + MessengerI18n.t("bản vá đã cài", "patches applied"));
            langBtn.setText(langLabel());
            closeBtn.setContentDescription(MessengerI18n.t("Đóng", "Close"));
            searchEt.setHint(MessengerI18n.t("Tìm tính năng (không dấu vẫn khớp)...", "Search features..."));
            populateBody(activity, listContainer, searchEt.getText().toString(), rebuildRef[0]);
        };

        langBtn.setOnClickListener(v -> {
            String cur = MessengerSettings.getLanguage();
            String next = "auto".equals(cur) ? "vi" : "vi".equals(cur) ? "en" : "auto";
            MessengerSettings.setLanguage(next);
            MessengerRuntime.refreshLocalizedUi(activity);
            rebuildRef[0].run();
        });
        closeBtn.setOnClickListener(v -> dialog.dismiss());

        searchEt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                populateBody(activity, listContainer, s == null ? "" : s.toString(), rebuildRef[0]);
            }
        });

        rebuildRef[0].run();
        activeMainDialog = new java.lang.ref.WeakReference<>(dialog);
        activeMainOwner = new java.lang.ref.WeakReference<>(activity);
        dialog.show();
        scroll.post(() -> scroll.scrollTo(0, 0));
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawable(roundedRect(BG_DARK, dp(ctx, 14)));
        }
        return dialog;
    }

    private static void populateBody(
            final Activity activity,
            final LinearLayout container,
            final String query,
            final Runnable onReload
    ) {
        container.removeAllViews();
        final Context ctx = activity;
        final String needle = MessengerI18n.fold(query);

        // CrashGuard Safe Mode Banner (if triggered)
        if (MessengerLogger.isSafeMode()) {
            LinearLayout card = makeCard(ctx, 0xFF3B1A1A);
            TextView tv = makeTitle(ctx, MessengerI18n.t(
                    "⚠ Chế độ An toàn CrashGuard đang bật",
                    "⚠ CrashGuard Safe Mode Active"));
            TextView desc = makeDesc(ctx, MessengerI18n.t(
                    "Phát hiện lỗi khởi động liên tiếp. Mọi bản vá tùy chọn đang tạm ngưng để giữ ứng dụng chạy ổn định.",
                    "Repeated startup crashes detected. Optional patches are paused to keep Messenger stable."));
            card.addView(tv);
            card.addView(desc);
            Button clearBtn = makeAccentButton(ctx, MessengerI18n.t("Tắt Chế độ An toàn", "Exit Safe Mode"), ACCENT_WARN);
            clearBtn.setOnClickListener(v -> {
                MessengerLogger.clearSafeMode(ctx);
                onReload.run();
            });
            card.addView(clearBtn);
            container.addView(card);
        }

        if (needle.isEmpty()) {
            // Top Controls Card (Master Pause + Quick Pill + Message Log Viewer + Notes + Quicksnap Auto-Save)
            LinearLayout topCard = makeCard(ctx, BG_CARD);
            addSwitchRow(ctx, topCard,
                    MessengerI18n.t("Tạm dừng toàn bộ bản vá", "Master Pause (Stock Behavior)"),
                    MessengerI18n.t("Trả Messenger về trạng thái gốc ngay lập tức mà không làm mất cấu hình.",
                            "Instantly restores stock behavior without losing your preferences."),
                    MessengerSettings.isMasterPausedFlag(),
                    checked -> {
                        MessengerSettings.setPaused(checked);
                        onReload.run();
                    });

            addDivider(ctx, topCard);

            addSwitchRow(ctx, topCard,
                    MessengerI18n.t("Hiện nút nổi ⚙ X0R trên màn hình chính", "Show compact ⚙ X0R quick pill"),
                    MessengerI18n.t("Nút mở nhanh ở góc trên phải màn hình Đoạn chat.",
                            "Compact 1-tap button on the top-right of the Chats screen."),
                    MessengerSettings.isQuickPillEnabled(),
                    checked -> MessengerSettings.setQuickPillEnabled(checked));

            if (MessengerSettings.isApplied(MessengerPatchFeature.MESSAGE_LOG)
                    || MessengerSettings.isApplied(MessengerPatchFeature.KEEP_UNSENT_MESSAGES)) {
                addDivider(ctx, topCard);
                Button logBtn = makeAccentButton(ctx,
                        MessengerI18n.t("📜 Mở Nhật ký tin nhắn & Tin thu hồi (", "📜 Open Message & Unsent Log (")
                                + MessengerMessageLog.size() + ")",
                        ACCENT_BLUE);
                logBtn.setOnClickListener(v -> showMessageLogDialog(activity, onReload));
                topCard.addView(logBtn);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.WRITE_LONGER_NOTES)) {
                addDivider(ctx, topCard);
                TextView noteHdr = makeDesc(ctx, MessengerI18n.t(
                        "Giới hạn ký tự Ghi chú:", "Notes character limit:"));
                topCard.addView(noteHdr);
                HorizontalScrollView hsv = new HorizontalScrollView(ctx);
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                int curLimit = MessengerSettings.getNoteCharLimit();
                for (final int opt : new int[]{60, 120, 250, 500}) {
                    Button chip = makeChipButton(ctx, opt + " " + MessengerI18n.t("ký tự", "chars"));
                    if (opt == curLimit) {
                        chip.setBackground(roundedRect(ACCENT_BLUE, dp(ctx, 8)));
                    }
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.rightMargin = dp(ctx, 8);
                    lp.topMargin = dp(ctx, 6);
                    chip.setLayoutParams(lp);
                    chip.setOnClickListener(v -> {
                        MessengerSettings.setNoteCharLimit(opt);
                        onReload.run();
                    });
                    row.addView(chip);
                }
                hsv.addView(row);
                topCard.addView(hsv);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.SAVE_QUICKSNAP_VIEWONCE)) {
                addDivider(ctx, topCard);
                addSwitchRow(ctx, topCard,
                        MessengerI18n.t("Tự động lưu Quicksnap khi mở xem", "Auto-save Quicksnap on view"),
                        MessengerI18n.t("Tự động lưu ảnh/video Quicksnap mới mở vào thư viện MessengerX0R/Quicksnap (chống lưu trùng).",
                                "Automatically saves each newly viewed Quicksnap to MessengerX0R/Quicksnap (deduplicated)."),
                        MessengerSettings.isQuicksnapAutoSaveEnabled(),
                        checked -> MessengerSettings.setQuicksnapAutoSaveEnabled(checked));
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.ENABLE_CHAT_HEADS_SPLIT)) {
                addDivider(ctx, topCard);
                TextView bubHdr = makeDesc(ctx, MessengerI18n.t(
                        "Chế độ Bong bóng nổi:", "Floating chat mode:"));
                topCard.addView(bubHdr);
                HorizontalScrollView hsvBub = new HorizontalScrollView(ctx);
                LinearLayout bubRow = new LinearLayout(ctx);
                bubRow.setOrientation(LinearLayout.HORIZONTAL);
                String curMode = MessengerSettings.getBubblesMode();
                String[][] modes = {
                        {"chat_heads", MessengerI18n.t("Bong bóng chat", "Chat Heads")},
                        {"bubbles", MessengerI18n.t("Bong bóng Android", "Android Bubbles")},
                        {"stock", MessengerI18n.t("Mặc định gốc", "Stock")}
                };
                for (final String[] m : modes) {
                    Button chip = makeChipButton(ctx, m[1]);
                    if (m[0].equals(curMode)) {
                        chip.setBackground(roundedRect(ACCENT_BLUE, dp(ctx, 8)));
                    }
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.rightMargin = dp(ctx, 8);
                    lp.topMargin = dp(ctx, 6);
                    chip.setLayoutParams(lp);
                    chip.setOnClickListener(v -> {
                        MessengerSettings.setBubblesMode(m[0]);
                        onReload.run();
                    });
                    bubRow.addView(chip);
                }
                hsvBub.addView(bubRow);
                topCard.addView(hsvBub);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.SCREEN_REFRESH_RATE)) {
                addDivider(ctx, topCard);
                TextView hzHdr = makeDesc(ctx, MessengerI18n.t(
                        "Tần số quét màn hình:", "Display refresh rate:"));
                topCard.addView(hzHdr);
                HorizontalScrollView hsvHz = new HorizontalScrollView(ctx);
                LinearLayout hzRow = new LinearLayout(ctx);
                hzRow.setOrientation(LinearLayout.HORIZONTAL);
                int curHz = MessengerSettings.getRefreshRateHz();
                int[] hzOpts = {-1, 120, 90, 60, 0};
                for (final int hz : hzOpts) {
                    String lbl = hz < 0 ? MessengerI18n.t("Tối đa", "Max")
                            : hz == 0 ? MessengerI18n.t("Mặc định", "System")
                            : hz + "Hz";
                    Button chip = makeChipButton(ctx, lbl);
                    if (hz == curHz) {
                        chip.setBackground(roundedRect(ACCENT_BLUE, dp(ctx, 8)));
                    }
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.rightMargin = dp(ctx, 8);
                    lp.topMargin = dp(ctx, 6);
                    chip.setLayoutParams(lp);
                    chip.setOnClickListener(v -> {
                        MessengerSettings.setRefreshRateHz(hz);
                        onReload.run();
                    });
                    hzRow.addView(chip);
                }
                hsvHz.addView(hzRow);
                topCard.addView(hsvHz);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.THIN_STORY_RINGS)) {
                addDivider(ctx, topCard);
                TextView ringHdr = makeDesc(ctx, MessengerI18n.t(
                        "Độ mảnh vòng viền Tin:", "Story ring thickness:"));
                topCard.addView(ringHdr);
                HorizontalScrollView hsvRing = new HorizontalScrollView(ctx);
                LinearLayout ringRow = new LinearLayout(ctx);
                ringRow.setOrientation(LinearLayout.HORIZONTAL);
                int curPct = MessengerSettings.getStoryRingPct();
                for (final int pct : new int[]{40, 55, 75}) {
                    Button chip = makeChipButton(ctx, pct + "%");
                    if (pct == curPct) {
                        chip.setBackground(roundedRect(ACCENT_BLUE, dp(ctx, 8)));
                    }
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                    lp.rightMargin = dp(ctx, 8);
                    lp.topMargin = dp(ctx, 6);
                    chip.setLayoutParams(lp);
                    chip.setOnClickListener(v -> {
                        MessengerSettings.setStoryRingPct(pct);
                        onReload.run();
                    });
                    ringRow.addView(chip);
                }
                hsvRing.addView(ringRow);
                topCard.addView(hsvRing);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.SHOW_HIDDEN_TABS)) {
                addDivider(ctx, topCard);
                TextView tabHdr = makeDesc(ctx, MessengerI18n.t(
                        "Chọn mục cần khôi phục (khi bật Khôi phục mục ẩn):",
                        "Tabs to restore (when Show hidden tabs is ON):"));
                topCard.addView(tabHdr);
                HorizontalScrollView hsvTab = new HorizontalScrollView(ctx);
                LinearLayout tabRow = new LinearLayout(ctx);
                tabRow.setOrientation(LinearLayout.HORIZONTAL);
                addToggleChip(ctx, tabRow, MessengerI18n.t("Menu", "Menu"),
                        MessengerSettings.isShowTabMenu(), () -> {
                            MessengerSettings.setShowTabMenu(!MessengerSettings.isShowTabMenu());
                            onReload.run();
                        });
                addToggleChip(ctx, tabRow, MessengerI18n.t("Cài đặt", "Settings"),
                        MessengerSettings.isShowTabSettings(), () -> {
                            MessengerSettings.setShowTabSettings(!MessengerSettings.isShowTabSettings());
                            onReload.run();
                        });
                addToggleChip(ctx, tabRow, "Instants",
                        MessengerSettings.isShowTabInstants(), () -> {
                            MessengerSettings.setShowTabInstants(!MessengerSettings.isShowTabInstants());
                            onReload.run();
                        });
                addToggleChip(ctx, tabRow, MessengerI18n.t("Danh bạ", "People"),
                        MessengerSettings.isShowTabPeople(), () -> {
                            MessengerSettings.setShowTabPeople(!MessengerSettings.isShowTabPeople());
                            onReload.run();
                        });
                hsvTab.addView(tabRow);
                topCard.addView(hsvTab);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.HIDE_KEYWORD_MESSAGES)) {
                addDivider(ctx, topCard);
                Button kwBtn = makeAccentButton(ctx,
                        MessengerI18n.t("🔇 Cài đặt từ khóa ẩn tin nhắn", "🔇 Configure Hidden Words"),
                        BG_CHIP);
                kwBtn.setOnClickListener(v -> showHiddenWordsDialog(activity));
                topCard.addView(kwBtn);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.AUTO_REPLY)) {
                addDivider(ctx, topCard);
                Button arBtn = makeAccentButton(ctx,
                        MessengerI18n.t("💬 Cài đặt Tự động trả lời", "💬 Configure Auto Reply"),
                        BG_CHIP);
                arBtn.setOnClickListener(v -> showAutoReplyDialog(activity));
                topCard.addView(arBtn);
            }

            if (MessengerSettings.isApplied(MessengerPatchFeature.CUSTOM_HOME_HEADER)) {
                addDivider(ctx, topCard);
                Button hdrBtn = makeAccentButton(ctx,
                        MessengerI18n.t("✏ Tùy chỉnh chữ Tiêu đề Trang chủ", "✏ Configure Custom Home Header"),
                        BG_CHIP);
                hdrBtn.setOnClickListener(v -> showHomeHeaderDialog(activity));
                topCard.addView(hdrBtn);
            }
            container.addView(topCard);
        }

        // Categorized Applied Features
        int rendered = 0;
        for (MessengerPatchFeature.Section section : MessengerPatchFeature.Section.values()) {
            List<MessengerPatchFeature> items = new ArrayList<>();
            for (MessengerPatchFeature f : MessengerPatchFeature.values()) {
                if (f.section != section) continue;
                if (!MessengerSettings.isApplied(f)) continue;
                if (!needle.isEmpty()) {
                    String hay = MessengerI18n.fold(f.titleVi + " " + f.titleEn + " " + f.descVi + " " + f.descEn + " " + f.id);
                    if (!hay.contains(needle)) continue;
                }
                items.add(f);
            }
            if (items.isEmpty()) continue;

            TextView secTv = new TextView(ctx);
            secTv.setText(MessengerI18n.t(section.titleVi, section.titleEn).toUpperCase());
            secTv.setTextColor(ACCENT_BLUE);
            secTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            secTv.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            secLp.topMargin = dp(ctx, 14);
            secLp.bottomMargin = dp(ctx, 6);
            secTv.setLayoutParams(secLp);
            container.addView(secTv);

            LinearLayout secCard = makeCard(ctx, BG_CARD);
            for (int i = 0; i < items.size(); i++) {
                final MessengerPatchFeature f = items.get(i);
                if (i > 0) addDivider(ctx, secCard);
                String title = MessengerI18n.t(f.titleVi, f.titleEn)
                        + (f.restartRequired ? "  [" + MessengerI18n.t("Khởi động lại", "Restart") + "]" : "");
                String desc = MessengerI18n.t(f.descVi, f.descEn);
                if (f.isToggleable()) {
                    addSwitchRow(ctx, secCard, title, desc, MessengerSettings.getFeatureEnabled(f), checked -> {
                        boolean conflictDisabledOther =
                                (checked && f == MessengerPatchFeature.SECURE_CHAT
                                        && MessengerSettings.isApplied(MessengerPatchFeature.ALLOW_SCREENSHOTS)
                                        && MessengerSettings.getFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS))
                                || (checked && f == MessengerPatchFeature.ALLOW_SCREENSHOTS
                                        && MessengerSettings.isApplied(MessengerPatchFeature.SECURE_CHAT)
                                        && MessengerSettings.getFeatureEnabled(MessengerPatchFeature.SECURE_CHAT));
                        MessengerSettings.setFeatureEnabled(f, checked);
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
        }

        if (rendered == 0 && !needle.isEmpty()) {
            TextView empty = makeDesc(ctx, MessengerI18n.t(
                    "Không tìm thấy tính năng phù hợp.", "No matching features found."));
            empty.setPadding(dp(ctx, 8), dp(ctx, 16), dp(ctx, 8), dp(ctx, 16));
            container.addView(empty);
        }

        // Bottom Backup, Diagnostic Logs & Reset Card
        if (needle.isEmpty()) {
            TextView toolsHdr = new TextView(ctx);
            toolsHdr.setText(MessengerI18n.t("SAO LƯU, NHẬT KÝ & ĐẶT LẠI", "BACKUP, DIAGNOSTICS & RESET"));
            toolsHdr.setTextColor(ACCENT_BLUE);
            toolsHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            toolsHdr.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams hdrLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            hdrLp.topMargin = dp(ctx, 14);
            hdrLp.bottomMargin = dp(ctx, 6);
            toolsHdr.setLayoutParams(hdrLp);
            container.addView(toolsHdr);

            LinearLayout toolsCard = makeCard(ctx, BG_CARD);
            Button exportBtn = makeAccentButton(ctx, MessengerI18n.t("Sao chép bản sao lưu JSON", "Copy Settings JSON"), BG_CHIP);
            exportBtn.setOnClickListener(v -> {
                copyText(ctx, MessengerI18n.t("Sao lưu Messenger X0R", "Messenger X0R Backup"), MessengerSettings.exportJson());
                Toast.makeText(ctx, MessengerI18n.t("Đã sao chép bản sao lưu JSON!", "Copied settings JSON!"), Toast.LENGTH_SHORT).show();
            });
            toolsCard.addView(exportBtn);

            Button importBtn = makeAccentButton(ctx, MessengerI18n.t("Khôi phục cấu hình từ JSON", "Import Settings JSON"), BG_CHIP);
            importBtn.setOnClickListener(v -> showImportDialog(activity, onReload));
            toolsCard.addView(importBtn);

            Button diagBtn = makeAccentButton(ctx, MessengerI18n.t("Xem nhật ký chẩn đoán", "View Diagnostic Logs"), BG_CHIP);
            diagBtn.setOnClickListener(v -> showDiagnosticLogsDialog(activity));
            toolsCard.addView(diagBtn);

            Button resetBtn = makeAccentButton(ctx, MessengerI18n.t("Đặt lại toàn bộ mặc định", "Reset All to Defaults"), ACCENT_DANGER);
            resetBtn.setOnClickListener(v -> showResetConfirmDialog(activity, onReload));
            toolsCard.addView(resetBtn);
            container.addView(toolsCard);
        }
    }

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
        layout.setBackgroundColor(BG_DARK);
        layout.setPadding(dp(activity, 14), dp(activity, 14), dp(activity, 14), dp(activity, 14));

        final EditText filterEt = new EditText(activity);
        filterEt.setHint(MessengerI18n.t("Lọc tin nhắn hoặc gõ 'thu hoi'...", "Filter messages or 'unsent'..."));
        filterEt.setHintTextColor(TEXT_SECONDARY);
        filterEt.setTextColor(TEXT_PRIMARY);
        filterEt.setSingleLine(true);
        filterEt.setBackground(roundedRect(BG_CARD, dp(activity, 8)));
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
        wrap.setBackgroundColor(BG_DARK);
        wrap.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));

        final EditText input = new EditText(activity);
        input.setHint(MessengerI18n.t("Dán chuỗi JSON sao lưu vào đây...", "{\"schema\":\"zaxor-messenger-settings\",...}"));
        input.setTextColor(TEXT_PRIMARY);
        input.setHintTextColor(TEXT_SECONDARY);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        input.setMinLines(4);
        input.setMaxLines(12);
        input.setVerticalScrollBarEnabled(true);
        input.setBackground(roundedRect(BG_CARD, dp(activity, 8)));
        input.setPadding(dp(activity, 10), dp(activity, 10), dp(activity, 10), dp(activity, 10));
        wrap.addView(input);

        // Pre-fill from clipboard if it looks like our JSON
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
        wrap.setBackgroundColor(BG_DARK);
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

    private static void addToggleChip(
            Context ctx,
            LinearLayout parent,
            String label,
            boolean active,
            final Runnable onClick
    ) {
        Button chip = makeChipButton(ctx, (active ? "✓ " : "") + label);
        if (active) {
            chip.setBackground(roundedRect(ACCENT_BLUE, dp(ctx, 8)));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(ctx, 8);
        lp.topMargin = dp(ctx, 6);
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> onClick.run());
        parent.addView(chip);
    }

    private static void showHiddenWordsDialog(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(BG_DARK);
        wrap.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 10));

        TextView hint = makeDesc(activity, MessengerI18n.t(
                "Nhập các từ khóa cách nhau bằng dấu phẩy (ví dụ: quảng cáo, vay vốn). Tin nhắn chứa từ khóa này sẽ bị che thành [đã ẩn] và tắt thông báo.",
                "Enter comma-separated keywords. Matching messages are masked as [hidden] locally and their notifications are muted."));
        wrap.addView(hint);

        final EditText input = new EditText(activity);
        input.setText(MessengerSettings.getHiddenWordsCsv());
        input.setHint(MessengerI18n.t("từ khóa 1, từ khóa 2...", "word1, word2..."));
        input.setTextColor(TEXT_PRIMARY);
        input.setHintTextColor(TEXT_SECONDARY);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        input.setMinLines(2);
        input.setBackground(roundedRect(BG_CARD, dp(activity, 8)));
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
        wrap.setBackgroundColor(BG_DARK);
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
        kwInput.setBackground(roundedRect(BG_CARD, dp(activity, 8)));
        kwInput.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        wrap.addView(kwInput);

        TextView replyLbl = makeDesc(activity, MessengerI18n.t(
                "Nội dung tự động trả lời:", "Auto-reply message text:"));
        replyLbl.setPadding(0, dp(activity, 10), 0, 0);
        wrap.addView(replyLbl);
        final EditText msgInput = new EditText(activity);
        msgInput.setText(MessengerSettings.getAutoReplyText());
        msgInput.setHint(MessengerI18n.t("Mình đang bận chút, lát nhắn lại nhé!", "Busy right now, will reply soon!"));
        msgInput.setTextColor(TEXT_PRIMARY);
        msgInput.setHintTextColor(TEXT_SECONDARY);
        msgInput.setMinLines(2);
        msgInput.setBackground(roundedRect(BG_CARD, dp(activity, 8)));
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
        cdInput.setBackground(roundedRect(BG_CARD, dp(activity, 8)));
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
        wrap.setBackgroundColor(BG_DARK);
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
        txtInput.setBackground(roundedRect(BG_CARD, dp(activity, 8)));
        txtInput.setPadding(dp(activity, 10), dp(activity, 8), dp(activity, 10), dp(activity, 8));
        wrap.addView(txtInput);

        final boolean[] centered = new boolean[]{MessengerSettings.isHomeHeaderCentered()};
        addSwitchRow(activity, wrap,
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

    private static void copyText(Context ctx, String label, String text) {
        try {
            ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText(label, text));
            }
        } catch (Throwable ignored) {}
    }

    private static void addSwitchRow(
            Context ctx,
            LinearLayout parent,
            String title,
            String desc,
            boolean checked,
            final OnToggle onToggle
    ) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        textCol.addView(makeTitle(ctx, title));
        textCol.addView(makeDesc(ctx, desc));
        row.addView(textCol);

        Switch sw = new Switch(ctx);
        sw.setShowText(false);
        sw.setTextOn("");
        sw.setTextOff("");
        sw.setContentDescription(title);
        sw.setThumbDrawable(makeSwitchThumb(ctx));
        sw.setTrackDrawable(makeSwitchTrack(ctx));
        sw.setSwitchMinWidth(dp(ctx, 48));
        sw.setMinWidth(dp(ctx, 48));
        sw.setMinHeight(dp(ctx, 28));
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> onToggle.onChanged(isChecked));
        LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        swLp.leftMargin = dp(ctx, 12);
        sw.setLayoutParams(swLp);
        row.addView(sw);
        row.setClickable(true);
        row.setOnClickListener(v -> sw.toggle());
        parent.addView(row);
    }

    private static GradientDrawable makeSwitchThumb(Context ctx) {
        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setColor(0xFFFFFFFF);
        int size = dp(ctx, 22);
        thumb.setSize(size, size);
        thumb.setStroke(dp(ctx, 2), Color.TRANSPARENT);
        return thumb;
    }

    private static StateListDrawable makeSwitchTrack(Context ctx) {
        int w = dp(ctx, 48);
        int h = dp(ctx, 28);
        int r = dp(ctx, 14);

        GradientDrawable on = new GradientDrawable();
        on.setShape(GradientDrawable.RECTANGLE);
        on.setCornerRadius(r);
        on.setColor(ACCENT_BLUE);
        on.setSize(w, h);

        GradientDrawable off = new GradientDrawable();
        off.setShape(GradientDrawable.RECTANGLE);
        off.setCornerRadius(r);
        off.setColor(0xFF394254);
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
        row.setPadding(0, dp(ctx, 6), 0, dp(ctx, 6));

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
        badge.setBackground(roundedRect(ACCENT_BLUE, dp(ctx, 6)));
        badge.setPadding(dp(ctx, 8), dp(ctx, 4), dp(ctx, 8), dp(ctx, 4));
        row.addView(badge);
        parent.addView(row);
    }

    private interface OnToggle {
        void onChanged(boolean checked);
    }

    private static LinearLayout makeCard(Context ctx, int color) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedRect(color, dp(ctx, 12)));
        int p = dp(ctx, 12);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 8);
        card.setLayoutParams(lp);
        return card;
    }

    private static void addDivider(Context ctx, LinearLayout parent) {
        View v = new View(ctx);
        v.setBackgroundColor(0x22FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        lp.topMargin = dp(ctx, 6);
        lp.bottomMargin = dp(ctx, 6);
        v.setLayoutParams(lp);
        parent.addView(v);
    }

    private static TextView makeTitle(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(TEXT_PRIMARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private static TextView makeDesc(Context ctx, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(TEXT_SECONDARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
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
        b.setBackground(roundedRect(BG_CHIP, dp(ctx, 8)));
        return b;
    }

    private static Button makeAccentButton(Context ctx, String text, int color) {
        Button b = makeChipButton(ctx, text);
        b.setBackground(roundedRect(color, dp(ctx, 10)));
        b.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(ctx, 6);
        b.setLayoutParams(lp);
        return b;
    }

    private static GradientDrawable roundedRect(int color, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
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
