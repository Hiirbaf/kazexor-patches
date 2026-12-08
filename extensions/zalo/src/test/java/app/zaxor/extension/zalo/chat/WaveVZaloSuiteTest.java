package app.zaxor.extension.zalo.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;

public class WaveVZaloSuiteTest {
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Before
    public void setUp() {
        WaveVZaloSuite.clearTestState();
    }

    @Test
    public void destructiveActionConfirmGuardEnforcesTwoTapWindow() {
        assertTrue(WaveVZaloSuite.isDestructiveRelationshipAction("Hủy kết bạn"));
        assertTrue(WaveVZaloSuite.isDestructiveRelationshipAction("Leave group"));
        assertFalse(WaveVZaloSuite.isDestructiveRelationshipAction("Gửi tin nhắn"));

        assertTrue(WaveVZaloSuite.shouldInterceptDestructiveAction(true, "leave:grp1", 10_000L));
        assertFalse(WaveVZaloSuite.shouldInterceptDestructiveAction(true, "leave:grp1", 12_000L));
        assertTrue(WaveVZaloSuite.shouldInterceptDestructiveAction(true, "leave:grp1", 20_000L));
        assertFalse(WaveVZaloSuite.shouldInterceptDestructiveAction(false, "leave:grp2", 20_000L));
    }

    @Test
    public void voiceSpeedMemoryDraftsCleanCopyPinnedAndCompactBarWork() {
        assertEquals(1.5f, WaveVZaloSuite.resolveRememberedVoiceSpeedPure(true, 1.0f, 1.5f), 0.001f);
        assertEquals(2.0f, WaveVZaloSuite.resolveRememberedVoiceSpeedPure(true, 2.0f, 1.5f), 0.001f);
        assertEquals(1.0f, WaveVZaloSuite.resolveRememberedVoiceSpeedPure(false, 1.0f, 1.5f), 0.001f);

        WaveVZaloSuite.saveDraft("chat_42", "Tin nháp Đại Ca");
        assertEquals("Tin nháp Đại Ca", WaveVZaloSuite.getDraft("chat_42"));
        WaveVZaloSuite.clearDraft("chat_42");
        assertNull(WaveVZaloSuite.getDraft("chat_42"));

        String dirty = "Xin\u200B chào\uFEFF   \r\n\r\n\r\nAnh em  ";
        assertEquals("Xin chào\n\nAnh em", WaveVZaloSuite.cleanCopiedChatText(dirty, true));
        assertEquals(dirty, WaveVZaloSuite.cleanCopiedChatText(dirty, false));

        assertTrue(WaveVZaloSuite.isPinnedBannerCandidate("chat_pin_board_bar", ""));
        assertTrue(WaveVZaloSuite.isPinnedBannerCandidate("", "Tin nhắn đã ghim: Họp 9h"));
        assertFalse(WaveVZaloSuite.isPinnedBannerCandidate("normal_row", "Xin chào"));

        assertEquals(276, WaveVZaloSuite.computeCompactTrayHeightPx(500, 3.0f, true));
        assertEquals(500, WaveVZaloSuite.computeCompactTrayHeightPx(500, 3.0f, false));
    }

    @Test
    public void callHudCacheBreakdownTimestampsAndMiniChatBoundsClampingWork() throws Exception {
        assertEquals("Wi-Fi • HD", WaveVZaloSuite.classifyCallNetworkLabel(true, false, 50_000, false));
        assertEquals("4G/5G • OK (M)", WaveVZaloSuite.classifyCallNetworkLabel(false, true, 5_000, true));
        assertEquals("4G/5G • LOW (M)", WaveVZaloSuite.classifyCallNetworkLabel(false, true, 500, true));

        File cacheDir = tmp.newFolder("zalo_cache");
        writeDummy(new File(cacheDir, "photo.jpg"), 2048);
        writeDummy(new File(cacheDir, "clip.mp4"), 4096);
        writeDummy(new File(cacheDir, "note.m4a"), 1024);
        writeDummy(new File(cacheDir, "pack.webp"), 512);
        WaveVZaloSuite.CacheBreakdown bd = WaveVZaloSuite.computeCacheBreakdown(cacheDir);
        assertEquals(4, bd.fileCount);
        assertEquals(2048L, bd.imageBytes);
        assertEquals(4096L, bd.videoBytes);
        assertEquals(1024L, bd.voiceBytes);
        assertEquals(512L, bd.stickerBytes);
        assertEquals(7680L, bd.totalBytes());
        assertEquals("7.5 KB", WaveVZaloSuite.formatByteSize(bd.totalBytes()));

        assertTrue(WaveVZaloSuite.isTimestampCandidate("", "09:15"));
        assertTrue(WaveVZaloSuite.isTimestampCandidate("chat_timestamp_tv", "Hôm qua"));
        assertFalse(WaveVZaloSuite.isTimestampCandidate("", "Tin nhắn thường"));

        int[] clamped = WaveVZaloSuite.clampOverlayCoordinates(2200, 2600, 160, 160, 1080, 2400, 120);
        assertEquals(960, clamped[0]);
        assertEquals(2280, clamped[1]);
        int[] full = WaveVZaloSuite.clampOverlayCoordinates(0, 0, -1, -1, 1080, 2400, 120);
        assertEquals(0, full[0]);
        assertEquals(0, full[1]);
    }

    private static void writeDummy(File file, int bytes) throws Exception {
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(new byte[bytes]);
        }
    }
}
