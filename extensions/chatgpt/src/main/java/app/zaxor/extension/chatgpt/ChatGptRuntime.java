// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptRuntime.java
// Java / Android API 26+ / Unified bytecode hook runtime for Zaxor ChatGPT
// Portions derived from lokesh-sparrow/loki-patches & Hashxxl/io.github.hashxxl.chatgptspeaker (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Icon;
import android.media.AudioAttributes;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.SystemClock;
import android.view.Display;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URI;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Central static entrypoints invoked from patched ChatGPT bytecode. Every method is strictly
 * fail-safe so a host layout shift never crashes the ChatGPT app.
 */
@SuppressWarnings("unused")
public final class ChatGptRuntime {

    public static final String SETTINGS_SCHEME = "zaxor-chatgpt";
    public static final String SETTINGS_URL = "zaxor-chatgpt://settings";
    private static final String SECTION_KEY = "zaxor_chatgpt_section";
    private static final String ROW_KEY = "zaxor_chatgpt_patches";
    private static final String SHORTCUT_ID = "zaxor_chatgpt_settings";
    private static final String ICON_ASSET =
            "composeResources/com.openai.kmp.platform.design.resources/drawable/zaxor_settings_24.xml";

    private static WeakReference<Activity> activityRef = new WeakReference<>(null);
    private static volatile boolean shortcutRegistered;
    private static volatile long lastBackPressMs;

    private ChatGptRuntime() {
    }

    // ---------------------------------------------------------------- Lifecycle & Window Preferences

    public static void onApplicationCreate(Context context) {
        ChatGptSettings.init(context);
        ChatGptAppLock.install(context);
        ChatGptLogger.info("Runtime", "MainApplication.onCreate (applied=" + ChatGptSettings.getAppliedCount() + ")");
    }

    public static void onActivityResume(Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        activityRef = new WeakReference<>(activity);
        ChatGptSettings.init(activity);
        applyWindowPreferences(activity);
        registerLauncherShortcut(activity);
        handleIntent(activity, activity.getIntent());
    }

    public static void onActivityNewIntent(Activity activity, Intent intent) {
        if (activity == null || intent == null) {
            return;
        }
        activityRef = new WeakReference<>(activity);
        handleIntent(activity, intent);
    }

