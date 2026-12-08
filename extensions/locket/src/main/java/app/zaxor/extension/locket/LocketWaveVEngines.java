// extensions/locket/src/main/java/app/zaxor/extension/locket/LocketWaveVEngines.java
// Java / Android API 26+ / Wave V Non-Root Engines: Battery-Aware Widget Throttle,
// Offline Caption & Music History LRU, and High-Contrast Outdoor Camera HUD.

package app.zaxor.extension.locket;

import android.content.Context;
import android.os.BatteryManager;
import android.os.PowerManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

/**
 * Pure non-root runtime engines for Locket X0R Wave V.
 * Zero root, zero DRM/entitlement bypass, API 26+ compile-clean, and 100% ON/OFF reversible.
 */
@SuppressWarnings("unused")
public final class LocketWaveVEngines {

    public static final int LOW_BATTERY_THRESHOLD_PCT = 15;
    public static final int THROTTLED_WIDGET_INTERVAL_MIN = 60;
    public static final int MAX_HISTORY_ITEMS = 40;

    private static final Object HISTORY_LOCK = new Object();
    private static final LinkedList<String> RECENT_CAPTIONS = new LinkedList<>();
    private static final LinkedList<String> RECENT_TRACKS = new LinkedList<>();

    private LocketWaveVEngines() {
    }

    // ── 1. Battery-Aware Widget Refresh Throttle ────────────────────────────

    public static boolean isWidgetBatteryThrottleActive() {
        return LocketPatchesSettings.isApplied(LocketPatchFeature.WIDGET_BATTERY_THROTTLE)
                && LocketPatchesSettings.isActive(LocketPatchFeature.WIDGET_BATTERY_THROTTLE);
    }

    /**
     * Pure refresh-interval calculator: when throttle is active and the device is in Battery Saver
     * or at/below 15% charge, stretches background refresh to at least 60 minutes without mutating
     * the user's saved widget interval preference. Manual mode (0 min) remains 0.
     */
    public static int resolveEffectiveWidgetIntervalMinutes(
            int configuredMinutes,
            boolean throttleActive,
            boolean powerSaveMode,
            int batteryPct
    ) {
        if (configuredMinutes <= 0) {
            return configuredMinutes;
        }
        if (!throttleActive) {
            return configuredMinutes;
        }
        boolean lowBattery = batteryPct >= 0 && batteryPct <= LOW_BATTERY_THRESHOLD_PCT;
        if (powerSaveMode || lowBattery) {
            return Math.max(configuredMinutes, THROTTLED_WIDGET_INTERVAL_MIN);
        }
        return configuredMinutes;
    }

    public static int resolveLiveWidgetIntervalMinutes(Context context, int configuredMinutes) {
        if (!isWidgetBatteryThrottleActive() || context == null) {
            return configuredMinutes;
        }
        boolean powerSave = false;
        int pct = 100;
        try {
            PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                powerSave = pm.isPowerSaveMode();
            }
            BatteryManager bm = (BatteryManager) context.getSystemService(Context.BATTERY_SERVICE);
            if (bm != null) {
                int cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                if (cap >= 0 && cap <= 100) {
                    pct = cap;
                }
            }
        } catch (Throwable ignored) {
        }
        return resolveEffectiveWidgetIntervalMinutes(configuredMinutes, true, powerSave, pct);
    }

    // ── 2. Offline Caption & Music History LRU ──────────────────────────────

    public static boolean isOfflineHistoryActive() {
        return LocketPatchesSettings.isApplied(LocketPatchFeature.OFFLINE_CAPTION_MUSIC_HISTORY)
                && LocketPatchesSettings.isActive(LocketPatchFeature.OFFLINE_CAPTION_MUSIC_HISTORY);
    }

    public static void recordCaption(String captionText) {
        recordCaption(captionText, isOfflineHistoryActive());
    }

    static void recordCaption(String captionText, boolean enabled) {
        if (!enabled || captionText == null) {
            return;
        }
        String clean = captionText.trim();
        if (clean.isEmpty()) {
            return;
        }
        if (clean.length() > 140) {
            clean = clean.substring(0, 140);
        }
        synchronized (HISTORY_LOCK) {
            RECENT_CAPTIONS.remove(clean);
            RECENT_CAPTIONS.addFirst(clean);
            while (RECENT_CAPTIONS.size() > MAX_HISTORY_ITEMS) {
                RECENT_CAPTIONS.removeLast();
            }
        }
    }

    public static void recordMusicTrack(String artist, String title) {
        recordMusicTrack(artist, title, isOfflineHistoryActive());
    }

    static void recordMusicTrack(String artist, String title, boolean enabled) {
        if (!enabled || title == null || title.trim().isEmpty()) {
            return;
        }
        String cleanTitle = title.trim();
        String cleanArtist = artist == null ? "" : artist.trim();
        String entry = cleanArtist.isEmpty() ? cleanTitle : (cleanTitle + " — " + cleanArtist);
        if (entry.length() > 160) {
            entry = entry.substring(0, 160);
        }
        synchronized (HISTORY_LOCK) {
            RECENT_TRACKS.remove(entry);
            RECENT_TRACKS.addFirst(entry);
            while (RECENT_TRACKS.size() > MAX_HISTORY_ITEMS) {
                RECENT_TRACKS.removeLast();
            }
        }
    }

    public static List<String> getRecentCaptions() {
        synchronized (HISTORY_LOCK) {
            return Collections.unmodifiableList(new ArrayList<>(RECENT_CAPTIONS));
        }
    }

    public static List<String> getRecentTracks() {
        synchronized (HISTORY_LOCK) {
            return Collections.unmodifiableList(new ArrayList<>(RECENT_TRACKS));
        }
    }

    public static void clearHistory() {
        synchronized (HISTORY_LOCK) {
            RECENT_CAPTIONS.clear();
            RECENT_TRACKS.clear();
        }
    }

    // ── 3. High-Contrast Outdoor Camera HUD ─────────────────────────────────

    public static boolean isHighContrastHudActive() {
        return LocketPatchesSettings.isApplied(LocketPatchFeature.HIGH_CONTRAST_CAMERA_HUD)
                && LocketPatchesSettings.isActive(LocketPatchFeature.HIGH_CONTRAST_CAMERA_HUD);
    }

    /**
     * Computes a WCAG AA high-contrast pill scrim ARGB color for camera HUD badges (zoom, timer,
     * flash, horizon) when shooting outdoors in direct sunlight.
     */
    public static int computeHudScrimArgb(boolean featureActive, boolean outdoorSunlight) {
        if (!featureActive) {
            return 0x66000000; // Stock subtle 40% scrim
        }
        return outdoorSunlight ? 0xEB090D16 : 0xD90B101B; // >= 85-92% obsidian scrim for >= 12:1 contrast
    }

    public static int computeHudTextArgb(boolean featureActive) {
        return featureActive ? 0xFFFFFFFF : 0xE6F8FAFC;
    }
}
