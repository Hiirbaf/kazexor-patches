package app.zaxor.extension.messenger;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.os.Build;
import android.text.Editable;
import android.view.ActionMode;
import android.view.Display;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.PathInterpolator;
import android.view.animation.TranslateAnimation;
import android.widget.EditText;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Runtime helpers for Appearance, Navigation, Emoji, Orientation, Refresh Rate,
 * Menu Blur, Chat Transitions, Thin Story Rings, Custom Home Header, Chat Preview,
 * Bold/Italic Unicode Selection Formatting, and Search Clutter Filtering.
 */
@SuppressWarnings("unused")
public final class MessengerAppearanceNavHelpers {
    private static final int MENU_ID_BOLD = 0x5A01B01D;
    private static final int MENU_ID_ITALIC = 0x5A011A1C;

    private static volatile File cachedMetaEmojiFontFile;
    private static volatile Typeface cachedSystemEmojiTypeface;
    private static final Set<Object> STORY_RING_DRAWABLES =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static final Map<Window, Integer> SAVED_DISPLAY_MODES =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<EditText> BOUND_TEXT_STYLE_FIELDS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private MessengerAppearanceNavHelpers() {}

    // ── Bottom Tab Configuration, Labels, Badges & Show Menu Tab ────────────

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void filterAndInjectTabs(List list) {
        if (list == null || list.isEmpty()) return;
        try {
            Object sample = list.get(0);
            if (!(sample instanceof Enum<?>)) return;
            Class<?> enumCls = ((Enum<?>) sample).getDeclaringClass();
            Object[] constants = enumCls.getEnumConstants();

            boolean hideStories = MessengerSettings.isActive(MessengerPatchFeature.HIDE_STORIES_TAB);
            boolean hidePeople = MessengerSettings.isActive(MessengerPatchFeature.HIDE_PEOPLE_TAB);
            boolean hideNotif = MessengerSettings.isActive(MessengerPatchFeature.HIDE_NOTIFICATIONS_TAB);
            boolean hideAi = MessengerSettings.isActive(MessengerPatchFeature.REMOVE_META_AI);

            Iterator it = list.iterator();
            while (it.hasNext()) {
                Object item = it.next();
                if (!(item instanceof Enum<?>)) continue;
                String name = ((Enum<?>) item).name();
                if ((hideStories && "MONTAGE".equals(name))
                        || (hidePeople && "PEOPLE".equals(name))
                        || (hideNotif && "JEWEL".equals(name))
                        || (hideAi && ("AI".equals(name) || "MUSE".equals(name)))) {
                    it.remove();
                }
            }

            if (MessengerSettings.isActive(MessengerPatchFeature.SHOW_HIDDEN_TABS) && constants != null) {
                if (MessengerSettings.isShowTabPeople() && !hidePeople) {
                    Object people = findEnumByName(constants, "PEOPLE");
                    if (people != null && !list.contains(people)) {
                        list.add(Math.min(1, list.size()), people);
                    }
                }
                if (MessengerSettings.isShowTabInstants()) {
                    Object creation = findEnumByName(constants, "CREATION");
                    if (creation != null && !list.contains(creation)) {
                        list.add((list.size() + 1) / 2, creation);
                    }
                }
                if (MessengerSettings.isShowTabMenu()) {
                    Object more = findEnumByName(constants, "MORE");
                    if (more != null && !list.contains(more)) {
                        list.add(more);
                    }
                }
                if (MessengerSettings.isShowTabSettings()) {
                    Object meSetting = findEnumByName(constants, "ME_SETTING");
                    if (meSetting != null && !list.contains(meSetting)) {
                        list.add(meSetting);
                    }
                }
            }
        } catch (Throwable t) {
            MessengerLogger.w("filterAndInjectTabs skipped: " + t.getMessage());
        }
    }

    private static Object findEnumByName(Object[] constants, String name) {
        for (Object c : constants) {
            if (c instanceof Enum<?> && name.equals(((Enum<?>) c).name())) return c;
        }
        return null;
    }

