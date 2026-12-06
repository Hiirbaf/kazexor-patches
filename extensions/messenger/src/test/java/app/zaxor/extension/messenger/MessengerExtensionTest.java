package app.zaxor.extension.messenger;

import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MessengerExtensionTest {

    @Before
    public void setUp() {
        MessengerSettings.clearTestState();
        MessengerMessageLog.clearTestState();
    }

    @Test
    public void i18nFoldHandlesVietnameseDiacriticsAndDStroke() {
        assertEquals("an trang thai da xem", MessengerI18n.fold("Ẩn trạng thái đã xem"));
        assertEquals("chan quang cao & doi ten", MessengerI18n.fold("Chặn quảng cáo & Đổi tên"));
        assertEquals("", MessengerI18n.fold(null));
    }

    @Test
    public void masterPauseDisablesAllActiveFeaturesCleanly() {
        MessengerSettings.markApplied(MessengerPatchFeature.HIDE_READ_RECEIPTS.id);
        MessengerSettings.markApplied(MessengerPatchFeature.HIDE_TYPING_INDICATOR.id);

        assertTrue(MessengerRuntime.shouldHideReadReceipts());
        assertTrue(MessengerRuntime.shouldHideTyping());
        assertFalse(MessengerRuntime.outgoingTyping(true));

        MessengerSettings.setPaused(true);
        assertFalse(MessengerRuntime.shouldHideReadReceipts());
        assertFalse(MessengerRuntime.shouldHideTyping());
        assertTrue(MessengerRuntime.outgoingTyping(true));

        MessengerSettings.setPaused(false);
        assertTrue(MessengerRuntime.shouldHideReadReceipts());
    }

    @Test
    public void allowScreenshotsAndSecureChatConflictGuardIsMutuallyExclusive() {
        MessengerSettings.markApplied(MessengerPatchFeature.ALLOW_SCREENSHOTS.id);
        MessengerSettings.markApplied(MessengerPatchFeature.SECURE_CHAT.id);

        assertTrue(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS));
        assertFalse(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.SECURE_CHAT));
        assertTrue(MessengerRuntime.shouldAllowScreenshots());
        assertEquals(0, MessengerRuntime.filterWindowFlags(0x2000));

        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.SECURE_CHAT, true);
        assertTrue(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.SECURE_CHAT));
        assertFalse(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS));
        assertFalse(MessengerRuntime.shouldAllowScreenshots());
        assertEquals(0x2000, MessengerRuntime.filterWindowFlags(0x2000));

        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS, true);
        assertTrue(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.ALLOW_SCREENSHOTS));
        assertFalse(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.SECURE_CHAT));
    }

    @Test
    public void jsonExportAndImportRoundTripsAndRejectsInvalidSchema() {
        MessengerSettings.setLanguage("vi");
        MessengerSettings.setNoteCharLimit(500);
        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.APPEAR_OFFLINE, true);
        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.HIDE_STORIES_TRAY, true);

        String exported = MessengerSettings.exportJson();
        assertTrue(exported.contains("zaxor-messenger-settings"));
        assertTrue(exported.contains("\"msg_appear_offline\": true"));

        MessengerSettings.resetAllToDefaults();
        assertFalse(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.APPEAR_OFFLINE));
        assertEquals(250, MessengerSettings.getNoteCharLimit());

        int count = MessengerSettings.importJson(exported);
        assertTrue(count > 10);
        assertEquals("vi", MessengerSettings.getLanguage());
        assertEquals(500, MessengerSettings.getNoteCharLimit());
        assertTrue(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.APPEAR_OFFLINE));
        assertTrue(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.HIDE_STORIES_TRAY));

        assertEquals(-1, MessengerSettings.importJson("{bad json"));
        assertEquals(-1, MessengerSettings.importJson("{\"schema\":\"wrong\",\"version\":1,\"settings\":{}}"));

        // Verify key-first type safety: boolean values on string/int keys must NOT corrupt prefs
        MessengerSettings.setLanguage("en");
        MessengerSettings.setNoteCharLimit(250);
        int badTypeApplied = MessengerSettings.importJson(
                "{\"schema\":\"zaxor-messenger-settings\",\"version\":1,\"settings\":{\"msg_language\":true,\"msg_note_char_limit\":false,\"msg_appear_offline\":true}}");
        assertEquals(1, badTypeApplied);
        assertEquals("en", MessengerSettings.getLanguage());
        assertEquals(250, MessengerSettings.getNoteCharLimit());
        assertTrue(MessengerSettings.getFeatureEnabled(MessengerPatchFeature.APPEAR_OFFLINE));

        // Verify oversized payload (>64KB) is rejected
        StringBuilder huge = new StringBuilder(70_000);
        huge.append("{\"schema\":\"zaxor-messenger-settings\",\"version\":1,\"settings\":{\"pad\":\"");
        for (int i = 0; i < 66_000; i++) huge.append('a');
        huge.append("\"}}");
        assertEquals(-1, MessengerSettings.importJson(huge.toString()));
    }

    @Test
    public void messageLogCapturesIncomingAndFlagsUnsentMessages() {
        MessengerSettings.markApplied(MessengerPatchFeature.MESSAGE_LOG.id);
        MessengerSettings.markApplied(MessengerPatchFeature.KEEP_UNSENT_MESSAGES.id);

        MessengerMessageLog.stageMessageId("mid.1001");
        MessengerMessageLog.recordIncoming("ONE_TO_ONE:42", "Xin chào Đại Ca Tú");
        MessengerMessageLog.recordUnsent("mid.1001");

        assertTrue(MessengerMessageLog.isUnsent("mid.1001"));
        List<MessengerMessageLog.Entry> hits = MessengerMessageLog.snapshotNewestFirst("dai ca");
        assertEquals(1, hits.size());
        assertTrue(hits.get(0).unsent);
        assertEquals("Xin chào Đại Ca Tú", hits.get(0).text);
    }

    @Test
    public void mediaVideoPassthroughRespects25MbCapAndToggle() {
        MessengerSettings.markApplied(MessengerPatchFeature.ORIGINAL_VIDEO_PASSTHROUGH.id);
        assertEquals(-1, MessengerMediaHelpers.videoPassthrough(1, 18_000_000L));
        assertEquals(1, MessengerMediaHelpers.videoPassthrough(1, 30_000_000L));

        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.ORIGINAL_VIDEO_PASSTHROUGH, false);
        assertEquals(1, MessengerMediaHelpers.videoPassthrough(1, 18_000_000L));
    }

    @Test
    public void mqttTopicFilterAndMetaAiPrefixOverrideWorkCorrectly() {
        MessengerSettings.markApplied(MessengerPatchFeature.BLOCK_MQTT_PHONEID.id);
        assertTrue(MessengerRuntime.shouldDropMqttTopic("/mqtt_health_stats"));
        assertTrue(MessengerRuntime.shouldDropMqttTopic("/t_rtc_log"));
        assertFalse(MessengerRuntime.shouldDropMqttTopic("/t_ms"));
        assertFalse(MessengerRuntime.mqttHealthKeepalive(true));

        MessengerSettings.markApplied(MessengerPatchFeature.REMOVE_META_AI.id);
        MessengerRuntime.setMetaAiFlagPrefix("3632419");
        assertFalse(MessengerRuntime.overrideMetaAiFlag(363241900123456L, true));
        assertTrue(MessengerRuntime.overrideMetaAiFlag(999999900123456L, true));

        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.REMOVE_META_AI, false);
        assertTrue(MessengerRuntime.overrideMetaAiFlag(363241900123456L, true));
    }

    @Test
    public void deliveryReceiptsAndOpenChatSoundHonorToggleAndMasterPause() {
        MessengerSettings.markApplied(MessengerPatchFeature.HIDE_DELIVERY_RECEIPTS.id);
        MessengerSettings.markApplied(MessengerPatchFeature.OPEN_CHAT_SOUND.id);

        assertFalse(MessengerRuntime.shouldHideDeliveryReceipts());
        assertFalse(MessengerRuntime.shouldPlayOpenChatSound(true));

        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.HIDE_DELIVERY_RECEIPTS, true);
        MessengerSettings.setFeatureEnabled(MessengerPatchFeature.OPEN_CHAT_SOUND, true);
        assertTrue(MessengerRuntime.shouldHideDeliveryReceipts());
        assertTrue(MessengerRuntime.shouldPlayOpenChatSound(true));
        assertFalse(MessengerRuntime.shouldPlayOpenChatSound(false));

        MessengerSettings.setPaused(true);
        assertFalse(MessengerRuntime.shouldHideDeliveryReceipts());
        assertFalse(MessengerRuntime.shouldPlayOpenChatSound(true));
    }
}
