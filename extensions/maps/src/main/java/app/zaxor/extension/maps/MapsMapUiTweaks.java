package app.zaxor.extension.maps;

/**
 * Runtime gates for native Google Maps 26.47.00 UI & Navigation unlocks:
 * - Always show map scale bar (bypass ScalebarView fade-out)
 * - Hide Live View / Lens AR camera button in search bar
 * - Unlock native Speed Limits setting in Navigation Settings
 * - Unlock 3D Buildings during Turn-by-Turn Navigation
 */
public final class MapsMapUiTweaks {
    private MapsMapUiTweaks() {}

    public static boolean shouldAlwaysShowScalebar() {
        if (!ZaxorMapsPrefs.alwaysScalebarPatched() || ZaxorMapsPrefs.isMasterPaused() || !ZaxorMapsPrefs.ALWAYS_SCALEBAR) {
            return false;
        }
        ZaxorMapsPrefs.recordHit("scalebar.always");
        return true;
    }

    public static boolean overrideScalebarAlways(boolean stockAlways) {
        if (shouldAlwaysShowScalebar()) return true;
        return stockAlways;
    }

    public static boolean shouldHideLiveViewButton() {
        if (!ZaxorMapsPrefs.hideLiveViewPatched() || ZaxorMapsPrefs.isMasterPaused() || !ZaxorMapsPrefs.HIDE_LIVE_VIEW) {
            return false;
        }
        ZaxorMapsPrefs.recordHit("live_view.hidden");
        return true;
    }

    public static boolean overrideSpeedLimitsEverShown(boolean stockValue) {
        if (ZaxorMapsPrefs.unlockSpeedLimitsPatched() && !ZaxorMapsPrefs.isMasterPaused() && ZaxorMapsPrefs.UNLOCK_SPEED_LIMITS) {
            ZaxorMapsPrefs.recordHit("speed_limits.unlocked");
            return true;
        }
        return stockValue;
    }

    public static boolean override3dNavBuildingsFlag(boolean stockValue) {
        if (ZaxorMapsPrefs.unlock3dNavPatched() && !ZaxorMapsPrefs.isMasterPaused() && ZaxorMapsPrefs.UNLOCK_3D_NAV) {
            ZaxorMapsPrefs.recordHit("nav_3d_buildings.unlocked");
            return true;
        }
        return stockValue;
    }

    /** Clamps custom UI font scale percentage (0 = Auto/System, or 75..160; UI presets offer 85..145). */
    public static int clampFontScalePct(int pct) {
        if (pct <= 0) return 0;
        if (pct < 75) return 75;
        if (pct > 160) return 160;
        return pct;
    }

    /** Returns custom fontScale float (> 0) or 0f when Auto / paused / unpatched. */
    public static float effectiveFontScale() {
        if (!ZaxorMapsPrefs.fontScalePatched() || ZaxorMapsPrefs.isMasterPaused()) return 0f;
        int pct = clampFontScalePct(ZaxorMapsPrefs.FONT_SCALE_PCT);
        if (pct <= 0) return 0f;
        ZaxorMapsPrefs.recordHit("font_scale.applied");
        return pct / 100f;
    }
}
