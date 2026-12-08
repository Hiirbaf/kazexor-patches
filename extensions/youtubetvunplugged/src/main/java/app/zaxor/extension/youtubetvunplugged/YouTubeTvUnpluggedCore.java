// extensions/youtubetvunplugged/src/main/java/app/zaxor/extension/youtubetvunplugged/YouTubeTvUnpluggedCore.java
// Java / Android API 26+ / Unified YouTube TV (Android TV) X0R Core & Chromium-Cobalt JS Bridge
// GPL-3.0 credits: semicoloncolonel/tv-morphe-patches, BIRDY141/Birdy-Patches, MorpheApp

package app.zaxor.extension.youtubetvunplugged;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import app.zaxor.aurora.AuroraI18n;

@SuppressWarnings("unused")
public final class YouTubeTvUnpluggedCore {

    public enum Feature {
        SKIP_ADS("skip_ads", "ytvu_skip_ads", true, false,
                "Skip VOD & DVR Ads", "Chặn quảng cáo VOD & DVR (TV)",
                "Removes server-inserted VOD and recording ads on Chromium-Cobalt 4.01.03+ builds while leaving broadcast commercials intact.",
                "Chặn quảng cáo chèn trên video VOD & bản ghi DVR cho bản Chromium-Cobalt 4.01.03+."),
        BLOCK_ANALYTICS("block_analytics", "ytvu_block_analytics", true, false,
                "Block Analytics & Ad Pings", "Chặn Analytics & Ping quảng cáo",
                "Drops ad-measurement and tracking pings inside the Cobalt web player.",
                "Chặn các ping đo lường quảng cáo và telemetry trong trình phát Cobalt."),
        FIX_VOLUME_KEYS("fix_volume_keys", "ytvu_fix_volume", true, false,
                "Fix Volume Keys", "Sửa phím âm lượng Remote",
                "Keeps Android TV volume keys on system audio routing instead of Cobalt IME.",
                "Trả phím âm lượng remote về hệ điều hành Android TV thay vì Cobalt IME."),
        DISABLE_START_ON_BOOT("disable_start_on_boot", "ytvu_no_boot", true, true,
                "Disable Start on Boot", "Chặn tự chạy khi mở TV",
                "Strips BOOT_COMPLETED triggers so YouTube TV does not auto-launch at TV startup.",
                "Gỡ bộ nhận BOOT_COMPLETED giúp TV khởi động nhanh hơn."),
        GMSCORE_SUPPORT("gmscore_support", "ytvu_gmscore", false, true,
                "GmsCore Support (MicroG)", "Hỗ trợ GmsCore (MicroG)",
                "Opt-in package and authority rewrite for MicroG-RE / GmsCore sign-in.",
                "Tùy chọn chuyển hướng sang MicroG-RE / GmsCore để đăng nhập Google."),
        CUSTOM_APP_NAME("custom_app_name", "ytvu_app_name", false, true,
                "Custom App Name", "Đổi tên ứng dụng",
                "Renames YouTube TV on the Android TV launcher.",
                "Đổi tên hiển thị ứng dụng trên màn hình chính Android TV."),
        CHANGE_PACKAGE_NAME("change_package_name", "ytvu_clone_pkg", false, true,
                "Side-by-Side Clone Package", "Cài song song (Đổi Package Name)",
                "Installs YouTube TV Android TV X0R alongside official YouTube TV.",
                "Đổi mã gói cài đặt song song với bản gốc."),
        OLED_BURNIN_CHANNEL_BUG_DIM("oled_burnin_channel_bug_dim", "ytvu_oled_burnin_channel_bug_dim", true, false,
                "OLED Burn-In Channel Bug Dimmer", "Làm dịu logo kênh góc màn hình OLED",
                "Dims static corner broadcast logos and gently shifts pixels inside Cobalt to protect OLED panels.",
                "Giảm chói logo kênh truyền hình tĩnh ở góc màn hình và dịch nhẹ điểm ảnh bảo vệ TV OLED."),
        DPAD_CHANNEL_SURF_DEBOUNCE("dpad_channel_surf_debounce", "ytvu_dpad_channel_surf_debounce", true, false,
                "D-Pad Channel Surf Debounce", "Chống nhảy đúp kênh khi bấm Remote",
                "Debounces rapid channel-up/down remote repeats (default 280ms) to prevent accidental skips.",
                "Lọc tín hiệu lặp phím chuyển kênh (mặc định 280ms) giúp lướt kênh bằng remote chính xác hơn."),
        NIGHT_MODE_VOLUME_LEVELER("night_mode_volume_leveler", "ytvu_night_mode_volume_leveler", true, false,
                "Night Mode Volume Leveler", "Cân bằng âm lượng ban đêm",
                "Levels loud commercial breaks against dialogue using Web Audio dynamic range compression.",
                "Cân bằng tiếng quảng cáo chói tai với lời thoại bằng bộ nén dải động âm thanh ban đêm."),
        HIGH_CONTRAST_EPG_TEXT("high_contrast_epg_text", "ytvu_high_contrast_epg_text", true, false,
                "High-Contrast EPG Guide Text", "Lịch phát sóng EPG tương phản cao",
                "Boosts live TV program guide text contrast and focus ring visibility to WCAG AA legibility.",
                "Tăng độ tương phản chữ và viền chọn trên bảng lịch phát sóng EPG đạt chuẩn WCAG AA."),
        SLEEP_TIMER_ATV_SHUTDOWN("sleep_timer_atv_shutdown", "ytvu_sleep_timer_atv_shutdown", true, false,
                "Sleep Timer Android TV Shutdown", "Hẹn giờ ngủ tắt phát Android TV",
                "Smoothly fades volume down over 60 seconds before pausing live playback when timer finishes.",
                "Giảm dần âm lượng trong 60 giây rồi tạm dừng luồng TV khi hết giờ hẹn ngủ."),
        LOW_RAM_ATV_CACHE_TRIM("low_ram_atv_cache_trim", "ytvu_low_ram_atv_cache_trim", true, false,
                "Low-RAM Android TV Cache Trim", "Dọn bộ đệm bảo vệ TV Stick RAM thấp",
                "Trims oversized disk cache safely on startup to keep 1–2GB Android TV sticks responsive.",
                "Cắt gọn bộ nhớ đệm an toàn khi khởi động giúp các đầu phát Android TV RAM thấp chạy mượt.");

