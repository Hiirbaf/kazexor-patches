// extensions/tinder/src/main/java/app/zaxor/extension/tinder/TinderSettingsDialog.java
// Java / Android API 26+ / Bilingual (VI/EN) Obsidian-Flame Control Hub for Tinder X0R

package app.zaxor.extension.tinder;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;
import java.util.Map;

@SuppressWarnings("unused")
public final class TinderSettingsDialog extends Dialog {

    private static final int BG_ROOT = Color.parseColor("#0A0A0E");
    private static final int BG_CARD = Color.parseColor("#15151D");
    private static final int BG_ELEVATED = Color.parseColor("#1E1E29");
    private static final int ACCENT_FLAME = Color.parseColor("#FE3C72");
    private static final int ACCENT_CORAL = Color.parseColor("#FF655B");
    private static final int ACCENT_GOLD = Color.parseColor("#FFD700");
    private static final int TEXT_PRIMARY = Color.parseColor("#F5F5F9");
    private static final int TEXT_SECONDARY = Color.parseColor("#A4A4B5");
    private static final int BORDER_SUBTLE = Color.parseColor("#2A2A38");
    private static final int TRACK_OFF = Color.parseColor("#2E2E3B");
    private static final int THUMB_OFF = Color.parseColor("#C2C2D0");

    private final Activity host;
    private LinearLayout rootContainer;
    private LinearLayout featureListContainer;
    private TextView headerBadge;
    private EditText searchInput;
    private TextView clearSearchBtn;

    private String searchQuery = "";
    private TinderPatchFeature.Section activeSection = null; // null = All

    public TinderSettingsDialog(Activity activity) {
        super(activity, android.R.style.Theme_DeviceDefault_NoActionBar);
        this.host = activity;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(BG_ROOT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            TinderAppLock.secureDialog(this);
        }
        rootContainer = new LinearLayout(host);
        rootContainer.setOrientation(LinearLayout.VERTICAL);
        rootContainer.setBackgroundColor(BG_ROOT);
        setContentView(rootContainer);
        rebuildUi();
    }

