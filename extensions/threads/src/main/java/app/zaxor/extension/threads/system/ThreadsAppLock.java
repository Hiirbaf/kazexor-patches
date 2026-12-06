/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.system;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.hardware.biometrics.BiometricPrompt;
import android.os.CancellationSignal;
import android.os.SystemClock;
import android.text.InputFilter;
import android.text.InputType;
import android.text.method.PasswordTransformationMethod;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

import app.zaxor.extension.threads.settings.FamilyNames;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.settings.SettingsStatus;
import app.zaxor.extension.threads.shared.L10n;
import app.zaxor.extension.threads.shared.Logger;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.diagnostics.HookStatus;
import app.zaxor.extension.threads.theme.AccentColors;

/**
 * Process-wide Biometric + Salted SHA-256 PIN App Lock for Threads X0R (100% Non-Root, API 28+).
 *
 * <p>Tracks foreground Activity count so switching screens inside Threads never re-locks, while
 * returning from background past the grace timeout presents a full-screen non-cancelable lock
 * dialog supporting Android BiometricPrompt with automatic PIN fallback.
 */
public final class ThreadsAppLock {
    private static volatile int startedActivities;
    private static volatile long backgroundedAtMs = -1L;
    private static volatile boolean unlockedInSession;
    private static WeakReference<AlertDialog> activeDialog;
    private static CancellationSignal biometricCancel;

    private ThreadsAppLock() {
    }

    public static void onActivityStarted(Activity activity) {
        int before = startedActivities;
        startedActivities = before + 1;
        if (before == 0 && backgroundedAtMs > 0L) {
            long awayMs = SystemClock.elapsedRealtime() - backgroundedAtMs;
            long graceMs = graceSeconds() * 1000L;
            if (awayMs >= graceMs) {
                unlockedInSession = false;
            }
            backgroundedAtMs = -1L;
        }
    }

    public static void onActivityStopped(Activity activity) {
        int next = Math.max(0, startedActivities - 1);
        startedActivities = next;
        if (next == 0) {
            backgroundedAtMs = SystemClock.elapsedRealtime();
        }
    }

    public static void onActivityDestroyed(Activity activity) {
        AlertDialog dialog = activeDialog == null ? null : activeDialog.get();
        if (dialog != null && dialog.getOwnerActivity() == activity) {
            dismissQuietly();
        }
    }

    public static void onActivityResumed(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        if (!SettingsStatus.appLock() || !Utils.settingsReady()) return;
        HookStatus.invoked(FamilyNames.APP_LOCK);
        if (!Settings.APP_LOCK.get()) {
            unlockedInSession = true;
            dismissQuietly();
            return;
        }
        if (!hasPinConfigured()) {
            // Cannot lock without a configured PIN — keep user unblocked until PIN is set.
            return;
        }
        if (unlockedInSession) return;
        showLockOverlay(activity);
    }

    public static boolean hasPinConfigured() {
        String stored = ThreadsX0rSettings.APP_LOCK_PIN_HASH.savedValue();
        return stored != null && stored.indexOf(':') > 0;
    }

    public static void markUnlockedNow() {
        unlockedInSession = true;
        backgroundedAtMs = -1L;
    }

    public static void lockNow(Activity activity) {
        unlockedInSession = false;
        if (activity != null && hasPinConfigured() && Settings.APP_LOCK.get()) {
            showLockOverlay(activity);
        }
    }

    public static long graceSeconds() {
        String raw = ThreadsX0rSettings.APP_LOCK_GRACE_SECONDS.get();
        if (raw == null || raw.isEmpty()) return 30L;
        try {
            long val = Long.parseLong(raw.trim());
            return Math.max(0L, Math.min(3600L, val));
        } catch (NumberFormatException ignored) {
            return 30L;
        }
    }

    public static boolean saveNewPin(String pin) {
        if (!isValidPin(pin)) return false;
        String hashed = hashPin(pin);
        if (hashed == null) return false;
        ThreadsX0rSettings.APP_LOCK_PIN_HASH.save(hashed);
        markUnlockedNow();
        return true;
    }

    public static boolean verifyPin(String candidate) {
        if (candidate == null || candidate.isEmpty()) return false;
        String stored = ThreadsX0rSettings.APP_LOCK_PIN_HASH.savedValue();
        if (stored == null) return false;
        int sep = stored.indexOf(':');
        if (sep <= 0 || sep >= stored.length() - 1) return false;
        String saltHex = stored.substring(0, sep);
        String expected = stored.substring(sep + 1);
        String actual = sha256Hex(saltHex + ":" + candidate);
        return constantTimeEquals(expected, actual);
    }