        public final String featureId;
        public final String prefKey;
        public final boolean defaultEnabled;
        public final boolean buildTimeOnly;
        public final String titleEn, titleVi, descEn, descVi;

        Feature(String id, String key, boolean def, boolean bt, String te, String tv, String de, String dv) {
            this.featureId = id; this.prefKey = key; this.defaultEnabled = def; this.buildTimeOnly = bt;
            this.titleEn = te; this.titleVi = tv; this.descEn = de; this.descVi = dv;
        }
        public String title() { return t(titleEn, titleVi); }
        public String desc() { return t(descEn, descVi); }
    }

    private static final String PREFS = "zaxor_youtubetvunplugged_patches";
    private static final String KEY_LANG = "ytvu_language";
    private static final String KEY_PAUSE = "ytvu_master_pause";

    private static final Set<String> APPLIED = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final Map<String, AtomicInteger> HITS = new ConcurrentHashMap<>();
    private static final AtomicBoolean INIT = new AtomicBoolean(false);
    private static volatile SharedPreferences prefs;
    private static volatile Object webContents;
    private static volatile Field nativePtrField;
    private static volatile Method evalJsMethod;

    private YouTubeTvUnpluggedCore() {}

    public static void markApplied(String id) { if (id != null && !id.isEmpty()) APPLIED.add(id); }
    public static boolean isApplied(Feature f) { return f != null && APPLIED.contains(f.featureId); }
    public static int getAppliedCount() { return APPLIED.size(); }

    public static void init(Context ctx) {
        if (ctx == null) return;
        Context app = ctx.getApplicationContext();
        Context t = app != null ? app : ctx;
        if (prefs == null) {
            synchronized (YouTubeTvUnpluggedCore.class) {
                if (prefs == null) prefs = t.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            }
        }
    }
    static void initForTests(SharedPreferences p) { prefs = p; }
    static void clearForTests() { APPLIED.clear(); HITS.clear(); prefs = null; webContents = null; }

    public static void onApplicationCreate(Application app) {
        if (app == null || !INIT.compareAndSet(false, true)) return;
        init(app);
        YouTubeTvUnpluggedWaveVHelpers.onApplicationCreate(app);
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) { init(a); handleDeepLink(a, a.getIntent()); }
            @Override public void onActivityStarted(Activity a) {}
            @Override public void onActivityResumed(Activity a) {}
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivityStopped(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
    }

