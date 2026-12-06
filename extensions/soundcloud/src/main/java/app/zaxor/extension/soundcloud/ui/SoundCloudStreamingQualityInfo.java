// extensions/soundcloud/src/main/java/app/zaxor/extension/soundcloud/ui/SoundCloudStreamingQualityInfo.java
// Java / Android API 26+ / Bilingual info badge on Streaming Quality screen clarifying Go+ HQ & DSP status
// Inspired by Allvoid/arsound StreamingQualityHelpPatch (GPL-3.0).

package app.zaxor.extension.soundcloud.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.reflect.Method;

import app.zaxor.extension.soundcloud.SoundCloudGo;
import app.zaxor.extension.soundcloud.SoundCloudI18n;
import app.zaxor.extension.soundcloud.SoundCloudSettings;
import app.zaxor.extension.soundcloud.audio.SoundCloudAudioStudio;

@SuppressWarnings("unused")
public final class SoundCloudStreamingQualityInfo {

    private static final String BANNER_TAG = "zaxor_sc_quality_info_banner";

    private SoundCloudStreamingQualityInfo() {
    }

    /** Hooked in {@code StreamingQualitySettingsFragment.w0(LiveAndDie)} right after {@code SettingsListPicker.w0}. */
    public static void attach(Object fragment, Object presenter) {
        if (fragment == null || !SoundCloudSettings.isActive("streaming_quality_info")) {
            return;
        }
        try {
            Method getView = fragment.getClass().getMethod("getView");
            Object rootObj = getView.invoke(fragment);
            if (!(rootObj instanceof ViewGroup)) return;
            ViewGroup root = (ViewGroup) rootObj;
            if (root.findViewWithTag(BANNER_TAG) != null) return;

            Context ctx = root.getContext();
            if (ctx == null) return;
            float d = ctx.getResources().getDisplayMetrics().density;

            TextView badge = new TextView(ctx);
            badge.setTag(BANNER_TAG);
            badge.setText(buildInfoText());
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            badge.setTextColor(0xFFDADADA);
            int padH = Math.round(14 * d);
            int padV = Math.round(10 * d);
            badge.setPadding(padH, padV, padH, padV);

            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFF1A1A1A);
            bg.setCornerRadius(12 * d);
            bg.setStroke(Math.max(1, Math.round(d)), 0x44FF5500);
            badge.setBackground(bg);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            int margin = Math.round(12 * d);
            lp.setMargins(margin, margin, margin, Math.round(6 * d));

            if (root instanceof LinearLayout) {
                root.addView(badge, 0, lp);
            } else {
                root.addView(badge, lp);
            }
        } catch (Throwable ignored) {
        }
    }

    public static String buildInfoText() {
        boolean localHq = SoundCloudGo.isHqAudioEnabled(false);
        String dsp = SoundCloudAudioStudio.getTelemetrySummary();
        if (localHq) {
            return SoundCloudI18n.t(
                    "SoundCloud X0R: Local Go+ HQ toggle is ON. Actual 256 kbps AAC delivery still requires an active Go+ subscription on SoundCloud's servers. Active DSP: " + dsp,
                    "SoundCloud X0R: Công tắc Go+ HQ cục bộ đang BẬT. Luồng AAC 256 kbps thực tế vẫn do máy chủ SoundCloud quyết định theo gói Go+ của tài khoản. DSP hiện tại: " + dsp);
        }
        return SoundCloudI18n.t(
                "SoundCloud X0R: High-quality 256 kbps streaming is gated by SoundCloud's servers. Active DSP: " + dsp,
                "SoundCloud X0R: Chất lượng phát cao 256 kbps do máy chủ SoundCloud kiểm soát theo gói tài khoản. DSP hiện tại: " + dsp);
    }
}
