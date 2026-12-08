/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.settings.SettingsBackup;
import app.zaxor.extension.threads.shared.L10nTranslations;
import app.zaxor.extension.threads.system.ThreadsWaveVController;

import static org.junit.Assert.*;

public final class ThreadsWaveVTest {

    @BeforeClass
    public static void ensureContext() {
        ThreadsX0rUnitTest.initFakeContext();
    }

    @Before
    public void resetState() {
        ThreadsWaveVController.resetForTests();
        Settings.THREADS_ANTI_DOOMSCROLL_TIMER.save(false);
        Settings.THREADS_OFFLINE_POST_VAULT.save(false);
        Settings.THREADS_HIGH_CONTRAST_TIMESTAMPS.save(false);
        Settings.THREADS_METERED_MEDIA_GUARD.save(false);
        Settings.THREADS_PRE_UPLOAD_EXIF_STRIP.save(false);
    }

    @Test
    public void antiDoomscrollTimer_respectsOnOffBudgetAndCooldown() {
        // OFF never triggers
        assertFalse(ThreadsWaveVController.isSessionBreakDue(30 * 60_000L, 20, 2_000_000L, 0L));

        // ON triggers once budget reached, respects cooldown
        Settings.THREADS_ANTI_DOOMSCROLL_TIMER.save(true);
        assertFalse(ThreadsWaveVController.isSessionBreakDue(19 * 60_000L, 20, 2_000_000L, 0L));
        assertTrue(ThreadsWaveVController.isSessionBreakDue(20 * 60_000L, 20, 2_000_000L, 0L));
        assertFalse(ThreadsWaveVController.isSessionBreakDue(25 * 60_000L, 20, 2_100_000L, 2_000_000L));
        assertTrue(ThreadsWaveVController.isSessionBreakDue(31 * 60_000L, 20, 2_700_000L, 2_000_000L));
    }

    @Test
    public void offlinePostVault_savesExportsAndBlocksWhenOff() throws Exception {
        // OFF ignores writes and exports empty
        List<ThreadsWaveVController.PostBookmark> offList = ThreadsWaveVController.addBookmark(
                Collections.emptyList(), "@kaze", "Draft note", "https://www.threads.com/@kaze/post/1", 1000L);
        assertTrue(offList.isEmpty());
        assertEquals("", ThreadsWaveVController.exportBookmarksJson(offList));

        // ON sanitizes BiDi/control chars, exports UTF-8 JSON, round-trips cleanly
        Settings.THREADS_OFFLINE_POST_VAULT.save(true);
        List<ThreadsWaveVController.PostBookmark> onList = ThreadsWaveVController.addBookmark(
                Collections.emptyList(), "@kaze\u202E", "Clean post\u0007 excerpt", "https://www.threads.com/@kaze/post/1", 1000L);
        assertEquals(1, onList.size());
        assertEquals("@kaze", onList.get(0).author);
        assertEquals("Clean post excerpt", onList.get(0).text);
        String json = ThreadsWaveVController.exportBookmarksJson(onList);
        assertTrue(json.contains("zaxor-threads-bookmarks-v1"));
        List<ThreadsWaveVController.PostBookmark> reparsed = ThreadsWaveVController.parseBookmarksJson(json);
        assertEquals(1, reparsed.size());
        assertEquals("Clean post excerpt", reparsed.get(0).text);

        // Vault JSON payload excluded from SettingsBackup
        String backup = SettingsBackup.create();
        assertFalse(backup.contains(ThreadsWaveVController.KEY_POST_VAULT_JSON));
    }