    private static void handleDeepLink(Activity a, Intent i) {
        if (a == null || i == null || a instanceof YouTubeTvUnpluggedSettingsActivity) return;
        Uri d = i.getData();
        if (d != null && "zaxor-youtubetvunplugged".equalsIgnoreCase(d.getScheme()) && "settings".equalsIgnoreCase(d.getHost())) {
            i.setData(null);
            new Handler(Looper.getMainLooper()).post(() -> openSettingsHub(a));
        }
    }

    public static void openSettingsHub(Context ctx) {
        if (ctx == null) return;
        try {
            Intent i = new Intent(ctx, YouTubeTvUnpluggedSettingsActivity.class);
            if (!(ctx instanceof Activity)) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Throwable ignored) {}
    }

    public static String getLanguage() { SharedPreferences p = prefs; return p == null ? "auto" : p.getString(KEY_LANG, "auto"); }
    public static void setLanguage(String lang) {
        String c = AuroraI18n.normalizeMode(lang);
        AuroraI18n.syncActiveLanguageMode(c);
        SharedPreferences p = prefs;
        if (p != null) p.edit().putString(KEY_LANG, c).commit();
    }
    public static boolean isVi() { String l = getLanguage(); AuroraI18n.syncActiveLanguageMode(l); return AuroraI18n.isVietnamese(l); }
    public static String t(String en, String vi) { String l = getLanguage(); AuroraI18n.syncActiveLanguageMode(l); return AuroraI18n.selectEnViOrTr(l, en, vi); }

    public static boolean isMasterPaused() { SharedPreferences p = prefs; return p != null && p.getBoolean(KEY_PAUSE, false); }
    public static void setMasterPaused(boolean v) { SharedPreferences p = prefs; if (p != null) p.edit().putBoolean(KEY_PAUSE, v).commit(); }

    public static boolean isToggledOn(Feature f) {
        if (f == null) return false;
        SharedPreferences p = prefs;
        return p == null ? f.defaultEnabled : (p.contains(f.prefKey) ? p.getBoolean(f.prefKey, f.defaultEnabled) : f.defaultEnabled);
    }
    public static boolean isActive(Feature f) { return f != null && isApplied(f) && !isMasterPaused() && isToggledOn(f); }
    public static void setEnabled(Feature f, boolean on) { SharedPreferences p = prefs; if (f != null && p != null) p.edit().putBoolean(f.prefKey, on).commit(); }

    public static int getActiveCount() {
        int c = 0;
        for (Feature f : Feature.values()) {
            if (!isApplied(f)) continue;
            if (f.buildTimeOnly || isActive(f)) c++;
        }
        return c;
    }

    // ---- Chromium-Cobalt 4.01.03+ Observer Hooks ----

    public static void onObserverNavigation(Object observer) {
        captureFromObserver(observer);
        injectIfActive();
    }

    public static void onObserverDocument(Object observer) {
        captureFromObserver(observer);
        injectIfActive();
    }

    public static void onTitle(String title) {
        if (title != null && title.startsWith("zaxor:")) hit("cobalt_title");
    }

    public static boolean shouldInterceptVolumeKey(int keyCode) {
        if (!isActive(Feature.FIX_VOLUME_KEYS)) return false;
        if (keyCode == 0x18 || keyCode == 0x19 || keyCode == 0xa4) {
            hit(Feature.FIX_VOLUME_KEYS.featureId);
            return true;
        }
        return false;
    }

