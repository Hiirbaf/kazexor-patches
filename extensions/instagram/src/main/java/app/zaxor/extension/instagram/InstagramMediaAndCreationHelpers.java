package app.zaxor.extension.instagram;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Media HD Downloads, Profile Picture Saver, Instants Vault, Full-Resolution Upload Quality Boost,
 * Passive Follower Diff, Cache Cleaner (async IO_POOL), and MobileConfig Override Engine.
 *
 * Security & correctness hardening:
 * - Android 10–16 Scoped Storage MediaStore uses IS_PENDING = 1 -> 0 and deletes orphan rows on failure.
 * - API 28 legacy storage strictly sanitizes filenames and validates canonical directory confinement.
 * - Strictly enforces HTTPS + Meta CDN host allowlist across manual redirects (<= 3 hops), HTTP 2xx status,
 *   and 250 MB stream cap; zero toString() URL scraping fallback.
 * - Symlink-safe cache clearing executed on background IO_POOL.
 * - Atomic volatile map swap for MobileConfig overrides.
 */
public final class InstagramMediaAndCreationHelpers {
    private static final ExecutorService IO_POOL = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final long MAX_DOWNLOAD_BYTES = 250L * 1024L * 1024L;
    private static final int MAX_REDIRECTS = 3;

    private static volatile Object lastProfileUser;
    private static final LinkedList<String> INSTANTS_VAULT = new LinkedList<>();
    private static final LinkedList<String> STORY_MENTIONS_LOG = new LinkedList<>();

    private static final Set<String> BASELINE_FOLLOWERS = Collections.synchronizedSet(new HashSet<String>());
    private static final Set<String> CURRENT_FOLLOWER_SCAN = Collections.synchronizedSet(new HashSet<String>());
    private static final List<String> LAST_UNFOLLOWERS = Collections.synchronizedList(new ArrayList<String>());

    private static volatile Map<String, Object> mcOverrides = Collections.emptyMap();

    private InstagramMediaAndCreationHelpers() {
    }

    // ── 1. Patch-Rewritten Stubs ───────────────────────────────────────────────

    public static String carouselGetter() {
        return "";
    }

    // ── 2. Feed, Story & Reels Download Handlers ───────────────────────────────

    public static boolean isDownloadFeatureEnabled() {
        return InstagramSettings.isActive(InstagramPatchFeature.DOWNLOAD_MEDIA_HD);
    }

    public static boolean isOurs(Object mediaOption) {
        if (mediaOption == null || !isDownloadFeatureEnabled()) {
            return false;
        }
        String name = mediaOption.toString();
        return "DOWNLOAD".equals(name) || "SAVE_TO_CAMERA_ROLL".equals(name);
    }

    @SuppressWarnings("unchecked")
    public static List allowInMenu(List original) {
        if (original == null || !isDownloadFeatureEnabled()) {
            return original;
        }
        try {
            Class<?> optCls = Class.forName("com.instagram.feed.media.mediaoption.MediaOption$Option");
            Object dlConst = Enum.valueOf((Class<Enum>) optCls, "DOWNLOAD");
            if (!original.contains(dlConst)) {
                ArrayList<Object> copy = new ArrayList<>(original);
                copy.add(0, dlConst);
                return copy;
            }
        } catch (Throwable ignored) {
        }
        return original;
    }

    public static void feedClick(Object option, Context ctx, Object media, int carouselIndex) {
        if (ctx == null || media == null || !isDownloadFeatureEnabled()) {
            return;
        }
        Object targetMedia = resolveCarouselItem(media, carouselIndex);
        String url = extractCdnMediaUrl(targetMedia);
        if (url == null) {
            toast(ctx, InstagramI18n.t("Không tìm thấy liên kết tải phương tiện.", "No downloadable media URL found."));
            return;
        }
        if (InstagramSettings.isActive(InstagramPatchFeature.EXTERNAL_DOWNLOADER_HANDOFF)) {
            sendToExternalDownloader(ctx, url);
            return;
        }
        boolean isVideo = looksLikeVideo(url);
        downloadUrlToGallery(ctx, url, "IG_Post_" + timestampName(), isVideo);
    }

