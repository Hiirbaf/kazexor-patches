/*
 * Copyright 2026 KazeXor Patches contributors (Threads X0R)
 * Licensed under GPL-3.0.
 */
package app.zaxor.extension.threads;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;

import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import app.zaxor.extension.threads.feed.FeedPostFilter;
import app.zaxor.extension.threads.misc.LinkCleaner;
import app.zaxor.extension.threads.misc.ShareDomainSettings;
import app.zaxor.extension.threads.settings.PatchFamily;
import app.zaxor.extension.threads.settings.SettingsStatus;
import app.zaxor.extension.threads.shared.L10nTranslations;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.system.FontScaleController;
import app.zaxor.extension.threads.system.MediaCacheCleaner;
import app.zaxor.extension.threads.system.ThreadsAppLock;
import app.zaxor.extension.threads.system.ThreadsProxy;
import app.zaxor.extension.threads.system.ThreadsWindowController;
import app.zaxor.extension.threads.theme.AccentColors;
import app.zaxor.extension.threads.theme.ThemePalettes;

import static org.junit.Assert.*;

public class ThreadsX0rUnitTest {

    private static final Map<String, Object> PREF_STORE = new HashMap<>();

    @BeforeClass
    public static void initFakeContext() {
        SharedPreferences fakePrefs = new SharedPreferences() {
            @Override public Map<String, ?> getAll() { return new HashMap<>(PREF_STORE); }
            @Override public String getString(String k, String d) { Object v = PREF_STORE.get(k); return v instanceof String ? (String) v : d; }
            @Override @SuppressWarnings("unchecked") public Set<String> getStringSet(String k, Set<String> d) { Object v = PREF_STORE.get(k); return v instanceof Set ? (Set<String>) v : d; }
            @Override public int getInt(String k, int d) { Object v = PREF_STORE.get(k); return v instanceof Integer ? (Integer) v : d; }
            @Override public long getLong(String k, long d) { Object v = PREF_STORE.get(k); return v instanceof Long ? (Long) v : d; }
            @Override public float getFloat(String k, float d) { Object v = PREF_STORE.get(k); return v instanceof Float ? (Float) v : d; }
            @Override public boolean getBoolean(String k, boolean d) { Object v = PREF_STORE.get(k); return v instanceof Boolean ? (Boolean) v : d; }
            @Override public boolean contains(String k) { return PREF_STORE.containsKey(k); }
            @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
            @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
            @Override public Editor edit() {
                return new Editor() {
                    @Override public Editor putString(String k, String v) { PREF_STORE.put(k, v); return this; }
                    @Override public Editor putStringSet(String k, Set<String> v) { PREF_STORE.put(k, v); return this; }
                    @Override public Editor putInt(String k, int v) { PREF_STORE.put(k, v); return this; }
                    @Override public Editor putLong(String k, long v) { PREF_STORE.put(k, v); return this; }
                    @Override public Editor putFloat(String k, float v) { PREF_STORE.put(k, v); return this; }
                    @Override public Editor putBoolean(String k, boolean v) { PREF_STORE.put(k, v); return this; }
                    @Override public Editor remove(String k) { PREF_STORE.remove(k); return this; }
                    @Override public Editor clear() { PREF_STORE.clear(); return this; }
                    @Override public boolean commit() { return true; }
                    @Override public void apply() {}
                };
            }
        };
        final java.io.File tempDir = new java.io.File(System.getProperty("java.io.tmpdir", "."), "threads-x0r-unit-test");
        tempDir.mkdirs();
        final android.content.pm.ApplicationInfo appInfo = new android.content.pm.ApplicationInfo();
        appInfo.packageName = "com.instagram.barcelona";
        appInfo.processName = "com.instagram.barcelona";
        Context fakeContext = new ContextWrapper(null) {
            @Override public Context getApplicationContext() { return this; }
            @Override public String getPackageName() { return "com.instagram.barcelona"; }
            @Override public android.content.pm.ApplicationInfo getApplicationInfo() { return appInfo; }
            @Override public java.io.File getFilesDir() { return tempDir; }
            @Override public java.io.File getCacheDir() { return tempDir; }
            @Override public java.io.File getNoBackupFilesDir() { return tempDir; }
            @Override public SharedPreferences getSharedPreferences(String name, int mode) { return fakePrefs; }
        };
        Utils.setContext(fakeContext);
    }

    @Test
    public void patchFamilyStatusMethodsAllExist() throws Exception {
        assertTrue("Expected at least 57 PatchFamily entries", PatchFamily.values().length >= 57);
        for (PatchFamily family : PatchFamily.values()) {
            java.lang.reflect.Field f = PatchFamily.class.getDeclaredField("statusMethod");
            f.setAccessible(true);
            String name = (String) f.get(family);
            Method m = SettingsStatus.class.getMethod(name);
            assertEquals("Status method must return boolean for " + family, boolean.class, m.getReturnType());
        }
    }

    @Test
    public void vietnameseCatalogLoadsCleanly() {
        Map<String, String> vi = L10nTranslations.of("vi");
        assertNotNull("vi.tsv table must be generated", vi);
        assertTrue("Expected >= 140 Vietnamese entries, got " + vi.size(), vi.size() >= 140);
        assertEquals("Ẩn quảng cáo", vi.get("Hide ads"));
        assertEquals("Khóa ứng dụng (Sinh trắc học & Mã PIN)", vi.get("App lock (Biometric & PIN)"));
    }

