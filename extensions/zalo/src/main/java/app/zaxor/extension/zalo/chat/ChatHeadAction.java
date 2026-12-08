package app.zaxor.extension.zalo.chat;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewManager;
import android.view.WindowManager;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.WeakHashMap;

import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.buglog.ZaxorLog;

public final class ChatHeadAction {
    static final String ZALO_CAMERA_VIEW_CLASS = "com.zing.zalo.camera.ZaloCameraView";
    static final int[] DEFAULT_EDITOR_MODES = { 4, 5 };
    private static final String EXTRA_INPUT_PARAMS = "extra_input_params";
    private static final String TAG = "ChatHeadAction";

    static final float DEFAULT_MAX_OBSCURING_OPACITY = 0.8f;
    static final int FLAG_NOT_FOCUSABLE = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
    static final int FLAG_NOT_TOUCHABLE = WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
    static final int FLAG_NOT_TOUCH_MODAL = WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
    static final int FLAG_DIM_BEHIND = WindowManager.LayoutParams.FLAG_DIM_BEHIND;
    static final int TYPE_APPLICATION_OVERLAY = 2038;

    @SuppressWarnings("deprecation")
    static boolean isOverlayWindowType(int type) {
        return type == TYPE_APPLICATION_OVERLAY
            || type == WindowManager.LayoutParams.TYPE_PHONE
            || type == WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            || type == WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
            || type == WindowManager.LayoutParams.TYPE_PRIORITY_PHONE
            || type == WindowManager.LayoutParams.TYPE_SYSTEM_ERROR;
    }
    private static final int CUTOUT_SHORT_EDGES = 1;
    private static final int CUTOUT_ALWAYS = 3;

    private static final class SavedOverlayState {
        final int flags;
        final int width;
        final int height;
        final int appliedHiddenFlags;
        final int addedFlagsMask;
        final int clearedFlagsMask;
        final float dimAmount;

        SavedOverlayState(int flags, int width, int height, int appliedHiddenFlags,
                          int addedFlagsMask, int clearedFlagsMask, float dimAmount) {
            this.flags = flags;
            this.width = width;
            this.height = height;
            this.appliedHiddenFlags = appliedHiddenFlags;
            this.addedFlagsMask = addedFlagsMask;
            this.clearedFlagsMask = clearedFlagsMask;
            this.dimAmount = dimAmount;
        }
    }

    private static final WeakHashMap<Object, SavedOverlayState> SAVED_VISIBLE_STATES = new WeakHashMap<>();
    private static final WeakHashMap<Object, Boolean> ACTIVE_PASSTHROUGH_OVERLAYS = new WeakHashMap<>();

    private static volatile Field cachedCameraModeField;
    private static volatile boolean cameraModeFieldResolved;
    private static volatile int[] cachedEditorModes;

    private ChatHeadAction() { }

    /**
     * Resolves Android 12+ (API 31+) maximum obscuring opacity permitted for passthrough
     * {@code TYPE_APPLICATION_OVERLAY} windows without triggering {@code InputDispatcher}'s
     * untrusted-touch block on surrounding controls.
     */
    static float resolveMaxObscuringOpacity(Context context) {
        if (Build.VERSION.SDK_INT >= 31 && context != null) {
            try {
                float sysMax = Api31InputManager.getMaxObscuringOpacity(context);
                if (sysMax > 0.0f && sysMax <= 1.0f) {
                    return Math.min(sysMax, DEFAULT_MAX_OBSCURING_OPACITY);
                }
            } catch (Throwable ignored) { }
        }
        return DEFAULT_MAX_OBSCURING_OPACITY;
    }

