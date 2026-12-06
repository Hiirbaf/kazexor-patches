// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptMicroG.java
// Java / Android API 26+ / MicroG-RE Play Services availability resolver
// Portions derived from nguoimegame/ApkPatches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;

/**
 * Replaces Google Play services signature verification in {@code isGooglePlayServicesAvailable}
 * with an accurate MicroG-RE package availability check so re-signed ChatGPT can bind to
 * {@code app.revanced.android.gms} without throwing {@code SERVICE_INVALID}.
 */
@SuppressWarnings("unused")
public final class ChatGptMicroG {

    private static final String MICROG_PACKAGE = "app.revanced.android.gms";
    private static final int SUCCESS = 0;
    private static final int SERVICE_MISSING = 1;
    private static final int SERVICE_DISABLED = 3;

    private ChatGptMicroG() {
    }

    public static int availability(Context context) {
        if (context == null) {
            return SERVICE_MISSING;
        }
        try {
            ApplicationInfo info = context.getPackageManager().getApplicationInfo(MICROG_PACKAGE, 0);
            int status = info.enabled ? SUCCESS : SERVICE_DISABLED;
            ChatGptLogger.info("MicroG", "availability(" + MICROG_PACKAGE + ")=" + status);
            return status;
        } catch (PackageManager.NameNotFoundException missing) {
            return SERVICE_MISSING;
        } catch (Throwable t) {
            ChatGptLogger.warn("MicroG", "availability check failed: " + t.getMessage());
            return SERVICE_MISSING;
        }
    }
}
