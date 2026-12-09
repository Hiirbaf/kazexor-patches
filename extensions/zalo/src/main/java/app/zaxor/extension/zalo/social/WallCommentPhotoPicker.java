package app.zaxor.extension.zalo.social;

import android.app.Activity;
import android.app.Fragment;
import android.app.FragmentManager;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.provider.MediaStore;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import app.zaxor.extension.zalo.shared.ZaloEnv;
import app.zaxor.extension.zalo.buglog.Hits;
import app.zaxor.extension.zalo.buglog.Patch;
import app.zaxor.extension.zalo.buglog.ZaxorLog;
import app.zaxor.extension.zalo.settings.ZaxorPrefs;
import app.zaxor.extension.zalo.ui.ZaloUi;

/**
 * Adds a Google Photos / Android System Photo Picker button next to Zalo's default
 * gallery icon inside the Timeline / Wall comment composer ({@code QuickCommentView}),
 * resolving GitHub Issue #20.
 */
public final class WallCommentPhotoPicker {
    private static final String TAG = "WallCommentPhotoPicker";
    private static final String BUTTON_TAG = "zaxor_wall_gphotos_btn";
    private static final String FRAGMENT_TAG = "zaxor_wall_gphotos_picker_frag";
    private static final String TEMP_PREFIX = "zaxor_wall_cmt_";
    private static final int REQUEST_CODE_PICK_PHOTO = 11118;
    private static final long MAX_COPY_BYTES = 20L * 1024L * 1024L;
    private static final long STALE_TEMP_AGE_MS = 60L * 60L * 1000L;

    private static final String STOCK_PHOTOS_PKG = "com.google.android.apps.photos";
    private static final String MORPHE_PHOTOS_PKG = "app.morphe.android.apps.photos";
    private static final String ZALO_MEDIA_ITEM_CLASS = "com.zing.zalo.data.mediapicker.model.MediaItem";

