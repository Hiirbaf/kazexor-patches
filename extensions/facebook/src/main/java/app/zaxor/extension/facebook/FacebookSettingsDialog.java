// extensions/facebook/src/main/java/app/zaxor/extension/facebook/FacebookSettingsDialog.java
// Java / Android API 26+ / Bilingual (VI/EN) Aurora X0R v2 Meta Blue Control Hub for Facebook X0R (39 Features)

package app.zaxor.extension.facebook;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;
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
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Locale;

import app.zaxor.aurora.AuroraComponents;
import app.zaxor.aurora.AuroraConfig;
import app.zaxor.aurora.AuroraGraphics;
import app.zaxor.aurora.AuroraHubChrome;
import app.zaxor.aurora.AuroraMotion;
import app.zaxor.aurora.AuroraTokens;

@SuppressWarnings("unused")
public final class FacebookSettingsDialog extends Dialog {

    private static final int ACCENT_META_BLUE = Color.parseColor("#0866FF");
    private static final int ACCENT_COBALT = Color.parseColor("#2563EB");
    private static final int ACCENT_CYAN = Color.parseColor("#06B6D4");

    private final Activity host;
    private AuroraConfig auroraConfig;
    private AuroraTokens.AuroraPalette aurora;
    private LinearLayout rootContainer;
    private LinearLayout heroHolder;
    private LinearLayout featuresHost;
    private String searchQuery = "";

    public FacebookSettingsDialog(Activity host) {
        super(host, android.R.style.Theme_Material_NoActionBar);
        this.host = host;
    }

