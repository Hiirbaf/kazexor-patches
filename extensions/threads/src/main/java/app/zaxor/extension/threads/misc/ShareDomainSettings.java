/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.misc;

import java.util.Locale;

import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.settings.SettingsStatus;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.settings.StringSetting;

/** Custom domain rewriting for shared Threads links (e.g. vxthreads.net, fixthreads.net, threads.net). */
public final class ShareDomainSettings {
    public static final String MODE_ORIGINAL = "original";
    public static final String MODE_THREADS_NET = "threads.net";
    public static final String MODE_VXTHREADS = "vxthreads.net";
    public static final String MODE_FIXTHREADS = "fixthreads.net";
    public static final String MODE_CUSTOM = "custom";

    public static final StringSetting SHARE_DOMAIN_MODE =
            new StringSetting("zaxor_threads_share_domain_mode", MODE_ORIGINAL, false);

    public static final StringSetting SHARE_DOMAIN_CUSTOM =
            new StringSetting("zaxor_threads_share_domain_custom", "", false);

    private ShareDomainSettings() {
    }

    /** Returns the sanitized target host, or null if domain rewriting is off or set to original. */
    public static String activeHost() {
        if (!SettingsStatus.customShareDomain() || !Utils.settingsReady() || !Settings.CUSTOM_SHARE_DOMAIN.get()) {
            return null;
        }
        String mode = SHARE_DOMAIN_MODE.get();
        if (mode == null || mode.isEmpty() || MODE_ORIGINAL.equals(mode)) return null;
        String candidate = MODE_CUSTOM.equals(mode) ? SHARE_DOMAIN_CUSTOM.get() : mode;
        return sanitizeHost(candidate);
    }

    public static String sanitizeHost(String raw) {
        if (raw == null) return null;
        String h = raw.trim().toLowerCase(Locale.ROOT);
        if (h.startsWith("https://")) h = h.substring(8);
        else if (h.startsWith("http://")) h = h.substring(7);
        int slash = h.indexOf('/');
        if (slash >= 0) h = h.substring(0, slash);
        while (h.endsWith(".")) h = h.substring(0, h.length() - 1);
        if (h.isEmpty() || h.length() > 128 || h.indexOf(' ') >= 0 || h.indexOf('@') >= 0 || h.indexOf('.') < 0) {
            return null;
        }
        for (int i = 0; i < h.length(); i++) {
            char c = h.charAt(i);
            boolean ok = (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '.';
            if (!ok) return null;
        }
        return h;
    }

    /** Rewrites threads.com / www.threads.com / threads.net / www.threads.net host to targetHost. */
    public static String rewriteThreadsHost(String url, String targetHost) {
        if (url == null || targetHost == null || targetHost.isEmpty()) return url;
        int colon = url.indexOf(':');
        if (colon <= 0) return url;
        String scheme = url.substring(0, colon).toLowerCase(Locale.ROOT);
        if (!"http".equals(scheme) && !"https".equals(scheme)) return url;
        if (!url.startsWith("//", colon + 1)) return url;
        int hostStart = colon + 3;
        int slash = url.indexOf('/', hostStart);
        int hostEnd = slash < 0 ? url.length() : slash;
        String currentHost = url.substring(hostStart, hostEnd).toLowerCase(Locale.ROOT);
        if (!"threads.com".equals(currentHost)
                && !"www.threads.com".equals(currentHost)
                && !"threads.net".equals(currentHost)
                && !"www.threads.net".equals(currentHost)) {
            return url;
        }
        return url.substring(0, hostStart) + targetHost + url.substring(hostEnd);
    }
}
