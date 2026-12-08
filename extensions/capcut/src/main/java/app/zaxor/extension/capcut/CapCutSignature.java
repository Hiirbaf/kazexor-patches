// extensions/capcut/src/main/java/app/zaxor/extension/capcut/CapCutSignature.java
// Java / Android API 26+ / Pure non-root own-package official CapCut signature restoration & clone deeplink scoping
// Zero hidden-API bypass, zero reflection, strictly UID-scoped to own package.

package app.zaxor.extension.capcut;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.content.pm.VersionedPackage;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.WeakHashMap;

@SuppressWarnings("unused")
public final class CapCutSignature {

    /**
     * Verified official CapCut signing certificate (DER Base64, CN=lemon, O=bytedance).
     * SHA-256: 6f33fd446f6e83a767d4fff9c19cecf76059814ea6a7ea71df1d0def2d75db31
     * Verified cryptographically against stock com.lemon.lvoverseas 20.5.0 (versionCode 20501600).
     */
    public static final String OFFICIAL_CERT_BASE64 =
            "MIIC5zCCAc+gAwIBAgIEGucrjDANBgkqhkiG9w0BAQsFADAkMRIwEAYDVQQKEwlieXRlZGFuY2Ux"
                    + "DjAMBgNVBAMTBWxlbW9uMB4XDTE5MDUwNzEyMzUyOFoXDTQ0MDQzMDEyMzUyOFowJDESMBAGA1UE"
                    + "ChMJYnl0ZWRhbmNlMQ4wDAYDVQQDEwVsZW1vbjCCASIwDQYJKoZIhvcNAQEBBQADggEPADCCAQoC"
                    + "ggEBAJCIJ30nX2SHJMxMBXaRSVDV/OpCogn/0csnoNnbrjOETxs8eJkra6KtyvYQErO4RD6Wil7q"
                    + "ZJfIAzIf6oZE6zJHeZRUSoKX03SaBNzf9uYK7xnRcdnhOaveVrCW2eFtAxPu0Gk306fvMkg1yCDt"
                    + "141ZfFkCXrVBq7c1PFwmBuOfb9nJxDnNgoqxGA2/Gz+JnVKSeyNqP25Bhrgr2SXdFBf2XU78J0Rf"
                    + "fhRLMRREE8d6RFgacR7YfLixaDJ/UHKxoYV2qcyzzzeLatesiO29xpW73dnuj2oJ2ibWad0wpM5G"
                    + "MQEYresXnKVI3YKqxkMU47gEAgh4K4nj86KaKK8H19MCAwEAAaMhMB8wHQYDVR0OBBYEFOXc8LnQ"
                    + "Aa6zT+eveTV5ow0f9mXkMA0GCSqGSIb3DQEBCwUAA4IBAQBSW3CmnqDAJpafqZj4FnVa16yE1sED"
                    + "uVFIKLAyF2s0nbArv9W4ImD4DySi509xd3H3Kvz60OHWlmaCqb0wjv1fpTLDWN+1GBjTai/sy+tX"
                    + "0EviFWsFWs60PldNtz/VxmPFfDCSIFCEQRhLriCPD1MD+BiFO217d4vBDfcJEQPpLZK7/8jTxuTc"
                    + "zq5eLe1DRS0GZy9SwL9T997rftrLkIe0jLLQwUphIQe8dXJmXwIzY5qNTb2hLzrq/z0TUAvd09v0"
                    + "ZVvAjgoiwWWjZxr0i7C6y9tU/dDgf2C2BfGeTIyXyZXlcm+rb+vSAadjuoDHQT+/04mKef2GRRgL"
                    + "0oED2W7R";

    public static final String OFFICIAL_CERT_SHA256 =
            "6f33fd446f6e83a767d4fff9c19cecf76059814ea6a7ea71df1d0def2d75db31";

    public static final String OFFICIAL_CERT_SHA256_COLON =
            "6F:33:FD:44:6F:6E:83:A7:67:D4:FF:F9:C1:9C:EC:F7:60:59:81:4E:A6:A7:EA:71:DF:1D:0D:EF:2D:75:DB:31";