    public static CharSequence[] addStoryItem(CharSequence[] items) {
        if (items == null || !isDownloadFeatureEnabled()) {
            return items;
        }
        String label = InstagramI18n.t("Tải xuống HD (X0R)", "Download HD (X0R)");
        for (CharSequence cs : items) {
            if (cs != null && label.contentEquals(cs)) {
                return items;
            }
        }
        CharSequence[] out = new CharSequence[items.length + 1];
        out[0] = label;
        System.arraycopy(items, 0, out, 1, items.length);
        return out;
    }

    public static boolean storyClick(Object helper, CharSequence label) {
        if (label == null || !isDownloadFeatureEnabled()) {
            return false;
        }
        String s = label.toString();
        if (!s.contains("(X0R)")) {
            return false;
        }
        Context ctx = extractFieldOfType(helper, Context.class);
        if (ctx == null) {
            ctx = InstagramRuntime.getAppContext();
        }
        Object media = extractMediaFromHelper(helper);
        String url = extractCdnMediaUrl(media);
        if (ctx != null && url != null) {
            if (InstagramSettings.isActive(InstagramPatchFeature.EXTERNAL_DOWNLOADER_HANDOFF)) {
                sendToExternalDownloader(ctx, url);
                return true;
            }
            downloadUrlToGallery(ctx, url, "IG_Story_" + timestampName(), looksLikeVideo(url));
            return true;
        }
        if (ctx != null) {
            toast(ctx, InstagramI18n.t("Không trích xuất được liên kết Tin.", "Could not extract Story media URL."));
        }
        return true;
    }

    public static boolean clipsOption(Context ctx, Object media, Object option) {
        if (!isOurs(option) || ctx == null || media == null) {
            return false;
        }
        String url = extractCdnMediaUrl(media);
        if (url != null) {
            if (InstagramSettings.isActive(InstagramPatchFeature.EXTERNAL_DOWNLOADER_HANDOFF)) {
                sendToExternalDownloader(ctx, url);
                return true;
            }
            downloadUrlToGallery(ctx, url, "IG_Reel_" + timestampName(), looksLikeVideo(url));
            return true;
        }
        toast(ctx, InstagramI18n.t("Không tìm thấy luồng tải Thước phim.", "Could not locate Reel media URL."));
        return true;
    }

