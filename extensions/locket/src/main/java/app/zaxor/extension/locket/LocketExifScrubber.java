// extensions/locket/src/main/java/app/zaxor/extension/locket/LocketExifScrubber.java
// Java / Android API 26+ / Lossless privacy EXIF & GPS metadata scrubber before Firebase Storage upload

package app.zaxor.extension.locket;

import android.content.Context;
import android.media.ExifInterface;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.util.Locale;

/**
 * Strips sensitive GPS coordinates, device serial numbers, owner names, and software tags from
 * outgoing JPEG files right before {@code ReactNativeFirebaseStorageModule.putFile(...)} uploads
 * them to Locket's servers. Preserves {@code TAG_ORIENTATION} so photos never rotate sideways.
 */
@SuppressWarnings("unused")
public final class LocketExifScrubber {

    static final String[] ALWAYS_SCRUB_TAGS = {
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
            ExifInterface.TAG_GPS_TIMESTAMP,
            ExifInterface.TAG_GPS_DATESTAMP,
            ExifInterface.TAG_GPS_PROCESSING_METHOD,
            ExifInterface.TAG_GPS_AREA_INFORMATION,
            ExifInterface.TAG_GPS_DEST_LATITUDE,
            ExifInterface.TAG_GPS_DEST_LATITUDE_REF,
            ExifInterface.TAG_GPS_DEST_LONGITUDE,
            ExifInterface.TAG_GPS_DEST_LONGITUDE_REF,
            ExifInterface.TAG_GPS_DEST_BEARING,
            ExifInterface.TAG_GPS_DEST_BEARING_REF,
            ExifInterface.TAG_GPS_DEST_DISTANCE,
            ExifInterface.TAG_GPS_DEST_DISTANCE_REF,
            ExifInterface.TAG_GPS_SPEED,
            ExifInterface.TAG_GPS_SPEED_REF,
            ExifInterface.TAG_GPS_IMG_DIRECTION,
            ExifInterface.TAG_GPS_IMG_DIRECTION_REF,
            ExifInterface.TAG_GPS_SATELLITES,
            ExifInterface.TAG_GPS_MAP_DATUM,
            ExifInterface.TAG_GPS_TRACK,
            ExifInterface.TAG_GPS_TRACK_REF,
            "GPSHPositioningError",
            ExifInterface.TAG_MAKER_NOTE,
            "Xmp",
            "OffsetTime",
            "OffsetTimeOriginal",
            "OffsetTimeDigitized",
            ExifInterface.TAG_USER_COMMENT,
            ExifInterface.TAG_IMAGE_UNIQUE_ID,
            ExifInterface.TAG_ARTIST,
            ExifInterface.TAG_COPYRIGHT,
            ExifInterface.TAG_IMAGE_DESCRIPTION,
            "CameraOwnerName",
            "BodySerialNumber",
            "LensSerialNumber",
    };

    private static final long MAX_SCRUB_COPY_BYTES = 32L * 1024L * 1024L;

    static final String[] DEVICE_MODEL_TAGS = {
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_SOFTWARE,
            "LensMake",
            "LensModel",
    };

    private LocketExifScrubber() {
    }

    public static boolean isFeatureActive() {
        return !LocketPatchesSettings.isPaused()
                && LocketPatchesSettings.isApplied(LocketPatchFeature.PRIVACY_EXIF_SCRUBBER)
                && LocketPatchesSettings.isActive(LocketPatchFeature.PRIVACY_EXIF_SCRUBBER);
    }

    /**
     * Hooked at the start of {@code ReactNativeFirebaseStorageModule.putFile(appName, path, localFilePath, ...)}.
     * Scrubs sensitive EXIF/GPS tags losslessly before upload. For {@code content://} URIs or files
     * outside Locket's own app cache, copies to a private cache file first so original gallery photos
     * are never mutated in-place, and returns the scrubbed upload path (or the original path on skip).
     */
    public static String resolveScrubbedUploadPath(String localFilePath) {
        if (!isFeatureActive() || localFilePath == null || localFilePath.isEmpty()) {
            return localFilePath;
        }
        String trimmed = localFilePath.trim();
        if (trimmed.startsWith("content://")) {
            File copy = copyContentUriToPrivateCache(trimmed);
            if (copy != null) {
                scrubJpegFileInPlace(copy);
                return "file://" + copy.getAbsolutePath();
            }
            return localFilePath;
        }
        String resolved = normalizeLocalPath(trimmed);
        if (resolved == null || !isJpegPath(resolved)) {
            return localFilePath;
        }
        File f = new File(resolved);
        if (!f.isFile() || f.length() < 128L) {
            return localFilePath;
        }
        Context appCtx = LocketPatchesSettings.getAppContext();
        if (!isInsideAppPrivateDir(appCtx, f)) {
            File copy = copyLocalFileToPrivateCache(appCtx, f);
            if (copy != null) {
                scrubJpegFileInPlace(copy);
                return "file://" + copy.getAbsolutePath();
            }
            return localFilePath;
        }
        if (f.canWrite()) {
            scrubJpegFileInPlace(f);
        }
        return localFilePath;
    }

    /** Backwards-compatible void entry point delegating to {@link #resolveScrubbedUploadPath(String)}. */
    public static void scrubBeforeUpload(String localFilePath) {
        resolveScrubbedUploadPath(localFilePath);
    }

