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
        String lower = host.trim().toLowerCase(Locale.ROOT);
        if (lower.startsWith("mon.") || lower.startsWith("log.") || lower.startsWith("rtlog.")
                || lower.startsWith("mcs.") || lower.startsWith("analytics.")
                || lower.contains("telemetry") || lower.contains("applog")) {
            return false;
        }
        boolean ok = matchesDomain(lower, "capcutapi.com")
                || matchesDomain(lower, "capcut.com")
                || matchesDomain(lower, "ibyteimg.com")
                || matchesDomain(lower, "byteimg.com")
                || matchesDomain(lower, "ibytedtos.com")
                || matchesDomain(lower, "bytegecko.com")
                || matchesDomain(lower, "bytegecko-i18n.com")
                || matchesDomain(lower, "tiktokcdn-us.com")
                || matchesDomain(lower, "tiktokcdn.com")
                || matchesDomain(lower, "tiktokv.com")
                || matchesDomain(lower, "byteoversea.com");
        if (ok) CapCutLogger.recordHit("allow_functional_hosts");
        return ok;
    }

    private static boolean matchesDomain(String host, String rootDomain) {
        return host.equals(rootDomain) || host.endsWith("." + rootDomain);
    }

    public static String resolveEffectPlatform(String original) {
        if (CapCutSettings.isFeatureActive(CapCutPatchFeature.FIX_EFFECTS_FILTERS_LOADING)) {
            CapCutLogger.recordHit(CapCutPatchFeature.FIX_EFFECTS_FILTERS_LOADING.id);
            return "windows";
        }
        return original;
    }

    public static String resolveEffectDeviceId(String original) {
        if (CapCutSettings.isFeatureActive(CapCutPatchFeature.FIX_EFFECTS_FILTERS_LOADING)) {
            CapCutLogger.recordHit(CapCutPatchFeature.FIX_EFFECTS_FILTERS_LOADING.id);
            return "0";
        }
        return original;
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

    public static boolean shouldRestoreSigningCertificate() {
        boolean active = CapCutSignature.shouldRestoreSignature();
        if (active) CapCutLogger.recordHit(CapCutPatchFeature.RESTORE_SIGNING_CERTIFICATE.id);
        return active;
    }

    public static boolean shouldMarkSensitiveClipboard() {
        boolean active = CapCutSettings.isFeatureActive(CapCutPatchFeature.STRICT_PRIVACY_CLIPBOARD);
        if (active) CapCutLogger.recordHit(CapCutPatchFeature.STRICT_PRIVACY_CLIPBOARD.id);
        return active;
    }
}