    public static void sendToExternalDownloader(Context ctx, String url) {
        if (ctx == null || url == null || !isAllowedMetaCdnUrl(url)) {
            return;
        }
        try {
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, url);
            Intent chooser = Intent.createChooser(share, InstagramI18n.t("Gửi tới trình tải ngoài", "Send to external downloader"));
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(chooser);
        } catch (Throwable t) {
            InstagramLogger.error("External downloader handoff failed", t);
        }
    }

    // ── 3. HD Profile Picture Saver ────────────────────────────────────────────

    public static void onProfileUserLoaded(Object fragment, Object user) {
        if (user != null) {
            lastProfileUser = user;
        }
    }

    public static boolean profileAvatarLongPress(Object userSession, String userId) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.SAVE_PROFILE_PICTURE)) {
            return false;
        }
        Context ctx = InstagramRuntime.getAppContext();
        if (ctx == null) {
            return false;
        }
        String url = extractProfilePicUrl(lastProfileUser);
        if (url == null) {
            toast(ctx, InstagramI18n.t("Không tìm thấy ảnh đại diện độ phân giải cao.", "HD profile picture URL unavailable."));
            return false;
        }
        String safeUser = sanitizeFileToken(userId != null && !userId.isEmpty() ? userId : "user");
        downloadUrlToGallery(ctx, url, "IG_Avatar_" + safeUser + "_" + timestampName(), false);
        return true;
    }

    // ── 4. Instants Vault & Media Preservation ─────────────────────────────────

    public static void noteInstantMedia(Object media) {
        if (media == null || !InstagramSettings.isActive(InstagramPatchFeature.SAVE_INSTANTS_MEDIA)) {
            return;
        }
        String url = extractCdnMediaUrl(media);
        if (url == null) {
            return;
        }
        synchronized (INSTANTS_VAULT) {
            INSTANTS_VAULT.addFirst(timestampName() + " | " + url);
            while (INSTANTS_VAULT.size() > 60) {
                INSTANTS_VAULT.removeLast();
            }
        }
    }

    public static List<String> getInstantsVaultSnapshot() {
        synchronized (INSTANTS_VAULT) {
            return new ArrayList<>(INSTANTS_VAULT);
        }
    }

    public static File substituteRecordedVideo(File recorded) {
        return recorded;
    }

    // ── 5. Full-Resolution Upload Quality Boost (Bitmap.compress Bridge) ───────

    public static boolean compressBitmap(
            android.graphics.Bitmap bmp,
            android.graphics.Bitmap.CompressFormat fmt,
            int quality,
            OutputStream out
    ) {
        if (bmp == null) {
            return false;
        }
        int q = InstagramSettings.isActive(InstagramPatchFeature.FULL_RESOLUTION_UPLOADS) ? 100 : quality;
        return bmp.compress(fmt, q, out);
    }

    // ── 6. Story Mention Inspection ────────────────────────────────────────────

    public static void onStoryBound(Object reelItem) {
        if (reelItem == null || !InstagramSettings.isActive(InstagramPatchFeature.STORY_MENTION_INDICATOR)) {
            return;
        }
        try {
            String summary = reelItem.toString();
            if (summary.contains("mention") || summary.contains("reel_mentions")) {
                synchronized (STORY_MENTIONS_LOG) {
                    STORY_MENTIONS_LOG.addFirst(timestampName() + " | " + InstagramI18n.t("Phát hiện thẻ nhắc trên Tin", "Story mention detected"));
                    while (STORY_MENTIONS_LOG.size() > 30) {
                        STORY_MENTIONS_LOG.removeLast();
                    }
                }
                InstagramLogger.localNote("Hidden/tagged Story mention inspected");
            }
        } catch (Throwable ignored) {
        }
    }

    public static List<String> getStoryMentionsSnapshot() {
        synchronized (STORY_MENTIONS_LOG) {
            return new ArrayList<>(STORY_MENTIONS_LOG);
        }
    }

    // ── 7. Passive Follower Tracker (Read-Only View + Explicit Commit) ─────────

    public static void onFollowRowBound(Object rowState) {
        if (rowState == null || !InstagramSettings.isActive(InstagramPatchFeature.PASSIVE_FOLLOWER_TRACKER)) {
            return;
        }
        String handle = extractUsername(rowState);
        if (handle != null && !handle.isEmpty()) {
            CURRENT_FOLLOWER_SCAN.add(handle);
        }
    }

    public static String getFollowerStatusSummary() {
        return InstagramI18n.t(
                "Đã quét phiên này: " + CURRENT_FOLLOWER_SCAN.size()
                        + " | Mốc so sánh: " + BASELINE_FOLLOWERS.size()
                        + " | Hủy theo dõi gần nhất: " + LAST_UNFOLLOWERS.size(),
                "Scanned this session: " + CURRENT_FOLLOWER_SCAN.size()
                        + " | Baseline: " + BASELINE_FOLLOWERS.size()
                        + " | Last unfollowers: " + LAST_UNFOLLOWERS.size()
        );
    }

    public static List<String> commitFollowerSnapshotAndDiff() {
        List<String> unfollowed = new ArrayList<>();
        synchronized (BASELINE_FOLLOWERS) {
            if (!BASELINE_FOLLOWERS.isEmpty() && !CURRENT_FOLLOWER_SCAN.isEmpty()) {
                for (String prev : BASELINE_FOLLOWERS) {
                    if (!CURRENT_FOLLOWER_SCAN.contains(prev)) {
                        unfollowed.add(prev);
                    }
                }
            }
            if (!CURRENT_FOLLOWER_SCAN.isEmpty()) {
                BASELINE_FOLLOWERS.clear();
                BASELINE_FOLLOWERS.addAll(CURRENT_FOLLOWER_SCAN);
                CURRENT_FOLLOWER_SCAN.clear();
            }
        }
        if (!unfollowed.isEmpty()) {
            LAST_UNFOLLOWERS.clear();
            LAST_UNFOLLOWERS.addAll(unfollowed);
        }
        return new ArrayList<>(LAST_UNFOLLOWERS);
    }

    // ── 8. Safe JPEG EXIF/GPS Scrubber Utility (Handles 0xFF fill & standalone markers) ──

    public static byte[] scrubJpegExifGps(byte[] jpegBytes) {
        if (jpegBytes == null || jpegBytes.length < 4
                || (jpegBytes[0] & 0xFF) != 0xFF || (jpegBytes[1] & 0xFF) != 0xD8) {
            return jpegBytes;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream(jpegBytes.length);
        out.write(0xFF);
        out.write(0xD8);
        int i = 2;
        int n = jpegBytes.length;
        while (i < n) {
            if ((jpegBytes[i] & 0xFF) != 0xFF) {
                out.write(jpegBytes, i, n - i);
                break;
            }
            // Skip ITU-T T.81 repeated 0xFF fill bytes
            while (i < n && (jpegBytes[i] & 0xFF) == 0xFF) {
                i++;
            }
            if (i >= n) {
                break;
            }
            int marker = jpegBytes[i] & 0xFF;
            i++;
            // Standalone markers with no length field (TEM 0x01, RST0..7 0xD0..0xD7, EOI 0xD9)
            if (marker == 0x01 || (marker >= 0xD0 && marker <= 0xD7)) {
                out.write(0xFF);
                out.write(marker);
                continue;
            }
            if (marker == 0xD9) {
                out.write(0xFF);
                out.write(0xD9);
                break;
            }
            if (marker == 0xDA) {
                // Start of Scan: copy remaining entropy-coded image data verbatim
                out.write(0xFF);
                out.write(0xDA);
                out.write(jpegBytes, i, n - i);
                break;
            }
            if (i + 2 > n) {
                break;
            }
            int segLen = ((jpegBytes[i] & 0xFF) << 8) | (jpegBytes[i + 1] & 0xFF);
            if (segLen < 2 || i + segLen > n) {
                out.write(0xFF);
                out.write(marker);
                out.write(jpegBytes, i, n - i);
                break;
            }
            // Strip APP1 (EXIF/XMP), APP13 (IPTC), and COM (0xFE) comments
            if (marker != 0xE1 && marker != 0xED && marker != 0xFE) {
                out.write(0xFF);
                out.write(marker);
                out.write(jpegBytes, i, segLen);
            }
            i += segLen;
        }
        return out.toByteArray();
    }

    // ── 9. Runtime MobileConfig Override Engine (Atomic Volatile Map Swap) ────

    public static void reloadMobileConfigOverrides() {
        Map<String, Object> next = new HashMap<>();
        try {
            String raw = InstagramSettings.getMobileConfigOverridesJson();
            if (raw != null && !raw.isEmpty() && !"{}".equals(raw.trim())) {
                JSONObject obj = new JSONObject(raw);
                Iterator<String> it = obj.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    Object v = obj.opt(k);
                    if (k != null && v != null && v != JSONObject.NULL) {
                        next.put(k.trim(), v);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        mcOverrides = Collections.unmodifiableMap(next);
    }

    public static boolean overrideBoolean(long specifier, boolean original) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.MOBILECONFIG_OVERRIDE_ENGINE)) {
            return original;
        }
        Object v = lookupOverride(specifier);
        return v instanceof Boolean ? (Boolean) v : original;
    }

    public static long overrideLong(long specifier, long original) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.MOBILECONFIG_OVERRIDE_ENGINE)) {
            return original;
        }
        Object v = lookupOverride(specifier);
        return v instanceof Number ? ((Number) v).longValue() : original;
    }

    public static double overrideDouble(long specifier, double original) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.MOBILECONFIG_OVERRIDE_ENGINE)) {
            return original;
        }
        Object v = lookupOverride(specifier);
        return v instanceof Number ? ((Number) v).doubleValue() : original;
    }

    public static String overrideString(long specifier, String original) {
        if (!InstagramSettings.isActive(InstagramPatchFeature.MOBILECONFIG_OVERRIDE_ENGINE)) {
            return original;
        }
        Object v = lookupOverride(specifier);
        return v instanceof String ? (String) v : original;
    }

    private static Object lookupOverride(long specifier) {
        Map<String, Object> map = mcOverrides;
        if (map.isEmpty()) {
            return null;
        }
        Object direct = map.get(Long.toString(specifier));
        if (direct != null) {
            return direct;
        }
        return map.get("0x" + Long.toHexString(specifier));
    }

    // ── 10. Async Symlink-Safe Media Cache Cleaner ─────────────────────────────

    public static void clearMediaCachesAsync(final Context ctx, final Runnable onDoneUi) {
        if (ctx == null) {
            return;
        }
        final Context appCtx = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        IO_POOL.execute(new Runnable() {
            @Override
            public void run() {
                long before = measureCacheBytes(appCtx);
                deleteChildrenSafe(appCtx.getCacheDir());
                deleteChildrenSafe(appCtx.getExternalCacheDir());
                long after = measureCacheBytes(appCtx);
                final long freed = Math.max(0L, before - after);
                final String msg = InstagramI18n.t(
                        "Đã giải phóng " + String.format(Locale.US, "%.1f MB", freed / (1024.0 * 1024.0)),
                        "Freed " + String.format(Locale.US, "%.1f MB", freed / (1024.0 * 1024.0))
                );
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        toast(appCtx, msg);
                        if (onDoneUi != null) {
                            onDoneUi.run();
                        }
                    }
                });
            }
        });
    }

    public static long measureCacheBytes(Context ctx) {
        if (ctx == null) {
            return 0L;
        }
        return dirSize(ctx.getCacheDir(), 0) + dirSize(ctx.getExternalCacheDir(), 0);
    }

    private static long dirSize(File f, int depth) {
        if (f == null || !f.exists() || depth > 8 || isSymlink(f)) {
            return 0L;
        }
        if (f.isFile()) {
            return f.length();
        }
        long sum = 0L;
        File[] kids = f.listFiles();
        if (kids != null) {
            for (File k : kids) {
                sum += dirSize(k, depth + 1);
            }
        }
        return sum;
    }

    private static void deleteChildrenSafe(File dir) {
        if (dir == null || !dir.isDirectory() || isSymlink(dir)) {
            return;
        }
        File[] kids = dir.listFiles();
        if (kids == null) {
            return;
        }
        for (File k : kids) {
            if (isSymlink(k)) {
                continue;
            }
            if (k.isDirectory()) {
                deleteChildrenSafe(k);
            }
            try {
                k.delete();
            } catch (Throwable ignored) {
            }
        }
    }

    private static boolean isSymlink(File file) {
        try {
            File parent = file.getParentFile();
            if (parent == null) {
                return false;
            }
            File canonParent = parent.getCanonicalFile();
            File expected = new File(canonParent, file.getName());
            return !expected.getCanonicalFile().equals(expected.getAbsoluteFile());
        } catch (Throwable ignored) {
            return true;
        }
    }

    // ── 11. Hardened Scoped Storage Downloader (IS_PENDING + Meta CDN Allowlist) ─

    public static String sanitizeFileToken(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "media";
        }
        String clean = raw.replaceAll("[^A-Za-z0-9._-]", "_");
        while (clean.contains("..")) {
            clean = clean.replace("..", "_");
        }
        while (clean.startsWith(".")) {
            clean = clean.substring(1);
        }
        if (clean.isEmpty()) {
            return "media";
        }
        return clean.length() > 80 ? clean.substring(0, 80) : clean;
    }

    public static boolean isAllowedMetaCdnUrl(String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        try {
            URI u = new URI(url.trim());
            if (!"https".equalsIgnoreCase(u.getScheme())) {
                return false;
            }
            String host = u.getHost();
            if (host == null || host.isEmpty()) {
                return false;
            }
            String h = host.toLowerCase(Locale.US);
            return h.endsWith(".cdninstagram.com")
                    || h.equals("cdninstagram.com")
                    || h.endsWith(".fbcdn.net")
                    || h.equals("fbcdn.net")
                    || h.endsWith(".instagram.com")
                    || h.equals("instagram.com");
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static void downloadUrlToGallery(final Context ctx, final String url, final String baseName, final boolean isVideoHint) {
        if (!isAllowedMetaCdnUrl(url)) {
            toast(ctx, InstagramI18n.t("Từ chối tải từ nguồn không hợp lệ.", "Blocked untrusted download host."));
            return;
        }
        final Context appCtx = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        toast(appCtx, InstagramI18n.t("Đang tải xuống chất lượng cao...", "Downloading HD media..."));
        IO_POOL.execute(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection conn = null;
                try {
                    String currentUrl = url;
                    for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
                        if (!isAllowedMetaCdnUrl(currentUrl)) {
                            throw new IOException("Disallowed redirect host");
                        }
                        conn = (HttpURLConnection) new URL(currentUrl).openConnection();
                        conn.setConnectTimeout(15000);
                        conn.setReadTimeout(30000);
                        conn.setInstanceFollowRedirects(false);
                        int code = conn.getResponseCode();
                        if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                            String loc = conn.getHeaderField("Location");
                            conn.disconnect();
                            conn = null;
                            if (loc == null || loc.isEmpty()) {
                                throw new IOException("Empty redirect");
                            }
                            currentUrl = loc;
                            continue;
                        }
                        if (code < 200 || code >= 300) {
                            throw new IOException("HTTP " + code);
                        }
                        break;
                    }
                    if (conn == null) {
                        throw new IOException("Redirect limit exceeded");
                    }
                    String ct = conn.getContentType();
                    boolean isVideo = isVideoHint;
                    if (ct != null) {
                        String lowerCt = ct.toLowerCase(Locale.US);
                        if (lowerCt.startsWith("video/")) {
                            isVideo = true;
                        } else if (lowerCt.startsWith("image/")) {
                            isVideo = false;
                        }
                    }
                    InputStream in = conn.getInputStream();
                    try {
                        writeToMediaStore(appCtx, in, sanitizeFileToken(baseName), isVideo);
                    } finally {
                        in.close();
                    }
                    toast(appCtx, InstagramI18n.t("Đã lưu vào thư viện (Instagram X0R).", "Saved to gallery (Instagram X0R)."));
                } catch (Throwable t) {
                    InstagramLogger.error("Media download failed", t);
                    toast(appCtx, InstagramI18n.t("Tải xuống thất bại.", "Download failed."));
                } finally {
                    if (conn != null) {
                        conn.disconnect();
                    }
                }
            }
        });
    }

    private static void writeToMediaStore(Context ctx, InputStream in, String safeBaseName, boolean isVideo) throws IOException {
        String ext = isVideo ? ".mp4" : ".jpg";
        String mime = isVideo ? "video/mp4" : "image/jpeg";
        String fileName = sanitizeFileToken(safeBaseName) + ext;

        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = ctx.getContentResolver();
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            cv.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    (isVideo ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES) + "/Instagram X0R");
            cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
            Uri collection = isVideo ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
            Uri uri = cr.insert(collection, cv);
            if (uri == null) {
                throw new IOException("MediaStore insert returned null");
            }
            boolean ok = false;
            try {
                OutputStream out = cr.openOutputStream(uri);
                if (out == null) {
                    throw new IOException("MediaStore openOutputStream returned null");
                }
                try {
                    copyStreamCapped(in, out);
                } finally {
                    out.close();
                }
                ContentValues done = new ContentValues();
                done.put(MediaStore.MediaColumns.IS_PENDING, 0);
                cr.update(uri, done, null, null);
                ok = true;
            } finally {
                if (!ok) {
                    try {
                        cr.delete(uri, null, null);
                    } catch (Throwable ignored) {
                    }
                }
            }
            return;
        }

        // Legacy API 28 with strict canonical confinement
        File root = Environment.getExternalStoragePublicDirectory(
                isVideo ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES);
        File outDir = new File(root, "Instagram X0R");
        if (!outDir.exists()) {
            outDir.mkdirs();
        }
        File outFile = new File(outDir, fileName);
        String canonDir = outDir.getCanonicalPath() + File.separator;
        if (!outFile.getCanonicalPath().startsWith(canonDir)) {
            throw new IOException("Path traversal blocked");
        }
        FileOutputStream fos = new FileOutputStream(outFile);
        try {
            copyStreamCapped(in, fos);
        } finally {
            fos.close();
        }
    }

    private static void copyStreamCapped(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[16384];
        long total = 0L;
        int n;
        while ((n = in.read(buf)) != -1) {
            total += n;
            if (total > MAX_DOWNLOAD_BYTES) {
                throw new IOException("Download exceeds 250 MB safety cap");
            }
            out.write(buf, 0, n);
        }
        out.flush();
    }

    // ── 12. Structural Reflective Extractors (Zero toString() URL Scraping) ────

    private static Object resolveCarouselItem(Object media, int index) {
        if (media == null || index < 0) {
            return media;
        }
        String getter = carouselGetter();
        if (getter != null && !getter.isEmpty()) {
            try {
                Method m = media.getClass().getMethod(getter);
                Object res = m.invoke(media);
                if (res instanceof List) {
                    List<?> list = (List<?>) res;
                    if (index < list.size() && list.get(index) != null) {
                        return list.get(index);
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return media;
    }

    private static String extractCdnMediaUrl(Object media) {
        if (media == null) {
            return null;
        }
        String[] candidates = {"getVideoUrl", "getImageUrl", "getUrl", "A01", "A00"};
        for (String name : candidates) {
            try {
                Method m = media.getClass().getMethod(name);
                if (m.getParameterTypes().length == 0) {
                    String found = extractAllowedUrlObject(m.invoke(media));
                    if (found != null) {
                        return found;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        try {
            for (Field f : media.getClass().getDeclaredFields()) {
                f.setAccessible(true);
                String found = extractAllowedUrlObject(f.get(media));
                if (found != null) {
                    return found;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String extractProfilePicUrl(Object user) {
        if (user == null) {
            return null;
        }
        String[] methods = {"getHdProfilePicUrlInfo", "getProfilePicUrl"};
        for (String name : methods) {
            try {
                Method m = user.getClass().getMethod(name);
                if (m.getParameterTypes().length == 0) {
                    String found = extractAllowedUrlObject(m.invoke(user));
                    if (found != null) {
                        return found;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return extractCdnMediaUrl(user);
    }

    private static String extractAllowedUrlObject(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof String) {
            String s = ((String) obj).trim();
            return isAllowedMetaCdnUrl(s) ? s : null;
        }
        try {
            Method getUrl = obj.getClass().getMethod("getUrl");
            if (getUrl.getParameterTypes().length == 0) {
                Object u = getUrl.invoke(obj);
                if (u instanceof String && isAllowedMetaCdnUrl((String) u)) {
                    return ((String) u).trim();
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Object extractMediaFromHelper(Object helper) {
        if (helper == null) {
            return null;
        }
        try {
            for (Field f : helper.getClass().getDeclaredFields()) {
                if (f.getType().getName().contains("feed.media.Media")) {
                    f.setAccessible(true);
                    return f.get(helper);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private static <T> T extractFieldOfType(Object obj, Class<T> type) {
        if (obj == null) {
            return null;
        }
        try {
            for (Field f : obj.getClass().getDeclaredFields()) {
                if (type.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    return (T) f.get(obj);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String extractUsername(Object row) {
        if (row == null) {
            return null;
        }
        try {
            Method m = row.getClass().getMethod("getUsername");
            Object res = m.invoke(row);
            if (res instanceof String && !((String) res).isEmpty()) {
                return (String) res;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean looksLikeVideo(String url) {
        String l = url.toLowerCase(Locale.US);
        return l.contains(".mp4") || l.contains("mime_type=video") || l.contains("video_dashinit");
    }

    private static String timestampName() {
        return new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
    }

    private static void toast(final Context ctx, final String text) {
        if (ctx == null || text == null) {
            return;
        }
        MAIN.post(new Runnable() {
            @Override
            public void run() {
                try {
                    Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {
                }
            }
        });
    }
}
