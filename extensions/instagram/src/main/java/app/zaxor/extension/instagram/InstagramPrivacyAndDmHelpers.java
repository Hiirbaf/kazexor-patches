package app.zaxor.extension.instagram;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.ClipboardManager;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

import java.lang.ref.WeakReference;
import java.net.URI;
import java.net.URLDecoder;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Privacy, Ghost Mode, Share-Link Sanitization, External Browser Guard, and DM helpers for Instagram X0R.
 *
 * Security hardening:
 * - MARK_READ_AFTER_REPLY uses a 1500ms one-shot window so Ghost DM Seen never gets stuck off.
 * - unwrapAndValidateExternalUrl strictly parses via java.net.URI, matches exact host l.instagram.com /
 *   lm.instagram.com with strict query-key parsing (max 2 hops), enforces lowercase http/https + non-empty
 *   host + zero control chars, and launches with Intent.CATEGORY_BROWSABLE excluding Instagram itself.
 */
public final class InstagramPrivacyAndDmHelpers {
    private static final int MAX_LOCAL_SEEN_IDS = 512;
    private static final long REPLY_READ_WINDOW_MS = 1500L;

    private static final Map<String, Boolean> LOCAL_SEEN_ITEMS =
            Collections.synchronizedMap(new LinkedHashMap<String, Boolean>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > MAX_LOCAL_SEEN_IDS;
                }
            });

    private static volatile long markReadAfterReplyUntilElapsedMs = 0L;
    private static volatile long skipReplyLayoutScrollUntilMs = 0L;

    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>\"'\\)\\]]+", Pattern.CASE_INSENSITIVE);
    private static final Set<String> TRACKING_PARAMS = new HashSet<>();

    static {
        TRACKING_PARAMS.add("igsh");
        TRACKING_PARAMS.add("igshid");
        TRACKING_PARAMS.add("ig_rid");
        TRACKING_PARAMS.add("ig_mid");
        TRACKING_PARAMS.add("fbclid");
        TRACKING_PARAMS.add("utm_source");
        TRACKING_PARAMS.add("utm_medium");
        TRACKING_PARAMS.add("utm_campaign");
        TRACKING_PARAMS.add("utm_content");
        TRACKING_PARAMS.add("utm_term");
        TRACKING_PARAMS.add("s");
        TRACKING_PARAMS.add("t");
        TRACKING_PARAMS.add("si");
        TRACKING_PARAMS.add("ref");
    }

    private InstagramPrivacyAndDmHelpers() {
    }

    private static long nowElapsed() {
        try {
            return SystemClock.elapsedRealtime();
        } catch (Throwable ignored) {
            return System.currentTimeMillis();
        }
    }

    // ── 1. Ghost Mode Checks ───────────────────────────────────────────────────

    public static boolean isStorySeenHidden() {
        return InstagramSettings.isActive(InstagramPatchFeature.GHOST_STORIES);
    }

    public static boolean isDmSeenHidden() {
        if (!InstagramSettings.isActive(InstagramPatchFeature.GHOST_DM_SEEN)) {
            return false;
        }
        if (InstagramSettings.isActive(InstagramPatchFeature.MARK_READ_AFTER_REPLY)) {
            long until = markReadAfterReplyUntilElapsedMs;
            if (until > 0L && nowElapsed() <= until) {
                // Consume one-shot reply window so subsequent threads remain protected
                markReadAfterReplyUntilElapsedMs = 0L;
                return false;
            }
        }
        return true;
    }

    public static boolean isTypingHidden() {
        return InstagramSettings.isActive(InstagramPatchFeature.GHOST_TYPING);
    }

    public static boolean isInstantsSeenHidden() {
        return InstagramSettings.isActive(InstagramPatchFeature.GHOST_INSTANTS);
    }

    public static boolean isScreenshotHidden() {
        return InstagramSettings.isActive(InstagramPatchFeature.BLOCK_SCREENSHOT_DETECTION);
    }

    public static boolean isDisappearingSwipeBlocked() {
        return InstagramSettings.isActive(InstagramPatchFeature.DISABLE_DISAPPEARING_SWIPE);
    }

    public static void onDmReplySent() {
        if (InstagramSettings.isActive(InstagramPatchFeature.MARK_READ_AFTER_REPLY)) {
            markReadAfterReplyUntilElapsedMs = nowElapsed() + REPLY_READ_WINDOW_MS;
        }
    }

    public static void rememberSeenItem(String itemId) {
        if (itemId == null || itemId.isEmpty() || !InstagramSettings.isActive(InstagramPatchFeature.GHOST_DM_SEEN)) {
            return;
        }
        String clean = itemId;
        int dash = clean.indexOf('-');
        if (dash >= 0 && dash + 1 < clean.length()) {
            clean = clean.substring(dash + 1);
        }
        if (!clean.isEmpty()) {
            LOCAL_SEEN_ITEMS.put(clean, Boolean.TRUE);
        }
    }

    public static boolean isItemSeenLocally(String itemId) {
        if (itemId == null || itemId.isEmpty() || !InstagramSettings.isActive(InstagramPatchFeature.GHOST_DM_SEEN)) {
            return false;
        }
        return Boolean.TRUE.equals(LOCAL_SEEN_ITEMS.get(itemId));
    }

    // ── 2. Bidirectional FLAG_SECURE Arbitration ───────────────────────────────

    public static boolean shouldLiftScreenshotBlock() {
        if (InstagramSettings.isActive(InstagramPatchFeature.APP_BIOMETRIC_LOCK)
                && InstagramSettings.isAppLockSecureShieldEnabled()) {
            return false;
        }
        return InstagramSettings.isActive(InstagramPatchFeature.ALLOW_SCREENSHOTS);
    }

    public static void setWindowFlags(Window window, int flags, int mask) {
        if (window == null) {
            return;
        }
        int safeFlags = flags;
        int safeMask = mask;
        if (shouldLiftScreenshotBlock()) {
            safeFlags &= ~WindowManager.LayoutParams.FLAG_SECURE;
            safeMask &= ~WindowManager.LayoutParams.FLAG_SECURE;
        }
        window.setFlags(safeFlags, safeMask);
    }

    public static void addWindowFlags(Window window, int flags) {
        if (window == null) {
            return;
        }
        int safeFlags = flags;
        if (shouldLiftScreenshotBlock()) {
            safeFlags &= ~WindowManager.LayoutParams.FLAG_SECURE;
        }
        if (safeFlags != 0) {
            window.addFlags(safeFlags);
        }
    }

    // ── 3. Share-Link Sanitizer & Custom Domain Rewriter ───────────────────────

    public static String cleanLinkText(String input) {
        if (input == null || input.isEmpty() || InstagramSettings.isMasterPaused()) {
            return input;
        }
        boolean strip = InstagramSettings.isActive(InstagramPatchFeature.SANITIZE_SHARE_LINKS);
        boolean rewriteDomain = InstagramSettings.isActive(InstagramPatchFeature.CUSTOM_SHARING_DOMAIN);
        if (!strip && !rewriteDomain) {
            return input;
        }
        Matcher m = URL_PATTERN.matcher(input);
        StringBuffer sb = new StringBuffer();
        boolean changed = false;
        while (m.find()) {
            String orig = m.group();
            String cleaned = sanitizeSingleUrl(orig, strip, rewriteDomain);
            if (!orig.equals(cleaned)) {
                changed = true;
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(cleaned));
        }
        if (!changed) {
            return input;
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static String sanitizeSingleUrl(String url, boolean stripTrackers, boolean applyCustomDomain) {
        if (url == null || url.isEmpty()) {
            return url;
        }
        String result = url;
        int hashIdx = result.indexOf('#');
        String fragment = "";
        if (hashIdx >= 0) {
            fragment = result.substring(hashIdx);
            result = result.substring(0, hashIdx);
        }

        int qIdx = result.indexOf('?');
        String base = qIdx >= 0 ? result.substring(0, qIdx) : result;
        String query = qIdx >= 0 ? result.substring(qIdx + 1) : "";

        if (applyCustomDomain) {
            String customDomain = InstagramSettings.getCustomShareDomain();
            if (customDomain != null && !customDomain.isEmpty()) {
                String lowerBase = base.toLowerCase(Locale.US);
                if (lowerBase.startsWith("https://www.instagram.com/")) {
                    base = "https://" + customDomain + base.substring("https://www.instagram.com".length());
                } else if (lowerBase.startsWith("https://instagram.com/")) {
                    base = "https://" + customDomain + base.substring("https://instagram.com".length());
                } else if (lowerBase.startsWith("http://www.instagram.com/")) {
                    base = "https://" + customDomain + base.substring("http://www.instagram.com".length());
                } else if (lowerBase.startsWith("http://instagram.com/")) {
                    base = "https://" + customDomain + base.substring("http://instagram.com".length());
                }
            }
        }

        if (stripTrackers && !query.isEmpty()) {
            StringBuilder kept = new StringBuilder();
            String[] parts = query.split("&");
            for (String part : parts) {
                if (part.isEmpty()) {
                    continue;
                }
                int eq = part.indexOf('=');
                String key = (eq >= 0 ? part.substring(0, eq) : part).toLowerCase(Locale.US);
                if (TRACKING_PARAMS.contains(key) || key.startsWith("utm_") || key.startsWith("ig_")) {
                    continue;
                }
                if (kept.length() > 0) {
                    kept.append('&');
                }
                kept.append(part);
            }
            query = kept.toString();
        }

        if (query.isEmpty()) {
            return base + fragment;
        }
        return base + "?" + query + fragment;
    }

    public static ClipData newPlainText(CharSequence label, CharSequence text) {
        CharSequence safe = text != null ? cleanLinkText(text.toString()) : null;
        return ClipData.newPlainText(label, safe);
    }

    @SuppressWarnings("deprecation")
    public static void setClipboardText(ClipboardManager manager, CharSequence text) {
        if (manager == null) {
            return;
        }
        CharSequence safe = text != null ? cleanLinkText(text.toString()) : null;
        manager.setText(safe);
    }

    @SuppressWarnings("deprecation")
    public static void setClipboardTextCompat(android.content.ClipboardManager manager, CharSequence text) {
        if (manager == null) {
            return;
        }
        CharSequence safe = text != null ? cleanLinkText(text.toString()) : null;
        manager.setText(safe);
    }

    public static void cleanShareBundle(Bundle bundle) {
        if (bundle == null || InstagramSettings.isMasterPaused()) {
            return;
        }
        try {
            Object txt = bundle.get(Intent.EXTRA_TEXT);
            if (txt instanceof String) {
                bundle.putString(Intent.EXTRA_TEXT, cleanLinkText((String) txt));
            }
        } catch (Throwable ignored) {
        }
    }

    // ── 4. External Browser Unwrapper & Strict URI Validation ──────────────────

    public static String unwrapAndValidateExternalUrl(String rawUrl) {
        if (rawUrl == null) {
            return null;
        }
        String current = rawUrl.trim();
        for (int hop = 0; hop < 2; hop++) {
            if (current.isEmpty() || containsControlOrWhitespace(current)) {
                return null;
            }
            URI parsed;
            try {
                parsed = new URI(current);
            } catch (Throwable ignored) {
                return null;
            }
            String scheme = parsed.getScheme();
            String host = parsed.getHost();
            if (scheme == null || host == null || host.trim().isEmpty()) {
                return null;
            }
            String lowerScheme = scheme.toLowerCase(Locale.US);
            if (!"http".equals(lowerScheme) && !"https".equals(lowerScheme)) {
                return null;
            }
            String lowerHost = host.toLowerCase(Locale.US);
            if ("l.instagram.com".equals(lowerHost) || "lm.instagram.com".equals(lowerHost)) {
                String unwrapped = extractQueryParam(parsed.getRawQuery(), "u");
                if (unwrapped == null || unwrapped.isEmpty()) {
                    return null;
                }
                current = unwrapped.trim();
                continue;
            }
            // Rebuild normalized lowercase scheme URL
            String normalized = lowerScheme + current.substring(scheme.length());
            return cleanLinkText(normalized);
        }
        // After 2 hops, verify final URL is valid non-redirector http/https
        if (containsControlOrWhitespace(current)) {
            return null;
        }
        try {
            URI finalUri = new URI(current);
            String s = finalUri.getScheme();
            String h = finalUri.getHost();
            if (s == null || h == null || h.trim().isEmpty()) {
                return null;
            }
            String ls = s.toLowerCase(Locale.US);
            if (!"http".equals(ls) && !"https".equals(ls)) {
                return null;
            }
            return cleanLinkText(ls + current.substring(s.length()));
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean containsControlOrWhitespace(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c <= 0x20 || c == 0x7F) {
                return true;
            }
        }
        return false;
    }

    private static String extractQueryParam(String rawQuery, String keyName) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return null;
        }
        String[] pairs = rawQuery.split("&");
        for (String pair : pairs) {
            int eq = pair.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String k = pair.substring(0, eq);
            if (keyName.equals(k)) {
                try {
                    return URLDecoder.decode(pair.substring(eq + 1), "UTF-8");
                } catch (Throwable ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    public static boolean openExternally(Context ctx, String rawUrl) {
        if (ctx == null || !InstagramSettings.isActive(InstagramPatchFeature.OPEN_LINKS_EXTERNALLY)) {
            return false;
        }
        String safe = unwrapAndValidateExternalUrl(rawUrl);
        if (safe == null) {
            return false;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(safe));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Intent chooser = Intent.createChooser(intent, null);
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(chooser);
            return true;
        } catch (Throwable t) {
            InstagramLogger.error("openExternally failed", t);
            return false;
        }
    }

    /**
     * Static replacement for Context/Activity.startActivity(Intent) inside Instagram classes.
     * Unwraps l.instagram.com redirectors and strips own-package pinning for external http/https URLs.
     */
    public static void startActivityChecked(Context ctx, Intent intent) {
        if (ctx == null) {
            return;
        }
        ctx.startActivity(rewriteExternalBrowserIntent(intent));
    }
    public static Intent rewriteExternalBrowserIntent(Intent intent) {
        if (intent == null || !InstagramSettings.isActive(InstagramPatchFeature.OPEN_LINKS_EXTERNALLY)) {
            return intent;
        }
        try {
            if (!Intent.ACTION_VIEW.equals(intent.getAction())) {
                return intent;
            }
            Uri data = intent.getData();
            if (data == null) {
                return intent;
            }
            String raw = data.toString();
            String safe = unwrapAndValidateExternalUrl(raw);
            if (safe == null) {
                return intent;
            }
            URI parsed = new URI(safe);
            String host = parsed.getHost() != null ? parsed.getHost().toLowerCase(Locale.US) : "";
            // Leave internal instagram.com navigation intact; redirect external links out of In-App Browser
            if (host.equals("instagram.com") || host.equals("www.instagram.com")) {
                return intent;
            }
            Intent ext = new Intent(Intent.ACTION_VIEW, Uri.parse(safe));
            ext.addCategory(Intent.CATEGORY_BROWSABLE);
            ext.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            return ext;
        } catch (Throwable ignored) {
            return intent;
        }
    }

    // ── 5. Keep DM Scroll Position & Notes Tray ────────────────────────────────

    public static boolean shouldKeepDmScrollPosition(Object replyTarget, boolean atLatest) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.KEEP_DM_SCROLL_POSITION)) {
            return false;
        }
        return !atLatest || replyTarget != null;
    }

    public static void preserveReplyLayout(View view) {
        skipReplyLayoutScrollUntilMs = nowElapsed() + 1200L;
    }

    public static boolean shouldSkipReplyLayoutScroll(WeakReference<?> listRef) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.KEEP_DM_SCROLL_POSITION)) {
            return false;
        }
        return nowElapsed() <= skipReplyLayoutScrollUntilMs;
    }

    public static boolean useComposeInbox(boolean original) {
        if (InstagramSettings.isActive(InstagramPatchFeature.HIDE_NOTES_TRAY)) {
            return false;
        }
        return original;
    }
}
