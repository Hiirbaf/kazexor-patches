// extensions/locket/src/main/java/app/zaxor/extension/locket/LocketExifScrubber.java
// Java / Android API 26+ / Lossless privacy EXIF & GPS metadata scrubber before Firebase Storage upload

package app.zaxor.extension.locket;

import android.media.ExifInterface;

import java.io.File;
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
            ExifInterface.TAG_GPS_DEST_LONGITUDE,
            ExifInterface.TAG_GPS_SPEED,
            ExifInterface.TAG_USER_COMMENT,
            ExifInterface.TAG_IMAGE_UNIQUE_ID,
            ExifInterface.TAG_ARTIST,
            ExifInterface.TAG_COPYRIGHT,
            ExifInterface.TAG_IMAGE_DESCRIPTION,
            "CameraOwnerName",
            "BodySerialNumber",
            "LensSerialNumber",
    };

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
     * Performs a fast, lossless EXIF header scrub on local JPEG files before upload begins.
     */
    public static void scrubBeforeUpload(String localFilePath) {
        if (!isFeatureActive() || localFilePath == null || localFilePath.isEmpty()) {
            return;
        }
        String resolved = normalizeLocalPath(localFilePath);
        if (resolved == null || !isJpegPath(resolved)) {
            return;
        }
        File f = new File(resolved);
        if (!f.isFile() || !f.canWrite() || f.length() < 128L) {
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

    /** Pure-JVM URI/path normalizer stripping {@code file://} scheme safely. */
    public static String normalizeLocalPath(String raw) {
        if (raw == null) {
            return null;
        }
        String s = raw.trim();
        if (s.startsWith("file://")) {
            s = s.substring("file://".length());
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