    public static boolean isValidPin(String pin) {
        if (pin == null) return false;
        int len = pin.length();
        if (len < 4 || len > 8) return false;
        for (int i = 0; i < len; i++) {
            char c = pin.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    static String hashPin(String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String saltHex = toHex(salt);
        String digest = sha256Hex(saltHex + ":" + pin);
        return digest == null ? null : saltHex + ":" + digest;
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return null;
        }
    }

    private static String toHex(byte[] bytes) {
        char[] hex = "0123456789abcdef".toCharArray();
        char[] out = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            out[i * 2] = hex[v >>> 4];
            out[i * 2 + 1] = hex[v & 0x0F];
        }
        return new String(out);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length()) return false;
        int diff = 0;
        for (int i = 0; i < a.length(); i++) {
            diff |= a.charAt(i) ^ b.charAt(i);
        }
        return diff == 0;
    }

    private static void showLockOverlay(Activity activity) {
        AlertDialog existing = activeDialog == null ? null : activeDialog.get();
        if (existing != null && existing.isShowing()) return;
        try {
            float d = activity.getResources().getDisplayMetrics().density;
            LinearLayout root = new LinearLayout(activity);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setGravity(Gravity.CENTER);
            root.setBackgroundColor(0xFF0A0A0D);
            int pad = Math.round(28 * d);
            root.setPadding(pad, pad, pad, pad);

            TextView title = new TextView(activity);
            title.setText(L10n.t(activity, "Threads X0R Locked"));
            title.setTextColor(Color.WHITE);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
            title.setGravity(Gravity.CENTER);
            root.addView(title);

            TextView sub = new TextView(activity);
            sub.setText(L10n.t(activity, "Enter your PIN or use biometrics to unlock"));
            sub.setTextColor(0xFFA8A8B3);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            sub.setGravity(Gravity.CENTER);
            sub.setPadding(0, Math.round(8 * d), 0, Math.round(20 * d));
            root.addView(sub);

            EditText pinInput = new EditText(activity);
            pinInput.setHint(L10n.t(activity, "PIN (4-8 digits)"));
            pinInput.setHintTextColor(0xFF7A7A85);
            pinInput.setTextColor(Color.WHITE);
            pinInput.setGravity(Gravity.CENTER);
            pinInput.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            pinInput.setTransformationMethod(PasswordTransformationMethod.getInstance());
            pinInput.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
            pinInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            LinearLayout.LayoutParams inParams = new LinearLayout.LayoutParams(
                    Math.round(220 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
            inParams.bottomMargin = Math.round(16 * d);
            root.addView(pinInput, inParams);

            TextView errorText = new TextView(activity);
            errorText.setTextColor(0xFFFF5449);
            errorText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            errorText.setGravity(Gravity.CENTER);
            errorText.setPadding(0, 0, 0, Math.round(12 * d));
            root.addView(errorText);

            Button unlockBtn = new Button(activity);
            unlockBtn.setText(L10n.t(activity, "Unlock"));
            unlockBtn.setTextColor(Color.WHITE);
            unlockBtn.setBackgroundColor(AccentColors.primaryArgb());
            LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                    Math.round(220 * d), ViewGroup.LayoutParams.WRAP_CONTENT);
            btnParams.bottomMargin = Math.round(12 * d);
            root.addView(unlockBtn, btnParams);

            Button bioBtn = new Button(activity);
            bioBtn.setText(L10n.t(activity, "Use Biometrics"));
            bioBtn.setTextColor(AccentColors.headingArgb());
            bioBtn.setBackgroundColor(0xFF1C1C22);
            root.addView(bioBtn, new LinearLayout.LayoutParams(
                    Math.round(220 * d), ViewGroup.LayoutParams.WRAP_CONTENT));

            AlertDialog dialog = new AlertDialog.Builder(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                    .setView(root)
                    .setCancelable(false)
                    .create();
            dialog.setOwnerActivity(activity);
            dialog.setOnKeyListener((d1, keyCode, event) -> keyCode == android.view.KeyEvent.KEYCODE_BACK);

            unlockBtn.setOnClickListener(v -> {
                String entered = pinInput.getText() == null ? "" : pinInput.getText().toString().trim();
                if (verifyPin(entered)) {
                    unlockedInSession = true;
                    HookStatus.counted(FamilyNames.APP_LOCK, "unlocked with PIN");
                    dismissQuietly();
                } else {
                    pinInput.setText("");
                    errorText.setText(L10n.t(activity, "Incorrect PIN. Try again."));
                }
            });

            bioBtn.setOnClickListener(v -> triggerBiometric(activity, errorText));

            dialog.show();
            Window w = dialog.getWindow();
            if (w != null) {
                w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                w.setBackgroundDrawable(new ColorDrawable(0xFF0A0A0D));
                w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            }
            activeDialog = new WeakReference<>(dialog);
            HookStatus.counted(FamilyNames.APP_LOCK, "lock screen shown");

            // Automatically prompt biometrics when supported; silently stays on PIN screen if unavailable.
            triggerBiometric(activity, errorText);
        } catch (Throwable t) {
            HookStatus.threw(FamilyNames.APP_LOCK, "lock overlay", t);
            Logger.printException(() -> "App Lock: failed to display lock overlay", t);
        }
    }

    private static void triggerBiometric(Activity activity, TextView errorText) {
        try {
            cancelBiometric();
            CancellationSignal signal = new CancellationSignal();
            biometricCancel = signal;
            BiometricPrompt prompt = new BiometricPrompt.Builder(activity)
                    .setTitle(L10n.t(activity, "Unlock Threads X0R"))
                    .setNegativeButton(L10n.t(activity, "Use PIN"), activity.getMainExecutor(),
                            (DialogInterface d, int w) -> { })
                    .build();
            prompt.authenticate(signal, activity.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    unlockedInSession = true;
                    HookStatus.counted(FamilyNames.APP_LOCK, "unlocked with biometrics");
                    dismissQuietly();
                }

                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    // User cancelled or no biometrics enrolled — PIN field remains ready.
                }

                @Override
                public void onAuthenticationFailed() {
                    if (errorText != null) {
                        errorText.setText(L10n.t(activity, "Biometric not recognized. Use PIN or retry."));
                    }
                }
            });
        } catch (Throwable ignored) {
            // Device/emulator lacks biometric hardware; PIN unlock works seamlessly.
        }
    }

    /** Interactive setup/change PIN dialog launched from Threads X0R Settings. */
    public static void showSetPinDialog(Context context, Runnable onSaved) {
        try {
            float d = context.getResources().getDisplayMetrics().density;
            LinearLayout box = new LinearLayout(context);
            box.setOrientation(LinearLayout.VERTICAL);
            int pad = Math.round(20 * d);
            box.setPadding(pad, Math.round(12 * d), pad, Math.round(8 * d));

            EditText first = new EditText(context);
            first.setHint(L10n.t(context, "New PIN (4-8 digits)"));
            first.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            first.setTransformationMethod(PasswordTransformationMethod.getInstance());
            first.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
            box.addView(first);

            EditText confirm = new EditText(context);
            confirm.setHint(L10n.t(context, "Confirm PIN"));
            confirm.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
            confirm.setTransformationMethod(PasswordTransformationMethod.getInstance());
            confirm.setFilters(new InputFilter[]{new InputFilter.LengthFilter(8)});
            box.addView(confirm);

            AlertDialog dialog = new AlertDialog.Builder(context, android.R.style.Theme_Material_Dialog_Alert)
                    .setTitle(L10n.t(context, hasPinConfigured() ? "Change App Lock PIN" : "Set App Lock PIN"))
                    .setView(box)
                    .setPositiveButton(L10n.t(context, "Save"), (d1, w) -> {
                        String p1 = first.getText() == null ? "" : first.getText().toString().trim();
                        String p2 = confirm.getText() == null ? "" : confirm.getText().toString().trim();
                        if (!isValidPin(p1)) {
                            Toast.makeText(context, L10n.t(context, "PIN must be 4 to 8 digits."), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (!p1.equals(p2)) {
                            Toast.makeText(context, L10n.t(context, "PINs do not match."), Toast.LENGTH_SHORT).show();
                            return;
                        }
                        if (saveNewPin(p1)) {
                            Toast.makeText(context, L10n.t(context, "App Lock PIN saved."), Toast.LENGTH_SHORT).show();
                            if (onSaved != null) onSaved.run();
                        }
                    })
                    .setNegativeButton(L10n.t(context, "Cancel"), null)
                    .create();
            dialog.show();
        } catch (Throwable t) {
            Logger.printException(() -> "App Lock: failed to open PIN setup dialog", t);
        }
    }

    private static void cancelBiometric() {
        CancellationSignal sig = biometricCancel;
        biometricCancel = null;
        if (sig != null && !sig.isCanceled()) {
            try {
                sig.cancel();
            } catch (Throwable ignored) {
            }
        }
    }

    private static void dismissQuietly() {
        cancelBiometric();
        AlertDialog dialog = activeDialog == null ? null : activeDialog.get();
        activeDialog = null;
        if (dialog != null) {
            try {
                if (dialog.isShowing()) dialog.dismiss();
            } catch (Throwable ignored) {
            }
        }
    }
}
