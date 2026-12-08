// extensions/capcut/src/main/java/app/zaxor/extension/capcut/CapCutAppLock.java
// Java / Android API 26+ / Wave-F BiometricPrompt + 100k salted PBKDF2-HMAC-SHA256 PIN App Lock with BOOT_COUNT lockout

package app.zaxor.extension.capcut;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputFilter;
import android.text.InputType;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import app.zaxor.aurora.AuroraComponents;
import app.zaxor.aurora.AuroraConfig;
import app.zaxor.aurora.AuroraMotion;
import app.zaxor.aurora.AuroraTokens;

@SuppressWarnings("unused")
public final class CapCutAppLock {
    private static final String KEY_PIN_SALT = "capcut_lock_pin_salt";
    private static final String KEY_PIN_HASH = "capcut_lock_pin_hash";
    private static final String KEY_FAIL_COUNT = "capcut_lock_fails";
    private static final String KEY_LOCKOUT_UNTIL_ELAPSED = "capcut_lock_until_elapsed";
    private static final String KEY_LOCKOUT_BOOT = "capcut_lock_boot_count";
    private static final int PBKDF2_ITERS = 100_000;
    private static final int KEY_BITS = 256;

    private static volatile boolean sessionUnlocked = false;
    private static volatile Dialog activeLockDialog = null;

    private CapCutAppLock() { }

    public static boolean isLockEnabled() {
        return CapCutSettings.isFeatureActive(CapCutPatchFeature.BIOMETRIC_APP_LOCK) && hasPinConfigured();
    }

    public static boolean hasPinConfigured() {
        return !CapCutSettings.getString(KEY_PIN_HASH, "").isEmpty()
                && !CapCutSettings.getString(KEY_PIN_SALT, "").isEmpty();
    }