    /**
     * Computes safe {@link WindowManager.LayoutParams#flags} for Mini Chat / Chat Head overlay
     * windows so surrounding controls remain interactive and hidden windows never steal input.
     */
    static int computeSafeOverlayFlags(int flags, int width, int height, boolean isVisible) {
        if (!isVisible) {
            return (flags | FLAG_NOT_TOUCHABLE | FLAG_NOT_FOCUSABLE)
                & ~(FLAG_NOT_TOUCH_MODAL | FLAG_DIM_BEHIND);
        }
        boolean notTouchable = (flags & FLAG_NOT_TOUCHABLE) != 0;
        if (notTouchable) {
            // Passthrough overlays must never hold input focus or render an obscuring dim scrim.
            return (flags | FLAG_NOT_FOCUSABLE) & ~FLAG_DIM_BEHIND;
        }
        boolean focusable = (flags & FLAG_NOT_FOCUSABLE) == 0;
        boolean fullScreen = (width == ViewGroup.LayoutParams.MATCH_PARENT
            && height == ViewGroup.LayoutParams.MATCH_PARENT);
        if (focusable && !fullScreen) {
            // Non-fullscreen focusable floating chats must stay non-touch-modal so taps outside
            // reach surrounding interface controls while keyboard input still works inside.
            return flags | FLAG_NOT_TOUCH_MODAL;
        }
        return flags;
    }

    /**
     * Exact AOSP {@code InputDispatcher} multi-overlay opacity cap:
     * when {@code activeCount >= 2} non-touchable overlays stack, ensures
     * {@code 1 - (1 - a)^n <= maxObscuringOpacity} so stacked Mini Chat surfaces never trigger
     * Android 12–18 untrusted-touch blocking on surrounding controls.
     */
    static float computeStackedOverlayOpacityCap(float maxObscuringOpacity, int activeCount) {
        float clampedMax = (maxObscuringOpacity > 0.0f && maxObscuringOpacity <= 1.0f)
            ? maxObscuringOpacity
            : DEFAULT_MAX_OBSCURING_OPACITY;
        if (activeCount <= 1) {
            return clampedMax;
        }
        double perLayer = 1.0d - Math.pow(Math.max(0.001d, 1.0d - clampedMax), 1.0d / activeCount);
        return (float) Math.max(0.05d, Math.min(clampedMax, perLayer - 0.01d));
    }

    /**
     * Computes safe {@link WindowManager.LayoutParams#alpha} so Android 12–18's untrusted-touch
     * filter never blocks taps to surrounding UI controls behind passthrough Mini Chat overlays.
     */
    static float computeSafeOverlayAlpha(
            int sdkInt,
            float currentAlpha,
            float maxObscuringOpacity,
            boolean isNotTouchable,
            boolean isVisible,
            boolean isEmptyTouchProxy
    ) {
        if (!isVisible) {
            return 0.0f;
        }
        float clampedMax = (maxObscuringOpacity > 0.0f && maxObscuringOpacity <= 1.0f)
            ? maxObscuringOpacity
            : DEFAULT_MAX_OBSCURING_OPACITY;
        if (isNotTouchable) {
            if (isEmptyTouchProxy) {
                return 0.0f;
            }
            float base = (currentAlpha <= 0.0f || Float.isNaN(currentAlpha)) ? 1.0f : currentAlpha;
            if (sdkInt >= 31) {
                return Math.min(base, clampedMax);
            }
            return base;
        }
        // Active touchable Mini Chat window: restore crisp 1.0f alpha if previously zeroed or capped.
        if ((currentAlpha <= clampedMax + 0.01f && currentAlpha >= 0.0f) || Float.isNaN(currentAlpha)) {
            return 1.0f;
        }
        return currentAlpha;
    }

    /**
     * Core Hide->Show state-preserving overlay sanitizer shared by runtime hooks and JVM unit tests.
     * {@code inoutFlagsWH} is {@code [flags, width, height]}; {@code inoutAlpha} is {@code [alpha]}.
     */
    static void applyOverlaySanitization(
            Object viewToken,
            int sdkInt,
            float maxOpacity,
            boolean isVisible,
            boolean isPlainViewClass,
            int[] inoutFlagsWH,
            float[] inoutAlpha
    ) {
        float[] dimIgnored = { 0.0f };
        applyOverlaySanitization(viewToken, sdkInt, maxOpacity, isVisible, isPlainViewClass, inoutFlagsWH, inoutAlpha, dimIgnored);
    }

