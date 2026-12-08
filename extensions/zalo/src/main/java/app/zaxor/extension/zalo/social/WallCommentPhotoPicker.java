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
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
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

    private static final ExecutorService COPY_EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private static volatile WeakReference<Object> activeCommentViewRef = new WeakReference<>(null);
    private static final int MAX_PENDING_DEPTH = 8;
    private static final ThreadLocal<Deque<PendingRoot>> PENDING_ROOTS = new ThreadLocal<>();

    private static final class PendingRoot {
        final WeakReference<Object> quickCommentViewRef;
        final WeakReference<LinearLayout> rootRef;

        PendingRoot(Object quickCommentView, LinearLayout root) {
            this.quickCommentViewRef = new WeakReference<>(quickCommentView);
            this.rootRef = new WeakReference<>(root);
        }
    }

    private WallCommentPhotoPicker() { }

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
     * Captures verified {@code (this, root)} parameters at index 0 of {@code QuickCommentView.R6(LinearLayout)}
     * before D8/R8 register reuse can overwrite {@code p0}/{@code p1} later in the method body.
     * Uses a bounded per-thread stack so nested/re-entrant invocations stay isolated.
     */
    public static void rememberCommentRoot(Object quickCommentView, LinearLayout root) {
        if (quickCommentView == null || root == null) return;
        Deque<PendingRoot> stack = PENDING_ROOTS.get();
        if (stack == null) {
            stack = new ArrayDeque<>(4);
            PENDING_ROOTS.set(stack);
        }
        while (stack.size() >= MAX_PENDING_DEPTH) {
            stack.removeFirst();
        }
        stack.addLast(new PendingRoot(quickCommentView, root));
    }

    /**
     * Zero-argument exit hook invoked at every {@code return-void} of {@code QuickCommentView.R6(LinearLayout)}.
     * Immune to ART {@link VerifyError} caused by D8 reusing {@code p0}/{@code p1} (Issue #22).
     */
    public static void attachPending() {
        Deque<PendingRoot> stack = PENDING_ROOTS.get();
        if (stack == null || stack.isEmpty()) {
            PENDING_ROOTS.remove();
            return;
        }
        PendingRoot pending = stack.removeLast();
        if (stack.isEmpty()) {
            PENDING_ROOTS.remove();
        }
        if (pending == null) return;
        Object qcv = pending.quickCommentViewRef.get();
        LinearLayout root = pending.rootRef.get();
        if (qcv != null && root != null) {
            attachToQuickCommentView(qcv, root);
        }
    }

    static int pendingDepthForTests() {
        Deque<PendingRoot> stack = PENDING_ROOTS.get();
        return stack == null ? 0 : stack.size();
    }

    static void clearPendingForTests() {
        PENDING_ROOTS.remove();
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

            Drawable icon = resolvePhotosIcon(ctx);
            if (icon != null) {
                photosBtn.setImageDrawable(icon);
            } else {
                photosBtn.setImageResource(android.R.drawable.ic_menu_gallery);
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
        try {
            FragmentManager fm = activity.getFragmentManager();
            Fragment existing = fm.findFragmentByTag(FRAGMENT_TAG);
            if (existing != null) {
                fm.beginTransaction().remove(existing).commitAllowingStateLoss();
            }
            WallCommentPickerFragment frag = new WallCommentPickerFragment();
            fm.beginTransaction().add(frag, FRAGMENT_TAG).commitAllowingStateLoss();
            fm.executePendingTransactions();
            Intent intent = buildPickerIntent(activity, Build.VERSION.SDK_INT);
            frag.startActivityForResult(intent, REQUEST_CODE_PICK_PHOTO);
        } catch (Throwable error) {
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
        return uri != null && "content".equalsIgnoreCase(uri.getScheme());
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
            if (f.isFile() && f.getName().startsWith(TEMP_PREFIX)
                    && (nowMs - f.lastModified()) > STALE_TEMP_AGE_MS) {
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            }
        }
    }

    private static void importSelectedUri(Context appContext, Uri uri) {
        if (appContext == null || !isAllowedContentUri(uri)) return;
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
            File outFile = new File(cacheDir, TEMP_PREFIX + System.currentTimeMillis() + resolveExtension(mime));

            long total = 0;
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
                    total += n;
                    if (total > MAX_COPY_BYTES) {
                        throw new IllegalStateException("Selected image exceeds 20 MB safety cap");
                    }
                    out.write(buf, 0, n);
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

            Field pf = qcv.getClass().getDeclaredField(presenterField);
            pf.setAccessible(true);
            Object presenter = pf.get(qcv);
            if (presenter == null) return;

            Method cb = presenter.getClass().getDeclaredMethod(methodName, ArrayList.class);
            cb.setAccessible(true);
            cb.invoke(presenter, items);
        } catch (Throwable error) {
            ZaxorLog.w(Patch.WALL_COMMENT_GOOGLE_PHOTOS_PICKER, TAG, "Failed to deliver picked photo to comment", error);
        }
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