    static AuroraTokens.BrandSpec facebookBrandSpec(Activity host) {
        return new AuroraTokens.BrandSpec(
                "Facebook X0R",
                "Zero-Ad Feed, Ghost Privacy & Meta Coexistence Suite",
                BuildConfig.BUNDLE_VERSION,
                AuroraHubChrome.resolveHostVersion(host),
                ACCENT_META_BLUE,
                ACCENT_COBALT,
                ACCENT_CYAN,
                "https://github.com/K4Z3X0R/kazexor-patches",
                new String[]{
                        "Aurora X0R v2 UI Engine (14 WCAG Themes, 0.25x AGSL, Bento Ring Gauge & 120Hz)",
                        "40 non-root patches for Facebook 589.0.0.103.55 (Ads, Reels, Stories, Meta AI, Privacy & Coexistence)",
                        "GPL-3.0 credits: SysAdminDoc/Hushfacebook, Just-a-lurker, Prophet1218, andrewliang25 & MorpheApp"
                }
        );
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        auroraConfig = AuroraConfig.load(host);
        aurora = AuroraTokens.resolve(host, auroraConfig, facebookBrandSpec(host));
        Window w = getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(aurora.bgTop));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_HIDDEN
                    | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            AuroraMotion.applyWindowChrome(w, aurora, auroraConfig);
            FacebookAppLock.secureDialog(this);
        }
        rootContainer = new LinearLayout(host);
        rootContainer.setOrientation(LinearLayout.VERTICAL);
        AuroraMotion.applySafeSystemBarInsets(rootContainer, 0, 0, 0, 680);
        setContentView(rootContainer);
        FacebookWindowController.applyDimmerToDialog(this);
        rebuildUi();
    }

    public void rebuildUi() {
        if (rootContainer == null) return;
        auroraConfig = AuroraConfig.load(host);
        aurora = AuroraTokens.resolve(host, auroraConfig, facebookBrandSpec(host));
        AuroraComponents.registerSecureHost(host, FacebookAppLock.isRecentsShieldRequired());
        Window w = getWindow();
        if (w != null) {
            AuroraMotion.applyWindowChrome(w, aurora, auroraConfig);
            FacebookAppLock.secureDialog(this);
        }
        rootContainer.setBackground(AuroraGraphics.makeCanvasBackground(aurora));
        rootContainer.removeAllViews();

        ScrollView scroll = new ScrollView(host);
        scroll.setFillViewport(true);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout body = new LinearLayout(host);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(14);
        body.setPadding(pad, dp(10), pad, dp(28));
        scroll.addView(body, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        heroHolder = new LinearLayout(host);
        heroHolder.setOrientation(LinearLayout.VERTICAL);
        rebuildHeroDashboard();
        LinearLayout.LayoutParams hhLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hhLp.bottomMargin = dp(10);
        body.addView(heroHolder, hhLp);

        if (FacebookLogger.isSafeModeActive()) {
            body.addView(buildSafeModeBanner());
        }

        body.addView(buildControlAndProfilesCard());
        body.addView(buildToolsCard());
        body.addView(buildSearchBox());

        featuresHost = new LinearLayout(host);
        featuresHost.setOrientation(LinearLayout.VERTICAL);
        body.addView(featuresHost, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rebuildFeatureList();

        rootContainer.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    }

    private void rebuildHeroDashboard() {
        if (heroHolder == null) return;
        heroHolder.removeAllViews();
        View hero = AuroraHubChrome.buildHeroDashboard(
                host, facebookBrandSpec(host), auroraConfig, aurora,
                FacebookSettings.getEnabledAppliedCount(),
                FacebookSettings.getAppliedCount(),
                FacebookI18n.isVietnamese(), this::rebuildUi, this::dismiss);
        heroHolder.addView(hero, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private View buildSafeModeBanner() {
        LinearLayout card = makeCard();
        TextView msg = new TextView(host);
        msg.setText(FacebookI18n.t(
                "Chế độ An toàn CrashGuard đang bật sau nhiều lần văng app.",
                "CrashGuard Safe Mode is active after repeated crashes."));
        msg.setTextColor(aurora.textPrimary);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        card.addView(msg);
        TextView btn = AuroraComponents.makeButton(host, aurora,
                FacebookI18n.t("Thoát Chế độ An toàn", "Exit Safe Mode"), 2, v -> {
                    FacebookLogger.clearSafeMode(host);
                    rebuildUi();
                });
        card.addView(btn);
        return card;
    }

    private View buildControlAndProfilesCard() {
        boolean vi = FacebookI18n.isVietnamese();
        LinearLayout card = makeCard();

        LinearLayout topRow = new LinearLayout(host);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView lbl = new TextView(host);
        lbl.setText(vi ? "Tạm dừng Facebook X0R (Giữ Khóa & Coexist)" : "Master Pause (Keeps Lock & Coexist)");
        lbl.setTextColor(aurora.textPrimary);
        lbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        lbl.setTypeface(Typeface.DEFAULT_BOLD);
        topRow.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        AuroraComponents.AuroraSwitch sw = new AuroraComponents.AuroraSwitch(host, aurora, FacebookSettings.isMasterPaused());
        sw.setOnCheckedChangeListener((b, checked) -> {
            FacebookSettings.setMasterPaused(checked);
            rebuildHeroDashboard();
        });
        topRow.addView(sw);
        card.addView(topRow);

        LinearLayout profRow = new LinearLayout(host);
        profRow.setOrientation(LinearLayout.HORIZONTAL);
        profRow.setPadding(0, dp(10), 0, 0);
        profRow.addView(AuroraComponents.makeButton(host, aurora, vi ? "Bảng tin sạch" : "Clean Feed", 1, v -> {
            FacebookSettings.applyQuickProfile("clean_feed");
            rebuildUi();
        }));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.leftMargin = dp(6);
        profRow.addView(AuroraComponents.makeButton(host, aurora, vi ? "Tàng hình" : "Ghost", 1, v -> {
            FacebookSettings.applyQuickProfile("ghost_privacy");
            rebuildUi();
        }), sp);
        profRow.addView(AuroraComponents.makeButton(host, aurora, vi ? "Mặc định" : "Default", 1, v -> {
            FacebookSettings.applyQuickProfile("recommended");
            rebuildUi();
        }), sp);
        profRow.addView(AuroraComponents.makeButton(host, aurora, vi ? "VI→EN" : "EN→VI", 0, v -> {
            FacebookSettings.setLanguage(vi ? "en" : "vi");
            rebuildUi();
        }), sp);
        card.addView(profRow);

        if (FacebookSettings.hasProfileUndo()) {
            TextView undo = AuroraComponents.makeButton(host, aurora,
                    vi ? "Hoàn tác hồ sơ vừa áp" : "Undo last profile", 2, v -> {
                        FacebookSettings.undoLastQuickProfile();
                        rebuildUi();
                    });
            LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ulp.topMargin = dp(8);
            card.addView(undo, ulp);
        }
        return card;
    }

    private View buildToolsCard() {
        boolean vi = FacebookI18n.isVietnamese();
        LinearLayout card = makeCard();
        TextView hdr = new TextView(host);
        hdr.setText(vi ? "TIỆN ÍCH, CHẨN ĐOÁN & SAO LƯU" : "TOOLS, DIAGNOSTICS & BACKUP");
        hdr.setTextColor(aurora.accent);
        hdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        hdr.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(hdr);

        TextView hits = new TextView(host);
        hits.setText((vi ? "Lượt chặn phiên này: " : "Session hook hits: ") + FacebookLogger.getTotalHits()
                + " · " + FacebookLogger.formatHitsSummary());
        hits.setTextColor(aurora.textSecondary);
        hits.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        hits.setPadding(0, dp(4), 0, dp(8));
        card.addView(hits);

        LinearLayout row = new LinearLayout(host);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sp.leftMargin = dp(6);
        row.addView(AuroraComponents.makeButton(host, aurora, vi ? "Dọn Cache" : "Clean Cache", 1, v ->
                FacebookRuntime.cleanCachesAsync(host, freed ->
                        Toast.makeText(host, (vi ? "Giải phóng " : "Freed ") + (freed / 1024) + " KB", Toast.LENGTH_SHORT).show())));
        row.addView(AuroraComponents.makeButton(host, aurora, vi ? "Xuất JSON" : "Copy JSON", 1, v -> {
            ClipboardManager cm = (ClipboardManager) host.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                ClipData clip = ClipData.newPlainText("facebook_x0r_backup", FacebookSettings.exportSettingsToJson());
                if (Build.VERSION.SDK_INT >= 24) {
                    PersistableBundle extras = new PersistableBundle();
                    extras.putBoolean("android.content.extra.IS_SENSITIVE", true);
                    clip.getDescription().setExtras(extras);
                }
                cm.setPrimaryClip(clip);
                Toast.makeText(host, vi ? "Đã sao chép JSON (ẩn xem trước)!" : "Copied JSON backup (sensitive)!", Toast.LENGTH_SHORT).show();
            }
        }), sp);
        row.addView(AuroraComponents.makeButton(host, aurora, vi ? "Nhập JSON" : "Import JSON", 1, v -> {
            ClipboardManager cm = (ClipboardManager) host.getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence txt = cm.getPrimaryClip().getItemAt(0).coerceToText(host);
                int n = FacebookSettings.importSettingsFromJson(txt != null ? txt.toString() : "");
                Toast.makeText(host, n >= 0 ? ((vi ? "Đã nhập " : "Imported ") + n) : (vi ? "JSON lỗi / quá 64KB" : "Invalid / >64KB JSON"), Toast.LENGTH_SHORT).show();
                if (n >= 0) rebuildUi();
            }
        }), sp);
        card.addView(row);

        HorizontalScrollView ctrlScroll = new HorizontalScrollView(host);
        ctrlScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row2 = new LinearLayout(host);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r2p.topMargin = dp(8);

        row2.addView(AuroraComponents.makeButton(host, aurora,
                FacebookAppLock.hasPinConfigured() ? (vi ? "Đổi / Xóa PIN" : "Change / Clear PIN") : (vi ? "Đặt mã PIN" : "Set PIN"),
                2, v -> showPinSetupModal()));

        int curTimeout = FacebookSettings.getLockTimeoutSec();
        row2.addView(AuroraComponents.makeButton(host, aurora,
                (vi ? "Khóa sau: " : "Lock: ") + curTimeout + "s", 2, v -> {
                    int next = curTimeout == 0 ? 30 : (curTimeout == 30 ? 60 : (curTimeout == 60 ? 300 : 0));
                    FacebookSettings.setLockTimeoutSec(next);
                    rebuildUi();
                }), sp);

        boolean shieldOn = FacebookSettings.isRecentsShieldEnabled();
        row2.addView(AuroraComponents.makeButton(host, aurora,
                (vi ? "Khiên Đa nhiệm: " : "Recents Shield: ") + (shieldOn ? "ON" : "OFF"), 2, v -> {
                    FacebookSettings.setRecentsShieldEnabled(!shieldOn);
                    FacebookWindowController.applyRecentsShield(host);
                    FacebookAppLock.secureDialog(this);
                    rebuildUi();
                }), sp);

        int dimPct = FacebookSettings.getDimmerIntensityPct();
        row2.addView(AuroraComponents.makeButton(host, aurora,
                (vi ? "Lọc OLED: " : "Dimmer: ") + dimPct + "%", 2, v -> {
                    int next = dimPct == 0 ? 20 : (dimPct == 20 ? 40 : (dimPct == 40 ? 60 : 0));
                    FacebookSettings.setDimmerIntensityPct(next);
                    FacebookWindowController.applyDimmerToDialog(this);
                    rebuildUi();
                }), sp);

        boolean autoNight = FacebookSettings.isDimmerAutoNight();
        row2.addView(AuroraComponents.makeButton(host, aurora,
                (vi ? "Tự bật đêm: " : "Auto-Night: ") + (autoNight ? "ON" : "OFF"), 2, v -> {
                    FacebookSettings.setDimmerAutoNight(!autoNight);
                    FacebookWindowController.applyDimmerToDialog(this);
                    rebuildUi();
                }), sp);

        row2.addView(AuroraComponents.makeButton(host, aurora,
                vi ? "Từ khóa ẩn" : "Muted Keywords", 2, v -> showKeywordsModal()), sp);

        ctrlScroll.addView(row2);
        card.addView(ctrlScroll, r2p);
        return card;
    }

    private void showPinSetupModal() {
        boolean vi = FacebookI18n.isVietnamese();
        LinearLayout box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(20), dp(14), dp(20), dp(8));

        EditText p1 = new EditText(host);
        p1.setHint(vi ? "Mã PIN mới (4-16 số)" : "New PIN (4-16 digits)");
        p1.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        p1.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        p1.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        p1.setFilters(new InputFilter[]{new InputFilter.LengthFilter(16)});
        box.addView(p1);

        EditText p2 = new EditText(host);
        p2.setHint(vi ? "Nhập lại mã PIN xác nhận" : "Confirm new PIN");
        p2.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        p2.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        p2.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        p2.setFilters(new InputFilter[]{new InputFilter.LengthFilter(16)});
        box.addView(p2);

        AlertDialog.Builder b = new AlertDialog.Builder(host)
                .setTitle(vi ? "Thiết lập Mã PIN Facebook X0R" : "Configure Facebook X0R PIN")
                .setView(box)
                .setPositiveButton(vi ? "Lưu PIN" : "Save PIN", (d, w) -> {
                    String a = p1.getText().toString();
                    String c = p2.getText().toString();
                    if (a.length() < 4 || a.length() > 16) {
                        Toast.makeText(host, vi ? "PIN phải từ 4-16 chữ số" : "PIN must be 4-16 digits", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (!a.equals(c)) {
                        Toast.makeText(host, vi ? "PIN xác nhận không khớp" : "PIN confirmation does not match", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    FacebookAppLock.saveNewPinAsync(a, ok -> {
                        Toast.makeText(host, ok ? (vi ? "Đã lưu mã PIN PBKDF2-100k!" : "Saved PBKDF2-100k PIN!") : "Error", Toast.LENGTH_SHORT).show();
                        rebuildUi();
                    });
                })
                .setNegativeButton(vi ? "Hủy" : "Cancel", null);
        if (FacebookAppLock.hasPinConfigured()) {
            b.setNeutralButton(vi ? "Xóa PIN" : "Clear PIN", (d, w) ->
                    FacebookAppLock.clearPinAsync(ok -> {
                        if (!FacebookAppLock.canEnableAppLock(host)) {
                            FacebookSettings.setFeatureToggledOn(FacebookPatchFeature.BIOMETRIC_APP_LOCK, false);
                        }
                        Toast.makeText(host, vi ? "Đã xóa mã PIN" : "PIN cleared", Toast.LENGTH_SHORT).show();
                        rebuildUi();
                    }));
        }
        AlertDialog dlg = b.create();
        FacebookAppLock.secureDialog(dlg);
        dlg.show();
    }

    private void showKeywordsModal() {
        boolean vi = FacebookI18n.isVietnamese();
        EditText input = new EditText(host);
        input.setHint(vi ? "VD: spoiler, quảng cáo, drama (cách nhau dấu phẩy)" : "e.g. spoiler, promo, crypto (comma-separated)");
        input.setText(FacebookSettings.getMutedKeywords());
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(512)});
        AlertDialog dlg = new AlertDialog.Builder(host)
                .setTitle(vi ? "Từ khóa ẩn bài viết" : "Muted Feed Keywords")
                .setView(input)
                .setPositiveButton(vi ? "Lưu" : "Save", (d, w) -> {
                    FacebookSettings.setMutedKeywords(input.getText().toString());
                    Toast.makeText(host, vi ? "Đã lưu danh sách từ khóa!" : "Saved muted keywords!", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(vi ? "Hủy" : "Cancel", null)
                .create();
        FacebookAppLock.secureDialog(dlg);
        dlg.show();
    }

    private View buildSearchBox() {
        EditText search = new EditText(host);
        search.setHint(FacebookI18n.t("Tìm trong 23 tính năng Facebook X0R...", "Search 23 Facebook X0R features..."));
        search.setText(searchQuery);
        search.setTextColor(aurora.textPrimary);
        search.setHintTextColor(aurora.textSecondary);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        search.setPadding(dp(14), dp(10), dp(14), dp(10));
        search.setBackground(AuroraGraphics.makeGlassCard(host, aurora, false, false, 0));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                rebuildFeatureList();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        search.setLayoutParams(lp);
        return search;
    }

    private void rebuildFeatureList() {
        if (featuresHost == null) return;
        featuresHost.removeAllViews();
        boolean vi = FacebookI18n.isVietnamese();
        for (FacebookPatchFeature.Section section : FacebookPatchFeature.Section.values()) {
            LinearLayout secCard = makeCard();
            TextView secHdr = new TextView(host);
            secHdr.setText(section.title(vi));
            secHdr.setTextColor(aurora.accent);
            secHdr.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            secHdr.setTypeface(Typeface.DEFAULT_BOLD);
            secHdr.setPadding(0, 0, 0, dp(6));
            secCard.addView(secHdr);
            int count = 0;
            for (FacebookPatchFeature f : FacebookPatchFeature.values()) {
                if (f.section != section) continue;
                String title = f.title(vi);
                String desc = f.description(vi);
                if (!searchQuery.isEmpty() && !title.toLowerCase(Locale.ROOT).contains(searchQuery)
                        && !desc.toLowerCase(Locale.ROOT).contains(searchQuery) && !f.id.contains(searchQuery)) {
                    continue;
                }
                boolean applied = FacebookSettings.isApplied(f);
                LinearLayout row = new LinearLayout(host);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, dp(7), 0, dp(7));
                row.setAlpha(applied ? 1.0f : 0.48f);

                LinearLayout col = new LinearLayout(host);
                col.setOrientation(LinearLayout.VERTICAL);
                TextView tvT = new TextView(host);
                tvT.setText(title);
                tvT.setTextColor(aurora.textPrimary);
                tvT.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
                tvT.setTypeface(Typeface.DEFAULT_BOLD);
                col.addView(tvT);

                TextView tvD = new TextView(host);
                tvD.setText(applied ? desc : ((vi ? "[Chưa chọn khi vá] " : "[Not patched] ") + desc));
                tvD.setTextColor(aurora.textSecondary);
                tvD.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
                col.addView(tvD);
                row.addView(col, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                if (f.buildTimeOnly) {
                    TextView badge = new TextView(host);
                    badge.setText(applied ? (vi ? "ĐÃ VÁ" : "PATCHED") : (vi ? "CHƯA VÁ" : "OFF"));
                    badge.setTextColor(applied ? aurora.accent : aurora.textSecondary);
                    badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
                    badge.setTypeface(Typeface.DEFAULT_BOLD);
                    badge.setPadding(dp(8), dp(4), dp(8), dp(4));
                    row.addView(badge);
                } else {
                    AuroraComponents.AuroraSwitch sw = new AuroraComponents.AuroraSwitch(
                            host, aurora, applied && FacebookSettings.isFeatureToggledOn(f));
                    sw.setEnabled(applied);
                    sw.setOnCheckedChangeListener((b, checked) -> {
                        if (!applied) return;
                        if (f == FacebookPatchFeature.BIOMETRIC_APP_LOCK && checked && !FacebookAppLock.canEnableAppLock(host)) {
                            sw.setChecked(false);
                            Toast.makeText(host,
                                    vi ? "Hãy đặt Mã PIN trước (hoặc bật Vân tay Android 11+) để tránh tự khóa!"
                                            : "Set a PIN first (or enroll Android 11+ Biometrics) before enabling App Lock!",
                                    Toast.LENGTH_LONG).show();
                            showPinSetupModal();
                            return;
                        }
                        FacebookSettings.setFeatureToggledOn(f, checked);
                        if (f == FacebookPatchFeature.BIOMETRIC_APP_LOCK) {
                            FacebookWindowController.applyRecentsShield(host);
                            FacebookAppLock.secureDialog(this);
                        }
                        rebuildHeroDashboard();
                    });
                    row.addView(sw);
                }
                secCard.addView(row);
                count++;
            }
            if (count > 0) featuresHost.addView(secCard);
        }
    }

    private LinearLayout makeCard() {
        LinearLayout ll = new LinearLayout(host);
        ll.setOrientation(LinearLayout.VERTICAL);
        int p = dp(13);
        ll.setPadding(p, p, p, p);
        ll.setBackground(AuroraGraphics.makeGlassCard(host, aurora, false, false, 0));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        ll.setLayoutParams(lp);
        return ll;
    }

    private int dp(int v) {
        return Math.round(v * host.getResources().getDisplayMetrics().density);
    }
}