    /**
     * Core Hide->Show bitmask-delta state-preserving overlay sanitizer shared by runtime hooks and JVM unit tests.
     * {@code inoutFlagsWH} is {@code [flags, width, height]}; {@code inoutAlpha} is {@code [alpha]};
     * {@code inoutDimAmount} is {@code [dimAmount]}.
     */
    static void applyOverlaySanitization(
            Object viewToken,
            int sdkInt,
            float maxOpacity,
            boolean isVisible,
            boolean isPlainViewClass,
            int[] inoutFlagsWH,
            float[] inoutAlpha,
            float[] inoutDimAmount
    ) {
        int origFlags = inoutFlagsWH[0];
        int origWidth = inoutFlagsWH[1];
        int origHeight = inoutFlagsWH[2];
        float origDim = (inoutDimAmount != null && inoutDimAmount.length > 0) ? inoutDimAmount[0] : 0.0f;

        if (isVisible && viewToken != null) {
            SavedOverlayState saved;
            synchronized (SAVED_VISIBLE_STATES) {
                saved = SAVED_VISIBLE_STATES.remove(viewToken);
            }
            if (saved != null) {
                if (origFlags == saved.appliedHiddenFlags) {
                    origFlags = saved.flags;
                } else {
                    // Preserve any unrelated host flag mutations (e.g. IME/rotation/keep-screen-on)
                    // while accurately undoing only the exact bits our hidden-state guard altered.
                    origFlags = (origFlags & ~saved.addedFlagsMask) | saved.clearedFlagsMask;
                }
                if (origWidth == 0 && origHeight == 0 && (saved.width != 0 || saved.height != 0)) {
                    origWidth = saved.width;
                    origHeight = saved.height;
                }
                if (origDim == 0.0f && saved.dimAmount > 0.0f && (origFlags & FLAG_DIM_BEHIND) != 0) {
                    origDim = saved.dimAmount;
                }
            }
        }

        int safeFlags = computeSafeOverlayFlags(origFlags, origWidth, origHeight, isVisible);
        if (!isVisible && viewToken != null) {
            synchronized (SAVED_VISIBLE_STATES) {
                if (!SAVED_VISIBLE_STATES.containsKey(viewToken)) {
                    int addedMask = safeFlags & ~origFlags;
                    int clearedMask = origFlags & ~safeFlags;
                    SAVED_VISIBLE_STATES.put(
                        viewToken,
                        new SavedOverlayState(origFlags, origWidth, origHeight, safeFlags, addedMask, clearedMask, origDim)
                    );
                }
            }
        }

        boolean notTouchable = (safeFlags & FLAG_NOT_TOUCHABLE) != 0;
        boolean isEmptyTouchProxy = (isPlainViewClass && notTouchable);
        int activePassthroughCount = 1;
        if (viewToken != null) {
            synchronized (ACTIVE_PASSTHROUGH_OVERLAYS) {
                if (isVisible && notTouchable && !isEmptyTouchProxy) {
                    ACTIVE_PASSTHROUGH_OVERLAYS.put(viewToken, Boolean.TRUE);
                    activePassthroughCount = ACTIVE_PASSTHROUGH_OVERLAYS.size();
                } else {
                    ACTIVE_PASSTHROUGH_OVERLAYS.remove(viewToken);
                }
            }
        }
        float effectiveMaxOpacity = computeStackedOverlayOpacityCap(maxOpacity, activePassthroughCount);
        inoutFlagsWH[0] = safeFlags;
        inoutFlagsWH[1] = isEmptyTouchProxy ? 0 : origWidth;
        inoutFlagsWH[2] = isEmptyTouchProxy ? 0 : origHeight;
        inoutAlpha[0] = computeSafeOverlayAlpha(
            sdkInt, inoutAlpha[0], effectiveMaxOpacity, notTouchable, isVisible, isEmptyTouchProxy
        );
        if (inoutDimAmount != null && inoutDimAmount.length > 0) {
            inoutDimAmount[0] = (!isVisible || notTouchable) ? 0.0f : origDim;
        }
    }

