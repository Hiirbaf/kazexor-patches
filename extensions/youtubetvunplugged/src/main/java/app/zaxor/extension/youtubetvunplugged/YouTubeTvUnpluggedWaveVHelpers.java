// extensions/youtubetvunplugged/src/main/java/app/zaxor/extension/youtubetvunplugged/YouTubeTvUnpluggedWaveVHelpers.java
// Java / Android API 26+ / 6 Wave V OLED Bug Dimmer, D-Pad Surf Debounce, Audio Leveler, EPG A11y, Sleep & Low-RAM Trim Engines

package app.zaxor.extension.youtubetvunplugged;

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
public final class YouTubeTvUnpluggedWaveVHelpers {

    private static final String PREFS_NAME = "zaxor_youtubetvunplugged_wavev";
    private static final String KEY_DEBOUNCE_MS = "ytvu_surf_debounce_ms";
    private static final String KEY_CACHE_CAP_MB = "ytvu_cache_cap_mb";

    private static final int DEFAULT_DEBOUNCE_MS = 280;
    private static final int DEFAULT_CACHE_CAP_MB = 36;
    private static final long SLEEP_FADEOUT_MS = 60_000L;

    private static volatile SharedPreferences prefs;
    private static volatile int lastChannelKey = 0;
    private static volatile long lastChannelKeyMs = 0L;
    private static volatile long sleepDeadlineMs = 0L;

    private YouTubeTvUnpluggedWaveVHelpers() {
    }

    public static void init(Context ctx) {
        if (ctx == null) return;
        Context app = ctx.getApplicationContext();
        Context target = app != null ? app : ctx;
        if (prefs == null) {
            synchronized (YouTubeTvUnpluggedWaveVHelpers.class) {
                if (prefs == null) prefs = target.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            }
        }
    }

    static void initForTests(SharedPreferences p) {
        prefs = p;
    }

    static void clearForTests() {
        prefs = null;
        lastChannelKey = 0;
        lastChannelKeyMs = 0L;
        sleepDeadlineMs = 0L;
    }

    public static void onApplicationCreate(Application app) {
        if (app == null) return;
        init(app);
        if (YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.LOW_RAM_ATV_CACHE_TRIM)) {
            try {
                File cache = app.getCacheDir();
                if (cache != null) {
                    enforceLowRamCacheCapBytes(cache, getCacheCapMb() * 1024L * 1024L);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static boolean hasActiveCobaltFeatures() {
        return YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.OLED_BURNIN_CHANNEL_BUG_DIM)
                || YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.NIGHT_MODE_VOLUME_LEVELER)
                || YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.HIGH_CONTRAST_EPG_TEXT);
    }

