// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptInstallSource.java
// Java / Android API 26+ / Binder-level ActivityThread.sPackageManager install-source proxy
// Derived from ineednotitle/Proteus-Patches (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import android.content.pm.InstallSourceInfo;
import android.os.Build;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Wraps {@code ActivityThread.sPackageManager} so runtime installer lookups report the chosen
 * app store (default: {@code com.android.vending}). Fail-safe on hidden-API restricted builds.
 */
@SuppressWarnings("unused")
public final class ChatGptInstallSource {

    private static volatile String installerPackageName;

    private ChatGptInstallSource() {
    }

    public static void init(String installer) {
        if (installer == null || installer.isEmpty()) {
            return;
        }
        installerPackageName = installer;
        try {
            installProxy();
        } catch (Throwable t) {
            ChatGptLogger.warn("InstallSource", "Binder proxy unavailable; DEX layer active");
        }
    }

    private static void installProxy() throws Throwable {
        Class<?> activityThreadClass = Class.forName("android.app.ActivityThread");
        Method current = activityThreadClass.getDeclaredMethod("currentActivityThread");
        current.setAccessible(true);
        Object thread = current.invoke(null);
        if (thread == null) {
            return;
        }

        Field pmField = activityThreadClass.getDeclaredField("sPackageManager");
        pmField.setAccessible(true);
        final Object realPm = pmField.get(thread);
        if (realPm == null || Proxy.isProxyClass(realPm.getClass())) {
            return;
        }

        Class<?> iPm = Class.forName("android.content.pm.IPackageManager");
        Object proxyPm = Proxy.newProxyInstance(
                iPm.getClassLoader(),
                new Class<?>[]{iPm},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getInstallerPackageName".equals(name)) {
                        String spoofed = installerPackageName;
                        if (spoofed != null) {
                            return spoofed;
                        }
                    }
                    Object result;
                    try {
                        result = method.invoke(realPm, args);
                    } catch (InvocationTargetException e) {
                        throw e.getCause() != null ? e.getCause() : e;
                    }
                    if ("getInstallSourceInfo".equals(name)
                            && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                            && result instanceof InstallSourceInfo) {
                        spoofInfo((InstallSourceInfo) result);
                    }
                    return result;
                });
        pmField.set(thread, proxyPm);
        ChatGptLogger.info("InstallSource", "Binder proxy installed -> " + installerPackageName);
    }

    private static void spoofInfo(InstallSourceInfo info) {
        String installer = installerPackageName;
        if (info == null || installer == null) {
            return;
        }
        String[] fields = {
                "mInitiatingPackageName",
                "mInstallingPackageName",
                "mOriginatingPackageName",
        };
        for (String name : fields) {
            try {
                Field f = InstallSourceInfo.class.getDeclaredField(name);
                f.setAccessible(true);
                f.set(info, installer);
            } catch (Throwable ignored) {
            }
        }
    }
}
