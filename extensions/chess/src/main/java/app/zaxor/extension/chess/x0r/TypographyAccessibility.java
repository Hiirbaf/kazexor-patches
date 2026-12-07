package app.zaxor.extension.chess.x0r;

import android.app.Activity;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import app.zaxor.extension.chess.Features;

/**
 * Independent UI font scale (85%–135%) and high-contrast all-square coordinate styling.
 */
public final class TypographyAccessibility {
    public static final String PREF_FONT_SCALE_PCT = "x0r_font_scale_pct";
    public static final String PREF_HIGH_CONTRAST_COORDS = "x0r_high_contrast_coords";

    private TypographyAccessibility() {}

    public static boolean enabled() {
        return Features.typographyPatched() && Features.isEnabled(Features.TYPOGRAPHY);
    }

    public static int fontScalePercent() {
        SharedPreferences p = Features.preferences();
        return clamp(p == null ? 100 : p.getInt(PREF_FONT_SCALE_PCT, 100), 85, 135);
    }

    public static void setFontScalePercent(int pct) {
        SharedPreferences p = Features.preferences();
        if (p != null) p.edit().putInt(PREF_FONT_SCALE_PCT, clamp(pct, 85, 135)).apply();
    }

    public static boolean highContrastCoordinates() {
        SharedPreferences p = Features.preferences();
        return enabled() && p != null && p.getBoolean(PREF_HIGH_CONTRAST_COORDS, true);
    }

    public static void setHighContrastCoordinates(boolean on) {
        SharedPreferences p = Features.preferences();
        if (p != null) p.edit().putBoolean(PREF_HIGH_CONTRAST_COORDS, on).apply();
        app.zaxor.extension.chess.arrows.Arrows.invalidateAll();
    }

    @SuppressWarnings("deprecation")
    public static void applyOnCreate(Activity activity) {
        if (activity == null || !enabled()) return;
        int pct = fontScalePercent();
        if (pct == 100) return;
        try {
            Resources res = activity.getResources();
            Configuration cfg = new Configuration(res.getConfiguration());
            cfg.fontScale = pct / 100f;
            res.updateConfiguration(cfg, res.getDisplayMetrics());
        } catch (Throwable ignored) {}
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
