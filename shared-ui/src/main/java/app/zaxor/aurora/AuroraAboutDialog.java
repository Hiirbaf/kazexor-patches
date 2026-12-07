package app.zaxor.aurora;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/**
 * Premium futuristic About, Real Build/Patch Telemetry, Integrated Changelog & Open-Source
 * Attribution modal shared across all 11 patched applications.
 *
 * <p>Displays strictly authentic project metadata passed via {@link AuroraTokens.BrandSpec} and
 * real runtime counts — never fabricated statistics.
 */
public final class AuroraAboutDialog {
    private AuroraAboutDialog() { }

    public static Dialog show(Activity activity, AuroraTokens.BrandSpec brand,
            int activeCount, int appliedCount, boolean vi) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return null;
        AuroraConfig cfg = AuroraConfig.load(activity);
        AuroraTokens.AuroraPalette p = AuroraTokens.resolve(activity, cfg, brand);

        ScrollView scroll = new ScrollView(activity);
        scroll.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);

        // --- Aurora Hero Identity Header ---
        AuroraGraphics.AuroraHeroContainer hero = new AuroraGraphics.AuroraHeroContainer(activity, p);
        LinearLayout heroCol = new LinearLayout(activity);
        heroCol.setOrientation(LinearLayout.VERTICAL);
        heroCol.setPadding(AuroraMotion.dp(activity, 16), AuroraMotion.dp(activity, 16),
            AuroraMotion.dp(activity, 16), AuroraMotion.dp(activity, 16));

        LinearLayout brandRow = new LinearLayout(activity);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        AuroraGraphics.IconMedallionView badge = new AuroraGraphics.IconMedallionView(
            activity, AuroraGraphics.Icon.SPARKLE, p.accent, p);
        int bsz = AuroraMotion.dp(activity, 42);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(bsz, bsz);
        blp.rightMargin = AuroraMotion.dp(activity, 12);
        brandRow.addView(badge, blp);

        LinearLayout nameCol = new LinearLayout(activity);
        nameCol.setOrientation(LinearLayout.VERTICAL);
        TextView appTitle = new TextView(activity);
        appTitle.setText(brand.appName);
        appTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f);
        appTitle.setTypeface(Typeface.DEFAULT_BOLD);
        appTitle.setTextColor(p.heroTextPrimary);
        nameCol.addView(appTitle);

        TextView tag = new TextView(activity);
        tag.setText(brand.tagline.isEmpty()
            ? (vi ? "Hệ sinh thái Aurora X0R • 100% Non-Root" : "Aurora X0R Suite • 100% Non-Root")
            : brand.tagline);
        tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tag.setTextColor(p.heroTextSecondary);
        nameCol.addView(tag);
        brandRow.addView(nameCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        heroCol.addView(brandRow);
        hero.addView(heroCol);
        body.addView(hero);

        // --- 2x2 Real Live Telemetry Bento ---
        float hz = AuroraMotion.detectRefreshRate(activity);
        int gap = AuroraMotion.dp(activity, 8);
        LinearLayout row1 = new LinearLayout(activity);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r1lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r1lp.topMargin = AuroraMotion.dp(activity, 12);
        r1lp.bottomMargin = gap;

        LinearLayout t1 = AuroraComponents.makeBentoTile(activity, p, AuroraGraphics.Icon.LAYERS, p.accent,
            vi ? "Bản vá đang bật" : "Active / Applied",
            appliedCount > 0 ? (activeCount + " / " + appliedCount) : String.valueOf(activeCount),
            "LIVE", null);
        LinearLayout t2 = AuroraComponents.makeBentoTile(activity, p, AuroraGraphics.Icon.BOLT, p.accentSecondary,
            vi ? "Màn hình & Android" : "Display & Android",
            String.format(Locale.US, "%.0fHz • %s (API %d)",
                hz, AuroraConfig.androidReleaseLabel(Build.VERSION.SDK_INT), Build.VERSION.SDK_INT),
            AuroraConfig.perfModeLabel(cfg.perfMode, false), null);
        LinearLayout.LayoutParams c1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c1.rightMargin = gap;
        row1.addView(t1, c1);
        row1.addView(t2, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(row1, r1lp);

        LinearLayout row2 = new LinearLayout(activity);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout t3 = AuroraComponents.makeBentoTile(activity, p, AuroraGraphics.Icon.SPARKLE, p.success,
            vi ? "Phiên bản gói vá" : "Patch Bundle",
            brand.bundleVersion.isEmpty() ? "X0R" : ("v" + brand.bundleVersion.replace("v", "")),
            "NON-ROOT", null);
        LinearLayout t4 = AuroraComponents.makeBentoTile(activity, p, AuroraGraphics.Icon.INFO, p.info,
            vi ? "Phiên bản ứng dụng" : "Host App Version",
            brand.hostVersion.isEmpty() ? "Installed" : brand.hostVersion,
            "VERIFIED", null);
        LinearLayout.LayoutParams c3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        c3.rightMargin = gap;
        row2.addView(t3, c3);
        row2.addView(t4, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(row2);

        // --- Integrated Changelog ---
        if (brand.changelog.length > 0) {
            body.addView(AuroraComponents.makeSectionHeading(activity, p,
                vi ? "Nhật ký cập nhật" : "Integrated Changelog"));
            LinearLayout logCard = new LinearLayout(activity);
            logCard.setOrientation(LinearLayout.VERTICAL);
            int pad = AuroraMotion.dp(activity, 12);
            logCard.setPadding(pad, pad, pad, pad);
            logCard.setBackground(AuroraGraphics.makeGlassCard(activity, p, false, false, 0));
            for (int i = 0; i < brand.changelog.length; i++) {
                TextView line = new TextView(activity);
                line.setText("• " + brand.changelog[i]);
                line.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                line.setTextColor(i == 0 ? p.textPrimary : p.textSecondary);
                if (i == 0) line.setTypeface(Typeface.DEFAULT_BOLD);
                line.setPadding(0, AuroraMotion.dp(activity, 3), 0, AuroraMotion.dp(activity, 3));
                logCard.addView(line);
            }
            body.addView(logCard);
        }

        // --- Open-Source Attribution & GitHub ---
        body.addView(AuroraComponents.makeSectionHeading(activity, p,
            vi ? "Mã nguồn mở & Bản quyền" : "Open-Source Attribution"));
        LinearLayout ossCard = new LinearLayout(activity);
        ossCard.setOrientation(LinearLayout.VERTICAL);
        int opad = AuroraMotion.dp(activity, 12);
        ossCard.setPadding(opad, opad, opad, opad);
        ossCard.setBackground(AuroraGraphics.makeGlassCard(activity, p, false, false, 0));
        TextView ossText = new TextView(activity);
        ossText.setText(vi
            ? "Phát triển trên nền Morphe Patcher (GPL-3.0). Hệ giao diện Aurora X0R là thiết kế gốc 100% không cần Root. Kho mã nguồn: " + brand.repoUrl
            : "Built on Morphe Patcher (GPL-3.0). Aurora X0R Design System is an original 100% Non-Root UI engine. Repository: " + brand.repoUrl);
        ossText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        ossText.setTextColor(p.textSecondary);
        ossCard.addView(ossText);
        body.addView(ossCard);

        // --- Action Buttons ---
        LinearLayout actions = new LinearLayout(activity);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        alp.topMargin = AuroraMotion.dp(activity, 14);

        final Dialog[] dlgRef = new Dialog[1];
        TextView ghBtn = AuroraComponents.makeButton(activity, p, "GitHub", 1, v -> {
            try {
                Uri uri = Uri.parse(brand.repoUrl);
                if (uri != null && "https".equalsIgnoreCase(uri.getScheme())
                        && uri.getHost() != null && !uri.getHost().isEmpty()) {
                    Intent viewIntent = new Intent(Intent.ACTION_VIEW, uri);
                    viewIntent.addCategory(Intent.CATEGORY_BROWSABLE);
                    activity.startActivity(viewIntent);
                }
            } catch (Throwable ignored) { }
        });
        TextView closeBtn = AuroraComponents.makeButton(activity, p, vi ? "Đóng" : "Close", 0, v -> {
            if (dlgRef[0] != null) dlgRef[0].dismiss();
        });
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        gLp.rightMargin = AuroraMotion.dp(activity, 8);
        actions.addView(ghBtn, gLp);
        actions.addView(closeBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(actions, alp);

        scroll.addView(body);
        Dialog dialog = AuroraComponents.createGlassModal(activity, p, cfg, scroll);
        dlgRef[0] = dialog;
        dialog.show();
        return dialog;
    }
}
