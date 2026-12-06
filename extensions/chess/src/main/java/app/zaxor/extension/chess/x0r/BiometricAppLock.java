package app.zaxor.extension.chess.x0r;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.SystemClock;
import android.text.InputType;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import app.zaxor.extension.chess.ChessI18n;
import app.zaxor.extension.chess.Features;
import app.zaxor.extension.chess.Utils;

/**
 * Process-wide Biometric / Salted SHA-256 PIN App Lock & FLAG_SECURE Recents Privacy Shield.
 * 100% non-root, uses standard Android BiometricPrompt (API 28+) with salted PIN fallback.
 */
public final class BiometricAppLock {
    public static final String PREF_PIN_HASH = "x0r_lock_pin_hash";
    public static final String PREF_PIN_SALT = "x0r_lock_pin_salt";
    public static final String PREF_RECENTS_SHIELD = "x0r_recents_shield";
    public static final String PREF_GRACE_SEC = "x0r_lock_grace_sec";

    private static final int PBKDF2_ITERATIONS = 100_000;
    private static final int PBKDF2_KEY_BITS = 256;
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCKOUT_MS = 30_000L;

    private static volatile boolean unlocked = false;
    private static volatile boolean promptShowing = false;
    private static volatile long backgroundedAtElapsedMs = 0L;
    private static volatile int failedAttempts = 0;
    private static volatile long lockoutUntilElapsedMs = 0L;
    private static WeakReference<Activity> promptActivity = new WeakReference<>(null);
    private static WeakReference<AlertDialog> activeDialog = new WeakReference<>(null);

    private BiometricAppLock() {}

    public static boolean enabled() {
        return Features.biometricLockPatched() && Features.isEnabled(Features.BIOMETRIC_LOCK);
    }

    public static boolean recentsShieldEnabled() {
        SharedPreferences p = Features.preferences();
        return Features.biometricLockPatched()
            && !Features.isMasterPaused()
            && p != null
            && p.getBoolean(PREF_RECENTS_SHIELD, false);
    }

    public static void setRecentsShieldEnabled(boolean on) {
        SharedPreferences p = Features.preferences();
        if (p != null) p.edit().putBoolean(PREF_RECENTS_SHIELD, on).apply();
        applyRecentsShield(Utils.topActivity());
    }

    public static int graceSeconds() {
        SharedPreferences p = Features.preferences();
        return p == null ? 30 : Math.max(0, p.getInt(PREF_GRACE_SEC, 30));
    }

    public static void setGraceSeconds(int sec) {
        SharedPreferences p = Features.preferences();
        if (p != null) p.edit().putInt(PREF_GRACE_SEC, Math.max(0, sec)).apply();
    }

    public static boolean hasPin() {
        SharedPreferences p = Features.preferences();
        return p != null && !p.getString(PREF_PIN_HASH, "").isEmpty();
    }

    public static void setPin(String rawPin) {
        SharedPreferences p = Features.preferences();
        if (p == null) return;
        if (rawPin == null || rawPin.trim().isEmpty()) {
            p.edit().remove(PREF_PIN_HASH).remove(PREF_PIN_SALT).apply();
            return;
        }
        byte[] saltBytes = new byte[16];
        new SecureRandom().nextBytes(saltBytes);
        String salt = hex(saltBytes);
        String hash = hashPin(rawPin.trim(), salt);
        p.edit().putString(PREF_PIN_SALT, salt).putString(PREF_PIN_HASH, hash).apply();
    }

    public static boolean verifyPin(String candidate) {
        SharedPreferences p = Features.preferences();
        if (p == null || candidate == null) return false;
        String salt = p.getString(PREF_PIN_SALT, "");
        String expected = p.getString(PREF_PIN_HASH, "");
        if (salt.isEmpty() || expected.isEmpty()) return false;
        return constantTimeEquals(expected, hashPin(candidate.trim(), salt));
    }

