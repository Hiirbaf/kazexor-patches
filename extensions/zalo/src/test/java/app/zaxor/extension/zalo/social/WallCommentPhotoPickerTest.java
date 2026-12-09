package app.zaxor.extension.zalo.social;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.provider.MediaStore;

import org.junit.Test;

import java.io.File;
import java.nio.file.Files;

public class WallCommentPhotoPickerTest {

    @Test
    public void selectPickerActionPrefersGooglePhotosThenSystemPickerThenChooser() {
        assertEquals(Intent.ACTION_GET_CONTENT, WallCommentPhotoPicker.selectPickerAction(35, true));
        assertEquals(Intent.ACTION_GET_CONTENT, WallCommentPhotoPicker.selectPickerAction(29, true));
        assertEquals(MediaStore.ACTION_PICK_IMAGES, WallCommentPhotoPicker.selectPickerAction(33, false));
        assertEquals(MediaStore.ACTION_PICK_IMAGES, WallCommentPhotoPicker.selectPickerAction(35, false));
        assertEquals(Intent.ACTION_CHOOSER, WallCommentPhotoPicker.selectPickerAction(32, false));
        assertEquals(Intent.ACTION_CHOOSER, WallCommentPhotoPicker.selectPickerAction(24, false));
    }

    @Test
    public void resolveExtensionMapsCommonImageMimeTypesSafely() {
        assertEquals(".png", WallCommentPhotoPicker.resolveExtension("image/png"));
        assertEquals(".webp", WallCommentPhotoPicker.resolveExtension("image/webp"));
        assertEquals(".gif", WallCommentPhotoPicker.resolveExtension("image/gif"));
        assertEquals(".heic", WallCommentPhotoPicker.resolveExtension("image/heic"));
        assertEquals(".jpg", WallCommentPhotoPicker.resolveExtension("image/jpeg"));
        assertEquals(".jpg", WallCommentPhotoPicker.resolveExtension(null));
    }

    @Test
    public void rememberCommentRootAndAttachPendingHandleNullsSafelyWithoutLeakingThreadLocal() {
        WallCommentPhotoPicker.rememberCommentRoot(null, null);
        assertEquals(0, WallCommentPhotoPicker.pendingRootDepthForTest());
        WallCommentPhotoPicker.attachPending();
        assertEquals(0, WallCommentPhotoPicker.pendingRootDepthForTest());
        WallCommentPhotoPicker.rememberCommentRoot(new Object(), null);
        assertEquals(0, WallCommentPhotoPicker.pendingRootDepthForTest());
        WallCommentPhotoPicker.attachPending();
        assertEquals(0, WallCommentPhotoPicker.pendingRootDepthForTest());
    }

    @Test
    public void securityGuardsRejectOwnAuthorityAndVerifyImageMagicBytes() {
        assertTrue(WallCommentPhotoPicker.isOwnAuthority("com.zing.zalo.fileprovider", "com.zing.zalo"));
        assertTrue(WallCommentPhotoPicker.isOwnAuthority("com.zing.zalo", "com.zing.zalo"));
        assertTrue(WallCommentPhotoPicker.isOwnAuthority("", "com.zing.zalo"));
        assertFalse(WallCommentPhotoPicker.isOwnAuthority("com.google.android.apps.photos.contentprovider", "com.zing.zalo"));

        byte[] jpeg = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0 };
        byte[] png = new byte[] { (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A };
        byte[] gif = "GIF89a".getBytes();
        byte[] webp = "RIFF1234WEBP".getBytes();
        byte[] elf = new byte[] { 0x7F, 'E', 'L', 'F', 2, 1 };
        byte[] text = "<html>secret</html>".getBytes();
        assertTrue(WallCommentPhotoPicker.hasAllowedImageMagicBytes(jpeg, jpeg.length));
        assertTrue(WallCommentPhotoPicker.hasAllowedImageMagicBytes(png, png.length));
        assertTrue(WallCommentPhotoPicker.hasAllowedImageMagicBytes(gif, gif.length));
        assertTrue(WallCommentPhotoPicker.hasAllowedImageMagicBytes(webp, webp.length));
        assertFalse(WallCommentPhotoPicker.hasAllowedImageMagicBytes(elf, elf.length));
        assertFalse(WallCommentPhotoPicker.hasAllowedImageMagicBytes(text, text.length));
    }

