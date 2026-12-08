// extensions/whatsapp/src/main/java/app/zaxor/extension/whatsapp/WhatsAppWaveVHelpers.java
// Java / Android API 26+ / 12 Wave V Non-Root UX, Safety Guard, Privacy Hygiene & Accessibility Engines for WhatsApp X0R

package app.zaxor.extension.whatsapp;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.media.AudioManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.PowerManager;
import android.view.Display;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.lang.ref.WeakReference;
import java.net.URLDecoder;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@SuppressWarnings("unused")
public final class WhatsAppWaveVHelpers {

    private static final String PREFS_NAME = "zaxor_whatsapp_wavev";
    private static final String KEY_SLASH_TEMPLATES = "wa_wavev_slash_templates_json";
    private static final String KEY_BACK_GUARD_WINDOW_MS = "wa_wavev_back_guard_window_ms";

    private static final long CALL_CONFIRM_WINDOW_MS = 4000L;
    private static final long STATUS_CONFIRM_WINDOW_MS = 5000L;
    private static final int DEFAULT_BACK_GUARD_WINDOW_MS = 2200;
    private static final int MAX_SLASH_TEMPLATES = 40;
    private static final int MAX_JSON_BYTES = 32 * 1024;
    private static final double WCAG_AA_CONTRAST_RATIO = 4.5;

    private static final int DARK_SURFACE_RGB = 0x111B21;
    private static final int LIGHT_SURFACE_RGB = 0xFFFFFF;
    private static final int DARK_HIGH_CONTRAST_TS = 0xFFF2F5F7;
    private static final int LIGHT_HIGH_CONTRAST_TS = 0xFF1C252C;

    private static final Set<String> EXTENDED_TRACKING_PARAMS = new HashSet<>(Arrays.asList(
            "utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "utm_id",
            "utm_reader", "utm_name", "utm_cid", "fbclid", "igshid", "igsh", "gclid", "dclid",
            "gbraid", "wbraid", "msclkid", "mc_eid", "mc_cid", "si", "feature", "pp", "ref",
            "ref_src", "ref_url", "spm", "s", "t", "share_id", "source", "ved", "ei",
            "_hsenc", "_hsmi", "yclid", "wickedid", "oly_anon_id", "oly_enc_id", "mkt_tok"
    ));

    private static final Pattern URL_IN_TEXT_RE = Pattern.compile("https?://[^\\s<>\"'\\)\\]]+");
    private static final Pattern TIMESTAMP_TEXT_RE = Pattern.compile("^\\d{1,2}:\\d{2}(\\s?[APap][Mm])?$");

    private static final Set<Window> OWNED_CALL_KEEP_ON = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<String, Long> LAST_BACK_BY_SCREEN = new ConcurrentHashMap<>();
    private static final AtomicBoolean NOISY_RECEIVER_REGISTERED = new AtomicBoolean(false);

    private static volatile SharedPreferences prefs;
    private static volatile long callConfirmExpiresAtMs = 0L;
    private static volatile String pendingCallType = "";
    private static volatile long statusConfirmExpiresAtMs = 0L;
    private static volatile WeakReference<Runnable> activeVoiceNotePauseRef = new WeakReference<>(null);
    private static volatile boolean voiceNotePlaying = false;
    private static volatile int lastThermalRefreshCapHz = 0;

    private WhatsAppWaveVHelpers() {
    }

