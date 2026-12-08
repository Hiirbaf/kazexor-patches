// extensions/capcut/src/main/java/app/zaxor/extension/capcut/CapCutDraftManager.java
// Java / Android API 26+ / Symlink-safe draft metadata inspector, cache cleaner (Projects/ protected), .nomedia, StatFs guard & ZIP backup

package app.zaxor.extension.capcut;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.os.SystemClock;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@SuppressWarnings("unused")
public final class CapCutDraftManager {
    private static final ExecutorService BG_TRIM_EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "CapCutAutoTrim");
        t.setDaemon(true);
        return t;
    });
    private static volatile long lastAutoTrimMs = 0L;

    private CapCutDraftManager() { }

    public static final class DraftSummary {
        public final String name;
        public final long sizeBytes;
        public final int fileCount;
        public final boolean hasDraftJson;

        public DraftSummary(String name, long sizeBytes, int fileCount, boolean hasDraftJson) {
            this.name = name;
            this.sizeBytes = sizeBytes;
            this.fileCount = fileCount;
            this.hasDraftJson = hasDraftJson;
        }
    }

    public static final class StorageReport {
        public final long freeBytes;
        public final long cacheBytes;
        public final long draftsBytes;
        public final int draftCount;

        public StorageReport(long freeBytes, long cacheBytes, long draftsBytes, int draftCount) {
            this.freeBytes = freeBytes;
            this.cacheBytes = cacheBytes;
            this.draftsBytes = draftsBytes;
            this.draftCount = draftCount;
        }
    }

    /** Returns true when a path is strictly protected user-project content and must NEVER be deleted by cache cleaning. */
    public static boolean isProtectedDraftPath(File f) {
        if (f == null) return true;
        String lower = f.getAbsolutePath().replace('\\', '/').toLowerCase(Locale.ROOT);
        return lower.contains("/projects/") || lower.endsWith("/projects")
                || lower.contains("/drafts/") || lower.endsWith("/drafts")
                || lower.contains("draft_content.json") || lower.contains("draft_meta_info.json");
    }

    /** Symlink-safe check (never follows symbolic links out of sandbox; API 24-25 safe fallback). */
    public static boolean isSymbolicLinkSafe(File f) {
        if (f == null) return false;
        try {
            if (Build.VERSION.SDK_INT >= 26 || Build.VERSION.SDK_INT == 0) {
                return Api26NioSymlink.isSymlinkOrMissing(f);
            }
            if (!f.exists()) return true;
            File parent = f.getParentFile();
            File canon = parent == null ? f : new File(parent.getCanonicalFile(), f.getName());
            return !canon.getCanonicalFile().equals(canon.getAbsoluteFile());
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static final class Api26NioSymlink {
        static boolean isSymlinkOrMissing(File f) {
            java.nio.file.Path p = f.toPath();
            return java.nio.file.Files.isSymbolicLink(p)
                    || !java.nio.file.Files.exists(p, java.nio.file.LinkOption.NOFOLLOW_LINKS);
        }
    }

    /** Scans local CapCut Projects directory safely (read-only, bounded depth). */
    public static List<DraftSummary> scanLocalDrafts(Context ctx) {
        List<DraftSummary> out = new ArrayList<>();
        if (ctx == null) return out;
        List<File> candidates = new ArrayList<>();
        try {
            File ext = ctx.getExternalFilesDir(null);
            if (ext != null) {
                candidates.add(new File(ext, "Projects"));
                candidates.add(new File(ext, "CapCut/Projects"));
            }
            File internal = ctx.getFilesDir();
            if (internal != null) {
                candidates.add(new File(internal, "Projects"));
            }
        } catch (Throwable ignored) { }

        for (File projectsDir : candidates) {
            if (!projectsDir.isDirectory() || isSymbolicLinkSafe(projectsDir)) continue;
            File[] children = projectsDir.listFiles();
            if (children == null) continue;
            for (File child : children) {
                if (out.size() >= 100) break;
                if (child == null || !child.isDirectory() || isSymbolicLinkSafe(child)) continue;
                long[] stats = measureDirSafe(child, 0);
                boolean hasJson = new File(child, "draft_meta_info.json").isFile()
                        || new File(child, "draft_content.json").isFile();
                out.add(new DraftSummary(child.getName(), stats[0], (int) stats[1], hasJson));
            }
        }
        return out;
    }

    public static StorageReport inspectStorage(Context ctx) {
        long free = queryFreeStorageBytes(ctx);
        long cache = 0L;
        if (ctx != null) {
            try {
                if (ctx.getCacheDir() != null) cache += measureDirSafe(ctx.getCacheDir(), 0)[0];
                File extCache = ctx.getExternalCacheDir();
                if (extCache != null) cache += measureDirSafe(extCache, 0)[0];
            } catch (Throwable ignored) { }
        }
        List<DraftSummary> drafts = scanLocalDrafts(ctx);
        long draftsBytes = 0L;
        for (DraftSummary d : drafts) draftsBytes += d.sizeBytes;
        return new StorageReport(free, cache, draftsBytes, drafts.size());
    }

    public static long queryFreeStorageBytes(Context ctx) {
        try {
            File dir = (ctx != null && ctx.getFilesDir() != null) ? ctx.getFilesDir() : Environment.getDataDirectory();
            StatFs sf = new StatFs(dir.getAbsolutePath());
            return sf.getAvailableBytes();
        } catch (Throwable ignored) {
            return -1L;
        }
    }

    public static boolean isLowStorageForExport(Context ctx) {
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PRE_EXPORT_STORAGE_GUARD)) return false;
        long free = queryFreeStorageBytes(ctx);
        if (free < 0L) return false;
        long minBytes = CapCutSettings.getStorageMinMb() * 1024L * 1024L;
        boolean low = free < minBytes;
        if (low) CapCutLogger.recordHit("pre_export_storage_guard");
        return low;
    }

    /** Clears temporary cache directories safely while strictly skipping symlinks and any protected Projects/ paths. */
    public static long clearSafeCaches(Context ctx) {
        if (ctx == null) return 0L;
        long freed = 0L;
        List<File> targets = new ArrayList<>();
        try {
            if (ctx.getCacheDir() != null) targets.add(ctx.getCacheDir());
            if (ctx.getExternalCacheDir() != null) targets.add(ctx.getExternalCacheDir());
        } catch (Throwable ignored) { }
        for (File dir : targets) {
            freed += deleteChildrenSafe(dir, 0);
        }
        CapCutLogger.recordHit("granular_storage_cleaner");
        return freed;
    }

    /** Automatically trims temp caches on background exit when exceeding threshold (strictly protecting Projects/). */
    public static void maybeAutoTrimCacheInBackground(Context ctx) {
        if (ctx == null || !CapCutSettings.isFeatureActive(CapCutPatchFeature.AUTO_TRIM_CACHE_ON_BG)) return;
        long now = SystemClock.elapsedRealtime();
        if (lastAutoTrimMs > 0L && now - lastAutoTrimMs < 300_000L) return; // at most once per 5 minutes
        lastAutoTrimMs = now;
        final Context appCtx = ctx.getApplicationContext() != null ? ctx.getApplicationContext() : ctx;
        BG_TRIM_EXEC.execute(() -> {
            try {
                long cacheBytes = 0L;
                if (appCtx.getCacheDir() != null) cacheBytes += measureDirSafe(appCtx.getCacheDir(), 0)[0];
                File extCache = appCtx.getExternalCacheDir();
                if (extCache != null) cacheBytes += measureDirSafe(extCache, 0)[0];
                long threshold = CapCutSettings.getAutoTrimThresholdMb() * 1024L * 1024L;
                if (cacheBytes >= threshold) {
                    clearSafeCaches(appCtx);
                    CapCutLogger.recordHit(CapCutPatchFeature.AUTO_TRIM_CACHE_ON_BG.id);
                }
            } catch (Throwable ignored) { }
        });
    }

    /** Returns drafts ordered with pinned projects first when PINNED_PROJECTS_LEDGER is active. */
    public static List<DraftSummary> sortDraftsPinnedFirst(List<DraftSummary> raw) {
        if (raw == null || raw.isEmpty()) return raw;
        if (!CapCutSettings.isFeatureActive(CapCutPatchFeature.PINNED_PROJECTS_LEDGER)) return raw;
        Set<String> pinned = CapCutSettings.getPinnedDrafts();
        if (pinned.isEmpty()) return raw;
        List<DraftSummary> out = new ArrayList<>(raw.size());
        for (DraftSummary d : raw) {
            if (pinned.contains(d.name)) out.add(d);
        }
        for (DraftSummary d : raw) {
            if (!pinned.contains(d.name)) out.add(d);
        }
        return out;
    }

    /** Ensures .nomedia markers exist inside external temp cache directories so Gallery stays clean. */
    public static void ensureNoMediaGuards(Context ctx) {
        if (ctx == null || !CapCutSettings.isFeatureActive(CapCutPatchFeature.NOMEDIA_CACHE_GUARD)) return;
        try {
            File extCache = ctx.getExternalCacheDir();
            if (extCache != null && extCache.isDirectory()) {
                File nm = new File(extCache, ".nomedia");
                if (!nm.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    nm.createNewFile();
                    CapCutLogger.recordHit("nomedia_cache_guard");
                }
            }
        } catch (Throwable ignored) { }
    }

    /** Exports local draft metadata JSON files + CapCut Notes Vault into a timestamped private ZIP backup. */
    public static File exportDraftMetadataBackupZip(Context ctx) {
        if (ctx == null) return null;
        try {
            File docs = ctx.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
            File outDir = docs != null ? new File(docs, "CapCutX0RBackups") : new File(ctx.getCacheDir(), "capcut_backups");
            if (!outDir.isDirectory() && !outDir.mkdirs()) return null;
            String ts = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            File zipFile = new File(outDir, "capcut_x0r_drafts_meta_" + ts + ".zip");
            try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFile))) {
                // Include Notes Vault JSON
                byte[] notesBytes = CapCutNotesVault.exportJson().getBytes(StandardCharsets.UTF_8);
                zos.putNextEntry(new ZipEntry("project_notes_vault.json"));
                zos.write(notesBytes);
                zos.closeEntry();

                // Include draft metadata summary + small metadata json files (< 2 MB each)
                StringBuilder index = new StringBuilder();
                List<DraftSummary> drafts = scanLocalDrafts(ctx);
                for (DraftSummary d : drafts) {
                    index.append(d.name).append(" | ")
                            .append(formatBytes(d.sizeBytes)).append(" | files=")
                            .append(d.fileCount).append('\n');
                }
                zos.putNextEntry(new ZipEntry("drafts_index.txt"));
                zos.write(index.toString().getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();

                File ext = ctx.getExternalFilesDir(null);
                File proj = ext != null ? new File(ext, "Projects") : null;
                if (proj != null && proj.isDirectory() && !isSymbolicLinkSafe(proj)) {
                    File[] dirs = proj.listFiles();
                    if (dirs != null) {
                        for (File d : dirs) {
                            if (d == null || !d.isDirectory() || isSymbolicLinkSafe(d)) continue;
                            for (String fn : new String[] { "draft_meta_info.json", "draft_content.json" }) {
                                File jf = new File(d, fn);
                                if (jf.isFile() && !isSymbolicLinkSafe(jf) && jf.length() <= 2_000_000L) {
                                    zos.putNextEntry(new ZipEntry("projects/" + d.getName() + "/" + fn));
                                    try (FileInputStream fis = new FileInputStream(jf)) {
                                        byte[] buf = new byte[8192];
                                        int n;
                                        while ((n = fis.read(buf)) > 0) zos.write(buf, 0, n);
                                    }
                                    zos.closeEntry();
                                }
                            }
                        }
                    }
                }
                zos.finish();
            }
            CapCutLogger.recordHit("safe_draft_backup_export");
            return zipFile;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static long[] measureDirSafe(File dir, int depth) {
        if (dir == null || depth > 5 || isSymbolicLinkSafe(dir)) return new long[] { 0L, 0L };
        long bytes = 0L;
        long count = 0L;
        File[] list = dir.listFiles();
        if (list == null) return new long[] { 0L, 0L };
        for (File f : list) {
            if (f == null || isSymbolicLinkSafe(f)) continue;
            if (f.isFile()) {
                bytes += f.length();
                count++;
            } else if (f.isDirectory()) {
                long[] sub = measureDirSafe(f, depth + 1);
                bytes += sub[0];
                count += sub[1];
            }
        }
        return new long[] { bytes, count };
    }

    private static long deleteChildrenSafe(File dir, int depth) {
        if (dir == null || depth > 5 || !dir.isDirectory() || isSymbolicLinkSafe(dir) || isProtectedDraftPath(dir)) {
            return 0L;
        }
        long freed = 0L;
        File[] list = dir.listFiles();
        if (list == null) return 0L;
        for (File f : list) {
            if (f == null || isSymbolicLinkSafe(f) || isProtectedDraftPath(f)) continue;
            if (".nomedia".equals(f.getName())) continue;
            if (f.isDirectory()) {
                freed += deleteChildrenSafe(f, depth + 1);
                //noinspection ResultOfMethodCallIgnored
                f.delete();
            } else if (f.isFile()) {
                long len = f.length();
                if (f.delete()) freed += len;
            }
        }
        return freed;
    }

    public static String formatBytes(long bytes) {
        if (bytes < 0L) return "N/A";
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }
}
