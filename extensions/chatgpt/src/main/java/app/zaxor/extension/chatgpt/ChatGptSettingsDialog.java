// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptSettingsDialog.java
// Java / Android API 26+ / Bilingual Zaxor ChatGPT Settings bottom-sheet UI

package app.zaxor.extension.chatgpt;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.PersistableBundle;
import android.os.Process;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Full-featured, bilingual (Vietnamese / English) dark bottom-sheet settings hub for Zaxor ChatGPT.
 */
public final class ChatGptSettingsDialog extends Dialog {

    private static final int COLOR_BACKDROP = 0xAA000000;
    private static final int COLOR_SHEET_BG = 0xFF0E0E10;
    private static final int COLOR_CARD_BG = 0xFF18181B;
    private static final int COLOR_INPUT_BG = 0xFF222226;
    private static final int COLOR_BORDER = 0xFF2A2A30;
    private static final int COLOR_ACCENT = 0xFF10A37F;
    private static final int COLOR_WARN = 0xFFF59E0B;
    private static final int COLOR_TEXT_PRIMARY = 0xFFF4F4F5;
    private static final int COLOR_TEXT_SECONDARY = 0xFFA1A1AA;
    private static final int COLOR_TEXT_MUTED = 0xFF71717A;

    private static final class SearchRow {
        final View divider;
        final View view;
        final String searchable;

        SearchRow(View divider, View view, String searchable) {
            this.divider = divider;
            this.view = view;
            this.searchable = ChatGptI18n.normalizeSearch(searchable);
        }
    }

    private static final class SearchSection {
        final TextView header;
        final LinearLayout card;
        final List<SearchRow> rows = new ArrayList<>();

        SearchSection(TextView header, LinearLayout card) {
            this.header = header;
            this.card = card;
        }
    }

    private final Activity hostActivity;
    private final float density;
    private final List<SearchSection> sections = new ArrayList<>();
    private View sheetContainer;
    private View restartBanner;
    private TextView pausePill;
    private boolean pendingRestart;

    public ChatGptSettingsDialog(Activity activity) {
        super(activity, android.R.style.Theme_Translucent_NoTitleBar);
        this.hostActivity = activity;
        this.density = activity.getResources().getDisplayMetrics().density;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setCanceledOnTouchOutside(true);
        buildUi();
    }

    private int dp(float v) {
        return Math.round(v * density);
    }