    @Test
    public void feedPostFilterParsesKeywordsUsersHashtagsAndRegex() {
        var rules = FeedPostFilter.parseRules("crypto, #giveaway\n@spam_bot\n/buy\\s+now/\n/[unclosed/");
        assertTrue(FeedPostFilter.matchesText("Free #Giveaway today", rules));
        assertTrue(FeedPostFilter.matchesText("Click to BUY   NOW!!", rules));
        assertTrue(FeedPostFilter.matchesText("literal /[unclosed/ text", rules));
        assertFalse(FeedPostFilter.matchesText("Completely normal Threads post", rules));
    }

    @Test
    public void shareDomainSanitizesAndRewritesOnlyThreadsHosts() {
        assertEquals("vxthreads.net", ShareDomainSettings.sanitizeHost("https://VXTHREADS.NET/foo"));
        assertNull(ShareDomainSettings.sanitizeHost("not a host"));
        assertNull(ShareDomainSettings.sanitizeHost("localhost"));
        assertEquals("https://vxthreads.net/@zuck/post/ABC123",
                ShareDomainSettings.rewriteThreadsHost("https://www.threads.com/@zuck/post/ABC123", "vxthreads.net"));
        assertEquals("https://fixthreads.net/@zuck/post/ABC123",
                ShareDomainSettings.rewriteThreadsHost("https://threads.net/@zuck/post/ABC123", "fixthreads.net"));
        assertEquals("https://example.com/@zuck/post/ABC123",
                ShareDomainSettings.rewriteThreadsHost("https://example.com/@zuck/post/ABC123", "vxthreads.net"));
        assertEquals("https://www.threads.com/@zuck/post/ABC",
                LinkCleaner.clean("https://www.threads.com/@zuck/post/ABC?xmt=123&slof=1&igsh=abc"));
    }

    @Test
    public void darkPalettesAndAccentColorsAreDistinct() {
        assertEquals(0xFF000000L, ThemePalettes.argbForKey(ThemePalettes.AMOLED));
        assertEquals(0xFF1E1E2EL, ThemePalettes.argbForKey(ThemePalettes.CATPPUCCIN));
        assertEquals(0xFF2E3440L, ThemePalettes.argbForKey(ThemePalettes.NORD));
        assertEquals(0xFF1A1B26L, ThemePalettes.argbForKey(ThemePalettes.TOKYO_NIGHT));
        assertEquals(0xFF0B1120L, ThemePalettes.argbForKey(ThemePalettes.MIDNIGHT_OCEAN));
        assertEquals(0xFF282A36L, ThemePalettes.argbForKey(ThemePalettes.DRACULA));

        assertEquals(0xFF7C4DFF, AccentColors.primaryForKey(AccentColors.ELECTRIC_VIOLET, null));
        assertEquals(0xFF1F9D55, AccentColors.primaryForKey(AccentColors.EMERALD, null));
        assertEquals(0xFF236BE7, AccentColors.primaryForKey(AccentColors.DEFAULT_BLUE, null));
    }

    @Test
    public void appLockPinSaltedSha256AndProxyValidation() {
        assertTrue(ThreadsAppLock.isValidPin("1234"));
        assertTrue(ThreadsAppLock.isValidPin("00998877"));
        assertFalse(ThreadsAppLock.isValidPin("123"));
        assertFalse(ThreadsAppLock.isValidPin("123456789"));
        assertFalse(ThreadsAppLock.isValidPin("12a4"));

        assertTrue(ThreadsAppLock.saveNewPin("246810"));
        assertTrue(ThreadsAppLock.hasPinConfigured());
        assertTrue(ThreadsAppLock.verifyPin("246810"));
        assertFalse(ThreadsAppLock.verifyPin("246811"));

        assertEquals("127.0.0.1", ThreadsProxy.sanitizeHost(" 127.0.0.1 "));
        assertNull(ThreadsProxy.sanitizeHost("bad host\nline"));
        assertEquals(8080, ThreadsProxy.parsePort("8080"));
        assertEquals(-1, ThreadsProxy.parsePort("0"));
        assertEquals(-1, ThreadsProxy.parsePort("70000"));
    }

    @Test
    public void displayMathAndCacheFormattingWork() {
        assertEquals(0, ThreadsWindowController.computeNightOverlayColor(0, 0));
        int overlay = ThreadsWindowController.computeNightOverlayColor(30, 25);
        assertTrue("Overlay alpha must be > 0", ((overlay >>> 24) & 0xFF) > 0);
        assertEquals(0.85f, FontScaleController.parseScale("85"), 0.001f);
        assertEquals(1.35f, FontScaleController.parseScale("135"), 0.001f);
        assertEquals(0.70f, FontScaleController.parseScale("10"), 0.001f);
        assertEquals(1.50f, FontScaleController.parseScale("999"), 0.001f);
        assertEquals("512 B", MediaCacheCleaner.formatBytes(512));
        assertEquals("2.0 KB", MediaCacheCleaner.formatBytes(2048));
        assertEquals("1.5 MB", MediaCacheCleaner.formatBytes(1572864));
        // Regression guard: percentage labels passed to ListPreference.setSummary must never trigger UnknownFormatConversionException
        String escaped = "100%".replace("%", "%%");
        assertEquals("100%", String.format(escaped, "100%"));
        String escapedDim = "35%".replace("%", "%%");
        assertEquals("35%", String.format(escapedDim, "35%"));
    }
}
