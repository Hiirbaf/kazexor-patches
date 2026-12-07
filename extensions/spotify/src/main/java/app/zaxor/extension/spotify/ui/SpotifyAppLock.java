// extensions/spotify/src/main/java/app/zaxor/extension/spotify/ui/SpotifyAppLock.java
// Java / Android API 26+ / BiometricPrompt / PIN App Lock & FLAG_SECURE Recents Privacy Shield

package app.zaxor.extension.spotify.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.content.Context;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Toast;

import java.security.MessageDigest;

import app.zaxor.extension.spotify.SpotifyI18n;
import app.zaxor.extension.spotify.SpotifyLogger;
import app.zaxor.extension.spotify.SpotifySettings;
import app.zaxor.extension.spotify.SpotifySettingsActivity;

@SuppressWarnings("unused")
public final class SpotifyAppLock {

    private static final long GRACE_PERIOD_MS = 45_000L;
    private static volatile long lastUnlockedUptimeMs = -GRACE_PERIOD_MS;
    private static volatile boolean promptShowing;

    private SpotifyAppLock() {
    }

    public static void applyRecentsShield(Activity activity) {
        if (activity == null) return;
        Window w = activity.getWindow();
        if (w == null) return;
        try {
            boolean shield = SpotifySettings.isSecurityFeatureActive("biometric_app_lock")
                    && SpotifySettings.isRecentsShieldEnabled();
            if (shield) {
                w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            } else {
                w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
            }
        } catch (Throwable ignored) {
        }
    }

    /** True when App Lock is active, outside the 45s grace window, and has an auth method configured. */
    public static boolean isLockRequiredNow(Context context) {
        if (context == null || !SpotifySettings.isSecurityFeatureActive("biometric_app_lock")) return false;
        long now = SystemClock.uptimeMillis();
        if (now - lastUnlockedUptimeMs < GRACE_PERIOD_MS) return false;
        return (Build.VERSION.SDK_INT >= 28 && hasDeviceAuth(context)) || hasPinConfigured();
    }

    private static void notifyUnlocked(Activity activity) {
        lastUnlockedUptimeMs = SystemClock.uptimeMillis();
        if (activity instanceof SpotifySettingsActivity) {
            ((SpotifySettingsActivity) activity).onUnlocked();
        }
    }

    public static void checkAndPromptIfLocked(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (!SpotifySettings.isSecurityFeatureActive("biometric_app_lock")) return;
        if (promptShowing) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastUnlockedUptimeMs < GRACE_PERIOD_MS) return;

        String savedPinHash = SpotifySettings.getString(SpotifySettings.KEY_APP_LOCK_PIN, "");
        if (Build.VERSION.SDK_INT >= 28 && hasDeviceAuth(activity)) {
            promptShowing = true;
            try {
                BiometricPrompt.Builder builder = new BiometricPrompt.Builder(activity)
                        .setTitle(SpotifyI18n.t("Unlock Spotify X0R", "Mở khóa Spotify X0R"))
                        .setSubtitle(SpotifyI18n.t("Verify identity to continue", "Xác thực danh tính để tiếp tục"));
                if (Build.VERSION.SDK_INT >= 30) {
                    builder.setAllowedAuthenticators(
                            BiometricManager.Authenticators.BIOMETRIC_WEAK
                                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
                } else if (Build.VERSION.SDK_INT >= 29) {
                    builder.setDeviceCredentialAllowed(true);
                } else {
                    builder.setNegativeButton(SpotifyI18n.t("Use PIN", "Dùng mã PIN"), activity.getMainExecutor(),
                            (d, w) -> {
                                promptShowing = false;
                                showPinPrompt(activity, savedPinHash);
                            });
                }
                builder.build().authenticate(new CancellationSignal(), activity.getMainExecutor(),
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult res) {
                                promptShowing = false;
                                notifyUnlocked(activity);
                            }
                            @Override public void onAuthenticationError(int code, CharSequence err) {
                                promptShowing = false;
                                if (!savedPinHash.isEmpty()) {
                                    showPinPrompt(activity, savedPinHash);
                                } else {
                                    denyAccess(activity);
                                }
                            }
                        });
                return;
            } catch (Throwable e) {
                promptShowing = false;
                SpotifyLogger.warn("BiometricPrompt authentication failed", e);
                if (!savedPinHash.isEmpty()) {
                    showPinPrompt(activity, savedPinHash);
                } else {
                    denyAccess(activity);
                }
                return;
            }
        }
        if (!savedPinHash.isEmpty()) {
            showPinPrompt(activity, savedPinHash);
        } else {
            lastUnlockedUptimeMs = now;
        }
    }

    private static void denyAccess(Activity activity) {
        if (activity == null || activity.isFinishing()) return;
        if (activity instanceof SpotifySettingsActivity) {
            activity.finish();
        } else {
            activity.moveTaskToBack(true);
        }
    }

    public static void setPin(String rawPin) {
        if (rawPin == null || rawPin.trim().isEmpty()) {
            SpotifySettings.putString(SpotifySettings.KEY_APP_LOCK_PIN, "");
        } else {
            SpotifySettings.putString(SpotifySettings.KEY_APP_LOCK_PIN, sha256(rawPin.trim()));
        }
    }

    public static boolean verifyPin(String candidate) {
        String stored = SpotifySettings.getString(SpotifySettings.KEY_APP_LOCK_PIN, "");
        if (stored.isEmpty()) return true;
        return candidate != null && stored.equals(sha256(candidate.trim()));
    }

    public static boolean hasPinConfigured() {
        return !SpotifySettings.getString(SpotifySettings.KEY_APP_LOCK_PIN, "").isEmpty();
    }

    private static void showPinPrompt(Activity activity, String expectedHash) {
        if (expectedHash.isEmpty() || activity.isFinishing()) return;
        promptShowing = true;
        EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint(SpotifyI18n.t("Enter PIN", "Nhập mã PIN"));
        input.setTextColor(0xFFF2F7F4);
        input.setHintTextColor(0xFF9CB0A5);
        new AlertDialog.Builder(activity, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle(SpotifyI18n.t("Spotify X0R Locked", "Spotify X0R đã khóa"))
                .setView(input)
                .setCancelable(false)
                .setPositiveButton(SpotifyI18n.t("Unlock", "Mở khóa"), (d, w) -> {
                    promptShowing = false;
                    if (expectedHash.equals(sha256(input.getText().toString().trim()))) {
                        notifyUnlocked(activity);
                    } else {
                        Toast.makeText(activity, SpotifyI18n.t("Wrong PIN", "Sai mã PIN"), Toast.LENGTH_SHORT).show();
                        showPinPrompt(activity, expectedHash);
                    }
                })
                .setNegativeButton(SpotifyI18n.t("Exit", "Thoát"), (d, w) -> {
                    promptShowing = false;
                    denyAccess(activity);
                })
                .show();
    }

    private static boolean hasDeviceAuth(Context ctx) {
        try {
            KeyguardManager km = (KeyguardManager) ctx.getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isDeviceSecure();
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(("zaxor-sp-pin:" + input).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) sb.append(String.format(java.util.Locale.US, "%02x", b & 0xFF));
            return sb.toString();
        } catch (Throwable e) {
            return Integer.toHexString(input.hashCode());
        }
    }
}
