// extensions/soundcloud/src/main/java/app/zaxor/extension/soundcloud/SoundCloudSettingsDialog.java
// Java / Android API 26+ / Bilingual Zaxor SoundCloud Settings Hub with Audio Studio, Accessibility DSP, Glass Tuner, Stats, Comfort & JSON Backup

package app.zaxor.extension.soundcloud;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import app.zaxor.extension.soundcloud.audio.SoundCloudAudioStudio;
import app.zaxor.extension.soundcloud.audio.SoundCloudAbLoop;
import app.zaxor.extension.soundcloud.audio.SoundCloudListeningStats;
import app.zaxor.extension.soundcloud.audio.SoundCloudLyrics;
import app.zaxor.extension.soundcloud.audio.SoundCloudMixAudio;
import app.zaxor.extension.soundcloud.audio.SoundCloudNoisyGuard;
import app.zaxor.extension.soundcloud.audio.SoundCloudPlayMode;
import app.zaxor.extension.soundcloud.audio.SoundCloudPlaybackSpeed;
import app.zaxor.extension.soundcloud.audio.SoundCloudStreamCache;
import app.zaxor.extension.soundcloud.dsp.EffectParams;
import app.zaxor.extension.soundcloud.sleeptimer.SleepTimerDialog;
import app.zaxor.extension.soundcloud.sleeptimer.SleepTimerEngine;
import app.zaxor.extension.soundcloud.sleeptimer.SleepTimerMath;
import app.zaxor.extension.soundcloud.ui.SoundCloudWaveformColor;

public final class SoundCloudSettingsDialog extends Dialog {

    private static final int ACCENT = 0xFFFF5500;

    private final Activity host;
    private final float density;
    private final boolean dark;
    private final int bgColor;
    private final int cardColor;
    private final int textColor;
    private final int subColor;
    private final int chipColor;

    private LinearLayout listContainer;
    private String searchQuery = "";

    public SoundCloudSettingsDialog(Activity activity) {
        super(activity);
        this.host = activity;
        this.density = activity.getResources().getDisplayMetrics().density;
        this.dark = (activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        this.bgColor = dark ? 0xFF0E0E10 : 0xFFF5F5F7;
        this.cardColor = dark ? 0xFF1A1A1E : 0xFFFFFFFF;
        this.textColor = dark ? 0xFFF4F4F6 : 0xFF141416;
        this.subColor = dark ? 0xFFA1A1AA : 0xFF64646D;
        this.chipColor = dark ? 0xFF28282E : 0xFFE6E6EA;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        buildRoot();
        Window w = getWindow();
        if (w != null) {
            DisplayMetrics dm = host.getResources().getDisplayMetrics();
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(Math.min(dp(440), dm.widthPixels - dp(20)), Math.min(dp(760), (int) (dm.heightPixels * 0.90f)));
        }
    }

    private void buildRoot() {
        LinearLayout root = new LinearLayout(host);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(rounded(bgColor, 22));
        root.setPadding(dp(16), dp(14), dp(16), dp(14));

        // Header bar
        LinearLayout header = new LinearLayout(host);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(host);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = label("SoundCloud X0R", 19, textColor, true);
        TextView subtitle = label(
                SoundCloudI18n.t("v" + BuildConfig.BUNDLE_VERSION + " · Studio, UI & Accessibility Suite",
                        "v" + BuildConfig.BUNDLE_VERSION + " · Phòng thu, Giao diện & Tiện ích"),
                11.5f, subColor, false);
        titleCol.addView(title);
        titleCol.addView(subtitle);
        header.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView langBtn = pillButton(langBadge(), chipColor, textColor, v -> {
            cycleLanguage();
            buildRoot();
        });
        header.addView(langBtn);

        TextView closeBtn = pillButton("✕", chipColor, textColor, v -> dismiss());
        LinearLayout.LayoutParams closeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        closeLp.leftMargin = dp(8);
        header.addView(closeBtn, closeLp);
        root.addView(header);

        // Search input
        EditText search = new EditText(host);
        search.setHint(SoundCloudI18n.t("Search settings…", "Tìm kiếm cài đặt (không dấu)…"));
        search.setHintTextColor(subColor);
        search.setTextColor(textColor);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        search.setSingleLine(true);
        search.setPadding(dp(12), dp(9), dp(12), dp(9));
        search.setBackground(rounded(cardColor, 14));
        search.setText(searchQuery);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                populateList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        LinearLayout.LayoutParams searchLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.topMargin = dp(10);
        searchLp.bottomMargin = dp(10);
        root.addView(search, searchLp);

        // Scrollable content
        ScrollView scroll = new ScrollView(host);
        scroll.setVerticalScrollBarEnabled(false);
        listContainer = new LinearLayout(host);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        populateList();
        setContentView(root);
    }

    private void populateList() {
        listContainer.removeAllViews();
        String folded = SoundCloudI18n.foldForSearch(searchQuery.trim());

        if (folded.isEmpty()) {
            addMasterPauseCard();
            addQuickToolsCard();
        }

        for (SoundCloudPatchFeature.Section section : SoundCloudPatchFeature.Section.values()) {
            List<SoundCloudPatchFeature> matched = new ArrayList<>();
            for (SoundCloudPatchFeature f : SoundCloudPatchFeature.values()) {
                if (f.section != section) continue;
                if (matchesSearch(f, folded)) matched.add(f);
            }
            if (matched.isEmpty()) continue;

            TextView secHeader = label(
                    SoundCloudI18n.t(section.titleEn, section.titleVi).toUpperCase(Locale.ROOT),
                    11.5f, ACCENT, true);
            LinearLayout.LayoutParams secLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            secLp.topMargin = dp(12);
            secLp.bottomMargin = dp(6);
            listContainer.addView(secHeader, secLp);

            LinearLayout card = new LinearLayout(host);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(rounded(cardColor, 16));
            card.setPadding(dp(12), dp(4), dp(12), dp(4));

            for (int i = 0; i < matched.size(); i++) {
                if (i > 0) card.addView(divider());
                card.addView(buildFeatureRow(matched.get(i)));
            }
            listContainer.addView(card);
        }

        if (folded.isEmpty()) {
            addBackupAndDiagnosticsCard();
        }
    }

    private void addMasterPauseCard() {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(rounded(cardColor, 16));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));

