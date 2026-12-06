// extensions/netflix/src/main/java/app/zaxor/extension/netflix/NetflixRuntime.java
package app.zaxor.extension.netflix;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Unified DEX runtime bridge for Zaxor Netflix patches.
 * All methods are non-root, crash-safe, and respect live Settings toggles & Master Pause.
 */
@SuppressWarnings("unused")
public final class NetflixRuntime {

    private static volatile boolean nativeLoaded;
    private static volatile long lastInterrupterAtMs;
    private static volatile WeakReference<Activity> activePlayerRef;
    private static volatile Handler sleepHandler;
    private static volatile Runnable sleepRunnable;

    private NetflixRuntime() {
    }

    public static void onAttachBaseContext(Context context) {
        NetflixSettings.init(context);
        if (!nativeLoaded) {
            nativeLoaded = true;
            try {
                System.loadLibrary("nfkill");
                NetflixLogger.info("Loaded libnfkill.so (non-root tamper bypass)");
            } catch (Throwable t) {
                NetflixLogger.error("Failed to load libnfkill.so", t);
            }
        }
    }

    public static void onApplicationCreate(Context context) {
        NetflixSettings.init(context);
        registerDynamicShortcuts(context);
    }

    public static void markApplied(String featureId) {
        NetflixSettings.markApplied(featureId);
    }

    public static void applyPatchDefault(String keyEqValue) {
        NetflixSettings.applyPatchDefault(keyEqValue);
    }

    public static boolean isFeatureActive(String featureId) {
        return NetflixSettings.isActive(featureId);
    }

    // ---------------------------------------------------------------- Playback & Player Hooks

    public static boolean shouldAllowBackgroundPlayback(boolean original) {
        if (NetflixSettings.isActive(NetflixPatchFeature.BACKGROUND_PLAYBACK)) {
            return true;
        }
        return original;
    }

    public static boolean shouldDisablePip(boolean original) {
        if (NetflixSettings.isActive(NetflixPatchFeature.ENABLE_PIP)) {
            return false;
        }
        return original;
    }

    public static boolean shouldDisablePauseTimeout() {
        return NetflixSettings.isActive(NetflixPatchFeature.DISABLE_PAUSE_TIMEOUT);
    }

    public static boolean shouldDisablePreviews(boolean original) {
        if (NetflixSettings.isActive(NetflixPatchFeature.DISABLE_AUTOPLAY) && NetflixSettings.isDisablePreviews()) {
            return true;
        }
        return original;
    }

    public static boolean shouldAllowNextEpisode(boolean original) {
        if (NetflixSettings.isActive(NetflixPatchFeature.DISABLE_AUTOPLAY) && NetflixSettings.isDisableNextEpisode()) {
            return false;
        }
        return original;
    }

    public static float getHoldPlaybackSpeed(float original) {
        if (NetflixSettings.isActive(NetflixPatchFeature.CUSTOM_HOLD_SPEED)) {
            return NetflixSettings.getHoldSpeedFloat();
        }
        return original;
    }

    public static float getMaxPlaybackSpeedCap(float originalMax) {
        if (NetflixSettings.isActive(NetflixPatchFeature.CUSTOM_HOLD_SPEED)) {
            return Math.max(originalMax, NetflixSettings.getHoldSpeedFloat());
        }
        return originalMax;
    }

    public static int getSeekStepSeconds(int originalSeconds) {
        if (NetflixSettings.isActive(NetflixPatchFeature.CUSTOM_SEEK_STEP)) {
            return NetflixSettings.getSeekStepSeconds();
        }
        return originalSeconds;
    }

    public static boolean shouldKeepBrightness() {
        return NetflixSettings.isActive(NetflixPatchFeature.KEEP_BRIGHTNESS);
    }

