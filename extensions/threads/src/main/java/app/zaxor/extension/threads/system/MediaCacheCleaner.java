/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads.system;

import android.content.Context;

import java.io.File;
import java.util.Locale;

/**
 * Safely measures and cleans Threads' ephemeral cache directories ONLY
 * ({@code getCacheDir()} and {@code getExternalCacheDir()}).
 * Never touches {@code shared_prefs}, {@code databases}, or {@code filesDir}.
 */
public final class MediaCacheCleaner {
    private MediaCacheCleaner() {
    }

    public static long measureCacheBytes(Context context) {
        if (context == null) return 0L;
        long total = 0L;
        File internal = context.getCacheDir();
        if (internal != null) total += dirSize(internal);
        File external = context.getExternalCacheDir();
        if (external != null && !external.equals(internal)) total += dirSize(external);
        return total;
    }

    public static long clearCache(Context context) {
        if (context == null) return 0L;
        long before = measureCacheBytes(context);
        File internal = context.getCacheDir();
        if (internal != null) deleteChildren(internal);
        File external = context.getExternalCacheDir();
        if (external != null && !external.equals(internal)) deleteChildren(external);
        long after = measureCacheBytes(context);
        return Math.max(0L, before - after);
    }

    public static String formatBytes(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        if (bytes < 1024L * 1024L) return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        if (bytes < 1024L * 1024L * 1024L) return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private static long dirSize(File dir) {
        if (dir == null || !dir.exists()) return 0L;
        if (dir.isFile()) return dir.length();
        File[] children = dir.listFiles();
        if (children == null) return 0L;
        long sum = 0L;
        for (File child : children) {
            sum += child.isDirectory() ? dirSize(child) : child.length();
        }
        return sum;
    }

    private static void deleteChildren(File dir) {
        if (dir == null || !dir.isDirectory()) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File child : children) {
            deleteRecursively(child);
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null) return;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) deleteRecursively(child);
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
