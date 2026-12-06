package app.zaxor.extension.maps;

import android.content.Context;
import android.content.pm.PackageManager;

/**
 * Shims PackageManager.getInstallerPackageName(String) so sideloaded/re-signed Maps
 * reports "com.android.vending" (Google Play Store) for its own package when enabled.
 */
public final class MapsInstallerSpoof {
    public static final String PLAY_STORE_PACKAGE = "com.android.vending";

    private MapsInstallerSpoof() {}

    public static String getInstallerPackageName(PackageManager pm, String packageName) {
        if (shouldSpoof(packageName)) {
            ZaxorMapsPrefs.recordHit("installer.spoofed");
            return PLAY_STORE_PACKAGE;
        }
        if (pm == null || packageName == null) return null;
        try {
            return pm.getInstallerPackageName(packageName);
        } catch (Throwable ignored) {
            return null;
        }
    }

    static boolean shouldSpoof(String packageName) {
        if (!ZaxorMapsPrefs.installerSpoofPatched() || ZaxorMapsPrefs.isMasterPaused() || !ZaxorMapsPrefs.SPOOF_INSTALLER) {
            return false;
        }
        if (packageName == null || packageName.isEmpty()) return false;
        Context app = ZaxorMapsPrefs.getAppContext();
        String ownPkg = app != null ? app.getPackageName() : null;
        return shouldSpoofForPackage(packageName, ownPkg);
    }

    /** Pure-Java helper for unit tests: only spoof Maps' own package, never arbitrary third-party packages. */
    static boolean shouldSpoofForPackage(String requestedPkg, String ownPkg) {
        if (requestedPkg == null || requestedPkg.isEmpty()) return false;
        if (ownPkg != null && !ownPkg.isEmpty()) {
            return ownPkg.equals(requestedPkg) || "com.google.android.apps.maps".equals(requestedPkg);
        }
        return requestedPkg.startsWith("app.zaxor.android.apps.maps")
                || "com.google.android.apps.maps".equals(requestedPkg);
    }
}
