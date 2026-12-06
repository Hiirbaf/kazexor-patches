package app.zaxor.extension.zalo.chat;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ChatOptionsTest {
    @Test
    public void hidesTextAndVoiceRecordingIndependently() {
        // Both off -> nothing blocked.
        assertFalse(ChatOptions.shouldHideTypingEvent(ChatOptions.TYPING_EVENT_TEXT, false, false));
        assertFalse(ChatOptions.shouldHideTypingEvent(ChatOptions.TYPING_EVENT_VOICE, false, false));

        // Text only -> blocks 0, allows 2.
        assertTrue(ChatOptions.shouldHideTypingEvent(ChatOptions.TYPING_EVENT_TEXT, true, false));
        assertFalse(ChatOptions.shouldHideTypingEvent(ChatOptions.TYPING_EVENT_VOICE, true, false));

        // Voice only -> allows 0, blocks 2.
        assertFalse(ChatOptions.shouldHideTypingEvent(ChatOptions.TYPING_EVENT_TEXT, false, true));
        assertTrue(ChatOptions.shouldHideTypingEvent(ChatOptions.TYPING_EVENT_VOICE, false, true));

        // Both on -> blocks 0 and 2, leaves unknown types untouched.
        assertTrue(ChatOptions.shouldHideTypingEvent(ChatOptions.TYPING_EVENT_TEXT, true, true));
        assertTrue(ChatOptions.shouldHideTypingEvent(ChatOptions.TYPING_EVENT_VOICE, true, true));
        assertFalse(ChatOptions.shouldHideTypingEvent(1, true, true));
        assertFalse(ChatOptions.shouldHideTypingEvent(99, true, true));
    }
}
