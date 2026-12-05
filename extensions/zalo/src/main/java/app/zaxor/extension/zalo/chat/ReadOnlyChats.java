package app.zaxor.extension.zalo.chat;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.buglog.ZaxorLog;
import app.zaxor.extension.zalo.settings.ZaxorPrefs;
import app.zaxor.extension.zalo.shared.ZaloEnv;
import app.zaxor.extension.zalo.ui.ZaloUi;

/**
 * Lets the user long-press any conversation in the Messages tab to toggle Read-only mode,
 * hiding the composer, reaction picker, quick-heart, and call buttons to prevent accidental sends.
 */
public final class ReadOnlyChats {
    private static final String TAG = "ReadOnlyChats";
    public static final int MENU_ITEM_ID = 0x5A58524F; // "ZXRO"
    private static volatile boolean activeConvLocked;

    private ReadOnlyChats() { }

    public static boolean isFeatureEnabled(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.READ_ONLY_CHATS, true);
    }

    private static String prefsKey(Context context) {
        String account = ZaloEnv.currentAccount(Patch.READ_ONLY_CHATS);
        return ZaxorPrefs.READ_ONLY_CHAT_IDS + (account == null || account.isEmpty() ? "default" : account);
    }

    public static boolean isChatLocked(Context context, String convId) {
        if (context == null || convId == null || convId.isEmpty()) return false;
        if (!isFeatureEnabled(context)) return false;
        Set<String> locked = ZaxorPrefs.of(context).getStringSet(prefsKey(context), Collections.emptySet());
        return locked != null && locked.contains(convId);
    }

    public static boolean toggleChatLock(Context context, String convId) {
        if (context == null || convId == null || convId.isEmpty()) return false;
        SharedPreferences prefs = ZaxorPrefs.of(context);
        String key = prefsKey(context);
        Set<String> current = prefs.getStringSet(key, Collections.emptySet());
        Set<String> updated = new HashSet<>(current != null ? current : Collections.emptySet());
        boolean nowLocked;
        if (updated.contains(convId)) {
            updated.remove(convId);
            nowLocked = false;
        } else {
            updated.add(convId);
            nowLocked = true;
        }
        prefs.edit().putStringSet(key, updated).apply();
        ZaxorLog.i(Patch.READ_ONLY_CHATS, TAG, "toggle locked=" + nowLocked + " total=" + updated.size());
        return nowLocked;
    }

    /** Appends the "Lock read-only" / "Unlock read-only" action to the conversation long-press menu. */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void appendMenuItem(List items, Object menuView, Object conversationRow) {
        if (items == null || menuView == null || conversationRow == null) return;
        try {
            Context context = extractContext(menuView);
            if (context == null || !isFeatureEnabled(context)) return;
            String convId = extractConvId(conversationRow);
            if (convId == null || convId.isEmpty()) return;

            boolean locked = isChatLocked(context, convId);
            boolean vietnamese = ZaloEnv.isVietnamese(Patch.READ_ONLY_CHATS, context);
            String title = locked
                ? (vietnamese ? "Mở khóa chỉ đọc" : "Disable read-only")
                : (vietnamese ? "Khóa chỉ đọc" : "Enable read-only");
            boolean dark = ZaloUi.isDarkMode(context);
            Drawable icon = ZaloUi.zdsIcon(context, locked ? "unlock" : "lock", dark);

            ClassLoader cl = menuView.getClass().getClassLoader();
            Class<?> itemCls = cl.loadClass("hnj");
            Class<?> typeCls = cl.loadClass("knj");
            Class<?> badgeCls = cl.loadClass("v91");
            Object normalType = Enum.valueOf((Class<Enum>) typeCls, "NORMAL");
            Constructor<?> ctor = itemCls.getDeclaredConstructor(
                int.class, Drawable.class, String.class, boolean.class, badgeCls, typeCls, int.class
            );
            ctor.setAccessible(true);
            Object item = ctor.newInstance(MENU_ITEM_ID, icon, title, true, null, normalType, 0);
            items.add(item);
        } catch (Throwable failure) {
            ZaxorLog.swallowedOnce(Patch.READ_ONLY_CHATS, TAG, "appendMenuItem failed", failure);
        }
    }

    /**
     * Runs at the entry of {@code ConversationContextMenuView.Y6()}. Returns {@code true} when
     * the clicked item is our Read-only toggle and has been handled.
     */
    public static boolean handleMenuClick(Object menuView) {
        if (menuView == null) return false;
        try {
            Field clickedField = findField(menuView.getClass(), "I1");
            Object clicked = clickedField.get(menuView);
            if (clicked == null) return false;
            Object idObj = clicked.getClass().getMethod("getId").invoke(clicked);
            if (!(idObj instanceof Integer) || ((Integer) idObj) != MENU_ITEM_ID) return false;

            Context context = extractContext(menuView);
            Object row = findField(menuView.getClass(), "E1").get(menuView);
            String convId = extractConvId(row);
            if (context != null && convId != null && !convId.isEmpty()) {
                boolean locked = toggleChatLock(context, convId);
                boolean vietnamese = ZaloEnv.isVietnamese(Patch.READ_ONLY_CHATS, context);
                String toast = locked
                    ? (vietnamese ? "Đã khóa chỉ đọc hội thoại này" : "Read-only mode enabled")
                    : (vietnamese ? "Đã mở khóa chỉ đọc" : "Read-only mode disabled");
                Toast.makeText(context, toast, Toast.LENGTH_SHORT).show();
            }
            dismissMenu(menuView);
            return true;
        } catch (Throwable failure) {
            ZaxorLog.swallowedOnce(Patch.READ_ONLY_CHATS, TAG, "handleMenuClick failed", failure);
            return false;
        }
    }

    public static void applyInputBar(View inputBar, String convId) {
        if (inputBar == null || convId == null) {
            activeConvLocked = false;
            return;
        }
        try {
            Context context = inputBar.getContext();
            activeConvLocked = isChatLocked(context, convId);
            if (!activeConvLocked) return;
            if (!(inputBar instanceof ViewGroup)) {
                inputBar.setVisibility(View.GONE);
                return;
            }
            ViewGroup group = (ViewGroup) inputBar;
            if (group.findViewWithTag("zaxor-readonly-banner") != null) return;
            for (int i = 0; i < group.getChildCount(); i++) {
                group.getChildAt(i).setVisibility(View.GONE);
            }
            boolean dark = ZaloUi.isDarkMode(context, inputBar);
            boolean vietnamese = ZaloEnv.isVietnamese(Patch.READ_ONLY_CHATS, context);
            int bg = dark ? 0xFF1A1D24 : 0xFFF4F6FA;
            int border = dark ? 0xFF2B303B : 0xFFE3E7EE;
            int textColor = dark ? 0xFFB8C0CC : 0xFF525A68;
            int badgeBg = dark ? 0x33FF4D6A : 0x22D92638;
            int accentColor = dark ? 0xFFFF6B81 : 0xFFC8102E;

            LinearLayout banner = new LinearLayout(context);
            banner.setTag("zaxor-readonly-banner");
            banner.setOrientation(LinearLayout.HORIZONTAL);
            banner.setGravity(Gravity.CENTER);
            banner.setBackgroundColor(bg);
            banner.setClickable(true);
            banner.setFocusable(true);
            int padV = dp(context, 13);
            int padH = dp(context, 16);
            banner.setPadding(padH, padV, padH, padV);

            TextView badge = new TextView(context);
            badge.setText(vietnamese ? "CHỈ ĐỌC" : "READ ONLY");
            badge.setTextColor(accentColor);
            badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            badge.setTypeface(Typeface.DEFAULT_BOLD);
            badge.setPadding(dp(context, 7), dp(context, 2), dp(context, 7), dp(context, 2));
            GradientDrawable pill = new GradientDrawable();
            pill.setCornerRadius(dp(context, 10));
            pill.setColor(badgeBg);
            badge.setBackground(pill);
            LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            badgeLp.setMarginEnd(dp(context, 8));
            banner.addView(badge, badgeLp);

            TextView label = new TextView(context);
            label.setText(vietnamese
                ? "Nhấn giữ hội thoại ở danh sách để mở khóa"
                : "Long-press chat in list to unlock");
            label.setTextColor(textColor);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            banner.addView(label);

            View divider = new View(context);
            divider.setBackgroundColor(border);

            LinearLayout wrapper = new LinearLayout(context);
            wrapper.setOrientation(LinearLayout.VERTICAL);
            wrapper.addView(divider, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(context, 1)));
            wrapper.addView(banner, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            group.addView(wrapper, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        } catch (Throwable failure) {
            ZaxorLog.swallowedOnce(Patch.READ_ONLY_CHATS, TAG, "applyInputBar failed", failure);
        }
    }

    public static void applyReactionPicker(View picker) {
        if (picker != null && activeConvLocked) {
            picker.setVisibility(View.GONE);
        }
    }

    public static boolean shouldHideQuickHeart() {
        return activeConvLocked;
    }

    public static void applyActionBarButton(View button, int resId) {
        if (!activeConvLocked || button == null || resId == 0) return;
        try {
            String name = button.getResources().getResourceEntryName(resId).toLowerCase(Locale.ROOT);
            if (name.contains("call") || name.contains("video") || name.contains("add_member")
                    || name.contains("user_plus") || name.contains("invite")) {
                button.setVisibility(View.GONE);
            }
        } catch (Throwable ignored) { }
    }

    private static Context extractContext(Object menuView) {
        try {
            Method m = findMethod(menuView.getClass(), "P5");
            Object res = m.invoke(menuView);
            if (res instanceof Context) return (Context) res;
        } catch (Throwable ignored) { }
        try {
            Method m = findMethod(menuView.getClass(), "getContext");
            Object res = m.invoke(menuView);
            if (res instanceof Context) return (Context) res;
        } catch (Throwable ignored) { }
        return ZaloEnv.appContext(Patch.READ_ONLY_CHATS);
    }

    private static String extractConvId(Object row) {
        if (row == null) return null;
        try {
            Object val = findMethod(row.getClass(), "e").invoke(row);
            return val instanceof String ? (String) val : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void dismissMenu(Object menuView) {
        try {
            findMethod(menuView.getClass(), "K4").invoke(menuView);
        } catch (Throwable ignored) { }
    }

    private static Method findMethod(Class<?> cls, String name, Class<?>... params) throws NoSuchMethodException {
        for (Class<?> cur = cls; cur != null; cur = cur.getSuperclass()) {
            try {
                Method m = cur.getDeclaredMethod(name, params);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) { }
        }
        throw new NoSuchMethodException(cls.getName() + "." + name);
    }

    private static Field findField(Class<?> cls, String name) throws NoSuchFieldException {
        for (Class<?> cur = cls; cur != null; cur = cur.getSuperclass()) {
            try {
                Field f = cur.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(cls.getName() + "." + name);
    }

    private static int dp(Context context, float value) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, context.getResources().getDisplayMetrics()));
    }
}
