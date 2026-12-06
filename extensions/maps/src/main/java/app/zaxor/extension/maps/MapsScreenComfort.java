package app.zaxor.extension.maps;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Runtime Screen Comfort controller on MapsActivity:
 * 1) Per-window Outdoor Brightness Boost (75% / 90% / 100%, zero WRITE_SETTINGS permission)
 * 2) Non-touchable AMOLED Night Dimmer overlay inside DecorView (20%–75%, zero SYSTEM_ALERT_WINDOW)
 */
public final class MapsScreenComfort {
    private static final String TAG_DIMMER = "zaxor_night_dimmer_overlay";

    private static final Map<Window, Boolean> BRIGHTNESS_OWNED =
            Collections.synchronizedMap(new WeakHashMap<Window, Boolean>());

    private MapsScreenComfort() {}

    /** Clamps brightness percentage: 0 = Auto (system), or 10..100. */
    public static int clampBrightnessPct(int pct) {
        if (pct <= 0) return 0;
        if (pct < 10) return 10;
        if (pct > 100) return 100;
        return pct;
    }

    /** Clamps night dimmer opacity percentage: 0 (Off) .. 75 (max safe visibility). */
    public static int clampNightDimmerPct(int pct) {
        if (pct <= 0) return 0;
        if (pct > 75) return 75;
        return pct;
    }

    /** Converts dimmer opacity percent (0..75) to ARGB black scrim color. */
    public static int dimmerColorForPct(int pct) {
        int clamped = clampNightDimmerPct(pct);
        if (clamped <= 0) return 0;
        int alpha = Math.round((clamped / 100f) * 255f);
        return (alpha & 0xFF) << 24;
    }

    public static void apply(Activity activity) {
        if (!MapsWindowSecurity.isMainMapsActivity(activity)) return;
        try {
            ZaxorMapsPrefs.refresh(activity);
            if (!ZaxorMapsPrefs.screenComfortPatched()) return;
            Window window = activity.getWindow();
            if (window == null) return;
            boolean paused = ZaxorMapsPrefs.isMasterPaused();

            int brightPct = paused ? 0 : clampBrightnessPct(ZaxorMapsPrefs.BRIGHTNESS_BOOST_PCT);
            WindowManager.LayoutParams lp = window.getAttributes();
            if (lp != null) {
                if (brightPct > 0) {
                    float target = brightPct / 100f;
                    if (Math.abs(lp.screenBrightness - target) > 0.005f) {
                        lp.screenBrightness = target;
                        window.setAttributes(lp);
                    }
                    BRIGHTNESS_OWNED.put(window, Boolean.TRUE);
                    ZaxorMapsPrefs.recordHit("comfort.brightness");
                } else if (Boolean.TRUE.equals(BRIGHTNESS_OWNED.remove(window))) {
                    lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE;
                    window.setAttributes(lp);
                }
            }

            int dimPct = paused ? 0 : clampNightDimmerPct(ZaxorMapsPrefs.NIGHT_DIMMER_PCT);
            View rawDecor = window.getDecorView();
            if (!(rawDecor instanceof ViewGroup)) return;
            ViewGroup decor = (ViewGroup) rawDecor;
            View existing = decor.findViewWithTag(TAG_DIMMER);
            if (dimPct > 0) {
                int color = dimmerColorForPct(dimPct);
                if (existing == null) {
                    View overlay = new View(activity);
                    overlay.setTag(TAG_DIMMER);
                    overlay.setClickable(false);
                    overlay.setFocusable(false);
                    overlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                    overlay.setBackgroundColor(color);
                    // Never stack above the App Lock shield if present.
                    View lockShield = decor.findViewWithTag(MapsAppLock.TAG_SHIELD);
                    int insertIdx = lockShield != null ? decor.indexOfChild(lockShield) : -1;
                    FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT);
                    if (insertIdx >= 0) decor.addView(overlay, insertIdx, dlp);
                    else decor.addView(overlay, dlp);
                } else {
                    existing.setBackgroundColor(color);
                    if (decor.findViewWithTag(MapsAppLock.TAG_SHIELD) == null) {
                        existing.bringToFront();
                    }
                }
                ZaxorMapsPrefs.recordHit("comfort.dimmer");
            } else if (existing != null) {
                decor.removeView(existing);
            }
        } catch (Throwable ignored) {}
    }
}
