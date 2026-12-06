package app.zaxor.extension.zalo.chat;

import android.content.Context;
import android.view.View;

import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.settings.ZaxorPrefs;
import app.zaxor.extension.zalo.shared.ZaloEnv;

/** Simple on/off chat options read by the chat patches. */
public final class ChatOptions {
    private ChatOptions() { }

    /** Zalo SendTypingUseCase request type for text typing. */
    public static final int TYPING_EVENT_TEXT = 0;
    /** Zalo SendTypingUseCase request type for voice recording ("Recording voice..."). */
    public static final int TYPING_EVENT_VOICE = 2;

    public static boolean isReactionEnabled(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.REACTION, true);
    }

    public static boolean isTypingHidden(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.HIDE_TYPING, false);
    }

    public static boolean isVoiceRecordingHidden(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.HIDE_VOICE_RECORDING, false);
    }

    /** Returns true when outgoing typing/recording activity of {@code eventType} should be suppressed. */
    public static boolean shouldHideTypingEvent(Context context, int eventType) {
        return shouldHideTypingEvent(eventType, isTypingHidden(context), isVoiceRecordingHidden(context));
    }

    /** Pure decision helper for unit tests. */
    public static boolean shouldHideTypingEvent(int eventType, boolean hideTextTyping, boolean hideVoiceRecording) {
        if (eventType == TYPING_EVENT_TEXT) return hideTextTyping;
        if (eventType == TYPING_EVENT_VOICE) return hideVoiceRecording;
        return false;
    }

    public static boolean isKeepScreenOnEnabled(Context context) {
        return ZaxorPrefs.bool(context, ZaxorPrefs.KEEP_SCREEN_ON_IN_CHAT, false);
    }

    /** Applies the "Keep screen on in chat" preference to the ChatView root view (auto-cleared on detach). */
    public static void applyKeepScreenOn(View root) {
        if (root == null) return;
        root.setKeepScreenOn(isKeepScreenOnEnabled(root.getContext()));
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

    /** Unlock and select native original photo quality by default; default on. */
    public static boolean isOriginalPhotoQualityEnabled() {
        Context context = ZaloEnv.appContext(Patch.SEND_PHOTOS_IN_ORIGINAL_QUALITY);
        return context == null || ZaxorPrefs.bool(context, ZaxorPrefs.SEND_ORIGINAL_PHOTOS, true);
    }
}