    private static final ExecutorService COPY_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "zaxor-wall-photo-copy");
        t.setDaemon(true);
        return t;
    });
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static final class PendingQuickComment {
        final WeakReference<Object> quickCommentView;
        final WeakReference<LinearLayout> root;

        PendingQuickComment(Object quickCommentView, LinearLayout root) {
            this.quickCommentView = new WeakReference<>(quickCommentView);
            this.root = new WeakReference<>(root);
        }
    }

    private static final int MAX_PENDING_DEPTH = 8;
    private static final ThreadLocal<Deque<PendingQuickComment>> PENDING_LAYOUT = new ThreadLocal<>();
    private static volatile WeakReference<Object> activeCommentViewRef = new WeakReference<>(null);

    private WallCommentPhotoPicker() { }

    /**
     * Hooked at index 0 of {@code QuickCommentView.R6(LinearLayout)} before D8/R8 reuses
     * {@code p0}/{@code p1} registers for unrelated local variables. Reentrant-safe via bounded stack.
     */
    public static void rememberCommentRoot(Object quickCommentView, LinearLayout root) {
        if (quickCommentView == null || root == null) {
            return;
        }
        Deque<PendingQuickComment> stack = PENDING_LAYOUT.get();
        if (stack == null) {
            stack = new ArrayDeque<>(2);
            PENDING_LAYOUT.set(stack);
        }
        while (stack.size() >= MAX_PENDING_DEPTH) {
            stack.removeLast();
        }
        stack.push(new PendingQuickComment(quickCommentView, root));
    }

    /**
     * Zero-argument hook invoked at every {@code return-void} of {@code QuickCommentView.R6(LinearLayout)},
     * immune to D8 register reuse of {@code p0}/{@code p1} (fixes Issue #22 VerifyError at 0x45B).
     */
    public static void attachPending() {
        Deque<PendingQuickComment> stack = PENDING_LAYOUT.get();
        if (stack == null || stack.isEmpty()) {
            PENDING_LAYOUT.remove();
            return;
        }
        PendingQuickComment pending = stack.pop();
        if (stack.isEmpty()) {
            PENDING_LAYOUT.remove();
        }
        if (pending == null) return;
        Object qcv = pending.quickCommentView.get();
        LinearLayout root = pending.root.get();
        if (qcv != null && root != null) {
            attachToQuickCommentView(qcv, root);
        }
    }

    static int pendingRootDepthForTest() {
        Deque<PendingQuickComment> stack = PENDING_LAYOUT.get();
        return stack == null ? 0 : stack.size();
    }

    /** Replaced at patch time with {@code QuickCommentView}'s presenter field name. */
    public static String bakedPresenterFieldName() {
        return "";
    }

    /** Replaced at patch time with the presenter's {@code (ArrayList)V} media callback name. */
    public static String bakedPresenterOnMediaMethodName() {
        return "";
    }

    /** Checks whether Wall Comment Google Photos Picker is enabled in Zaxor Settings. */
    public static boolean isEnabled(Context context) {
        if (context == null) return false;
        return ZaxorPrefs.bool(context, ZaxorPrefs.WALL_COMMENT_GOOGLE_PHOTOS, true);
    }

    /**
     * Hooked at the end of {@code QuickCommentView.R6(LinearLayout)} to inject a Google Photos /
     * System Photo Picker icon button right next to {@code btnGallery} and wire a long-press
     * shortcut on {@code btnGallery} itself.
     */
    public static void attachToQuickCommentView(Object quickCommentView, LinearLayout root) {
        if (quickCommentView == null || root == null) return;
        Context ctx = root.getContext();
        if (ctx == null || !isEnabled(ctx)) return;

        try {
            int btnGalleryId = ctx.getResources().getIdentifier("btnGallery", "id", ctx.getPackageName());
            if (btnGalleryId == 0) return;
            View btnGallery = root.findViewById(btnGalleryId);
            if (btnGallery == null) return;
            if (!(btnGallery.getParent() instanceof ViewGroup)) return;
            ViewGroup parent = (ViewGroup) btnGallery.getParent();

            if (parent.findViewWithTag(BUTTON_TAG) != null) return;

            ImageView photosBtn = new ImageView(ctx);
            photosBtn.setTag(BUTTON_TAG);
            photosBtn.setClickable(true);
            photosBtn.setFocusable(true);
            photosBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            photosBtn.setPadding(
                    btnGallery.getPaddingLeft(),
                    btnGallery.getPaddingTop(),
                    btnGallery.getPaddingRight(),
                    btnGallery.getPaddingBottom()
            );

            boolean vi = ZaloEnv.isVietnamese(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, ctx);
            photosBtn.setContentDescription(vi
                    ? "Chọn ảnh từ Google Photos"
                    : "Pick photo from Google Photos");

            boolean darkSurface = isDarkSurface(ctx, root);
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setShape(GradientDrawable.OVAL);
            badgeBg.setColor(resolveBackdropFillColor(darkSurface));
            int strokePx = Math.max(1, Math.round(ctx.getResources().getDisplayMetrics().density));
            badgeBg.setStroke(strokePx, resolveBackdropStrokeColor(darkSurface));
            photosBtn.setBackground(badgeBg);

            Drawable icon = resolvePhotosIcon(ctx);
            if (icon != null) {
                photosBtn.clearColorFilter();
                photosBtn.setImageDrawable(icon);
            } else {
                photosBtn.setImageResource(android.R.drawable.ic_menu_gallery);
                photosBtn.setColorFilter(resolveFallbackTintColor(darkSurface), PorterDuff.Mode.SRC_IN);
            }

            ViewGroup.LayoutParams origLp = btnGallery.getLayoutParams();
            ViewGroup.LayoutParams newLp = copyLayoutParams(ctx, origLp);
            int insertIndex = Math.max(0, parent.indexOfChild(btnGallery) + 1);
            parent.addView(photosBtn, insertIndex, newLp);

            final WeakReference<Object> qcvRef = new WeakReference<>(quickCommentView);
            photosBtn.setOnClickListener(v -> {
                Object qcv = qcvRef.get();
                if (qcv != null) {
                    launchPicker(qcv, v.getContext());
                }
            });
            btnGallery.setOnLongClickListener(v -> {
                Object qcv = qcvRef.get();
                if (qcv != null) {
                    launchPicker(qcv, v.getContext());
                    return true;
                }
                return false;
            });
            Hits.wallCommentGooglePhotosPicker();
        } catch (Throwable error) {
            ZaxorLog.swallowedOnce(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG,
                    "attachToQuickCommentView failed", error);
        }
    }

    private static ViewGroup.LayoutParams copyLayoutParams(Context ctx, ViewGroup.LayoutParams orig) {
        int fallbackSize = Math.round(32f * ctx.getResources().getDisplayMetrics().density);
        int w = (orig != null && orig.width > 0) ? orig.width : fallbackSize;
        int h = (orig != null && orig.height > 0) ? orig.height : fallbackSize;
        if (orig instanceof LinearLayout.LayoutParams) {
            LinearLayout.LayoutParams src = (LinearLayout.LayoutParams) orig;
            LinearLayout.LayoutParams dst = new LinearLayout.LayoutParams(w, h);
            dst.gravity = src.gravity;
            dst.setMargins(src.leftMargin, src.topMargin, src.rightMargin, src.bottomMargin);
            return dst;
        }
        if (orig instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams src = (ViewGroup.MarginLayoutParams) orig;
            ViewGroup.MarginLayoutParams dst = new ViewGroup.MarginLayoutParams(w, h);
            dst.setMargins(src.leftMargin, src.topMargin, src.rightMargin, src.bottomMargin);
            return dst;
        }
        return new ViewGroup.LayoutParams(w, h);
    }

    private static Drawable resolvePhotosIcon(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        for (String pkg : new String[] { STOCK_PHOTOS_PKG, MORPHE_PHOTOS_PKG }) {
            try {
                return pm.getApplicationIcon(pkg);
            } catch (Throwable ignored) { }
        }
        return null;
    }

    static boolean isDarkSurface(Context ctx, View anchor) {
        if (ctx == null) return false;
        try {
            if (ZaloUi.isDarkMode(ctx, anchor)) return true;
        } catch (Throwable ignored) { }
        try {
            Configuration cfg = ctx.getResources() != null ? ctx.getResources().getConfiguration() : null;
            if (cfg != null && (cfg.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES) {
                return true;
            }
        } catch (Throwable ignored) { }
        return false;
    }

    /** High-contrast tint for the fallback gallery icon on dark/AMOLED vs light comment bars (#20). */
    static int resolveFallbackTintColor(boolean darkSurface) {
        return darkSurface ? 0xFFF4F7FF : 0xFF1F2937;
    }

    /** Subtle circular badge fill so Google Photos / fallback icon stays unmistakable on black AMOLED (#20). */
    static int resolveBackdropFillColor(boolean darkSurface) {
        return darkSurface ? 0x2EFFFFFF : 0x14000000;
    }

    /** Subtle 1dp circular badge outline for dark/AMOLED vs light comment bars (#20). */
    static int resolveBackdropStrokeColor(boolean darkSurface) {
        return darkSurface ? 0x59FFFFFF : 0x26000000;
    }

    static String selectPickerAction(int sdkInt, boolean hasGooglePhotos) {
        if (hasGooglePhotos) return Intent.ACTION_GET_CONTENT;
        if (sdkInt >= 33) return MediaStore.ACTION_PICK_IMAGES;
        return Intent.ACTION_CHOOSER;
    }

    /** Builds the best available Intent: Google Photos directly if installed, else Android Photo Picker / chooser. */
    static Intent buildPickerIntent(Context ctx, int sdkInt) {
        if (ctx != null) {
            PackageManager pm = ctx.getPackageManager();
            for (String pkg : new String[] { STOCK_PHOTOS_PKG, MORPHE_PHOTOS_PKG }) {
                try {
                    if (pm.getPackageInfo(pkg, 0) != null) {
                        Intent gp = new Intent(Intent.ACTION_GET_CONTENT);
                        gp.setType("image/*");
                        gp.addCategory(Intent.CATEGORY_OPENABLE);
                        List<ResolveInfo> resolved = pm.queryIntentActivities(gp, 0);
                        if (resolved != null) {
                            for (ResolveInfo ri : resolved) {
                                if (ri != null && ri.activityInfo != null && pkg.equals(ri.activityInfo.packageName)) {
                                    gp.setComponent(new ComponentName(pkg, ri.activityInfo.name));
                                    return gp;
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) { }
            }
        }
        if (sdkInt >= 33) {
            Intent pickImages = new Intent(MediaStore.ACTION_PICK_IMAGES);
            pickImages.setType("image/*");
            return pickImages;
        }
        Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
        fallback.setType("image/*");
        fallback.addCategory(Intent.CATEGORY_OPENABLE);
        boolean vi = ctx != null && ZaloEnv.isVietnamese(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, ctx);
        return Intent.createChooser(fallback, vi ? "Chọn ảnh bình luận" : "Choose comment photo");
    }

    @SuppressWarnings("deprecation")
    public static void launchPicker(Object quickCommentView, Context context) {
        Activity activity = unwrapActivity(context);
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;

        activeCommentViewRef = new WeakReference<>(quickCommentView);
        FragmentManager fm = null;
        WallCommentPickerFragment frag = null;
        try {
            fm = activity.getFragmentManager();
            Fragment existing = fm.findFragmentByTag(FRAGMENT_TAG);
            if (existing != null) {
                fm.beginTransaction().remove(existing).commitAllowingStateLoss();
            }
            frag = new WallCommentPickerFragment();
            fm.beginTransaction().add(frag, FRAGMENT_TAG).commitAllowingStateLoss();
            fm.executePendingTransactions();
            Intent intent = buildPickerIntent(activity, Build.VERSION.SDK_INT);
            frag.startActivityForResult(intent, REQUEST_CODE_PICK_PHOTO);
        } catch (Throwable error) {
            if (fm != null && frag != null) {
                try {
                    fm.beginTransaction().remove(frag).commitAllowingStateLoss();
                } catch (Throwable ignored) { }
            }
            ZaxorLog.w(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG, "launchPicker failed", error);
            boolean vi = ZaloEnv.isVietnamese(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, activity);
            Toast.makeText(activity,
                    vi ? "Không thể mở trình chọn ảnh." : "Could not open photo picker.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private static Activity unwrapActivity(Context context) {
        Context cur = context;
        int depth = 0;
        while (cur instanceof ContextWrapper && depth++ < 12) {
            if (cur instanceof Activity) return (Activity) cur;
            cur = ((ContextWrapper) cur).getBaseContext();
        }
        return cur instanceof Activity ? (Activity) cur : null;
    }

    static boolean isAllowedContentUri(Uri uri) {
        if (uri == null || !"content".equalsIgnoreCase(uri.getScheme())) return false;
        String auth = uri.getAuthority();
        return auth != null && !auth.trim().isEmpty();
    }

    static boolean isOwnAuthority(String authority, String ownPackage) {
        if (authority == null || authority.trim().isEmpty()) return true;
        if (ownPackage == null || ownPackage.isEmpty()) return false;
        String lowAuth = authority.trim().toLowerCase(Locale.ROOT);
        String lowPkg = ownPackage.trim().toLowerCase(Locale.ROOT);
        return lowAuth.equals(lowPkg) || lowAuth.startsWith(lowPkg + ".");
    }

    private static boolean isExternalAllowedContentUri(Context appContext, Uri uri) {
        if (appContext == null || !isAllowedContentUri(uri)) return false;
        String auth = uri.getAuthority();
        if (isOwnAuthority(auth, appContext.getPackageName())) return false;
        try {
            ProviderInfo pi = appContext.getPackageManager().resolveContentProvider(auth, 0);
            if (pi != null && pi.applicationInfo != null && pi.applicationInfo.uid == Process.myUid()) {
                return false;
            }
        } catch (Throwable ignored) { }
        return true;
    }

    static boolean hasAllowedImageMagicBytes(byte[] head, int len) {
        if (head == null || len < 4) return false;
        // JPEG: FF D8 FF
        if ((head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8 && (head[2] & 0xFF) == 0xFF) return true;
        // PNG: 89 50 4E 47
        if ((head[0] & 0xFF) == 0x89 && head[1] == 0x50 && head[2] == 0x4E && head[3] == 0x47) return true;
        // GIF87a / GIF89a
        if (len >= 6 && head[0] == 'G' && head[1] == 'I' && head[2] == 'F' && head[3] == '8'
                && (head[4] == '7' || head[4] == '9') && head[5] == 'a') return true;
        // WebP: RIFF....WEBP
        if (len >= 12 && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F'
                && head[8] == 'W' && head[9] == 'E' && head[10] == 'B' && head[11] == 'P') return true;
        // ISO BMFF (HEIC/HEIF/AVIF): ....ftyp
        if (len >= 12 && head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p') return true;
        return false;
    }

    /**
     * Confused-deputy defense: rejects {@code content://} URIs backed by our own UID/package
     * so a malicious chooser target on API 26-32 cannot reflect Zalo's private FileProvider files.
     */
    static boolean isOwnProviderUri(Context appContext, Uri uri) {
        if (appContext == null || uri == null) return true;
        if (uri.getUserInfo() != null) return true;
        String authority = uri.getAuthority();
        if (authority == null || authority.isEmpty()) return true;
        int atIdx = authority.lastIndexOf('@');
        if (atIdx >= 0) {
            authority = authority.substring(atIdx + 1);
        }
        if (authority.isEmpty()) return true;
        String authLower = authority.toLowerCase(Locale.ROOT);
        String ownPkg = appContext.getPackageName();
        if (ownPkg != null && !ownPkg.isEmpty()) {
            String ownLower = ownPkg.toLowerCase(Locale.ROOT);
            if (authLower.equals(ownLower) || authLower.startsWith(ownLower + ".")) {
                return true;
            }
        }
        try {
            PackageManager pm = appContext.getPackageManager();
            if (pm != null) {
                ProviderInfo pi = pm.resolveContentProvider(authority, 0);
                if (pi != null && pi.applicationInfo != null && pi.applicationInfo.uid == Process.myUid()) {
                    return true;
                }
            }
        } catch (Throwable ignored) { }
        return false;
    }

    /**
     * Validates real image file magic bytes (JPEG, PNG, GIF, WEBP, HEIF/HEIC/AVIF) so non-image
     * payloads cannot bypass validation when {@code ContentResolver.getType()} returns null.
     */
    static boolean isValidImageHeader(byte[] header, int len) {
        if (header == null || len < 4) return false;
        // JPEG: FF D8 FF
        if ((header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF) {
            return true;
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (len >= 8
                && (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A) {
            return true;
        }
        // GIF87a / GIF89a
        if (len >= 6
                && header[0] == 'G' && header[1] == 'I' && header[2] == 'F' && header[3] == '8'
                && (header[4] == '7' || header[4] == '9') && header[5] == 'a') {
            return true;
        }
        // WEBP: RIFF....WEBP
        if (len >= 12
                && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return true;
        }
        // ISO BMFF still-image brands (HEIF/HEIC/AVIF): ....ftyp + image major brand (reject MP4 video containers)
        if (len >= 12
                && header[4] == 'f' && header[5] == 't' && header[6] == 'y' && header[7] == 'p') {
            String brand = new String(new char[]{
                    (char) (header[8] & 0xFF),
                    (char) (header[9] & 0xFF),
                    (char) (header[10] & 0xFF),
                    (char) (header[11] & 0xFF),
            });
            return "heic".equals(brand) || "heix".equals(brand) || "hevc".equals(brand)
                    || "hevx".equals(brand) || "mif1".equals(brand) || "msf1".equals(brand)
                    || "avif".equals(brand) || "avis".equals(brand);
        }
        return false;
    }

    static Uri extractSelectedUri(Intent data) {
        if (data == null) return null;
        Uri direct = data.getData();
        if (isAllowedContentUri(direct)) return direct;
        ClipData clip = data.getClipData();
        if (clip != null && clip.getItemCount() > 0) {
            Uri clipUri = clip.getItemAt(0).getUri();
            if (isAllowedContentUri(clipUri)) return clipUri;
        }
        return null;
    }

    static String resolveExtension(String mimeType) {
        if (mimeType == null) return ".jpg";
        String lower = mimeType.toLowerCase(Locale.ROOT);
        if (lower.contains("png")) return ".png";
        if (lower.contains("webp")) return ".webp";
        if (lower.contains("gif")) return ".gif";
        if (lower.contains("heic") || lower.contains("heif")) return ".heic";
        return ".jpg";
    }

    static void cleanupStaleTempFiles(File cacheDir, long nowMs) {
        if (cacheDir == null || !cacheDir.isDirectory()) return;
        File[] files = cacheDir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f == null || !f.getName().startsWith(TEMP_PREFIX)) continue;
            try {
                if (Files.isSymbolicLink(f.toPath())) continue;
            } catch (Throwable ignored) { continue; }
            if (f.isFile() && (nowMs - f.lastModified()) > STALE_TEMP_AGE_MS) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
    }

    private static void importSelectedUri(Context appContext, Uri uri) {
        if (appContext == null || !isAllowedContentUri(uri)) return;
        if (isOwnProviderUri(appContext, uri)) {
            ZaxorLog.w(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG,
                    "Rejected own-provider content URI from external photo picker");
            return;
        }
        COPY_EXECUTOR.execute(() -> {
            File cacheDir = appContext.getCacheDir();
            cleanupStaleTempFiles(cacheDir, System.currentTimeMillis());

            ContentResolver cr = appContext.getContentResolver();
            String mime = null;
            try {
                mime = cr.getType(uri);
            } catch (Throwable ignored) { }
            if (mime != null && !mime.toLowerCase(Locale.ROOT).startsWith("image/")) {
                ZaxorLog.w(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG,
                        "Rejected non-image MIME type from photo picker");
                return;
            }
            File outFile;
            try {
                outFile = File.createTempFile(TEMP_PREFIX, resolveExtension(mime), cacheDir);
            } catch (Throwable error) {
                ZaxorLog.w(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG, "Failed to allocate temp photo file", error);
                return;
            }

            long total = 0;
            byte[] header = new byte[16];
            int headerLen = 0;
            try (InputStream in = cr.openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(outFile)) {
                if (in == null) {
                    //noinspection ResultOfMethodCallIgnored
                    outFile.delete();
                    return;
                }
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) != -1) {
                    if (headerLen < header.length) {
                        int take = Math.min(header.length - headerLen, n);
                        System.arraycopy(buf, 0, header, headerLen, take);
                        headerLen += take;
                    }
                    total += n;
                    if (total > MAX_COPY_BYTES) {
                        throw new IllegalStateException("Selected image exceeds 20 MB safety cap");
                    }
                    out.write(buf, 0, n);
                }
                if (total <= 0 || !isValidImageHeader(header, headerLen)) {
                    throw new IllegalStateException("Selected file failed image magic-byte validation");
                }
                out.flush();
            } catch (Throwable error) {
                //noinspection ResultOfMethodCallIgnored
                outFile.delete();
                ZaxorLog.w(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG, "Failed to copy picked photo", error);
                return;
            }

            final String localPath = outFile.getAbsolutePath();
            MAIN_HANDLER.post(() -> deliverMediaPathToCommentView(localPath));
        });
    }

    private static void deliverMediaPathToCommentView(String localPath) {
        Object qcv = activeCommentViewRef.get();
        if (qcv == null || localPath == null || localPath.isEmpty()) return;

        String presenterField = bakedPresenterFieldName();
        String methodName = bakedPresenterOnMediaMethodName();
        if (presenterField.isEmpty() || methodName.isEmpty()) {
            ZaxorLog.w(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG, "Missing baked presenter metadata");
            return;
        }
        try {
            Class<?> mediaItemClass = Class.forName(ZALO_MEDIA_ITEM_CLASS, true, qcv.getClass().getClassLoader());
            Constructor<?> ctor = mediaItemClass.getDeclaredConstructor(String.class);
            ctor.setAccessible(true);
            Object mediaItem = ctor.newInstance(localPath);

            ArrayList<Object> items = new ArrayList<>(1);
            items.add(mediaItem);

            Field pf = findDeclaredField(qcv.getClass(), presenterField);
            if (pf == null) return;
            pf.setAccessible(true);
            Object presenter = pf.get(qcv);
            if (presenter == null) return;

            Method cb = findMediaCallbackMethod(presenter.getClass(), methodName);
            if (cb == null) return;
            cb.setAccessible(true);
            cb.invoke(presenter, items);
        } catch (Throwable error) {
            ZaxorLog.w(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG, "Failed to deliver picked photo to comment", error);
        }
    }

    private static Field findDeclaredField(Class<?> cls, String name) {
        Class<?> cur = cls;
        while (cur != null && cur != Object.class) {
            try {
                return cur.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }

    static Method findMediaCallbackMethod(Class<?> cls, String name) {
        Class<?> cur = cls;
        while (cur != null && cur != Object.class) {
            for (Class<?> paramType : new Class<?>[] { ArrayList.class, List.class }) {
                try {
                    return cur.getDeclaredMethod(name, paramType);
                } catch (NoSuchMethodException ignored) { }
            }
            cur = cur.getSuperclass();
        }
        // Fallback to public/interface default methods
        for (Class<?> paramType : new Class<?>[] { ArrayList.class, List.class }) {
            try {
                return cls.getMethod(name, paramType);
            } catch (NoSuchMethodException ignored) { }
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    public static final class WallCommentPickerFragment extends Fragment {
        @Override
        public void onActivityResult(int requestCode, int resultCode, Intent data) {
            super.onActivityResult(requestCode, resultCode, data);
            Activity act = getActivity();
            try {
                if (requestCode == REQUEST_CODE_PICK_PHOTO && resultCode == Activity.RESULT_OK && act != null) {
                    Uri uri = extractSelectedUri(data);
                    if (uri != null) {
                        importSelectedUri(act.getApplicationContext(), uri);
                    }
                }
            } finally {
                try {
                    if (act != null && !act.isFinishing() && !act.isDestroyed()) {
                        act.getFragmentManager().beginTransaction().remove(this).commitAllowingStateLoss();
                    }
                } catch (Throwable ignored) { }
            }
        }
    }
}
