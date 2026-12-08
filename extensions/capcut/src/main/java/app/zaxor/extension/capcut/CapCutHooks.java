// extensions/capcut/src/main/java/app/zaxor/extension/capcut/CapCutHooks.java
// Java / Android API 26+ / Static DEX hook bridge for CapCut X0R runtime-toggleable patches

package app.zaxor.extension.capcut;

import java.util.Locale;

@SuppressWarnings("unused")
public final class CapCutHooks {
    private CapCutHooks() { }

    public static boolean shouldBlockTelemetry() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.BLOCK_TELEMETRY_TRACKERS);
        if (active) CapCutLogger.recordHit("block_telemetry_trackers");
        return active;
    }

    public static boolean shouldAllowFunctionalHost(String host) {
        if (host == null || host.isEmpty()) return false;
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.ALLOW_FUNCTIONAL_HOSTS)) return false;
        String lower = host.toLowerCase(Locale.ROOT);
        if (lower.startsWith("mon.") || lower.startsWith("mon-")
                || lower.startsWith("log.") || lower.startsWith("log-") || lower.startsWith("log16-")
                || lower.startsWith("applog.") || lower.startsWith("applog-")
                || lower.contains(".applog.")) {
            return false;
        }
        boolean ok = lower.endsWith(".capcutapi.com") || lower.equals("capcutapi.com")
                || lower.endsWith(".capcut.com") || lower.equals("capcut.com")
                || lower.endsWith(".capcutstatic.com") || lower.equals("capcutstatic.com")
                || lower.endsWith(".ibyteimg.com") || lower.equals("ibyteimg.com")
                || lower.endsWith(".ibytedtos.com") || lower.equals("ibytedtos.com")
                || lower.endsWith(".byteeffecttos-g.com") || lower.equals("byteeffecttos-g.com")
                || lower.endsWith(".bytegecko-i18n.com") || lower.equals("bytegecko-i18n.com")
                || lower.endsWith(".tiktokcdn-us.com") || lower.equals("tiktokcdn-us.com")
                || lower.endsWith(".tiktokcdn.com") || lower.equals("tiktokcdn.com")
                || lower.endsWith(".tiktokcdn-eu.com") || lower.equals("tiktokcdn-eu.com");
        if (ok) CapCutLogger.recordHit("allow_functional_hosts");
        return ok;
    }

    public static boolean shouldHideVpnProxy() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.VPN_PROXY_COMPATIBILITY);
        if (active) CapCutLogger.recordHit("vpn_proxy_compatibility");
        return active;
    }

    public static boolean shouldSuppressLoginNags() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.SUPPRESS_LOGIN_NAGS);
        if (active) CapCutLogger.recordHit("suppress_login_nags");
        return active;
    }

    public static boolean shouldHideStartupSplashAds() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.HIDE_STARTUP_SPLASH_ADS);
        if (active) CapCutLogger.recordHit("hide_startup_splash_ads");
        return active;
    }

    public static boolean shouldSuppressForcedUpdate() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.SUPPRESS_FORCED_UPDATE_POPUPS);
        if (active) CapCutLogger.recordHit("suppress_forced_update_popups");
        return active;
    }

    public static boolean shouldDisableHaptics() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.DISABLE_HAPTICS);
        if (active) CapCutLogger.recordHit("disable_haptics");
        return active;
    }

    public static boolean shouldSanitizeLinks() {
        return CapCutSettings.isFeatureActive(CapCutPatchFeature.SANITIZE_SHARED_LINKS);
    }

    public static boolean shouldCleanHomeBadges() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.CLEAN_HOME_BADGES);
        if (active) CapCutLogger.recordHit("clean_home_badges");
        return active;
    }

    public static boolean shouldForceDefaultEditTab() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.DEFAULT_STARTUP_EDIT_TAB);
        if (active) CapCutLogger.recordHit("default_startup_edit_tab");
        return active;
    }
}