    @Test
    public void extractSelectedUriHandlesNullDataAndValidatesContentScheme() {
        assertNull(WallCommentPhotoPicker.extractSelectedUri(null));
        assertNull(WallCommentPhotoPicker.extractSelectedUri(new Intent()));
        assertFalse(WallCommentPhotoPicker.isAllowedContentUri(null));
    }

    @Test
    public void rememberAndAttachPendingHandlesNullAndClearsThreadLocalSafely() {
        // Issue #22 regression guard: entry-point capture + 0-arg exit hook must never throw on null/uninitialized state
        WallCommentPhotoPicker.rememberCommentRoot(null, null);
        WallCommentPhotoPicker.attachPending();
        WallCommentPhotoPicker.rememberCommentRoot(new Object(), null);
        WallCommentPhotoPicker.attachPending();
        // Second call after clear must be a safe no-op
        WallCommentPhotoPicker.attachPending();
    }

    interface DefaultMediaReceiver {
        default void onPicked(java.util.List<?> items) {}
    }

    static class SubMediaReceiver implements DefaultMediaReceiver {}

    @Test
    public void validatesImageMagicBytesAndFindsInterfaceDefaultCallback() {
        assertTrue(WallCommentPhotoPicker.isValidImageHeader(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0}, 4));
        assertTrue(WallCommentPhotoPicker.isValidImageHeader(new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A}, 8));
        assertTrue(WallCommentPhotoPicker.isValidImageHeader("GIF89a".getBytes(), 6));
        assertTrue(WallCommentPhotoPicker.isValidImageHeader("RIFF1234WEBP".getBytes(), 12));
        assertTrue(WallCommentPhotoPicker.isValidImageHeader(new byte[]{0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'h', 'e', 'i', 'c'}, 12));
        assertFalse(WallCommentPhotoPicker.isValidImageHeader("<html>secret</html>".getBytes(), 19));
        assertFalse(WallCommentPhotoPicker.isValidImageHeader(new byte[]{0x7F, 'E', 'L', 'F'}, 4));
        assertFalse(WallCommentPhotoPicker.isValidImageHeader(null, 0));

        assertNotNull(WallCommentPhotoPicker.findMediaCallbackMethod(SubMediaReceiver.class, "onPicked"));
    }

    @Test
    public void darkSurfaceFallbackTintAndBadgeKeepHighContrastForIssue20() {
        // Issue #20 follow-up: icon on dark/AMOLED comment bar must have high contrast
        int darkTint = WallCommentPhotoPicker.resolveFallbackTintColor(true);
        int lightTint = WallCommentPhotoPicker.resolveFallbackTintColor(false);
        assertEquals(0xFFF4F7FF, darkTint);
        assertEquals(0xFF1F2937, lightTint);
        assertTrue("Dark surface badge fill must be translucent white",
                (WallCommentPhotoPicker.resolveBackdropFillColor(true) & 0x00FFFFFF) == 0x00FFFFFF);
        assertTrue("Dark surface badge stroke must be translucent white",
                (WallCommentPhotoPicker.resolveBackdropStrokeColor(true) & 0x00FFFFFF) == 0x00FFFFFF);
        assertEquals(0, WallCommentPhotoPicker.resolveBackdropFillColor(false) & 0x00FFFFFF);
    }
    @Test
    public void cleanupStaleTempFilesOnlyDeletesExpiredZaxorCommentFiles() throws Exception {
        File dir = Files.createTempDirectory("zaxor_wall_cmt_test").toFile();
        try {
            File stale = new File(dir, "zaxor_wall_cmt_1000.jpg");
            File fresh = new File(dir, "zaxor_wall_cmt_9999.jpg");
            File unrelated = new File(dir, "other_file.jpg");
            assertTrue(stale.createNewFile());
            assertTrue(fresh.createNewFile());
            assertTrue(unrelated.createNewFile());

            long now = 10_000_000L;
            assertTrue(stale.setLastModified(now - (2L * 60L * 60L * 1000L)));
            assertTrue(fresh.setLastModified(now - 10_000L));
            assertTrue(unrelated.setLastModified(now - (2L * 60L * 60L * 1000L)));

            WallCommentPhotoPicker.cleanupStaleTempFiles(dir, now);

            assertFalse("Stale temp file should be cleaned up", stale.exists());
            assertTrue("Fresh temp file should be retained", fresh.exists());
            assertTrue("Unrelated cache file must never be deleted", unrelated.exists());
        } finally {
            for (File f : dir.listFiles()) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
            //noinspection ResultOfMethodCallIgnored
            dir.delete();
        }
    }
}
