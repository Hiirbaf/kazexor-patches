// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptSignatureSpoof.java
// Java / Android API 26+ / PackageInfo.CREATOR certificate spoofing proxy
// Derived from ineednotitle/Proteus-Patches & jkennethcarino/adobo (GPL-3.0). Modified 2026-12-06 by KazeXor.

package app.zaxor.extension.chatgpt;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.os.Build;
import android.os.Parcelable;
import android.util.Base64;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;

/**
 * Replaces {@code PackageInfo.CREATOR} with a proxy that restores the original OpenAI DER signing
 * certificate on unparceled {@link PackageInfo} instances for {@code com.openai.chatgpt}.
 */
@SuppressWarnings("unused")
public final class ChatGptSignatureSpoof {

    private static volatile boolean installed;

    private ChatGptSignatureSpoof() {
    }

    /** Placeholders rewritten by {@code spoofAppSignaturePatch} at patch time. */
    private static String targetPackage() {
        String pkg = "<zaxor-chatgpt-package>";
        return pkg;
    }

    private static String targetCertificateBase64() {
        String cert = "<zaxor-chatgpt-signature>";
        return cert;
    }

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            String certB64 = targetCertificateBase64();
            if (certB64 == null || certB64.isEmpty() || "<zaxor-chatgpt-signature>".equals(certB64)) {
                return;
            }
            byte[] der = Base64.decode(certB64, Base64.DEFAULT);
            if (der == null || der.length == 0) {
                return;
            }
            final Signature original = new Signature(toHex(der));
            String pkg = targetPackage();
            final String targetPkg = (pkg == null || pkg.isEmpty() || "<zaxor-chatgpt-package>".equals(pkg))
                    ? null : pkg;

            Field creatorField = PackageInfo.class.getField("CREATOR");
            creatorField.setAccessible(true);
            final Object realCreator = creatorField.get(null);
            if (realCreator == null || Proxy.isProxyClass(realCreator.getClass())) {
                return;
            }

            Object proxyCreator = Proxy.newProxyInstance(
                    ChatGptSignatureSpoof.class.getClassLoader(),
                    new Class<?>[]{Parcelable.Creator.class},
                    (proxy, method, args) -> {
                        Object result;
                        try {
                            result = method.invoke(realCreator, args);
                        } catch (InvocationTargetException e) {
                            throw e.getCause() != null ? e.getCause() : e;
                        }
                        if (result instanceof PackageInfo && "createFromParcel".equals(method.getName())) {
                            applySignature((PackageInfo) result, original, targetPkg);
                        }
                        return result;
                    });

            try {
                Field modifiers = Field.class.getDeclaredField("modifiers");
                modifiers.setAccessible(true);
                modifiers.setInt(creatorField, creatorField.getModifiers() & ~Modifier.FINAL);
            } catch (Throwable ignored) {
            }
            creatorField.set(null, proxyCreator);
            ChatGptLogger.info("Signature", "PackageInfo.CREATOR proxy active");
        } catch (Throwable t) {
            ChatGptLogger.error("Signature", "Proxy install skipped", t);
        }
    }

    @SuppressWarnings("deprecation")
    private static void applySignature(PackageInfo info, Signature original, String targetPkg) {
        if (info == null) {
            return;
        }
        Context appCtx = ChatGptSettings.getAppContext();
        String runtimePkg = appCtx != null ? appCtx.getPackageName() : null;
        boolean matchesTarget = (targetPkg == null || targetPkg.equals(info.packageName))
                || (runtimePkg != null && runtimePkg.equals(info.packageName));
        if (!matchesTarget) {
            return;
        }
        Signature[] spoofed = new Signature[]{original};
        try {
            Field sigs = PackageInfo.class.getField("signatures");
            sigs.setAccessible(true);
            sigs.set(info, spoofed);
        } catch (Throwable ignored) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && info.signingInfo != null) {
            spoofSigningInfo(info.signingInfo, spoofed);
        }
    }

    private static void spoofSigningInfo(SigningInfo signingInfo, Signature[] spoofed) {
        try {
            Field detailsField = SigningInfo.class.getDeclaredField("mSigningDetails");
            detailsField.setAccessible(true);
            Object details = detailsField.get(signingInfo);
            if (details == null) {
                return;
            }
            for (String fieldName : new String[]{"signatures", "mSignatures", "pastSigningCertificates", "mPastSigningCertificates"}) {
                try {
                    Field f = details.getClass().getDeclaredField(fieldName);
                    if (f.getType() == Signature[].class) {
                        f.setAccessible(true);
                        if (f.get(details) != null || fieldName.endsWith("ignatures")) {
                            f.set(details, spoofed);
                        }
                    }
                } catch (NoSuchFieldException ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    static String toHex(byte[] bytes) {
        char[] hex = new char[bytes.length * 2];
        char[] digits = "0123456789abcdef".toCharArray();
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            hex[i * 2] = digits[v >>> 4];
            hex[i * 2 + 1] = digits[v & 0x0F];
        }
        return new String(hex);
    }
}