    public static void onInterrupterCta(final Object onClickZeroArg) {
        if (onClickZeroArg == null || !NetflixSettings.isActive(NetflixPatchFeature.SKIP_STILL_WATCHING)) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastInterrupterAtMs < 1500L) {
            return;
        }
        lastInterrupterAtMs = now;
        try {
            final Method invoke = findZeroArgMethod(onClickZeroArg.getClass());
            if (invoke == null) {
                return;
            }
            invoke.setAccessible(true);
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    try {
                        invoke.invoke(onClickZeroArg);
                        NetflixLogger.info("Auto-confirmed Still Watching interrupter");
                    } catch (Throwable t) {
                        NetflixLogger.error("Interrupter auto-confirm failed", t);
                    }
                }
            });
        } catch (Throwable t) {
            NetflixLogger.error("onInterrupterCta error", t);
        }
    }

    // ---------------------------------------------------------------- Keep Screen Awake & Sleep Timer

    public static void onPlayerResume(Activity activity) {
        if (activity == null) {
            return;
        }
        activePlayerRef = new WeakReference<>(activity);
        applyPlayerKeepScreenAwake(activity);
        rescheduleSleepTimerIfNeeded();
    }

    public static void onPlayerPause(Activity activity) {
        // Keep weak ref in case user resumes, do not cancel sleep timer across brief pauses.
    }

    public static void onPlayerDestroy(Activity activity) {
        WeakReference<Activity> ref = activePlayerRef;
        if (ref != null && ref.get() == activity) {
            activePlayerRef = null;
        }
    }

    public static void applyPlayerKeepScreenAwake(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            Window w = activity.getWindow();
            if (w != null && NetflixSettings.isActive(NetflixPatchFeature.KEEP_SCREEN_AWAKE)) {
                w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void startSleepTimer(int minutes) {
        if (minutes <= 0) {
            cancelSleepTimer();
            return;
        }
        long endMs = System.currentTimeMillis() + (minutes * 60_000L);
        NetflixSettings.setSleepTimerMinutes(minutes);
        NetflixSettings.setSleepTimerEndMs(endMs);
        rescheduleSleepTimerIfNeeded();
        NetflixLogger.info("Sleep timer started for " + minutes + " min");
    }

    public static void cancelSleepTimer() {
        NetflixSettings.setSleepTimerMinutes(0);
        NetflixSettings.setSleepTimerEndMs(0L);
        Handler h = sleepHandler;
        Runnable r = sleepRunnable;
        if (h != null && r != null) {
            h.removeCallbacks(r);
        }
        sleepRunnable = null;
        NetflixLogger.info("Sleep timer cancelled");
    }

    public static int getSleepTimerRemainingMinutes() {
        long end = NetflixSettings.getSleepTimerEndMs();
        if (end <= 0L) {
            return 0;
        }
        long rem = end - System.currentTimeMillis();
        if (rem <= 0L) {
            return 0;
        }
        return (int) Math.max(1L, (rem + 59_999L) / 60_000L);
    }

    private static void rescheduleSleepTimerIfNeeded() {
        long end = NetflixSettings.getSleepTimerEndMs();
        if (end <= 0L) {
            return;
        }
        long delay = end - System.currentTimeMillis();
        if (delay <= 0L) {
            executeSleepStop();
            return;
        }
        if (sleepHandler == null) {
            sleepHandler = new Handler(Looper.getMainLooper());
        }
        if (sleepRunnable != null) {
            sleepHandler.removeCallbacks(sleepRunnable);
        }
        sleepRunnable = new Runnable() {
            @Override
            public void run() {
                executeSleepStop();
            }
        };
        sleepHandler.postDelayed(sleepRunnable, delay);
    }

    private static void executeSleepStop() {
        NetflixSettings.setSleepTimerMinutes(0);
        NetflixSettings.setSleepTimerEndMs(0L);
        try {
            Context ctx = NetflixSettings.getAppContext();
            if (ctx != null) {
                android.media.AudioManager am = (android.media.AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                if (am != null) {
                    am.requestAudioFocus(null, android.media.AudioManager.STREAM_MUSIC, android.media.AudioManager.AUDIOFOCUS_GAIN);
                }
            }
            WeakReference<Activity> ref = activePlayerRef;
            Activity act = ref == null ? null : ref.get();
            if (act != null && !act.isFinishing() && !act.isDestroyed()) {
                act.finish();
            }
            if (ctx != null) {
                Toast.makeText(
                        ctx,
                        NetflixI18n.t("Hẹn giờ ngủ Zaxor: Đã dừng phát.", "Zaxor Sleep Timer: Playback stopped."),
                        Toast.LENGTH_LONG
                ).show();
            }
            NetflixLogger.info("Sleep timer triggered; playback stopped");
        } catch (Throwable t) {
            NetflixLogger.error("Sleep timer execution failed", t);
        }
    }

    // ---------------------------------------------------------------- Ads & Declutter Hooks

    @SuppressWarnings("rawtypes")
    public static List filterAdBreaks(List original) {
        if (NetflixSettings.isActive(NetflixPatchFeature.SKIP_ADS)) {
            return Collections.emptyList();
        }
        return original;
    }

    public static boolean shouldHidePauseAds() {
        return NetflixSettings.isActive(NetflixPatchFeature.HIDE_PAUSE_ADS);
    }

    public static boolean isNavTabVisible(String tabKey, boolean original) {
        if (!original) {
            return false;
        }
        if (!NetflixSettings.isActive(NetflixPatchFeature.REMOVE_NAV_TABS) || tabKey == null) {
            return true;
        }
        if ("clips".equals(tabKey) && NetflixSettings.isHideTabClips()) {
            return false;
        }
        if ("upnext".equals(tabKey) && NetflixSettings.isHideTabUpNext()) {
            return false;
        }
        if ("search".equals(tabKey) && NetflixSettings.isHideTabSearch()) {
            return false;
        }
        if ("mynetflix".equals(tabKey) && NetflixSettings.isHideTabMyNetflix()) {
            return false;
        }
        return true;
    }

    @SuppressWarnings("rawtypes")
    public static List filterHomeRows(List rows) {
        if (rows == null || rows.isEmpty() || !NetflixSettings.isActive(NetflixPatchFeature.HIDE_GAMES_ROWS)) {
            return rows;
        }
        try {
            ArrayList<Object> filtered = new ArrayList<>(rows.size());
            for (Object item : rows) {
                if (item == null || isGamesRowItem(item)) {
                    continue;
                }
                filtered.add(item);
            }
            return filtered;
        } catch (Throwable t) {
            NetflixLogger.error("filterHomeRows failed", t);
            return rows;
        }
    }

    private static boolean isGamesRowItem(Object item) {
        try {
            String s = item.toString();
            if (s != null) {
                String lower = s.toLowerCase(Locale.US);
                if (lower.contains("gamesbillboard")
                        || lower.contains("populargames")
                        || lower.contains("toptengames")
                        || lower.contains("gamesgenre")
                        || lower.contains("gamestrailer")
                        || lower.contains("configbased_gamesplaylist")
                        || lower.contains("graphqldefaultgamesui")
                        || lower.contains("gamecontentupdate")
                        || lower.contains("readytoplay")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    // ---------------------------------------------------------------- AMOLED Appearance Hooks

    public static void setViewBackgroundColor(View view, int color) {
        if (view == null) {
            return;
        }
        if (NetflixSettings.isActive(NetflixPatchFeature.AMOLED_DARK_THEME)) {
            color = remapAmoledColor(color);
        }
        view.setBackgroundColor(color);
    }

    public static void applyActivityAmoled(Activity activity) {
        if (activity == null || !NetflixSettings.isActive(NetflixPatchFeature.AMOLED_DARK_THEME)) {
            return;
        }
        try {
            Window w = activity.getWindow();
            if (w != null) {
                w.getDecorView().setBackgroundColor(Color.BLACK);
                w.setNavigationBarColor(Color.BLACK);
                w.setStatusBarColor(Color.BLACK);
            }
        } catch (Throwable ignored) {
        }
    }

    public static int remapAmoledColor(int color) {
        int rgb = color & 0x00FFFFFF;
        int alpha = color & 0xFF000000;
        if (alpha == 0) {
            return color;
        }
        if (rgb == 0x121212 || rgb == 0x141414 || rgb == 0x161616 || rgb == 0x0F0F0F || rgb == 0x181818 || rgb == 0x1A1A1A) {
            return alpha; // #xx000000
        }
        if (rgb == 0x222222 || rgb == 0x242424 || rgb == 0x262626 || rgb == 0x282828 || rgb == 0x2B2B2B) {
            return NetflixSettings.isAmoledElevated() ? (alpha | 0x0E0E0E) : alpha;
        }
        return color;
    }

    // ---------------------------------------------------------------- Privacy & Forced Update Hooks

    public static boolean shouldBlockTelemetry() {
        return NetflixSettings.isActive(NetflixPatchFeature.BLOCK_TELEMETRY);
    }

    public static boolean shouldBypassForcedUpdate() {
        return NetflixSettings.isActive(NetflixPatchFeature.BYPASS_FORCED_UPDATE);
    }

    public static String filterAndroidId(String original) {
        if (NetflixSettings.isActive(NetflixPatchFeature.HIDE_DEVICE_IDS) && NetflixSettings.isSpoofAndroidId()) {
            return "0000000000000000";
        }
        return original;
    }

    public static boolean shouldSpoofWifi() {
        return NetflixSettings.isActive(NetflixPatchFeature.HIDE_DEVICE_IDS) && NetflixSettings.isSpoofWifi();
    }

    public static boolean shouldHideVpn() {
        return NetflixSettings.isActive(NetflixPatchFeature.HIDE_DEVICE_IDS) && NetflixSettings.isHideVpn();
    }

    // ---------------------------------------------------------------- Settings & Shortcuts Integration

    public static void onSettingsFragmentResume(final Activity activity) {
        if (activity == null) {
            return;
        }
        // Check if launched via deep link or show quick floating/toast entry if desired; primary entry is via
        // injected preference / deep link / launcher shortcut.
        NetflixSettings.init(activity);
    }

    public static void openSettings(Context context) {
        if (context == null) {
            return;
        }
        try {
            if (context instanceof Activity) {
                NetflixSettingsDialog.show((Activity) context);
            } else {
                Intent i = new Intent(context, NetflixSettingsActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(i);
            }
        } catch (Throwable t) {
            NetflixLogger.error("openSettings failed", t);
        }
    }

    public static void openHiddenCategories(Context context) {
        if (context == null) {
            return;
        }
        try {
            Intent i = new Intent(context, HiddenCategoriesActivity.class);
            if (!(context instanceof Activity)) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(i);
        } catch (Throwable t) {
            NetflixLogger.error("openHiddenCategories failed", t);
        }
    }

    public static void openSurpriseMe(Context context) {
        if (context == null) {
            return;
        }
        try {
            Intent i = new Intent(context, SurpriseMeActivity.class);
            if (!(context instanceof Activity)) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(i);
        } catch (Throwable t) {
            NetflixLogger.error("openSurpriseMe failed", t);
        }
    }

    private static void registerDynamicShortcuts(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) {
            return;
        }
        try {
            ShortcutManager sm = context.getSystemService(ShortcutManager.class);
            if (sm == null) {
                return;
            }
            List<ShortcutInfo> list = new ArrayList<>();

            Intent settingsIntent = new Intent(Intent.ACTION_VIEW, Uri.parse("zaxor-netflix://settings"), context, NetflixSettingsActivity.class);
            list.add(new ShortcutInfo.Builder(context, "zaxor_netflix_settings")
                    .setShortLabel("Zaxor Netflix")
                    .setLongLabel("Zaxor Netflix Settings")
                    .setIcon(Icon.createWithResource(context, android.R.drawable.ic_menu_preferences))
                    .setIntent(settingsIntent)
                    .build());

            if (NetflixSettings.isApplied(NetflixPatchFeature.HIDDEN_CATEGORIES)) {
                Intent catIntent = new Intent(Intent.ACTION_MAIN, null, context, HiddenCategoriesActivity.class);
                list.add(new ShortcutInfo.Builder(context, "zaxor_netflix_categories")
                        .setShortLabel("Categories")
                        .setLongLabel("Browse hidden categories")
                        .setIcon(Icon.createWithResource(context, android.R.drawable.ic_menu_search))
                        .setIntent(catIntent)
                        .build());

                Intent surpriseIntent = new Intent(Intent.ACTION_MAIN, null, context, SurpriseMeActivity.class);
                list.add(new ShortcutInfo.Builder(context, "zaxor_netflix_surprise")
                        .setShortLabel("Surprise me")
                        .setLongLabel("Surprise me (random genre)")
                        .setIcon(Icon.createWithResource(context, android.R.drawable.ic_menu_slideshow))
                        .setIntent(surpriseIntent)
                        .build());
            }
            sm.setDynamicShortcuts(list);
        } catch (Throwable t) {
            NetflixLogger.warn("registerDynamicShortcuts skipped: " + t.getMessage());
        }
    }

    private static Method findZeroArgMethod(Class<?> type) {
        for (Method m : type.getMethods()) {
            if (m.getParameterTypes().length == 0 && !m.getDeclaringClass().equals(Object.class)) {
                return m;
            }
        }
        for (Method m : type.getDeclaredMethods()) {
            if (m.getParameterTypes().length == 0) {
                return m;
            }
        }
        return null;
    }
}
