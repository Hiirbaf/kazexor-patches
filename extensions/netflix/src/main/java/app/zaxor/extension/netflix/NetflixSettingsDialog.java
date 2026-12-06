// extensions/netflix/src/main/java/app/zaxor/extension/netflix/NetflixSettingsDialog.java
package app.zaxor.extension.netflix;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.CompoundButton;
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
 * In-app bilingual Control Hub for Zaxor Netflix patches.
 */
@SuppressWarnings("unused")
public final class NetflixSettingsDialog {

    private static final int BG_DARK = 0xFF141414;
    private static final int BG_CARD = 0xFF1E1E1E;
    private static final int BG_CHIP = 0xFF2B2B2B;
    private static final int ACCENT_RED = 0xFFE50914;
    private static final int TEXT_PRIMARY = 0xFFFFFFFF;
    private static final int TEXT_SECONDARY = 0xFFB3B3B3;

    private NetflixSettingsDialog() {
    }

    public static void show(final Activity activity) {
        show(activity, null);
    }

    public static void show(final Activity activity, final Runnable onDismissCallback) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            if (onDismissCallback != null) {
                onDismissCallback.run();
            }
            return;
        }
        NetflixSettings.init(activity);
        final Context ctx = activity;

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG_DARK);
        int pad = dp(ctx, 16);
        root.setPadding(pad, dp(ctx, 14), pad, pad);

        // Header
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(ctx);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        titleCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView titleTv = new TextView(ctx);
        titleTv.setText("Netflix X0R");
        titleTv.setTextColor(TEXT_PRIMARY);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(titleTv);

        final TextView subTv = new TextView(ctx);
        subTv.setText("v" + BuildConfig.BUNDLE_VERSION + " • "
                + NetflixSettings.getAppliedCount() + " "
                + NetflixI18n.t("bản vá đã cài", "patches applied"));
        subTv.setTextColor(TEXT_SECONDARY);
        subTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        titleCol.addView(subTv);

        header.addView(titleCol);

        final Button langBtn = makeChipButton(ctx, langLabel());
        header.addView(langBtn);
        root.addView(header);

        // Search box
        final EditText searchEt = new EditText(ctx);
        searchEt.setHint(NetflixI18n.t("Tìm tính năng...", "Search features..."));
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

        // Scrollable body
        ScrollView scroll = new ScrollView(ctx);
        LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        scrollLp.topMargin = dp(ctx, 10);
        scroll.setLayoutParams(scrollLp);

        final LinearLayout listContainer = new LinearLayout(ctx);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(listContainer);
        root.addView(scroll);

        final Runnable[] rebuildRef = new Runnable[1];
        rebuildRef[0] = new Runnable() {
            @Override
            public void run() {
                buildBody(activity, listContainer, searchEt.getText().toString(), rebuildRef[0]);
            }
        };

        langBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String cur = NetflixSettings.getLanguage();
                String next = NetflixI18n.LANG_AUTO.equals(cur) ? NetflixI18n.LANG_VI
                        : (NetflixI18n.LANG_VI.equals(cur) ? NetflixI18n.LANG_EN : NetflixI18n.LANG_AUTO);
                NetflixSettings.setLanguage(next);
                langBtn.setText(langLabel());
                searchEt.setHint(NetflixI18n.t("Tìm tính năng...", "Search features..."));
                subTv.setText("v" + BuildConfig.BUNDLE_VERSION + " • "
                        + NetflixSettings.getAppliedCount() + " "
                        + NetflixI18n.t("bản vá đã cài", "patches applied"));
                rebuildRef[0].run();
            }
        });

        searchEt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                rebuildRef[0].run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        rebuildRef[0].run();

        final AlertDialog dialog = new AlertDialog.Builder(ctx, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar)
                .setView(root)
                .create();
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                if (onDismissCallback != null) {
                    onDismissCallback.run();
                }
            }
        });
        dialog.show();
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, (int) (ctx.getResources().getDisplayMetrics().heightPixels * 0.88f));
            w.setBackgroundDrawable(roundedRect(BG_DARK, dp(ctx, 14)));
        }
    }

    private static String langLabel() {
        String l = NetflixSettings.getLanguage();
        if (NetflixI18n.LANG_VI.equals(l)) {
            return "VI";
        }
        if (NetflixI18n.LANG_EN.equals(l)) {
            return "EN";
        }
        return "AUTO";
    }

    private static void buildBody(final Activity activity, final LinearLayout container, String query, final Runnable rebuild) {
        container.removeAllViews();
        final String q = NetflixI18n.fold(query == null ? "" : query.trim());

        if (q.isEmpty()) {
            // Master Pause card
            container.addView(makeSwitchCard(
                    activity,
                    NetflixI18n.t("Tạm dừng toàn bộ bản vá (Master Pause)", "Master Pause (disable all toggles)"),
                    NetflixI18n.t("Tạm tắt mọi tính năng chạy ngầm để so sánh với bản gốc mà không mất cài đặt.",
                            "Temporarily bypasses all runtime toggles without erasing your preferences."),
                    NetflixSettings.isPaused(),
                    new CompoundButton.OnCheckedChangeListener() {
                        @Override
                        public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                            NetflixSettings.setPaused(isChecked);
                            rebuild.run();
                        }
                    }
            ));

            // Sleep Timer card
            container.addView(makeSleepTimerCard(activity, rebuild));

            // Quick Actions (Hidden Categories, Surprise Me & Profile Languages)
            if (NetflixSettings.isApplied(NetflixPatchFeature.HIDDEN_CATEGORIES)
                    || NetflixSettings.isApplied(NetflixPatchFeature.UNLOCK_CATALOG_LANGUAGES)) {
                container.addView(makeQuickActionsCard(activity));
            }
        }

        for (NetflixPatchFeature.Section section : NetflixPatchFeature.Section.values()) {
            List<NetflixPatchFeature> matched = new ArrayList<>();
            for (NetflixPatchFeature f : NetflixPatchFeature.values()) {
                if (f.section != section) {
                    continue;
                }
                if (!NetflixSettings.isApplied(f)) {
                    continue;
                }
                if (!q.isEmpty()) {
                    String hay = NetflixI18n.fold(f.titleVi + " " + f.titleEn + " " + f.descVi + " " + f.descEn);
                    if (!hay.contains(q)) {
                        continue;
                    }
                }
                matched.add(f);
            }
            if (matched.isEmpty()) {
                continue;
            }
            TextView secTv = new TextView(activity);
            secTv.setText(section.title());
            secTv.setTextColor(ACCENT_RED);
            secTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            secTv.setTypeface(Typeface.DEFAULT_BOLD);
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.topMargin = dp(activity, 12);
            slp.bottomMargin = dp(activity, 6);
            secTv.setLayoutParams(slp);
            container.addView(secTv);

            for (final NetflixPatchFeature f : matched) {
                container.addView(makeFeatureCard(activity, f, rebuild));
            }
        }

        if (q.isEmpty()) {
            container.addView(makeBackupAndLogsCard(activity, rebuild));
        }
    }

    private static View makeFeatureCard(final Activity activity, final NetflixPatchFeature f, final Runnable rebuild) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedRect(BG_CARD, dp(activity, 10)));
        int p = dp(activity, 12);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(activity, 8);
        card.setLayoutParams(lp);

        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout textCol = new LinearLayout(activity);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        String titleText = f.title();
        if (f.restartRequired) {
            titleText += NetflixI18n.t(" [Khởi động lại]", " [Restart]");
        }
        TextView titleTv = new TextView(activity);
        titleTv.setText(titleText);
        titleTv.setTextColor(TEXT_PRIMARY);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        titleTv.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(titleTv);

        TextView descTv = new TextView(activity);
        descTv.setText(f.desc());
        descTv.setTextColor(TEXT_SECONDARY);
        descTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        descTv.setPadding(0, dp(activity, 2), dp(activity, 8), 0);
        textCol.addView(descTv);
        row.addView(textCol);

        if (f.isToggleable()) {
            Switch sw = new Switch(activity);
            sw.setChecked(NetflixSettings.isActive(f));
            sw.setEnabled(!NetflixSettings.isPaused());
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                    NetflixSettings.setFeatureEnabled(f, isChecked);
                    if (f == NetflixPatchFeature.AUDIO_VOLUME_BOOST) {
                        NetflixRuntime.refreshAudioVolumeBoost();
                    }
                    if (f == NetflixPatchFeature.AMOLED_DARK_THEME
                            || f == NetflixPatchFeature.BACKGROUND_PLAYBACK
                            || f == NetflixPatchFeature.REMOVE_NAV_TABS
                            || f == NetflixPatchFeature.UNLOCK_CODECS_HDR
                            || f == NetflixPatchFeature.OFFLINE_DOWNLOAD_TWEAKS
                            || f == NetflixPatchFeature.UNLOCK_CATALOG_LANGUAGES) {
                        Toast.makeText(activity, NetflixI18n.t("Khởi động lại Netflix để áp dụng đầy đủ.", "Restart Netflix to apply."), Toast.LENGTH_SHORT).show();
                    }
                    rebuild.run();
                }
            });
            row.addView(sw);
        } else {
            TextView badge = new TextView(activity);
            badge.setText(NetflixI18n.t("ĐÃ BẬT", "ON"));
            badge.setTextColor(ACCENT_RED);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            row.addView(badge);
        }
        card.addView(row);

        // Sub-options when feature is enabled
        if (NetflixSettings.isActive(f)) {
            View sub = buildSubOptions(activity, f, rebuild);
            if (sub != null) {
                card.addView(sub);
            }
        }
        return card;
    }

    private static View buildSubOptions(final Activity activity, NetflixPatchFeature f, final Runnable rebuild) {
        if (f == NetflixPatchFeature.AUTO_SKIP) {
            return makeChipRow(activity, new String[]{
                    (NetflixSettings.isSkipIntros() ? "✓ " : "") + NetflixI18n.t("Intro", "Intros"),
                    (NetflixSettings.isSkipRecaps() ? "✓ " : "") + NetflixI18n.t("Tóm tắt", "Recaps"),
                    (NetflixSettings.isSkipCustom() ? "✓ " : "") + NetflixI18n.t("Khác", "Other"),
                    (NetflixSettings.isAutoNextEpisode() ? "✓ " : "") + NetflixI18n.t("Tự bấm Tập tiếp", "Auto Next Ep"),
            }, new Runnable[]{
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setSkipIntros(!NetflixSettings.isSkipIntros());
                            rebuild.run();
                        }
                    },
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setSkipRecaps(!NetflixSettings.isSkipRecaps());
                            rebuild.run();
                        }
                    },
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setSkipCustom(!NetflixSettings.isSkipCustom());
                            rebuild.run();
                        }
                    },
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setAutoNextEpisode(!NetflixSettings.isAutoNextEpisode());
                            rebuild.run();
                        }
                    }
            });
        }
        if (f == NetflixPatchFeature.DISABLE_AUTOPLAY) {
            return makeChipRow(activity, new String[]{
                    (NetflixSettings.isDisablePreviews() ? "✓ " : "") + NetflixI18n.t("Chặn trailer", "Stop previews"),
                    (NetflixSettings.isDisableNextEpisode() ? "✓ " : "") + NetflixI18n.t("Chặn tập tiếp", "Stop next ep"),
            }, new Runnable[]{
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setDisablePreviews(!NetflixSettings.isDisablePreviews());
                            rebuild.run();
                        }
                    },
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setDisableNextEpisode(!NetflixSettings.isDisableNextEpisode());
                            rebuild.run();
                        }
                    }
            });
        }
        if (f == NetflixPatchFeature.CUSTOM_HOLD_SPEED) {
            final int cur = NetflixSettings.getHoldSpeedX10();
            return makeChipRow(activity, new String[]{
                    (cur == 15 ? "● " : "") + "1.5x",
                    (cur == 20 ? "● " : "") + "2.0x",
                    (cur == 25 ? "● " : "") + "2.5x",
                    (cur == 30 ? "● " : "") + "3.0x",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setHoldSpeedX10(15); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHoldSpeedX10(20); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHoldSpeedX10(25); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHoldSpeedX10(30); rebuild.run(); } },
            });
        }
        if (f == NetflixPatchFeature.CUSTOM_SEEK_STEP) {
            final int cur = NetflixSettings.getSeekStepSeconds();
            return makeChipRow(activity, new String[]{
                    (cur == 5 ? "● " : "") + "5s",
                    (cur == 10 ? "● " : "") + "10s",
                    (cur == 15 ? "● " : "") + "15s",
                    (cur == 20 ? "● " : "") + "20s",
                    (cur == 30 ? "● " : "") + "30s",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setSeekStepSeconds(5); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSeekStepSeconds(10); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSeekStepSeconds(15); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSeekStepSeconds(20); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSeekStepSeconds(30); rebuild.run(); } },
            });
        }
        if (f == NetflixPatchFeature.REMOVE_NAV_TABS) {
            return makeChipRow(activity, new String[]{
                    (NetflixSettings.isHideTabClips() ? "✓ " : "") + "Clips",
                    (NetflixSettings.isHideTabUpNext() ? "✓ " : "") + "New & Hot",
                    (NetflixSettings.isHideTabSearch() ? "✓ " : "") + "Search",
                    (NetflixSettings.isHideTabMyNetflix() ? "✓ " : "") + "My Netflix",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setHideTabClips(!NetflixSettings.isHideTabClips()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideTabUpNext(!NetflixSettings.isHideTabUpNext()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideTabSearch(!NetflixSettings.isHideTabSearch()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideTabMyNetflix(!NetflixSettings.isHideTabMyNetflix()); rebuild.run(); } },
            });
        }
        if (f == NetflixPatchFeature.HIDE_DEVICE_IDS) {
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(makeChipRow(activity, new String[]{
                    (NetflixSettings.isSpoofAndroidId() ? "✓ " : "") + "ANDROID_ID",
                    (NetflixSettings.isZeroAdId() ? "✓ " : "") + NetflixI18n.t("Xóa GAID", "Zero GAID"),
                    (NetflixSettings.isMinimizeNetFp() ? "✓ " : "") + NetflixI18n.t("Ẩn IP/SSID LAN", "Hide LAN/SSID"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setSpoofAndroidId(!NetflixSettings.isSpoofAndroidId()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setZeroAdId(!NetflixSettings.isZeroAdId()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setMinimizeNetFp(!NetflixSettings.isMinimizeNetFp()); rebuild.run(); } },
            }));
            box.addView(makeChipRow(activity, new String[]{
                    (NetflixSettings.isSpoofWifi() ? "✓ " : "") + NetflixI18n.t("Giả lập Wi-Fi", "Report Wi-Fi"),
                    (NetflixSettings.isHideVpn() ? "✓ " : "") + NetflixI18n.t("Ẩn VPN", "Hide VPN"),
                    (NetflixSettings.isHideCarrier() ? "✓ " : "") + NetflixI18n.t("Ẩn nhà mạng", "Hide Carrier"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setSpoofWifi(!NetflixSettings.isSpoofWifi()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideVpn(!NetflixSettings.isHideVpn()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideCarrier(!NetflixSettings.isHideCarrier()); rebuild.run(); } },
            }));
            return box;
        }
        if (f == NetflixPatchFeature.UNLOCK_CODECS_HDR) {
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(makeChipRow(activity, new String[]{
                    (NetflixSettings.isForceAv1() ? "✓ " : "") + "AV1",
                    (NetflixSettings.isForceHdr10() ? "✓ " : "") + "HDR10",
                    (NetflixSettings.isForceDolbyVision() ? "✓ " : "") + "Dolby Vision",
                    (NetflixSettings.isForceAv1Hdr10Plus() ? "✓ " : "") + "AV1 HDR10+",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setForceAv1(!NetflixSettings.isForceAv1()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setForceHdr10(!NetflixSettings.isForceHdr10()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setForceDolbyVision(!NetflixSettings.isForceDolbyVision()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setForceAv1Hdr10Plus(!NetflixSettings.isForceAv1Hdr10Plus()); rebuild.run(); } },
            }));
            box.addView(makeChipRow(activity, new String[]{
                    (NetflixSettings.isForceSdr() ? "✓ " : "") + NetflixI18n.t("Ép SDR (Tắt HDR cho màn tối)", "Force SDR (Disable HDR)"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setForceSdr(!NetflixSettings.isForceSdr()); rebuild.run(); } },
            }));
            return box;
        }
        if (f == NetflixPatchFeature.DECLUTTER_HOME_FEED) {
            return makeChipRow(activity, new String[]{
                    (NetflixSettings.isHideBillboard() ? "✓ " : "") + "Billboard",
                    (NetflixSettings.isHideComingSoon() ? "✓ " : "") + NetflixI18n.t("Sắp ra mắt", "Coming Soon"),
                    (NetflixSettings.isHideTopTen() ? "✓ " : "") + "Top 10",
                    (NetflixSettings.isHideTrendingClips() ? "✓ " : "") + NetflixI18n.t("Clips / Xu hướng", "Clips / Trending"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setHideBillboard(!NetflixSettings.isHideBillboard()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideComingSoon(!NetflixSettings.isHideComingSoon()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideTopTen(!NetflixSettings.isHideTopTen()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideTrendingClips(!NetflixSettings.isHideTrendingClips()); rebuild.run(); } },
            });
        }
        if (f == NetflixPatchFeature.OFFLINE_DOWNLOAD_TWEAKS) {
            return makeChipRow(activity, new String[]{
                    (NetflixSettings.isOfflineMultiChannel() ? "✓ " : "") + NetflixI18n.t("Âm thanh đa kênh", "Multi-channel audio"),
                    (NetflixSettings.isOfflineForceEnable() ? "✓ " : "") + NetflixI18n.t("Ép bật tải về", "Force enable downloads"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setOfflineMultiChannel(!NetflixSettings.isOfflineMultiChannel()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setOfflineForceEnable(!NetflixSettings.isOfflineForceEnable()); rebuild.run(); } },
            });
        }
        if (f == NetflixPatchFeature.PLAYER_SWIPE_GESTURES) {
            return makeChipRow(activity, new String[]{
                    (NetflixSettings.isSwipeBrightness() ? "✓ " : "") + NetflixI18n.t("Trái: Độ sáng", "Left: Brightness"),
                    (NetflixSettings.isSwipeVolume() ? "✓ " : "") + NetflixI18n.t("Phải: Âm lượng", "Right: Volume"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setSwipeBrightness(!NetflixSettings.isSwipeBrightness()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSwipeVolume(!NetflixSettings.isSwipeVolume()); rebuild.run(); } },
            });
        }
        if (f == NetflixPatchFeature.UNLOCK_CATALOG_LANGUAGES) {
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);

            final String cur = NetflixSettings.getCatalogLocale();
            final String[] locales = new String[]{"en-US", "en-GB", "ja", "ko", "zh-Hant", "fr", "es", "de"};
            final String[] labels = new String[]{
                    "English (US)", "English (UK)", "日本語 (JP)", "한국어 (KR)", "中文 (TW)", "Français", "Español", "Deutsch"
            };
            String[] chipTexts = new String[locales.length];
            Runnable[] chipActions = new Runnable[locales.length];
            for (int i = 0; i < locales.length; i++) {
                final String tag = locales[i];
                chipTexts[i] = (tag.equalsIgnoreCase(cur) ? "● " : "") + labels[i];
                chipActions[i] = new Runnable() {
                    @Override
                    public void run() {
                        NetflixSettings.setCatalogLocale(tag);
                        Toast.makeText(
                                activity,
                                NetflixI18n.t(
                                        "Đã chọn kho " + tag + ". Khởi động lại Netflix để nạp lại toàn bộ danh sách.",
                                        "Catalog locale set to " + tag + ". Restart Netflix to reload browse rows."
                                ),
                                Toast.LENGTH_SHORT
                        ).show();
                        rebuild.run();
                    }
                };
            }
            box.addView(makeChipRow(activity, chipTexts, chipActions));
            box.addView(makeChipRow(activity, new String[]{
                    (NetflixSettings.isCatalogMergeTracks() ? "✓ " : "")
                            + NetflixI18n.t("Giữ phụ đề gốc", "Keep original subs"),
                    NetflixI18n.t("Mở Ngôn ngữ Profile", "Profile Languages"),
            }, new Runnable[]{
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setCatalogMergeTracks(!NetflixSettings.isCatalogMergeTracks());
                            rebuild.run();
                        }
                    },
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixRuntime.openProfileLanguages(activity);
                        }
                    }
            }));
            return box;
        }
        if (f == NetflixPatchFeature.AUTO_SELECT_PROFILE) {
            String savedName = NetflixSettings.getDefaultProfileName();
            String savedGuid = NetflixSettings.getDefaultProfileGuid();
            String savedLabel = !savedName.isEmpty()
                    ? savedName
                    : (!savedGuid.isEmpty() ? savedGuid.substring(0, Math.min(8, savedGuid.length())) : NetflixI18n.t("Chưa lưu (tự nhớ lần tới)", "Not saved yet"));
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            TextView info = new TextView(activity);
            info.setText(NetflixI18n.t("Hồ sơ mặc định: ", "Default profile: ") + savedLabel);
            info.setTextColor(TEXT_SECONDARY);
            info.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            info.setPadding(0, dp(activity, 4), 0, dp(activity, 2));
            box.addView(info);
            box.addView(makeChipRow(activity, new String[]{
                    (NetflixSettings.isAutoProfileColdOnly() ? "✓ " : "") + NetflixI18n.t("Chỉ lần mở app", "Cold launch only"),
                    NetflixI18n.t("Đặt lại hồ sơ", "Reset profile"),
            }, new Runnable[]{
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setAutoProfileColdOnly(!NetflixSettings.isAutoProfileColdOnly());
                            rebuild.run();
                        }
                    },
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setDefaultProfileGuid("");
                            NetflixSettings.setDefaultProfileName("");
                            rebuild.run();
                        }
                    }
            }));
            return box;
        }
        if (f == NetflixPatchFeature.CUSTOM_SUBTITLE_STYLE) {
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            final String curColor = NetflixSettings.getSubtitleColor();
            box.addView(makeChipRow(activity, new String[]{
                    ("white".equals(curColor) ? "● " : "") + NetflixI18n.t("Trắng", "White"),
                    ("yellow".equals(curColor) ? "● " : "") + NetflixI18n.t("Vàng", "Yellow"),
                    ("cyan".equals(curColor) ? "● " : "") + NetflixI18n.t("Xanh ngọc", "Cyan"),
                    ("lime".equals(curColor) ? "● " : "") + NetflixI18n.t("Xanh lá", "Lime"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleColor("white"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleColor("yellow"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleColor("cyan"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleColor("lime"); rebuild.run(); } },
            }));
            final int curSize = NetflixSettings.getSubtitleSizePercent();
            box.addView(makeChipRow(activity, new String[]{
                    (curSize == 75 ? "● " : "") + "75%",
                    (curSize == 100 ? "● " : "") + "100%",
                    (curSize == 125 ? "● " : "") + "125%",
                    (curSize == 150 ? "● " : "") + "150%",
                    (curSize == 175 ? "● " : "") + "175%",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleSizePercent(75); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleSizePercent(100); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleSizePercent(125); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleSizePercent(150); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleSizePercent(175); rebuild.run(); } },
            }));
            final String curBg = NetflixSettings.getSubtitleBgOpacity();
            final String curEdge = NetflixSettings.getSubtitleEdgeStyle();
            box.addView(makeChipRow(activity, new String[]{
                    ("NONE".equals(curBg) ? "● " : "") + NetflixI18n.t("Không nền", "No BG"),
                    ("SEMI_TRANSPARENT".equals(curBg) ? "● " : "") + NetflixI18n.t("Nền mờ", "Semi BG"),
                    ("DROP_SHADOW".equals(curEdge) ? "● " : "") + NetflixI18n.t("Bóng đổ", "Shadow"),
                    ("UNIFORM".equals(curEdge) ? "● " : "") + NetflixI18n.t("Viền đen", "Outline"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleBgOpacity("NONE"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleBgOpacity("SEMI_TRANSPARENT"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleEdgeStyle("DROP_SHADOW"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSubtitleEdgeStyle("UNIFORM"); rebuild.run(); } },
            }));
            return box;
        }
        if (f == NetflixPatchFeature.PERSISTENT_PLAYBACK_SPEED) {
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            final int cur = NetflixSettings.getPersistentSpeedX100();
            box.addView(makeChipRow(activity, new String[]{
                    (cur == 100 ? "● " : "") + "1.0x",
                    (cur == 125 ? "● " : "") + "1.25x",
                    (cur == 150 ? "● " : "") + "1.5x",
                    (cur == 175 ? "● " : "") + "1.75x",
                    (cur == 200 ? "● " : "") + "2.0x",
                    (cur == 250 ? "● " : "") + "2.5x",
                    (cur == 300 ? "● " : "") + "3.0x",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setPersistentSpeedX100(100); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPersistentSpeedX100(125); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPersistentSpeedX100(150); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPersistentSpeedX100(175); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPersistentSpeedX100(200); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPersistentSpeedX100(250); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPersistentSpeedX100(300); rebuild.run(); } },
            }));
            final int maxX10 = NetflixSettings.getSpeedSliderMaxX10();
            box.addView(makeChipRow(activity, new String[]{
                    (maxX10 == 20 ? "● " : "") + NetflixI18n.t("Trần 2.0x", "Max 2.0x"),
                    (maxX10 == 25 ? "● " : "") + NetflixI18n.t("Trần 2.5x", "Max 2.5x"),
                    (maxX10 == 30 ? "● " : "") + NetflixI18n.t("Trần 3.0x", "Max 3.0x"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setSpeedSliderMaxX10(20); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSpeedSliderMaxX10(25); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setSpeedSliderMaxX10(30); rebuild.run(); } },
            }));
            return box;
        }
        if (f == NetflixPatchFeature.BLOCK_UMA_POPUPS) {
            return makeChipRow(activity, new String[]{
                    (NetflixSettings.isBlockHardUma() ? "✓ " : "") + NetflixI18n.t("Chặn cả hộp thoại bắt buộc", "Block critical/blocking UMAs"),
            }, new Runnable[]{
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setBlockHardUma(!NetflixSettings.isBlockHardUma());
                            rebuild.run();
                        }
                    }
            });
        }
        if (f == NetflixPatchFeature.SANITIZE_SHARE_LINKS) {
            return makeChipRow(activity, new String[]{
                    (NetflixSettings.isStripShareLocale() ? "✓ " : "") + NetflixI18n.t("Gỡ mã vùng (/vn/) khỏi link", "Strip locale prefix (/vn/)"),
            }, new Runnable[]{
                    new Runnable() {
                        @Override
                        public void run() {
                            NetflixSettings.setStripShareLocale(!NetflixSettings.isStripShareLocale());
                            rebuild.run();
                        }
                    }
            });
        }
        if (f == NetflixPatchFeature.AUDIO_VOLUME_BOOST) {
            final int curDb = NetflixSettings.getAudioBoostDb();
            return makeChipRow(activity, new String[]{
                    (curDb == 3 ? "● " : "") + "+3 dB",
                    (curDb == 6 ? "● " : "") + "+6 dB",
                    (curDb == 9 ? "● " : "") + "+9 dB",
                    (curDb == 12 ? "● " : "") + "+12 dB",
                    (curDb == 15 ? "● " : "") + "+15 dB",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setAudioBoostDb(3); NetflixRuntime.refreshAudioVolumeBoost(); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setAudioBoostDb(6); NetflixRuntime.refreshAudioVolumeBoost(); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setAudioBoostDb(9); NetflixRuntime.refreshAudioVolumeBoost(); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setAudioBoostDb(12); NetflixRuntime.refreshAudioVolumeBoost(); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setAudioBoostDb(15); NetflixRuntime.refreshAudioVolumeBoost(); rebuild.run(); } },
            });
        }
        if (f == NetflixPatchFeature.HIDE_PLAYER_BUTTONS) {
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            box.addView(makeChipRow(activity, new String[]{
                    (NetflixSettings.isHideBtnMoments() ? "✓ " : "") + "Moments",
                    (NetflixSettings.isHideBtnCast() ? "✓ " : "") + "Cast",
                    (NetflixSettings.isHideBtnLock() ? "✓ " : "") + NetflixI18n.t("Khóa", "Lock"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setHideBtnMoments(!NetflixSettings.isHideBtnMoments()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideBtnCast(!NetflixSettings.isHideBtnCast()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideBtnLock(!NetflixSettings.isHideBtnLock()); rebuild.run(); } },
            }));
            box.addView(makeChipRow(activity, new String[]{
                    (NetflixSettings.isHideBtnReport() ? "✓ " : "") + NetflixI18n.t("Báo lỗi", "Report"),
                    (NetflixSettings.isHideBtnNext() ? "✓ " : "") + NetflixI18n.t("Tập tiếp", "Next Ep"),
                    (NetflixSettings.isHideBtnKeyPlays() ? "✓ " : "") + "Key Plays",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setHideBtnReport(!NetflixSettings.isHideBtnReport()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideBtnNext(!NetflixSettings.isHideBtnNext()); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setHideBtnKeyPlays(!NetflixSettings.isHideBtnKeyPlays()); rebuild.run(); } },
            }));
            return box;
        }
        if (f == NetflixPatchFeature.PREFERRED_LANGUAGE) {
            LinearLayout box = new LinearLayout(activity);
            box.setOrientation(LinearLayout.VERTICAL);
            final String curAudio = NetflixSettings.getPrefAudioLang();
            TextView aLbl = new TextView(activity);
            aLbl.setText(NetflixI18n.t("Âm thanh ưu tiên:", "Preferred Audio:"));
            aLbl.setTextColor(TEXT_SECONDARY);
            aLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            aLbl.setPadding(0, dp(activity, 4), 0, dp(activity, 2));
            box.addView(aLbl);
            box.addView(makeChipRow(activity, new String[]{
                    ("default".equals(curAudio) ? "● " : "") + NetflixI18n.t("Mặc định", "Default"),
                    ("original".equals(curAudio) ? "● " : "") + NetflixI18n.t("Bản gốc", "Original"),
                    ("en".equals(curAudio) ? "● " : "") + "EN",
                    ("ja".equals(curAudio) ? "● " : "") + "JA",
                    ("ko".equals(curAudio) ? "● " : "") + "KO",
                    ("vi".equals(curAudio) ? "● " : "") + "VI",
                    ("zh".equals(curAudio) ? "● " : "") + "ZH",
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefAudioLang("default"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefAudioLang("original"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefAudioLang("en"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefAudioLang("ja"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefAudioLang("ko"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefAudioLang("vi"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefAudioLang("zh"); rebuild.run(); } },
            }));
            final String curSub = NetflixSettings.getPrefSubLang();
            TextView sLbl = new TextView(activity);
            sLbl.setText(NetflixI18n.t("Phụ đề ưu tiên:", "Preferred Subtitle:"));
            sLbl.setTextColor(TEXT_SECONDARY);
            sLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            sLbl.setPadding(0, dp(activity, 4), 0, dp(activity, 2));
            box.addView(sLbl);
            box.addView(makeChipRow(activity, new String[]{
                    ("default".equals(curSub) ? "● " : "") + NetflixI18n.t("Mặc định", "Default"),
                    ("vi".equals(curSub) ? "● " : "") + "VI",
                    ("en".equals(curSub) ? "● " : "") + "EN",
                    ("ja".equals(curSub) ? "● " : "") + "JA",
                    ("ko".equals(curSub) ? "● " : "") + "KO",
                    ("zh".equals(curSub) ? "● " : "") + "ZH",
                    ("off".equals(curSub) ? "● " : "") + NetflixI18n.t("Tắt", "Off"),
            }, new Runnable[]{
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefSubLang("default"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefSubLang("vi"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefSubLang("en"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefSubLang("ja"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefSubLang("ko"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefSubLang("zh"); rebuild.run(); } },
                    new Runnable() { @Override public void run() { NetflixSettings.setPrefSubLang("off"); rebuild.run(); } },
            }));
            return box;
        }
        return null;
    }

    private static View makeSleepTimerCard(final Activity activity, final Runnable rebuild) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedRect(BG_CARD, dp(activity, 10)));
        int p = dp(activity, 12);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(activity, 8);
        card.setLayoutParams(lp);

        int rem = NetflixRuntime.getSleepTimerRemainingMinutes();
        TextView tv = new TextView(activity);
        tv.setText(NetflixI18n.t("Hẹn giờ ngủ", "Sleep Timer") + (rem > 0
                ? " (" + rem + NetflixI18n.t(" phút còn lại)", "m left)")
                : NetflixI18n.t(" (Đang tắt)", " (Off)")));
        tv.setTextColor(TEXT_PRIMARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(tv);

        card.addView(makeChipRow(activity, new String[]{
                NetflixI18n.t("Tắt", "Off"), "15m", "30m", "45m", "60m", "90m"
        }, new Runnable[]{
                new Runnable() { @Override public void run() { NetflixRuntime.cancelSleepTimer(); rebuild.run(); } },
                new Runnable() { @Override public void run() { NetflixRuntime.startSleepTimer(15); rebuild.run(); } },
                new Runnable() { @Override public void run() { NetflixRuntime.startSleepTimer(30); rebuild.run(); } },
                new Runnable() { @Override public void run() { NetflixRuntime.startSleepTimer(45); rebuild.run(); } },
                new Runnable() { @Override public void run() { NetflixRuntime.startSleepTimer(60); rebuild.run(); } },
                new Runnable() { @Override public void run() { NetflixRuntime.startSleepTimer(90); rebuild.run(); } },
        }));
        return card;
    }

    private static View makeQuickActionsCard(final Activity activity) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedRect(BG_CARD, dp(activity, 10)));
        int p = dp(activity, 10);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(activity, 8);
        card.setLayoutParams(lp);

        HorizontalScrollView hsv = new HorizontalScrollView(activity);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(activity);
        row.setOrientation(LinearLayout.HORIZONTAL);

        boolean first = true;
        if (NetflixSettings.isApplied(NetflixPatchFeature.HIDDEN_CATEGORIES)) {
            Button cats = makeChipButton(activity, NetflixI18n.t("Thể loại ẩn (4799)", "Hidden Categories"));
            cats.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    NetflixRuntime.openHiddenCategories(activity);
                }
            });
            row.addView(cats);
            first = false;

            Button surprise = makeChipButton(activity, NetflixI18n.t("Ngẫu nhiên", "Surprise Me"));
            ((LinearLayout.LayoutParams) surprise.getLayoutParams()).leftMargin = dp(activity, 8);
            surprise.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    NetflixRuntime.openSurpriseMe(activity);
                }
            });
            row.addView(surprise);
        }

        if (NetflixSettings.isApplied(NetflixPatchFeature.UNLOCK_CATALOG_LANGUAGES)) {
            Button profLang = makeChipButton(activity, NetflixI18n.t("Ngôn ngữ Profile", "Profile Languages"));
            if (!first) {
                ((LinearLayout.LayoutParams) profLang.getLayoutParams()).leftMargin = dp(activity, 8);
            }
            profLang.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    NetflixRuntime.openProfileLanguages(activity);
                }
            });
            row.addView(profLang);
        }

        hsv.addView(row);
        card.addView(hsv);
        return card;
    }

    private static View makeBackupAndLogsCard(final Activity activity, final Runnable rebuild) {
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundedRect(BG_CARD, dp(activity, 10)));
        int p = dp(activity, 12);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(activity, 8);
        card.setLayoutParams(lp);

        TextView tv = new TextView(activity);
        tv.setText(NetflixI18n.t("Sao lưu & Nhật ký chẩn đoán", "Backup & Diagnostic Logs"));
        tv.setTextColor(TEXT_PRIMARY);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(tv);

        card.addView(makeChipRow(activity, new String[]{
                NetflixI18n.t("Sao chép JSON", "Copy JSON"),
                NetflixI18n.t("Nhập JSON", "Import JSON"),
                NetflixI18n.t("Xem Log", "View Logs"),
                NetflixI18n.t("Đặt lại", "Reset"),
        }, new Runnable[]{
                new Runnable() {
                    @Override
                    public void run() {
                        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null) {
                            cm.setPrimaryClip(ClipData.newPlainText("zaxor_netflix_settings", NetflixSettings.exportJson()));
                            Toast.makeText(activity, NetflixI18n.t("Đã sao chép JSON cài đặt.", "Copied settings JSON."), Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                            CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(activity);
                            int n = NetflixSettings.importJson(cs == null ? "" : cs.toString());
                            if (n >= 0) {
                                Toast.makeText(activity, NetflixI18n.t("Đã nhập " + n + " mục.", "Imported " + n + " keys."), Toast.LENGTH_SHORT).show();
                                rebuild.run();
                            } else {
                                Toast.makeText(activity, NetflixI18n.t("JSON không hợp lệ.", "Invalid JSON."), Toast.LENGTH_SHORT).show();
                            }
                        }
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        String logs = NetflixLogger.dump();
                        new AlertDialog.Builder(activity)
                                .setTitle("Zaxor Netflix Logs")
                                .setMessage(logs)
                                .setPositiveButton("Copy", new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d, int w) {
                                        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
                                        if (cm != null) {
                                            cm.setPrimaryClip(ClipData.newPlainText("zaxor_netflix_logs", NetflixLogger.dump()));
                                        }
                                    }
                                })
                                .setNegativeButton("Close", null)
                                .show();
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        NetflixSettings.resetAllToDefaults();
                        rebuild.run();
                        Toast.makeText(activity, NetflixI18n.t("Đã đặt lại mặc định.", "Reset to defaults."), Toast.LENGTH_SHORT).show();
                    }
                }
        }));
        return card;
    }

    private static View makeSwitchCard(
            Context ctx,
            String title,
            String desc,
            boolean checked,
            CompoundButton.OnCheckedChangeListener listener
    ) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(roundedRect(BG_CARD, dp(ctx, 10)));
        int p = dp(ctx, 12);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(ctx, 8);
        card.setLayoutParams(lp);

        LinearLayout textCol = new LinearLayout(ctx);
        textCol.setOrientation(LinearLayout.VERTICAL);
        textCol.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView t = new TextView(ctx);
        t.setText(title);
        t.setTextColor(TEXT_PRIMARY);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(t);

        TextView d = new TextView(ctx);
        d.setText(desc);
        d.setTextColor(TEXT_SECONDARY);
        d.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        textCol.addView(d);
        card.addView(textCol);

        Switch sw = new Switch(ctx);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(listener);
        card.addView(sw);
        return card;
    }

    private static View makeChipRow(Context ctx, String[] labels, final Runnable[] actions) {
        HorizontalScrollView hsv = new HorizontalScrollView(ctx);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = dp(ctx, 8);
        hsv.setLayoutParams(hlp);

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            Button btn = makeChipButton(ctx, labels[i]);
            LinearLayout.LayoutParams blp = (LinearLayout.LayoutParams) btn.getLayoutParams();
            if (i > 0) {
                blp.leftMargin = dp(ctx, 6);
            }
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    actions[idx].run();
                }
            });
            row.addView(btn);
        }
        hsv.addView(row);
        return hsv;
    }

    private static Button makeChipButton(Context ctx, String label) {
        Button b = new Button(ctx);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(TEXT_PRIMARY);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setBackground(roundedRect(BG_CHIP, dp(ctx, 8)));
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(ctx, 10), dp(ctx, 6), dp(ctx, 10), dp(ctx, 6));
        b.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return b;
    }

    private static GradientDrawable roundedRect(int color, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    private static int dp(Context ctx, int v) {
        return Math.round(v * ctx.getResources().getDisplayMetrics().density);
    }
}