        LinearLayout textCol = new LinearLayout(host);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.addView(label(SoundCloudI18n.t("Master Pause", "Tạm dừng toàn bộ bản vá"), 14.5f, textColor, true));
        textCol.addView(label(
                SoundCloudI18n.t("Temporarily restores stock behavior across all live hooks",
                        "Tạm tắt toàn bộ hook trực tiếp để khôi phục hành vi gốc"),
                11.5f, subColor, false));
        card.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(host);
        sw.setChecked(SoundCloudSettings.isMasterPaused());
        sw.setOnCheckedChangeListener((b, checked) -> {
            SoundCloudSettings.setMasterPaused(checked);
            SoundCloudAudioStudio.publish();
            SoundCloudPlaybackSpeed.onSettingChanged();
            SoundCloudRuntime.refreshScreenComfortOnCurrent();
        });
        card.addView(sw);
        listContainer.addView(card);
    }

    private void addQuickToolsCard() {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(cardColor, 16));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(10);

        card.addView(label(SoundCloudI18n.t("Studio & Tuning Panels", "Bảng điều khiển chuyên sâu"), 13, ACCENT, true));

        addToolRow(card,
                SoundCloudI18n.t("Audio Studio (EQ · Balance · Mono · Speed · Crossfade)",
                        "Phòng thu (EQ · Cân bằng · Mono · Tốc độ · Chuyển bài)"),
                audioSummary(),
                v -> showAudioStudioDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Sleep timer", "Hẹn giờ tắt nhạc"),
                sleepSummary(),
                v -> {
                    dismiss();
                    SleepTimerDialog.show(host);
                });

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Local listening stats", "Thống kê nghe nhạc trên máy"),
                SoundCloudListeningStats.getTotalPlays() + " · "
                        + SoundCloudListeningStats.formatDuration(SoundCloudListeningStats.getTotalListenedMs()),
                v -> showListeningStatsDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Liquid Glass tuner", "Tinh chỉnh Kính lỏng"),
                SoundCloudSettings.getGlassTransparency() + "% · Blur " + SoundCloudSettings.getGlassBlurDp() + "dp",
                v -> showGlassTunerDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Stream cache & retention", "Bộ nhớ đệm nhạc"),
                cacheSummary(),
                v -> showStreamCacheDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Bottom bar tabs & start tab", "Thanh điều hướng & Tab mặc định"),
                bottomBarSummary(),
                v -> showBottomBarDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Waveform accent color", "Màu sóng nhạc"),
                String.format(Locale.ROOT, "#%06X", SoundCloudSettings.getWaveformAccentColor() & 0xFFFFFF),
                v -> showWaveformColorDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Display comfort & Night dimmer", "Giữ sáng & Giảm sáng ban đêm"),
                comfortSummary(),
                v -> showScreenComfortDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Battery polling interval", "Chu kỳ kiểm tra nền tiết kiệm pin"),
                SoundCloudSettings.getInboxPollSeconds() + "s",
                v -> showBatteryPollingDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("SoundCloud Go+ & Ad/Upsell Controls", "Điều khiển Go+, Quảng cáo & Chào bán"),
                goSummary(),
                v -> showSoundCloudGoDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("A-B Loop", "Lặp đoạn A-B"),
                SoundCloudAbLoop.getStatusSummary(),
                v -> showAbLoopDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Shake controls", "Điều khiển lắc máy"),
                shakeSummary(),
                v -> showShakeDialog());

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Synced Lyrics (LRCLIB)", "Lời bài hát đồng bộ (LRCLIB)"),
                SoundCloudLyrics.getCurrentTrackSummary(),
                v -> SoundCloudLyrics.showLyricsDialog(host));

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Play Mode (Order · Repeat · Shuffle)", "Chế độ phát (Thứ tự · Lặp · Trộn)"),
                SoundCloudPlayMode.getCurrentModeSummary(),
                v -> {
                    String next = SoundCloudPlayMode.cyclePlayMode();
                    if (next != null) {
                        Toast.makeText(host, SoundCloudI18n.t("Play mode: ", "Chế độ phát: ") + next, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(host, SoundCloudI18n.t("Start a track first to switch play mode", "Hãy phát 1 bài trước để đổi chế độ phát"), Toast.LENGTH_SHORT).show();
                    }
                    populateList();
                });

        card.addView(divider());
        addToolRow(card,
                SoundCloudI18n.t("Account Switcher", "Chuyển đổi tài khoản"),
                SoundCloudAccountSwitch.getAccountSummary(),
                v -> SoundCloudAccountSwitch.showAccountSwitcherDialog(host));

        listContainer.addView(card, cardLp);
    }

    private void addBackupAndDiagnosticsCard() {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(rounded(cardColor, 16));
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.topMargin = dp(12);
        cardLp.bottomMargin = dp(6);

        card.addView(label(SoundCloudI18n.t("Backup, Reset & Diagnostics", "Sao lưu, Đặt lại & Chẩn đoán"), 13, ACCENT, true));
        card.addView(label(
                SoundCloudI18n.t("DSP: ", "DSP: ") + SoundCloudAudioStudio.getTelemetrySummary()
                        + " · " + SoundCloudI18n.t("Applied: ", "Đã nạp: ")
                        + SoundCloudSettings.getAppliedFeatureCount() + "/" + SoundCloudPatchFeature.values().length,
                11f, subColor, false), topMargin(4));

        LinearLayout row1 = new LinearLayout(host);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(8);

        TextView exportBtn = pillButton(SoundCloudI18n.t("Copy JSON", "Sao lưu JSON"), chipColor, textColor, v -> {
            String json = SoundCloudSettings.exportBackupJson();
            ClipboardManager cm = (ClipboardManager) host.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("SoundCloud X0R Settings", json));
            Toast.makeText(host, SoundCloudI18n.t("Settings JSON copied to clipboard", "Đã sao chép JSON cài đặt"), Toast.LENGTH_SHORT).show();
        });
        TextView importBtn = pillButton(SoundCloudI18n.t("Import JSON", "Khôi phục JSON"), chipColor, textColor, v -> showImportJsonDialog());

        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bLp.rightMargin = dp(6);
        row1.addView(exportBtn, bLp);
        row1.addView(importBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row1, rowLp);

        LinearLayout row2 = new LinearLayout(host);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        TextView logBtn = pillButton(SoundCloudI18n.t("Logs & Health", "Nhật ký & Sức khỏe"), chipColor, textColor, v -> showLogsDialog());
        TextView resetBtn = pillButton(SoundCloudI18n.t("Reset Defaults", "Đặt lại mặc định"), chipColor, ACCENT, v -> confirmResetAll());
        row2.addView(logBtn, bLp);
        row2.addView(resetBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row2, rowLp);

        listContainer.addView(card, cardLp);
    }

    private View buildFeatureRow(SoundCloudPatchFeature f) {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        LinearLayout col = new LinearLayout(host);
        col.setOrientation(LinearLayout.VERTICAL);

        String badge = f.toggleMode == SoundCloudPatchFeature.ToggleMode.LIVE ? ""
                : f.toggleMode == SoundCloudPatchFeature.ToggleMode.RESTART
                ? SoundCloudI18n.t(" · Restart", " · Khởi động lại")
                : SoundCloudI18n.t(" · Patch-time", " · Khi vá");
        col.addView(label(SoundCloudI18n.t(f.titleEn, f.titleVi) + badge, 13.8f, textColor, true));
        col.addView(label(SoundCloudI18n.t(f.summaryEn, f.summaryVi), 11.5f, subColor, false));
        row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (f.prefKey != null) {
            Switch sw = new Switch(host);
            sw.setChecked(SoundCloudSettings.isFeatureEnabled(f));
            sw.setOnCheckedChangeListener((b, checked) -> {
                SoundCloudSettings.setFeatureEnabled(f, checked);
                if (f == SoundCloudPatchFeature.SOFTWARE_EQUALIZER) SoundCloudAudioStudio.publish();
                else if (f == SoundCloudPatchFeature.PLAYBACK_SPEED_PITCH) SoundCloudPlaybackSpeed.onSettingChanged();
                else if (f == SoundCloudPatchFeature.PLAY_ALONG_WITH_OTHER_APPS) SoundCloudMixAudio.onSettingChanged(checked);
                else if (f == SoundCloudPatchFeature.SCREEN_COMFORT) SoundCloudRuntime.refreshScreenComfortOnCurrent();
                if (f.toggleMode == SoundCloudPatchFeature.ToggleMode.RESTART) {
                    Toast.makeText(host,
                            SoundCloudI18n.t("Restart SoundCloud to apply changes", "Khởi động lại SoundCloud để áp dụng"),
                            Toast.LENGTH_SHORT).show();
                }
            });
            row.addView(sw);
        } else {
            TextView tag = label(
                    SoundCloudSettings.isApplied(f)
                            ? SoundCloudI18n.t("ACTIVE", "ĐÃ BẬT")
                            : SoundCloudI18n.t("PATCH", "KHI VÁ"),
                    11f, ACCENT, true);
            row.addView(tag);
        }
        return row;
    }

    // ---- Sub-dialogs ----

    private void showAudioStudioDialog() {
        ScrollView scroll = new ScrollView(host);
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(14), dp(18), dp(14));
        scroll.addView(box);

        Switch eqSw = new Switch(host);
        eqSw.setText(SoundCloudI18n.t("Enable 10-band Equalizer", "Bật Equalizer 10 dải tần"));
        eqSw.setChecked(SoundCloudSettings.getBoolean(SoundCloudSettings.KEY_EQ_ENABLED, false));
        eqSw.setOnCheckedChangeListener((b, c) -> {
            SoundCloudSettings.setEqEnabled(c);
            SoundCloudAudioStudio.publish();
        });
        box.addView(eqSw);

        TextView presetBtn = pillButton(
                "Preset: " + SoundCloudSettings.getEqPreset().toUpperCase(Locale.ROOT),
                chipColor, textColor, v -> {
                    List<SoundCloudAudioStudio.EqPreset> all = new ArrayList<>(SoundCloudAudioStudio.PRESETS.values());
                    String[] labels = new String[all.size()];
                    for (int i = 0; i < all.size(); i++) {
                        labels[i] = SoundCloudI18n.t(all.get(i).nameEn, all.get(i).nameVi);
                    }
                    new AlertDialog.Builder(host)
                            .setTitle(SoundCloudI18n.t("EQ Presets (14)", "Chọn Preset EQ (14)"))
                            .setItems(labels, (d, which) -> {
                                SoundCloudAudioStudio.applyPreset(all.get(which).id);
                                Toast.makeText(host, labels[which], Toast.LENGTH_SHORT).show();
                                populateList();
                            })
                            .show();
                });
        box.addView(presetBtn, topMargin(8));

        // Preamp (-18..+18 dB)
        TextView preampLbl = label(String.format(Locale.ROOT, "Preamp: %+.1f dB", SoundCloudSettings.getPreampDb()), 13, textColor, true);
        box.addView(preampLbl, topMargin(10));
        SeekBar preampBar = new SeekBar(host);
        preampBar.setMax(72);
        preampBar.setProgress(SoundCloudSettings.getInt(SoundCloudSettings.KEY_PREAMP_DB, 0) + 36);
        preampBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            int half = p - 36;
            SoundCloudSettings.setPreampHalfDb(half);
            preampLbl.setText(String.format(Locale.ROOT, "Preamp: %+.1f dB", half / 2f));
            SoundCloudAudioStudio.publish();
        }));
        box.addView(preampBar);

        // Bass Boost 0..3
        TextView bassLbl = label("Bass Boost: " + strengthLabel(SoundCloudSettings.getBassLevel()), 13, textColor, true);
        box.addView(bassLbl, topMargin(8));
        SeekBar bassBar = new SeekBar(host);
        bassBar.setMax(3);
        bassBar.setProgress(SoundCloudSettings.getBassLevel());
        bassBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            SoundCloudSettings.setBassLevel(p);
            bassLbl.setText("Bass Boost: " + strengthLabel(p));
            SoundCloudAudioStudio.publish();
        }));
        box.addView(bassBar);

        // Reverb 0..3
        TextView revLbl = label("Schroeder Reverb: " + strengthLabel(SoundCloudSettings.getReverbLevel()), 13, textColor, true);
        box.addView(revLbl, topMargin(8));
        SeekBar revBar = new SeekBar(host);
        revBar.setMax(3);
        revBar.setProgress(SoundCloudSettings.getReverbLevel());
        revBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            SoundCloudSettings.setReverbLevel(p);
            revLbl.setText("Schroeder Reverb: " + strengthLabel(p));
            SoundCloudAudioStudio.publish();
        }));
        box.addView(revBar);

        // Loudness Normalizer
        Switch normSw = new Switch(host);
        normSw.setText(SoundCloudI18n.t("Loudness Normalizer (-14 LUFS)", "Cân bằng âm lượng (-14 LUFS)"));
        normSw.setChecked(SoundCloudSettings.getBoolean(SoundCloudSettings.KEY_LOUDNESS_NORM, false));
        normSw.setOnCheckedChangeListener((b, c) -> {
            SoundCloudSettings.setLoudnessNormEnabled(c);
            SoundCloudAudioStudio.publish();
        });
        box.addView(normSw, topMargin(8));

        // Accessibility & Spatial section
        box.addView(label(SoundCloudI18n.t("Accessibility & Stereo Imaging", "Trợ năng & Không gian Stereo"), 12.5f, ACCENT, true), topMargin(12));

        Switch monoSw = new Switch(host);
        monoSw.setText(SoundCloudI18n.t("Mono Downmix (single-earbud accessibility)", "Trộn âm Mono (tiện đeo 1 bên tai nghe)"));
        monoSw.setChecked(SoundCloudSettings.isMonoDownmixEnabled());
        monoSw.setOnCheckedChangeListener((b, c) -> {
            SoundCloudSettings.setMonoDownmixEnabled(c);
            SoundCloudAudioStudio.publish();
        });
        box.addView(monoSw, topMargin(4));

        int bal = SoundCloudSettings.getStereoBalancePercent();
        TextView balLbl = label(SoundCloudI18n.t("L/R Balance: ", "Cân bằng Trái/Phải: ") + formatBalance(bal), 13, textColor, true);
        box.addView(balLbl, topMargin(8));
        SeekBar balBar = new SeekBar(host);
        balBar.setMax(200);
        balBar.setProgress(bal + 100);
        balBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            int pct = p - 100;
            SoundCloudSettings.setStereoBalancePercent(pct);
            balLbl.setText(SoundCloudI18n.t("L/R Balance: ", "Cân bằng Trái/Phải: ") + formatBalance(pct));
            SoundCloudAudioStudio.publish();
        }));
        box.addView(balBar);

        TextView widthLbl = label(SoundCloudI18n.t("Stereo Width: ", "Độ rộng Stereo: ") + SoundCloudSettings.getStereoWidthPercent() + "%", 13, textColor, true);
        box.addView(widthLbl, topMargin(8));
        SeekBar widthBar = new SeekBar(host);
        widthBar.setMax(100); // 50..150
        widthBar.setProgress(SoundCloudSettings.getStereoWidthPercent() - 50);
        widthBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            int pct = p + 50;
            SoundCloudSettings.setStereoWidthPercent(pct);
            widthLbl.setText(SoundCloudI18n.t("Stereo Width: ", "Độ rộng Stereo: ") + pct + "%");
            SoundCloudAudioStudio.publish();
        }));
        box.addView(widthBar);

        int ceilDb = Math.round(SoundCloudSettings.getSafeCeilingDb());
        TextView ceilLbl = label(SoundCloudI18n.t("Safe Volume Ceiling: ", "Giới hạn âm lượng bảo vệ tai: ") + ceilDb + " dB", 13, textColor, true);
        box.addView(ceilLbl, topMargin(8));
        SeekBar ceilBar = new SeekBar(host);
        ceilBar.setMax(12); // -12..0
        ceilBar.setProgress(ceilDb + 12);
        ceilBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            int db = p - 12;
            SoundCloudSettings.setSafeCeilingDb(db);
            ceilLbl.setText(SoundCloudI18n.t("Safe Volume Ceiling: ", "Giới hạn âm lượng bảo vệ tai: ") + db + " dB");
            SoundCloudAudioStudio.publish();
        }));
        box.addView(ceilBar);

        // Playback Speed & Crossfade
        box.addView(label(SoundCloudI18n.t("Speed & Crossfade", "Tốc độ & Chuyển bài"), 12.5f, ACCENT, true), topMargin(12));

        TextView spdLbl = label(SoundCloudI18n.t("Playback Speed: ", "Tốc độ phát: ") + SoundCloudSettings.getSpeedPercent() + "%", 13, textColor, true);
        box.addView(spdLbl, topMargin(6));
        SeekBar spdBar = new SeekBar(host);
        spdBar.setMax(150);
        spdBar.setProgress(SoundCloudSettings.getSpeedPercent() - 50);
        spdBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            int pct = p + 50;
            SoundCloudSettings.setSpeedPercent(pct);
            spdLbl.setText(SoundCloudI18n.t("Playback Speed: ", "Tốc độ phát: ") + pct + "%");
            SoundCloudPlaybackSpeed.onSettingChanged();
        }));
        box.addView(spdBar);

        Switch pitchSw = new Switch(host);
        pitchSw.setText(SoundCloudI18n.t("Link pitch to speed (Slowed / Nightcore)", "Gắn cao độ theo tốc độ (Slowed / Nightcore)"));
        pitchSw.setChecked(SoundCloudSettings.isPitchLinked());
        pitchSw.setOnCheckedChangeListener((b, c) -> {
            SoundCloudSettings.setPitchLinked(c);
            SoundCloudPlaybackSpeed.onSettingChanged();
        });
        box.addView(pitchSw, topMargin(4));

        TextView cfLbl = label(SoundCloudI18n.t("Crossfade Duration: ", "Thời lượng chuyển bài: ") + SoundCloudSettings.getCrossfadeSeconds() + "s", 13, textColor, true);
        box.addView(cfLbl, topMargin(8));
        SeekBar cfBar = new SeekBar(host);
        cfBar.setMax(8);
        cfBar.setProgress(SoundCloudSettings.getCrossfadeSeconds());
        cfBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            SoundCloudSettings.setCrossfadeSeconds(p);
            cfLbl.setText(SoundCloudI18n.t("Crossfade Duration: ", "Thời lượng chuyển bài: ") + p + "s");
        }));
        box.addView(cfBar);

        // 10-band quick sliders
        final float[] bands = SoundCloudSettings.getEqBands();
        box.addView(label(SoundCloudI18n.t("10-Band Fine Tuning (-12..+12 dB)", "Chỉnh chi tiết 10 dải tần (-12..+12 dB)"), 12.5f, ACCENT, true), topMargin(12));
        for (int i = 0; i < EffectParams.BANDS; i++) {
            final int bandIdx = i;
            String hz = EffectParams.BAND_HZ[i] >= 1000
                    ? ((int) (EffectParams.BAND_HZ[i] / 1000)) + "kHz"
                    : ((int) Math.round(EffectParams.BAND_HZ[i])) + "Hz";
            TextView bLbl = label(String.format(Locale.ROOT, "%s: %+.1f dB", hz, bands[i]), 11.5f, subColor, false);
            box.addView(bLbl);
            SeekBar bBar = new SeekBar(host);
            bBar.setMax(24);
            bBar.setProgress(Math.round(bands[i]) + 12);
            bBar.setOnSeekBarChangeListener(simpleSeek(p -> {
                bands[bandIdx] = p - 12f;
                bLbl.setText(String.format(Locale.ROOT, "%s: %+.1f dB", hz, bands[bandIdx]));
                SoundCloudSettings.setEqPreset("custom");
                SoundCloudSettings.setEqBands(bands);
                SoundCloudSettings.setEqEnabled(true);
                SoundCloudAudioStudio.publish();
            }));
            box.addView(bBar);
        }

        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Audio Studio", "Phòng thu âm thanh"))
                .setView(scroll)
                .setNeutralButton(SoundCloudI18n.t("Reset All", "Đặt lại"), (d, w) -> {
                    SoundCloudAudioStudio.applyPreset("flat");
                    SoundCloudSettings.setPreampHalfDb(0);
                    SoundCloudSettings.setBassLevel(0);
                    SoundCloudSettings.setReverbLevel(0);
                    SoundCloudSettings.setLoudnessNormEnabled(false);
                    SoundCloudSettings.setStereoBalancePercent(0);
                    SoundCloudSettings.setMonoDownmixEnabled(false);
                    SoundCloudSettings.setStereoWidthPercent(100);
                    SoundCloudSettings.setSafeCeilingDb(0);
                    SoundCloudSettings.setSpeedPercent(100);
                    SoundCloudSettings.setCrossfadeSeconds(4);
                    SoundCloudAudioStudio.publish();
                    SoundCloudPlaybackSpeed.onSettingChanged();
                    populateList();
                })
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), (d, w) -> populateList())
                .show();
    }

    private void showListeningStatsDialog() {
        StringBuilder sb = new StringBuilder();
        sb.append(SoundCloudI18n.t("Total listened: ", "Tổng thời lượng nghe: "))
                .append(SoundCloudListeningStats.formatDuration(SoundCloudListeningStats.getTotalListenedMs())).append('\n');
        sb.append(SoundCloudI18n.t("Completed plays (≥20s): ", "Lượt phát hoàn chỉnh (≥20s): "))
                .append(SoundCloudListeningStats.getTotalPlays()).append('\n');
        sb.append(SoundCloudI18n.t("Session tracks: ", "Bài đã mở trong phiên: "))
                .append(SoundCloudListeningStats.getSessionTrackCount()).append("\n\n");
        List<SoundCloudListeningStats.TrackStat> top = SoundCloudListeningStats.getTopTracks(8);
        if (top.isEmpty()) {
            sb.append(SoundCloudI18n.t("No local listens recorded yet.", "Chưa có lượt nghe nào được ghi nhận trên máy."));
        } else {
            sb.append(SoundCloudI18n.t("Top local tracks:\n", "Top bài nghe nhiều trên máy:\n"));
            for (int i = 0; i < top.size(); i++) {
                SoundCloudListeningStats.TrackStat s = top.get(i);
                sb.append(i + 1).append(". ").append(s.title)
                        .append(" (").append(s.plays).append("× · ")
                        .append(SoundCloudListeningStats.formatDuration(s.listenedMs)).append(")\n");
            }
        }
        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Local Listening Stats", "Thống kê nghe nhạc cục bộ"))
                .setMessage(sb.toString().trim())
                .setNeutralButton(SoundCloudI18n.t("Reset Stats", "Xóa thống kê"), (d, w) -> {
                    SoundCloudListeningStats.clearAll();
                    populateList();
                })
                .setPositiveButton(SoundCloudI18n.t("Close", "Đóng"), null)
                .show();
    }

    private void showGlassTunerDialog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(14), dp(18), dp(14));

        TextView trLbl = label(SoundCloudI18n.t("Transparency: ", "Độ trong suốt: ") + SoundCloudSettings.getGlassTransparency() + "%", 13, textColor, true);
        SeekBar trBar = new SeekBar(host);
        trBar.setMax(57);
        trBar.setProgress(SoundCloudSettings.getGlassTransparency() - 35);
        trBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            SoundCloudSettings.setGlassTransparency(p + 35);
            trLbl.setText(SoundCloudI18n.t("Transparency: ", "Độ trong suốt: ") + (p + 35) + "%");
        }));

        TextView blLbl = label("Blur: " + SoundCloudSettings.getGlassBlurDp() + " dp", 13, textColor, true);
        SeekBar blBar = new SeekBar(host);
        blBar.setMax(16);
        blBar.setProgress(SoundCloudSettings.getGlassBlurDp());
        blBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            SoundCloudSettings.setGlassBlurDp(p);
            blLbl.setText("Blur: " + p + " dp");
        }));

        TextView rfLbl = label(SoundCloudI18n.t("Refraction: ", "Độ khúc xạ: ") + SoundCloudSettings.getGlassRefractionDp() + " dp", 13, textColor, true);
        SeekBar rfBar = new SeekBar(host);
        rfBar.setMax(48);
        rfBar.setProgress(SoundCloudSettings.getGlassRefractionDp());
        rfBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            SoundCloudSettings.setGlassRefractionDp(p);
            rfLbl.setText(SoundCloudI18n.t("Refraction: ", "Độ khúc xạ: ") + p + " dp");
        }));

        TextView dpLbl = label(String.format(Locale.ROOT, "RGB Dispersion: %.2f", SoundCloudSettings.getGlassDispersion()), 13, textColor, true);
        SeekBar dpBar = new SeekBar(host);
        dpBar.setMax(200);
        dpBar.setProgress(Math.round(SoundCloudSettings.getGlassDispersion() * 100f));
        dpBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            SoundCloudSettings.setGlassDispersionPct(p);
            dpLbl.setText(String.format(Locale.ROOT, "RGB Dispersion: %.2f", p / 100f));
        }));

        box.addView(trLbl); box.addView(trBar);
        box.addView(blLbl, topMargin(8)); box.addView(blBar);
        box.addView(rfLbl, topMargin(8)); box.addView(rfBar);
        box.addView(dpLbl, topMargin(8)); box.addView(dpBar);

        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Liquid Glass Tuner", "Tinh chỉnh Kính lỏng"))
                .setView(box)
                .setNeutralButton(SoundCloudI18n.t("Default", "Mặc định"), (d, w) -> {
                    SoundCloudSettings.setGlassTransparency(75);
                    SoundCloudSettings.setGlassBlurDp(4);
                    SoundCloudSettings.setGlassRefractionDp(30);
                    SoundCloudSettings.setGlassDispersionPct(120);
                    populateList();
                })
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), (d, w) -> populateList())
                .show();
    }

    private void showStreamCacheDialog() {
        final int[] sizesMb = {0, 250, 512, 1024, 2048, 5120, 10240, 20480};
        String[] labels = {
                SoundCloudI18n.t("Stock default (120–500 MB)", "Mặc định gốc (120–500 MB)"),
                "250 MB", "512 MB", "1 GB", "2 GB", "5 GB", "10 GB", "20 GB"
        };
        int cur = SoundCloudSettings.getStreamCacheMb();
        int checked = 0;
        for (int i = 0; i < sizesMb.length; i++) if (sizesMb[i] == cur) checked = i;

        long usedMb = SoundCloudStreamCache.measureUsedBytes() / (1024L * 1024L);
        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Stream Cache (used: " + usedMb + " MB)", "Bộ nhớ đệm (đang dùng: " + usedMb + " MB)"))
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    SoundCloudSettings.setStreamCacheMb(sizesMb[which]);
                    populateList();
                })
                .setNeutralButton(SoundCloudI18n.t("Clear Cache Next Launch", "Xóa cache lần mở tới"), (d, w) -> {
                    SoundCloudStreamCache.requestClearOnNextLaunch();
                    Toast.makeText(host, SoundCloudI18n.t("Cache will clear on next restart", "Cache sẽ được dọn khi mở lại app"), Toast.LENGTH_SHORT).show();
                })
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), null)
                .show();
    }

    private void showBottomBarDialog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(14), dp(18), dp(14));

        addPrefSwitch(box, SoundCloudSettings.KEY_HIDE_TAB_HOME, false, SoundCloudI18n.t("Hide Home tab", "Ẩn tab Khám phá (Home)"));
        addPrefSwitch(box, SoundCloudSettings.KEY_HIDE_TAB_FEED, false, SoundCloudI18n.t("Hide Feed tab", "Ẩn tab Bảng tin (Feed)"));
        addPrefSwitch(box, SoundCloudSettings.KEY_HIDE_TAB_SEARCH, false, SoundCloudI18n.t("Hide Search tab", "Ẩn tab Tìm kiếm (Search)"));

        final String[] tabKeys = {"", "home", "feed", "search", "library"};
        final String[] tabLabels = {
                SoundCloudI18n.t("Start tab: Auto (first visible)", "Tab mặc định: Tự động"),
                SoundCloudI18n.t("Start tab: Home", "Tab mặc định: Khám phá (Home)"),
                SoundCloudI18n.t("Start tab: Feed", "Tab mặc định: Bảng tin (Feed)"),
                SoundCloudI18n.t("Start tab: Search", "Tab mặc định: Tìm kiếm (Search)"),
                SoundCloudI18n.t("Start tab: Library", "Tab mặc định: Thư viện (Library)")
        };
        TextView startBtn = pillButton(
                SoundCloudI18n.t("Default start tab: ", "Tab mở mặc định: ")
                        + (SoundCloudSettings.getStartTab().isEmpty() ? "AUTO" : SoundCloudSettings.getStartTab().toUpperCase(Locale.ROOT)),
                chipColor, textColor, v -> new AlertDialog.Builder(host)
                        .setTitle(SoundCloudI18n.t("Choose start tab", "Chọn tab khởi động"))
                        .setItems(tabLabels, (d, which) -> {
                            SoundCloudSettings.setStartTab(tabKeys[which]);
                            populateList();
                        }).show());
        box.addView(startBtn, topMargin(10));

        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Bottom Bar & Start Tab", "Thanh điều hướng & Tab mặc định"))
                .setView(box)
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), (d, w) -> populateList())
                .show();
    }

    private void showWaveformColorDialog() {
        String[] labels = SoundCloudI18n.isVietnamese()
                ? SoundCloudWaveformColor.PRESET_NAMES_VI
                : SoundCloudWaveformColor.PRESET_NAMES_EN;
        int cur = SoundCloudSettings.getWaveformAccentColor();
        int checked = -1;
        for (int i = 0; i < SoundCloudWaveformColor.PRESET_COLORS.length; i++) {
            if (SoundCloudWaveformColor.PRESET_COLORS[i] == cur) checked = i;
        }
        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Waveform Accent Color", "Chọn màu sóng nhạc"))
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    SoundCloudSettings.setWaveformAccentColor(SoundCloudWaveformColor.PRESET_COLORS[which]);
                    SoundCloudSettings.setFeatureEnabled(SoundCloudPatchFeature.CUSTOM_WAVEFORM_COLOR, true);
                    populateList();
                })
                .setNeutralButton(SoundCloudI18n.t("Custom #Hex", "Nhập mã #Hex"), (d, w) -> showCustomHexDialog())
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), null)
                .show();
    }

    private void showCustomHexDialog() {
        EditText input = new EditText(host);
        input.setHint("#00D2FF");
        input.setText(String.format(Locale.ROOT, "#%06X", SoundCloudSettings.getWaveformAccentColor() & 0xFFFFFF));
        input.setSingleLine(true);
        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Custom Waveform Color (#RRGGBB)", "Mã màu sóng nhạc (#RRGGBB)"))
                .setView(input)
                .setPositiveButton(SoundCloudI18n.t("Apply", "Áp dụng"), (d, w) -> {
                    try {
                        String raw = input.getText().toString().trim();
                        if (!raw.startsWith("#")) raw = "#" + raw;
                        int parsed = Color.parseColor(raw);
                        SoundCloudSettings.setWaveformAccentColor(0xFF000000 | (parsed & 0xFFFFFF));
                        SoundCloudSettings.setFeatureEnabled(SoundCloudPatchFeature.CUSTOM_WAVEFORM_COLOR, true);
                        populateList();
                    } catch (Throwable ignored) {
                        Toast.makeText(host, SoundCloudI18n.t("Invalid hex color", "Mã màu không hợp lệ"), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(SoundCloudI18n.t("Cancel", "Hủy"), null)
                .show();
    }

    private void showScreenComfortDialog() {
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18), dp(14), dp(18), dp(14));

        Switch awakeSw = new Switch(host);
        awakeSw.setText(SoundCloudI18n.t("Keep screen awake while open", "Giữ màn hình luôn sáng khi mở app"));
        awakeSw.setChecked(SoundCloudSettings.isFeatureEnabled(SoundCloudPatchFeature.SCREEN_COMFORT));
        awakeSw.setOnCheckedChangeListener((b, c) -> {
            SoundCloudSettings.setFeatureEnabled(SoundCloudPatchFeature.SCREEN_COMFORT, c);
            SoundCloudRuntime.refreshScreenComfortOnCurrent();
            populateList();
        });
        box.addView(awakeSw);

        int dim = SoundCloudSettings.getNightDimmerPercent();
        TextView dimLbl = label(SoundCloudI18n.t("Night Dimmer: ", "Giảm sáng ban đêm: ")
                + (dim == 0 ? SoundCloudI18n.t("Off", "Tắt") : dim + "%"), 13, textColor, true);
        box.addView(dimLbl, topMargin(10));
        SeekBar dimBar = new SeekBar(host);
        dimBar.setMax(50);
        dimBar.setProgress(dim);
        dimBar.setOnSeekBarChangeListener(simpleSeek(p -> {
            SoundCloudSettings.setNightDimmerPercent(p);
            dimLbl.setText(SoundCloudI18n.t("Night Dimmer: ", "Giảm sáng ban đêm: ")
                    + (p == 0 ? SoundCloudI18n.t("Off", "Tắt") : p + "%"));
            SoundCloudRuntime.refreshScreenComfortOnCurrent();
        }));
        box.addView(dimBar);

        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Display Comfort & Night Dimmer", "Tiện nghi hiển thị & Ban đêm"))
                .setView(box)
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), (d, w) -> populateList())
                .show();
    }

    private void showBatteryPollingDialog() {
        final int[] secs = {60, 120, 180, 300};
        String[] labels = {"60s (1 min)", "120s (2 min)", "180s (3 min · Recommended)", "300s (5 min)"};
        int cur = SoundCloudSettings.getInboxPollSeconds();
        int checked = 2;
        for (int i = 0; i < secs.length; i++) if (secs[i] == cur) checked = i;
        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Background Inbox Poll Interval", "Chu kỳ kiểm tra hộp thư nền"))
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    SoundCloudSettings.setInboxPollSeconds(secs[which]);
                    populateList();
                })
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), null)
                .show();
    }

    private void showImportJsonDialog() {
        EditText input = new EditText(host);
        input.setHint("{ \"format\": \"zaxor-soundcloud-settings\", ... }");
        input.setMinLines(4);
        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Paste Settings JSON", "Dán JSON cài đặt"))
                .setView(input)
                .setPositiveButton(SoundCloudI18n.t("Import", "Khôi phục"), (d, w) -> {
                    int n = SoundCloudSettings.importBackupJson(input.getText().toString());
                    if (n >= 0) {
                        SoundCloudAudioStudio.publish();
                        SoundCloudPlaybackSpeed.onSettingChanged();
                        SoundCloudRuntime.refreshScreenComfortOnCurrent();
                        Toast.makeText(host, SoundCloudI18n.t("Restored " + n + " settings", "Đã khôi phục " + n + " mục"), Toast.LENGTH_SHORT).show();
                        buildRoot();
                    } else {
                        Toast.makeText(host, SoundCloudI18n.t("Invalid backup JSON", "JSON sao lưu không hợp lệ"), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(SoundCloudI18n.t("Cancel", "Hủy"), null)
                .show();
    }

    private void confirmResetAll() {
        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Reset all SoundCloud X0R settings?", "Đặt lại toàn bộ cài đặt SoundCloud X0R?"))
                .setMessage(SoundCloudI18n.t(
                        "Restores every toggle, EQ band, Glass tuner, and preference to its safe default.",
                        "Khôi phục toàn bộ công tắc, EQ, Kính lỏng và tùy chọn về mặc định an toàn."))
                .setPositiveButton(SoundCloudI18n.t("Reset", "Đặt lại"), (d, w) -> {
                    SoundCloudSettings.resetAllToDefaults();
                    SoundCloudAudioStudio.publish();
                    SoundCloudPlaybackSpeed.onSettingChanged();
                    SoundCloudRuntime.refreshScreenComfortOnCurrent();
                    buildRoot();
                })
                .setNegativeButton(SoundCloudI18n.t("Cancel", "Hủy"), null)
                .show();
    }

    private void showLogsDialog() {
        String header = "Applied features: " + SoundCloudSettings.getAppliedFeatureCount()
                + "/" + SoundCloudPatchFeature.values().length
                + "\nDSP: " + SoundCloudAudioStudio.getTelemetrySummary()
                + "\nNoisyGuard triggers: " + SoundCloudNoisyGuard.getTriggerCount()
                + "\n---\n";
        String dump = header + SoundCloudLogger.dump();
        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Diagnostic Log & Health", "Nhật ký & Chẩn đoán"))
                .setMessage(dump)
                .setPositiveButton(SoundCloudI18n.t("Copy", "Sao chép"), (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) host.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("SoundCloud X0R Logs", dump));
                    Toast.makeText(host, SoundCloudI18n.t("Logs copied", "Đã sao chép nhật ký"), Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton(SoundCloudI18n.t("Clear", "Xóa"), (d, w) -> SoundCloudLogger.clear())
                .setNegativeButton(SoundCloudI18n.t("Close", "Đóng"), null)
                .show();
    }

    // ---- UI helpers ----

    private void showAbLoopDialog() {
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(10), dp(18), dp(6));

        TextView status = label(SoundCloudI18n.t("Current: ", "Hiện tại: ") + SoundCloudAbLoop.getStatusSummary(),
                13.5f, textColor, true);
        body.addView(status);

        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(12), 0, dp(4));
        TextView btnA = pillButton(SoundCloudI18n.t("Set A", "Đặt A"), chipColor, textColor, v -> {
            SoundCloudAbLoop.setPointA();
            status.setText(SoundCloudI18n.t("Current: ", "Hiện tại: ") + SoundCloudAbLoop.getStatusSummary());
        });
        TextView btnB = pillButton(SoundCloudI18n.t("Set B", "Đặt B"), ACCENT, Color.WHITE, v -> {
            SoundCloudAbLoop.setPointB();
            status.setText(SoundCloudI18n.t("Current: ", "Hiện tại: ") + SoundCloudAbLoop.getStatusSummary());
        });
        TextView btnClr = pillButton(SoundCloudI18n.t("Clear", "Xóa"), chipColor, textColor, v -> {
            SoundCloudAbLoop.clear();
            status.setText(SoundCloudI18n.t("Current: ", "Hiện tại: ") + SoundCloudAbLoop.getStatusSummary());
        });
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gap.leftMargin = dp(8);
        row.addView(btnA);
        row.addView(btnB, gap);
        row.addView(btnClr, gap);
        body.addView(row);

        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("A-B Loop", "Lặp đoạn A-B"))
                .setView(body)
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), (d, w) -> populateList())
                .show();
    }

    private void showShakeDialog() {
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(10), dp(18), dp(6));

        TextView actionBtn = pillButton(
                SoundCloudI18n.t("Action: ", "Hành động: ")
                        + ("play_pause".equals(SoundCloudSettings.getShakeAction())
                        ? SoundCloudI18n.t("Play / Pause", "Phát / Tạm dừng")
                        : SoundCloudI18n.t("Next track", "Chuyển bài")),
                chipColor, textColor, v -> {
                    String next = "play_pause".equals(SoundCloudSettings.getShakeAction()) ? "next" : "play_pause";
                    SoundCloudSettings.setShakeAction(next);
                    ((TextView) v).setText(SoundCloudI18n.t("Action: ", "Hành động: ")
                            + ("play_pause".equals(next)
                            ? SoundCloudI18n.t("Play / Pause", "Phát / Tạm dừng")
                            : SoundCloudI18n.t("Next track", "Chuyển bài")));
                });
        body.addView(actionBtn);

        TextView sensLabel = label(SoundCloudI18n.t("Sensitivity: ", "Độ nhạy: ") + strengthLabel(SoundCloudSettings.getShakeSensitivity() + 1),
                13, textColor, false);
        body.addView(sensLabel, topMargin(10));

        SeekBar seek = new SeekBar(host);
        seek.setMax(2);
        seek.setProgress(SoundCloudSettings.getShakeSensitivity());
        seek.setOnSeekBarChangeListener(simpleSeek(val -> {
            SoundCloudSettings.setShakeSensitivity(val);
            sensLabel.setText(SoundCloudI18n.t("Sensitivity: ", "Độ nhạy: ") + strengthLabel(val + 1));
        }));
        body.addView(seek, topMargin(4));

        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("Shake Controls", "Điều khiển lắc máy"))
                .setView(body)
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), (d, w) -> populateList())
                .show();
    }

    private void showSoundCloudGoDialog() {
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18), dp(10), dp(18), dp(6));

        addPrefSwitch(body, SoundCloudSettings.KEY_GO_PLAN_OVERRIDE, true,
                SoundCloudI18n.t("Local Go+ plan override", "Ghi đè gói Go+ cục bộ"));
        addPrefSwitch(body, SoundCloudSettings.KEY_GO_OFFLINE_SYNC, true,
                SoundCloudI18n.t("offline_sync flag (/configuration)", "Công tắc offline_sync (/configuration)"));
        addPrefSwitch(body, SoundCloudSettings.KEY_GO_NO_AUDIO_ADS, true,
                SoundCloudI18n.t("no_audio_ads flag (/configuration)", "Công tắc no_audio_ads (/configuration)"));
        addPrefSwitch(body, SoundCloudSettings.KEY_GO_HQ_AUDIO, true,
                SoundCloudI18n.t("hq_audio flag (/configuration)", "Công tắc hq_audio (/configuration)"));
        addPrefSwitch(body, SoundCloudSettings.KEY_GO_HIDE_UPSELLS, true,
                SoundCloudI18n.t("Hide Go upsell & plan conversion screens", "Ẩn màn hình chào bán Go & chuyển đổi gói"));
        addPrefSwitch(body, SoundCloudSettings.KEY_GO_DISABLE_ADS, true,
                SoundCloudI18n.t("Disable client ad requests & placements", "Tắt yêu cầu quảng cáo & vị trí hiển thị"));

        new AlertDialog.Builder(host)
                .setTitle(SoundCloudI18n.t("SoundCloud Go+ & Ad Controls", "Điều khiển Go+ & Quảng cáo"))
                .setView(body)
                .setPositiveButton(SoundCloudI18n.t("Done", "Xong"), (d, w) -> populateList())
                .show();
    }

    private void addPrefSwitch(LinearLayout parent, String key, boolean def, String title) {
        Switch sw = new Switch(host);
        sw.setText(title);
        sw.setChecked(SoundCloudSettings.getBoolean(key, def));
        sw.setOnCheckedChangeListener((b, c) -> SoundCloudSettings.putBoolean(key, c));
        parent.addView(sw, topMargin(4));
    }

    private void addToolRow(LinearLayout parent, String title, String value, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));
        row.setClickable(true);
        row.setOnClickListener(click);

        TextView t = label(title, 13.5f, textColor, false);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView v = label(value + " ›", 12, ACCENT, true);
        row.addView(v);
        parent.addView(row);
    }

    private boolean matchesSearch(SoundCloudPatchFeature f, String folded) {
        if (folded.isEmpty()) return true;
        String hay = SoundCloudI18n.foldForSearch(f.titleEn + " " + f.titleVi + " " + f.summaryEn + " " + f.summaryVi + " " + f.id);
        return hay.contains(folded);
    }

    private String langBadge() {
        String lang = SoundCloudSettings.getLanguage();
        if ("vi".equalsIgnoreCase(lang)) return "VI";
        if ("en".equalsIgnoreCase(lang)) return "EN";
        return "AUTO";
    }

    private void cycleLanguage() {
        String cur = SoundCloudSettings.getLanguage();
        if ("auto".equalsIgnoreCase(cur)) SoundCloudSettings.setLanguage("vi");
        else if ("vi".equalsIgnoreCase(cur)) SoundCloudSettings.setLanguage("en");
        else SoundCloudSettings.setLanguage("auto");
    }

    private String audioSummary() {
        String eq = SoundCloudSettings.isEqEnabled() ? SoundCloudSettings.getEqPreset() : "Off";
        String mono = SoundCloudSettings.isMonoDownmixEnabled() ? " · Mono" : "";
        return "EQ:" + eq + mono + " · " + SoundCloudSettings.getSpeedPercent() + "%";
    }

    private String sleepSummary() {
        if (SleepTimerEngine.isEndOfTrackArmed()) {
            return SoundCloudI18n.t("End of track", "Cuối bài");
        }
        return SleepTimerEngine.isRunning()
                ? SleepTimerMath.formatClock(SleepTimerEngine.remainingMillis())
                : SoundCloudI18n.t("Off", "Đang tắt");
    }

    private String cacheSummary() {
        int mb = SoundCloudSettings.getStreamCacheMb();
        if (mb <= 0) return SoundCloudI18n.t("Stock", "Gốc");
        return mb >= 1024 ? (mb / 1024) + " GB" : mb + " MB";
    }

    private String bottomBarSummary() {
        String start = SoundCloudSettings.getStartTab();
        return start.isEmpty() ? SoundCloudI18n.t("Auto", "Tự động") : start.toUpperCase(Locale.ROOT);
    }

    private String shakeSummary() {
        if (!SoundCloudSettings.isActive("shake_controls")) return SoundCloudI18n.t("Off", "Tắt");
        return "play_pause".equals(SoundCloudSettings.getShakeAction())
                ? SoundCloudI18n.t("Play/Pause", "Phát/Dừng")
                : SoundCloudI18n.t("Next", "Qua bài");
    }

    private String goSummary() {
        if (!SoundCloudGo.isEnabled()) return SoundCloudI18n.t("Off", "Tắt");
        int count = 0;
        if (SoundCloudSettings.isGoPlanOverrideEnabled()) count++;
        if (SoundCloudSettings.isGoOfflineSyncEnabled()) count++;
        if (SoundCloudSettings.isGoNoAudioAdsEnabled()) count++;
        if (SoundCloudSettings.isGoHqAudioEnabled()) count++;
        if (SoundCloudSettings.isGoHideUpsellsEnabled()) count++;
        if (SoundCloudSettings.isGoDisableAdsEnabled()) count++;
        return count + "/6";
    }

    private String comfortSummary() {
        boolean awake = SoundCloudSettings.isFeatureEnabled(SoundCloudPatchFeature.SCREEN_COMFORT);
        int dim = SoundCloudSettings.getNightDimmerPercent();
        if (!awake && dim == 0) return SoundCloudI18n.t("Off", "Tắt");
        return (awake ? SoundCloudI18n.t("Awake", "Sáng") : "")
                + (awake && dim > 0 ? " · " : "")
                + (dim > 0 ? dim + "%" : "");
    }

    private String formatBalance(int pct) {
        if (pct == 0) return SoundCloudI18n.t("Center", "Giữa");
        return pct < 0 ? ("L " + (-pct) + "%") : ("R " + pct + "%");
    }

    private String strengthLabel(int level) {
        switch (level) {
            case 1: return SoundCloudI18n.t("Low", "Nhẹ");
            case 2: return SoundCloudI18n.t("Medium", "Vừa");
            case 3: return SoundCloudI18n.t("Strong", "Mạnh");
            default: return SoundCloudI18n.t("Off", "Tắt");
        }
    }

    private interface IntConsumer { void accept(int value); }

    private static SeekBar.OnSeekBarChangeListener simpleSeek(IntConsumer onChange) {
        return new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser) onChange.accept(progress);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        };
    }

    private TextView label(String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(host);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private TextView pillButton(String text, int bg, int fg, View.OnClickListener click) {
        TextView tv = label(text, 12.5f, fg, true);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(12), dp(7), dp(12), dp(7));
        tv.setBackground(rounded(bg, 14));
        tv.setClickable(true);
        tv.setOnClickListener(click);
        return tv;
    }

    private View divider() {
        View v = new View(host);
        v.setBackgroundColor(dark ? 0x1AFFFFFF : 0x14000000);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1));
        return v;
    }

    private LinearLayout.LayoutParams topMargin(int dpVal) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(dpVal);
        return lp;
    }

    private GradientDrawable rounded(int color, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    private int dp(float v) {
        return Math.round(v * density);
    }
}