    public static void init(Context context) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        Context target = app != null ? app : context;
        if (prefs == null) {
            synchronized (WhatsAppWaveVHelpers.class) {
                if (prefs == null) {
                    prefs = target.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                }
            }
        }
    }

    static void initForTests(SharedPreferences testPrefs) {
        prefs = testPrefs;
    }

    static void clearForTests() {
        prefs = null;
        callConfirmExpiresAtMs = 0L;
        pendingCallType = "";
        statusConfirmExpiresAtMs = 0L;
        activeVoiceNotePauseRef = new WeakReference<>(null);
        voiceNotePlaying = false;
        lastThermalRefreshCapHz = 0;
        LAST_BACK_BY_SCREEN.clear();
        NOISY_RECEIVER_REGISTERED.set(false);
    }

    public static void onApplicationCreate(Application app) {
        if (app == null) return;
        init(app);
        registerNoisyAudioReceiver(app);
    }

    public static void applyActivityGuards(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        init(activity);
        applyKeepScreenOnCalls(activity);
        applyThermalScrollGovernor(activity);
        applyViewPasses(activity);
    }

    // -------------------------------------------------------------------------
    // 1. CONFIRM_VOICE_VIDEO_CALL — Accidental voice/video call guard
    // -------------------------------------------------------------------------

    public static boolean isConfirmVoiceVideoCallActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.CONFIRM_VOICE_VIDEO_CALL);
    }

    public static boolean shouldConfirmOutgoingCall(String callType, long nowMs) {
        if (!isConfirmVoiceVideoCallActive()) {
            return false;
        }
        String norm = callType != null ? callType.trim().toLowerCase(Locale.ROOT) : "call";
        if (norm.equals(pendingCallType) && nowMs <= callConfirmExpiresAtMs) {
            callConfirmExpiresAtMs = 0L;
            pendingCallType = "";
            return false;
        }
        pendingCallType = norm;
        callConfirmExpiresAtMs = nowMs + CALL_CONFIRM_WINDOW_MS;
        WhatsAppHooks.recordHit(WhatsAppPatchFeature.CONFIRM_VOICE_VIDEO_CALL.featureId);
        return true;
    }

    public static void confirmOutgoingCall(String callType, long nowMs) {
        pendingCallType = callType != null ? callType.trim().toLowerCase(Locale.ROOT) : "call";
        callConfirmExpiresAtMs = nowMs + CALL_CONFIRM_WINDOW_MS;
    }

    public static boolean shouldBlockAccidentalCall() {
        return shouldConfirmOutgoingCall("voip", System.currentTimeMillis());
    }

    // -------------------------------------------------------------------------
    // 2. CONFIRM_STATUS_POST — Confirm before publishing Status update
    // -------------------------------------------------------------------------

    public static boolean isConfirmStatusPostActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.CONFIRM_STATUS_POST);
    }

    public static boolean shouldConfirmStatusPost(long nowMs) {
        if (!isConfirmStatusPostActive()) {
            return false;
        }
        if (nowMs <= statusConfirmExpiresAtMs) {
            statusConfirmExpiresAtMs = 0L;
            return false;
        }
        statusConfirmExpiresAtMs = nowMs + STATUS_CONFIRM_WINDOW_MS;
        WhatsAppHooks.recordHit(WhatsAppPatchFeature.CONFIRM_STATUS_POST.featureId);
        return true;
    }

    public static void confirmStatusPost(long nowMs) {
        statusConfirmExpiresAtMs = nowMs + STATUS_CONFIRM_WINDOW_MS;
    }

    public static boolean shouldBlockUnconfirmedStatusPost() {
        return shouldConfirmStatusPost(System.currentTimeMillis());
    }

    // -------------------------------------------------------------------------
    // 3. HIDE_CHANNELS_CLUTTER — Hide Channels & Communities promo banners
    // -------------------------------------------------------------------------

    public static boolean isHideChannelsClutterActive() {
        boolean on = WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.HIDE_CHANNELS_CLUTTER);
        if (on) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.HIDE_CHANNELS_CLUTTER.featureId);
        }
        return on;
    }

    public static boolean isChannelsPromoText(String text) {
        if (text == null || !WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.HIDE_CHANNELS_CLUTTER)) {
            return false;
        }
        String low = text.trim().toLowerCase(Locale.ROOT);
        if (low.isEmpty()) return false;
        boolean matched = low.contains("find channels")
                || low.contains("explore channels")
                || low.contains("stay updated on topics")
                || low.contains("introducing communities")
                || low.contains("start your community")
                || low.contains("tìm kênh")
                || low.contains("khám phá kênh")
                || low.contains("bắt đầu cộng đồng");
        if (matched) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.HIDE_CHANNELS_CLUTTER.featureId);
        }
        return matched;
    }

    // -------------------------------------------------------------------------
    // 4. HIDE_META_AI_ENTRY — Hide Meta AI FAB & search suggestions
    // -------------------------------------------------------------------------

    public static boolean isHideMetaAiEntryActive() {
        boolean on = WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.HIDE_META_AI_ENTRY);
        if (on) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.HIDE_META_AI_ENTRY.featureId);
        }
        return on;
    }

    public static boolean isMetaAiEntryText(String text) {
        if (text == null || !WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.HIDE_META_AI_ENTRY)) {
            return false;
        }
        String low = text.trim().toLowerCase(Locale.ROOT);
        if (low.isEmpty()) return false;
        boolean matched = low.contains("ask meta ai")
                || low.equals("meta ai")
                || low.contains("meta ai or search")
                || low.contains("hỏi meta ai")
                || low.contains("bonsai_meta_ai");
        if (matched) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.HIDE_META_AI_ENTRY.featureId);
        }
        return matched;
    }

    // -------------------------------------------------------------------------
    // 5. CLEAN_SHARED_URLS — Extended tracking param & redirector sanitizer
    // -------------------------------------------------------------------------

    public static boolean isCleanSharedUrlsActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.CLEAN_SHARED_URLS);
    }

    public static String cleanSharedUrl(String url) {
        if (url == null || !isCleanSharedUrlsActive()) {
            return url;
        }
        String current = unwrapKnownRedirector(url.trim());
        String cleaned = stripExtendedTrackingParams(current);
        if (!cleaned.equals(url)) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.CLEAN_SHARED_URLS.featureId);
        }
        return cleaned;
    }

    public static String cleanSharedText(String text) {
        if (text == null || text.isEmpty() || !isCleanSharedUrlsActive()) {
            return text;
        }
        Matcher m = URL_IN_TEXT_RE.matcher(text);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (m.find()) {
            String found = m.group();
            String cleaned = cleanSharedUrl(found);
            if (!cleaned.equals(found)) {
                changed = true;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(cleaned));
        }
        if (!changed) return text;
        m.appendTail(sb);
        return sb.toString();
    }

    public static void sanitizeShareIntent(Intent intent) {
        if (intent == null || !isCleanSharedUrlsActive()) return;
        try {
            CharSequence extra = intent.getCharSequenceExtra(Intent.EXTRA_TEXT);
            if (extra != null) {
                String raw = extra.toString();
                String cleaned = cleanSharedText(raw);
                if (!cleaned.equals(raw)) {
                    intent.putExtra(Intent.EXTRA_TEXT, cleaned);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static String unwrapKnownRedirector(String url) {
        String low = url.toLowerCase(Locale.ROOT);
        if ((low.startsWith("https://l.facebook.com/l.php?")
                || low.startsWith("http://l.facebook.com/l.php?")
                || low.startsWith("https://lm.facebook.com/l.php?")
                || low.startsWith("https://l.instagram.com/?"))) {
            int q = url.indexOf('?');
            if (q >= 0 && q + 1 < url.length()) {
                String[] parts = url.substring(q + 1).split("&");
                for (String p : parts) {
                    if (p.startsWith("u=") && p.length() > 2) {
                        try {
                            String decoded = URLDecoder.decode(p.substring(2), "UTF-8");
                            if (decoded.startsWith("http://") || decoded.startsWith("https://")) {
                                return decoded;
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                }
            }
        }
        return url;
    }

    private static String stripExtendedTrackingParams(String input) {
        if (input == null || !input.contains("?") || (!input.startsWith("http://") && !input.startsWith("https://"))) {
            return input;
        }
        int hashIdx = input.indexOf('#');
        String fragment = hashIdx >= 0 ? input.substring(hashIdx) : "";
        String withoutFrag = hashIdx >= 0 ? input.substring(0, hashIdx) : input;
        int qIdx = withoutFrag.indexOf('?');
        if (qIdx < 0) return input;
        String base = withoutFrag.substring(0, qIdx);
        String query = withoutFrag.substring(qIdx + 1);
        if (query.isEmpty()) return base + fragment;

        String[] parts = query.split("&");
        StringBuilder kept = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            int eq = part.indexOf('=');
            String key = (eq >= 0 ? part.substring(0, eq) : part).toLowerCase(Locale.ROOT);
            if (EXTENDED_TRACKING_PARAMS.contains(key) || key.startsWith("utm_")) continue;
            if (kept.length() > 0) kept.append('&');
            kept.append(part);
        }
        return kept.length() > 0 ? base + "?" + kept + fragment : base + fragment;
    }

    // -------------------------------------------------------------------------
    // 6. HIGH_CONTRAST_TIMESTAMPS — WCAG AA (>=4.5:1) timestamp contrast guard
    // -------------------------------------------------------------------------

    public static boolean isHighContrastTimestampsActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.HIGH_CONTRAST_TIMESTAMPS);
    }

    public static double computeContrastRatio(int fgRgb, int bgRgb) {
        double l1 = relativeLuminance(fgRgb);
        double l2 = relativeLuminance(bgRgb);
        double lighter = Math.max(l1, l2);
        double darker = Math.min(l1, l2);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double relativeLuminance(int argb) {
        double r = linearizeChannel(((argb >> 16) & 0xFF) / 255.0);
        double g = linearizeChannel(((argb >> 8) & 0xFF) / 255.0);
        double b = linearizeChannel((argb & 0xFF) / 255.0);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    private static double linearizeChannel(double c) {
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    public static int resolveHighContrastTimestampColor(int stockColor, boolean isDarkMode) {
        if (!isHighContrastTimestampsActive()) {
            return stockColor;
        }
        int bg = isDarkMode ? DARK_SURFACE_RGB : LIGHT_SURFACE_RGB;
        if (computeContrastRatio(stockColor, bg) >= WCAG_AA_CONTRAST_RATIO) {
            return stockColor;
        }
        WhatsAppHooks.recordHit(WhatsAppPatchFeature.HIGH_CONTRAST_TIMESTAMPS.featureId);
        return isDarkMode ? DARK_HIGH_CONTRAST_TS : LIGHT_HIGH_CONTRAST_TS;
    }

    // -------------------------------------------------------------------------
    // 7. KEEP_SCREEN_ON_CALLS — Keep screen awake during active VoIP calls only
    // -------------------------------------------------------------------------

    public static boolean isKeepScreenOnCallsActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.KEEP_SCREEN_ON_CALLS);
    }

    public static boolean isCallActivityName(String className) {
        if (className == null || className.isEmpty()) return false;
        String low = className.toLowerCase(Locale.ROOT);
        return low.contains("voipactivity")
                || low.contains("callactivity")
                || low.contains("incall")
                || low.contains("groupcall");
    }

    public static void applyKeepScreenOnCalls(Activity activity) {
        if (activity == null) return;
        Window w = activity.getWindow();
        if (w == null) return;
        boolean want = isKeepScreenOnCallsActive() && isCallActivityName(activity.getClass().getName());
        try {
            if (want) {
                int flags = w.getAttributes() != null ? w.getAttributes().flags : 0;
                if ((flags & WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) == 0) {
                    synchronized (OWNED_CALL_KEEP_ON) {
                        OWNED_CALL_KEEP_ON.add(w);
                    }
                    w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
                WhatsAppHooks.recordHit(WhatsAppPatchFeature.KEEP_SCREEN_ON_CALLS.featureId);
            } else {
                boolean owned;
                synchronized (OWNED_CALL_KEEP_ON) {
                    owned = OWNED_CALL_KEEP_ON.remove(w);
                }
                if (owned && !WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.KEEP_SCREEN_ON)) {
                    w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // -------------------------------------------------------------------------
    // 8. HEADPHONE_UNPLUG_AUTOPAUSE — ACTION_AUDIO_BECOMING_NOISY auto-pause
    // -------------------------------------------------------------------------

    public static boolean isHeadphoneUnplugAutopauseActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.HEADPHONE_UNPLUG_AUTOPAUSE);
    }

    public static void registerVoiceNotePauseAction(Runnable pauseAction) {
        activeVoiceNotePauseRef = new WeakReference<>(pauseAction);
        voiceNotePlaying = pauseAction != null;
    }

    public static void onVoiceNotePlaybackStarted() {
        voiceNotePlaying = true;
    }

    public static boolean onAudioBecomingNoisy() {
        if (!isHeadphoneUnplugAutopauseActive()) {
            return false;
        }
        Runnable pause = activeVoiceNotePauseRef.get();
        if (!voiceNotePlaying && pause == null) {
            return false;
        }
        voiceNotePlaying = false;
        WhatsAppHooks.recordHit(WhatsAppPatchFeature.HEADPHONE_UNPLUG_AUTOPAUSE.featureId);
        if (pause != null) {
            try {
                pause.run();
            } catch (Throwable ignored) {
            }
        }
        return true;
    }

    private static void registerNoisyAudioReceiver(Application app) {
        if (!NOISY_RECEIVER_REGISTERED.compareAndSet(false, true)) return;
        try {
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (intent != null && AudioManager.ACTION_AUDIO_BECOMING_NOISY.equals(intent.getAction())) {
                        onAudioBecomingNoisy();
                    }
                }
            };
            IntentFilter filter = new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY);
            if (Build.VERSION.SDK_INT >= 33) {
                app.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                app.registerReceiver(receiver, filter);
            }
        } catch (Throwable ignored) {
            NOISY_RECEIVER_REGISTERED.set(false);
        }
    }

    // -------------------------------------------------------------------------
    // 9. STRIP_UPLOAD_EXIF — Binary JPEG EXIF/GPS/XMP/COM segment stripper
    // -------------------------------------------------------------------------

    public static boolean isStripUploadExifActive() {
        boolean on = WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.STRIP_UPLOAD_EXIF);
        if (on) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.STRIP_UPLOAD_EXIF.featureId);
        }
        return on;
    }

    /**
     * Strips EXIF/GPS/XMP (APP1 0xFFE1), IPTC (APP13 0xFFED), and COM (0xFFFE) segments from JPEG data
     * while preserving SOI, JFIF (APP0), ICC_PROFILE (APP2), DQT, DHT, SOF, and SOS..EOI image payload intact.
     */
    public static byte[] stripJpegExifAndGps(byte[] jpegBytes) {
        if (jpegBytes == null || jpegBytes.length < 4 || !WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.STRIP_UPLOAD_EXIF)) {
            return jpegBytes;
        }
        if ((jpegBytes[0] & 0xFF) != 0xFF || (jpegBytes[1] & 0xFF) != 0xD8) {
            return jpegBytes;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(jpegBytes.length);
        out.write(0xFF);
        out.write(0xD8);
        int i = 2;
        boolean strippedAny = false;
        while (i + 1 < jpegBytes.length) {
            if ((jpegBytes[i] & 0xFF) != 0xFF) {
                return jpegBytes;
            }
            while (i < jpegBytes.length && (jpegBytes[i] & 0xFF) == 0xFF) {
                i++;
            }
            if (i >= jpegBytes.length) break;
            int marker = jpegBytes[i] & 0xFF;
            i++;
            // SOS (0xDA) or EOI (0xD9): write marker + remainder verbatim
            if (marker == 0xDA || marker == 0xD9) {
                out.write(0xFF);
                out.write(marker);
                if (i < jpegBytes.length) {
                    out.write(jpegBytes, i, jpegBytes.length - i);
                }
                break;
            }
            // Standalone markers (RST0..7, TEM) have no length field
            if ((marker >= 0xD0 && marker <= 0xD7) || marker == 0x01) {
                out.write(0xFF);
                out.write(marker);
                continue;
            }
            if (i + 1 >= jpegBytes.length) {
                return jpegBytes;
            }
            int segLen = ((jpegBytes[i] & 0xFF) << 8) | (jpegBytes[i + 1] & 0xFF);
            if (segLen < 2 || i + segLen > jpegBytes.length) {
                return jpegBytes;
            }
            boolean dropSegment = marker == 0xE1 || marker == 0xED || marker == 0xFE;
            if (dropSegment) {
                strippedAny = true;
            } else {
                out.write(0xFF);
                out.write(marker);
                out.write(jpegBytes, i, segLen);
            }
            i += segLen;
        }
        if (strippedAny) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.STRIP_UPLOAD_EXIF.featureId);
            return out.toByteArray();
        }
        return jpegBytes;
    }

    // -------------------------------------------------------------------------
    // 10. LOCAL_QUICK_REPLY_TEMPLATES — Offline /shortcut templates + JSON I/O
    // -------------------------------------------------------------------------

    public static boolean isLocalQuickReplyTemplatesActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.LOCAL_QUICK_REPLY_TEMPLATES);
    }

    public static Map<String, String> getSlashTemplates() {
        Map<String, String> out = new LinkedHashMap<>();
        out.put("/omw", "On my way!");
        out.put("/busy", "Busy right now, I will reply shortly.");
        out.put("/call5", "Can I call you back in 5 minutes?");
        SharedPreferences p = prefs;
        if (p != null) {
            try {
                JSONObject obj = new JSONObject(p.getString(KEY_SLASH_TEMPLATES, "{}"));
                Iterator<String> it = obj.keys();
                while (it.hasNext() && out.size() < MAX_SLASH_TEMPLATES + 3) {
                    String k = it.next();
                    String v = obj.optString(k, "").trim();
                    if (k != null && k.startsWith("/") && !v.isEmpty()) {
                        out.put(k.toLowerCase(Locale.ROOT), v);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return out;
    }

    public static boolean addSlashTemplate(String trigger, String body) {
        SharedPreferences p = prefs;
        if (p == null || trigger == null || body == null) return false;
        String key = trigger.trim().toLowerCase(Locale.ROOT);
        if (!key.startsWith("/")) key = "/" + key;
        String val = body.trim();
        if (key.length() < 2 || key.length() > 24 || val.isEmpty() || val.length() > 500) return false;
        try {
            JSONObject obj = new JSONObject(p.getString(KEY_SLASH_TEMPLATES, "{}"));
            if (!obj.has(key) && obj.length() >= MAX_SLASH_TEMPLATES) return false;
            obj.put(key, val);
            return p.edit().putString(KEY_SLASH_TEMPLATES, obj.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }

    public static boolean removeSlashTemplate(String trigger) {
        SharedPreferences p = prefs;
        if (p == null || trigger == null) return false;
        String key = trigger.trim().toLowerCase(Locale.ROOT);
        if (!key.startsWith("/")) key = "/" + key;
        try {
            JSONObject obj = new JSONObject(p.getString(KEY_SLASH_TEMPLATES, "{}"));
            if (!obj.has(key)) return false;
            obj.remove(key);
            return p.edit().putString(KEY_SLASH_TEMPLATES, obj.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }

    public static String expandQuickReplyIfActive(String input) {
        return expandQuickReplyCommand(input, System.currentTimeMillis());
    }

    public static String expandQuickReplyCommand(String input, long nowMs) {
        if (input == null || !isLocalQuickReplyTemplatesActive()) {
            return input;
        }
        String trimmed = input.trim();
        if (!trimmed.startsWith("/")) return input;
        Map<String, String> map = getSlashTemplates();
        String expanded = map.get(trimmed.toLowerCase(Locale.ROOT));
        if (expanded == null) return input;
        Date d = new Date(nowMs);
        String timeStr = new SimpleDateFormat("HH:mm", Locale.US).format(d);
        String dateStr = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d);
        String resolved = expanded.replace("{time}", timeStr).replace("{date}", dateStr);
        WhatsAppHooks.recordHit(WhatsAppPatchFeature.LOCAL_QUICK_REPLY_TEMPLATES.featureId);
        return resolved;
    }

    public static String exportSlashTemplatesJson() {
        try {
            JSONObject root = new JSONObject();
            root.put("schema", "zaxor-whatsapp-templates-v1");
            JSONObject items = new JSONObject();
            SharedPreferences p = prefs;
            if (p != null) {
                JSONObject stored = new JSONObject(p.getString(KEY_SLASH_TEMPLATES, "{}"));
                Iterator<String> it = stored.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    items.put(k, stored.optString(k, ""));
                }
            }
            root.put("templates", items);
            return root.toString(2);
        } catch (Throwable e) {
            return "{}";
        }
    }

    public static boolean importSlashTemplatesJson(String json) {
        if (json == null || json.length() > MAX_JSON_BYTES || json.trim().isEmpty()) return false;
        SharedPreferences p = prefs;
        if (p == null) return false;
        try {
            JSONObject root = new JSONObject(json);
            if (!"zaxor-whatsapp-templates-v1".equals(root.optString("schema"))) return false;
            JSONObject items = root.optJSONObject("templates");
            if (items == null) return false;
            JSONObject clean = new JSONObject();
            Iterator<String> it = items.keys();
            int count = 0;
            while (it.hasNext() && count < MAX_SLASH_TEMPLATES) {
                String k = it.next();
                String v = items.optString(k, "").trim();
                if (k != null && k.startsWith("/") && k.length() >= 2 && k.length() <= 24 && !v.isEmpty() && v.length() <= 500) {
                    clean.put(k.toLowerCase(Locale.ROOT), v);
                    count++;
                }
            }
            return p.edit().putString(KEY_SLASH_TEMPLATES, clean.toString()).commit();
        } catch (Throwable e) {
            return false;
        }
    }

    // -------------------------------------------------------------------------
    // 11. DOUBLE_BACK_EXIT_GUARD — Configurable per-screen accidental-exit guard
    // -------------------------------------------------------------------------

    public static boolean isDoubleBackExitGuardActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.DOUBLE_BACK_EXIT_GUARD);
    }

    public static int getDoubleBackGuardWindowMs() {
        SharedPreferences p = prefs;
        int raw = p != null ? p.getInt(KEY_BACK_GUARD_WINDOW_MS, DEFAULT_BACK_GUARD_WINDOW_MS) : DEFAULT_BACK_GUARD_WINDOW_MS;
        return Math.max(1200, Math.min(4000, raw));
    }

    public static void setDoubleBackGuardWindowMs(int ms) {
        SharedPreferences p = prefs;
        if (p != null) {
            p.edit().putInt(KEY_BACK_GUARD_WINDOW_MS, Math.max(1200, Math.min(4000, ms))).commit();
        }
    }

    public static boolean evaluateAccidentalExitBack(String screenTag, long nowMs) {
        if (!isDoubleBackExitGuardActive()) {
            return false;
        }
        String key = (screenTag != null && !screenTag.isEmpty()) ? screenTag : "default";
        int windowMs = getDoubleBackGuardWindowMs();
        Long prev = LAST_BACK_BY_SCREEN.get(key);
        if (prev != null && nowMs >= prev && (nowMs - prev) <= windowMs) {
            LAST_BACK_BY_SCREEN.remove(key);
            return false;
        }
        LAST_BACK_BY_SCREEN.put(key, nowMs);
        WhatsAppHooks.recordHit(WhatsAppPatchFeature.DOUBLE_BACK_EXIT_GUARD.featureId);
        return true;
    }

    public static boolean shouldGuardAccidentalBack(Activity activity) {
        if (activity == null) return false;
        boolean intercept = evaluateAccidentalExitBack(activity.getClass().getName(), System.currentTimeMillis());
        if (intercept) {
            try {
                Toast.makeText(activity,
                        WhatsAppI18n.t("Press Back again to leave screen", "Bấm Back lần nữa để rời màn hình"),
                        Toast.LENGTH_SHORT).show();
            } catch (Throwable ignored) {
            }
        }
        return intercept;
    }

    // -------------------------------------------------------------------------
    // 12. THERMAL_SCROLL_GOVERNOR — Thermal & battery smooth-scroll governor
    // -------------------------------------------------------------------------

    public static boolean isThermalScrollGovernorActive() {
        return WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.THERMAL_SCROLL_GOVERNOR);
    }

    /**
     * Returns recommended display refresh ceiling (Hz) given Android thermal status (0=NONE..4=CRITICAL),
     * battery percentage (0..100), and power-save mode. Returns 0 when uncapped / feature OFF.
     */
    public static int computeRecommendedRefreshCapHz(int thermalStatus, int batteryPct, boolean powerSave) {
        if (!isThermalScrollGovernorActive()) {
            return 0;
        }
        if (thermalStatus >= 3 || powerSave || (batteryPct >= 0 && batteryPct <= 15)) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.THERMAL_SCROLL_GOVERNOR.featureId);
            return 60;
        }
        if (thermalStatus >= 2 || (batteryPct >= 0 && batteryPct <= 25)) {
            WhatsAppHooks.recordHit(WhatsAppPatchFeature.THERMAL_SCROLL_GOVERNOR.featureId);
            return 90;
        }
        return 120;
    }

    public static float computeRecommendedFlingScale(int thermalStatus, int batteryPct, boolean powerSave) {
        if (!isThermalScrollGovernorActive()) {
            return 1.0f;
        }
        if (thermalStatus >= 3 || powerSave || (batteryPct >= 0 && batteryPct <= 15)) {
            return 0.75f;
        }
        if (thermalStatus >= 2) {
            return 0.88f;
        }
        return 1.0f;
    }

    public static int getLastThermalRefreshCapHz() {
        return lastThermalRefreshCapHz;
    }

    @SuppressWarnings("deprecation")
    public static void applyThermalScrollGovernor(Activity activity) {
        if (activity == null || !isThermalScrollGovernorActive()) return;
        try {
            PowerManager pm = (PowerManager) activity.getSystemService(Context.POWER_SERVICE);
            int thermal = 0;
            boolean powerSave = false;
            if (pm != null) {
                powerSave = pm.isPowerSaveMode();
                if (Build.VERSION.SDK_INT >= 29) {
                    thermal = pm.getCurrentThermalStatus();
                }
            }
            int batteryPct = 100;
            BatteryManager bm = (BatteryManager) activity.getSystemService(Context.BATTERY_SERVICE);
            if (bm != null) {
                int cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
                if (cap > 0 && cap <= 100) batteryPct = cap;
            }
            int capHz = computeRecommendedRefreshCapHz(thermal, batteryPct, powerSave);
            lastThermalRefreshCapHz = capHz;
            if (capHz > 0 && capHz < 120) {
                Window w = activity.getWindow();
                if (w != null) {
                    Display display = Build.VERSION.SDK_INT >= 30
                            ? activity.getDisplay()
                            : activity.getWindowManager().getDefaultDisplay();
                    if (display != null) {
                        Display.Mode[] modes = display.getSupportedModes();
                        Display.Mode cur = display.getMode();
                        Display.Mode best = null;
                        for (Display.Mode m : modes) {
                            if (m.getPhysicalWidth() == cur.getPhysicalWidth()
                                    && m.getPhysicalHeight() == cur.getPhysicalHeight()
                                    && m.getRefreshRate() <= capHz + 1f) {
                                if (best == null || m.getRefreshRate() > best.getRefreshRate()) {
                                    best = m;
                                }
                            }
                        }
                        WindowManager.LayoutParams lp = w.getAttributes();
                        if (best != null && lp != null && lp.preferredDisplayModeId != best.getModeId()) {
                            lp.preferredDisplayModeId = best.getModeId();
                            lp.preferredRefreshRate = best.getRefreshRate();
                            w.setAttributes(lp);
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    // -------------------------------------------------------------------------
    // Safe UI View Traversal (Channels Clutter, Meta AI Entry, Timestamps)
    // -------------------------------------------------------------------------

    private static void applyViewPasses(Activity activity) {
        if (activity instanceof WhatsAppSettingsActivity) return;
        boolean hideChannels = WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.HIDE_CHANNELS_CLUTTER);
        boolean hideMetaAi = WhatsAppSettings.isFeatureActive(WhatsAppPatchFeature.HIDE_META_AI_ENTRY);
        boolean hcTimestamps = isHighContrastTimestampsActive();
        if (!hideChannels && !hideMetaAi && !hcTimestamps) return;

        Window w = activity.getWindow();
        if (w == null) return;
        View decor = w.getDecorView();
        if (decor == null) return;
        boolean isDark = (activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        decor.post(() -> {
            try {
                traverseViews(decor, hideChannels, hideMetaAi, hcTimestamps, isDark, 0);
            } catch (Throwable ignored) {
            }
        });
    }

    private static void traverseViews(
            View v, boolean hideChannels, boolean hideMetaAi, boolean hcTimestamps, boolean isDark, int depth) {
        if (v == null || depth > 14) return;
        CharSequence cd = v.getContentDescription();
        if (cd != null) {
            String s = cd.toString();
            if (hideMetaAi && isMetaAiEntryText(s)) {
                v.setVisibility(View.GONE);
                return;
            }
            if (hideChannels && isChannelsPromoText(s)) {
                v.setVisibility(View.GONE);
                return;
            }
        }
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            CharSequence txt = tv.getText();
            if (txt != null && txt.length() > 0) {
                String str = txt.toString();
                if (hideMetaAi && isMetaAiEntryText(str)) {
                    tv.setVisibility(View.GONE);
                    return;
                }
                if (hideChannels && isChannelsPromoText(str)) {
                    tv.setVisibility(View.GONE);
                    return;
                }
                if (hcTimestamps && str.length() <= 10 && TIMESTAMP_TEXT_RE.matcher(str.trim()).matches()) {
                    int cur = tv.getCurrentTextColor();
                    int upgraded = resolveHighContrastTimestampColor(cur, isDark);
                    if (upgraded != cur) {
                        tv.setTextColor(upgraded);
                    }
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) v;
            int count = vg.getChildCount();
            for (int i = 0; i < count; i++) {
                traverseViews(vg.getChildAt(i), hideChannels, hideMetaAi, hcTimestamps, isDark, depth + 1);
            }
        }
    }
}
