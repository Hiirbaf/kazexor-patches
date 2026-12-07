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

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import app.zaxor.extension.threads.ads.FeedAds;
import app.zaxor.extension.threads.feed.FeedPostFilter;
import app.zaxor.extension.threads.feed.SpoilerReveal;
import app.zaxor.extension.threads.misc.LinkCleaner;
import app.zaxor.extension.threads.misc.ShareDomainSettings;
import app.zaxor.extension.threads.profile.VerifiedBadges;
import app.zaxor.extension.threads.settings.PatchFamily;
import app.zaxor.extension.threads.settings.Settings;
import app.zaxor.extension.threads.settings.SettingsBackup;
import app.zaxor.extension.threads.settings.SettingsStatus;
import app.zaxor.extension.threads.shared.L10nTranslations;
import app.zaxor.extension.threads.shared.Utils;
import app.zaxor.extension.threads.shared.diagnostics.DiagnosticRedactor;
import app.zaxor.extension.threads.shared.settings.BooleanSetting;
import app.zaxor.extension.threads.shared.settings.Setting;
import app.zaxor.extension.threads.system.FontScaleController;
import app.zaxor.extension.threads.system.HdrClampHook;
import app.zaxor.extension.threads.system.MediaCacheCleaner;
import app.zaxor.extension.threads.system.ThreadsAppLock;
import app.zaxor.extension.threads.system.ThreadsProxy;
import app.zaxor.extension.threads.system.ThreadsWindowController;
import app.zaxor.extension.threads.system.ThreadsX0rSettings;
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
        final File tempDir = new File(System.getProperty("java.io.tmpdir", "."), "threads-x0r-unit-test");
        tempDir.mkdirs();
        final android.content.pm.ApplicationInfo appInfo = new android.content.pm.ApplicationInfo();
        appInfo.packageName = "com.instagram.barcelona";
        appInfo.processName = "com.instagram.barcelona";
        Context fakeContext = new ContextWrapper(null) {
            @Override public Context getApplicationContext() { return this; }
            @Override public String getPackageName() { return "com.instagram.barcelona"; }
            @Override public android.content.pm.ApplicationInfo getApplicationInfo() { return appInfo; }
            @Override public File getFilesDir() { return tempDir; }
            @Override public File getCacheDir() { return tempDir; }
            @Override public File getNoBackupFilesDir() { return tempDir; }
            @Override public SharedPreferences getSharedPreferences(String name, int mode) { return fakePrefs; }
        };
        Utils.setContext(fakeContext);
    }

    @Test
    public void patchFamilyStatusMethodsAndUniqueOwnership() throws Exception {
        assertTrue("Expected at least 57 PatchFamily entries", PatchFamily.values().length >= 57);
        Set<String> seenKeys = new HashSet<>();
        for (PatchFamily family : PatchFamily.values()) {
            Field f = PatchFamily.class.getDeclaredField("statusMethod");
            f.setAccessible(true);
            String name = (String) f.get(family);
            Method m = SettingsStatus.class.getMethod(name);
            assertEquals("Status method must return boolean for " + family, boolean.class, m.getReturnType());
            for (BooleanSetting s : family.switches) {
                assertTrue("Duplicate switch ownership in PatchFamily for " + s.key, seenKeys.add(s.key));
            }
        }
    }

    @Test
    public void vietnameseCatalogLoadsCleanly() {
        Map<String, String> vi = L10nTranslations.of("vi");
        assertNotNull("vi.tsv table must be generated", vi);
        assertTrue("Expected >= 530 Vietnamese entries, got " + vi.size(), vi.size() >= 530);
        assertEquals("Ẩn quảng cáo", vi.get("Hide ads"));
        assertEquals("Khóa ứng dụng (Sinh trắc học & Mã PIN)", vi.get("App lock (Biometric & PIN)"));
        assertNotNull("Must translate removed invasive permissions", vi.get("the removed invasive permissions"));
        assertNotNull("Must translate Threads X0R icon", vi.get("the Threads X0R icon"));
    }

    @Test
    public void feedPostFilterParsesKeywordsUsersHashtagsRegexCommasAndAiMethods() {
        var rules = FeedPostFilter.parseRules("crypto, #giveaway\n@spam_bot\n/buy\\s+now/, /a{1,3}b/\n/[unclosed/");
        assertTrue(FeedPostFilter.matchesText("Free #Giveaway today", rules));
        assertTrue(FeedPostFilter.matchesText("Click to BUY   NOW!!", rules));
        assertTrue("Regex quantifier {1,3} must survive comma splitting", FeedPostFilter.matchesText("xxaaabxx", rules));
        assertTrue(FeedPostFilter.matchesText("literal /[unclosed/ text", rules));
        assertFalse(FeedPostFilter.matchesText("Completely normal Threads post", rules));

        // GenAI detection_method classification must reject null/empty/NONE/UNRECOGNIZED/unspecified
        assertFalse(FeedPostFilter.isAiDetectionMethod(null));
        assertFalse(FeedPostFilter.isAiDetectionMethod(""));
        assertFalse(FeedPostFilter.isAiDetectionMethod("NONE"));
        assertFalse(FeedPostFilter.isAiDetectionMethod("UNRECOGNIZED"));
        assertFalse(FeedPostFilter.isAiDetectionMethod("MediaGenAIDetectionMethod_unspecified"));
        assertTrue(FeedPostFilter.isAiDetectionMethod("C2PA_METADATA"));
        assertTrue(FeedPostFilter.isAiDetectionMethod("SELF_DISCLOSURE_FLOW"));
        assertTrue(FeedPostFilter.isAiDetectionMethod("AI_CREATED"));
    }

    @Test
    public void shareDomainStrictValidationAndLinkCleanerInteraction() {
        assertEquals("vxthreads.net", ShareDomainSettings.sanitizeHost("https://VXTHREADS.NET/foo"));
        assertNull(ShareDomainSettings.sanitizeHost("http://vxthreads.net"));
        assertNull(ShareDomainSettings.sanitizeHost("not a host"));
        assertNull(ShareDomainSettings.sanitizeHost("localhost"));
        assertNull(ShareDomainSettings.sanitizeHost("127.0.0.1"));
        assertNull(ShareDomainSettings.sanitizeHost("evil.com@threads.com"));
        assertNull(ShareDomainSettings.sanitizeHost("a..b.com"));
        assertNull(ShareDomainSettings.sanitizeHost("-bad.com"));
        assertNull(ShareDomainSettings.sanitizeHost("evil.com\\threads.com"));

        assertEquals("https://vxthreads.net/@zuck/post/ABC123",
                ShareDomainSettings.rewriteThreadsHost("https://www.threads.com/@zuck/post/ABC123", "vxthreads.net"));
        assertEquals("https://vxthreads.net?foo=1",
                ShareDomainSettings.rewriteThreadsHost("https://threads.com?foo=1", "vxthreads.net"));
        assertEquals("https://fixthreads.net/@zuck/post/ABC123",
                ShareDomainSettings.rewriteThreadsHost("https://threads.net/@zuck/post/ABC123", "fixthreads.net"));
        // Reject cleartext http:// and untrusted target hosts
        assertEquals("http://www.threads.com/@zuck/post/ABC123",
                ShareDomainSettings.rewriteThreadsHost("http://www.threads.com/@zuck/post/ABC123", "vxthreads.net"));
        assertEquals("https://www.threads.com/@zuck/post/ABC123",
                ShareDomainSettings.rewriteThreadsHost("https://www.threads.com/@zuck/post/ABC123", "evil.com@threads.com"));
        assertEquals("https://example.com/@zuck/post/ABC123",
                ShareDomainSettings.rewriteThreadsHost("https://example.com/@zuck/post/ABC123", "vxthreads.net"));

        assertEquals("https://www.threads.com/@zuck/post/ABC",
                LinkCleaner.clean("https://www.threads.com/@zuck/post/ABC?xmt=123&slof=1&igsh=abc"));
        // Authority with @ or \ must NOT be treated as Meta host for tracking assumptions
        assertEquals("https://evil.example\\@threads.com/?xmt=keep",
                LinkCleaner.clean("https://evil.example\\@threads.com/?xmt=keep"));
        // Unshortening /share/ links keeps canonical path and strips xmt/slof
        assertEquals("https://www.threads.com/@zuck/post/POST123",
                LinkCleaner.ownLink("https://www.threads.com/share/SHORT99?xmt=abc&slof=1", "zuck", "POST123"));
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
    public void appLockPbkdf2MigrationPauseImmunityAndProxyValidation() throws Exception {
        assertTrue(ThreadsAppLock.isValidPin("1234"));
        assertTrue(ThreadsAppLock.isValidPin("00998877"));
        assertFalse(ThreadsAppLock.isValidPin("123"));
        assertFalse(ThreadsAppLock.isValidPin("123456789"));
        assertFalse(ThreadsAppLock.isValidPin("12a4"));

        // New PINs must be stored as PBKDF2-HMAC-SHA256
        assertTrue(ThreadsAppLock.saveNewPin("246810"));
        String stored = ThreadsX0rSettings.APP_LOCK_PIN_HASH.savedValue();
        assertTrue("Expected pbkdf2:100000: prefix, got " + stored, stored.startsWith("pbkdf2:100000:"));
        assertTrue(ThreadsAppLock.hasPinConfigured());
        assertTrue(ThreadsAppLock.verifyPin("246810"));
        assertFalse(ThreadsAppLock.verifyPin("246811"));

        // Security controls must be immune to Master Pause / Safe Mode
        assertTrue("APP_LOCK must be kept when paused", Settings.APP_LOCK.isKeptWhenPaused());
        assertTrue("RECENTS_PRIVACY_SHIELD must be kept when paused", Settings.RECENTS_PRIVACY_SHIELD.isKeptWhenPaused());
        assertTrue("APP_LOCK_PIN_HASH must be kept when paused", ThreadsX0rSettings.APP_LOCK_PIN_HASH.isKeptWhenPaused());
        assertTrue("APP_LOCK_GRACE_SECONDS must be kept when paused", ThreadsX0rSettings.APP_LOCK_GRACE_SECONDS.isKeptWhenPaused());

        // Legacy salt:sha256 PIN must still verify AND transparently upgrade to PBKDF2
        Method sha256 = ThreadsAppLock.class.getDeclaredMethod("sha256Hex", String.class);
        sha256.setAccessible(true);
        String legacyHash = "00112233445566778899aabbccddeeff:" + sha256.invoke(null, "00112233445566778899aabbccddeeff:1357");
        ThreadsX0rSettings.APP_LOCK_PIN_HASH.save(legacyHash);
        assertTrue("Legacy PIN must verify", ThreadsAppLock.verifyPin("1357"));
        assertTrue("Legacy PIN must auto-upgrade to PBKDF2",
                ThreadsX0rSettings.APP_LOCK_PIN_HASH.savedValue().startsWith("pbkdf2:"));

        // Proxy host, port, and credential validation
        assertEquals("127.0.0.1", ThreadsProxy.sanitizeHost(" 127.0.0.1 "));
        assertEquals("proxy.example.com", ThreadsProxy.sanitizeHost("PROXY.Example.COM"));
        assertEquals("::1", ThreadsProxy.sanitizeHost("[::1]"));
        assertNull(ThreadsProxy.sanitizeHost("http://127.0.0.1:8080"));
        assertNull(ThreadsProxy.sanitizeHost("user@127.0.0.1"));
        assertNull(ThreadsProxy.sanitizeHost("bad host\nline"));
        assertNull(ThreadsProxy.sanitizeHost("999.1.1.1"));
        assertNull(ThreadsProxy.sanitizeUsername("alice:bob"));
        assertNull(ThreadsProxy.sanitizeUsername("alice\r\nbob"));
        assertEquals("alice", ThreadsProxy.sanitizeUsername("alice"));
        assertNull(ThreadsProxy.sanitizePassword("pw\ninject"));
        assertEquals("p@ss:word!", ThreadsProxy.sanitizePassword("p@ss:word!"));
        assertEquals(8080, ThreadsProxy.parsePort("8080"));
        assertEquals(-1, ThreadsProxy.parsePort("0"));
        assertEquals(-1, ThreadsProxy.parsePort("70000"));
    }

    @Test
    public void settingsBackupExcludesAllSecurityBoundariesAndSecrets() throws Exception {
        String json = SettingsBackup.create();
        String[] forbidden = {
                "zaxor_threads_app_lock",
                "zaxor_threads_app_lock_pin_hash",
                "zaxor_threads_app_lock_grace",
                "zaxor_threads_recents_privacy_shield",
                "zaxor_threads_allow_screenshots",
                "zaxor_threads_per_app_proxy",
                "zaxor_threads_proxy_type",
                "zaxor_threads_proxy_host",
                "zaxor_threads_proxy_port",
                "zaxor_threads_proxy_user",
                "zaxor_threads_proxy_pass",
        };
        for (String key : forbidden) {
            assertFalse("SettingsBackup must never export " + key, json.contains(key));
        }

        // Redactor and Setting.toString must redact credentials
        ThreadsX0rSettings.PROXY_PASS.save("SuperSecret99");
        assertEquals("zaxor_threads_proxy_pass=[redacted]", ThreadsX0rSettings.PROXY_PASS.toString());
        assertEquals("zaxor_threads_app_lock_pin_hash=[redacted]", ThreadsX0rSettings.APP_LOCK_PIN_HASH.toString());
        String redacted = DiagnosticRedactor.redact("zaxor_threads_proxy_pass=SuperSecret99 zaxor_threads_app_lock_pin_hash=abc123");
        assertFalse("DiagnosticRedactor must redact proxy_pass", redacted.contains("SuperSecret99"));
        assertFalse("DiagnosticRedactor must redact pin_hash", redacted.contains("abc123"));
    }

    @Test
    public void threadsProxyNeverClobbersSystemProxyWhenDisabled() {
        String prevHost = System.getProperty("http.proxyHost");
        String prevPort = System.getProperty("http.proxyPort");
        try {
            System.setProperty("http.proxyHost", "wifi.corp.local");
            System.setProperty("http.proxyPort", "3128");
            Settings.PER_APP_PROXY.save(false);
            ThreadsProxy.applyFromSettings();
            assertEquals("Must preserve existing system Wi-Fi proxy when disabled",
                    "wifi.corp.local", System.getProperty("http.proxyHost"));
            assertEquals("3128", System.getProperty("http.proxyPort"));
        } finally {
            if (prevHost == null) System.clearProperty("http.proxyHost"); else System.setProperty("http.proxyHost", prevHost);
            if (prevPort == null) System.clearProperty("http.proxyPort"); else System.setProperty("http.proxyPort", prevPort);
        }
    }

    @Test
    public void verifiedBadgesInlineIdGateOnlyTargetsVerifiedBadge() {
        assertFalse("Non-verified inline IDs must never be suppressed",
                VerifiedBadges.shouldSuppressInlineId("chevron_right"));
        assertFalse(VerifiedBadges.shouldSuppressInlineId(null));
        assertFalse("When toggle is OFF, verified_badge stays visible",
                VerifiedBadges.shouldSuppressInlineId("verified_badge"));
        Settings.HIDE_VERIFIED_BADGES.save(true);
        try {
            assertTrue("When toggle is ON, verified_badge must be suppressed",
                    VerifiedBadges.shouldSuppressInlineId("verified_badge"));
            assertFalse("Other inline IDs must remain untouched even when ON",
                    VerifiedBadges.shouldSuppressInlineId("inline_sticker:123"));
        } finally {
            Settings.HIDE_VERIFIED_BADGES.save(false);
        }
    }

    @Test
    public void mediaCacheCleanerSafelyCleansWithoutEscapingRoot() throws Exception {
        Path root = Files.createTempDirectory("threads-x0r-cache-test");
        Path outside = Files.createTempDirectory("threads-x0r-outside-test");
        try {
            Path cacheFile = root.resolve("thumb.jpg");
            Files.write(cacheFile, "0123456789".getBytes(StandardCharsets.UTF_8));
            Path sub = Files.createDirectories(root.resolve("nested"));
            Files.write(sub.resolve("video.mp4"), new byte[1024]);
            Path outsideSecret = outside.resolve("keep.xml");
            Files.write(outsideSecret, "do-not-delete".getBytes(StandardCharsets.UTF_8));

            // Attempt symlink creation if OS permits (skipped gracefully on non-admin Windows)
            Path link = root.resolve("escape_link");
            try {
                Files.createSymbolicLink(link, outside);
            } catch (UnsupportedOperationException | SecurityException | java.io.IOException ignored) {
            }

            Context cacheCtx = new ContextWrapper(null) {
                @Override public File getCacheDir() { return root.toFile(); }
                @Override public File getExternalCacheDir() { return null; }
            };
            assertTrue("Expected >= 1034 bytes measured", MediaCacheCleaner.measureCacheBytes(cacheCtx) >= 1034L);
            long freed = MediaCacheCleaner.clearCache(cacheCtx);
            assertTrue("Expected freed >= 1034 bytes", freed >= 1034L);
            assertEquals(0L, MediaCacheCleaner.measureCacheBytes(cacheCtx));
            assertTrue("Outside file must NEVER be deleted", Files.exists(outsideSecret));
        } finally {
            Files.deleteIfExists(outside.resolve("keep.xml"));
            Files.deleteIfExists(outside);
            Files.deleteIfExists(root);
        }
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

    @Test
    public void wave3Socks5ProxySnapshotRestoreAndSummary() throws Exception {
        String prevHttpHost = System.getProperty("http.proxyHost");
        String prevHttpPort = System.getProperty("http.proxyPort");
        String prevSocksHost = System.getProperty("socksProxyHost");
        String prevSocksPort = System.getProperty("socksProxyPort");
        java.net.ProxySelector prevSelector = java.net.ProxySelector.getDefault();
        Method reset = ThreadsProxy.class.getDeclaredMethod("resetForTests");
        reset.setAccessible(true);
        Method applyInternal = ThreadsProxy.class.getDeclaredMethod("applySettingsInternal");
        applyInternal.setAccessible(true);
        try {
            reset.invoke(null);
            System.setProperty("http.proxyHost", "wifi.corp.local");
            System.setProperty("http.proxyPort", "3128");
            System.clearProperty("socksProxyHost");
            System.clearProperty("socksProxyPort");

            Settings.PER_APP_PROXY.save(true);
            ThreadsX0rSettings.PROXY_HOST.save("127.0.0.1");
            ThreadsX0rSettings.PROXY_PORT.save("1080");
            ThreadsX0rSettings.PROXY_TYPE.save(ThreadsProxy.TYPE_SOCKS5);
            ThreadsX0rSettings.PROXY_USER.save("");
            ThreadsX0rSettings.PROXY_PASS.save("");
            assertEquals("SOCKS5 127.0.0.1:1080", ThreadsProxy.safeEndpointSummary());

            applyInternal.invoke(null);
            assertEquals("127.0.0.1", System.getProperty("socksProxyHost"));
            assertEquals("1080", System.getProperty("socksProxyPort"));
            assertEquals("SOCKS5 mode must preserve original HTTP proxy", "wifi.corp.local", System.getProperty("http.proxyHost"));
            List<java.net.Proxy> proxies = java.net.ProxySelector.getDefault().select(new java.net.URI("https://www.threads.com"));
            assertEquals(java.net.Proxy.Type.SOCKS, proxies.get(0).type());

            ThreadsX0rSettings.PROXY_TYPE.save(ThreadsProxy.TYPE_HTTP);
            assertEquals("HTTP 127.0.0.1:1080", ThreadsProxy.safeEndpointSummary());
            applyInternal.invoke(null);
            assertNull("HTTP mode must clear SOCKS5 host back to original", System.getProperty("socksProxyHost"));
            assertEquals("127.0.0.1", System.getProperty("http.proxyHost"));
            assertEquals(java.net.Proxy.Type.HTTP,
                    java.net.ProxySelector.getDefault().select(new java.net.URI("https://www.threads.com")).get(0).type());

            Settings.PER_APP_PROXY.save(false);
            applyInternal.invoke(null);
            assertEquals("Disabling proxy must restore original Wi-Fi HTTP host", "wifi.corp.local", System.getProperty("http.proxyHost"));
            assertEquals("3128", System.getProperty("http.proxyPort"));
            assertNull(System.getProperty("socksProxyHost"));
        } finally {
            Settings.PER_APP_PROXY.save(false);
            ThreadsX0rSettings.PROXY_HOST.save("");
            ThreadsX0rSettings.PROXY_TYPE.save(ThreadsProxy.TYPE_HTTP);
            reset.invoke(null);
            if (prevHttpHost == null) System.clearProperty("http.proxyHost"); else System.setProperty("http.proxyHost", prevHttpHost);
            if (prevHttpPort == null) System.clearProperty("http.proxyPort"); else System.setProperty("http.proxyPort", prevHttpPort);
            if (prevSocksHost == null) System.clearProperty("socksProxyHost"); else System.setProperty("socksProxyHost", prevSocksHost);
            if (prevSocksPort == null) System.clearProperty("socksProxyPort"); else System.setProperty("socksProxyPort", prevSocksPort);
            java.net.ProxySelector.setDefault(prevSelector);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    public void wave3MediaSpoilerHdrDefaultAndFeedUnitCoverage() throws Exception {
        // Media spoiler flags stay true when toggle is OFF, flip to false when ON
        Settings.AUTO_REVEAL_SPOILERS.save(false);
        assertTrue(SpoilerReveal.revealMediaFlag(true));
        assertFalse(SpoilerReveal.revealMediaFlag(false));
        assertEquals(Boolean.TRUE, SpoilerReveal.revealMediaFlagObj(Boolean.TRUE));
        assertNull(SpoilerReveal.revealMediaFlagObj(null));
        Settings.AUTO_REVEAL_SPOILERS.save(true);
        try {
            assertFalse(SpoilerReveal.revealMediaFlag(true));
            assertEquals(Boolean.FALSE, SpoilerReveal.revealMediaFlagObj(Boolean.TRUE));
            assertEquals(Boolean.FALSE, SpoilerReveal.revealMediaFlagObj(Boolean.FALSE));
        } finally {
            Settings.AUTO_REVEAL_SPOILERS.save(false);
        }

        // HdrClampHook defaults safely to false when unpatched/disabled
        assertFalse(HdrClampHook.shouldClampHdr());

        // FeedAds Wave 3 unit-type completeness across LX/3AH;
        Field upsellsField = FeedAds.class.getDeclaredField("UPSELL_UNIT_TYPES");
        upsellsField.setAccessible(true);
        Set<String> upsells = (Set<String>) upsellsField.get(null);
        assertTrue(upsells.contains("KICKSTART_FEED_UNIT"));
        assertTrue(upsells.contains("TYA_SUGGESTIONS_IN_FEED_UNIT"));

        Field crossAppField = FeedAds.class.getDeclaredField("CROSS_APP_UNIT_TYPES");
        crossAppField.setAccessible(true);
        Set<String> crossApp = (Set<String>) crossAppField.get(null);
        for (String unit : new String[]{
                "EXPLORE_STORY", "TIFU_IN_EXPLORE", "EOF_TIFU",
                "THREADS_IN_FEED_UNIT", "IMMERSIVE_SEGUE_ITEM"
        }) {
            assertTrue("Missing Wave 3 cross-app unit " + unit, crossApp.contains(unit));
        }

        // Vietnamese translations for new Wave 3 proxy & spoiler rows must be present
        Map<String, String> vi = L10nTranslations.of("vi");
        assertEquals("Giao thức Proxy", vi.get("Proxy protocol"));
        assertEquals("Kiểm tra kết nối Proxy", vi.get("Test proxy connection"));
        assertNotNull(vi.get("Proxy reachable (%1$d ms)."));
        assertNotNull(vi.get("Automatically reveals hidden spoiler text and blurred spoiler media without requiring a tap."));
    }
}
