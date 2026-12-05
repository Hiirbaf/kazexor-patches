package app.zaxor.extension.zalo.chat;

import android.content.Context;

import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.settings.ZaxorPrefs;
import app.zaxor.extension.zalo.shared.ZaloEnv;

/** Simple on/off chat options read by the chat patches. */
public final class ChatOptions {
    private ChatOptions() { }

    public static boolean isReactionEnabled(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.REACTION, true);
    }

    public static boolean isTypingHidden(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.HIDE_TYPING, false);
    }

    public static boolean isReadReceiptsHidden(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.HIDE_READ_RECEIPTS, false);
    }

    public static boolean isMarkAsReadButtonShown(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.SHOW_MARK_AS_READ_BUTTON, true);
    }

    public static boolean isDeliveryReceiptsHidden(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.HIDE_DELIVERY_RECEIPTS, false);
    }

    /** "Text formatting toolbar": shows the Aa button and sends toolbar styles as rich text. */
    public static boolean isRichTextEnabled(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.RICH_TEXT, true);
    }

    public static boolean isConversationProtectionBypassed(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.BYPASS_CONVERSATION_PROTECTION, true);
    }

    /** Strip FLAG_SECURE globally across Zalo windows, media viewers, and chat heads; default on. */
    public static boolean isGlobalFlagSecureBypassed() {
        Context context = ZaloEnv.appContext(Patch.BYPASS_CONVERSATION_PROTECTION);
        return context == null || ZaxorPrefs.bool(context, ZaxorPrefs.BYPASS_GLOBAL_FLAG_SECURE, true);
    }
}
