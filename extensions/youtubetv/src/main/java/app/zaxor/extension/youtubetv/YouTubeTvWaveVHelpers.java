// extensions/youtubetv/src/main/java/app/zaxor/extension/youtubetv/YouTubeTvWaveVHelpers.java
// Java / Android API 26+ / 6 Wave V OLED, Audio, D-Pad, Accessibility & Low-RAM Engines for YouTube for Android TV X0R

package app.zaxor.extension.youtubetv;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.KeyEvent;

import java.io.File;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@SuppressWarnings("unused")
public final class YouTubeTvWaveVHelpers {

    private static final String PREFS_NAME = "zaxor_youtubetv_wavev";
    private static final String KEY_CACHE_CAP_MB = "yttv_cache_cap_mb";
    private static final int DEFAULT_CACHE_CAP_MB = 48;
    private static final long FAST_SEEK_CHAIN_MS = 700L;
    private static final long SLEEP_FADEOUT_MS = 60_000L;

    private static volatile SharedPreferences prefs;
    private static volatile int lastSeekKey = 0;
    private static volatile long lastSeekTimeMs = 0L;
    private static volatile int seekStreak = 0;
    private static volatile long sleepDeadlineMs = 0L;

    private YouTubeTvWaveVHelpers() {
    }

    public static void init(Context ctx) {
        if (ctx == null) return;
        Context app = ctx.getApplicationContext();
        Context target = app != null ? app : ctx;
        if (prefs == null) {
            synchronized (YouTubeTvWaveVHelpers.class) {
                if (prefs == null) prefs = target.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            }
        }
    }

    static void initForTests(SharedPreferences p) {
        prefs = p;
    }

    static void clearForTests() {
        prefs = null;
        lastSeekKey = 0;
        lastSeekTimeMs = 0L;
        seekStreak = 0;
        sleepDeadlineMs = 0L;
    }