    public static boolean isValidPinFormat(String pin) {
        if (pin == null || pin.length() < 4 || pin.length() > 12) return false;
        for (int i = 0; i < pin.length(); i++) {
            char c = pin.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    public static boolean setPin(String pin) {
        if (!isValidPinFormat(pin)) return false;
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String saltB64 = Base64.getEncoder().encodeToString(salt);
        String hashB64 = derivePinHash(pin, salt);
        if (hashB64 == null) return false;
        CapCutSettings.putString(KEY_PIN_SALT, saltB64);
        CapCutSettings.putString(KEY_PIN_HASH, hashB64);
        resetLockout();
        sessionUnlocked = true;
        return true;
    }

    public static void clearPin() {
        CapCutSettings.putString(KEY_PIN_SALT, "");
        CapCutSettings.putString(KEY_PIN_HASH, "");
        resetLockout();
        sessionUnlocked = true;
    }

    public static boolean verifyPin(Context ctx, String candidate) {
        if (getRemainingLockoutMs(ctx) > 0L) return false;
        if (!isValidPinFormat(candidate) || !hasPinConfigured()) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(CapCutSettings.getString(KEY_PIN_SALT, ""));
            byte[] expected = Base64.getDecoder().decode(CapCutSettings.getString(KEY_PIN_HASH, ""));
            String actualB64 = derivePinHash(candidate, salt);
            if (actualB64 == null) return false;
            byte[] actual = Base64.getDecoder().decode(actualB64);
            boolean ok = MessageDigest.isEqual(expected, actual);
            if (ok) {
                resetLockout();
                sessionUnlocked = true;
                return true;
            }
            recordFailure(ctx);
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    static String derivePinHash(String pin, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERS, KEY_BITS);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] dk = skf.generateSecret(spec).getEncoded();
            spec.clearPassword();
            return Base64.getEncoder().encodeToString(dk);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void recordFailure(Context ctx) {
        int fails = CapCutSettings.getInt(KEY_FAIL_COUNT, 0) + 1;
        CapCutSettings.putInt(KEY_FAIL_COUNT, fails);
        if (fails >= 5) {
            long delayMs = Math.min(300_000L, 15_000L * (1L << Math.min(4, fails - 5)));
            long boot = currentBootCount(ctx);
            CapCutSettings.putLong(KEY_LOCKOUT_BOOT, boot);
            CapCutSettings.putLong(KEY_LOCKOUT_UNTIL_ELAPSED, SystemClock.elapsedRealtime() + delayMs);
        }
    }

    public static long getRemainingLockoutMs(Context ctx) {
        long until = CapCutSettings.getLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L);
        if (until <= 0L) return 0L;
        long savedBoot = CapCutSettings.getLong(KEY_LOCKOUT_BOOT, -1L);
        long curBoot = currentBootCount(ctx);
        if (savedBoot >= 0L && curBoot >= 0L && savedBoot != curBoot) {
            resetLockout();
            return 0L;
        }
        long rem = until - SystemClock.elapsedRealtime();
        return Math.min(300_000L, Math.max(0L, rem));
    }

    private static long currentBootCount(Context ctx) {
        if (ctx == null) return -1L;
        try {
            return Settings.Global.getInt(ctx.getContentResolver(), Settings.Global.BOOT_COUNT, -1);
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    private static void resetLockout() {
        CapCutSettings.putInt(KEY_FAIL_COUNT, 0);
        CapCutSettings.putLong(KEY_LOCKOUT_UNTIL_ELAPSED, 0L);
    }

    public static void lockNow() {
        sessionUnlocked = false;
    }

    public static boolean isSessionUnlocked() {
        return !isLockEnabled() || sessionUnlocked;
    }

    public static void secureDialog(Dialog dialog) {
        if (dialog == null || dialog.getWindow() == null) return;
        if (isLockEnabled() || CapCutSettings.isFeatureActive(CapCutPatchFeature.PRIVACY_RECENTS_SHIELD)) {
            dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        }
    }

    public static void enforceIfLocked(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (!isLockEnabled() || sessionUnlocked) return;
        Dialog existing = activeLockDialog;
        if (existing != null && existing.isShowing()) {
            Context ctx = existing.getContext();
            if (!(ctx instanceof Activity) || (!((Activity) ctx).isFinishing() && !((Activity) ctx).isDestroyed())) {
                return;
            }
            try { existing.dismiss(); } catch (Throwable ignored) { }
            activeLockDialog = null;
        }
        showUnlockPrompt(activity, null);
    }

    public static void confirmSensitiveChange(Activity activity, Runnable onConfirmed) {
        if (!isLockEnabled()) {
            if (onConfirmed != null) onConfirmed.run();
            return;
        }
        showUnlockPrompt(activity, onConfirmed);
    }

    private static void showUnlockPrompt(Activity activity, Runnable onSuccess) {
        AuroraConfig cfg = AuroraConfig.load(activity);
        AuroraTokens.AuroraPalette p = AuroraTokens.resolve(activity, cfg, new AuroraTokens.BrandSpec(
                "CapCut X0R", "", "", "", 0xFF06B6D4, 0xFF3B82F6, 0xFF10B981, null, null));
        LinearLayout box = new LinearLayout(activity);
        box.setOrientation(LinearLayout.VERTICAL);

        TextView title = new TextView(activity);
        title.setText(CapCutI18n.t("CapCut X0R App Lock", "Khóa ứng dụng CapCut X0R"));
        title.setTextColor(p.textPrimary);
        title.setTextSize(17f);
        title.setPadding(0, 0, 0, AuroraMotion.dp(activity, 8));
        box.addView(title);

        EditText pinInput = new EditText(activity);
        pinInput.setHint(CapCutI18n.t("Enter PIN", "Nhập mã PIN"));
        pinInput.setHintTextColor(p.textMuted);
        pinInput.setTextColor(p.textPrimary);
        pinInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pinInput.setFilters(new InputFilter[] { new InputFilter.LengthFilter(12) });
        box.addView(pinInput);

        Dialog[] ref = new Dialog[1];
        CancellationSignal[] bioSignal = new CancellationSignal[1];
        TextView unlockBtn = AuroraComponents.makeButton(activity, p,
                CapCutI18n.t("Unlock", "Mở khóa"), 0, v -> {
                    long rem = getRemainingLockoutMs(activity);
                    if (rem > 0L) {
                        Toast.makeText(activity,
                                CapCutI18n.t("Wait " + ((rem + 999L) / 1000L) + "s",
                                        "Đợi " + ((rem + 999L) / 1000L) + " giây"),
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (verifyPin(activity, pinInput.getText().toString())) {
                        if (bioSignal[0] != null) {
                            try { bioSignal[0].cancel(); } catch (Throwable ignored) { }
                        }
                        if (ref[0] != null && !activity.isFinishing() && !activity.isDestroyed()) {
                            try { ref[0].dismiss(); } catch (Throwable ignored) { }
                        }
                        activeLockDialog = null;
                        if (onSuccess != null) onSuccess.run();
                    } else {
                        Toast.makeText(activity,
                                CapCutI18n.t("Incorrect PIN", "Sai mã PIN"),
                                Toast.LENGTH_SHORT).show();
                    }
                });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = AuroraMotion.dp(activity, 10);
        box.addView(unlockBtn, lp);

        Dialog dlg = AuroraComponents.createGlassModal(activity, p, cfg, box);
        dlg.setCancelable(onSuccess != null);
        dlg.setOnDismissListener(d -> {
            if (activeLockDialog == d) activeLockDialog = null;
            if (bioSignal[0] != null) {
                try { bioSignal[0].cancel(); } catch (Throwable ignored) { }
            }
        });
        Window w = dlg.getWindow();
        if (w != null) w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ref[0] = dlg;
        activeLockDialog = dlg;
        dlg.show();

        if (Build.VERSION.SDK_INT >= 28) {
            try {
                CancellationSignal signal = new CancellationSignal();
                bioSignal[0] = signal;
                BiometricPrompt bp = new BiometricPrompt.Builder(activity)
                        .setTitle(CapCutI18n.t("Unlock CapCut X0R", "Mở khóa CapCut X0R"))
                        .setNegativeButton(CapCutI18n.t("Use PIN", "Dùng PIN"),
                                activity.getMainExecutor(), (d, which) -> { })
                        .build();
                bp.authenticate(signal, activity.getMainExecutor(),
                        new BiometricPrompt.AuthenticationCallback() {
                            @Override
                            public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                                sessionUnlocked = true;
                                resetLockout();
                                if (ref[0] != null && ref[0].isShowing() && !activity.isFinishing() && !activity.isDestroyed()) {
                                    try { ref[0].dismiss(); } catch (Throwable ignored) { }
                                }
                                activeLockDialog = null;
                                if (onSuccess != null) onSuccess.run();
                            }
                        });
            } catch (Throwable ignored) { }
        }
    }

    public static void clearForTests() {
        sessionUnlocked = false;
        activeLockDialog = null;
    }
}
