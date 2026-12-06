/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.system;

import java.net.Authenticator;
import java.net.PasswordAuthentication;

import app.zaxor.extension.threads.settings.FamilyNames;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.settings.SettingsStatus;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.diagnostics.HookStatus;

/**
 * App-scoped HTTP/HTTPS proxy configuration. Credentials are kept strictly in local SharedPreferences,
 * never exported in SettingsBackup JSON, and never written into logs or diagnostic reports.
 */
public final class ThreadsProxy {
    private ThreadsProxy() {
    }

    public static void applyFromSettings() {
        try {
            if (!SettingsStatus.perAppProxy() || !Utils.settingsReady()) return;
            HookStatus.invoked(FamilyNames.PER_APP_PROXY);
            if (!Settings.PER_APP_PROXY.get()) {
                clearProperties();
                return;
            }
            String host = sanitizeHost(ThreadsX0rSettings.PROXY_HOST.get());
            int port = parsePort(ThreadsX0rSettings.PROXY_PORT.get());
            if (host == null || port <= 0) {
                clearProperties();
                return;
            }
            String portStr = String.valueOf(port);
            System.setProperty("http.proxyHost", host);
            System.setProperty("http.proxyPort", portStr);
            System.setProperty("https.proxyHost", host);
            System.setProperty("https.proxyPort", portStr);

            final String user = ThreadsX0rSettings.PROXY_USER.get();
            final String pass = ThreadsX0rSettings.PROXY_PASS.get();
            if (user != null && !user.isEmpty()) {
                final char[] pwd = pass == null ? new char[0] : pass.toCharArray();
                Authenticator.setDefault(new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        if (getRequestorType() == RequestorType.PROXY) {
                            return new PasswordAuthentication(user, pwd);
                        }
                        return null;
                    }
                });
            } else {
                Authenticator.setDefault(null);
            }
            HookStatus.counted(FamilyNames.PER_APP_PROXY, "proxy configured");
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.PER_APP_PROXY, "proxy apply", t);
        }
    }

    private static void clearProperties() {
        System.clearProperty("http.proxyHost");
        System.clearProperty("http.proxyPort");
        System.clearProperty("https.proxyHost");
        System.clearProperty("https.proxyPort");
        Authenticator.setDefault(null);
    }

    public static String sanitizeHost(String raw) {
        if (raw == null) return null;
        String h = raw.trim();
        if (h.isEmpty() || h.length() > 253 || h.indexOf(' ') >= 0 || h.indexOf('\n') >= 0 || h.indexOf('\r') >= 0) {
            return null;
        }
        return h;
    }

    public static int parsePort(String raw) {
        if (raw == null || raw.trim().isEmpty()) return -1;
        try {
            int p = Integer.parseInt(raw.trim());
            return (p >= 1 && p <= 65535) ? p : -1;
        } catch (NumberFormatException ignored) {
            return -1;
        }
    }

    /** Redacted display string safe for UI summary (never includes password or username). */
    public static String safeEndpointSummary() {
        String host = sanitizeHost(ThreadsX0rSettings.PROXY_HOST.savedValue());
        int port = parsePort(ThreadsX0rSettings.PROXY_PORT.savedValue());
        if (host == null || port <= 0) return "";
        String user = ThreadsX0rSettings.PROXY_USER.savedValue();
        return host + ":" + port + (user != null && !user.isEmpty() ? " (auth)" : "");
    }
}