    public void rebuildUi() {
        if (rootContainer == null) return;
        rootContainer.removeAllViews();

        // 1. Header Bar
        rootContainer.addView(buildHeader());

        // 2. Scrollable Body
        ScrollView scroll = new ScrollView(host);
        scroll.setFillViewport(true);
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(14);
        body.setPadding(pad, dp(8), pad, dp(28));
        scroll.addView(body, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // 2a. CrashGuard Safe Mode Banner (if active)
        if (TinderLogger.isSafeModeActive()) {
            body.addView(buildSafeModeBanner());
        }

        // 2b. Master Pause Card
        body.addView(buildMasterPauseCard());

        // 2c. Quick Studios Grid (2x4)
        body.addView(buildSectionLabel(TinderI18n.t("Quick Studios & Tools", "Công cụ & Tiện ích nhanh")));
        body.addView(buildQuickStudiosGrid());

        // 2d. Search Bar
        body.addView(buildSearchBar());

        // 2e. Category Chips
        body.addView(buildCategoryChips());

        // 2f. Feature Toggle List
        featureListContainer = new LinearLayout(host);
        featureListContainer.setOrientation(LinearLayout.VERTICAL);
        body.addView(featureListContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        renderFeatureList();

        rootContainer.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TinderWindowController.applyNightDimmerToDialog(host, this);
    }

    private View buildHeader() {
        LinearLayout header = new LinearLayout(host);
        header.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable grad = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#2A0E1B"), Color.parseColor("#14121C")});
        header.setBackground(grad);
        header.setPadding(dp(16), dp(14), dp(14), dp(12));

        LinearLayout topRow = new LinearLayout(host);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(host);
        titleCol.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(host);
        title.setText("Tinder X0R");
        title.setTextColor(ACCENT_FLAME);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        headerBadge = new TextView(host);
        headerBadge.setTextColor(TEXT_SECONDARY);
        headerBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        updateHeaderBadgeText();
        titleCol.addView(headerBadge);

        topRow.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Language cycle button (VI / EN / Auto)
        TextView langBtn = makePillButton(currentLangLabel(), BG_ELEVATED, ACCENT_GOLD);
        langBtn.setOnClickListener(v -> {
            String cur = TinderSettings.getLanguage();
            String next = "vi".equals(cur) ? "en" : ("en".equals(cur) ? "auto" : "vi");
            TinderSettings.setLanguage(next);
            rebuildUi();
        });
        topRow.addView(langBtn);

        View spacer = new View(host);
        topRow.addView(spacer, new LinearLayout.LayoutParams(dp(8), dp(1)));

        TextView closeBtn = makePillButton("✕", BG_ELEVATED, TEXT_PRIMARY);
        closeBtn.setContentDescription(TinderI18n.t("Close", "Đóng"));
        closeBtn.setOnClickListener(v -> dismiss());
        topRow.addView(closeBtn);

        header.addView(topRow);
        return header;
    }

    private String currentLangLabel() {
        String lang = TinderSettings.getLanguage();
        if ("vi".equals(lang)) return "VI";
        if ("en".equals(lang)) return "EN";
        return "AUTO";
    }

    private void updateHeaderBadgeText() {
        if (headerBadge == null) return;
        int active = TinderSettings.getActiveFeatureCount();
        int applied = TinderSettings.getAppliedCount();
        String ver = "v" + BuildConfig.BUNDLE_VERSION;
        headerBadge.setText(TinderI18n.t(
                ver + " · " + active + " / " + applied + " active",
                ver + " · " + active + " / " + applied + " đang bật"));
    }

    private View buildSafeModeBanner() {
        LinearLayout card = makeCard(Color.parseColor("#33181C"), ACCENT_FLAME);
        TextView msg = new TextView(host);
        msg.setText(TinderI18n.t(
                "CrashGuard Safe Mode is active due to repeated crashes. Non-security hooks are paused.",
                "Chế độ An toàn CrashGuard đang bật sau nhiều lần văng app. Các hook thường đang tạm dừng."));
        msg.setTextColor(TEXT_PRIMARY);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        card.addView(msg);

        TextView clearBtn = makePillButton(
                TinderI18n.t("Exit Safe Mode", "Thoát Chế độ An toàn"), ACCENT_FLAME, Color.WHITE);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = dp(8);
        clearBtn.setOnClickListener(v -> {
            TinderLogger.clearSafeMode();
            rebuildUi();
            TinderRuntime.refreshActiveWindow();
        });
        card.addView(clearBtn, blp);
        return card;
    }

    private View buildMasterPauseCard() {
        LinearLayout card = makeCard(BG_CARD, BORDER_SUBTLE);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout texts = new LinearLayout(host);
        texts.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(host);
        title.setText(TinderI18n.t("Master Pause (Bypass non-security hooks)", "Tạm dừng toàn bộ (Trừ khóa bảo mật)"));
        title.setTextColor(TEXT_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        texts.addView(title);

        TextView desc = new TextView(host);
        desc.setText(TinderI18n.t(
                "Temporarily restore stock Tinder behavior without losing your toggles. App Lock stays active.",
                "Tạm trả về hành vi Tinder gốc mà không mất cài đặt. Khóa ứng dụng vẫn được bảo vệ."));
        desc.setTextColor(TEXT_SECONDARY);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        desc.setPadding(0, dp(2), dp(8), 0);
        texts.addView(desc);

        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = createStyledSwitch(TinderSettings.isMasterPaused());
        final boolean[] programmatic = {false};
        sw.setOnCheckedChangeListener((btn, checked) -> {
            if (programmatic[0]) return;
            if (TinderAppLock.isLockEnabled()) {
                programmatic[0] = true;
                sw.setChecked(!checked);
                programmatic[0] = false;
                TinderAppLock.confirmSensitiveChange(host, () -> {
                    TinderSettings.setMasterPaused(checked);
                    rebuildUi();
                    TinderRuntime.refreshActiveWindow();
                });
                return;
            }
            TinderSettings.setMasterPaused(checked);
            updateHeaderBadgeText();
            TinderRuntime.refreshActiveWindow();
        });
        card.addView(sw);
        return card;
    }

    private View buildQuickStudiosGrid() {
        LinearLayout grid = new LinearLayout(host);
        grid.setOrientation(LinearLayout.VERTICAL);

        String[][] items = {
                {"stats", TinderI18n.t("Swipe Stats", "Thống kê quẹt"),
                        TinderI18n.t("Likes & blocks", "Lượt quẹt & chặn")},
                {"profiles", TinderI18n.t("Quick Profiles", "Hồ sơ nhanh"),
                        TinderI18n.t("1-tap + Undo", "1 chạm + Hoàn tác")},
                {"display", TinderI18n.t("OLED Dimmer", "Màn hình đêm"),
                        TinderI18n.t(TinderSettings.getDimmerLevel() + "% tint", "Giảm sáng " + TinderSettings.getDimmerLevel() + "%")},
                {"applock", TinderI18n.t("App Lock & PIN", "Khóa & Mã PIN"),
                        TinderAppLock.hasPinConfigured()
                                ? TinderI18n.t("PIN configured", "Đã đặt mã PIN")
                                : TinderI18n.t("Biometric / PIN", "Vân tay / PIN")},
                {"diag", TinderI18n.t("Diagnostics", "Chẩn đoán"),
                        TinderI18n.t("Hits & logs", "Hook & nhật ký")},
                {"cache", TinderI18n.t("Cache Cleaner", "Dọn bộ nhớ đệm"),
                        TinderI18n.t("Safe cleanup", "Dọn an toàn")},
                {"backup", TinderI18n.t("JSON Backup", "Sao lưu JSON"),
                        TinderI18n.t("Export / Import", "Xuất / Nhập")},
                {"about", TinderI18n.t("About & GPL", "Thông tin & GPL"),
                        "v" + BuildConfig.BUNDLE_VERSION}
        };

        for (int r = 0; r < items.length; r += 2) {
            LinearLayout row = new LinearLayout(host);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2 && (r + c) < items.length; c++) {
                final String id = items[r + c][0];
                LinearLayout tile = makeCard(BG_ELEVATED, BORDER_SUBTLE);
                tile.setPadding(dp(12), dp(10), dp(12), dp(10));
                tile.setClickable(true);
                tile.setFocusable(true);

                TextView t = new TextView(host);
                t.setText(items[r + c][1]);
                t.setTextColor(TEXT_PRIMARY);
                t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                t.setTypeface(Typeface.DEFAULT_BOLD);
                tile.addView(t);

                TextView s = new TextView(host);
                s.setText(items[r + c][2]);
                s.setTextColor(ACCENT_CORAL);
                s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                s.setPadding(0, dp(2), 0, 0);
                tile.addView(s);

                tile.setOnClickListener(v -> openStudioModal(id));

                LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                        0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                tlp.setMargins(c == 0 ? 0 : dp(4), 0, c == 0 ? dp(4) : 0, dp(8));
                row.addView(tile, tlp);
            }
            grid.addView(row);
        }
        return grid;
    }

    private View buildSearchBar() {
        LinearLayout bar = new LinearLayout(host);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(BG_CARD);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), BORDER_SUBTLE);
        bar.setBackground(bg);
        bar.setPadding(dp(12), dp(4), dp(8), dp(4));

        searchInput = new EditText(host);
        int applied = TinderSettings.getAppliedCount();
        searchInput.setHint(TinderI18n.t(
                "Search " + applied + " features…",
                "Tìm nhanh " + applied + " tính năng (không dấu)…"));
        searchInput.setHintTextColor(TEXT_SECONDARY);
        searchInput.setTextColor(TEXT_PRIMARY);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        searchInput.setBackground(null);
        searchInput.setSingleLine(true);
        searchInput.setText(searchQuery);
        bar.addView(searchInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        clearSearchBtn = makePillButton("✕", BG_ELEVATED, TEXT_SECONDARY);
        clearSearchBtn.setContentDescription(TinderI18n.t("Clear search", "Xóa tìm kiếm"));
        clearSearchBtn.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
        clearSearchBtn.setOnClickListener(v -> {
            searchQuery = "";
            searchInput.setText("");
            clearSearchBtn.setVisibility(View.GONE);
            renderFeatureList();
        });
        bar.addView(clearSearchBtn);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                searchQuery = s != null ? s.toString() : "";
                clearSearchBtn.setVisibility(searchQuery.isEmpty() ? View.GONE : View.VISIBLE);
                renderFeatureList();
            }
        });

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        lp.bottomMargin = dp(8);
        bar.setLayoutParams(lp);
        return bar;
    }

    private View buildCategoryChips() {
        HorizontalScrollView hsv = new HorizontalScrollView(host);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setHorizontalFadingEdgeEnabled(true);
        hsv.setFadingEdgeLength(dp(18));

        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(2), 0, dp(10));

        addChip(row, TinderI18n.t("All", "Tất cả"), null);
        for (TinderPatchFeature.Section sec : TinderPatchFeature.Section.values()) {
            addChip(row, sec.title(), sec);
        }

        hsv.addView(row);
        return hsv;
    }

    private void addChip(LinearLayout row, String label, TinderPatchFeature.Section sec) {
        boolean selected = (sec == activeSection);
        TextView chip = makePillButton(label, selected ? ACCENT_FLAME : BG_ELEVATED,
                selected ? Color.WHITE : TEXT_SECONDARY);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(6);
        chip.setOnClickListener(v -> {
            activeSection = sec;
            rebuildUi();
        });
        row.addView(chip, lp);
    }

    private void renderFeatureList() {
        if (featureListContainer == null) return;
        featureListContainer.removeAllViews();
        String folded = TinderI18n.foldForSearch(searchQuery);
        int shown = 0;

        for (TinderPatchFeature.Section sec : TinderPatchFeature.Section.values()) {
            if (activeSection != null && activeSection != sec) continue;
            boolean headerAdded = false;
            for (TinderPatchFeature f : TinderPatchFeature.values()) {
                if (f.section != sec) continue;
                if (!TinderSettings.isApplied(f)) continue;
                if (!TinderI18n.matchesQuery(folded, f.titleEn, f.titleVi, f.descEn, f.descVi, f.featureId)) {
                    continue;
                }
                if (!headerAdded) {
                    featureListContainer.addView(buildSectionLabel(sec.title()));
                    headerAdded = true;
                }
                featureListContainer.addView(buildFeatureRow(f));
                shown++;
            }
        }

        if (shown == 0) {
            TextView empty = new TextView(host);
            empty.setText(TinderI18n.t("No matching features found.", "Không tìm thấy tính năng phù hợp."));
            empty.setTextColor(TEXT_SECONDARY);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(24), 0, dp(24));
            featureListContainer.addView(empty);
        }
        updateHeaderBadgeText();
    }

    private View buildFeatureRow(TinderPatchFeature f) {
        LinearLayout card = makeCard(BG_CARD, BORDER_SUBTLE);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout texts = new LinearLayout(host);
        texts.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(host);
        title.setText(f.title());
        title.setTextColor(TEXT_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        texts.addView(title);

        TextView desc = new TextView(host);
        desc.setText(f.description());
        desc.setTextColor(TEXT_SECONDARY);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        desc.setPadding(0, dp(2), dp(8), 0);
        texts.addView(desc);

        card.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (f.isBuildTimeOnly()) {
            TextView tag = makePillButton(TinderI18n.t("APPLIED", "ĐÃ VÁ"), Color.parseColor("#22382B"), Color.parseColor("#5CE68C"));
            card.addView(tag);
        } else {
            Switch sw = createStyledSwitch(TinderSettings.isFeatureToggledOn(f));
            final boolean[] programmatic = {false};
            sw.setOnCheckedChangeListener((btn, checked) -> {
                if (programmatic[0]) return;
                if (f == TinderPatchFeature.BIOMETRIC_APP_LOCK) {
                    if (checked) {
                        if (!TinderAppLock.canAuthenticate(host)) {
                            programmatic[0] = true;
                            sw.setChecked(false);
                            programmatic[0] = false;
                            Toast.makeText(host,
                                    TinderI18n.t("Configure a PIN or device lock first",
                                            "Hãy đặt mã PIN hoặc khóa màn hình trước khi bật"),
                                    Toast.LENGTH_LONG).show();
                            openAppLockModal();
                            return;
                        }
                        TinderSettings.setFeatureEnabled(f, true);
                        TinderAppLock.markSessionUnlocked();
                        updateHeaderBadgeText();
                        TinderRuntime.refreshActiveWindow();
                    } else {
                        programmatic[0] = true;
                        sw.setChecked(true);
                        programmatic[0] = false;
                        TinderAppLock.confirmSensitiveChange(host, () -> {
                            TinderSettings.setFeatureEnabled(f, false);
                            rebuildUi();
                            TinderRuntime.refreshActiveWindow();
                        });
                    }
                    return;
                }
                if (f == TinderPatchFeature.PRIVACY_RECENTS_SHIELD && !checked && TinderAppLock.isLockEnabled()) {
                    programmatic[0] = true;
                    sw.setChecked(true);
                    programmatic[0] = false;
                    TinderAppLock.confirmSensitiveChange(host, () -> {
                        TinderSettings.setFeatureEnabled(f, false);
                        rebuildUi();
                        TinderRuntime.refreshActiveWindow();
                    });
                    return;
                }
                TinderSettings.setFeatureEnabled(f, checked);
                updateHeaderBadgeText();
                TinderRuntime.refreshActiveWindow();
            });
            card.addView(sw);
        }
        return card;
    }

    // ---- 8 Interactive Studio Modals ----

    private void openStudioModal(String id) {
        switch (id) {
            case "stats": openSwipeStatsModal(); break;
            case "profiles": openQuickProfilesModal(); break;
            case "display": openDisplayDimmerModal(); break;
            case "applock": openAppLockModal(); break;
            case "diag": openDiagnosticsModal(); break;
            case "cache": openCacheCleanerModal(); break;
            case "backup": openBackupModal(); break;
            case "about": openAboutModal(); break;
            default: break;
        }
    }

    private void openSwipeStatsModal() {
        String msg = TinderI18n.t(
                "Today:\n• Likes: " + TinderSwipeStats.getTodayLikes()
                        + "  |  Passes: " + TinderSwipeStats.getTodayPasses()
                        + "\n• Super Likes: " + TinderSwipeStats.getTodaySuperLikes()
                        + "  |  Rewinds: " + TinderSwipeStats.getTodayRewinds()
                        + "\n\nLifetime (Local Only):\n• Likes: " + TinderSwipeStats.getTotalLikes()
                        + "  |  Passes: " + TinderSwipeStats.getTotalPasses()
                        + "\n• Super Likes: " + TinderSwipeStats.getTotalSuperLikes()
                        + "  |  Rewinds: " + TinderSwipeStats.getTotalRewinds()
                        + "\n• Right-Swipe Rate: " + TinderSwipeStats.getRightSwipePercent() + "%"
                        + "\n• Ads Blocked: " + TinderSwipeStats.getTotalAdsBlocked()
                        + "\n• Upsells Blocked: " + TinderSwipeStats.getTotalUpsellsBlocked(),
                "Hôm nay:\n• Thích: " + TinderSwipeStats.getTodayLikes()
                        + "  |  Bỏ qua: " + TinderSwipeStats.getTodayPasses()
                        + "\n• Super Like: " + TinderSwipeStats.getTodaySuperLikes()
                        + "  |  Rewind: " + TinderSwipeStats.getTodayRewinds()
                        + "\n\nTổng cộng (100% Cục bộ):\n• Thích: " + TinderSwipeStats.getTotalLikes()
                        + "  |  Bỏ qua: " + TinderSwipeStats.getTotalPasses()
                        + "\n• Super Like: " + TinderSwipeStats.getTotalSuperLikes()
                        + "  |  Rewind: " + TinderSwipeStats.getTotalRewinds()
                        + "\n• Tỷ lệ quẹt phải: " + TinderSwipeStats.getRightSwipePercent() + "%"
                        + "\n• Quảng cáo đã chặn: " + TinderSwipeStats.getTotalAdsBlocked()
                        + "\n• Upsell đã chặn: " + TinderSwipeStats.getTotalUpsellsBlocked()
        );
        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("Swipe Session Stats", "Thống kê phiên quẹt"))
                .setMessage(msg)
                .setNeutralButton(TinderI18n.t("Reset Stats", "Đặt lại"), (dlg, w) -> {
                    TinderSwipeStats.resetAll();
                    Toast.makeText(host, TinderI18n.t("Stats cleared", "Đã xóa thống kê"), Toast.LENGTH_SHORT).show();
                })
                .setPositiveButton(TinderI18n.t("Close", "Đóng"), null)
                .create();
        TinderAppLock.secureDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    private void openQuickProfilesModal() {
        String[] labels = new String[]{
                TinderI18n.t("Stealth Privacy (Anti-Screenshot + Ghost Typing + Trackers)",
                        "Ẩn danh tối đa (Chặn chụp/quay + Ẩn đang gõ + Chặn tracker)"),
                TinderI18n.t("Clean Deck (All Ads/Upsells OFF + Rewind + Distance + Block)",
                        "Quẹt sạch sẽ (Chặn mọi QC/Upsell + Rewind + Khoảng cách + Nút chặn)"),
                TinderI18n.t("Night OLED (AMOLED Black + 28% Warm Dimmer + 120Hz)",
                        "Đêm OLED (Đen thuần AMOLED + Dịu mắt 28% + 120Hz)")
        };
        String[] ids = {"stealth", "clean_deck", "night_oled"};

        AlertDialog.Builder b = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("1-Tap Quick Profiles", "Hồ sơ cấu hình nhanh"))
                .setItems(labels, (dlg, idx) -> {
                    if (TinderSettings.applyQuickProfile(ids[idx])) {
                        Toast.makeText(host, TinderI18n.t("Profile applied", "Đã áp dụng hồ sơ"), Toast.LENGTH_SHORT).show();
                        rebuildUi();
                        TinderRuntime.refreshActiveWindow();
                    }
                })
                .setPositiveButton(TinderI18n.t("Close", "Đóng"), null);
        if (TinderSettings.hasProfileUndoSnapshot()) {
            b.setNeutralButton(TinderI18n.t("Undo Last Profile", "Hoàn tác hồ sơ trước"), (dlg, w) -> {
                if (TinderSettings.undoLastQuickProfile()) {
                    Toast.makeText(host, TinderI18n.t("Previous settings restored", "Đã hoàn tác cài đặt trước"),
                            Toast.LENGTH_SHORT).show();
                    rebuildUi();
                    TinderRuntime.refreshActiveWindow();
                }
            });
        }
        AlertDialog d = b.create();
        TinderAppLock.secureDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    private void openDisplayDimmerModal() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        TextView label = new TextView(host);
        label.setText(TinderI18n.t("Night Dimmer Intensity: ", "Cường độ lọc dịu mắt: ")
                + TinderSettings.getDimmerLevel() + "%");
        box.addView(label);

        SeekBar sb = new SeekBar(host);
        sb.setMax(65);
        sb.setProgress(TinderSettings.getDimmerLevel());
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                label.setText(TinderI18n.t("Night Dimmer Intensity: ", "Cường độ lọc dịu mắt: ") + progress + "%");
                if (fromUser) {
                    TinderSettings.setDimmerLevel(progress);
                    TinderWindowController.applyNightDimmerToDialog(host, TinderSettingsDialog.this);
                    TinderRuntime.refreshActiveWindow();
                }
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        box.addView(sb);

        Switch warmSw = new Switch(host);
        warmSw.setText(TinderI18n.t("Warm amber tint (reduces blue light)", "Ánh vàng ấm (giảm ánh sáng xanh)"));
        warmSw.setChecked(TinderSettings.isDimmerWarm());
        warmSw.setPadding(0, dp(12), 0, dp(8));
        warmSw.setOnCheckedChangeListener((b, c) -> {
            TinderSettings.setDimmerWarm(c);
            TinderWindowController.applyNightDimmerToDialog(host, TinderSettingsDialog.this);
            TinderRuntime.refreshActiveWindow();
        });
        box.addView(warmSw);

        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("OLED Night Dimmer & Pill", "Màn hình đêm & Nút nổi X0R"))
                .setView(box)
                .setNeutralButton(TinderI18n.t("Reset Pill Position", "Đặt lại vị trí nút X0R"), (dlg, w) -> {
                    TinderSettings.savePillPosition(Float.NaN, Float.NaN);
                    TinderRuntime.refreshActiveWindow();
                    Toast.makeText(host, TinderI18n.t("Pill position reset", "Đã đặt lại vị trí nút X0R"),
                            Toast.LENGTH_SHORT).show();
                })
                .setPositiveButton(TinderI18n.t("Done", "Xong"), null)
                .create();
        d.setOnDismissListener(dlg -> rebuildUi());
        TinderAppLock.secureDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    private void openAppLockModal() {
        String[] actions = new String[]{
                TinderI18n.t("Set / Change 4-8 digit PIN (PBKDF2-100k)", "Đặt / Đổi mã PIN 4-8 chữ số (PBKDF2-100k)"),
                TinderI18n.t("Clear backup PIN", "Xóa mã PIN dự phòng"),
                TinderI18n.t("Lock Grace Timeout: " + TinderSettings.getLockTimeoutSeconds() + "s (tap to cycle)",
                        "Thời gian chờ khóa lại: " + TinderSettings.getLockTimeoutSeconds() + " giây (chạm để đổi)"),
                TinderI18n.t("Recents Shield with Lock: " + (TinderSettings.isRecentsShieldWithLockEnabled() ? "ON" : "OFF"),
                        "Che Đa nhiệm khi bật khóa: " + (TinderSettings.isRecentsShieldWithLockEnabled() ? "BẬT" : "TẮT"))
        };
        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("App Lock & Security", "Khóa ứng dụng & Bảo mật"))
                .setItems(actions, (dlg, which) -> {
                    if (which == 0) {
                        TinderAppLock.confirmSensitiveChange(host, this::showSetPinDialog);
                    } else if (which == 1) {
                        TinderAppLock.confirmSensitiveChange(host, () -> {
                            TinderAppLock.clearPin();
                            if (TinderAppLock.isLockEnabled() && !TinderAppLock.hasDeviceLockAuth(host)) {
                                TinderSettings.setFeatureEnabled(TinderPatchFeature.BIOMETRIC_APP_LOCK, false);
                            }
                            Toast.makeText(host, TinderI18n.t("PIN cleared", "Đã xóa mã PIN"), Toast.LENGTH_SHORT).show();
                            rebuildUi();
                        });
                    } else if (which == 2) {
                        TinderAppLock.confirmSensitiveChange(host, () -> {
                            int cur = TinderSettings.getLockTimeoutSeconds();
                            int next = cur == 0 ? 15 : (cur == 15 ? 30 : (cur == 30 ? 60 : 0));
                            TinderSettings.setLockTimeoutSeconds(next);
                            Toast.makeText(host, TinderI18n.t("Timeout set to " + next + "s",
                                    "Đã đặt chờ khóa " + next + " giây"), Toast.LENGTH_SHORT).show();
                        });
                    } else if (which == 3) {
                        TinderAppLock.confirmSensitiveChange(host, () -> {
                            boolean next = !TinderSettings.isRecentsShieldWithLockEnabled();
                            TinderSettings.setRecentsShieldWithLockEnabled(next);
                            TinderRuntime.refreshActiveWindow();
                            Toast.makeText(host, next ? "ON" : "OFF", Toast.LENGTH_SHORT).show();
                        });
                    }
                })
                .setPositiveButton(TinderI18n.t("Close", "Đóng"), null)
                .create();
        TinderAppLock.secureSensitiveDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    private void showSetPinDialog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(12), dp(20), dp(8));

        EditText pin1 = new EditText(host);
        pin1.setHint(TinderI18n.t("New PIN (4-8 digits)", "Mã PIN mới (4-8 chữ số)"));
        pin1.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin1.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
        box.addView(pin1);

        EditText pin2 = new EditText(host);
        pin2.setHint(TinderI18n.t("Confirm PIN", "Nhập lại mã PIN"));
        pin2.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin2.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
        box.addView(pin2);

        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("Configure Backup PIN", "Thiết lập mã PIN dự phòng"))
                .setView(box)
                .setNegativeButton(TinderI18n.t("Cancel", "Hủy"), null)
                .setPositiveButton(TinderI18n.t("Save", "Lưu"), null)
                .create();
        TinderAppLock.secureSensitiveDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.setOnShowListener(dlg -> {
            android.widget.Button saveBtn = d.getButton(AlertDialog.BUTTON_POSITIVE);
            saveBtn.setOnClickListener(v -> {
                if (TinderAppLock.isCurrentlyLocked()) {
                    d.dismiss();
                    return;
                }
                String p1 = pin1.getText() != null ? pin1.getText().toString().trim() : "";
                String p2 = pin2.getText() != null ? pin2.getText().toString().trim() : "";
                if (!TinderAppLock.isValidPinFormat(p1)) {
                    pin1.setError(TinderI18n.t("4-8 digits required", "Cần 4-8 chữ số"));
                    return;
                }
                if (!p1.equals(p2)) {
                    pin2.setError(TinderI18n.t("PINs do not match", "Mã PIN không khớp"));
                    return;
                }
                saveBtn.setEnabled(false);
                new Thread(() -> {
                    boolean saved = TinderAppLock.setPin(p1);
                    host.runOnUiThread(() -> {
                        if (host.isFinishing() || host.isDestroyed()) return;
                        saveBtn.setEnabled(true);
                        if (saved && !TinderAppLock.isCurrentlyLocked()) {
                            Toast.makeText(host, TinderI18n.t("PIN saved securely", "Đã lưu mã PIN an toàn"),
                                    Toast.LENGTH_SHORT).show();
                            d.dismiss();
                            rebuildUi();
                        }
                    });
                }, "TinderX0R-SetPin").start();
            });
        });
        d.show();
    }

    private void openDiagnosticsModal() {
        StringBuilder sb = new StringBuilder();
        sb.append("Package: ").append(host.getPackageName()).append('\n');
        sb.append("Bundle: v").append(BuildConfig.BUNDLE_VERSION).append('\n');
        sb.append("Applied patches: ").append(TinderSettings.getAppliedCount()).append('\n');
        sb.append("Active features: ").append(TinderSettings.getActiveFeatureCount()).append('\n');
        sb.append("Safe Mode: ").append(TinderLogger.isSafeModeActive()).append('\n');
        sb.append("\n--- Hook Hits ---\n");
        Map<String, Integer> hits = TinderHooks.snapshotHitCounts();
        if (hits.isEmpty()) {
            sb.append("(none yet)\n");
        } else {
            for (Map.Entry<String, Integer> e : hits.entrySet()) {
                sb.append("• ").append(e.getKey()).append(": ").append(e.getValue()).append('\n');
            }
        }
        sb.append("\n--- Redacted Logs ---\n");
        sb.append(TinderLogger.dumpRedactedLogs());

        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("Diagnostics & Hook Status", "Chẩn đoán & Trạng thái Hook"))
                .setMessage(sb.toString())
                .setNeutralButton(TinderI18n.t("Copy Logs", "Sao chép nhật ký"), (dlg, w) -> {
                    boolean ok = TinderRuntime.copySensitiveToClipboard(host, "Tinder X0R Diagnostics", sb.toString());
                    Toast.makeText(host,
                            ok ? TinderI18n.t("Copied redacted logs (sensitive)", "Đã sao chép nhật ký (ẩn bí mật)")
                                    : TinderI18n.t("Copy failed", "Sao chép thất bại"),
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(TinderI18n.t("Clear Logs", "Xóa nhật ký"), (dlg, w) -> {
                    TinderLogger.clearLogs();
                    Toast.makeText(host, TinderI18n.t("Logs cleared", "Đã xóa nhật ký"), Toast.LENGTH_SHORT).show();
                })
                .setPositiveButton(TinderI18n.t("Close", "Đóng"), null)
                .create();
        TinderAppLock.secureDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    private void openCacheCleanerModal() {
        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("Safe Cache Cleaner", "Dọn bộ nhớ đệm an toàn"))
                .setMessage(TinderI18n.t(
                        "Clears image, network, and code caches using symlink-safe traversal. Your Tinder login and settings are untouched.",
                        "Xóa bộ nhớ đệm ảnh, mạng và mã tạm an toàn (chống symlink). Không ảnh hưởng đăng nhập hay cài đặt Tinder."))
                .setNegativeButton(TinderI18n.t("Cancel", "Hủy"), null)
                .setPositiveButton(TinderI18n.t("Clean Now", "Dọn ngay"), (dlg, w) -> {
                    new Thread(() -> {
                        long[] res = TinderWindowController.clearAppCachesSafely(host.getApplicationContext());
                        String mb = String.format(Locale.US, "%.2f MB", res[0] / (1024.0 * 1024.0));
                        host.runOnUiThread(() -> {
                            if (host.isFinishing() || host.isDestroyed()) return;
                            Toast.makeText(host,
                                    TinderI18n.t("Freed " + mb + " (" + res[1] + " files)",
                                            "Đã giải phóng " + mb + " (" + res[1] + " tệp)"),
                                    Toast.LENGTH_LONG).show();
                        });
                    }, "TinderX0R-CacheClean").start();
                })
                .create();
        TinderAppLock.secureDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    private void openBackupModal() {
        String[] opts = new String[]{
                TinderI18n.t("Export JSON to File (SAF)", "Xuất tệp JSON (SAF)"),
                TinderI18n.t("Import JSON from File (SAF)", "Nhập từ tệp JSON (SAF)"),
                TinderI18n.t("Copy JSON to Clipboard (Sensitive)", "Sao chép JSON vào khay nhớ tạm"),
                TinderI18n.t("Paste JSON Backup", "Dán nội dung JSON sao lưu"),
                TinderI18n.t("Reset Non-Security Defaults", "Đặt lại mặc định (Giữ khóa bảo mật)")
        };
        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("JSON Settings Backup", "Sao lưu & Khôi phục JSON"))
                .setItems(opts, (dlg, which) -> {
                    if (which == 0) {
                        if (host instanceof TinderSettingsActivity) {
                            ((TinderSettingsActivity) host).launchSafExportJson();
                        }
                    } else if (which == 1) {
                        TinderAppLock.confirmSensitiveChange(host, () -> {
                            if (host instanceof TinderSettingsActivity) {
                                ((TinderSettingsActivity) host).launchSafImportJson();
                            }
                        });
                    } else if (which == 2) {
                        String json = TinderSettings.exportJson();
                        boolean ok = TinderRuntime.copySensitiveToClipboard(host, "Tinder X0R Backup", json);
                        Toast.makeText(host,
                                ok ? TinderI18n.t("Copied JSON backup (PIN excluded)", "Đã sao chép JSON (không kèm PIN)")
                                        : TinderI18n.t("Copy failed", "Sao chép thất bại"),
                                Toast.LENGTH_SHORT).show();
                    } else if (which == 3) {
                        TinderAppLock.confirmSensitiveChange(host, this::showPasteJsonDialog);
                    } else if (which == 4) {
                        TinderAppLock.confirmSensitiveChange(host, () -> {
                            TinderSettings.resetDefaultsPreserveSecurity();
                            Toast.makeText(host, TinderI18n.t("Defaults restored", "Đã đặt lại mặc định"),
                                    Toast.LENGTH_SHORT).show();
                            rebuildUi();
                            TinderRuntime.refreshActiveWindow();
                        });
                    }
                })
                .setPositiveButton(TinderI18n.t("Close", "Đóng"), null)
                .create();
        TinderAppLock.secureDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    private void showPasteJsonDialog() {
        EditText input = new EditText(host);
        input.setHint("{ \"schema\": \"zaxor-tinder-settings-v1\", ... }");
        input.setMinLines(4);
        input.setMaxLines(10);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(65536)});
        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle(TinderI18n.t("Paste JSON Backup", "Dán JSON sao lưu"))
                .setView(input)
                .setNegativeButton(TinderI18n.t("Cancel", "Hủy"), null)
                .setPositiveButton(TinderI18n.t("Import", "Khôi phục"), (dlg, w) -> {
                    String raw = input.getText() != null ? input.getText().toString() : "";
                    boolean ok = TinderSettings.importJson(raw);
                    Toast.makeText(host,
                            ok ? TinderI18n.t("Settings restored", "Khôi phục thành công")
                                    : TinderI18n.t("Invalid JSON backup", "JSON không hợp lệ"),
                            Toast.LENGTH_SHORT).show();
                    if (ok) {
                        rebuildUi();
                        TinderRuntime.refreshActiveWindow();
                    }
                })
                .create();
        TinderAppLock.secureDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    private void openAboutModal() {
        String msg = TinderI18n.t(
                "Tinder X0R · KazeXor Patches v" + BuildConfig.BUNDLE_VERSION
                        + "\n100% Non-Root Production Runtime · Zero Hardcoded R8 Names\n\n"
                        + "Honest Client-Side Boundary:\n"
                        + "• Server-validated Gold/Platinum subscriptions, server-blurred Likes You photos, and server-side match limits cannot be unlocked client-side.\n\n"
                        + "GPL-3.0 Community Attributions:\n"
                        + "• WaggBR/Wagg13Patch_Morphe\n"
                        + "• Kirby1997/morphe-patches\n"
                        + "• AWTMODS/AWT-Patches\n"
                        + "• MorpheApp/morphe-patches & SysAdminDoc",
                "Tinder X0R · KazeXor Patches v" + BuildConfig.BUNDLE_VERSION
                        + "\n100% Không cần Root · Zero Hardcode tên R8\n\n"
                        + "Lưu ý trung thực về giới hạn máy chủ:\n"
                        + "• Gói Gold/Platinum xác thực phía server, ảnh Likes You làm mờ từ server và giới hạn lượt thích server-side không thể mở khóa bằng patch máy khách.\n\n"
                        + "Ghi công mã nguồn mở GPL-3.0:\n"
                        + "• WaggBR/Wagg13Patch_Morphe\n"
                        + "• Kirby1997/morphe-patches\n"
                        + "• AWTMODS/AWT-Patches\n"
                        + "• MorpheApp/morphe-patches & SysAdminDoc"
        );
        AlertDialog d = new AlertDialog.Builder(host)
                .setTitle("Tinder X0R")
                .setMessage(msg)
                .setPositiveButton(TinderI18n.t("Close", "Đóng"), null)
                .create();
        TinderAppLock.secureDialog(d);
        TinderAppLock.trackOwnedDialog(d);
        d.show();
    }

    // ---- UI Builders ----

    private TextView buildSectionLabel(String text) {
        TextView tv = new TextView(host);
        tv.setText(text.toUpperCase(Locale.ROOT));
        tv.setTextColor(ACCENT_GOLD);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(4), dp(12), dp(4), dp(6));
        return tv;
    }

    private LinearLayout makeCard(int bgColor, int strokeColor) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), strokeColor);
        card.setBackground(bg);
        int p = dp(12);
        card.setPadding(p, dp(10), p, dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        card.setLayoutParams(lp);
        return card;
    }

    private TextView makePillButton(String text, int bgColor, int textColor) {
        TextView btn = new TextView(host);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(bgColor);
        bg.setCornerRadius(dp(16));
        btn.setBackground(bg);
        btn.setClickable(true);
        btn.setFocusable(true);
        return btn;
    }

    private Switch createStyledSwitch(boolean checked) {
        Switch sw = new Switch(host);
        sw.setChecked(checked);
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{-android.R.attr.state_checked}
        };
        sw.setThumbTintList(new ColorStateList(states, new int[]{Color.WHITE, THUMB_OFF}));
        sw.setTrackTintList(new ColorStateList(states, new int[]{ACCENT_FLAME, TRACK_OFF}));
        return sw;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, host.getResources().getDisplayMetrics()));
    }
}