    private static final String UNSAFE_PKG_MODAL_TOKEN = "image_lynx_global_unsafe_pkg_modal";

    private static final Set<String> INTERNAL_CAPCUT_SCHEMES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "capcut",
            "capcut1380",
            "capcut1760",
            "snssdk2515",
            "snssdk3006",
            "pipohybridsdk3006",
            "com.lemon.lvoverseas"
    )));

    private static volatile String ownPackageName = null;
    private static volatile Signature cachedOfficialSignature;

    private CapCutSignature() { }

    public static void init(Context context) {
        if (context == null) return;
        String pkg = context.getPackageName();
        if (pkg != null && !pkg.isEmpty()) {
            ownPackageName = pkg;
        }
    }

    static void setOwnPackageNameForTests(String pkg) {
        ownPackageName = pkg;
    }

    private static byte[] decodeBase64Compat(String b64) {
        try {
            byte[] out = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
            if (out != null && out.length > 0) return out;
        } catch (Throwable ignored) { }
        return java.util.Base64.getDecoder().decode(b64);
    }

    public static Signature getOfficialSignature() {
        Signature sig = cachedOfficialSignature;
        if (sig == null) {
            byte[] der = decodeBase64Compat(OFFICIAL_CERT_BASE64);
            sig = new Signature(der);
            cachedOfficialSignature = sig;
        }
        return sig;
    }

    public static boolean isOwnPackageInfo(PackageInfo info) {
        if (info == null) return false;
        ApplicationInfo ai = info.applicationInfo;
        if (ai != null && ai.uid > 0) {
            // Strict UID check: never fall through on UID mismatch (prevents cross-package spoofing on clones).
            return ai.uid == Process.myUid();
        }
        String pkg = ownPackageName;
        return pkg != null && !pkg.isEmpty() && pkg.equals(info.packageName);
    }

    /**
     * Early ContentProvider / initializer signature checks run before Application.onCreate() initializes
     * SharedPreferences, so pre-bootstrap queries default to restoring own signature when patched.
     */
    public static boolean shouldRestoreSignature() {
        if (CapCutSettings.getAppContext() == null) {
            return true;
        }
        return CapCutSettings.isFeatureActive(CapCutPatchFeature.RESTORE_SIGNING_CERTIFICATE);
    }

    public static boolean shouldScopeCloneDeeplinks() {
        return CapCutSettings.isFeatureActive(CapCutPatchFeature.SCOPE_CLONE_DEEPLINKS);
    }

    // --- Zero-insert call-site wrappers for PackageManager.getPackageInfo(...) ---

    @SuppressWarnings("deprecation")
    public static PackageInfo getPackageInfo(PackageManager pm, String packageName, int flags)
            throws PackageManager.NameNotFoundException {
        return restoreOwnPackageInfo(pm.getPackageInfo(packageName, flags));
    }

    public static PackageInfo getPackageInfo(
            PackageManager pm, String packageName, PackageManager.PackageInfoFlags flags)
            throws PackageManager.NameNotFoundException {
        if (Build.VERSION.SDK_INT >= 33) {
            return restoreOwnPackageInfo(Api33Pm.getPackageInfo(pm, packageName, flags));
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    public static PackageInfo getPackageInfo(PackageManager pm, VersionedPackage versionedPackage, int flags)
            throws PackageManager.NameNotFoundException {
        return restoreOwnPackageInfo(pm.getPackageInfo(versionedPackage, flags));
    }

    public static PackageInfo getPackageInfo(
            PackageManager pm, VersionedPackage versionedPackage, PackageManager.PackageInfoFlags flags)
            throws PackageManager.NameNotFoundException {
        if (Build.VERSION.SDK_INT >= 33) {
            return restoreOwnPackageInfo(Api33Pm.getPackageInfo(pm, versionedPackage, flags));
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    public static PackageInfo restoreOwnPackageInfo(PackageInfo info) {
        if (info == null) return null;
        try {
            if (isOwnPackageInfo(info)) {
                if (Build.VERSION.SDK_INT >= 28) {
                    Api28Signing.trackOwnSigningInfo(info);
                }
                if (shouldRestoreSignature() && info.signatures != null && info.signatures.length > 0) {
                    info.signatures = new Signature[] { getOfficialSignature() };
                    CapCutLogger.recordHit(CapCutPatchFeature.RESTORE_SIGNING_CERTIFICATE.id);
                }
            }
        } catch (Throwable ignored) { }
        return info;
    }

    public static Signature[] getApkContentsSigners(SigningInfo signingInfo) {
        if (signingInfo == null || Build.VERSION.SDK_INT < 28) return null;
        Signature[] original = Api28Signing.getApkContentsSigners(signingInfo);
        return restoreOwnSigningInfoSigners(signingInfo, original);
    }

    public static Signature[] getSigningCertificateHistory(SigningInfo signingInfo) {
        if (signingInfo == null || Build.VERSION.SDK_INT < 28) return null;
        Signature[] original = Api28Signing.getSigningCertificateHistory(signingInfo);
        return restoreOwnSigningInfoSigners(signingInfo, original);
    }

    public static Signature[] restoreOwnSigningInfoSigners(SigningInfo signingInfo, Signature[] original) {
        if (original == null || original.length == 0) return original;
        try {
            if (Build.VERSION.SDK_INT >= 28 && Api28Signing.isTrackedOwn(signingInfo) && shouldRestoreSignature()) {
                CapCutLogger.recordHit(CapCutPatchFeature.RESTORE_SIGNING_CERTIFICATE.id);
                return new Signature[] { getOfficialSignature() };
            }
        } catch (Throwable ignored) { }
        return original;
    }

    /** Replaces AppUtils own-cert SHA-256 lookup with verified official ByteDance colon-separated SHA-256. */
    public static String getOfficialSha256Colon(String fallback) {
        if (shouldRestoreSignature()) {
            CapCutLogger.recordHit(CapCutPatchFeature.RESTORE_SIGNING_CERTIFICATE.id);
            return OFFICIAL_CERT_SHA256_COLON;
        }
        return fallback;
    }

    /** Suppresses ONLY the repackage self-check Lynx schema when restore_signing_certificate is active. */
    public static String filterUnsafePkgSchema(String schema) {
        if (schema != null && schema.contains(UNSAFE_PKG_MODAL_TOKEN) && shouldRestoreSignature()) {
            CapCutLogger.recordHit(CapCutPatchFeature.RESTORE_SIGNING_CERTIFICATE.id);
            return "";
        }
        return schema;
    }

    public static boolean isUnsafePkgUriString(String raw) {
        return raw != null && raw.contains(UNSAFE_PKG_MODAL_TOKEN);
    }

    public static boolean isInternalCapCutScheme(String scheme) {
        return scheme != null && INTERNAL_CAPCUT_SCHEMES.contains(scheme.toLowerCase(Locale.ROOT));
    }

    public static boolean isUnsafePkgIntent(Intent intent) {
        if (intent == null) return false;
        try {
            String ds = intent.getDataString();
            if (isUnsafePkgUriString(ds)) return true;
            Bundle extras = intent.getExtras();
            if (extras != null) {
                for (String key : extras.keySet()) {
                    Object val = extras.get(key);
                    if (val instanceof CharSequence && isUnsafePkgUriString(val.toString())) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) { }
        return false;
    }

    /**
     * Inspects outgoing CapCut Activity intents:
     * 1) Returns false to skip launching ONLY the self-signature unsafe_pkg_modal screen.
     * 2) Scopes unpackaged internal capcut:// schemes to own package so side-by-side clones never pop ResolverActivity.
     */
    public static boolean prepareOutgoingIntent(Context ctx, Intent intent) {
        if (intent == null) return true;
        if (shouldRestoreSignature() && isUnsafePkgIntent(intent)) {
            CapCutLogger.recordHit(CapCutPatchFeature.RESTORE_SIGNING_CERTIFICATE.id);
            return false;
        }
        if (ctx != null && shouldScopeCloneDeeplinks()) {
            try {
                if (intent.getComponent() == null && intent.getPackage() == null) {
                    Uri data = intent.getData();
                    if (data != null && isInternalCapCutScheme(data.getScheme())) {
                        String pkg = ctx.getPackageName();
                        if (pkg != null && !pkg.isEmpty()) {
                            intent.setPackage(pkg);
                            PackageManager pm = ctx.getPackageManager();
                            if (pm != null && intent.resolveActivity(pm) == null) {
                                intent.setPackage(null);
                            } else {
                                CapCutLogger.recordHit(CapCutPatchFeature.SCOPE_CLONE_DEEPLINKS.id);
                            }
                        }
                    }
                }
            } catch (Throwable ignored) { }
        }
        return true;
    }

    /** Safety net on Activity creation/newIntent if unsafe_pkg_modal arrived via an internal router path. */
    public static void handleIncomingActivityIntent(Activity activity, Intent intent) {
        if (activity == null || intent == null) return;
        if (!shouldRestoreSignature() || !isUnsafePkgIntent(intent)) return;
        CapCutLogger.recordHit(CapCutPatchFeature.RESTORE_SIGNING_CERTIFICATE.id);
        try {
            intent.setData(null);
            Bundle extras = intent.getExtras();
            if (extras != null) {
                for (String key : new HashSet<>(extras.keySet())) {
                    Object val = extras.get(key);
                    if (val instanceof CharSequence && isUnsafePkgUriString(val.toString())) {
                        intent.removeExtra(key);
                    }
                }
            }
            if (!CapCutWindowController.isMainActivity(activity) && !activity.isFinishing()) {
                activity.finish();
            }
        } catch (Throwable ignored) { }
    }

    // --- Zero-insert call-site wrappers for Context.startActivity / Activity.startActivityForResult ---

    public static void startActivity(Context ctx, Intent intent) {
        if (ctx == null) return;
        if (!prepareOutgoingIntent(ctx, intent)) return;
        ctx.startActivity(intent);
    }

    public static void startActivity(Context ctx, Intent intent, Bundle options) {
        if (ctx == null) return;
        if (!prepareOutgoingIntent(ctx, intent)) return;
        ctx.startActivity(intent, options);
    }

    public static void startActivityForResult(Activity activity, Intent intent, int requestCode) {
        if (activity == null) return;
        if (!prepareOutgoingIntent(activity, intent)) return;
        activity.startActivityForResult(intent, requestCode);
    }

    public static void startActivityForResult(Activity activity, Intent intent, int requestCode, Bundle options) {
        if (activity == null) return;
        if (!prepareOutgoingIntent(activity, intent)) return;
        activity.startActivityForResult(intent, requestCode, options);
    }

    // --- Outlined API 28 / API 33 helpers for clean ART verification on API 26-36 ---

    private static final class Api28Signing {
        private static final Set<SigningInfo> OWN_SIGNING_INFOS =
                Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

        static void trackOwnSigningInfo(PackageInfo info) {
            SigningInfo si = info.signingInfo;
            if (si != null) {
                OWN_SIGNING_INFOS.add(si);
            }
        }

        static boolean isTrackedOwn(SigningInfo si) {
            return si != null && OWN_SIGNING_INFOS.contains(si);
        }

        static Signature[] getApkContentsSigners(SigningInfo si) {
            return si.getApkContentsSigners();
        }

        static Signature[] getSigningCertificateHistory(SigningInfo si) {
            return si.getSigningCertificateHistory();
        }
    }

    private static final class Api33Pm {
        static PackageInfo getPackageInfo(PackageManager pm, String pkg, PackageManager.PackageInfoFlags flags)
                throws PackageManager.NameNotFoundException {
            return pm.getPackageInfo(pkg, flags);
        }

        static PackageInfo getPackageInfo(PackageManager pm, VersionedPackage vp, PackageManager.PackageInfoFlags flags)
                throws PackageManager.NameNotFoundException {
            return pm.getPackageInfo(vp, flags);
        }
    }
}