    private static void captureFromObserver(Object observer) {
        if (observer == null) return;
        for (Class<?> c = observer.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (WeakReference.class.isAssignableFrom(f.getType())) {
                    try {
                        f.setAccessible(true);
                        Object ref = f.get(observer);
                        if (ref instanceof WeakReference<?>) {
                            Object target = ((WeakReference<?>) ref).get();
                            if (target != null) {
                                webContents = target;
                                nativePtrField = null;
                                return;
                            }
                        }
                    } catch (Throwable ignored) {}
                }
            }
        }
    }

    public static String buildInjectedScript() {
        boolean ads = isActive(Feature.SKIP_ADS);
        boolean track = isActive(Feature.BLOCK_ANALYTICS);
        return "(function(){"
                + "window.__zaxorTvu={ads:" + ads + ",track:" + track + "};"
                + "if(window.__zaxorTvuDone)return;window.__zaxorTvuDone=true;"
                + "var op=JSON.parse;JSON.parse=function(t,r){var o=op.call(this,t,r);"
                + "try{if(o&&typeof o==='object'&&window.__zaxorTvu.ads){"
                + "if(o.adPlacements)o.adPlacements=[];if(o.playerAds)o.playerAds=[];if(o.adSlots)o.adSlots=[];}"
                + "}catch(e){}return o;};"
                + "if(window.navigator&&window.navigator.sendBeacon){var ob=window.navigator.sendBeacon.bind(window.navigator);"
                + "window.navigator.sendBeacon=function(u,d){if(window.__zaxorTvu.track&&typeof u==='string'&&"
                + "(u.indexOf('pagead')>=0||u.indexOf('doubleclick')>=0||u.indexOf('/api/stats/qoe')>=0))return true;return ob(u,d);};}"
                + YouTubeTvUnpluggedWaveVHelpers.buildWaveVJsSnippet()
                + "})();";
    }

    private static void injectIfActive() {
        if (isMasterPaused() || (!isActive(Feature.SKIP_ADS) && !isActive(Feature.BLOCK_ANALYTICS)
                && !YouTubeTvUnpluggedWaveVHelpers.hasActiveCobaltFeatures())) return;
        try {
            Object contents = webContents;
            if (contents == null) return;
            if (nativePtrField == null) {
                for (Class<?> c = contents.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                    for (Field f : c.getDeclaredFields()) {
                        if (f.getType() != long.class) continue;
                        f.setAccessible(true);
                        if (f.getLong(contents) != 0L) { nativePtrField = f; break; }
                    }
                    if (nativePtrField != null) break;
                }
            }
            if (nativePtrField == null) return;
            long ptr = nativePtrField.getLong(contents);
            if (ptr == 0L) return;
            if (evalJsMethod == null) {
                String[] jnis = new String[]{"org.chromium.base.natives.GEN_JNI", "org.jni_zero.GEN_JNI"};
                for (String n : jnis) {
                    try {
                        Class<?> cls = Class.forName(n);
                        for (Method m : cls.getDeclaredMethods()) {
                            if (m.getName().endsWith("WebContentsImpl_evaluateJavaScript")
                                    && m.getParameterTypes().length == 3 && m.getParameterTypes()[0] == long.class) {
                                m.setAccessible(true);
                                evalJsMethod = m;
                                break;
                            }
                        }
                        if (evalJsMethod != null) break;
                    } catch (Throwable ignored) {}
                }
            }
            if (evalJsMethod != null) {
                evalJsMethod.invoke(null, ptr, buildInjectedScript(), null);
                hit("cobalt_js_inject");
            }
        } catch (Throwable ignored) {}
    }

    public static String exportJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("schema", "zaxor-youtubetvunplugged-v1");
            root.put(KEY_LANG, getLanguage());
            JSONObject f = new JSONObject();
            for (Feature feat : Feature.values()) if (!feat.buildTimeOnly) f.put(feat.prefKey, isToggledOn(feat));
            root.put("features", f);
            return root.toString(2);
        } catch (Throwable e) { return "{}"; }
    }

    public static boolean importJson(String raw) {
        if (raw == null || raw.length() > 65536) return false;
        try {
            JSONObject root = new JSONObject(raw);
            if (!"zaxor-youtubetvunplugged-v1".equals(root.optString("schema"))) return false;
            SharedPreferences p = prefs;
            if (p != null) {
                SharedPreferences.Editor ed = p.edit();
                JSONObject f = root.optJSONObject("features");
                if (f != null) {
                    Set<String> allowed = new HashSet<>();
                    for (Feature feat : Feature.values()) if (!feat.buildTimeOnly) allowed.add(feat.prefKey);
                    Iterator<String> it = f.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        if (allowed.contains(k) && f.opt(k) instanceof Boolean) ed.putBoolean(k, (Boolean) f.opt(k));
                    }
                }
                ed.commit();
            }
            return true;
        } catch (Throwable e) { return false; }
    }

    static void hit(String id) { HITS.computeIfAbsent(id, k -> new AtomicInteger(0)).incrementAndGet(); }
    public static String formatHits() {
        if (HITS.isEmpty()) return t("No TV hooks fired yet.", "Chưa ghi nhận lượt hook TV nào.");
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, AtomicInteger> e : HITS.entrySet()) sb.append("• ").append(e.getKey()).append(": ").append(e.getValue().get()).append('\n');
        return sb.toString().trim();
    }
}