    public static boolean shouldShowMenuTab(boolean stockValue) {
        if (MessengerSettings.isActive(MessengerPatchFeature.SHOW_HIDDEN_TABS)
                && MessengerSettings.isShowTabMenu()) {
            return true;
        }
        return stockValue;
    }

    public static String filterTabLabel(String stockTitle) {
        if (MessengerSettings.isActive(MessengerPatchFeature.HIDE_TAB_LABELS)) {
            return "";
        }
        return stockTitle;
    }

    public static boolean shouldHideTabBadge(String tabId) {
        return MessengerSettings.isActive(MessengerPatchFeature.HIDE_TAB_BADGES);
    }

    public static boolean filterFacebookTabBadge(boolean stockShowBadge) {
        if (MessengerSettings.isActive(MessengerPatchFeature.HIDE_TAB_BADGES)) {
            return false;
        }
        return stockShowBadge;
    }

    // ── Use System Emoji ────────────────────────────────────────────────────

    public static void recordMetaEmojiFontFile(File fontFile) {
        if (fontFile != null && fontFile.isFile()) {
            cachedMetaEmojiFontFile = fontFile;
            cachedSystemEmojiTypeface = null;
        }
    }

    public static Typeface resolveEmojiTypeface(Typeface stock) {
        if (!MessengerSettings.isActive(MessengerPatchFeature.USE_SYSTEM_EMOJI)) {
            return stock;
        }
        Typeface cached = cachedSystemEmojiTypeface;
        if (cached != null) return cached;
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                File sysEmoji = findSystemEmojiFont();
                if (sysEmoji != null) {
                    Typeface.CustomFallbackBuilder builder =
                            new Typeface.CustomFallbackBuilder(
                                    new FontFamily.Builder(new Font.Builder(sysEmoji).build()).build());
                    File meta = cachedMetaEmojiFontFile;
                    if (meta != null && meta.isFile()) {
                        try {
                            builder.addCustomFallback(
                                    new FontFamily.Builder(new Font.Builder(meta).build()).build());
                        } catch (Throwable ignored) {}
                    }
                    Typeface built = builder.build();
                    cachedSystemEmojiTypeface = built;
                    return built;
                }
            }
            return Typeface.DEFAULT;
        } catch (Throwable t) {
            MessengerLogger.w("resolveEmojiTypeface fallback: " + t.getMessage());
            return Typeface.DEFAULT;
        }
    }

    private static File findSystemEmojiFont() {
        String[] candidates = {
                "/system/fonts/NotoColorEmoji.ttf",
                "/system/fonts/SamsungColorEmoji.ttf",
                "/system/fonts/AndroidEmoji.ttf"
        };
        for (String p : candidates) {
            File f = new File(p);
            if (f.isFile() && f.canRead()) return f;
        }
        return null;
    }

    public static CharSequence filterEmojiSnippet(CharSequence stock) {
        if (stock == null || !MessengerSettings.isActive(MessengerPatchFeature.USE_SYSTEM_EMOJI)) {
            return stock;
        }
        String s = stock.toString();
        if (s.indexOf('\uDB80') >= 0 && s.contains("\uDB80\uDC00")) {
            return s.replace("\uDB80\uDC00", "\uD83D\uDC4D");
        }
        return stock;
    }

    // ── Allow Landscape ─────────────────────────────────────────────────────

    public static boolean filterPortraitLock(boolean stockLocked, Activity activity) {
        if (!stockLocked || !MessengerSettings.isActive(MessengerPatchFeature.ALLOW_LANDSCAPE)) {
            return stockLocked;
        }
        if (activity != null) {
            String n = activity.getClass().getName();
            if (n.contains("Rtc") || n.contains("Camera") || n.contains("Montage") || n.contains("Payment")) {
                return stockLocked;
            }
        }
        return false;
    }

    public static int filterMediaOrientation(int stockOrientation) {
        if (MessengerSettings.isActive(MessengerPatchFeature.ALLOW_LANDSCAPE)) {
            // SCREEN_ORIENTATION_PORTRAIT (1) or SENSOR_PORTRAIT (7) -> UNSPECIFIED (-1)
            if (stockOrientation == 1 || stockOrientation == 7 || stockOrientation == 12) {
                return -1;
            }
        }
        return stockOrientation;
    }

    // ── Screen Refresh Rate (0 DEX Hooks — Called From ActivityLifecycleCallbacks) ──

    public static void applyRefreshRate(Activity activity) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        Window window = activity.getWindow();
        if (window == null) return;
        try {
            if (!MessengerSettings.isActive(MessengerPatchFeature.SCREEN_REFRESH_RATE)) {
                Integer saved = SAVED_DISPLAY_MODES.remove(window);
                if (saved != null) {
                    WindowManager.LayoutParams lp = window.getAttributes();
                    if (lp.preferredDisplayModeId != saved) {
                        lp.preferredDisplayModeId = saved;
                        window.setAttributes(lp);
                    }
                }
                return;
            }
            int targetHz = MessengerSettings.getRefreshRateHz();
            if (targetHz == 0) return;

            Display display = (Build.VERSION.SDK_INT >= 30)
                    ? activity.getDisplay()
                    : activity.getWindowManager().getDefaultDisplay();
            if (display == null) return;
            Display.Mode current = display.getMode();
            Display.Mode[] modes = display.getSupportedModes();
            if (current == null || modes == null || modes.length == 0) return;

            Display.Mode best = null;
            float bestDiff = Float.MAX_VALUE;
            float bestHz = -1f;
            for (Display.Mode m : modes) {
                if (m.getPhysicalWidth() != current.getPhysicalWidth()
                        || m.getPhysicalHeight() != current.getPhysicalHeight()) {
                    continue;
                }
                float hz = m.getRefreshRate();
                if (targetHz < 0) {
                    if (hz > bestHz) {
                        bestHz = hz;
                        best = m;
                    }
                } else {
                    float diff = Math.abs(hz - targetHz);
                    if (diff < bestDiff) {
                        bestDiff = diff;
                        best = m;
                    }
                }
            }
            if (best == null) return;
            WindowManager.LayoutParams lp = window.getAttributes();
            if (!SAVED_DISPLAY_MODES.containsKey(window)) {
                SAVED_DISPLAY_MODES.put(window, lp.preferredDisplayModeId);
            }
            if (lp.preferredDisplayModeId != best.getModeId()) {
                lp.preferredDisplayModeId = best.getModeId();
                window.setAttributes(lp);
            }
        } catch (Throwable t) {
            MessengerLogger.w("applyRefreshRate skipped: " + t.getMessage());
        }
    }

    // ── Blur Behind Menus (Android 12+ Native GPU Blur) ─────────────────────

    public static void onDialogStarted(Dialog dialog) {
        if (dialog == null || Build.VERSION.SDK_INT < 31
                || !MessengerSettings.isActive(MessengerPatchFeature.BLUR_BEHIND_MENUS)) {
            return;
        }
        try {
            Window w = dialog.getWindow();
            if (w == null) return;
            WindowManager.LayoutParams lp = w.getAttributes();
            if (lp == null) return;
            boolean dims = (lp.flags & WindowManager.LayoutParams.FLAG_DIM_BEHIND) != 0 && lp.dimAmount > 0f;
            if (!dims) return;

            int radiusPx = Math.max(16, (int) (24f * dialog.getContext().getResources().getDisplayMetrics().density));
            boolean appliedCrossWindow = tryApplyWindowBlur(dialog.getContext(), w, lp, radiusPx);
            if (!appliedCrossWindow) {
                Activity host = MessengerRuntime.getCurrentActivity();
                if (host != null && host.getWindow() != null) {
                    applyRenderEffectBlur(host.getWindow().getDecorView(), w.getDecorView(), radiusPx);
                }
            }
        } catch (Throwable t) {
            MessengerLogger.w("onDialogStarted blur skipped: " + t.getMessage());
        }
    }

    public static void onReactionsBarCreated(View menuView) {
        if (menuView == null || Build.VERSION.SDK_INT < 31
                || !MessengerSettings.isActive(MessengerPatchFeature.BLUR_BEHIND_MENUS)) {
            return;
        }
        try {
            int radiusPx = Math.max(16, (int) (22f * menuView.getResources().getDisplayMetrics().density));
            if (menuView.getParent() instanceof ViewGroup) {
                ViewGroup parent = (ViewGroup) menuView.getParent();
                for (int i = 0; i < parent.getChildCount(); i++) {
                    View child = parent.getChildAt(i);
                    if (child != null && child != menuView) {
                        applyRenderEffectBlur(child, menuView, radiusPx);
                    }
                }
            }
        } catch (Throwable ignored) {}
    }

    private static boolean tryApplyWindowBlur(Context ctx, Window w, WindowManager.LayoutParams lp, int radiusPx) {
        try {
            WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
            if (wm == null) return false;
            Method isEnabled = WindowManager.class.getMethod("isCrossWindowBlurEnabled");
            if (!Boolean.TRUE.equals(isEnabled.invoke(wm))) return false;
            int flagBlurBehind = WindowManager.LayoutParams.class.getField("FLAG_BLUR_BEHIND").getInt(null);
            w.addFlags(flagBlurBehind);
            Method setRadius = WindowManager.LayoutParams.class.getMethod("setBlurBehindRadius", int.class);
            setRadius.invoke(lp, radiusPx);
            if (lp.dimAmount > 0.25f) lp.dimAmount = 0.25f;
            w.setAttributes(lp);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void applyRenderEffectBlur(final View targetToBlur, final View lifecycleOwner, int radiusPx) {
        if (targetToBlur == null || lifecycleOwner == null || Build.VERSION.SDK_INT < 31) return;
        try {
            Class<?> renderEffectCls = Class.forName("android.graphics.RenderEffect");
            Class<?> tileModeCls = Class.forName("android.graphics.Shader$TileMode");
            Object clamp = tileModeCls.getField("CLAMP").get(null);
            Method createBlur = renderEffectCls.getMethod("createBlurEffect", float.class, float.class, tileModeCls);
            Object effect = createBlur.invoke(null, (float) radiusPx, (float) radiusPx, clamp);
            final Method setRenderEffect = View.class.getMethod("setRenderEffect", renderEffectCls);
            setRenderEffect.invoke(targetToBlur, effect);
            lifecycleOwner.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                @Override public void onViewAttachedToWindow(View v) {}
                @Override public void onViewDetachedFromWindow(View v) {
                    try {
                        setRenderEffect.invoke(targetToBlur, new Object[]{null});
                    } catch (Throwable ignored) {}
                    v.removeOnAttachStateChangeListener(this);
                }
            });
        } catch (Throwable ignored) {}
    }

    // ── Slide Chats In and Out ──────────────────────────────────────────────

    /**
     * @param role 1 = chat fragment (MsysThreadViewFragment / ThreadViewFragment), 2 = inbox fragment
     */
    public static Animation createSlideAnimation(int role, int transit, boolean enter) {
        if (!MessengerSettings.isActive(MessengerPatchFeature.SLIDE_CHAT_TRANSITIONS)) {
            return null;
        }
        try {
            PathInterpolator interp = new PathInterpolator(0.2f, 0f, 0f, 1f);
            if (role == 1) {
                TranslateAnimation anim = enter
                        ? new TranslateAnimation(
                                Animation.RELATIVE_TO_SELF, 1.0f, Animation.RELATIVE_TO_SELF, 0.0f,
                                Animation.RELATIVE_TO_SELF, 0.0f, Animation.RELATIVE_TO_SELF, 0.0f)
                        : new TranslateAnimation(
                                Animation.RELATIVE_TO_SELF, 0.0f, Animation.RELATIVE_TO_SELF, 1.0f,
                                Animation.RELATIVE_TO_SELF, 0.0f, Animation.RELATIVE_TO_SELF, 0.0f);
                anim.setDuration(enter ? 280L : 230L);
                anim.setInterpolator(interp);
                anim.setZAdjustment(Animation.ZORDER_TOP);
                return anim;
            } else if (role == 2) {
                TranslateAnimation anim = enter
                        ? new TranslateAnimation(
                                Animation.RELATIVE_TO_SELF, -0.22f, Animation.RELATIVE_TO_SELF, 0.0f,
                                Animation.RELATIVE_TO_SELF, 0.0f, Animation.RELATIVE_TO_SELF, 0.0f)
                        : new TranslateAnimation(
                                Animation.RELATIVE_TO_SELF, 0.0f, Animation.RELATIVE_TO_SELF, -0.22f,
                                Animation.RELATIVE_TO_SELF, 0.0f, Animation.RELATIVE_TO_SELF, 0.0f);
                anim.setDuration(enter ? 230L : 280L);
                anim.setInterpolator(interp);
                return anim;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    // ── Thin Story Rings (and Ring Suppression When Stories Tray Is Hidden) ─

    public static void registerStoryRingDrawable(Object drawable) {
        if (drawable != null) {
            STORY_RING_DRAWABLES.add(drawable);
        }
    }

    public static void drawStoryRingArc(
            Canvas canvas,
            RectF oval,
            float startAngle,
            float sweepAngle,
            boolean useCenter,
            Paint paint,
            Object drawable
    ) {
        if (canvas == null || oval == null || paint == null) return;
        if (drawable != null && STORY_RING_DRAWABLES.contains(drawable)) {
            if (MessengerSettings.isActive(MessengerPatchFeature.HIDE_STORIES_TRAY)) {
                return;
            }
            if (MessengerSettings.isActive(MessengerPatchFeature.THIN_STORY_RINGS)) {
                float origWidth = paint.getStrokeWidth();
                float scale = MessengerSettings.getStoryRingPct() / 100f;
                paint.setStrokeWidth(Math.max(1f, origWidth * scale));
                try {
                    canvas.drawArc(oval, startAngle, sweepAngle, useCenter, paint);
                } finally {
                    paint.setStrokeWidth(origWidth);
                }
                return;
            }
        }
        canvas.drawArc(oval, startAngle, sweepAngle, useCenter, paint);
    }

    // ── Custom Home Header ──────────────────────────────────────────────────

    public static Drawable dressHomeHeaderDrawable(Drawable stockDrawable) {
        if (!MessengerSettings.isActive(MessengerPatchFeature.CUSTOM_HOME_HEADER)) {
            return stockDrawable;
        }
        String text = MessengerSettings.getHomeHeaderText();
        if (text.isEmpty()) return stockDrawable;
        return new CustomHeaderTextDrawable(stockDrawable, text, MessengerSettings.isHomeHeaderCentered());
    }

    private static final class CustomHeaderTextDrawable extends Drawable {
        private final Drawable fallback;
        private final String label;
        private final boolean centered;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        CustomHeaderTextDrawable(Drawable fallback, String label, boolean centered) {
            this.fallback = fallback;
            this.label = label;
            this.centered = centered;
            paint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            paint.setColor(0xFF0A66FF);
        }

        @Override
        public void draw(Canvas canvas) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float textSize = Math.max(36f, Math.min(b.height() * 0.72f, 72f));
            paint.setTextSize(textSize);
            Paint.FontMetrics fm = paint.getFontMetrics();
            float baseline = b.exactCenterY() - (fm.ascent + fm.descent) / 2f;
            float x;
            if (centered) {
                paint.setTextAlign(Paint.Align.CENTER);
                x = b.exactCenterX();
            } else {
                paint.setTextAlign(Paint.Align.LEFT);
                x = b.left;
            }
            canvas.drawText(label, x, baseline, paint);
        }

        @Override public int getIntrinsicWidth() {
            return fallback != null ? fallback.getIntrinsicWidth() : -1;
        }

        @Override public int getIntrinsicHeight() {
            return fallback != null ? fallback.getIntrinsicHeight() : -1;
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
        @SuppressWarnings("deprecation")
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }

    // ── Chat Preview Long Press & Bigger Scrollable Preview ─────────────────

    public static boolean overrideTypingInChatList(boolean stockValue) {
        return stockValue || MessengerSettings.isActive(MessengerPatchFeature.TYPING_IN_CHAT_LIST);
    }

    public static boolean overrideChatPreviewFlag(boolean stockValue) {
        return stockValue || MessengerSettings.isActive(MessengerPatchFeature.CHAT_PREVIEW_LONG_PRESS);
    }

    public static boolean overrideChatPreviewColdFlag(boolean stockValue) {
        if (MessengerSettings.isActive(MessengerPatchFeature.CHAT_PREVIEW_LONG_PRESS)) {
            return false;
        }
        return stockValue;
    }

    public static int previewHeight(int stockHeight, int maxAvailable) {
        if (!MessengerSettings.isActive(MessengerPatchFeature.CHAT_PREVIEW_LONG_PRESS) || maxAvailable <= 0) {
            return stockHeight;
        }
        return Math.max(stockHeight, Math.round(maxAvailable * 0.65f));
    }

    public static int previewLeast(int stockLeast, int previewHeight) {
        if (!MessengerSettings.isActive(MessengerPatchFeature.CHAT_PREVIEW_LONG_PRESS)) {
            return stockLeast;
        }
        return Math.max(stockLeast, previewHeight);
    }

    public static void attachPreviewScrollForwarder(final View tapLayer) {
        if (tapLayer == null || !MessengerSettings.isActive(MessengerPatchFeature.CHAT_PREVIEW_LONG_PRESS)) {
            return;
        }
        final int slop = ViewConfiguration.get(tapLayer.getContext()).getScaledTouchSlop();
        tapLayer.setOnTouchListener(new View.OnTouchListener() {
            private float downY;
            private boolean dragging;

            @Override
            public boolean onTouch(View v, MotionEvent ev) {
                if (!MessengerSettings.isActive(MessengerPatchFeature.CHAT_PREVIEW_LONG_PRESS)) {
                    return false;
                }
                View underlying = findSiblingChatView(v);
                if (underlying == null) return false;
                int act = ev.getActionMasked();
                if (act == MotionEvent.ACTION_DOWN) {
                    downY = ev.getY();
                    dragging = false;
                    underlying.dispatchTouchEvent(ev);
                    return false;
                }
                if (act == MotionEvent.ACTION_MOVE) {
                    if (!dragging && Math.abs(ev.getY() - downY) > slop) {
                        dragging = true;
                    }
                    if (dragging) {
                        underlying.dispatchTouchEvent(ev);
                        return true;
                    }
                }
                if (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_CANCEL) {
                    if (dragging) {
                        underlying.dispatchTouchEvent(ev);
                        dragging = false;
                        return true;
                    }
                }
                return false;
            }
        });
    }

    private static View findSiblingChatView(View tapLayer) {
        if (!(tapLayer.getParent() instanceof ViewGroup)) return null;
        ViewGroup parent = (ViewGroup) tapLayer.getParent();
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (child != null && child != tapLayer) return child;
        }
        return null;
    }

    // ── Bold & Italic Unicode Selection Menu ────────────────────────────────

    public static void onTextFieldSelected(View view) {
        if (!(view instanceof EditText)
                || !MessengerSettings.isActive(MessengerPatchFeature.BOLD_ITALIC_TEXT)) {
            return;
        }
        final EditText et = (EditText) view;
        if (!BOUND_TEXT_STYLE_FIELDS.add(et)) return;
        final ActionMode.Callback prev = et.getCustomSelectionActionModeCallback();
        et.setCustomSelectionActionModeCallback(new ActionMode.Callback() {
            @Override
            public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                boolean ok = prev == null || prev.onCreateActionMode(mode, menu);
                if (MessengerSettings.isActive(MessengerPatchFeature.BOLD_ITALIC_TEXT)) {
                    if (menu.findItem(MENU_ID_BOLD) == null) {
                        menu.add(Menu.NONE, MENU_ID_BOLD, 10, MessengerI18n.t("Đậm", "Bold"));
                    }
                    if (menu.findItem(MENU_ID_ITALIC) == null) {
                        menu.add(Menu.NONE, MENU_ID_ITALIC, 11, MessengerI18n.t("Nghiêng", "Italic"));
                    }
                }
                return ok;
            }

            @Override
            public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
                return prev != null && prev.onPrepareActionMode(mode, menu);
            }

            @Override
            public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                int id = item.getItemId();
                if (id == MENU_ID_BOLD || id == MENU_ID_ITALIC) {
                    applyUnicodeStyle(et, id == MENU_ID_BOLD);
                    mode.finish();
                    return true;
                }
                return prev != null && prev.onActionItemClicked(mode, item);
            }

            @Override
            public void onDestroyActionMode(ActionMode mode) {
                if (prev != null) prev.onDestroyActionMode(mode);
            }
        });
    }

    private static void applyUnicodeStyle(EditText et, boolean bold) {
        int start = et.getSelectionStart();
        int end = et.getSelectionEnd();
        if (start < 0 || end <= start) return;
        Editable ed = et.getText();
        if (ed == null) return;
        String src = ed.subSequence(start, end).toString();
        String styled = toUnicodeStyled(src, bold);
        ed.replace(start, end, styled);
    }

    /**
     * Converts ASCII letters & digits to Mathematical Sans-Serif Bold or Italic Unicode glyphs.
     */
    static String toUnicodeStyled(String input, boolean bold) {
        if (input == null || input.isEmpty()) return "";
        StringBuilder sb = new StringBuilder(input.length() * 2);
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            int cp = -1;
            if (c >= 'A' && c <= 'Z') {
                cp = (bold ? 0x1D5D4 : 0x1D608) + (c - 'A');
            } else if (c >= 'a' && c <= 'z') {
                cp = (bold ? 0x1D5EE : 0x1D622) + (c - 'a');
            } else if (bold && c >= '0' && c <= '9') {
                cp = 0x1D7EC + (c - '0');
            }
            if (cp > 0) {
                sb.append(Character.toChars(cp));
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // ── Declutter / Search / Emoji / Calls Miscellaneous Bridges ──────────────

    public static boolean shouldHideInstantsButton() {
        return MessengerSettings.isActive(MessengerPatchFeature.HIDE_INSTANTS_BUTTON);
    }

    public static Object filterCreateStoryTile(Object ownTile) {
        if (MessengerSettings.isActive(MessengerPatchFeature.HIDE_CREATE_STORY_TILE)) {
            return null;
        }
        return ownTile;
    }

    public static boolean shouldHideCallGames() {
        return MessengerSettings.isActive(MessengerPatchFeature.HIDE_CALL_GAMES);
    }

    public static boolean shouldKeepSearchBar() {
        return MessengerSettings.isActive(MessengerPatchFeature.KEEP_SEARCH_BAR);
    }

    public static boolean filterRedesignedEmojiDrawer(boolean stockEnabled) {
        if (MessengerSettings.isActive(MessengerPatchFeature.RESTORE_OLD_EMOJI_DRAWER)) {
            return false;
        }
        return stockEnabled;
    }

    public static String filterEmojiSearchMode(String mode) {
        if ("expression_search".equals(mode)
                && MessengerSettings.isActive(MessengerPatchFeature.RESTORE_OLD_EMOJI_DRAWER)) {
            return "expression";
        }
        return mode;
    }

    public static List<?> filterViewProfileAction(List<?> actions) {
        if (actions == null || actions.isEmpty()
                || !MessengerSettings.isActive(MessengerPatchFeature.HIDE_VIEW_PROFILE_BUTTON)) {
            return actions;
        }
        List<Object> kept = new ArrayList<>(actions.size());
        boolean removed = false;
        for (Object item : actions) {
            if (item instanceof Enum<?> && "VIEW_PROFILE".equals(((Enum<?>) item).name())) {
                removed = true;
                continue;
            }
            kept.add(item);
        }
        return removed ? kept : actions;
    }

    public static Object filterSearchSectionItems(Object sectionEnum, Object listObj) {
        if (!(listObj instanceof List<?>)) return listObj;
        boolean hideClutter = MessengerSettings.isActive(MessengerPatchFeature.HIDE_SEARCH_CLUTTER);
        boolean hideAi = MessengerSettings.isActive(MessengerPatchFeature.REMOVE_META_AI);
        if (!hideClutter && !hideAi) return listObj;
        try {
            if (sectionEnum instanceof Enum<?>) {
                String name = ((Enum<?>) sectionEnum).name();
                boolean dropAll = (hideClutter && ("NULL_STATE_SUGGESTIONS".equals(name)
                        || "NULL_STATE_RECENTLY_VIEWED_REELS".equals(name)
                        || "SERVER_MORE_PEOPLE".equals(name)
                        || "NON_CONTACT".equals(name)
                        || "DISCOVER_PEOPLE".equals(name)))
                        || ((hideClutter || hideAi) && ("NULL_STATE_AI_BOTS".equals(name)
                        || "AI_BOTS".equals(name) || "META_AI".equals(name)));
                if (dropAll) {
                    return copyImmutable(listObj, Collections.emptyList());
                }
            }
            List<?> orig = (List<?>) listObj;
            if (orig.isEmpty()) return listObj;
            List<Object> kept = new ArrayList<>(orig.size());
            boolean removed = false;
            for (Object item : orig) {
                if (shouldDropSearchRow(item, hideClutter, hideAi)) {
                    removed = true;
                    continue;
                }
                kept.add(item);
            }
            return removed ? copyImmutable(listObj, kept) : listObj;
        } catch (Throwable t) {
            MessengerLogger.w("filterSearchSectionItems skipped: " + t.getMessage());
            return listObj;
        }
    }

    public static Object filterPymkSearchList(Object listObj) {
        if (!(listObj instanceof List<?>)
                || !MessengerSettings.isActive(MessengerPatchFeature.HIDE_SEARCH_CLUTTER)) {
            return listObj;
        }
        try {
            return copyImmutable(listObj, Collections.emptyList());
        } catch (Throwable ignored) {
            return listObj;
        }
    }

    private static boolean shouldDropSearchRow(Object item, boolean hideClutter, boolean hideAi) {
        if (item == null) return false;
        try {
            for (Class<?> c = item.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (f.getType().isEnum()) {
                        f.setAccessible(true);
                        Object v = f.get(item);
                        if (v instanceof Enum<?>) {
                            String n = ((Enum<?>) v).name();
                            if ((hideClutter || hideAi) && ("AI_BOT".equals(n) || "META_AI".equals(n) || "AI_AGENT".equals(n))) {
                                return true;
                            }
                            if (hideClutter && ("NON_CONTACT".equals(n) || "SERVER_MORE_PEOPLE".equals(n))) {
                                return true;
                            }
                        }
                    }
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static Object copyImmutable(Object origList, List<?> items) throws Exception {
        if (origList.getClass().getName().contains("ImmutableList")) {
            Class<?> imm = Class.forName("com.google.common.collect.ImmutableList",
                    false, origList.getClass().getClassLoader());
            return imm.getMethod("copyOf", Iterable.class).invoke(null, items);
        }
        return items;
    }
}