    // 1. OLED_BURNIN_CHANNEL_BUG_DIM
    public static float computeChannelBugDimOpacity() {
        if (!YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.OLED_BURNIN_CHANNEL_BUG_DIM)) {
            return 0.0f;
        }
        YouTubeTvUnpluggedCore.hit(YouTubeTvUnpluggedCore.Feature.OLED_BURNIN_CHANNEL_BUG_DIM.featureId);
        return 0.35f;
    }

    public static String getChannelBugDimCss() {
        if (!YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.OLED_BURNIN_CHANNEL_BUG_DIM)) {
            return "";
        }
        return "#zaxor-oled-bug-dim{position:fixed;right:0;bottom:0;width:16vw;height:14vh;pointer-events:none;background:radial-gradient(circle at 80% 80%,rgba(0,0,0,0.42),rgba(0,0,0,0));z-index:2147483640;}";
    }

    // 2. DPAD_CHANNEL_SURF_DEBOUNCE
    public static int getSurfDebounceMs() {
        SharedPreferences p = prefs;
        return p == null ? DEFAULT_DEBOUNCE_MS : Math.max(150, Math.min(600, p.getInt(KEY_DEBOUNCE_MS, DEFAULT_DEBOUNCE_MS)));
    }

    public static void setSurfDebounceMs(int ms) {
        SharedPreferences p = prefs;
        if (p != null) p.edit().putInt(KEY_DEBOUNCE_MS, Math.max(150, Math.min(600, ms))).commit();
    }

    public static boolean isChannelSurfKey(int keyCode) {
        return keyCode == KeyEvent.KEYCODE_CHANNEL_UP
                || keyCode == KeyEvent.KEYCODE_CHANNEL_DOWN
                || keyCode == KeyEvent.KEYCODE_DPAD_UP
                || keyCode == KeyEvent.KEYCODE_DPAD_DOWN;
    }

    public static boolean shouldDebounceChannelKey(int keyCode, long nowMs) {
        if (!YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.DPAD_CHANNEL_SURF_DEBOUNCE)) {
            return false;
        }
        if (!isChannelSurfKey(keyCode)) {
            return false;
        }
        int window = getSurfDebounceMs();
        if (keyCode == lastChannelKey && nowMs >= lastChannelKeyMs && (nowMs - lastChannelKeyMs) < window) {
            YouTubeTvUnpluggedCore.hit(YouTubeTvUnpluggedCore.Feature.DPAD_CHANNEL_SURF_DEBOUNCE.featureId);
            return true;
        }
        lastChannelKey = keyCode;
        lastChannelKeyMs = nowMs;
        return false;
    }

    public static boolean shouldDebounceChannelKeyNow(int keyCode) {
        return shouldDebounceChannelKey(keyCode, System.currentTimeMillis());
    }

    // 3. NIGHT_MODE_VOLUME_LEVELER
    public static float computeLeveledVolume(float rawLevel) {
        if (!YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.NIGHT_MODE_VOLUME_LEVELER)) {
            return rawLevel;
        }
        float clamped = Math.max(0.0f, Math.min(1.0f, rawLevel));
        float leveled = clamped <= 0.60f ? clamped : (0.60f + (clamped - 0.60f) * 0.30f);
        YouTubeTvUnpluggedCore.hit(YouTubeTvUnpluggedCore.Feature.NIGHT_MODE_VOLUME_LEVELER.featureId);
        return leveled;
    }

    // 4. HIGH_CONTRAST_EPG_TEXT
    public static String getHighContrastEpgCss() {
        if (!YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.HIGH_CONTRAST_EPG_TEXT)) {
            return "";
        }
        YouTubeTvUnpluggedCore.hit(YouTubeTvUnpluggedCore.Feature.HIGH_CONTRAST_EPG_TEXT.featureId);
        return "[role=\"grid\"] *,[class*=\"epg\"] *,[class*=\"guide\"] *{color:#FFFFFF!important;text-shadow:0 1px 2px #000!important;}[aria-selected=\"true\"],:focus{outline:3px solid #FFEA00!important;}";
    }

    // 5. SLEEP_TIMER_ATV_SHUTDOWN
    public static void armSleepTimerMinutes(int minutes, long nowMs) {
        if (minutes <= 0) {
            sleepDeadlineMs = 0L;
            return;
        }
        int clamped = Math.max(10, Math.min(240, minutes));
        sleepDeadlineMs = nowMs + clamped * 60_000L;
    }

    public static float computeSleepFadeFactor(long nowMs) {
        if (!YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.SLEEP_TIMER_ATV_SHUTDOWN) || sleepDeadlineMs <= 0L) {
            return 1.0f;
        }
        long rem = sleepDeadlineMs - nowMs;
        if (rem <= 0L) {
            YouTubeTvUnpluggedCore.hit(YouTubeTvUnpluggedCore.Feature.SLEEP_TIMER_ATV_SHUTDOWN.featureId);
            return 0.0f;
        }
        if (rem < SLEEP_FADEOUT_MS) {
            YouTubeTvUnpluggedCore.hit(YouTubeTvUnpluggedCore.Feature.SLEEP_TIMER_ATV_SHUTDOWN.featureId);
            return Math.max(0.0f, Math.min(1.0f, (float) rem / (float) SLEEP_FADEOUT_MS));
        }
        return 1.0f;
    }

    public static boolean isSleepTimerExpired(long nowMs) {
        if (!YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.SLEEP_TIMER_ATV_SHUTDOWN) || sleepDeadlineMs <= 0L) {
            return false;
        }
        boolean expired = nowMs >= sleepDeadlineMs;
        if (expired) YouTubeTvUnpluggedCore.hit(YouTubeTvUnpluggedCore.Feature.SLEEP_TIMER_ATV_SHUTDOWN.featureId);
        return expired;
    }

    // 6. LOW_RAM_ATV_CACHE_TRIM
    public static int getCacheCapMb() {
        SharedPreferences p = prefs;
        return p == null ? DEFAULT_CACHE_CAP_MB : Math.max(12, Math.min(192, p.getInt(KEY_CACHE_CAP_MB, DEFAULT_CACHE_CAP_MB)));
    }

    public static void setCacheCapMb(int mb) {
        SharedPreferences p = prefs;
        if (p != null) p.edit().putInt(KEY_CACHE_CAP_MB, Math.max(12, Math.min(192, mb))).commit();
    }

    private static final class Entry {
        final Path p;
        final long size;
        final long mtime;
        Entry(Path p, long size, long mtime) { this.p = p; this.size = size; this.mtime = mtime; }
    }

    public static long enforceLowRamCacheCapBytes(File cacheDir, long capBytes) {
        if (cacheDir == null || capBytes < 0L || !YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.LOW_RAM_ATV_CACHE_TRIM)) {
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
            if (freed > 0L) YouTubeTvUnpluggedCore.hit(YouTubeTvUnpluggedCore.Feature.LOW_RAM_ATV_CACHE_TRIM.featureId);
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
        boolean bugDim = YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.OLED_BURNIN_CHANNEL_BUG_DIM);
        boolean nightVol = YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.NIGHT_MODE_VOLUME_LEVELER);
        boolean hcEpg = YouTubeTvUnpluggedCore.isActive(YouTubeTvUnpluggedCore.Feature.HIGH_CONTRAST_EPG_TEXT);
        StringBuilder sb = new StringBuilder();
        sb.append("window.__zaxorTvuV={bugDim:").append(bugDim)
                .append(",nightVol:").append(nightVol)
                .append(",hcEpg:").append(hcEpg).append("};");
        if (bugDim) {
            sb.append("try{var bs=document.getElementById('zaxor-bug-css')||document.createElement('style');")
                    .append("bs.id='zaxor-bug-css';bs.textContent='").append(getChannelBugDimCss())
                    .append("';if(!bs.parentNode&&document.head)document.head.appendChild(bs);")
                    .append("if(!document.getElementById('zaxor-oled-bug-dim')&&document.body){var d=document.createElement('div');d.id='zaxor-oled-bug-dim';document.body.appendChild(d);}}catch(e){}");
        }
        if (hcEpg) {
            sb.append("try{var es=document.getElementById('zaxor-epg-css')||document.createElement('style');")
                    .append("es.id='zaxor-epg-css';es.textContent='").append(getHighContrastEpgCss())
                    .append("';if(!es.parentNode&&document.head)document.head.appendChild(es);}catch(e){}");
        }
        if (nightVol) {
            sb.append("if(!window.__zaxorTvuComp){window.__zaxorTvuComp=true;setInterval(function(){try{")
                    .append("var v=document.querySelector('video');if(v&&window.__zaxorTvuV.nightVol&&!v.__zxLv&&window.AudioContext){")
                    .append("var ac=new window.AudioContext();var src=ac.createMediaElementSource(v);var c=ac.createDynamicsCompressor();")
                    .append("c.threshold.value=-26;c.ratio.value=10;src.connect(c);c.connect(ac.destination);v.__zxLv=true;")
                    .append("}}catch(e){}},3000);}");
        }
        return sb.toString();
    }
}