    @Override
    protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(COLOR_BACKDROP));
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                WindowManager.LayoutParams lp = window.getAttributes();
                lp.layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                window.setAttributes(lp);
            }
            ChatGptRuntime.applySecureWindowFlag(window);
        }
        if (sheetContainer != null) {
            sheetContainer.setTranslationY(dp(56));
            sheetContainer.setAlpha(0f);
            sheetContainer.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(200L)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();
        }
    }

    private void buildUi() {
        sections.clear();

        FrameLayout root = new FrameLayout(hostActivity);
        root.setOnClickListener(v -> dismiss());

        LinearLayout sheet = new LinearLayout(hostActivity);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setClickable(true);
        sheet.setBackground(rounded(COLOR_SHEET_BG, dp(22), dp(22), 0, 0, COLOR_BORDER, dp(1)));
        sheet.setPadding(dp(16), dp(10), dp(16), dp(16));
        FrameLayout.LayoutParams sheetLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                (int) (hostActivity.getResources().getDisplayMetrics().heightPixels * 0.90f),
                Gravity.BOTTOM
        );
        root.addView(sheet, sheetLp);
        this.sheetContainer = sheet;

        // Grab handle
        View handle = new View(hostActivity);
        handle.setBackground(rounded(0xFF3F3F46, dp(3), dp(3), dp(3), dp(3), 0, 0));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(40), dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = dp(12);
        sheet.addView(handle, handleLp);

        // Header bar
        LinearLayout header = new LinearLayout(hostActivity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(hostActivity);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(hostActivity);
        title.setText("ChatGPT X0R");
        title.setTextColor(COLOR_TEXT_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        TextView subtitle = new TextView(hostActivity);
        subtitle.setText("KazeXor v" + BuildConfig.BUNDLE_VERSION + " \u00B7 "
                + ChatGptSettings.getAppliedCount() + " "
                + ChatGptI18n.t("patches active", "bản vá đã cài"));
        subtitle.setTextColor(COLOR_TEXT_SECONDARY);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        titleCol.addView(subtitle);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        // Language pill
        TextView langPill = makePill(langPillLabel(), COLOR_INPUT_BG, COLOR_TEXT_PRIMARY);
        langPill.setOnClickListener(v -> cycleLanguage());
        LinearLayout.LayoutParams pillLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pillLp.rightMargin = dp(8);
        header.addView(langPill, pillLp);

        // Master Pause pill
        pausePill = makePill("", COLOR_INPUT_BG, COLOR_TEXT_PRIMARY);
        refreshPausePill();
        pausePill.setOnClickListener(v -> {
            ChatGptSettings.setPaused(!ChatGptSettings.isPaused());
            ChatGptRuntime.applyWindowPreferences(hostActivity);
            ChatGptRuntime.applySecureWindowFlag(getWindow());
            showRestartBanner();
            buildUi();
        });
        header.addView(pausePill);

        sheet.addView(header);

        // Search input
        EditText search = new EditText(hostActivity);
        search.setHint(ChatGptI18n.t("Search patches, prompts, tools...", "Tìm bản vá, prompt, công cụ..."));
        search.setHintTextColor(COLOR_TEXT_MUTED);
        search.setTextColor(COLOR_TEXT_PRIMARY);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        search.setSingleLine(true);
        search.setBackground(rounded(COLOR_INPUT_BG, dp(12), dp(12), dp(12), dp(12), COLOR_BORDER, dp(1)));
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.topMargin = dp(12);
        searchLp.bottomMargin = dp(10);
        sheet.addView(search, searchLp);

        // Restart banner (hidden until needed)
        restartBanner = buildRestartBanner();
        restartBanner.setVisibility(pendingRestart ? View.VISIBLE : View.GONE);
        sheet.addView(restartBanner);

        // Scrollable content
        ScrollView scroll = new ScrollView(hostActivity);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout content = new LinearLayout(hostActivity);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, dp(4), 0, dp(24));
        scroll.addView(content);
        sheet.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Quick Tools card (Prompt Library, Local Chat Search, Bulk Export, Settings Backup, Logs)
        buildQuickToolsSection(content);

        // Feature toggle sections
        for (ChatGptPatchFeature.Section section : ChatGptPatchFeature.Section.values()) {
            buildFeatureSection(content, section);
        }

        // Sub-options configuration card
        buildOptionsSection(content);

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                filterSections(s == null ? "" : s.toString());
            }
        });

        setContentView(root);
    }

    private void buildQuickToolsSection(LinearLayout parent) {
        SearchSection sec = addSection(parent, ChatGptI18n.t("Power Tools", "Công cụ nhanh"));

        if (ChatGptSettings.isApplied(ChatGptPatchFeature.PROMPT_LIBRARY)
                && ChatGptSettings.isFeatureEnabled(ChatGptPatchFeature.PROMPT_LIBRARY)) {
            addActionRow(sec,
                    ChatGptI18n.t("Prompt Library & Quick Templates", "Thư viện Prompt & Mẫu nhanh"),
                    ChatGptI18n.t("Browse VI/EN pro templates or save custom prompts (1-tap copy)",
                            "Duyệt kho prompt Việt/Anh chuyên nghiệp hoặc lưu mẫu cá nhân (copy 1 chạm)"),
                    v -> showPromptLibraryDialog());
        }

        addActionRow(sec,
                ChatGptI18n.t("Search & Export Local Chats", "Tìm kiếm & Xuất lịch sử chat cục bộ"),
                ChatGptI18n.t("Instant offline search across cached SQLite chats + 4-format export",
                        "Tìm kiếm tức thì không dấu trong SQLite cục bộ + xuất 4 định dạng"),
                v -> showLocalChatSearchDialog());

        addActionRow(sec,
                ChatGptI18n.t("Bulk Backup All Cached Chats", "Sao lưu hàng loạt toàn bộ chat"),
                ChatGptI18n.t("Export every cached conversation into Downloads/ChatGPT (.md / .json)",
                        "Xuất tất cả cuộc trò chuyện đã lưu ra Downloads/ChatGPT (.md / .json)"),
                v -> showBulkBackupDialog());

        addActionRow(sec,
                ChatGptI18n.t("Extract Code Blocks (Current Chat)", "Trích xuất khối mã nguồn (Chat hiện tại)"),
                ChatGptI18n.t("Pull every fenced code snippet from cached chat for 1-tap copy",
                        "Tách nhanh toàn bộ đoạn code trong cuộc trò chuyện cục bộ để copy 1 chạm"),
                v -> showCodeExtractorDialog());

        addActionRow(sec,
                ChatGptI18n.t("Local Chat Analytics", "Thống kê lịch sử chat cục bộ"),
                ChatGptI18n.t("Offline count of cached chats, messages, words, est. tokens & DB size",
                        "Đếm ngoại tuyến số đoạn chat, tin nhắn, số từ, ước tính token & dung lượng SQLite"),
                v -> showLocalStatsDialog());

        addActionRow(sec,
                ChatGptI18n.t("Statsig Feature Flag Explorer (" + ChatGptStatsig.getObservedCount()
                        + " seen / " + ChatGptStatsig.getOverrideCount() + " set)",
                        "Trình duyệt cờ tính năng Statsig (" + ChatGptStatsig.getObservedCount()
                                + " thấy / " + ChatGptStatsig.getOverrideCount() + " ép)"),
                ChatGptI18n.t("Inspect live Statsig gates evaluated by ChatGPT & apply local overrides",
                        "Xem toàn bộ feature flag Statsig thời gian thực và ép bật/tắt cục bộ"),
                v -> showStatsigExplorerDialog());

        addActionRow(sec,
                ChatGptI18n.t("Backup / Restore ChatGPT X0R Settings", "Sao lưu / Khôi phục cài đặt ChatGPT X0R"),
                ChatGptI18n.t("Copy or paste portable JSON config including custom prompts",
                        "Sao chép hoặc dán cấu hình JSON bao gồm cả prompt cá nhân"),
                v -> showSettingsBackupDialog());

        addActionRow(sec,
                ChatGptI18n.t("Diagnostic Logs (" + ChatGptLogger.size() + ")",
                        "Nhật ký chẩn đoán (" + ChatGptLogger.size() + ")"),
                ChatGptI18n.t("View or copy local hook logs (zero telemetry)",
                        "Xem hoặc sao chép nhật ký hook nội bộ (không gửi ra ngoài)"),
                v -> showLogsDialog());
    }

    private void buildFeatureSection(LinearLayout parent, ChatGptPatchFeature.Section section) {
        List<ChatGptPatchFeature> items = new ArrayList<>();
        for (ChatGptPatchFeature f : ChatGptPatchFeature.values()) {
            if (f.section == section) {
                items.add(f);
            }
        }
        if (items.isEmpty()) {
            return;
        }
        SearchSection sec = addSection(parent, section.title());
        for (ChatGptPatchFeature f : items) {
            addFeatureRow(sec, f);
        }
    }

    private void buildOptionsSection(LinearLayout parent) {
        SearchSection sec = addSection(parent, ChatGptI18n.t("Fine-Tuning Options", "Tùy chỉnh chi tiết"));

        addActionRow(sec,
                ChatGptI18n.t("Copy mode: ", "Chế độ sao chép: ") + copyModeLabel(),
                ChatGptI18n.t("Choose Plain Text, Strip Citations Only, or Plain + Clean Links",
                        "Chọn Văn bản thuần, Chỉ xóa nguồn rác, hoặc Thuần + Lọc link sạch"),
                v -> showCopyModePicker());

        addActionRow(sec,
                ChatGptI18n.t("Default export format: ", "Định dạng xuất mặc định: ")
                        + ChatGptSettings.getExportFormat().toUpperCase(),
                ChatGptI18n.t("Ask every time, Markdown (.md), HTML (.html), JSON (.json), or TXT",
                        "Hỏi mỗi lần, Markdown (.md), HTML (.html), JSON (.json) hoặc TXT"),
                v -> showExportFormatPicker());

        addToggleOptionRow(sec,
                ChatGptI18n.t("Share sheet after export", "Mở hộp thoại Chia sẻ sau khi xuất"),
                ChatGptI18n.t("Offer to share the exported file right after saving to Downloads",
                        "Tự mở bảng chia sẻ tệp ngay sau khi lưu vào Downloads/ChatGPT"),
                ChatGptSettings.isExportShareAfter(),
                ChatGptSettings::setExportShareAfter);

        addToggleOptionRow(sec,
                ChatGptI18n.t("Respect Bluetooth / wired headphones", "Ưu tiên tai nghe Bluetooth / có dây"),
                ChatGptI18n.t("Keep Voice audio on headphones when connected instead of forcing speaker",
                        "Giữ âm thanh Voice qua tai nghe khi đang kết nối thay vì ép ra loa ngoài"),
                ChatGptSettings.isSpeakerRespectExternal(),
                ChatGptSettings::setSpeakerRespectExternal);

        addActionRow(sec,
                ChatGptI18n.t("Screen capture mode: ", "Chế độ chụp màn hình: ") + captureModeLabel(),
                ChatGptI18n.t("Block screenshots & Recents preview (FLAG_SECURE) or explicitly allow",
                        "Chặn chụp màn hình & che Đa nhiệm (FLAG_SECURE) hoặc mở khóa chụp"),
                v -> showCaptureModePicker());

        addActionRow(sec,
                ChatGptI18n.t("AMOLED dark preset: ", "Bảng màu tối AMOLED: ") + amoledPresetLabel(),
                ChatGptI18n.t("Pure Black (#000000), Midnight Navy (#050914), or Obsidian (#0A0A0D)",
                        "Đen tuyền (#000000), Xanh đêm (#050914), hoặc Hắc diện thạch (#0A0A0D)"),
                v -> showAmoledPresetPicker());

        addToggleOptionRow(sec,
                ChatGptI18n.t("AMOLED lifted cards (#0E0E0E)", "Thẻ nổi nhẹ AMOLED (#0E0E0E)"),
                ChatGptI18n.t("Keep elevated popups slightly lifted above base dark background",
                        "Giữ hộp nổi sáng hơn nhẹ so với nền tối chính cho dễ phân biệt"),
                ChatGptSettings.isAmoledElevated(),
                val -> {
                    ChatGptSettings.setAmoledElevated(val);
                    showRestartBanner();
                });

        addActionRow(sec,
                ChatGptI18n.t("In-app font scale: ", "Tỉ lệ cỡ chữ trong app: ")
                        + ChatGptSettings.getFontScalePercent() + "%",
                ChatGptI18n.t("Scale ChatGPT text size independently (80% – 140%, requires restart)",
                        "Thu phóng cỡ chữ riêng cho ChatGPT (80% – 140%, cần khởi động lại)"),
                v -> showFontScalePicker());

        addActionRow(sec,
                ChatGptI18n.t("Orientation mode: ", "Chế độ xoay màn hình: ") + orientationModeLabel(),
                ChatGptI18n.t("Auto-Rotate all directions, Lock Portrait, Lock Landscape, or System",
                        "Tự xoay mọi hướng, Khóa dọc, Khóa ngang hoặc theo hệ thống"),
                v -> showOrientationModePicker());

        addActionRow(sec,
                ChatGptI18n.t("Spoof region country: ", "Quốc gia giả lập: ") + ChatGptSettings.getRegionCountry(),
                ChatGptI18n.t("2-letter ISO code reported to Locale & Telephony APIs (e.g. US, GB, JP)",
                        "Mã quốc gia ISO 2 chữ cái cho Locale & SIM/Mạng (vd: US, GB, JP)"),
                v -> showRegionCountryPicker());

        addToggleOptionRow(sec,
                ChatGptI18n.t("Keep UI language when spoofing region", "Giữ nguyên ngôn ngữ máy khi đổi vùng"),
                ChatGptI18n.t("Keep Vietnamese/system language while changing only the country code",
                        "Giữ tiếng Việt/ngôn ngữ hiện tại và chỉ đổi mã quốc gia (vd vi-US)"),
                ChatGptSettings.isRegionKeepLanguage(),
                val -> {
                    ChatGptSettings.setRegionKeepLanguage(val);
                    showRestartBanner();
                });

        addActionRow(sec,
                ChatGptI18n.t("Spoof region timezone: ", "Múi giờ giả lập: ") + regionTimeZoneLabel(),
                ChatGptI18n.t("Optional IANA timezone override (e.g. America/New_York or System)",
                        "Tùy chọn múi giờ IANA giả lập (vd America/New_York hoặc Hệ thống)"),
                v -> showRegionTimeZonePicker());

        addActionRow(sec,
                ChatGptI18n.t("App lock timeout: ", "Thời gian tự khóa lại: ") + lockTimeoutLabel(),
                ChatGptI18n.t("Delay after leaving ChatGPT before asking for fingerprint / PIN again",
                        "Khoảng trễ sau khi thoát nền trước khi yêu cầu xác thực vân tay / PIN lại"),
                v -> showLockTimeoutPicker());
    }

    private SearchSection addSection(LinearLayout parent, String titleText) {
        TextView header = new TextView(hostActivity);
        header.setText(titleText.toUpperCase());
        header.setTextColor(COLOR_ACCENT);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.topMargin = dp(14);
        hLp.bottomMargin = dp(6);
        hLp.leftMargin = dp(4);
        parent.addView(header, hLp);

        LinearLayout card = new LinearLayout(hostActivity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(COLOR_CARD_BG, dp(16), dp(16), dp(16), dp(16), COLOR_BORDER, dp(1)));
        parent.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        SearchSection sec = new SearchSection(header, card);
        sections.add(sec);
        return sec;
    }

    private void addFeatureRow(SearchSection sec, ChatGptPatchFeature feature) {
        View divider = addRowDividerIfNeeded(sec);
        LinearLayout row = createRowContainer(sec);
        LinearLayout textCol = createTextColumn(feature.title(), feature.summary(), badgeFor(feature));
        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (feature.isToggleable()) {
            boolean paused = ChatGptSettings.isPaused();
            Switch sw = new Switch(hostActivity);
            sw.setChecked(ChatGptSettings.isFeatureEnabled(feature));
            sw.setEnabled(!paused);
            row.setAlpha(paused ? 0.55f : 1.0f);
            sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
                ChatGptSettings.setFeatureEnabled(feature, isChecked);
                if (feature == ChatGptPatchFeature.KEEP_SCREEN_AWAKE
                        || feature == ChatGptPatchFeature.SCREEN_CAPTURE_CONTROL
                        || feature == ChatGptPatchFeature.AMOLED_DARK_THEME
                        || feature == ChatGptPatchFeature.ORIENTATION_CONTROL
                        || feature == ChatGptPatchFeature.HIGH_REFRESH_RATE
                        || feature == ChatGptPatchFeature.IMMERSIVE_FULLSCREEN) {
                    ChatGptRuntime.applyWindowPreferences(hostActivity);
                    ChatGptRuntime.applySecureWindowFlag(getWindow());
                }
                if (feature == ChatGptPatchFeature.PROMPT_LIBRARY) {
                    buildUi();
                    return;
                }
                if (feature == ChatGptPatchFeature.BIOMETRIC_APP_LOCK && isChecked) {
                    ChatGptAppLock.markSessionUnlockedWithoutPrompt();
                    Toast.makeText(hostActivity,
                            ChatGptI18n.t("App Lock enabled — will lock on next background resume",
                                    "Đã bật Khóa ứng dụng — sẽ tự khóa khi bạn rời app rồi mở lại"),
                            Toast.LENGTH_SHORT).show();
                }
                if (feature.toggleMode == ChatGptPatchFeature.ToggleMode.RESTART) {
                    showRestartBanner();
                }
            });
            row.addView(sw);
            if (!paused) {
                row.setOnClickListener(v -> sw.toggle());
            }
        } else {
            boolean applied = ChatGptSettings.isApplied(feature);
            TextView status = makePill(
                    applied ? ChatGptI18n.t("PATCHED", "ĐÃ VÁ") : ChatGptI18n.t("NOT APPLIED", "CHƯA VÁ"),
                    applied ? 0x2610A37F : COLOR_INPUT_BG,
                    applied ? COLOR_ACCENT : COLOR_TEXT_MUTED
            );
            row.addView(status);
        }

        sec.rows.add(new SearchRow(divider, row, feature.titleEn + " " + feature.titleVi + " "
                + feature.summaryEn + " " + feature.summaryVi + " " + feature.id));
    }

    private void addActionRow(SearchSection sec, String title, String subtitle, View.OnClickListener click) {
        View divider = addRowDividerIfNeeded(sec);
        LinearLayout row = createRowContainer(sec);
        LinearLayout textCol = createTextColumn(title, subtitle, null);
        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(hostActivity);
        chevron.setText("\u203A");
        chevron.setTextColor(COLOR_TEXT_MUTED);
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        chevron.setPadding(dp(8), 0, dp(2), 0);
        row.addView(chevron);
        row.setOnClickListener(click);

        sec.rows.add(new SearchRow(divider, row, title + " " + subtitle));
    }

    private interface BoolConsumer {
        void accept(boolean value);
    }

    private void addToggleOptionRow(SearchSection sec, String title, String subtitle,
                                    boolean initial, BoolConsumer onToggle) {
        View divider = addRowDividerIfNeeded(sec);
        LinearLayout row = createRowContainer(sec);
        LinearLayout textCol = createTextColumn(title, subtitle, null);
        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(hostActivity);
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((b, checked) -> onToggle.accept(checked));
        row.addView(sw);
        row.setOnClickListener(v -> sw.toggle());
        sec.rows.add(new SearchRow(divider, row, title + " " + subtitle));
    }

    private View addRowDividerIfNeeded(SearchSection sec) {
        if (sec.card.getChildCount() == 0) {
            return null;
        }
        View divider = new View(hostActivity);
        divider.setBackgroundColor(COLOR_BORDER);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1);
        dLp.leftMargin = dp(14);
        dLp.rightMargin = dp(14);
        sec.card.addView(divider, dLp);
        return divider;
    }

    private LinearLayout createRowContainer(SearchSection sec) {
        LinearLayout row = new LinearLayout(hostActivity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        sec.card.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private LinearLayout createTextColumn(String titleStr, String subtitleStr, String badge) {
        LinearLayout col = new LinearLayout(hostActivity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(0, 0, dp(10), 0);

        TextView title = new TextView(hostActivity);
        title.setText(badge == null ? titleStr : titleStr + "  [" + badge + "]");
        title.setTextColor(COLOR_TEXT_PRIMARY);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(title);

        if (subtitleStr != null && !subtitleStr.isEmpty()) {
            TextView sub = new TextView(hostActivity);
            sub.setText(subtitleStr);
            sub.setTextColor(COLOR_TEXT_SECONDARY);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            sub.setPadding(0, dp(2), 0, 0);
            col.addView(sub);
        }
        return col;
    }

    private String badgeFor(ChatGptPatchFeature f) {
        if (!ChatGptSettings.isApplied(f) && ChatGptSettings.getAppliedCount() > 0) {
            return ChatGptI18n.t("unpatched", "chưa vá");
        }
        switch (f.toggleMode) {
            case LIVE: return ChatGptI18n.t("Live", "Tức thì");
            case RESTART: return ChatGptI18n.t("Restart", "Khởi động lại");
            default: return ChatGptI18n.t("Patch-time", "Khi vá");
        }
    }

    private void filterSections(String query) {
        String needle = ChatGptI18n.normalizeSearch(query);
        for (SearchSection sec : sections) {
            int visible = 0;
            for (SearchRow row : sec.rows) {
                boolean match = needle.isEmpty() || row.searchable.contains(needle);
                row.view.setVisibility(match ? View.VISIBLE : View.GONE);
                if (row.divider != null) {
                    row.divider.setVisibility(match && visible > 0 ? View.VISIBLE : View.GONE);
                }
                if (match) {
                    visible++;
                }
            }
            int secVis = visible > 0 ? View.VISIBLE : View.GONE;
            sec.header.setVisibility(secVis);
            sec.card.setVisibility(secVis);
        }
    }

    private void showAlert(AlertDialog.Builder builder) {
        if (hostActivity == null || hostActivity.isFinishing() || hostActivity.isDestroyed()) {
            return;
        }
        AlertDialog dlg = builder.create();
        ChatGptRuntime.applySecureWindowFlag(dlg.getWindow());
        dlg.show();
    }

    private View buildRestartBanner() {
        LinearLayout banner = new LinearLayout(hostActivity);
        banner.setOrientation(LinearLayout.HORIZONTAL);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setBackground(rounded(0x22F59E0B, dp(12), dp(12), dp(12), dp(12), COLOR_WARN, dp(1)));
        banner.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(8);
        banner.setLayoutParams(lp);

        TextView msg = new TextView(hostActivity);
        msg.setText(ChatGptI18n.t("Restart ChatGPT to apply changes", "Khởi động lại ChatGPT để áp dụng thay đổi"));
        msg.setTextColor(COLOR_TEXT_PRIMARY);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        banner.addView(msg, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btn = makePill(ChatGptI18n.t("Restart", "Khởi động lại"), COLOR_ACCENT, Color.WHITE);
        btn.setOnClickListener(v -> restartApp());
        banner.addView(btn);
        return banner;
    }

    private void showRestartBanner() {
        pendingRestart = true;
        if (restartBanner != null) {
            restartBanner.setVisibility(View.VISIBLE);
        }
    }

    private void restartApp() {
        try {
            Intent launch = hostActivity.getPackageManager().getLaunchIntentForPackage(hostActivity.getPackageName());
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                hostActivity.startActivity(launch);
            }
            dismiss();
            Process.killProcess(Process.myPid());
        } catch (Throwable t) {
            ChatGptLogger.error("Restart", "Restart failed", t);
        }
    }

    private void cycleLanguage() {
        String cur = ChatGptSettings.getLanguage();
        String next = ChatGptI18n.LANG_AUTO.equals(cur) ? ChatGptI18n.LANG_VI
                : ChatGptI18n.LANG_VI.equals(cur) ? ChatGptI18n.LANG_EN : ChatGptI18n.LANG_AUTO;
        ChatGptSettings.setLanguage(next);
        buildUi();
    }

    private String langPillLabel() {
        String cur = ChatGptSettings.getLanguage();
        if (ChatGptI18n.LANG_VI.equals(cur)) return "VI";
        if (ChatGptI18n.LANG_EN.equals(cur)) return "EN";
        return "AUTO";
    }

    private void refreshPausePill() {
        boolean paused = ChatGptSettings.isPaused();
        pausePill.setText(paused ? ChatGptI18n.t("PAUSED", "TẠM DỪNG") : ChatGptI18n.t("ACTIVE", "ĐANG BẬT"));
        pausePill.setBackground(rounded(paused ? 0x33F59E0B : 0x2610A37F, dp(99), dp(99), dp(99), dp(99),
                paused ? COLOR_WARN : COLOR_ACCENT, dp(1)));
        pausePill.setTextColor(paused ? COLOR_WARN : COLOR_ACCENT);
    }

    private TextView makePill(String text, int bg, int fg) {
        TextView tv = new TextView(hostActivity);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setBackground(rounded(bg, dp(99), dp(99), dp(99), dp(99), COLOR_BORDER, dp(1)));
        tv.setPadding(dp(10), dp(5), dp(10), dp(5));
        return tv;
    }

    private GradientDrawable rounded(int fill, float tl, float tr, float br, float bl, int strokeColor, int strokePx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadii(new float[]{tl, tl, tr, tr, br, br, bl, bl});
        if (strokePx > 0) {
            d.setStroke(strokePx, strokeColor);
        }
        return d;
    }

    // ---------------------------------------------------------------- Sub-Dialogs (Prompts, Local Search, Bulk, Backup, Logs)

    private void showPromptLibraryDialog() {
        List<ChatGptPrompts.PromptTemplate> all = ChatGptPrompts.getAll();
        String[] labels = new String[all.size() + 1];
        labels[0] = ChatGptI18n.t("+ Create New Custom Prompt", "+ Tạo Prompt cá nhân mới");
        for (int i = 0; i < all.size(); i++) {
            ChatGptPrompts.PromptTemplate p = all.get(i);
            labels[i + 1] = "[" + p.category() + "] " + p.title();
        }
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Prompt Library (tap to copy)", "Thư viện Prompt (chạm để sao chép)"))
                .setItems(labels, (d, which) -> {
                    if (which == 0) {
                        showAddPromptDialog();
                    } else {
                        ChatGptPrompts.PromptTemplate chosen = all.get(which - 1);
                        if (chosen.custom) {
                            new AlertDialog.Builder(hostActivity)
                                    .setTitle(chosen.title())
                                    .setMessage(chosen.body())
                                    .setPositiveButton(ChatGptI18n.t("Copy", "Sao chép"), (dd, w) -> copyText(chosen.body()))
                                    .setNegativeButton(ChatGptI18n.t("Delete", "Xóa"), (dd, w) -> {
                                        ChatGptPrompts.removeCustom(chosen.id);
                                        Toast.makeText(hostActivity, ChatGptI18n.t("Prompt deleted", "Đã xóa prompt"), Toast.LENGTH_SHORT).show();
                                    })
                                    .setNeutralButton(android.R.string.cancel, null)
                                    .show();
                        } else {
                            copyText(chosen.body());
                        }
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showAddPromptDialog() {
        LinearLayout box = new LinearLayout(hostActivity);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(12), dp(18), dp(4));

        EditText titleInput = new EditText(hostActivity);
        titleInput.setHint(ChatGptI18n.t("Prompt title", "Tiêu đề prompt"));
        box.addView(titleInput);

        EditText bodyInput = new EditText(hostActivity);
        bodyInput.setHint(ChatGptI18n.t("Prompt text...", "Nội dung prompt..."));
        bodyInput.setMinLines(4);
        bodyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        box.addView(bodyInput);

        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("New Custom Prompt", "Thêm Prompt cá nhân"))
                .setView(box)
                .setPositiveButton(ChatGptI18n.t("Save", "Lưu"), (d, w) -> {
                    if (ChatGptPrompts.addCustom(titleInput.getText().toString(), bodyInput.getText().toString())) {
                        Toast.makeText(hostActivity, ChatGptI18n.t("Prompt saved", "Đã lưu prompt"), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showLocalChatSearchDialog() {
        EditText queryInput = new EditText(hostActivity);
        queryInput.setHint(ChatGptI18n.t("Keyword (leave empty to list recent)", "Từ khóa (để trống để xem gần đây)"));
        showAlert(new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Search Local ChatGPT History", "Tìm lịch sử ChatGPT cục bộ"))
                .setView(queryInput)
                .setPositiveButton(ChatGptI18n.t("Search", "Tìm"), (d, w) -> {
                    final String query = queryInput.getText().toString();
                    Toast.makeText(hostActivity,
                            ChatGptI18n.t("Searching local chats...", "Đang tìm lịch sử cục bộ..."),
                            Toast.LENGTH_SHORT).show();
                    new Thread(() -> {
                        List<ChatGptExporter.ChatSummary> matches =
                                ChatGptExporter.searchLocalChats(hostActivity, query);
                        hostActivity.runOnUiThread(() -> {
                            if (hostActivity.isFinishing() || hostActivity.isDestroyed()) {
                                return;
                            }
                            if (matches.isEmpty()) {
                                Toast.makeText(hostActivity,
                                        ChatGptI18n.t("No matching cached chats found.", "Không tìm thấy đoạn chat cục bộ nào."),
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            String[] titles = new String[matches.size()];
                            for (int i = 0; i < matches.size(); i++) {
                                ChatGptExporter.ChatSummary c = matches.get(i);
                                titles[i] = c.title + (c.preview.isEmpty() ? "" : " (" + c.preview + ")");
                            }
                            showAlert(new AlertDialog.Builder(hostActivity)
                                    .setTitle(ChatGptI18n.t("Select chat to export (" + matches.size() + ")",
                                            "Chọn đoạn chat để xuất (" + matches.size() + ")"))
                                    .setItems(titles, (dd, idx) -> {
                                        ChatGptExporter.ChatSummary selected = matches.get(idx);
                                        String fmt = ChatGptSettings.getExportFormat();
                                        ChatGptExporter.exportChatSummary(hostActivity, selected,
                                                ChatGptSettings.EXPORT_FORMAT_ASK.equals(fmt) ? ChatGptSettings.EXPORT_FORMAT_MD : fmt);
                                    })
                                    .setNegativeButton(android.R.string.cancel, null));
                        });
                    }, "zaxor-cg-search").start();
                })
                .setNegativeButton(android.R.string.cancel, null));
    }

    private void showBulkBackupDialog() {
        String[] options = {
                ChatGptI18n.t("Combined Markdown Archive (.md)", "Tệp gộp Markdown (.md)"),
                ChatGptI18n.t("Complete JSON Backup (.json)", "Bản sao lưu đầy đủ JSON (.json)")
        };
        showAlert(new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Bulk Backup All Cached Chats", "Sao lưu toàn bộ lịch sử cục bộ"))
                .setItems(options, (d, which) -> {
                    final String format = which == 1 ? ChatGptSettings.EXPORT_FORMAT_JSON : ChatGptSettings.EXPORT_FORMAT_MD;
                    showAlert(new AlertDialog.Builder(hostActivity)
                            .setTitle(ChatGptI18n.t("Confirm Plaintext Export", "Xác nhận xuất tệp văn bản"))
                            .setMessage(ChatGptI18n.t(
                                    "All locally cached ChatGPT conversations will be saved as an unencrypted file in Downloads/ChatGPT/.",
                                    "Toàn bộ lịch sử chat cục bộ sẽ được lưu dưới dạng tệp không mã hóa trong Downloads/ChatGPT/."))
                            .setPositiveButton(ChatGptI18n.t("Export", "Xuất ngay"),
                                    (dd, ww) -> ChatGptExporter.bulkExportAllChats(hostActivity, format))
                            .setNegativeButton(android.R.string.cancel, null));
                })
                .setNegativeButton(android.R.string.cancel, null));
    }

    private void showSettingsBackupDialog() {
        String[] options = {
                ChatGptI18n.t("Copy Settings JSON to Clipboard", "Sao chép cấu hình JSON vào bộ nhớ tạm"),
                ChatGptI18n.t("Import Settings JSON", "Nhập cấu hình từ JSON"),
                ChatGptI18n.t("Reset All Settings to Defaults", "Đặt lại toàn bộ về mặc định")
        };
        showAlert(new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Settings Backup & Restore", "Sao lưu & Khôi phục cài đặt"))
                .setItems(options, (d, which) -> {
                    if (which == 0) {
                        copyText(ChatGptSettings.exportSettingsJson(), true);
                    } else if (which == 1) {
                        EditText jsonIn = new EditText(hostActivity);
                        jsonIn.setMinLines(5);
                        jsonIn.setHint("{ \"schema\": \"zaxor-chatgpt-settings-v1\", ... }");
                        showAlert(new AlertDialog.Builder(hostActivity)
                                .setTitle(ChatGptI18n.t("Paste Settings JSON", "Dán mã JSON cài đặt"))
                                .setView(jsonIn)
                                .setPositiveButton(ChatGptI18n.t("Import", "Nhập"), (dd, ww) -> {
                                    int count = ChatGptSettings.importSettingsJson(jsonIn.getText().toString());
                                    if (count >= 0) {
                                        Toast.makeText(hostActivity,
                                                ChatGptI18n.t("Imported " + count + " settings", "Đã nhập " + count + " mục cài đặt"),
                                                Toast.LENGTH_SHORT).show();
                                        buildUi();
                                        showRestartBanner();
                                    } else {
                                        Toast.makeText(hostActivity,
                                                ChatGptI18n.t("Invalid JSON format", "Định dạng JSON không hợp lệ"),
                                                Toast.LENGTH_LONG).show();
                                    }
                                })
                                .setNegativeButton(android.R.string.cancel, null));
                    } else {
                        ChatGptSettings.resetAll();
                        buildUi();
                        showRestartBanner();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null));
    }

    private void showLogsDialog() {
        String dump = ChatGptLogger.dump();
        showAlert(new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Diagnostic Logs", "Nhật ký chẩn đoán"))
                .setMessage(dump)
                .setPositiveButton(ChatGptI18n.t("Copy", "Sao chép"), (d, w) -> copyText(dump, true))
                .setNeutralButton(ChatGptI18n.t("Clear", "Xóa"), (d, w) -> ChatGptLogger.clear())
                .setNegativeButton(android.R.string.ok, null));
    }

    private void showCopyModePicker() {
        String[] labels = {
                ChatGptI18n.t("Plain Text + Clean Links", "Văn bản thuần + Lọc sạch link"),
                ChatGptI18n.t("Plain Text Only", "Chỉ chuyển sang văn bản thuần"),
                ChatGptI18n.t("Keep Markdown (Strip Citations Only)", "Giữ Markdown (chỉ xóa ký tự nguồn rác)")
        };
        String[] values = {
                ChatGptSettings.COPY_MODE_PLAIN_CLEAN_LINKS,
                ChatGptSettings.COPY_MODE_PLAIN,
                ChatGptSettings.COPY_MODE_STRIP_CITATIONS
        };
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Copy Mode", "Chế độ sao chép"))
                .setItems(labels, (d, which) -> {
                    ChatGptSettings.setCopyMode(values[which]);
                    buildUi();
                })
                .show();
    }

    private void showExportFormatPicker() {
        String[] labels = {
                ChatGptI18n.t("Ask every time", "Hỏi mỗi lần"),
                "Markdown (.md)",
                "Styled HTML (.html)",
                "Structured JSON (.json)",
                "Plain Text (.txt)"
        };
        String[] values = {
                ChatGptSettings.EXPORT_FORMAT_ASK,
                ChatGptSettings.EXPORT_FORMAT_MD,
                ChatGptSettings.EXPORT_FORMAT_HTML,
                ChatGptSettings.EXPORT_FORMAT_JSON,
                ChatGptSettings.EXPORT_FORMAT_TXT
        };
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Default Export Format", "Định dạng xuất mặc định"))
                .setItems(labels, (d, which) -> {
                    ChatGptSettings.setExportFormat(values[which]);
                    buildUi();
                })
                .show();
    }

    private void showCaptureModePicker() {
        String[] labels = {
                ChatGptI18n.t("Block screenshots & Recents (FLAG_SECURE)", "Chặn chụp màn hình & che Đa nhiệm"),
                ChatGptI18n.t("Explicitly Allow screenshots", "Luôn cho phép chụp màn hình")
        };
        String[] values = {
                ChatGptSettings.CAPTURE_MODE_BLOCK,
                ChatGptSettings.CAPTURE_MODE_ALLOW
        };
        showAlert(new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Screen Capture Mode", "Chế độ chụp màn hình"))
                .setItems(labels, (d, which) -> {
                    ChatGptSettings.setScreenCaptureMode(values[which]);
                    ChatGptRuntime.applyWindowPreferences(hostActivity);
                    ChatGptRuntime.applySecureWindowFlag(getWindow());
                    buildUi();
                }));
    }

    private void showAmoledPresetPicker() {
        String[] labels = {
                ChatGptI18n.t("Pure Black (#000000)", "Đen tuyền AMOLED (#000000)"),
                ChatGptI18n.t("Midnight Navy (#050914)", "Xanh đêm Midnight (#050914)"),
                ChatGptI18n.t("Obsidian Charcoal (#0A0A0D)", "Hắc diện thạch Obsidian (#0A0A0D)")
        };
        String[] values = {
                ChatGptSettings.AMOLED_PRESET_PURE_BLACK,
                ChatGptSettings.AMOLED_PRESET_MIDNIGHT,
                ChatGptSettings.AMOLED_PRESET_OBSIDIAN
        };
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("AMOLED Dark Preset", "Chọn bảng màu tối AMOLED"))
                .setItems(labels, (d, which) -> {
                    ChatGptSettings.setAmoledPreset(values[which]);
                    ChatGptRuntime.applyWindowPreferences(hostActivity);
                    showRestartBanner();
                    buildUi();
                })
                .show();
    }

    private void showFontScalePicker() {
        String[] labels = {"80%", "90%", "95%", "100% (Default)", "110%", "120%", "130%", "140%"};
        int[] values = {80, 90, 95, 100, 110, 120, 130, 140};
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("In-App Font Scale", "Chọn tỉ lệ cỡ chữ trong app"))
                .setItems(labels, (d, which) -> {
                    ChatGptSettings.setFontScalePercent(values[which]);
                    showRestartBanner();
                    buildUi();
                })
                .show();
    }

    private void showOrientationModePicker() {
        String[] labels = {
                ChatGptI18n.t("Auto-Rotate (All Directions)", "Tự động xoay (Mọi hướng)"),
                ChatGptI18n.t("Lock Portrait", "Khóa màn hình dọc"),
                ChatGptI18n.t("Lock Landscape", "Khóa màn hình ngang"),
                ChatGptI18n.t("System Default", "Mặc định hệ thống")
        };
        String[] values = {
                ChatGptSettings.ORIENTATION_AUTO,
                ChatGptSettings.ORIENTATION_PORTRAIT,
                ChatGptSettings.ORIENTATION_LANDSCAPE,
                ChatGptSettings.ORIENTATION_SYSTEM
        };
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Screen Orientation Mode", "Chế độ xoay màn hình"))
                .setItems(labels, (d, which) -> {
                    ChatGptSettings.setOrientationMode(values[which]);
                    ChatGptRuntime.applyOrientationPreference(hostActivity);
                    buildUi();
                })
                .show();
    }

    private void showRegionCountryPicker() {
        String[] labels = {
                "United States (US)",
                "United Kingdom (GB)",
                "Canada (CA)",
                "Japan (JP)",
                "Singapore (SG)",
                "Germany (DE)",
                "Australia (AU)",
                "Vietnam (VN)",
                ChatGptI18n.t("Custom 2-letter ISO code...", "Nhập mã ISO 2 ký tự tùy chỉnh...")
        };
        String[] codes = {"US", "GB", "CA", "JP", "SG", "DE", "AU", "VN", ""};
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Spoof Region Country", "Chọn quốc gia giả lập"))
                .setItems(labels, (d, which) -> {
                    if (which == codes.length - 1) {
                        EditText input = new EditText(hostActivity);
                        input.setHint("US");
                        input.setText(ChatGptSettings.getRegionCountry());
                        new AlertDialog.Builder(hostActivity)
                                .setTitle(ChatGptI18n.t("2-Letter ISO Country Code", "Mã quốc gia ISO 2 ký tự"))
                                .setView(input)
                                .setPositiveButton(ChatGptI18n.t("Save", "Lưu"), (dd, ww) -> {
                                    String val = input.getText().toString().trim().toUpperCase(java.util.Locale.ROOT);
                                    if (val.length() == 2) {
                                        ChatGptSettings.setRegionCountry(val);
                                        showRestartBanner();
                                        buildUi();
                                    }
                                })
                                .setNegativeButton(android.R.string.cancel, null)
                                .show();
                    } else {
                        ChatGptSettings.setRegionCountry(codes[which]);
                        showRestartBanner();
                        buildUi();
                    }
                })
                .show();
    }

    private void showRegionTimeZonePicker() {
        String[] labels = {
                ChatGptI18n.t("System Default (no override)", "Mặc định hệ thống (không đổi)"),
                "America/New_York",
                "America/Los_Angeles",
                "Europe/London",
                "Europe/Berlin",
                "Asia/Tokyo",
                "Asia/Singapore",
                "Asia/Ho_Chi_Minh"
        };
        String[] values = {
                "", "America/New_York", "America/Los_Angeles", "Europe/London",
                "Europe/Berlin", "Asia/Tokyo", "Asia/Singapore", "Asia/Ho_Chi_Minh"
        };
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Spoof TimeZone", "Chọn múi giờ giả lập"))
                .setItems(labels, (d, which) -> {
                    ChatGptSettings.setRegionTimeZone(values[which]);
                    showRestartBanner();
                    buildUi();
                })
                .show();
    }

    private void showLocalStatsDialog() {
        Toast.makeText(hostActivity,
                ChatGptI18n.t("Computing local ChatGPT stats...", "Đang thống kê SQLite cục bộ..."),
                Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            ChatGptExporter.LocalChatStats stats = ChatGptExporter.computeLocalChatStats(hostActivity);
            String kb = String.format(java.util.Locale.US, "%.1f KB", stats.dbSizeBytes / 1024.0);
            String summary = ChatGptI18n.t(
                    "Cached conversations: " + stats.chatCount
                            + "\nStored messages: " + stats.messageCount
                            + "\nSampled words (up to 100 chats): " + stats.wordCount
                            + "\nEstimated tokens: ~" + stats.estimatedTokens
                            + "\nLocal SQLite DB size: " + kb,
                    "Số đoạn chat đã lưu cục bộ: " + stats.chatCount
                            + "\nTổng số tin nhắn lưu trữ: " + stats.messageCount
                            + "\nTổng số từ (mẫu tối đa 100 chat): " + stats.wordCount
                            + "\nƯớc tính token: ~" + stats.estimatedTokens
                            + "\nDung lượng SQLite cục bộ: " + kb
            );
            hostActivity.runOnUiThread(() -> showAlert(new AlertDialog.Builder(hostActivity)
                    .setTitle(ChatGptI18n.t("Local Chat Analytics", "Thống kê lịch sử chat cục bộ"))
                    .setMessage(summary)
                    .setPositiveButton(ChatGptI18n.t("Copy", "Sao chép"), (d, w) -> copyText(summary, true))
                    .setNegativeButton(android.R.string.ok, null)));
        }, "zaxor-cg-stats").start();
    }

    private void showCodeExtractorDialog() {
        new Thread(() -> {
            List<ChatGptExporter.CodeBlock> blocks = ChatGptExporter.loadCodeBlocks(hostActivity, null);
            hostActivity.runOnUiThread(() -> {
                if (hostActivity.isFinishing() || hostActivity.isDestroyed()) {
                    return;
                }
                if (blocks.isEmpty()) {
                    Toast.makeText(hostActivity,
                            ChatGptI18n.t("No fenced code blocks found in the active cached chat.",
                                    "Không tìm thấy khối mã nguồn nào trong đoạn chat cục bộ hiện tại."),
                            Toast.LENGTH_LONG).show();
                    return;
                }
                String[] items = new String[blocks.size() + 1];
                items[0] = ChatGptI18n.t("Copy ALL " + blocks.size() + " code blocks",
                        "Sao chép TẤT CẢ " + blocks.size() + " khối mã nguồn");
                for (int i = 0; i < blocks.size(); i++) {
                    ChatGptExporter.CodeBlock b = blocks.get(i);
                    String firstLine = b.code.split("\\r?\\n", 2)[0].trim();
                    if (firstLine.length() > 42) {
                        firstLine = firstLine.substring(0, 42) + "...";
                    }
                    items[i + 1] = "#" + (i + 1) + " [" + b.language + "] " + firstLine;
                }
                showAlert(new AlertDialog.Builder(hostActivity)
                        .setTitle(ChatGptI18n.t("Extracted Code Blocks (" + blocks.size() + ")",
                                "Khối mã nguồn đã tách (" + blocks.size() + ")"))
                        .setItems(items, (d, which) -> {
                            if (which == 0) {
                                StringBuilder all = new StringBuilder();
                                for (ChatGptExporter.CodeBlock b : blocks) {
                                    all.append("```").append(b.language).append('\n')
                                            .append(b.code).append("\n```\n\n");
                                }
                                copyText(all.toString().trim(), true);
                            } else {
                                copyText(blocks.get(which - 1).code, true);
                            }
                        })
                        .setNegativeButton(android.R.string.cancel, null));
            });
        }, "zaxor-cg-code-extract").start();
    }

    private void showStatsigExplorerDialog() {
        EditText queryInput = new EditText(hostActivity);
        queryInput.setHint(ChatGptI18n.t("Filter gate name (or leave empty to list all)",
                "Lọc tên cờ Statsig (để trống để xem toàn bộ)"));
        showAlert(new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Statsig Feature Flag Explorer", "Trình duyệt cờ Statsig"))
                .setView(queryInput)
                .setPositiveButton(ChatGptI18n.t("Browse", "Xem danh sách"), (d, w) ->
                        showStatsigGateListDialog(queryInput.getText().toString()))
                .setNeutralButton(ChatGptI18n.t("+ Add Override", "+ Thêm ép cờ"), (d, w) ->
                        showAddStatsigOverrideDialog())
                .setNegativeButton(ChatGptI18n.t("Clear Overrides", "Xóa hết ép cờ"), (d, w) -> {
                    ChatGptStatsig.clearOverrides();
                    Toast.makeText(hostActivity,
                            ChatGptI18n.t("Cleared all Statsig overrides", "Đã xóa toàn bộ ghi đè Statsig"),
                            Toast.LENGTH_SHORT).show();
                    buildUi();
                }));
    }

    private void showStatsigGateListDialog(String query) {
        List<ChatGptStatsig.GateEntry> entries = ChatGptStatsig.listGates(query);
        if (entries.isEmpty()) {
            Toast.makeText(hostActivity,
                    ChatGptI18n.t("No Statsig gates observed yet. Navigate around ChatGPT and check again.",
                            "Chưa ghi nhận cờ Statsig nào. Hãy thao tác trong ChatGPT rồi mở lại."),
                    Toast.LENGTH_LONG).show();
            return;
        }
        int cap = Math.min(entries.size(), 120);
        String[] labels = new String[cap];
        for (int i = 0; i < cap; i++) {
            ChatGptStatsig.GateEntry e = entries.get(i);
            String state = e.overrideValue != null
                    ? (e.overrideValue ? "FORCED ON" : "FORCED OFF")
                    : (e.serverValue ? "on" : "off");
            labels[i] = "[" + state + "] " + e.name;
        }
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Statsig Gates (" + entries.size() + ")",
                        "Danh sách cờ Statsig (" + entries.size() + ")"))
                .setItems(labels, (d, which) -> {
                    ChatGptStatsig.GateEntry chosen = entries.get(which);
                    String[] actions = {
                            ChatGptI18n.t("Force TRUE", "Ép BẬT (true)"),
                            ChatGptI18n.t("Force FALSE", "Ép TẮT (false)"),
                            ChatGptI18n.t("Reset to Server Default (" + chosen.serverValue + ")",
                                    "Về mặc định máy chủ (" + chosen.serverValue + ")"),
                            ChatGptI18n.t("Copy Gate Name", "Sao chép tên cờ")
                    };
                    new AlertDialog.Builder(hostActivity)
                            .setTitle(chosen.name)
                            .setItems(actions, (dd, act) -> {
                                if (act == 0) {
                                    ChatGptStatsig.setOverride(chosen.name, Boolean.TRUE);
                                    showRestartBanner();
                                    buildUi();
                                } else if (act == 1) {
                                    ChatGptStatsig.setOverride(chosen.name, Boolean.FALSE);
                                    showRestartBanner();
                                    buildUi();
                                } else if (act == 2) {
                                    ChatGptStatsig.setOverride(chosen.name, null);
                                    showRestartBanner();
                                    buildUi();
                                } else {
                                    copyText(chosen.name);
                                }
                            })
                            .show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showAddStatsigOverrideDialog() {
        EditText nameInput = new EditText(hostActivity);
        nameInput.setHint("e.g. android_debug_menu");
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Override Statsig Gate", "Ghi đè cờ Statsig"))
                .setView(nameInput)
                .setPositiveButton(ChatGptI18n.t("Force TRUE", "Ép BẬT"), (d, w) -> {
                    String name = nameInput.getText().toString().trim();
                    if (!name.isEmpty()) {
                        ChatGptStatsig.setOverride(name, Boolean.TRUE);
                        showRestartBanner();
                        buildUi();
                    }
                })
                .setNeutralButton(ChatGptI18n.t("Force FALSE", "Ép TẮT"), (d, w) -> {
                    String name = nameInput.getText().toString().trim();
                    if (!name.isEmpty()) {
                        ChatGptStatsig.setOverride(name, Boolean.FALSE);
                        showRestartBanner();
                        buildUi();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private String amoledPresetLabel() {
        String p = ChatGptSettings.getAmoledPreset();
        if (ChatGptSettings.AMOLED_PRESET_MIDNIGHT.equals(p)) {
            return ChatGptI18n.t("Midnight", "Xanh đêm");
        }
        if (ChatGptSettings.AMOLED_PRESET_OBSIDIAN.equals(p)) {
            return "Obsidian";
        }
        return ChatGptI18n.t("Pure Black", "Đen tuyền");
    }

    private String orientationModeLabel() {
        String m = ChatGptSettings.getOrientationMode();
        if (ChatGptSettings.ORIENTATION_PORTRAIT.equals(m)) {
            return ChatGptI18n.t("Portrait", "Dọc");
        }
        if (ChatGptSettings.ORIENTATION_LANDSCAPE.equals(m)) {
            return ChatGptI18n.t("Landscape", "Ngang");
        }
        if (ChatGptSettings.ORIENTATION_SYSTEM.equals(m)) {
            return ChatGptI18n.t("System", "Hệ thống");
        }
        return ChatGptI18n.t("Auto-Rotate", "Tự xoay");
    }

    private void showLockTimeoutPicker() {
        String[] labels = {
                ChatGptI18n.t("Immediate (0s)", "Ngay lập tức (0 giây)"),
                ChatGptI18n.t("30 seconds", "30 giây"),
                ChatGptI18n.t("1 minute", "1 phút"),
                ChatGptI18n.t("5 minutes", "5 phút"),
                ChatGptI18n.t("15 minutes", "15 phút"),
                ChatGptI18n.t("Test Lock Screen Now", "Thử màn hình khóa ngay")
        };
        int[] values = {0, 30, 60, 300, 900, -1};
        new AlertDialog.Builder(hostActivity)
                .setTitle(ChatGptI18n.t("Biometric / PIN App Lock", "Khóa ứng dụng vân tay / PIN"))
                .setItems(labels, (d, which) -> {
                    if (values[which] < 0) {
                        dismiss();
                        ChatGptAppLock.triggerManualLock(hostActivity);
                    } else {
                        ChatGptSettings.setLockTimeoutSec(values[which]);
                        buildUi();
                    }
                })
                .show();
    }

    private String lockTimeoutLabel() {
        int sec = ChatGptSettings.getLockTimeoutSec();
        if (sec == 0) return ChatGptI18n.t("Immediate", "Ngay lập tức");
        if (sec < 60) return sec + "s";
        return (sec / 60) + " min";
    }

    private String regionTimeZoneLabel() {
        String tz = ChatGptSettings.getRegionTimeZone();
        return tz == null || tz.isEmpty() ? ChatGptI18n.t("System", "Hệ thống") : tz;
    }

    private String copyModeLabel() {
        String m = ChatGptSettings.getCopyMode();
        if (ChatGptSettings.COPY_MODE_STRIP_CITATIONS.equals(m)) {
            return ChatGptI18n.t("Strip citations", "Xóa nguồn rác");
        }
        if (ChatGptSettings.COPY_MODE_PLAIN.equals(m)) {
            return ChatGptI18n.t("Plain text", "Văn bản thuần");
        }
        return ChatGptI18n.t("Plain + Clean links", "Thuần + Lọc link");
    }

    private String captureModeLabel() {
        return ChatGptSettings.CAPTURE_MODE_ALLOW.equals(ChatGptSettings.getScreenCaptureMode())
                ? ChatGptI18n.t("Allow", "Cho phép")
                : ChatGptI18n.t("Block (FLAG_SECURE)", "Chặn (FLAG_SECURE)");
    }

    private void copyText(String text) {
        copyText(text, false);
    }

    private void copyText(String text, boolean sensitive) {
        try {
            ClipboardManager cm = (ClipboardManager) hostActivity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                ClipData clip = ClipData.newPlainText("ChatGPT X0R", text);
                if (sensitive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PersistableBundle extras = new PersistableBundle();
                    extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
                    clip.getDescription().setExtras(extras);
                }
                cm.setPrimaryClip(clip);
                Toast.makeText(hostActivity, ChatGptI18n.t("Copied to clipboard", "Đã sao chép vào bộ nhớ tạm"),
                        Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            ChatGptLogger.error("Copy", "Clipboard write failed", t);
        }
    }
}
