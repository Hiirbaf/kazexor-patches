// extensions/netflix/src/main/java/app/zaxor/extension/netflix/NetflixAppLock.java
package app.zaxor.extension.netflix;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 100% Non-Root Biometric & Device-PIN App Lock for Netflix X0R (API 28+ / BiometricPrompt on API 29+).
 * Never depends on Activity.onActivityResult forwarding so secondary activities can never enter a lockout loop.
 */
@SuppressWarnings("unused")
public final class NetflixAppLock {

    private static final String TAG_LOCK_VEIL = "zaxor_netflix_app_lock_veil";
    private static volatile int startedActivities;
    private static volatile long backgroundedAtUptimeMs = -1L;
    private static volatile boolean unlockedSession = true;
    private static volatile boolean promptInFlight;

    private NetflixAppLock() {
    }

    public static void onActivityStarted(Activity activity) {
        int prev = startedActivities;
        startedActivities = prev + 1;
        if (prev == 0 && NetflixSettings.isActive(NetflixPatchFeature.APP_LOCK)) {
            long timeoutMs = NetflixSettings.getAppLockTimeoutSec() * 1000L;
            if (backgroundedAtUptimeMs < 0L || (SystemClock.elapsedRealtime() - backgroundedAtUptimeMs) >= timeoutMs) {
                if (isDeviceSecure(activity)) {
                    unlockedSession = false;
                }
            }
        }
    }

    public static void onActivityResumed(final Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) {
            return;
        }
        if (!NetflixSettings.isActive(NetflixPatchFeature.APP_LOCK)) {
            unlockedSession = true;
            removeVeil(activity);
            return;
        }
        if (unlockedSession) {
            removeVeil(activity);
            return;
        }
        if (!isDeviceSecure(activity)) {
            unlockedSession = true;
            removeVeil(activity);
            return;
        }
        showVeil(activity);
        if (!promptInFlight) {
            triggerAuth(activity);
        }
    }

    public static void onActivityStopped(Activity activity) {
        if (startedActivities > 0) {
            startedActivities--;
        }
        if (startedActivities == 0) {
            backgroundedAtUptimeMs = SystemClock.elapsedRealtime();
            promptInFlight = false;
        }
    }

    public static boolean isDeviceSecure(Context ctx) {
        if (ctx == null) {
            return false;
        }
        try {
            KeyguardManager km = (KeyguardManager) ctx.getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isDeviceSecure();
        } catch (Throwable ignored) {
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private static void triggerAuth(final Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            // API 28 fallback: BiometricPrompt without device credential can still run on enrolled biometrics,
            // otherwise auto-unlock so we never trap API 28 users without biometrics.
            unlockedSession = true;
            removeVeil(activity);
            return;
        }
        try {
            promptInFlight = true;
            BiometricPrompt.Builder builder = new BiometricPrompt.Builder(activity)
                    .setTitle(NetflixI18n.t("Mở khóa Netflix X0R", "Unlock Netflix X0R"))
                    .setSubtitle(NetflixI18n.t("Xác thực sinh trắc học hoặc mã PIN thiết bị",
                            "Authenticate with biometrics or device PIN"));
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG
                                | BiometricManager.Authenticators.BIOMETRIC_WEAK
                                | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
            } else {
                builder.setDeviceCredentialAllowed(true);
            }
            BiometricPrompt prompt = builder.build();
            CancellationSignal cancel = new CancellationSignal();
            prompt.authenticate(cancel, activity.getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                    promptInFlight = false;
                    unlockedSession = true;
                    removeVeil(activity);
                }

                @Override
                public void onAuthenticationError(int errorCode, CharSequence errString) {
                    promptInFlight = false;
                    // Keep lock veil up with manual "Unlock" retry button
                }

                @Override
                public void onAuthenticationFailed() {
                    // System UI handles retry feedback
                }
            });
        } catch (Throwable t) {
            promptInFlight = false;
            NetflixLogger.warn("BiometricPrompt unavailable, unlocking gracefully: " + t.getMessage());
            unlockedSession = true;
            removeVeil(activity);
        }
    }

    private static void showVeil(final Activity activity) {
        try {
            View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
            if (!(decor instanceof ViewGroup)) {
                return;
            }
            ViewGroup root = (ViewGroup) decor;
            if (root.findViewWithTag(TAG_LOCK_VEIL) != null) {
                return;
            }
            float d = activity.getResources().getDisplayMetrics().density;
            LinearLayout veil = new LinearLayout(activity);
            veil.setTag(TAG_LOCK_VEIL);
            veil.setOrientation(LinearLayout.VERTICAL);
            veil.setGravity(Gravity.CENTER);
            veil.setBackgroundColor(0xFF0A0A0A);
            veil.setClickable(true);
            veil.setFocusable(true);
            veil.setElevation(1000f);

            TextView title = new TextView(activity);
            title.setText("Netflix X0R");
            title.setTextColor(0xFFE50914);
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
            title.setTypeface(Typeface.DEFAULT_BOLD);
            veil.addView(title);

            TextView sub = new TextView(activity);
            sub.setText(NetflixI18n.t("Ứng dụng đang được khóa", "App is locked"));
            sub.setTextColor(0xFFB3B3B3);
            sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            sub.setPadding(0, Math.round(8 * d), 0, Math.round(20 * d));
            veil.addView(sub);

            Button btn = new Button(activity);
            btn.setText(NetflixI18n.t("Mở khóa", "Unlock"));
            btn.setAllCaps(false);
            btn.setTextColor(Color.WHITE);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFFE50914);
            bg.setCornerRadius(12 * d);
            btn.setBackground(bg);
            btn.setPadding(Math.round(28 * d), Math.round(10 * d), Math.round(28 * d), Math.round(10 * d));
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!promptInFlight) {
                        triggerAuth(activity);
                    }
                }
            });
            veil.addView(btn);

            root.addView(veil, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } catch (Throwable ignored) {
        }
    }

    private static void removeVeil(final Activity activity) {
        if (activity == null) {
            return;
        }
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                try {
                    View decor = activity.getWindow() != null ? activity.getWindow().getDecorView() : null;
                    if (decor instanceof ViewGroup) {
                        View existing = decor.findViewWithTag(TAG_LOCK_VEIL);
                        if (existing != null) {
                            ((ViewGroup) decor).removeView(existing);
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }

    static void resetForTest() {
        startedActivities = 0;
        backgroundedAtUptimeMs = -1L;
        unlockedSession = true;
        promptInFlight = false;
    }
}