    @Test
    public void highContrastTimestamps_wcagRatioAndOnOffToggle() {
        assertTrue(ThreadsWaveVController.isTimestampOrReplyMeta("3h"));
        assertTrue(ThreadsWaveVController.isTimestampOrReplyMeta("15m"));
        assertTrue(ThreadsWaveVController.isTimestampOrReplyMeta("12 replies"));
        assertTrue(ThreadsWaveVController.isTimestampOrReplyMeta("5 bình luận"));
        assertFalse(ThreadsWaveVController.isTimestampOrReplyMeta("This is a regular long post sentence."));

        assertTrue(ThreadsWaveVController.computeContrastRatio(
                ThreadsWaveVController.HC_DARK_TEXT_ARGB, ThreadsWaveVController.HC_DARK_BG_REF_ARGB) >= 10.0);
        assertTrue(ThreadsWaveVController.computeContrastRatio(
                ThreadsWaveVController.HC_LIGHT_TEXT_ARGB, ThreadsWaveVController.HC_LIGHT_BG_REF_ARGB) >= 10.0);

        assertEquals(0, ThreadsWaveVController.resolveHighContrastMetaColor(true));
        Settings.THREADS_HIGH_CONTRAST_TIMESTAMPS.save(true);
        assertEquals(ThreadsWaveVController.HC_DARK_TEXT_ARGB, ThreadsWaveVController.resolveHighContrastMetaColor(true));
        assertEquals(ThreadsWaveVController.HC_LIGHT_TEXT_ARGB, ThreadsWaveVController.resolveHighContrastMetaColor(false));
    }

    @Test
    public void meteredMediaGuard_mutesAndSkipsPrefetchOnCellularOnlyWhenOn() {
        assertFalse(ThreadsWaveVController.shouldSkipMeteredPreload(true));
        assertEquals(1.0f, ThreadsWaveVController.resolveMeteredVideoVolume(1.0f, true), 0.001f);

        Settings.THREADS_METERED_MEDIA_GUARD.save(true);
        assertTrue(ThreadsWaveVController.shouldSkipMeteredPreload(true));
        assertFalse(ThreadsWaveVController.shouldSkipMeteredPreload(false));
        assertEquals(0.0f, ThreadsWaveVController.resolveMeteredVideoVolume(1.0f, true), 0.001f);
        assertEquals(1.0f, ThreadsWaveVController.resolveMeteredVideoVolume(1.0f, false), 0.001f);
    }

    @Test
    public void preUploadExifStrip_stripsWhenOnAndPreservesWhenOff() throws Exception {
        ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
        jpeg.write(new byte[]{(byte) 0xFF, (byte) 0xD8});
        byte[] exif = "Exif\0\0GPS_SECRET_48.85".getBytes(StandardCharsets.US_ASCII);
        jpeg.write(new byte[]{(byte) 0xFF, (byte) 0xE1, 0x00, (byte) (exif.length + 2)});
        jpeg.write(exif);
        jpeg.write(new byte[]{(byte) 0xFF, (byte) 0xDA, 0x00, 0x04, 0x01, 0x02, 0x11, (byte) 0xFF, (byte) 0xD9});
        byte[] raw = jpeg.toByteArray();

        // OFF passes raw JPEG untouched
        assertSame(raw, ThreadsWaveVController.stripJpegIfEnabled(raw));

        // ON strips EXIF/GPS cleanly
        Settings.THREADS_PRE_UPLOAD_EXIF_STRIP.save(true);
        byte[] cleaned = ThreadsWaveVController.stripJpegIfEnabled(raw);
        String cleanedStr = new String(cleaned, StandardCharsets.ISO_8859_1);
        assertFalse(cleanedStr.contains("GPS_SECRET"));

        // Verify Vietnamese translations exist for all 5 Wave V titles
        Map<String, String> vi = L10nTranslations.of("vi");
        assertNotNull(vi.get("Anti-doomscroll session budget & break reminder"));
        assertNotNull(vi.get("Offline private post bookmark vault (JSON)"));
        assertNotNull(vi.get("High-contrast post timestamps & replies (WCAG AA)"));
        assertNotNull(vi.get("Metered cellular auto-mute & video preload guard"));
        assertNotNull(vi.get("Pre-upload photo EXIF & GPS metadata stripper"));
    }
}