    public static void onApplicationCreate(Application app) {
        if (app == null) return;
        init(app);
        if (YouTubeTvCore.isActive(YouTubeTvCore.Feature.STARTUP_MEMORY_TRIM_GUARD)) {
            try {
                File cache = app.getCacheDir();
                if (cache != null) {
                    enforceStartupCacheCapBytes(cache, getCacheCapMb() * 1024L * 1024L);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static boolean hasActiveCobaltFeatures() {
        return YouTubeTvCore.isActive(YouTubeTvCore.Feature.OLED_BURNIN_PIXEL_SHIFT)
                || YouTubeTvCore.isActive(YouTubeTvCore.Feature.NIGHT_AUDIO_DYNAMIC_COMPRESS)
                || YouTubeTvCore.isActive(YouTubeTvCore.Feature.DPAD_FAST_SEEK_MULTIPLIER)
                || YouTubeTvCore.isActive(YouTubeTvCore.Feature.HIGH_CONTRAST_TV_CAPTIONS);
    }

    // 1. OLED_BURNIN_PIXEL_SHIFT
    public static int[] computePixelShiftPx(long epochMinutes) {
        if (!YouTubeTvCore.isActive(YouTubeTvCore.Feature.OLED_BURNIN_PIXEL_SHIFT)) {
            return new int[]{0, 0};
        }
        int step = (int) (Math.abs(epochMinutes) % 4L);
        YouTubeTvCore.hit(YouTubeTvCore.Feature.OLED_BURNIN_PIXEL_SHIFT.featureId);
        switch (step) {
            case 1: return new int[]{2, 0};
            case 2: return new int[]{2, 2};
            case 3: return new int[]{0, 2};
            default: return new int[]{0, 0};
        }
    }

    // 2. NIGHT_AUDIO_DYNAMIC_COMPRESS
    public static float computeNightAudioGain(float rawGain) {
        if (!YouTubeTvCore.isActive(YouTubeTvCore.Feature.NIGHT_AUDIO_DYNAMIC_COMPRESS)) {
            return rawGain;
        }
        float clamped = Math.max(0.0f, Math.min(1.0f, rawGain));
        // Soft-knee dynamic range compression keeping quiet speech clear while taming peaks above 0.65
        float out = clamped <= 0.65f ? clamped : (0.65f + (clamped - 0.65f) * 0.35f);
        YouTubeTvCore.hit(YouTubeTvCore.Feature.NIGHT_AUDIO_DYNAMIC_COMPRESS.featureId);
        return out;
    }

    // 3. DPAD_FAST_SEEK_MULTIPLIER
    public static void onRemoteKey(int keyCode) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            computeFastSeekSeconds(keyCode, System.currentTimeMillis());
        }
    }

    public static int computeFastSeekSeconds(int keyCode, long nowMs) {
        if (!YouTubeTvCore.isActive(YouTubeTvCore.Feature.DPAD_FAST_SEEK_MULTIPLIER)) {
            return 10;
        }
        if (keyCode != KeyEvent.KEYCODE_DPAD_LEFT && keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) {
            return 10;
        }
        if (keyCode == lastSeekKey && nowMs >= lastSeekTimeMs && (nowMs - lastSeekTimeMs) <= FAST_SEEK_CHAIN_MS) {
            seekStreak = Math.min(4, seekStreak + 1);
        } else {
            seekStreak = 1;
        }
        lastSeekKey = keyCode;
        lastSeekTimeMs = nowMs;
        YouTubeTvCore.hit(YouTubeTvCore.Feature.DPAD_FAST_SEEK_MULTIPLIER.featureId);
        switch (seekStreak) {
            case 1: return 10;
            case 2: return 20;
            case 3: return 30;
            default: return 60;
        }
    }

    // 4. HIGH_CONTRAST_TV_CAPTIONS
    public static String getHighContrastCaptionCss() {
        if (!YouTubeTvCore.isActive(YouTubeTvCore.Feature.HIGH_CONTRAST_TV_CAPTIONS)) {
            return "";
        }
        YouTubeTvCore.hit(YouTubeTvCore.Feature.HIGH_CONTRAST_TV_CAPTIONS.featureId);
        return ".ytp-caption-segment,.caption-window{color:#FFFFFF!important;background:rgba(0,0,0,0.88)!important;font-weight:700!important;text-shadow:0 2px 4px #000!important;}";
    }

    // 5. SLEEP_TIMER_TV_FADEOUT
    public static void armSleepTimerMinutes(int minutes, long nowMs) {
        if (minutes <= 0) {
            sleepDeadlineMs = 0L;
            return;
        }
        int clamped = Math.max(5, Math.min(240, minutes));
        sleepDeadlineMs = nowMs + clamped * 60_000L;
    }

    public static float computeSleepFadeMultiplier(long nowMs) {
        if (!YouTubeTvCore.isActive(YouTubeTvCore.Feature.SLEEP_TIMER_TV_FADEOUT) || sleepDeadlineMs <= 0L) {
            return 1.0f;
        }
        long remaining = sleepDeadlineMs - nowMs;
        if (remaining <= 0L) {
            YouTubeTvCore.hit(YouTubeTvCore.Feature.SLEEP_TIMER_TV_FADEOUT.featureId);
            return 0.0f;
        }
        if (remaining < SLEEP_FADEOUT_MS) {
            YouTubeTvCore.hit(YouTubeTvCore.Feature.SLEEP_TIMER_TV_FADEOUT.featureId);
            return Math.max(0.0f, Math.min(1.0f, (float) remaining / (float) SLEEP_FADEOUT_MS));
        }
        return 1.0f;
    }

    public static boolean isSleepTimerExpired(long nowMs) {
        if (!YouTubeTvCore.isActive(YouTubeTvCore.Feature.SLEEP_TIMER_TV_FADEOUT) || sleepDeadlineMs <= 0L) {
            return false;
        }
        boolean expired = nowMs >= sleepDeadlineMs;
        if (expired) YouTubeTvCore.hit(YouTubeTvCore.Feature.SLEEP_TIMER_TV_FADEOUT.featureId);
        return expired;
    }

    // 6. STARTUP_MEMORY_TRIM_GUARD
    public static int getCacheCapMb() {
        SharedPreferences p = prefs;
        return p == null ? DEFAULT_CACHE_CAP_MB : Math.max(16, Math.min(256, p.getInt(KEY_CACHE_CAP_MB, DEFAULT_CACHE_CAP_MB)));
    }

    public static void setCacheCapMb(int mb) {
        SharedPreferences p = prefs;
        if (p != null) p.edit().putInt(KEY_CACHE_CAP_MB, Math.max(16, Math.min(256, mb))).commit();
    }

    public static boolean shouldTrimOnStartup(long availMemBytes, long thresholdBytes) {
        if (!YouTubeTvCore.isActive(YouTubeTvCore.Feature.STARTUP_MEMORY_TRIM_GUARD)) {
            return false;
        }
        return availMemBytes > 0L && availMemBytes <= thresholdBytes;
    }

    private static final class Entry {
        final Path p;
        final long size;
        final long mtime;
        Entry(Path p, long size, long mtime) { this.p = p; this.size = size; this.mtime = mtime; }
    }

    public static long enforceStartupCacheCapBytes(File cacheDir, long capBytes) {
        if (cacheDir == null || capBytes < 0L || !YouTubeTvCore.isActive(YouTubeTvCore.Feature.STARTUP_MEMORY_TRIM_GUARD)) {
            return 0L;
        }
        try {
            Path root = cacheDir.toPath();
            if (!Files.exists(root, LinkOption.NOFOLLOW_LINKS) || Files.isSymbolicLink(root)) return 0L;
            Path canon = root.toRealPath();
            List<Entry> list = new ArrayList<>();
            long total = scanFiles(canon, canon, list, 0);
            if (total <= capBytes) return 0L;
            Collections.sort(list, new Comparator<Entry>() {
                @Override public int compare(Entry a, Entry b) { return Long.compare(a.mtime, b.mtime); }
            });
            long freed = 0L;
            long rem = total;
            for (Entry e : list) {
                if (rem <= capBytes) break;
                if (Files.deleteIfExists(e.p)) {
                    freed += e.size;
                    rem -= e.size;
                }
            }
            if (freed > 0L) YouTubeTvCore.hit(YouTubeTvCore.Feature.STARTUP_MEMORY_TRIM_GUARD.featureId);
            return freed;
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    private static long scanFiles(Path canon, Path dir, List<Entry> out, int depth) {
        if (dir == null || depth > 5) return 0L;
        long sum = 0L;
        try {
            if (Files.isSymbolicLink(dir) || !dir.toRealPath().startsWith(canon)) return 0L;
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir)) {
                for (Path child : ds) {
                    BasicFileAttributes a = Files.readAttributes(child, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
                    if (a.isSymbolicLink() || !child.toRealPath(LinkOption.NOFOLLOW_LINKS).startsWith(canon)) continue;
                    if (a.isDirectory()) sum += scanFiles(canon, child, out, depth + 1);
                    else if (a.isRegularFile()) {
                        out.add(new Entry(child, a.size(), a.lastModifiedTime().toMillis()));
                        sum += a.size();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return sum;
    }

    public static String buildWaveVJsSnippet() {
        boolean oledShift = YouTubeTvCore.isActive(YouTubeTvCore.Feature.OLED_BURNIN_PIXEL_SHIFT);
        boolean nightAudio = YouTubeTvCore.isActive(YouTubeTvCore.Feature.NIGHT_AUDIO_DYNAMIC_COMPRESS);
        boolean fastSeek = YouTubeTvCore.isActive(YouTubeTvCore.Feature.DPAD_FAST_SEEK_MULTIPLIER);
        boolean hcCaptions = YouTubeTvCore.isActive(YouTubeTvCore.Feature.HIGH_CONTRAST_TV_CAPTIONS);
        StringBuilder sb = new StringBuilder();
        sb.append("window.__zaxorTvV={oled:").append(oledShift)
                .append(",nightAudio:").append(nightAudio)
                .append(",fastSeek:").append(fastSeek)
                .append(",hcCaptions:").append(hcCaptions).append("};");
        if (hcCaptions) {
            sb.append("try{var st=document.getElementById('zaxor-hc-cap')||document.createElement('style');")
                    .append("st.id='zaxor-hc-cap';st.textContent='")
                    .append(getHighContrastCaptionCss())
                    .append("';if(!st.parentNode&&document.head)document.head.appendChild(st);}catch(e){}");
        }
        if (oledShift) {
            sb.append("if(!window.__zaxorOledTimer){var s=0;window.__zaxorOledTimer=setInterval(function(){")
                    .append("try{if(!window.__zaxorTvV.oled)return;s=(s+1)%4;var x=(s===1||s===2)?2:0;var y=(s===2||s===3)?2:0;")
                    .append("if(document.body)document.body.style.transform='translate('+x+'px,'+y+'px)';}catch(e){}},60000);}");
        }
        if (nightAudio) {
            sb.append("if(!window.__zaxorNightAudio){window.__zaxorNightAudio=true;setInterval(function(){try{")
                    .append("var v=document.querySelector('video');if(v&&window.__zaxorTvV.nightAudio&&!v.__zxComp&&window.AudioContext){")
                    .append("var ac=new window.AudioContext();var src=ac.createMediaElementSource(v);var c=ac.createDynamicsCompressor();")
                    .append("c.threshold.value=-24;c.ratio.value=8;src.connect(c);c.connect(ac.destination);v.__zxComp=true;")
                    .append("}}catch(e){}},3000);}");
        }
        return sb.toString();
    }
}
