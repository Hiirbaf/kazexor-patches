// extensions/spotify/src/main/java/app/zaxor/extension/spotify/ui/SpotifyUrlCleaner.java
// Java / Android API 26+ / Dual-layer Spotify sharing & clipboard URL tracking sanitizer
// Combines best rules from spicetify/morphe-patches & pablobaro/pablobaro-morphe-patches (GPL-3.0).

package app.zaxor.extension.spotify.ui;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.zaxor.extension.spotify.SpotifySettings;

@SuppressWarnings("unused")
public final class SpotifyUrlCleaner {

    private static final Set<String> TRACKING_PARAMS = new HashSet<>(Arrays.asList(
            "si", "pi", "pt", "utm_source", "utm_medium", "utm_campaign", "utm_content",
            "utm_term", "utm_id", "fbclid", "gclid", "igshid", "nd", "dlsi"
    ));

    private static final Set<String> SPOTIFY_HOSTS = new HashSet<>(Arrays.asList(
            "open.spotify.com", "play.spotify.com", "spotify.com", "www.spotify.com"
    ));

    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s<>\"']+");

    private SpotifyUrlCleaner() {
    }

    /** Hooked on ShareResult constructor & ShareLink builder. */
    public static String onShareUrl(String url) {
        if (url == null || !SpotifySettings.isActive("sanitize_sharing_links")) {
            return url;
        }
        return sanitizeUrl(url);
    }

    /** Hooked on ClipData.newPlainText & Android Share Sheet message formatter. */
    public static String onShareText(String text) {
        if (text == null || !SpotifySettings.isActive("sanitize_sharing_links")) {
            return text;
        }
        return sanitizeText(text);
    }

    /** Direct 1-instruction control-flow-safe replacement for ClipData.newPlainText(label, text). */
    public static android.content.ClipData newPlainText(CharSequence label, CharSequence text) {
        CharSequence cleaned = text;
        if (text != null && SpotifySettings.isActive("sanitize_sharing_links")) {
            cleaned = sanitizeText(text.toString());
        }
        return android.content.ClipData.newPlainText(label, cleaned);
    }

    public static String sanitizeText(String text) {
        if (text == null || text.isEmpty()) return text;
        Matcher m = URL_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer(text.length());
        boolean changed = false;
        while (m.find()) {
            String orig = m.group();
            String cleaned = sanitizeUrl(orig);
            if (!orig.equals(cleaned)) changed = true;
            m.appendReplacement(sb, Matcher.quoteReplacement(cleaned));
        }
        if (!changed) return text;
        m.appendTail(sb);
        return sb.toString();
    }

    public static String sanitizeUrl(String url) {
        if (url == null || url.isEmpty()) return url;
        final URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException ignored) {
            return url;
        }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        String rawQuery = uri.getRawQuery();
        if (scheme == null || host == null || rawQuery == null) return url;
        if (!("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))) return url;
        if (!SPOTIFY_HOSTS.contains(host.toLowerCase(Locale.ROOT))) return url;

        StringBuilder kept = new StringBuilder();
        boolean changed = false;
        for (String part : rawQuery.split("&", -1)) {
            int eq = part.indexOf('=');
            String name = (eq < 0 ? part : part.substring(0, eq)).toLowerCase(Locale.ROOT);
            if (TRACKING_PARAMS.contains(name) || name.startsWith("utm_")) {
                changed = true;
            } else if (!part.isEmpty()) {
                if (kept.length() > 0) kept.append('&');
                kept.append(part);
            }
        }
        if (!changed) return url;
        int qStart = url.indexOf('?');
        if (qStart < 0) return url;
        int fragStart = url.indexOf('#', qStart);
        String prefix = url.substring(0, qStart);
        String suffix = fragStart < 0 ? "" : url.substring(fragStart);
        return kept.length() == 0 ? prefix + suffix : prefix + "?" + kept + suffix;
    }
}
