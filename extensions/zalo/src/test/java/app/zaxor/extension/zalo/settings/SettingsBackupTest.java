package app.zaxor.extension.zalo.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class SettingsBackupTest {
    @Test
    public void roundTripAllSupportedTypesAndFiltersPrivateKeys() {
        Map<String, Object> input = new LinkedHashMap<>();
        input.put(ZaxorPrefs.KEEP_RECALLED_MESSAGES, Boolean.TRUE);
        input.put(ZaxorPrefs.HIDE_READ_RECEIPTS, Boolean.FALSE);
        input.put(ZaxorPrefs.MESSAGE_INPUT_LINES, 8);
        input.put(ZaxorPrefs.BACKUP_INTERVAL_HOURS, 6);
        input.put(ZaxorPrefs.NAV_TAB_ORDER, "MESSAGE,ME,TIMELINE");
        input.put(ZaxorPrefs.NAV_START_TAB, "ME");
        input.put(ZaxorPrefs.SETTINGS_LABEL, "C\u00e0i \u0111\u1eb7t \"Zaxor\"\nVi\u1ec7t");
        input.put("custom_long", 1234567890123L);
        input.put("custom_float", 2.5f);
        input.put("custom_set", new HashSet<>(Arrays.asList("alpha", "beta")));

        // Private / transient / device-local keys MUST be excluded.
        input.put("recalled_ids_abc123", new HashSet<>(Arrays.asList("secret")));
        input.put("oa_flag_f2_migrated:460900200", Boolean.TRUE);
        input.put(ZaxorPrefs.OA_MUTED_UIDS + "123", new HashSet<>(Arrays.asList("oa1")));
        input.put(ZaxorPrefs.READ_ONLY_CHAT_IDS + "123", new HashSet<>(Arrays.asList("c1")));
        input.put(ZaxorPrefs.MUTE_ALL_GROUP_OVERRIDE + "123:group_9", "block");
        input.put(ZaxorPrefs.FEEDBACK_ANON_ID, "salt123");
        input.put(ZaxorPrefs.BUG_LOG_EXIT_SEEN, 999L);
        input.put(ZaxorPrefs.UPDATE_LAST_CHECK, 888L);
        input.put("custom_font", "font.ttf");
        input.put(ZaxorPrefs.CALL_RECORDING_FOLDER, "content://tree/1");
        input.put("zvault_key", "sensitive");

        String json = SettingsBackup.exportToJson(input, "2.5.0");
        assertFalse(json.contains("recalled_ids_abc123"));
        assertFalse(json.contains("oa_flag_f2_migrated"));
        assertFalse(json.contains("460900200"));
        assertFalse(json.contains("mute_all_override"));
        assertFalse(json.contains("feedback_anon_id"));
        assertFalse(json.contains("zvault_key"));
        assertFalse(json.contains("custom_font"));

        SettingsBackup.ParseResult parsed = SettingsBackup.parseBackupJson(json);
        assertTrue(parsed.isOk());
        assertEquals(0, parsed.skippedCount);
        assertEquals(10, parsed.entries.size());
        assertEquals(Boolean.TRUE, parsed.entries.get(ZaxorPrefs.KEEP_RECALLED_MESSAGES));
        assertEquals(Boolean.FALSE, parsed.entries.get(ZaxorPrefs.HIDE_READ_RECEIPTS));
        assertEquals(8, parsed.entries.get(ZaxorPrefs.MESSAGE_INPUT_LINES));
        assertEquals(6, parsed.entries.get(ZaxorPrefs.BACKUP_INTERVAL_HOURS));
        assertEquals("MESSAGE,ME,TIMELINE", parsed.entries.get(ZaxorPrefs.NAV_TAB_ORDER));
        assertEquals("ME", parsed.entries.get(ZaxorPrefs.NAV_START_TAB));
        assertEquals("C\u00e0i \u0111\u1eb7t \"Zaxor\"\nVi\u1ec7t", parsed.entries.get(ZaxorPrefs.SETTINGS_LABEL));
        assertEquals(1234567890123L, parsed.entries.get("custom_long"));
        assertEquals(2.5f, (Float) parsed.entries.get("custom_float"), 0.001f);
        assertEquals(new HashSet<>(Arrays.asList("alpha", "beta")), parsed.entries.get("custom_set"));
    }

    @Test
    public void clampsOutOfRangeNumericPrefsAndSkipsInvalidOrPrivateEntries() {
        String crafted = "{"
            + "\"format\":\"zaxor-settings\","
            + "\"schemaVersion\":1,"
            + "\"prefs\":{"
            + "  \"message_input_lines\":{\"t\":\"i\",\"v\":999},"
            + "  \"backup_interval_hours\":{\"t\":\"i\",\"v\":7},"
            + "  \"liquid_glass_blur_dp\":{\"t\":\"i\",\"v\":-5},"
            + "  \"call_recording_video_quality\":{\"t\":\"i\",\"v\":9},"
            + "  \"avatar_comet_color\":{\"t\":\"i\",\"v\":50},"
            + "  \"recalled_ids_injected\":{\"t\":\"s\",\"v\":\"nope\"},"
            + "  \"oa_flag_f2_migrated:999\":{\"t\":\"b\",\"v\":true},"
            + "  \"wrong_type\":{\"t\":\"b\",\"v\":\"not-a-bool\"}"
            + "}"
            + "}";
        SettingsBackup.ParseResult parsed = SettingsBackup.parseBackupJson(crafted);
        assertTrue(parsed.isOk());
        assertEquals(3, parsed.skippedCount);
        assertEquals(25, parsed.entries.get(ZaxorPrefs.MESSAGE_INPUT_LINES));
        assertEquals(0, parsed.entries.get(ZaxorPrefs.BACKUP_INTERVAL_HOURS));
        assertEquals(0, parsed.entries.get(ZaxorPrefs.LIQUID_GLASS_BLUR_DP));
        assertEquals(2, parsed.entries.get(ZaxorPrefs.CALL_RECORDING_VIDEO_QUALITY));
        assertEquals(6, parsed.entries.get(ZaxorPrefs.AVATAR_COMET_COLOR));
        assertFalse(parsed.entries.containsKey("recalled_ids_injected"));
        assertFalse(parsed.entries.containsKey("wrong_type"));
    }

    @Test
    public void rejectsMalformedWrongFormatAndWrongVersion() {
        assertFalse(SettingsBackup.parseBackupJson("").isOk());
        assertFalse(SettingsBackup.parseBackupJson("{bad json").isOk());
        assertFalse(SettingsBackup.parseBackupJson("{\"format\":\"other\",\"schemaVersion\":1,\"prefs\":{}}").isOk());
        assertFalse(SettingsBackup.parseBackupJson("{\"format\":\"zaxor-settings\",\"schemaVersion\":99,\"prefs\":{}}").isOk());
        assertFalse(SettingsBackup.parseBackupJson("{\"format\":\"zaxor-settings\",\"schemaVersion\":1}").isOk());
    }
}