    public static Activity currentActivity() {
        Activity act = activityRef.get();
        if (act != null && !act.isFinishing() && !act.isDestroyed()) {
            return act;
        }
        try {
            Class<?> thread = Class.forName("android.app.ActivityThread");
            Object current = thread.getMethod("currentActivityThread").invoke(null);
            Field activitiesField = thread.getDeclaredField("mActivities");
            activitiesField.setAccessible(true);
            Map<?, ?> records = (Map<?, ?>) activitiesField.get(current);
            if (records != null) {
                for (Object record : records.values()) {
                    Field paused = record.getClass().getDeclaredField("paused");
                    paused.setAccessible(true);
                    if (paused.getBoolean(record)) {
                        continue;
                    }
                    Field activityField = record.getClass().getDeclaredField("activity");
                    activityField.setAccessible(true);
                    Activity resumed = (Activity) activityField.get(record);
                    if (resumed != null && !resumed.isFinishing()) {
                        return resumed;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static void applyWindowPreferences(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        activity.runOnUiThread(() -> {
            try {
                Window window = activity.getWindow();
                if (window == null) {
                    return;
                }
                // Keep Screen Awake
                if (ChatGptSettings.isApplied(ChatGptPatchFeature.KEEP_SCREEN_AWAKE)) {
                    if (ChatGptSettings.isActive(ChatGptPatchFeature.KEEP_SCREEN_AWAKE)) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                    }
                }
                // Screen Capture Control (Block or Explicitly Allow)
                applySecureWindowFlag(window);
                // AMOLED / Dark Theme Studio Window & System Bars in dark mode
                if (ChatGptSettings.isApplied(ChatGptPatchFeature.AMOLED_DARK_THEME)
                        && ChatGptSettings.isActive(ChatGptPatchFeature.AMOLED_DARK_THEME)
                        && isNightMode(activity)) {
                    int baseBg = resolveThemeBaseColor();
                    window.setBackgroundDrawable(new ColorDrawable(baseBg));
                    window.setStatusBarColor(baseBg);
                    window.setNavigationBarColor(baseBg);
                }
                // Screen Orientation Control
                applyOrientationPreference(activity);
                // Force High Refresh Rate (120Hz+)
                applyHighRefreshRatePreference(activity, window);
                // Immersive Fullscreen Reading Mode
                applyImmersivePreference(window);
            } catch (Throwable t) {
                ChatGptLogger.error("Window", "Failed applying window flags", t);
            }
        });
    }

    /** Applies FLAG_SECURE consistently to Activity windows and Zaxor overlay dialogs. */
    public static void applySecureWindowFlag(Window window) {
        if (window == null || !ChatGptSettings.isApplied(ChatGptPatchFeature.SCREEN_CAPTURE_CONTROL)) {
            return;
        }
        try {
            if (ChatGptSettings.isActive(ChatGptPatchFeature.SCREEN_CAPTURE_CONTROL)
                    && !ChatGptSettings.CAPTURE_MODE_ALLOW.equals(ChatGptSettings.getScreenCaptureMode())) {
                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
        } catch (Throwable ignored) {
        }
    }

    @SuppressWarnings("deprecation")
    private static void applyHighRefreshRatePreference(Activity activity, Window window) {
        if (!ChatGptSettings.isApplied(ChatGptPatchFeature.HIGH_REFRESH_RATE)) {
            return;
        }
        try {
            WindowManager.LayoutParams lp = window.getAttributes();
            if (!ChatGptSettings.isActive(ChatGptPatchFeature.HIGH_REFRESH_RATE)) {
                if (lp.preferredDisplayModeId != 0 || lp.preferredRefreshRate != 0f) {
                    lp.preferredDisplayModeId = 0;
                    lp.preferredRefreshRate = 0f;
                    window.setAttributes(lp);
                }
                return;
            }
            Display display = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                    ? activity.getDisplay()
                    : activity.getWindowManager().getDefaultDisplay();
            if (display == null) {
                return;
            }
            Display.Mode current = display.getMode();
            Display.Mode best = current;
            for (Display.Mode m : display.getSupportedModes()) {
                if (m.getPhysicalWidth() == current.getPhysicalWidth()
                        && m.getPhysicalHeight() == current.getPhysicalHeight()
                        && m.getRefreshRate() > best.getRefreshRate()) {
                    best = m;
                }
            }
            if (lp.preferredDisplayModeId != best.getModeId() || lp.preferredRefreshRate != best.getRefreshRate()) {
                lp.preferredDisplayModeId = best.getModeId();
                lp.preferredRefreshRate = best.getRefreshRate();
                window.setAttributes(lp);
                ChatGptLogger.info("RefreshRate", "Preferred display mode=" + best.getModeId()
                        + " (" + Math.round(best.getRefreshRate()) + "Hz)");
            }
        } catch (Throwable t) {
            ChatGptLogger.warn("RefreshRate", "applyHighRefreshRatePreference failed: " + t.getMessage());
        }
    }

    @SuppressWarnings("deprecation")
    private static void applyImmersivePreference(Window window) {
        if (!ChatGptSettings.isApplied(ChatGptPatchFeature.IMMERSIVE_FULLSCREEN)) {
            return;
        }
        try {
            boolean enabled = ChatGptSettings.isActive(ChatGptPatchFeature.IMMERSIVE_FULLSCREEN);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowInsetsController controller = window.getInsetsController();
                if (controller != null) {
                    if (enabled) {
                        controller.setSystemBarsBehavior(
                                WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                        controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                    } else {
                        controller.show(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                    }
                }
            } else {
                View decor = window.getDecorView();
                int flags = decor.getSystemUiVisibility();
                int immersiveBits = View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
                decor.setSystemUiVisibility(enabled ? (flags | immersiveBits) : (flags & ~immersiveBits));
            }
        } catch (Throwable t) {
            ChatGptLogger.warn("Immersive", "applyImmersivePreference failed: " + t.getMessage());
        }
    }

    static int resolveRequestedOrientation() {
        String mode = ChatGptSettings.getOrientationMode();
        if (ChatGptSettings.ORIENTATION_PORTRAIT.equals(mode)) {
            return ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT;
        }
        if (ChatGptSettings.ORIENTATION_LANDSCAPE.equals(mode)) {
            return ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
        }
        if (ChatGptSettings.ORIENTATION_AUTO.equals(mode)) {
            return ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR;
        }
        return ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    }

    public static void applyOrientationPreference(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (!ChatGptSettings.isApplied(ChatGptPatchFeature.ORIENTATION_CONTROL)) {
            return;
        }
        try {
            if (!ChatGptSettings.isActive(ChatGptPatchFeature.ORIENTATION_CONTROL)) {
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
                return;
            }
            activity.setRequestedOrientation(resolveRequestedOrientation());
        } catch (Throwable t) {
            ChatGptLogger.warn("Orientation", "setRequestedOrientation failed: " + t.getMessage());
        }
    }

    public static void interceptRequestedOrientation(Activity activity, int requestedOrientation) {
        if (activity == null) {
            return;
        }
        try {
            int resolved = ChatGptSettings.isActive(ChatGptPatchFeature.ORIENTATION_CONTROL)
                    ? resolveRequestedOrientation()
                    : requestedOrientation;
            activity.setRequestedOrientation(resolved);
        } catch (Throwable t) {
            ChatGptLogger.warn("Orientation", "interceptRequestedOrientation failed: " + t.getMessage());
        }
    }

    public static Context wrapContextWithFontScale(Context base) {
        if (base == null) {
            return null;
        }
        try {
            ChatGptSettings.init(base);
            if (!ChatGptSettings.isActive(ChatGptPatchFeature.FONT_SCALE)) {
                return base;
            }
            int percent = ChatGptSettings.getFontScalePercent();
            if (percent == 100) {
                return base;
            }
            Configuration config = new Configuration(base.getResources().getConfiguration());
            config.fontScale = percent / 100.0f;
            ChatGptLogger.info("FontScale", "Applied in-app fontScale=" + config.fontScale);
            return base.createConfigurationContext(config);
        } catch (Throwable t) {
            ChatGptLogger.warn("FontScale", "wrapContextWithFontScale failed: " + t.getMessage());
            return base;
        }
    }

    /**
     * Hooked into MainActivity.finish() / onBackPressed(): when enabled, requires pressing Back
     * twice within 2 seconds before allowing exit from the main ChatGPT task.
     */
    public static boolean shouldBlockBackExit(Activity activity) {
        if (activity == null || !ChatGptSettings.isActive(ChatGptPatchFeature.CONFIRM_EXIT)) {
            return false;
        }
        try {
            if (!activity.isTaskRoot()) {
                return false;
            }
            long now = SystemClock.uptimeMillis();
            if (lastBackPressMs > 0L && (now - lastBackPressMs) <= 2000L) {
                lastBackPressMs = 0L;
                return false;
            }
            lastBackPressMs = now;
            Toast.makeText(
                    activity,
                    ChatGptI18n.t("Press Back again to exit ChatGPT", "Nhấn Back lần nữa để thoát ChatGPT"),
                    Toast.LENGTH_SHORT
            ).show();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean isNightMode(Context context) {
        try {
            int uiMode = context.getResources().getConfiguration().uiMode
                    & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
            return uiMode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static void handleIntent(Activity activity, Intent intent) {
        if (intent == null) {
            return;
        }
        Uri data = intent.getData();
        if (data != null && SETTINGS_SCHEME.equals(data.getScheme())) {
            if (ChatGptAppLock.isLocked(activity)) {
                return;
            }
            intent.setData(null);
            activity.runOnUiThread(() -> openSettings(activity));
        }
    }

    private static void registerLauncherShortcut(Activity activity) {
        if (shortcutRegistered) {
            return;
        }
        shortcutRegistered = true;
        try {
            ShortcutManager sm = activity.getSystemService(ShortcutManager.class);
            if (sm == null) {
                return;
            }
            Intent launch = new Intent(Intent.ACTION_VIEW, Uri.parse(SETTINGS_URL));
            launch.setClassName(activity.getPackageName(), "com.openai.chatgpt.MainActivity");
            ShortcutInfo info = new ShortcutInfo.Builder(activity, SHORTCUT_ID)
                    .setShortLabel("ChatGPT X0R")
                    .setLongLabel(ChatGptI18n.t("ChatGPT X0R Settings", "Cài đặt ChatGPT X0R"))
                    .setIcon(Icon.createWithResource(activity, android.R.drawable.ic_menu_preferences))
                    .setIntent(launch)
                    .build();
            sm.addDynamicShortcuts(Collections.singletonList(info));
        } catch (Throwable t) {
            ChatGptLogger.warn("Shortcut", "Dynamic shortcut unavailable: " + t.getMessage());
        }
    }

    public static void openSettings(Context context) {
        Activity activity = context instanceof Activity ? (Activity) context : currentActivity();
        if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
            activity.runOnUiThread(() -> {
                try {
                    new ChatGptSettingsDialog(activity).show();
                } catch (Throwable t) {
                    ChatGptLogger.error("Settings", "Dialog open failed, launching activity", t);
                    launchSettingsActivity(activity);
                }
            });
            return;
        }
        launchSettingsActivity(context != null ? context : ChatGptSettings.getAppContext());
    }

    private static void launchSettingsActivity(Context context) {
        if (context == null) {
            return;
        }
        try {
            Intent intent = new Intent(context, ChatGptSettingsActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable t) {
            ChatGptLogger.error("Settings", "Failed to launch ChatGptSettingsActivity", t);
        }
    }

    // ---------------------------------------------------------------- ChatGPT Settings Card Injection

    @SuppressWarnings("unchecked")
    public static void settingsSection(List<Object> sections) {
        if (sections == null) {
            return;
        }
        try {
            ClassLoader loader = sections.getClass().getClassLoader();
            if (loader == null) {
                loader = ChatGptRuntime.class.getClassLoader();
            }
            Class<?> sectionClass = ChatGptNames.loadClass("section", false, loader);
            int insertAt = 0;
            for (int i = 0; i < sections.size(); i++) {
                Object card = sections.get(i);
                if (card == null || card.getClass() != sectionClass) {
                    continue;
                }
                String key = readFirstStringField(card);
                if (SECTION_KEY.equals(key)) {
                    return;
                }
                if ("account_section".equals(key)) {
                    insertAt = i + 1;
                }
            }
            Object row = buildSettingsRow(loader);
            if (row == null) {
                return;
            }
            Class<?> listType = ChatGptNames.loadClass("list", false, loader);
            Object list = ChatGptNames.loadClass("emptyList", true, loader)
                    .getMethod(ChatGptNames.get("emptyListMethod")).invoke(null);
            ((List<Object>) list).add(row);
            Object card = sectionClass.getConstructor(String.class, Integer.class, Integer.class, listType)
                    .newInstance(SECTION_KEY, null, null, list);
            sections.add(insertAt, card);
            ChatGptLogger.info("SettingsRow", "Inserted Zaxor ChatGPT card at index " + insertAt);
        } catch (Throwable t) {
            ChatGptLogger.error("SettingsRow", "Failed inserting settings card", t);
        }
    }

    private static Object buildSettingsRow(ClassLoader loader) throws Exception {
        Class<?> rowClass = ChatGptNames.loadClass("row", false, loader);
        Class<?> iconType = ChatGptNames.loadClass("icon", false, loader);
        Class<?> actionType = ChatGptNames.loadClass("action", false, loader);
        Object icon = createDesignIcon(loader, "drawable:zaxor_settings_24", ICON_ASSET);
        Object action = ChatGptNames.loadClass("urlAction", true, loader)
                .getConstructor(String.class).newInstance(SETTINGS_URL);
        Context context = ChatGptSettings.getAppContext();
        int title = context == null ? 0
                : context.getResources().getIdentifier("zaxor_chatgpt_settings_row", "string", context.getPackageName());
        if (title == 0) {
            return null;
        }
        return rowClass.getConstructor(
                String.class, iconType, int.class, actionType, int.class, Integer.class, Integer.class, int.class
        ).newInstance(ROW_KEY, icon, title, action, 0, null, null, 192);
    }

    /** Wraps a Compose design-resources vector XML into ChatGPT's internal icon holder type. */
    static Object createDesignIcon(ClassLoader loader, String drawableName, String drawableFile) throws Exception {
        Class<?> iconHolder = ChatGptNames.loadClass("iconHolder", true, loader);
        try {
            Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
            Field theUnsafe = unsafeClass.getDeclaredField("theUnsafe");
            theUnsafe.setAccessible(true);
            Object unsafe = theUnsafe.get(null);
            Method allocate = unsafeClass.getMethod("allocateInstance", Class.class);

            Object file = ChatGptNames.loadClass("resource", true, loader)
                    .getConstructor(Set.class, String.class, long.class, long.class)
                    .newInstance(Collections.emptySet(), drawableFile, -1L, -1L);
            Class<?> drawableClass = ChatGptNames.loadClass("drawable", true, loader);
            Object drawable = allocate.invoke(unsafe, drawableClass);
            Field nameField = drawableClass.getSuperclass().getDeclaredField("a");
            nameField.setAccessible(true);
            nameField.set(drawable, drawableName);
            Field filesField = drawableClass.getSuperclass().getDeclaredField("b");
            filesField.setAccessible(true);
            filesField.set(drawable, Collections.singleton(file));

            Class<?> sizedClass = ChatGptNames.loadClass("sized", true, loader);
            Object sized = sizedClass.getConstructor(drawable.getClass(), float.class, drawable.getClass(), int.class)
                    .newInstance(drawable, 24.0f, null, 12);
            List<Object> sizes = Collections.singletonList(sized);

            Object icon = allocate.invoke(unsafe, iconHolder);
            Class<?> base = iconHolder.getSuperclass();
            for (String field : new String[]{"a", "b"}) {
                Field f = base.getDeclaredField(field);
                f.setAccessible(true);
                f.set(icon, sizes);
            }
            Field filled = base.getDeclaredField("c");
            filled.setAccessible(true);
            filled.setBoolean(icon, false);
            return icon;
        } catch (Throwable t) {
            ChatGptLogger.warn("Icon", "Fallback icon for " + drawableName + ": " + t.getMessage());
            for (Field fallback : iconHolder.getDeclaredFields()) {
                if (fallback.getType() == iconHolder && Modifier.isStatic(fallback.getModifiers())) {
                    fallback.setAccessible(true);
                    return fallback.get(null);
                }
            }
            throw t;
        }
    }

    public static boolean settingsAction(Object action) {
        if (action == null) {
            return false;
        }
        String url = extractActionUrl(action);
        if (url == null || !url.startsWith(SETTINGS_SCHEME + "://")) {
            return false;
        }
        openSettings(currentActivity());
        return true;
    }

    private static String readFirstStringField(Object obj) {
        for (Class<?> type = obj.getClass(); type != null; type = type.getSuperclass()) {
            for (Field f : type.getDeclaredFields()) {
                if (f.getType() != String.class) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    Object v = f.get(obj);
                    if (v instanceof String) {
                        return (String) v;
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return null;
    }

    private static String extractActionUrl(Object action) {
        try {
            Class<?> type = action.getClass();
            for (Field f : type.getDeclaredFields()) {
                if (f.getType() == String.class) {
                    f.setAccessible(true);
                    Object v = f.get(action);
                    if (v instanceof String) {
                        return (String) v;
                    }
                }
            }
            for (Method m : type.getDeclaredMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == String.class) {
                    m.setAccessible(true);
                    Object v = m.invoke(action);
                    if (v instanceof String) {
                        return (String) v;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    // ---------------------------------------------------------------- Live Feature Gates

    public static boolean shouldHide(String featureId) {
        return ChatGptSettings.isActive(featureId);
    }

    public static boolean shouldBlockTelemetry() {
        return ChatGptSettings.isActive(ChatGptPatchFeature.REMOVE_TELEMETRY);
    }

    public static boolean shouldBlockHaptics() {
        return ChatGptSettings.isActive(ChatGptPatchFeature.DISABLE_HAPTICS);
    }

    public static boolean shouldBlockUpdates() {
        return ChatGptSettings.isActive(ChatGptPatchFeature.BLOCK_UPDATES_REVIEWS);
    }

    /** Zero-temp-register Play Core service proxy filter used by BlockUpdatesReviewsPatch. */
    public static Object filterPlayCoreService(Object service) {
        return shouldBlockUpdates() ? null : service;
    }

    // ---------------------------------------------------------------- Temporary Chats

    public static boolean temporaryChat(boolean asked) {
        return asked || ChatGptSettings.isActive(ChatGptPatchFeature.TEMPORARY_BY_DEFAULT);
    }

    public static int temporaryMask(int mask) {
        return ChatGptSettings.isActive(ChatGptPatchFeature.TEMPORARY_BY_DEFAULT) ? (mask & ~1024) : mask;
    }

    // ---------------------------------------------------------------- Telemetry URL Filter

    private static final String[][] TELEMETRY_REWRITES = {
            {"ingest.sentry.io", "zaxor.invalid"},
            {"browser-intake-datadoghq.com", "zaxor.invalid"},
            {"datadoghq.com", "zaxor.invalid"},
            {"datadoghq.eu", "zaxor.invalid"},
            {"api.segment.io", "zaxor.invalid"},
            {"cdn-settings.segment.com", "zaxor.invalid"},
            {"bzr.openai.com", "zaxor.invalid"},
            {"android.chat.openai.com/ces/", "zaxor.invalid/ces/"},
            {"events.statsigapi.net", "zaxor.invalid"},
            {"statsigapi.net/v1/rgstr", "zaxor.invalid/v1/rgstr"},
            {"api.bitdrift.io", "zaxor.invalid"},
    };

    public static String filterTelemetryUrl(String address) {
        if (address == null || address.startsWith("https://docs.sentry.io") || !shouldBlockTelemetry()) {
            return address;
        }
        String out = address;
        for (String[] pair : TELEMETRY_REWRITES) {
            if (out.contains(pair[0])) {
                out = out.replace(pair[0], pair[1]);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- URL Tracking Cleaner & External Browser

    private static final Set<String> TRACKING_PARAMS = new HashSet<>(Arrays.asList(
            "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
            "fbclid", "gclid", "dclid", "msclkid", "twclid", "yclid", "igshid",
            "mc_cid", "mc_eid", "srsltid", "_hsenc", "_hsmi", "ref_src", "ref_url"
    ));

    private static final Pattern INLINE_URL = Pattern.compile("https?://[^\\s)\\]\"'<>]+");

    public static String cleanTrackingUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isEmpty() || !ChatGptSettings.isActive(ChatGptPatchFeature.CLEAN_TRACKING_URLS)) {
            return rawUrl;
        }
        return stripTrackingParams(rawUrl);
    }

    static String stripTrackingParams(String rawUrl) {
        if (rawUrl == null) {
            return null;
        }
        int q = rawUrl.indexOf('?');
        if (q < 0) {
            return rawUrl;
        }
        int hash = rawUrl.indexOf('#', q);
        String base = rawUrl.substring(0, q);
        String query = hash >= 0 ? rawUrl.substring(q + 1, hash) : rawUrl.substring(q + 1);
        String fragment = hash >= 0 ? rawUrl.substring(hash) : "";

        StringBuilder kept = new StringBuilder();
        boolean removedAny = false;
        for (String param : query.split("&")) {
            if (param.isEmpty()) {
                continue;
            }
            int eq = param.indexOf('=');
            String key = (eq >= 0 ? param.substring(0, eq) : param).toLowerCase(Locale.ROOT);
            if (TRACKING_PARAMS.contains(key) || key.startsWith("utm_")) {
                removedAny = true;
                continue;
            }
            if (kept.length() > 0) {
                kept.append('&');
            }
            kept.append(param);
        }
        if (!removedAny) {
            return rawUrl;
        }
        if (kept.length() == 0) {
            return base + fragment;
        }
        return base + "?" + kept + fragment;
    }

    static String stripTrackingParamsInText(String text) {
        if (text == null || text.indexOf("://") < 0) {
            return text;
        }
        Matcher m = INLINE_URL.matcher(text);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String cleaned = stripTrackingParams(m.group(0));
            m.appendReplacement(sb, Matcher.quoteReplacement(cleaned));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static void openInExternalBrowser(Object customTabsLauncher) {
        try {
            boolean extBrowser = ChatGptSettings.isActive(ChatGptPatchFeature.EXTERNAL_BROWSER);
            boolean cleanUrls = ChatGptSettings.isActive(ChatGptPatchFeature.CLEAN_TRACKING_URLS);
            if (customTabsLauncher == null || (!extBrowser && !cleanUrls)) {
                return;
            }
            for (Field field : customTabsLauncher.getClass().getDeclaredFields()) {
                if (field.getType() != Intent.class) {
                    continue;
                }
                field.setAccessible(true);
                Intent intent = (Intent) field.get(customTabsLauncher);
                if (intent == null) {
                    continue;
                }
                if (cleanUrls && intent.getDataString() != null) {
                    String cleaned = stripTrackingParams(intent.getDataString());
                    if (!cleaned.equals(intent.getDataString())) {
                        intent.setData(Uri.parse(cleaned));
                    }
                }
                if (extBrowser) {
                    intent.removeExtra("android.support.customtabs.extra.SESSION");
                    intent.removeExtra("android.support.customtabs.extra.EXTRA_ENABLE_INSTANT_APPS");
                    intent.removeExtra("androidx.browser.customtabs.extra.SHARE_STATE");
                    intent.setPackage(null);
                    intent.addCategory(Intent.CATEGORY_BROWSABLE);
                }
            }
        } catch (Throwable t) {
            ChatGptLogger.error("Browser", "CustomTab rewrite failed", t);
        }
    }

    public static Uri cleanUri(Uri uri) {
        if (uri == null || !ChatGptSettings.isActive(ChatGptPatchFeature.CLEAN_TRACKING_URLS)) {
            return uri;
        }
        String raw = uri.toString();
        String cleaned = stripTrackingParams(raw);
        return raw.equals(cleaned) ? uri : Uri.parse(cleaned);
    }

    // ---------------------------------------------------------------- Clipboard Plain-Text / Citation Sanitizer

    private static final Pattern PRIVATE_CITATIONS = Pattern.compile("\uE200[^\uE201]*\uE201");

    public static void interceptClipboard(ClipboardManager clipboard, ClipData clip) {
        try {
            boolean plainOn = ChatGptSettings.isActive(ChatGptPatchFeature.PLAIN_TEXT_COPY);
            boolean cleanUrls = ChatGptSettings.isActive(ChatGptPatchFeature.CLEAN_TRACKING_URLS);
            if ((plainOn || cleanUrls) && clip != null && clip.getItemCount() == 1) {
                ClipData.Item item = clip.getItemAt(0);
                if (item.getUri() == null && item.getIntent() == null) {
                    String result = null;
                    if (plainOn) {
                        String mode = ChatGptSettings.getCopyMode();
                        if (ChatGptSettings.COPY_MODE_STRIP_CITATIONS.equals(mode)) {
                            CharSequence raw = item.getText();
                            if (raw != null) {
                                result = stripCitationsOnly(raw.toString());
                                if (cleanUrls) {
                                    result = stripTrackingParamsInText(result);
                                }
                            }
                        } else {
                            if (item.getHtmlText() != null) {
                                result = htmlToPlain(item.getHtmlText());
                            } else if (item.getText() != null) {
                                result = markdownToPlain(item.getText().toString());
                            }
                            if (result != null && (cleanUrls
                                    || ChatGptSettings.COPY_MODE_PLAIN_CLEAN_LINKS.equals(mode))) {
                                result = stripTrackingParamsInText(result);
                            }
                        }
                    } else if (cleanUrls && item.getText() != null) {
                        String raw = item.getText().toString();
                        String cleaned = stripTrackingParamsInText(raw);
                        if (!raw.equals(cleaned)) {
                            result = cleaned;
                        }
                    }
                    if (result != null) {
                        CharSequence label = clip.getDescription() == null ? null : clip.getDescription().getLabel();
                        clip = ClipData.newPlainText(label, result);
                    }
                }
            }
        } catch (Throwable t) {
            ChatGptLogger.error("Clipboard", "Copy intercept failed", t);
        }
        clipboard.setPrimaryClip(clip);
    }

    static String stripCitationsOnly(String text) {
        if (text == null) {
            return null;
        }
        return PRIVATE_CITATIONS.matcher(text).replaceAll("").replaceAll("[ \\t]{2,}", " ").trim();
    }

    private static final Pattern HTML_TAG = Pattern.compile("<(/?)([a-zA-Z0-9]+)([^>]*)>|([^<]+)");
    private static final Pattern ENTITY = Pattern.compile("&(#x?[0-9a-fA-F]+|[a-zA-Z]+);");

    static String htmlToPlain(String html) {
        StringBuilder out = new StringBuilder();
        ArrayDeque<int[]> lists = new ArrayDeque<>();
        int pre = 0;
        String href = null;
        StringBuilder linkText = null;
        boolean firstCell = true;
        boolean marker = false;
        Matcher m = HTML_TAG.matcher(html);
        while (m.find()) {
            if (m.group(4) != null) {
                String text = unescapeHtml(m.group(4));
                if (pre == 0) {
                    text = text.replaceAll("[ \\t\\r\\n]+", " ");
                }
                if (pre == 0 && (out.length() == 0
                        || out.charAt(out.length() - 1) == '\n'
                        || out.charAt(out.length() - 1) == ' ')) {
                    text = text.replaceAll("^ +", "");
                }
                if (text.isEmpty()) {
                    continue;
                }
                marker = false;
                if (linkText != null) {
                    linkText.append(text);
                } else {
                    out.append(text);
                }
                continue;
            }
            boolean close = !m.group(1).isEmpty();
            String tag = m.group(2).toLowerCase(Locale.ROOT);
            String attrs = m.group(3);
            switch (tag) {
                case "br":
                    out.append('\n');
                    break;
                case "p":
                case "div":
                case "blockquote":
                case "h1":
                case "h2":
                case "h3":
                case "h4":
                case "h5":
                case "h6":
                    if (marker) {
                        break;
                    }
                    ensureNewline(out);
                    if (close && lists.isEmpty()) {
                        out.append('\n');
                    }
                    break;
                case "pre":
                    ensureNewline(out);
                    pre += close ? -1 : 1;
                    if (close) {
                        out.append('\n');
                    }
                    break;
                case "ul":
                case "ol":
                    if (close) {
                        if (!lists.isEmpty()) {
                            lists.pop();
                        }
                        if (lists.isEmpty()) {
                            ensureNewline(out);
                            out.append('\n');
                        }
                    } else {
                        ensureNewline(out);
                        int start = 1;
                        Matcher s = Pattern.compile("start=\"?(\\d+)").matcher(attrs);
                        if (s.find()) {
                            start = Integer.parseInt(s.group(1));
                        }
                        lists.push(new int[]{"ol".equals(tag) ? 1 : 0, start});
                    }
                    break;
                case "li":
                    if (close) {
                        ensureNewline(out);
                        break;
                    }
                    ensureNewline(out);
                    for (int i = 1; i < lists.size(); i++) {
                        out.append("    ");
                    }
                    int[] list = lists.peek();
                    if (list != null && list[0] == 1) {
                        out.append(list[1]++).append(". ");
                    } else {
                        out.append("\u2022 ");
                    }
                    marker = true;
                    break;
                case "input":
                    if (attrs.contains("checkbox")) {
                        int at = out.lastIndexOf("\u2022 ");
                        String box = attrs.contains("checked") ? "\u2611 " : "\u2610 ";
                        if (at >= 0 && at == out.length() - 2) {
                            out.replace(at, at + 2, box);
                        } else {
                            out.append(box);
                        }
                        marker = true;
                    }
                    break;
                case "tr":
                    if (close) {
                        out.append('\n');
                    } else {
                        ensureNewline(out);
                        firstCell = true;
                    }
                    break;
                case "td":
                case "th":
                    if (!close) {
                        if (!firstCell) {
                            out.append('\t');
                        }
                        firstCell = false;
                    }
                    break;
                case "table":
                    ensureNewline(out);
                    if (close) {
                        out.append('\n');
                    }
                    break;
                case "hr":
                    ensureNewline(out);
                    break;
                case "a":
                    if (!close) {
                        Matcher h = Pattern.compile("href=\"([^\"]*)\"").matcher(attrs);
                        href = h.find() ? unescapeHtml(h.group(1)) : null;
                        linkText = new StringBuilder();
                    } else if (linkText != null) {
                        String name = linkText.toString().trim();
                        out.append(name);
                        if (href != null && !href.isEmpty() && !href.equals(name) && !href.startsWith("#")) {
                            out.append(" (").append(href).append(')');
                        }
                        linkText = null;
                        href = null;
                    }
                    break;
                default:
                    break;
            }
        }
        return PRIVATE_CITATIONS.matcher(out.toString())
                .replaceAll("")
                .replaceAll("[ \\t]+\n", "\n")
                .replaceAll("\n{3,}", "\n\n")
                .trim();
    }

    private static void ensureNewline(StringBuilder out) {
        if (out.length() > 0 && out.charAt(out.length() - 1) != '\n') {
            out.append('\n');
        }
    }

    private static String unescapeHtml(String s) {
        if (s.indexOf('&') < 0) {
            return s;
        }
        Matcher m = ENTITY.matcher(s);
        StringBuffer b = new StringBuffer();
        while (m.find()) {
            String e = m.group(1);
            String r;
            if (e.startsWith("#x") || e.startsWith("#X")) {
                r = new String(Character.toChars(Integer.parseInt(e.substring(2), 16)));
            } else if (e.startsWith("#")) {
                r = new String(Character.toChars(Integer.parseInt(e.substring(1))));
            } else {
                switch (e) {
                    case "amp": r = "&"; break;
                    case "lt": r = "<"; break;
                    case "gt": r = ">"; break;
                    case "quot": r = "\""; break;
                    case "apos": r = "'"; break;
                    case "nbsp": r = " "; break;
                    default: r = m.group(0); break;
                }
            }
            m.appendReplacement(b, Matcher.quoteReplacement(r));
        }
        m.appendTail(b);
        return b.toString();
    }

    private static final Pattern MD_DETECT = Pattern.compile(
            "(?m)^#{1,6} |\\*\\*|__|^```|\\]\\(|^\\s*[-*+] |`[^`\\n]+`");
    private static final Pattern MD_HEADING = Pattern.compile("^#{1,6}\\s+");
    private static final Pattern MD_BULLET = Pattern.compile("^(\\s*)[-*+]\\s+");
    private static final Pattern MD_LINK = Pattern.compile("!?\\[([^\\]\\n]*)\\]\\(([^)\\s]+)\\)");
    private static final Pattern MD_BOLD = Pattern.compile("(\\*\\*|__)(.+?)\\1");
    private static final Pattern MD_ITALIC = Pattern.compile("(?<![\\w*])\\*(?!\\s)([^*\\n]+?)(?<!\\s)\\*(?![\\w*])");
    private static final Pattern MD_CODE = Pattern.compile("`([^`\\n]+)`");
    private static final Pattern MD_RULE = Pattern.compile("^\\s*([-*_])(\\s*\\1){2,}\\s*$");
    private static final Pattern MD_UNDERLINE = Pattern.compile("</?u>");
    private static final Pattern MD_STRIKE = Pattern.compile("(^|[\\s(])/([^/\\s][^/\\n]*?[^/\\s]|[^/\\s])/(?=$|[\\s.,;:!?)])");
    private static final Pattern MD_QUOTED_LINK = Pattern.compile("\"([^\"\\n]+)\" \\((https?://[^)\\s]+)\\)");
    private static final Pattern MD_GUILLEMETS = Pattern.compile("\u00AB([^\u00BB]*)\u00BB");
    private static final Pattern MD_TASK = Pattern.compile("^(\\s*)(?:[-*+\u2022] )?\\[( |x|X)\\] ");
    private static final Pattern MD_TABLE = Pattern.compile("^[^|\\n]+(\\|[^|\\n]*)+$");

    static String markdownToPlain(String text) {
        text = PRIVATE_CITATIONS.matcher(text).replaceAll("");
        text = MD_UNDERLINE.matcher(text).replaceAll("");
        text = MD_GUILLEMETS.matcher(text).replaceAll("$1");
        text = MD_QUOTED_LINK.matcher(text).replaceAll("$1 ($2)");
        StringBuilder tidy = new StringBuilder();
        boolean fence = false;
        for (String line : text.split("\n", -1)) {
            if (line.trim().startsWith("```")) {
                fence = !fence;
            }
            if (!fence) {
                if (MD_RULE.matcher(line).matches()) {
                    continue;
                }
                line = MD_STRIKE.matcher(line).replaceAll("$1$2");
                Matcher task = MD_TASK.matcher(line);
                if (task.find()) {
                    line = task.replaceFirst(Matcher.quoteReplacement(task.group(1))
                            + (" ".equals(task.group(2)) ? "\u2610 " : "\u2611 "));
                }
                if (MD_TABLE.matcher(line).matches() && !line.contains("://")) {
                    line = line.replaceAll("\\s*\\|\\s*", "\t").replaceAll("^\t|\t$", "");
                }
            }
            tidy.append(line).append('\n');
        }
        text = tidy.substring(0, Math.max(0, tidy.length() - 1));
        if (!MD_DETECT.matcher(text).find()) {
            return text.replaceAll("\n{3,}", "\n\n").trim();
        }
        StringBuilder out = new StringBuilder();
        boolean inCode = false;
        String[] lines = text.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            if (line.trim().startsWith("```")) {
                inCode = !inCode;
                continue;
            }
            if (!inCode) {
                if (MD_RULE.matcher(line).matches()) {
                    continue;
                }
                line = MD_HEADING.matcher(line).replaceFirst("");
                if (line.startsWith("> ")) {
                    line = line.substring(2);
                }
                Matcher bullet = MD_BULLET.matcher(line);
                if (bullet.find()) {
                    line = bullet.replaceFirst(Matcher.quoteReplacement(bullet.group(1)) + "\u2022 ");
                }
                line = MD_LINK.matcher(line).replaceAll("$1 ($2)");
                line = MD_BOLD.matcher(line).replaceAll("$2");
                line = MD_ITALIC.matcher(line).replaceAll("$1");
                line = MD_CODE.matcher(line).replaceAll("$1");
            }
            out.append(line);
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        return out.toString().replaceAll("\n{3,}", "\n\n").trim();
    }

    // ---------------------------------------------------------------- Voice Media Speaker Routing

    public static void setAudioMode(AudioManager manager, int mode) {
        if (manager == null) {
            return;
        }
        int resolved = interceptAudioMode(manager, mode);
        manager.setMode(resolved);
    }

    static int interceptAudioMode(AudioManager manager, int requestedMode) {
        if (ChatGptSettings.isActive(ChatGptPatchFeature.VOICE_MEDIA_SPEAKER)
                && requestedMode == AudioManager.MODE_IN_COMMUNICATION
                && !hasExternalAudioSink(manager)) {
            return AudioManager.MODE_NORMAL;
        }
        return requestedMode;
    }

    @SuppressWarnings("deprecation")
    public static void setSpeakerphoneOn(AudioManager manager, boolean on) {
        if (manager == null) {
            return;
        }
        boolean resolved = on;
        if (ChatGptSettings.isActive(ChatGptPatchFeature.VOICE_MEDIA_SPEAKER)
                && !hasExternalAudioSink(manager)) {
            resolved = true;
        }
        manager.setSpeakerphoneOn(resolved);
    }

    public static boolean setCommunicationDevice(AudioManager manager, AudioDeviceInfo device) {
        if (manager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return false;
        }
        AudioDeviceInfo target = device;
        if (ChatGptSettings.isActive(ChatGptPatchFeature.VOICE_MEDIA_SPEAKER)
                && !hasExternalAudioSink(manager)) {
            AudioDeviceInfo speaker = findBuiltinSpeaker(manager);
            if (speaker != null) {
                target = speaker;
            }
        }
        return manager.setCommunicationDevice(target);
    }

    public static AudioAttributes.Builder setAudioUsage(AudioAttributes.Builder builder, int usage) {
        if (builder == null) {
            return null;
        }
        int resolved = interceptAudioUsage(usage);
        return builder.setUsage(resolved);
    }

    static int interceptAudioUsage(int requestedUsage) {
        if (ChatGptSettings.isActive(ChatGptPatchFeature.VOICE_MEDIA_SPEAKER)
                && requestedUsage == AudioAttributes.USAGE_VOICE_COMMUNICATION) {
            return AudioAttributes.USAGE_MEDIA;
        }
        return requestedUsage;
    }

    private static boolean hasExternalAudioSink(AudioManager manager) {
        if (manager == null || !ChatGptSettings.isSpeakerRespectExternal()) {
            return false;
        }
        try {
            AudioDeviceInfo[] outputs = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS);
            if (outputs == null) {
                return false;
            }
            for (AudioDeviceInfo d : outputs) {
                int type = d.getType();
                if (type == AudioDeviceInfo.TYPE_WIRED_HEADSET
                        || type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
                        || type == AudioDeviceInfo.TYPE_USB_HEADSET
                        || type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP
                        || type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                        || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                        && (type == AudioDeviceInfo.TYPE_BLE_HEADSET
                        || type == AudioDeviceInfo.TYPE_BLE_SPEAKER))) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static AudioDeviceInfo findBuiltinSpeaker(AudioManager manager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return null;
        }
        try {
            for (AudioDeviceInfo d : manager.getAvailableCommunicationDevices()) {
                if (d.isSink() && d.getType() == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER) {
                    return d;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    // ---------------------------------------------------------------- AMOLED & Compose Dark Theme Studio

    private static final int SURFACE_BASE_DARK_1 = 0xFF212121;
    private static final int SURFACE_BASE_DARK_2 = 0xFF171717;
    private static final int SURFACE_BASE_DARK_3 = 0xFF181818;
    private static final int SURFACE_BASE_DARK_4 = 0xFF121212;
    private static final int SURFACE_BASE_DARK_5 = 0xFF0D0D0D;
    private static final int SURFACE_ELEVATED_1 = 0xFF2F2F2F;
    private static final int SURFACE_ELEVATED_2 = 0xFF2A2A2A;
    private static final int SURFACE_ELEVATED_3 = 0xFF303030;
    private static final int SURFACE_BORDER_DARK = 0xFF414141;

    static int resolveThemeBaseColor() {
        String preset = ChatGptSettings.getAmoledPreset();
        if (ChatGptSettings.AMOLED_PRESET_MIDNIGHT.equals(preset)) {
            return 0xFF050914;
        }
        if (ChatGptSettings.AMOLED_PRESET_OBSIDIAN.equals(preset)) {
            return 0xFF0A0A0D;
        }
        return 0xFF000000;
    }

    static int resolveThemeElevatedColor() {
        boolean lifted = ChatGptSettings.isAmoledElevated();
        String preset = ChatGptSettings.getAmoledPreset();
        if (ChatGptSettings.AMOLED_PRESET_MIDNIGHT.equals(preset)) {
            return lifted ? 0xFF0D1526 : 0xFF050914;
        }
        if (ChatGptSettings.AMOLED_PRESET_OBSIDIAN.equals(preset)) {
            return lifted ? 0xFF15151B : 0xFF0A0A0D;
        }
        return lifted ? 0xFF0E0E0E : 0xFF000000;
    }

    static int resolveThemeBorderColor() {
        String preset = ChatGptSettings.getAmoledPreset();
        if (ChatGptSettings.AMOLED_PRESET_MIDNIGHT.equals(preset)) {
            return 0xFF1E2B45;
        }
        if (ChatGptSettings.AMOLED_PRESET_OBSIDIAN.equals(preset)) {
            return 0xFF22222B;
        }
        return 0xFF1C1C1E;
    }

    public static int remapDarkColor(int argb) {
        if (!ChatGptSettings.isActive(ChatGptPatchFeature.AMOLED_DARK_THEME)) {
            return argb;
        }
        if (argb == SURFACE_BASE_DARK_1 || argb == SURFACE_BASE_DARK_2
                || argb == SURFACE_BASE_DARK_3 || argb == SURFACE_BASE_DARK_4
                || argb == SURFACE_BASE_DARK_5) {
            return resolveThemeBaseColor();
        }
        if (argb == SURFACE_ELEVATED_1 || argb == SURFACE_ELEVATED_2 || argb == SURFACE_ELEVATED_3) {
            return resolveThemeElevatedColor();
        }
        if (argb == SURFACE_BORDER_DARK) {
            return resolveThemeBorderColor();
        }
        return argb;
    }

    static long remapComposeDarkColorLong(long composeColor) {
        if ((composeColor & 0xFFFFFFFFL) != 0L) {
            return composeColor;
        }
        int argb = (int) (composeColor >>> 32);
        int mapped = remapDarkColor(argb);
        return mapped == argb ? composeColor : (((long) mapped) << 32);
    }

    /**
     * Hooked onto ChatGPT's Compose ThemeColors factory ({@code (ThemeMode) -> ThemeColors}).
     * Recursively remaps dark-mode surface {@code long} Compose Color fields (e.g. #212121, #0D0D0D,
     * #303030, #414141) to the selected OLED preset while leaving Light mode completely untouched.
     */
    public static Object transformComposeTheme(Object themeObj) {
        if (themeObj == null || !ChatGptSettings.isActive(ChatGptPatchFeature.AMOLED_DARK_THEME)) {
            return themeObj;
        }
        try {
            if (!isDarkThemeObject(themeObj)) {
                return themeObj;
            }
            Set<Object> visited = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
            int patched = remapComposeObjectTree(themeObj, visited, 0);
            if (patched > 0) {
                ChatGptLogger.info("AMOLED", "Remapped " + patched + " Compose dark color tokens ("
                        + ChatGptSettings.getAmoledPreset() + ")");
            }
        } catch (Throwable t) {
            ChatGptLogger.error("AMOLED", "Compose theme remap failed", t);
        }
        return themeObj;
    }

    private static boolean isDarkThemeObject(Object themeObj) {
        for (Field f : themeObj.getClass().getDeclaredFields()) {
            if (!f.getType().isEnum()) {
                continue;
            }
            try {
                f.setAccessible(true);
                Object val = f.get(themeObj);
                if (val instanceof Enum<?>) {
                    String name = ((Enum<?>) val).name();
                    if ("Dark".equals(name) || "DarkHighContrast".equals(name)) {
                        return true;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return false;
    }

    private static int remapComposeObjectTree(Object node, Set<Object> visited, int depth) {
        if (node == null || depth > 4) {
            return 0;
        }
        if (!visited.add(node)) {
            return 0;
        }
        int count = 0;
        Class<?> cls = node.getClass();
        for (Field f : cls.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            Class<?> ft = f.getType();
            try {
                if (ft == long.class) {
                    f.setAccessible(true);
                    long orig = f.getLong(node);
                    long next = remapComposeDarkColorLong(orig);
                    if (next != orig) {
                        f.setLong(node, next);
                        count++;
                    }
                } else if (!ft.isPrimitive() && !ft.isEnum() && !ft.isArray()) {
                    String tn = ft.getName();
                    if (!tn.startsWith("java.")
                            && !tn.startsWith("android.")
                            && !tn.startsWith("androidx.")
                            && !tn.startsWith("kotlin.")) {
                        f.setAccessible(true);
                        Object child = f.get(node);
                        if (child != null) {
                            count += remapComposeObjectTree(child, visited, depth + 1);
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return count;
    }

    public static void setViewBackgroundColor(View view, int color) {
        if (view == null) {
            return;
        }
        view.setBackgroundColor(remapDarkColor(color));
    }

    // ---------------------------------------------------------------- Haptic Feedback Trampolines

    public static boolean performHapticFeedback(View view, int feedbackConstant) {
        if (view == null || shouldBlockHaptics()) {
            return false;
        }
        return view.performHapticFeedback(feedbackConstant);
    }

    public static boolean performHapticFeedbackFlags(View view, int feedbackConstant, int flags) {
        if (view == null || shouldBlockHaptics()) {
            return false;
        }
        return view.performHapticFeedback(feedbackConstant, flags);
    }
}
