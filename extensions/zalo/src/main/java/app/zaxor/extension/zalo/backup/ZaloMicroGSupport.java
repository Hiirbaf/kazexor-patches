/*
 * Derived from zeldrisho/morphe-patches (GPL-3.0):
 * extensions/zalo/src/main/java/com/zeldrisho/zalo/extension/ZaloMicroGSupport.java
 * Modified by K4Z3X0R on <2026-10-20>: simplified (no test seams, no refresh coalescing),
 * repackaged as app.zaxor.extension.zalo.backup.
 */

package app.zaxor.extension.zalo.backup;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import java.lang.ref.WeakReference;

import app.zaxor.extension.zalo.buglog.ZaxorLog;
import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.shared.Browser;
import app.zaxor.extension.zalo.shared.ZaloEnv;

public final class ZaloMicroGSupport {
    private static final String PACKAGE = "app.revanced.android.gms";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ZaloMicroGSupport() {}

    public static boolean checkGmsCore(Activity activity) {
        if (activity == null) return true;
        try {
            PackageInfo info = activity.getPackageManager().getPackageInfo(PACKAGE, 0);
            if (info.applicationInfo != null && info.applicationInfo.enabled) return true;
        } catch (PackageManager.NameNotFoundException missing) {
            ZaxorLog.i(Patch.DRIVE_BACKUP_VIA_MICROG, "ZaloMicroGSupport", "microG (" + PACKAGE + ") not installed");
        } catch (RuntimeException failure) {
            ZaxorLog.w(Patch.DRIVE_BACKUP_VIA_MICROG, "ZaloMicroGSupport", "microG lookup failed, assuming installed", failure);
            return true;
        }
        if (!activity.isFinishing() && !activity.isDestroyed()) {
            try {
                boolean vi = ZaloEnv.isVietnamese(Patch.DRIVE_BACKUP_VIA_MICROG, activity);
                new AlertDialog.Builder(activity)
                    .setTitle(vi ? "Cần cài đặt microG" : "microG required")
                    .setMessage(vi
                        ? "Sao lưu và khôi phục Google Drive cần microG-RE."
                        : "Google Drive backup and restore needs microG-RE.")
                    .setNegativeButton(vi ? "Hủy" : "Cancel", null)
                    .setPositiveButton(vi ? "Cài đặt" : "Install", (dialog, which) ->
                        Browser.open(activity, "https://morphe.software/microg", Patch.DRIVE_BACKUP_VIA_MICROG))
                    .show();
            } catch (RuntimeException failure) {
                ZaxorLog.w(Patch.DRIVE_BACKUP_VIA_MICROG, "ZaloMicroGSupport", "microG dialog failed", failure);
            }
        }
        return false;
    }

    /** Replaced at patch time with the exact (String)V refresh method intercepted in SyncGoogleAccountBaseView.onActivityResult. */
    static String refreshMethodName() {
        return "S6";
    }

    public static void scheduleAccountRefresh(Object view, String accountName) {
        if (view == null || accountName == null || accountName.isEmpty()) return;
        WeakReference<Object> reference = new WeakReference<>(view);
        MAIN.postDelayed(() -> {
            Object target = reference.get();
            if (target == null) return;
            String methodName = refreshMethodName();
            try {
                java.lang.reflect.Method refresh = target.getClass().getMethod(methodName, String.class);
                refresh.invoke(target, accountName);
            } catch (ReflectiveOperationException | RuntimeException failure) {
                ZaxorLog.w(Patch.DRIVE_BACKUP_VIA_MICROG, "ZaloMicroGSupport", "account list refresh unavailable (" + methodName + ")", failure);
            }
        }, 250);
    }
}