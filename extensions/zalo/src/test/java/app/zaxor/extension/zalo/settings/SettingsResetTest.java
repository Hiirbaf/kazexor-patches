package app.zaxor.extension.zalo.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SettingsResetTest {
    @Test
    public void resetsOnlyUserConfigurableKeysAndPreservesPrivateData() {
        Map<String, Object> all = new LinkedHashMap<>();
        all.put(ZaxorPrefs.HIDE_TYPING, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_VOICE_RECORDING, Boolean.TRUE);
        all.put(ZaxorPrefs.MESSAGE_SHIELD, Boolean.TRUE);
        all.put(ZaxorPrefs.EXACT_TIMESTAMPS, Boolean.TRUE);
        all.put(ZaxorPrefs.KEEP_SCREEN_ON_IN_CHAT, Boolean.TRUE);
        all.put(ZaxorPrefs.CONFIRM_STICKER_SEND, Boolean.TRUE);
        all.put(ZaxorPrefs.NOTIFICATION_HISTORY, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_FRIEND_SUGGESTIONS, Boolean.TRUE);
        all.put(ZaxorPrefs.SEND_ORIGINAL_PHOTOS, Boolean.FALSE);
        all.put(ZaxorPrefs.AUTO_HIDE_KEYBOARD, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_IN_RECENTS, Boolean.TRUE);
        all.put(ZaxorPrefs.PARTIAL_TEXT_COPY, Boolean.TRUE);
        all.put(ZaxorPrefs.DISABLE_VIDEO_AUTOPLAY, Boolean.TRUE);
        all.put(ZaxorPrefs.DISABLE_AUTOPLAY_STICKERS, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_STORIES, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_BIRTHDAY_HUB, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_CHAT_TOOLTIPS, Boolean.TRUE);
        all.put(ZaxorPrefs.BLOCK_RATING_PROMPTS, Boolean.TRUE);
        all.put(ZaxorPrefs.CLEAN_GLOBAL_SEARCH, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_ZCLOUD_PROMPTS, Boolean.TRUE);
        all.put(ZaxorPrefs.DISABLE_CHAT_EFFECTS, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_TIMELINE_ZVIDEO_TAB, Boolean.TRUE);
        all.put(ZaxorPrefs.HIDE_CHAT_LIST_CALL_BUTTON, Boolean.TRUE);
        all.put(ZaxorPrefs.EXPAND_MULTI_SELECT_LIMIT, Boolean.TRUE);
        all.put(ZaxorPrefs.BOOST_CALL_VOLUME, Boolean.TRUE);
        all.put(ZaxorPrefs.CHAT_TEXT_COLOR_ENABLED, Boolean.TRUE);
        all.put(ZaxorPrefs.CHAT_TEXT_COLOR_OUT, 0xFFE53935);
        all.put(ZaxorPrefs.CHAT_TEXT_COLOR_IN, 0xFF00C853);
        all.put(ZaxorPrefs.CHAT_TEXT_COLOR_LINK, 0xFF2962FF);
        all.put(ZaxorPrefs.CHAT_BUBBLE_COLOR_OUT, 0xFF1A3A5C);
        all.put(ZaxorPrefs.CHAT_BUBBLE_COLOR_IN, 0xFF22262C);
        all.put(ZaxorPrefs.HIGH_QUALITY_VOICE, Boolean.TRUE);
        all.put(ZaxorPrefs.DISABLE_BUILT_IN_DOH, Boolean.TRUE);
        all.put(ZaxorPrefs.UNLOCK_CHAT_LABELS, Boolean.TRUE);
        all.put(ZaxorPrefs.ENABLE_GROUP_NICKNAMES, Boolean.TRUE);
        all.put(ZaxorPrefs.RESTORE_PROFILE_MUSIC, Boolean.TRUE);
        all.put(ZaxorPrefs.APP_FONT_SCALE_PERCENT, 121);
        all.put(ZaxorPrefs.BLOCK_BACKGROUND_TRACKERS, Boolean.TRUE);
        all.put(ZaxorPrefs.DISABLE_AUTO_SHARE_PROFILE, Boolean.TRUE);
        all.put(ZaxorPrefs.DISABLE_TIMELINE_PRECACHE_RELOAD, Boolean.TRUE);
        all.put(ZaxorPrefs.ENHANCE_VIDEO_CALLS, Boolean.TRUE);
        all.put(ZaxorPrefs.UNLOCK_MY_CLOUD_PINNING, Boolean.TRUE);
        all.put(ZaxorPrefs.KEEP_DISAPPEARING_MESSAGES, Boolean.TRUE);
        all.put(ZaxorPrefs.ENABLE_E2EE_EVERYWHERE, Boolean.TRUE);
        all.put(ZaxorPrefs.SHARE_HIDDEN_STICKER_PACKS, Boolean.TRUE);
        all.put(ZaxorPrefs.NOTIFICATION_COOLDOWN_SEC, 30);
        all.put(ZaxorPrefs.SETTINGS_LABEL, "Custom");

        // Private / account-scoped / device-local keys MUST be preserved.
        all.put("recalled_ids_acct1", new HashSet<>(Arrays.asList("1")));
        all.put("notif_history_meta", "keep");
        all.put("custom_notification_sound", "zaxor-sound-notif.audio");
        all.put("custom_ringtone", "zaxor-sound-ring.audio");
        all.put(ZaxorPrefs.READ_ONLY_CHAT_IDS + "12345", new HashSet<>(Arrays.asList("c1")));
        all.put(ZaxorPrefs.MUTE_ALL_GROUP_OVERRIDE + "12345:group_1", "block");
        all.put(ZaxorPrefs.OA_MUTED_UIDS + "12345", new HashSet<>(Arrays.asList("oa1")));
        all.put(ZaxorPrefs.FEEDBACK_ANON_ID, "salt");
        all.put(ZaxorPrefs.BUG_LOG_EXIT_SEEN, 123L);
        all.put(ZaxorPrefs.UPDATE_LAST_CHECK, 456L);
        all.put(ZaxorPrefs.SAVED_ONLINE_SHARING, Boolean.TRUE);
        all.put(ZaxorPrefs.CALL_RECORDING_FOLDER, "content://uri");
        all.put(ZaxorPrefs.APP_ICON, "glitch");
        all.put("zvault_token", "secret");

        List<String> toRemove = SettingsReset.keysToReset(all);
        assertEquals(47, toRemove.size());
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_TYPING));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_VOICE_RECORDING));
        assertTrue(toRemove.contains(ZaxorPrefs.MESSAGE_SHIELD));
        assertTrue(toRemove.contains(ZaxorPrefs.EXACT_TIMESTAMPS));
        assertTrue(toRemove.contains(ZaxorPrefs.KEEP_SCREEN_ON_IN_CHAT));
        assertTrue(toRemove.contains(ZaxorPrefs.CONFIRM_STICKER_SEND));
        assertTrue(toRemove.contains(ZaxorPrefs.NOTIFICATION_HISTORY));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_FRIEND_SUGGESTIONS));
        assertTrue(toRemove.contains(ZaxorPrefs.SEND_ORIGINAL_PHOTOS));
        assertTrue(toRemove.contains(ZaxorPrefs.AUTO_HIDE_KEYBOARD));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_IN_RECENTS));
        assertTrue(toRemove.contains(ZaxorPrefs.PARTIAL_TEXT_COPY));
        assertTrue(toRemove.contains(ZaxorPrefs.DISABLE_VIDEO_AUTOPLAY));
        assertTrue(toRemove.contains(ZaxorPrefs.DISABLE_AUTOPLAY_STICKERS));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_STORIES));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_BIRTHDAY_HUB));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_CHAT_TOOLTIPS));
        assertTrue(toRemove.contains(ZaxorPrefs.BLOCK_RATING_PROMPTS));
        assertTrue(toRemove.contains(ZaxorPrefs.CLEAN_GLOBAL_SEARCH));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_ZCLOUD_PROMPTS));
        assertTrue(toRemove.contains(ZaxorPrefs.DISABLE_CHAT_EFFECTS));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_TIMELINE_ZVIDEO_TAB));
        assertTrue(toRemove.contains(ZaxorPrefs.HIDE_CHAT_LIST_CALL_BUTTON));
        assertTrue(toRemove.contains(ZaxorPrefs.EXPAND_MULTI_SELECT_LIMIT));
        assertTrue(toRemove.contains(ZaxorPrefs.BOOST_CALL_VOLUME));
        assertTrue(toRemove.contains(ZaxorPrefs.CHAT_TEXT_COLOR_ENABLED));
        assertTrue(toRemove.contains(ZaxorPrefs.CHAT_TEXT_COLOR_OUT));
        assertTrue(toRemove.contains(ZaxorPrefs.CHAT_TEXT_COLOR_IN));
        assertTrue(toRemove.contains(ZaxorPrefs.CHAT_TEXT_COLOR_LINK));
        assertTrue(toRemove.contains(ZaxorPrefs.CHAT_BUBBLE_COLOR_OUT));
        assertTrue(toRemove.contains(ZaxorPrefs.CHAT_BUBBLE_COLOR_IN));
        assertTrue(toRemove.contains(ZaxorPrefs.HIGH_QUALITY_VOICE));
        assertTrue(toRemove.contains(ZaxorPrefs.DISABLE_BUILT_IN_DOH));
        assertTrue(toRemove.contains(ZaxorPrefs.UNLOCK_CHAT_LABELS));
        assertTrue(toRemove.contains(ZaxorPrefs.ENABLE_GROUP_NICKNAMES));
        assertTrue(toRemove.contains(ZaxorPrefs.RESTORE_PROFILE_MUSIC));
        assertTrue(toRemove.contains(ZaxorPrefs.APP_FONT_SCALE_PERCENT));
        assertTrue(toRemove.contains(ZaxorPrefs.BLOCK_BACKGROUND_TRACKERS));
        assertTrue(toRemove.contains(ZaxorPrefs.DISABLE_AUTO_SHARE_PROFILE));
        assertTrue(toRemove.contains(ZaxorPrefs.DISABLE_TIMELINE_PRECACHE_RELOAD));
        assertTrue(toRemove.contains(ZaxorPrefs.ENHANCE_VIDEO_CALLS));
        assertTrue(toRemove.contains(ZaxorPrefs.UNLOCK_MY_CLOUD_PINNING));
        assertTrue(toRemove.contains(ZaxorPrefs.KEEP_DISAPPEARING_MESSAGES));
        assertTrue(toRemove.contains(ZaxorPrefs.ENABLE_E2EE_EVERYWHERE));
        assertTrue(toRemove.contains(ZaxorPrefs.SHARE_HIDDEN_STICKER_PACKS));
        assertTrue(toRemove.contains(ZaxorPrefs.NOTIFICATION_COOLDOWN_SEC));
        assertTrue(toRemove.contains(ZaxorPrefs.SETTINGS_LABEL));

        assertFalse(toRemove.contains("recalled_ids_acct1"));
        assertFalse(toRemove.contains("notif_history_meta"));
        assertFalse(toRemove.contains("custom_notification_sound"));
        assertFalse(toRemove.contains("custom_ringtone"));
        assertFalse(toRemove.contains(ZaxorPrefs.READ_ONLY_CHAT_IDS + "12345"));
        assertFalse(toRemove.contains(ZaxorPrefs.MUTE_ALL_GROUP_OVERRIDE + "12345:group_1"));
        assertFalse(toRemove.contains(ZaxorPrefs.OA_MUTED_UIDS + "12345"));
        assertFalse(toRemove.contains(ZaxorPrefs.FEEDBACK_ANON_ID));
        assertFalse(toRemove.contains(ZaxorPrefs.APP_ICON));
        assertFalse(toRemove.contains("zvault_token"));
    }

    @Test
    public void handlesNullAndEmptyMaps() {
        assertTrue(SettingsReset.keysToReset(null).isEmpty());
        assertTrue(SettingsReset.keysToReset(Collections.emptyMap()).isEmpty());
    }
}