    public static String hashPin(String pin, String salt) {
        if (pin == null || salt == null) return "";
        try {
            PBEKeySpec spec = new PBEKeySpec(
                pin.toCharArray(),
                salt.getBytes(StandardCharsets.UTF_8),
                PBKDF2_ITERATIONS,
                PBKDF2_KEY_BITS
            );
            try {
                SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                return hex(skf.generateSecret(spec).getEncoded());
            } finally {
                spec.clearPassword();
            }
        } catch (Throwable fallback) {
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] out = md.digest((salt + ":" + pin).getBytes(StandardCharsets.UTF_8));
                return hex(out);
            } catch (Throwable t) {
                return "";
            }
        }
    }

    public static void applyRecentsShield(Activity activity) {
        if (activity == null) return;
        Window w = activity.getWindow();
        if (w == null) return;
        if (recentsShieldEnabled()) {
            w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        } else {
            w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    public static void onAppBackgrounded() {
        backgroundedAtElapsedMs = SystemClock.elapsedRealtime();
    }

    public static void onActivityDestroyed(Activity activity) {
        if (activity != null && promptActivity.get() == activity) {
            AlertDialog dlg = activeDialog.get();
            if (dlg != null) {
                try { dlg.dismiss(); } catch (Throwable ignored) {}
            }
            activeDialog = new WeakReference<>(null);
            promptActivity = new WeakReference<>(null);
            promptShowing = false;
        }
    }

    public static void onActivityResumed(Activity activity) {
        if (activity == null || !enabled()) return;
        String cls = activity.getClass().getName();
        if (cls.endsWith("CrashActivity") || cls.endsWith("DiscordCallbackActivity")) return;
        if (unlocked && backgroundedAtElapsedMs > 0L) {
            long elapsed = SystemClock.elapsedRealtime() - backgroundedAtElapsedMs;
            backgroundedAtElapsedMs = 0L;
            if (elapsed > graceSeconds() * 1000L) {
                unlocked = false;
            }
        }
        // Recover cleanly if a previous prompt host activity died or finished during rotation/recreation.
        if (promptShowing) {
            Activity host = promptActivity.get();
            if (host == null || host.isFinishing() || host.isDestroyed()) {
                promptShowing = false;
                promptActivity = new WeakReference<>(null);
                activeDialog = new WeakReference<>(null);
            }
        }
        if (unlocked || promptShowing) return;
        showUnlockPrompt(activity);
    }

    private static void showUnlockPrompt(Activity activity) {
        promptShowing = true;
        promptActivity = new WeakReference<>(activity);
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                BiometricPrompt.Builder builder = new BiometricPrompt.Builder(activity)
                    .setTitle(ChessI18n.t("Mở khóa Chess X0R", "Unlock Chess X0R"))
                    .setSubtitle(ChessI18n.t("Xác thực để tiếp tục vào ứng dụng", "Authenticate to access Chess.com"));
                if (Build.VERSION.SDK_INT >= 30 && !hasPin()) {
                    builder.setAllowedAuthenticators(
                        android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK
                            | android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    );
                } else {
                    builder.setNegativeButton(
                        hasPin() ? ChessI18n.t("Dùng mã PIN", "Use PIN") : ChessI18n.t("Thoát", "Exit"),
                        activity.getMainExecutor(),
                        (d, w) -> {
                            promptShowing = false;
                            if (hasPin()) {
                                showPinDialog(activity);
                            } else {
                                activity.finishAffinity();
                            }
                        }
                    );
                }
                builder.build().authenticate(
                    new CancellationSignal(),
                    activity.getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                            unlocked = true;
                            backgroundedAtElapsedMs = 0L;
                            failedAttempts = 0;
                            lockoutUntilElapsedMs = 0L;
                            promptShowing = false;
                            promptActivity = new WeakReference<>(null);
                        }

                        @Override
                        public void onAuthenticationError(int errorCode, CharSequence errString) {
                            promptShowing = false;
                            if (hasPin()) {
                                showPinDialog(activity);
                            } else {
                                activity.finishAffinity();
                            }
                        }
                    }
                );
                return;
            } catch (Throwable ignored) {}
        }
        if (hasPin()) {
            showPinDialog(activity);
        } else {
            // No PIN and no biometric hardware enrolled: avoid soft-locking user out.
            unlocked = true;
            promptShowing = false;
            promptActivity = new WeakReference<>(null);
        }
    }

    private static void showPinDialog(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            promptShowing = false;
            return;
        }
        promptShowing = true;
        promptActivity = new WeakReference<>(activity);
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Utils.dp(20);
        box.setPadding(pad, Utils.dp(12), pad, Utils.dp(8));

        TextView msg = new TextView(activity);
        msg.setText(ChessI18n.t("Nhập mã PIN Chess X0R để mở khóa:", "Enter your Chess X0R PIN to unlock:"));
        box.addView(msg);

        EditText input = new EditText(activity);
        input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        input.setHint("PIN");
        box.addView(input);

        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle(ChessI18n.t("Khóa Chess X0R", "Chess X0R Lock"))
            .setView(box)
            .setCancelable(false)
            .setPositiveButton(ChessI18n.t("Mở khóa", "Unlock"), null)
            .setNegativeButton(ChessI18n.t("Thoát", "Exit"), (d, w) -> {
                promptShowing = false;
                activity.finishAffinity();
            })
            .create();

        dialog.setOnDismissListener(di -> {
            promptShowing = false;
            activeDialog = new WeakReference<>(null);
            promptActivity = new WeakReference<>(null);
        });

        dialog.setOnShowListener(di -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            long now = SystemClock.elapsedRealtime();
            if (now < lockoutUntilElapsedMs) {
                long secs = Math.max(1L, (lockoutUntilElapsedMs - now + 999L) / 1000L);
                input.setError(ChessI18n.t("Thử lại sau " + secs + "s", "Try again in " + secs + "s"));
                return;
            }
            if (verifyPin(input.getText().toString())) {
                unlocked = true;
                backgroundedAtElapsedMs = 0L;
                failedAttempts = 0;
                lockoutUntilElapsedMs = 0L;
                promptShowing = false;
                dialog.dismiss();
            } else {
                failedAttempts++;
                input.setText("");
                if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                    lockoutUntilElapsedMs = now + LOCKOUT_MS;
                    failedAttempts = 0;
                    input.setError(ChessI18n.t("Sai quá nhiều lần, tạm khóa 30s", "Too many attempts, locked for 30s"));
                } else {
                    input.setError(ChessI18n.t("Sai mã PIN", "Incorrect PIN"));
                }
            }
        }));
        activeDialog = new WeakReference<>(dialog);
        dialog.show();
    }

    private static String hex(byte[] data) {
        char[] chars = new char[data.length * 2];
        final char[] digits = "0123456789abcdef".toCharArray();
        for (int i = 0; i < data.length; i++) {
            int v = data[i] & 0xFF;
            chars[i * 2] = digits[v >>> 4];
            chars[i * 2 + 1] = digits[v & 0x0F];
        }
        return new String(chars);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }
}