    static void clearSavedOverlayState(Object viewToken) {
        if (viewToken == null) return;
        synchronized (SAVED_VISIBLE_STATES) {
            SAVED_VISIBLE_STATES.remove(viewToken);
        }
        synchronized (ACTIVE_PASSTHROUGH_OVERLAYS) {
            ACTIVE_PASSTHROUGH_OVERLAYS.remove(viewToken);
        }
    }

    static void clearAllOverlayTrackingForTests() {
        synchronized (SAVED_VISIBLE_STATES) {
            SAVED_VISIBLE_STATES.clear();
        }
        synchronized (ACTIVE_PASSTHROUGH_OVERLAYS) {
            ACTIVE_PASSTHROUGH_OVERLAYS.clear();
        }
    }

    static boolean isTransparentEmptyProxyView(View view) {
        if (view == null) return false;
        if (view.getClass() == View.class) return true;
        if (view instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) view;
            if (vg.getBackground() != null) return false;
            int count = vg.getChildCount();
            for (int i = 0; i < count; i++) {
                View child = vg.getChildAt(i);
                if (child != null && child.getVisibility() == View.VISIBLE) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    /** Sanitizes a Mini Chat overlay {@link WindowManager.LayoutParams} in-place. */
    public static void sanitizeOverlayLayoutParams(Context context, View view, WindowManager.LayoutParams lp) {
        if (lp == null || !isOverlayWindowType(lp.type)) return;
        boolean isVisible = (view == null || view.getVisibility() == View.VISIBLE);
        boolean isEmptyProxy = isTransparentEmptyProxyView(view);
        float maxOpacity = resolveMaxObscuringOpacity(context);
        int[] fwh = { lp.flags, lp.width, lp.height };
        float[] alphaArr = { lp.alpha };
        float[] dimArr = { lp.dimAmount };
        applyOverlaySanitization(view, Build.VERSION.SDK_INT, maxOpacity, isVisible, isEmptyProxy, fwh, alphaArr, dimArr);
        lp.flags = fwh[0];
        lp.width = fwh[1];
        lp.height = fwh[2];
        lp.alpha = alphaArr[0];
        lp.dimAmount = dimArr[0];
        if (Build.VERSION.SDK_INT >= 30) {
            Api30Cutout.upgradeShortEdgesToAlways(lp);
        }
    }

    private static volatile WeakReference<Context> sOverlayContextRef = new WeakReference<>(null);

    /** Captures application context at entry of Zalo's overlay LayoutParams helper before D8 reuses p0. */
    public static void rememberOverlayContext(Context context) {
        if (context == null) return;
        Context app = context.getApplicationContext();
        sOverlayContextRef = new WeakReference<>(app != null ? app : context);
    }

    /** Hook invoked after Zalo's initial overlay LayoutParams helper finishes (D8-p0-reuse safe). */
    public static void sanitizeInitialOverlayParams(WindowManager.LayoutParams lp) {
        WeakReference<Context> ref = sOverlayContextRef;
        sanitizeOverlayLayoutParams(ref != null ? ref.get() : null, null, lp);
    }

    /** Hook invoked after Zalo's initial overlay LayoutParams helper finishes. */
    public static void sanitizeInitialOverlayParams(Context context, WindowManager.LayoutParams lp) {
        rememberOverlayContext(context);
        sanitizeOverlayLayoutParams(context, null, lp);
    }

    /** Drop-in replacement for {@link ViewManager#addView} inside Mini Chat overlay managers. */
    public static void safeAddOverlayView(ViewManager vm, View view, ViewGroup.LayoutParams rawLp) {
        if (vm == null || view == null) return;
        if (rawLp instanceof WindowManager.LayoutParams) {
            sanitizeOverlayLayoutParams(view.getContext(), view, (WindowManager.LayoutParams) rawLp);
        }
        try {
            vm.addView(view, rawLp);
        } catch (Throwable error) {
            ZaxorLog.w(Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES, TAG, "safeAddOverlayView failed", error);
        }
    }

    /** Drop-in replacement for {@link ViewManager#updateViewLayout} inside Mini Chat overlay managers. */
    public static void safeUpdateOverlayLayout(ViewManager vm, View view, ViewGroup.LayoutParams rawLp) {
        if (vm == null || view == null) return;
        if (rawLp instanceof WindowManager.LayoutParams) {
            sanitizeOverlayLayoutParams(view.getContext(), view, (WindowManager.LayoutParams) rawLp);
        }
        try {
            vm.updateViewLayout(view, rawLp);
        } catch (IllegalArgumentException detached) {
            ZaxorLog.swallowedOnce(Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES, TAG,
                "Ignored updateViewLayout on detached Mini Chat overlay", detached);
        } catch (Throwable error) {
            ZaxorLog.w(Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES, TAG, "safeUpdateOverlayLayout failed", error);
        }
    }

    /** Drop-in replacement for {@link ViewManager#removeView} preventing stale window crashes. */
    public static void safeRemoveOverlayView(ViewManager vm, View view) {
        if (vm == null || view == null) return;
        clearSavedOverlayState(view);
        try {
            vm.removeView(view);
        } catch (IllegalArgumentException ignored) {
        } catch (Throwable error) {
            ZaxorLog.swallowedOnce(Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES, TAG,
                "Ignored removeView error on Mini Chat overlay", error);
        }
    }

    /** Drop-in replacement for {@link WindowManager#removeViewImmediate} preventing stale window crashes. */
    public static void safeRemoveOverlayViewImmediate(WindowManager wm, View view) {
        if (wm == null || view == null) return;
        clearSavedOverlayState(view);
        try {
            wm.removeViewImmediate(view);
        } catch (IllegalArgumentException ignored) {
        } catch (Throwable error) {
            ZaxorLog.swallowedOnce(Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES, TAG,
                "Ignored removeViewImmediate error on Mini Chat overlay", error);
        }
    }

    /**
     * Drop-in replacement for {@link View#setVisibility(int)} on Mini Chat overlay roots so hiding
     * the floating chat immediately enforces passthrough flags and zero alpha on WindowManager.
     */
    public static void setOverlayVisibilityAndSync(View view, int visibility) {
        if (view == null) return;
        view.setVisibility(visibility);
        ViewGroup.LayoutParams rawLp = view.getLayoutParams();
        if (!(rawLp instanceof WindowManager.LayoutParams)) return;
        WindowManager.LayoutParams lp = (WindowManager.LayoutParams) rawLp;
        if (!isOverlayWindowType(lp.type)) return;
        Context ctx = view.getContext();
        sanitizeOverlayLayoutParams(ctx, view, lp);
        if (ctx != null && view.isAttachedToWindow()) {
            try {
                WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
                if (wm != null) {
                    wm.updateViewLayout(view, lp);
                }
            } catch (Throwable ignored) { }
        }
    }

    private static final class Api31InputManager {
        static float getMaxObscuringOpacity(Context context) {
            InputManager im = (InputManager) context.getSystemService(Context.INPUT_SERVICE);
            return im != null ? im.getMaximumObscuringOpacityForTouch() : DEFAULT_MAX_OBSCURING_OPACITY;
        }
    }

    private static final class Api30Cutout {
        static void upgradeShortEdgesToAlways(WindowManager.LayoutParams lp) {
            if (lp.layoutInDisplayCutoutMode == CUTOUT_SHORT_EDGES) {
                lp.layoutInDisplayCutoutMode = CUTOUT_ALWAYS;
            }
        }
    }

    /** Replaced at patch time with the mode field name on {@code CameraInputParams}. */
    private static String cameraModeFieldName() {
        return "";
    }

    /** Replaced at patch time with the editor-only mode array field name on {@code ZaloCameraView}. */
    private static String editorModesFieldName() {
        return "";
    }

    public static void registerMiniChatReceiver(Context context, BroadcastReceiver receiver, IntentFilter filter) {
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            context.registerReceiver(receiver, filter);
        }
    }

    public static boolean canObservePosture(Context context) {
        boolean allowed = Build.VERSION.SDK_INT < 31 || context.isUiContext();
        if (!allowed) ZaxorLog.i(Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES, TAG, "Skipping posture listener for non-UI context");
        return allowed;
    }

    /**
     * Android 11+ restricts live camera hardware access from background overlay services
     * ({@code MiniChatService}) when the app has no top-resumed foreground Activity. Gallery
     * photo/video editor modes ({@code editorModes}, normally 4 and 5) do not open the camera
     * hardware and should stay inside the mini chat overlay.
     */
    static boolean shouldRedirectCamera(int sdkInt, String viewClassName, int cameraMode, int[] editorModes) {
        if (sdkInt < 30 || !ZALO_CAMERA_VIEW_CLASS.equals(viewClassName)) return false;
        if (editorModes != null) {
            for (int editorMode : editorModes) {
                if (editorMode == cameraMode) return false;
            }
        }
        return true;
    }

    /**
     * Called from mini chat's view router before opening a view. Returns a cloned {@link Bundle}
     * when a live {@code ZaloCameraView} capture/video request should be redirected to the main
     * foreground Activity, or {@code null} to let the overlay handle the view itself.
     */
    public static Bundle prepareCameraRedirectBundle(Class<?> viewClass, Bundle bundle) {
        if (Build.VERSION.SDK_INT < 30 || viewClass == null) return null;
        String viewClassName = viewClass.getName();
        if (!ZALO_CAMERA_VIEW_CLASS.equals(viewClassName)) return null;

        int cameraMode = readCameraMode(bundle);
        int[] editorModes = readEditorModes(viewClass);
        if (!shouldRedirectCamera(Build.VERSION.SDK_INT, viewClassName, cameraMode, editorModes)) {
            return null;
        }
        ZaxorLog.i(
            Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES,
            TAG,
            "Redirecting mini chat camera to main activity mode=" + cameraMode
        );
        return bundle != null ? new Bundle(bundle) : new Bundle();
    }

    /**
     * Launches the redirected camera Intent from the mini chat service context with
     * {@link Intent#FLAG_ACTIVITY_NEW_TASK}. Returns {@code false} if launching fails so the
     * caller can fall back without crashing.
     */
    public static boolean launchRedirectIntent(Context context, Intent intent) {
        if (context == null || intent == null) return false;
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
            return true;
        } catch (Throwable error) {
            ZaxorLog.w(
                Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES,
                TAG,
                "Failed to redirect mini chat camera to main activity",
                error
            );
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private static int readCameraMode(Bundle bundle) {
        if (bundle == null) return 0;
        String fieldName = cameraModeFieldName();
        if (fieldName.isEmpty()) return 0;
        try {
            Parcelable params = bundle.getParcelable(EXTRA_INPUT_PARAMS);
            if (params == null) return 0;
            Field field;
            if (!cameraModeFieldResolved) {
                Field resolved = params.getClass().getDeclaredField(fieldName);
                resolved.setAccessible(true);
                cachedCameraModeField = resolved;
                cameraModeFieldResolved = true;
                field = resolved;
            } else {
                field = cachedCameraModeField;
            }
            return field != null ? field.getInt(params) : 0;
        } catch (Throwable error) {
            ZaxorLog.swallowedOnce(
                Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES,
                TAG,
                "Could not read mini chat camera mode",
                error
            );
            return 0;
        }
    }

    private static int[] readEditorModes(Class<?> viewClass) {
        int[] modes = cachedEditorModes;
        if (modes != null) return modes;
        String fieldName = editorModesFieldName();
        if (!fieldName.isEmpty()) {
            try {
                Field field = viewClass.getDeclaredField(fieldName);
                field.setAccessible(true);
                Object value = field.get(null);
                if (value instanceof int[]) {
                    int[] resolved = (int[]) value;
                    cachedEditorModes = resolved;
                    return resolved;
                }
            } catch (Throwable error) {
                ZaxorLog.swallowedOnce(
                    Patch.CHAT_HEADS_INSTEAD_OF_ANDROID_BUBBLES,
                    TAG,
                    "Could not read camera editor modes",
                    error
                );
            }
        }
        cachedEditorModes = DEFAULT_EDITOR_MODES;
        return DEFAULT_EDITOR_MODES;
    }
}
