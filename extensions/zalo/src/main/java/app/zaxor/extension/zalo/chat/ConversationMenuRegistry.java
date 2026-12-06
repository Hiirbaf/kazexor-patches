package app.zaxor.extension.zalo.chat;

import android.content.Context;
import android.graphics.drawable.Drawable;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.buglog.ZaxorLog;
import app.zaxor.extension.zalo.shared.ZaloEnv;

/**
 * Shared coordinator for Zaxor items appended to Zalo's conversation long-press menu
 * ({@code ConversationContextMenuView}). Allows Read-only chats, Clean chat list, and
 * Biometric chat lock to coexist on the same menu hook without competing or colliding.
 */
public final class ConversationMenuRegistry {
    private static final String TAG = "ConversationMenuRegistry";

    public interface Contributor {
        /** Appends zero or more menu items created via {@link #createItem} into {@code items}. */
        void appendItems(List<Object> items, Object menuView, Context context, String convId, Object conversationRow);

        /** Handles a click on {@code itemId}; returns true when consumed. */
        boolean handleClick(int itemId, Object menuView, Context context, String convId, Object conversationRow);
    }

    private static final CopyOnWriteArrayList<Contributor> CONTRIBUTORS = new CopyOnWriteArrayList<>();

    private ConversationMenuRegistry() { }

    public static void register(Contributor contributor) {
        if (contributor != null && !CONTRIBUTORS.contains(contributor)) {
            CONTRIBUTORS.add(contributor);
        }
    }

    /** Hooked once after {@code ConversationContextMenuView.Z6(Lxeq;)} builds the native item list. */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void appendAll(List items, Object menuView, Object conversationRow) {
        if (items == null || menuView == null || conversationRow == null) return;
        try {
            ensureDefaultsRegistered();
            Context context = extractContext(menuView);
            if (context == null) return;
            String convId = extractConvId(conversationRow);
            if (convId == null || convId.isEmpty()) return;
            for (Contributor contributor : CONTRIBUTORS) {
                try {
                    contributor.appendItems((List<Object>) items, menuView, context, convId, conversationRow);
                } catch (Throwable failure) {
                    ZaxorLog.swallowedOnce(Patch.CORE, TAG, "contributor append failed", failure);
                }
            }
        } catch (Throwable failure) {
            ZaxorLog.swallowedOnce(Patch.CORE, TAG, "appendAll failed", failure);
        }
    }

    /** Hooked once at the start of {@code ConversationContextMenuView.Y6()}. Returns true if handled. */
    public static boolean handleClick(Object menuView) {
        if (menuView == null) return false;
        try {
            ensureDefaultsRegistered();
            Field clickedField = findField(menuView.getClass(), "I1");
            Object clicked = clickedField.get(menuView);
            if (clicked == null) return false;
            Object idObj = clicked.getClass().getMethod("getId").invoke(clicked);
            if (!(idObj instanceof Integer)) return false;
            int itemId = (Integer) idObj;

            Context context = extractContext(menuView);
            Object row = findField(menuView.getClass(), "E1").get(menuView);
            String convId = extractConvId(row);
            for (Contributor contributor : CONTRIBUTORS) {
                try {
                    if (contributor.handleClick(itemId, menuView, context, convId, row)) {
                        dismissMenu(menuView);
                        return true;
                    }
                } catch (Throwable failure) {
                    ZaxorLog.swallowedOnce(Patch.CORE, TAG, "contributor click failed", failure);
                }
            }
            return false;
        } catch (Throwable failure) {
            ZaxorLog.swallowedOnce(Patch.CORE, TAG, "handleClick failed", failure);
            return false;
        }
    }

    /** Builds a native Zalo popover menu row ({@code hnj}) compatible with 26.12.01. */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static Object createItem(Object menuView, int itemId, Drawable icon, String title) throws Exception {
        ClassLoader cl = menuView.getClass().getClassLoader();
        Class<?> itemCls = cl.loadClass("hnj");
        Class<?> typeCls = cl.loadClass("knj");
        Class<?> badgeCls = cl.loadClass("v91");
        Object normalType = Enum.valueOf((Class<Enum>) typeCls, "NORMAL");
        Constructor<?> ctor = itemCls.getDeclaredConstructor(
            int.class, Drawable.class, String.class, boolean.class, badgeCls, typeCls, int.class
        );
        ctor.setAccessible(true);
        return ctor.newInstance(itemId, icon, title, true, null, normalType, 0);
    }

    public static Context extractContext(Object menuView) {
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
        return ZaloEnv.appContext(Patch.CORE);
    }

    private static volatile Class<?> cachedConvRowClass;
    private static volatile Method cachedConvIdMethod;

    public static String extractConvId(Object row) {
        if (row == null) return null;
        try {
            Class<?> cls = row.getClass();
            Method m = cachedConvIdMethod;
            if (m == null || cachedConvRowClass != cls) {
                m = findMethod(cls, "e");
                cachedConvRowClass = cls;
                cachedConvIdMethod = m;
            }
            Object val = m.invoke(row);
            return val instanceof String ? (String) val : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static void dismissMenu(Object menuView) {
        try {
            findMethod(menuView.getClass(), "K4").invoke(menuView);
        } catch (Throwable ignored) { }
    }

    /** Baked to {@code true} by {@code ReadOnlyChatsPatch} when applied. */
    public static boolean isReadOnlyPatchApplied() {
        return false;
    }

    /** Baked to {@code true} by {@code CleanChatListPatch} when applied. */
    public static boolean isCleanChatListPatchApplied() {
        return false;
    }

    /** Baked to {@code true} by {@code BiometricAppLockPatch} when applied. */
    public static boolean isBiometricPatchApplied() {
        return false;
    }

    private static volatile boolean defaultsRegistered;

    private static void ensureDefaultsRegistered() {
        if (defaultsRegistered) return;
        synchronized (ConversationMenuRegistry.class) {
            if (defaultsRegistered) return;
            defaultsRegistered = true;
            if (isReadOnlyPatchApplied()) tryRegister("app.zaxor.extension.zalo.chat.ReadOnlyChats");
            if (isCleanChatListPatchApplied()) tryRegister("app.zaxor.extension.zalo.messages.CleanChatList");
            if (isBiometricPatchApplied()) tryRegister("app.zaxor.extension.zalo.passcode.BiometricLock");
        }
    }

    private static void tryRegister(String className) {
        try {
            Class<?> cls = Class.forName(className, true, ConversationMenuRegistry.class.getClassLoader());
            Method m = cls.getDeclaredMethod("registerMenuContributor");
            m.invoke(null);
        } catch (Throwable ignored) {
            // Patch not applied or contributor absent in this build.
        }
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
}
