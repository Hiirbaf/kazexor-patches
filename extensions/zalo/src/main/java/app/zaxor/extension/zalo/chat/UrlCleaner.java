package app.zaxor.extension.zalo.chat;

import android.content.Context;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.buglog.ZaxorLog;
import app.zaxor.extension.zalo.settings.ZaxorPrefs;
import app.zaxor.extension.zalo.shared.ZaloEnv;

/**
 * Strips tracking query parameters (UTM, fbclid, gclid, zarsrc, ttclid, igshid, si, etc.) from
 * HTTP/HTTPS links before opening them in Zalo's in-app browser or an external browser.
 * Pure Java string parser: preserves untouched query parameters and fragments verbatim.
 */
public final class UrlCleaner {
    private UrlCleaner() { }

    private static final String TAG = "UrlCleaner";

    private static final Set<String> TRACKING_PARAMS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        "fbclid", "gclid", "gbraid", "wbraid", "dclid", "yclid", "msclkid", "ttclid", "twclid",
        "li_fat_id", "igshid", "igsh", "si", "mc_cid", "mc_eid", "_hsenc", "_hsmi", "hsctatracking",
        "ref_src", "ref_url", "zarsrc", "zalo_ref", "spm", "scm", "_ga", "_gl", "mkt_tok",
        "vero_id", "oly_enc_id", "oly_anon_id", "s_cid", "icid", "zanpid", "epik", "scid",
        "irclickid", "wickedid", "rb_clickid", "utm"
    )));

    private static final String[] TRACKING_PREFIXES = {
        "utm_", "mtm_", "pk_", "hsa_"
    };

    public static boolean isEnabled(Context context) {
        return context == null || ZaxorPrefs.bool(context, ZaxorPrefs.CLEAN_TRACKING_URLS, true);
    }

    /** Hook entry point for smali / callers without an explicit Context. */
    public static String cleanIfEnabled(String url) {
        Context context = ZaloEnv.appContext(Patch.OPEN_LINKS_IN_EXTERNAL_BROWSER);
        return cleanIfEnabled(context, url);
    }

    public static String cleanIfEnabled(Context context, String url) {
        if (url == null || url.isEmpty() || !isEnabled(context)) return url;
        try {
            String cleaned = clean(url);
            if (!url.equals(cleaned)) {
                ZaxorLog.d(Patch.OPEN_LINKS_IN_EXTERNAL_BROWSER, TAG, "stripped tracking params");
            }
            return cleaned;
        } catch (RuntimeException failure) {
            ZaxorLog.swallowedOnce(Patch.OPEN_LINKS_IN_EXTERNAL_BROWSER, TAG, "url clean failed", failure);
            return url;
        }
    }

    /** Pure RFC-safe tracking parameter stripper (unit-tested directly). */
    public static String clean(String url) {
        if (url == null || url.isEmpty()) return url;
        String lower = url.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return url;

        int hashIdx = url.indexOf('#');
        String beforeHash = hashIdx >= 0 ? url.substring(0, hashIdx) : url;
        String fragment = hashIdx >= 0 ? url.substring(hashIdx) : "";

        int queryIdx = beforeHash.indexOf('?');
        if (queryIdx < 0 || queryIdx == beforeHash.length() - 1) return url;

        String base = beforeHash.substring(0, queryIdx);
        String query = beforeHash.substring(queryIdx + 1);
        if (query.isEmpty()) return url;

        String[] parts = query.split("&", -1);
        StringBuilder kept = new StringBuilder(query.length());
        boolean removedAny = false;
        for (String part : parts) {
            if (part.isEmpty()) continue;
            int eq = part.indexOf('=');
            String key = (eq >= 0 ? part.substring(0, eq) : part).toLowerCase(Locale.ROOT);
            if (isTrackingParam(key)) {
                removedAny = true;
                continue;
            }
            if (kept.length() > 0) kept.append('&');
            kept.append(part);
        }
        if (!removedAny) return url;
        if (kept.length() == 0) return base + fragment;
        return base + "?" + kept + fragment;
    }

    static boolean isTrackingParam(String lowerKey) {
        if (lowerKey == null || lowerKey.isEmpty()) return false;
        if (TRACKING_PARAMS.contains(lowerKey)) return true;
        for (String prefix : TRACKING_PREFIXES) {
            if (lowerKey.startsWith(prefix)) return true;
        }
        return false;
    }
}