    private static void scrubJpegFileInPlace(File f) {
        if (f == null || !f.isFile() || !f.canWrite() || f.length() < 128L) {
            return;
        }
        boolean stripDevice = LocketPatchesSettings.getOptionBoolean(LocketPatchOption.SCRUB_EXIF_CAMERA_MODEL);
        try {
            ExifInterface exif = new ExifInterface(f.getAbsolutePath());
            int removed = 0;
            for (String tag : ALWAYS_SCRUB_TAGS) {
                if (exif.getAttribute(tag) != null) {
                    exif.setAttribute(tag, null);
                    removed++;
                }
            }
            if (stripDevice) {
                for (String tag : DEVICE_MODEL_TAGS) {
                    if (exif.getAttribute(tag) != null) {
                        exif.setAttribute(tag, null);
                        removed++;
                    }
                }
            }
            if (removed > 0) {
                exif.saveAttributes();
                LocketPatchesLogger.info("ExifScrubber", "Scrubbed " + removed
                        + " sensitive EXIF/GPS tags before upload: " + f.getName()
                        + " (stripDevice=" + stripDevice + ")");
            }
        } catch (Throwable t) {
            LocketPatchesLogger.debug("ExifScrubber", "Skipped EXIF scrub for " + f.getName() + ": " + t.getMessage());
        }
    }

    private static boolean isInsideAppPrivateDir(Context ctx, File f) {
        if (ctx == null || f == null) {
            return true;
        }
        try {
            String target = f.getCanonicalPath();
            File cacheDir = ctx.getCacheDir();
            if (cacheDir != null && target.startsWith(cacheDir.getCanonicalPath() + File.separator)) {
                return true;
            }
            File filesDir = ctx.getFilesDir();
            if (filesDir != null && target.startsWith(filesDir.getCanonicalPath() + File.separator)) {
                return true;
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static File copyContentUriToPrivateCache(String uriStr) {
        Context ctx = LocketPatchesSettings.getAppContext();
        if (ctx == null) {
            return null;
        }
        File out = createScrubCacheFile(ctx);
        if (out == null) {
            return null;
        }
        try (InputStream is = ctx.getContentResolver().openInputStream(Uri.parse(uriStr))) {
            if (is == null) {
                return null;
            }
            return copyJpegStreamToFile(is, out);
        } catch (Throwable t) {
            //noinspection ResultOfMethodCallIgnored
            out.delete();
            LocketPatchesLogger.debug("ExifScrubber", "Skipped content:// EXIF copy: " + t.getMessage());
            return null;
        }
    }

    private static File copyLocalFileToPrivateCache(Context ctx, File src) {
        if (ctx == null || src == null || !src.canRead() || src.length() > MAX_SCRUB_COPY_BYTES) {
            return null;
        }
        File out = createScrubCacheFile(ctx);
        if (out == null) {
            return null;
        }
        try (InputStream is = new FileInputStream(src)) {
            return copyJpegStreamToFile(is, out);
        } catch (Throwable t) {
            //noinspection ResultOfMethodCallIgnored
            out.delete();
            return null;
        }
    }

    private static File createScrubCacheFile(Context ctx) {
        try {
            File dir = new File(ctx.getCacheDir(), "locket_exif_scrub");
            if (!dir.isDirectory()) {
                //noinspection ResultOfMethodCallIgnored
                dir.mkdirs();
            }
            // Prune stale scrubbed temp files older than 30 minutes to keep cache clean.
            File[] existing = dir.listFiles();
            if (existing != null && existing.length > 16) {
                long cutoff = System.currentTimeMillis() - 30L * 60L * 1000L;
                for (File old : existing) {
                    if (old.isFile() && old.lastModified() < cutoff) {
                        //noinspection ResultOfMethodCallIgnored
                        old.delete();
                    }
                }
            }
            return File.createTempFile("scrub_", ".jpg", dir);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static File copyJpegStreamToFile(InputStream is, File out) throws Exception {
        byte[] header = new byte[2];
        int hRead = is.read(header);
        if (hRead < 2 || (header[0] & 0xFF) != 0xFF || (header[1] & 0xFF) != 0xD8) {
            //noinspection ResultOfMethodCallIgnored
            out.delete();
            return null;
        }
        try (FileOutputStream fos = new FileOutputStream(out)) {
            fos.write(header, 0, hRead);
            byte[] buf = new byte[16384];
            long total = hRead;
            int n;
            while ((n = is.read(buf)) >= 0) {
                total += n;
                if (total > MAX_SCRUB_COPY_BYTES) {
                    throw new IllegalStateException("Upload exceeds EXIF scrub copy cap");
                }
                fos.write(buf, 0, n);
            }
            fos.flush();
        }
        return out;
    }

    /** Pure-JVM URI/path normalizer stripping and percent-decoding {@code file://} URIs safely. */
    public static String normalizeLocalPath(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.startsWith("file://")) {
            try {
                String decoded = new URI(s).getPath();
                if (decoded != null && !decoded.isEmpty()) {
                    s = decoded;
                } else {
                    s = s.substring("file://".length());
                }
            } catch (Throwable ignored) {
                s = s.substring("file://".length());
            }
        }
        if (s.isEmpty() || s.startsWith("content://") || s.startsWith("http://") || s.startsWith("https://")) {
            return null;
        }
        return s;
    }

    /** Pure-JVM JPEG extension check (skips MP4/WebP/PNG where ExifInterface write is unsupported). */
    public static boolean isJpegPath(String path) {
        if (path == null) {
            return false;
        }
        String lower = path.toLowerCase(Locale.US);
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg");
    }
}
