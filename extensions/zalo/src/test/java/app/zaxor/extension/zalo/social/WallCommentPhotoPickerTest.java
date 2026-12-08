package app.zaxor.extension.zalo.social;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Intent;
import android.provider.MediaStore;
import android.widget.LinearLayout;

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
    public void extractSelectedUriHandlesNullDataAndValidatesContentScheme() {
        assertNull(WallCommentPhotoPicker.extractSelectedUri(null));
        assertNull(WallCommentPhotoPicker.extractSelectedUri(new Intent()));
        assertFalse(WallCommentPhotoPicker.isAllowedContentUri(null));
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

    @Test
    public void rememberCommentRootAndAttachPendingAreReentrantAndBounded() {
        WallCommentPhotoPicker.clearPendingForTests();
        try {
            assertEquals(0, WallCommentPhotoPicker.pendingDepthForTests());
            // Null inputs are safely ignored and do not pollute the thread-local stack
            WallCommentPhotoPicker.rememberCommentRoot(null, null);
            WallCommentPhotoPicker.rememberCommentRoot(new Object(), null);
            assertEquals(0, WallCommentPhotoPicker.pendingDepthForTests());

            // Empty attachPending() is a clean no-op
            WallCommentPhotoPicker.attachPending();
            assertEquals(0, WallCommentPhotoPicker.pendingDepthForTests());

            // Re-entrant nested captures drain LIFO without leaking ThreadLocal state
            LinearLayout rootA = new LinearLayout(null);
            LinearLayout rootB = new LinearLayout(null);
            WallCommentPhotoPicker.rememberCommentRoot(new Object(), rootA);
            WallCommentPhotoPicker.rememberCommentRoot(new Object(), rootB);
            assertEquals(2, WallCommentPhotoPicker.pendingDepthForTests());
            WallCommentPhotoPicker.attachPending();
            assertEquals(1, WallCommentPhotoPicker.pendingDepthForTests());
            WallCommentPhotoPicker.attachPending();
            assertEquals(0, WallCommentPhotoPicker.pendingDepthForTests());

            // Bounded cap (8) prevents unbounded growth if an exception skips RETURN_VOID
            for (int i = 0; i < 20; i++) {
                WallCommentPhotoPicker.rememberCommentRoot(new Object(), new LinearLayout(null));
            }
            assertEquals(8, WallCommentPhotoPicker.pendingDepthForTests());
        } finally {
            WallCommentPhotoPicker.clearPendingForTests();
        }
    }
}
