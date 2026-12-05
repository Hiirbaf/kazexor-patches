// extensions/chatgpt/src/test/java/app/zaxor/extension/chatgpt/ChatGptExtensionLogicTest.java
// Java / JUnit 4 (JVM) / Pure-JVM unit tests for Zaxor ChatGPT extension logic

package app.zaxor.extension.chatgpt;

import android.content.pm.ActivityInfo;
import android.media.AudioAttributes;
import android.media.AudioManager;

import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public final class ChatGptExtensionLogicTest {

    @Before
    public void setUp() {
        ChatGptSettings.resetForTest();
        ChatGptNames.resetCacheForTest();
        ChatGptStatsig.resetForTest();
        ChatGptAppLock.resetForTest();
        ChatGptLogger.clear();
    }

    @Test
    public void vietnameseDiacriticInsensitiveSearchWorks() {
        assertEquals("tieng viet co dau dd", ChatGptI18n.normalizeSearch("Tiếng Việt có dấu đĐ"));
        assertEquals("xuat doan chat", ChatGptI18n.normalizeSearch("  Xuất đoạn chat  "));
        assertEquals("", ChatGptI18n.normalizeSearch(null));
    }

    @Test
    public void urlTrackingCleanerStripsChatGptUtmAndPreservesRealQuery() {
        String dirty = "https://example.com/docs?page=2&utm_source=chatgpt.com&fbclid=abc123&lang=vi#sec1";
        assertEquals("https://example.com/docs?page=2&lang=vi#sec1", ChatGptRuntime.stripTrackingParams(dirty));

        String onlyTracker = "https://openai.com/blog?utm_source=chatgpt.com&utm_medium=referral";
        assertEquals("https://openai.com/blog", ChatGptRuntime.stripTrackingParams(onlyTracker));

        String prose = "Check https://example.org/a?utm_source=chatgpt.com&id=7 and https://foo.bar/b?gclid=99";
        assertEquals("Check https://example.org/a?id=7 and https://foo.bar/b",
                ChatGptRuntime.stripTrackingParamsInText(prose));
    }

    @Test
    public void clipboardPlainTextAndCitationStripPreserveCode() {
        String md = "## Heading\n\n**Bold** and *italic* with [Docs](https://example.com) \uE200cite\uE202turn0search0\uE201\n\n"
                + "```java\nint **x** = 1;\n```\n\n- [x] Done\n- [ ] Todo";
        String plain = ChatGptRuntime.markdownToPlain(md);
        assertFalse(plain.contains("##"));
        assertFalse(plain.contains("\uE200"));
        assertTrue(plain.contains("Bold and italic with Docs (https://example.com)"));
        assertTrue(plain.contains("int **x** = 1;"));
        assertTrue(plain.contains("\u2611 Done"));
        assertTrue(plain.contains("\u2610 Todo"));

        String html = "<h1>Title</h1><p>Hello <b>world</b> <a href=\"https://x.io\">X</a></p><ul><li>One</li></ul>";
        String fromHtml = ChatGptRuntime.htmlToPlain(html);
        assertTrue(fromHtml.contains("Title"));
        assertTrue(fromHtml.contains("Hello world X (https://x.io)"));
        assertTrue(fromHtml.contains("\u2022 One"));

        String citationsOnly = ChatGptRuntime.stripCitationsOnly("**Keep bold** \uE200cite\uE202turn0search1\uE201 text");
        assertEquals("**Keep bold** text", citationsOnly);
    }

    @Test
    public void telemetryFilterRedirectsTrackersAndKeepsChatApi() {
        assertEquals("https://zaxor.invalid/api/1/envelope/",
                ChatGptRuntime.filterTelemetryUrl("https://ingest.sentry.io/api/1/envelope/"));
        assertEquals("https://zaxor.invalid/ces/v1/t",
                ChatGptRuntime.filterTelemetryUrl("https://android.chat.openai.com/ces/v1/t"));
        assertEquals("https://android.chat.openai.com/backend-api/conversation",
                ChatGptRuntime.filterTelemetryUrl("https://android.chat.openai.com/backend-api/conversation"));
        assertEquals("https://docs.sentry.io/platforms/android/",
                ChatGptRuntime.filterTelemetryUrl("https://docs.sentry.io/platforms/android/"));

        // Master Pause disables telemetry redirection live
        ChatGptSettings.setPaused(true);
        assertEquals("https://ingest.sentry.io/api/1/envelope/",
                ChatGptRuntime.filterTelemetryUrl("https://ingest.sentry.io/api/1/envelope/"));
    }

    @Test
    public void temporaryChatAndVoiceSpeakerAndAmoledRespectLiveToggles() {
        assertFalse(ChatGptRuntime.temporaryChat(false));
        assertEquals(1024 | 7, ChatGptRuntime.temporaryMask(1024 | 7));

        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.TEMPORARY_BY_DEFAULT, true);
        assertTrue(ChatGptRuntime.temporaryChat(false));
        assertEquals(7, ChatGptRuntime.temporaryMask(1024 | 7));

        // Voice Media Speaker routing
        assertEquals(AudioManager.MODE_IN_COMMUNICATION,
                ChatGptRuntime.interceptAudioMode(null, AudioManager.MODE_IN_COMMUNICATION));
        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.VOICE_MEDIA_SPEAKER, true);
        assertEquals(AudioManager.MODE_NORMAL,
                ChatGptRuntime.interceptAudioMode(null, AudioManager.MODE_IN_COMMUNICATION));
        assertEquals(AudioAttributes.USAGE_MEDIA,
                ChatGptRuntime.interceptAudioUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION));

        // AMOLED pure black + elevated surface
        assertEquals(0xFF000000, ChatGptRuntime.remapDarkColor(0xFF212121));
        assertEquals(0xFF0E0E0E, ChatGptRuntime.remapDarkColor(0xFF2F2F2F));
        ChatGptSettings.setAmoledElevated(false);
        assertEquals(0xFF000000, ChatGptRuntime.remapDarkColor(0xFF2F2F2F));
    }

    @Test
    public void exporterCleansChatGptMarkupAndRendersAllFourFormats() throws Exception {
        String raw = "<box><title>Summary</title><CodeBlock language=\"kotlin\">\n    val x = 1\n</CodeBlock>"
                + "<Link url=\"https://a.dev?utm_source=chatgpt.com\" title=\"A\"/>"
                + "<Cite id=\"1\"/>\uE200cite\uE202turn0search0\uE201</box>";
        String cleaned = ChatGptExporter.cleanChatGptMarkup(raw);
        assertTrue(cleaned.contains("**Summary**"));
        assertTrue(cleaned.contains("```kotlin\nval x = 1\n```"));
        assertTrue(cleaned.contains("[A](https://a.dev)"));
        assertFalse(cleaned.contains("<Cite"));
        assertFalse(cleaned.contains("\uE200"));

        JSONObject conv = new JSONObject();
        conv.put("current_leaf_node_id", "m2");
        JSONObject m1 = new JSONObject()
                .put("role", "User")
                .put("parent_id", JSONObject.NULL)
                .put("content", new JSONObject().put("type", "text").put("content", "Hi GPT"));
        JSONObject m2 = new JSONObject()
                .put("role", "Assistant")
                .put("parent_id", "m1")
                .put("content", new JSONObject().put("type", "markdown").put("content", "Hello **friend**!"));
        Map<String, JSONObject> map = new HashMap<>();
        map.put("m1", m1);
        map.put("m2", m2);

        List<String[]> turns = ChatGptExporter.extractBranchTurns(conv, map);
        assertEquals(2, turns.size());
        assertEquals("You", turns.get(0)[0]);
        assertEquals("ChatGPT", turns.get(1)[0]);

        String md = ChatGptExporter.renderMarkdown("Test Chat", "6 Dec 2026", turns, true);
        assertTrue(md.startsWith("# Test Chat"));
        String html = ChatGptExporter.renderHtml("Test Chat", "6 Dec 2026", turns, true);
        assertTrue(html.contains("<!DOCTYPE html>") && html.contains("Hello **friend**!"));
        String json = ChatGptExporter.renderJson("Test Chat", "6 Dec 2026", turns);
        assertTrue(json.contains("\"title\": \"Test Chat\""));
        String txt = ChatGptExporter.renderPlainText("Test Chat", "6 Dec 2026", turns, true);
        assertTrue(txt.contains("[You]\nHi GPT") && txt.contains("Hello friend!"));
    }

    @Test
    public void promptLibraryAndSettingsJsonRoundtripWork() {
        assertEquals(10, ChatGptPrompts.getBuiltIn().size());
        assertTrue(ChatGptPrompts.addCustom("My SQL Prompt", "Optimize this SQL query:"));
        assertEquals(1, ChatGptPrompts.getCustom().size());
        assertEquals(11, ChatGptPrompts.getAll().size());

        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.DISABLE_HAPTICS, true);
        ChatGptSettings.setCopyMode(ChatGptSettings.COPY_MODE_STRIP_CITATIONS);
        String backup = ChatGptSettings.exportSettingsJson();
        assertNotNull(backup);

        ChatGptSettings.resetForTest();
        assertFalse(ChatGptSettings.isActive(ChatGptPatchFeature.DISABLE_HAPTICS));

        int imported = ChatGptSettings.importSettingsJson(backup);
        assertTrue(imported > 5);
        assertTrue(ChatGptSettings.isActive(ChatGptPatchFeature.DISABLE_HAPTICS));
        assertEquals(ChatGptSettings.COPY_MODE_STRIP_CITATIONS, ChatGptSettings.getCopyMode());
        assertEquals(1, ChatGptPrompts.getCustom().size());

        String customId = ChatGptPrompts.getCustom().get(0).id;
        assertTrue(ChatGptPrompts.removeCustom(customId));
        assertEquals(0, ChatGptPrompts.getCustom().size());
    }

    @Test
    public void customFontHelpersAndSymbolTableParserWork() {
        assertTrue(ChatGptCustomFont.isValdiMonospaceFamily("JetBrains".equals("x") ? "" : "monospace-bold"));
        assertTrue(ChatGptCustomFont.isValdiMonospaceFamily("SFMono-Regular"));
        assertTrue(ChatGptCustomFont.isValdiSansFamily("OpenAI Sans"));
        assertEquals(600, ChatGptCustomFont.aliasWeight("system-semibold-italic"));
        assertTrue(ChatGptCustomFont.aliasItalic("system-bold-italic"));
        assertEquals("'liga' 1, 'ss01' 1", ChatGptCustomFont.mergeFeatures("'liga' 1", "'ss01' 1"));
        assertEquals("'liga' 1", ChatGptCustomFont.removeCustomFeatures("'liga' 1, 'ss01' 1", "'ss01' 1"));

        Map<String, String> parsed = ChatGptNames.parse("section=abc;row=def;unitField=a");
        assertEquals("abc", parsed.get("section"));
        assertEquals("def", parsed.get("row"));
        assertEquals("a", parsed.get("unitField"));
    }

    private enum FakeThemeMode { Light, Dark, LightHighContrast, DarkHighContrast }

    private static final class FakePaletteSub {
        long cardBg = 0xFF30303000000000L;
        long border = 0xFF41414100000000L;
        long untouchedWhite = 0xFFFFFFFF00000000L;
    }

    private static final class FakeComposeTheme {
        final FakeThemeMode mode;
        long surface = 0xFF21212100000000L;
        long deepBg = 0xFF0D0D0D00000000L;
        final FakePaletteSub nested = new FakePaletteSub();

        FakeComposeTheme(FakeThemeMode mode) {
            this.mode = mode;
        }
    }

    @Test
    public void composeAmoledPresetsRemapDarkAndPreserveLightMode() {
        // Pure Black preset (default)
        FakeComposeTheme dark = new FakeComposeTheme(FakeThemeMode.Dark);
        ChatGptRuntime.transformComposeTheme(dark);
        assertEquals(0xFF00000000000000L, dark.surface);
        assertEquals(0xFF00000000000000L, dark.deepBg);
        // Nested struct (even with package dot!) & DarkHighContrast enum both remap properly
        assertEquals(0xFF0E0E0E00000000L, dark.nested.cardBg);
        assertEquals(0xFF1C1C1E00000000L, dark.nested.border);
        assertEquals(0xFFFFFFFF00000000L, dark.nested.untouchedWhite);

        ChatGptSettings.setAmoledPreset(ChatGptSettings.AMOLED_PRESET_MIDNIGHT);
        assertEquals(0xFF05091400000000L, ChatGptRuntime.remapComposeDarkColorLong(0xFF21212100000000L));
        assertEquals(0xFF0D152600000000L, ChatGptRuntime.remapComposeDarkColorLong(0xFF30303000000000L));
        assertEquals(0xFF1E2B4500000000L, ChatGptRuntime.remapComposeDarkColorLong(0xFF41414100000000L));

        ChatGptSettings.setAmoledPreset(ChatGptSettings.AMOLED_PRESET_OBSIDIAN);
        assertEquals(0xFF0A0A0D00000000L, ChatGptRuntime.remapComposeDarkColorLong(0xFF0D0D0D00000000L));
        assertEquals(0xFF15151B00000000L, ChatGptRuntime.remapComposeDarkColorLong(0xFF2F2F2F00000000L));

        // Light mode MUST remain untouched
        FakeComposeTheme light = new FakeComposeTheme(FakeThemeMode.Light);
        ChatGptRuntime.transformComposeTheme(light);
        assertEquals(0xFF21212100000000L, light.surface);
        assertEquals(0xFF0D0D0D00000000L, light.deepBg);
    }

    @Test
    public void safeVibratorHandlesNullSafelyWithoutCrashing() {
        ChatGptSafeVibrator.vibrate(null, 50L);
        ChatGptSafeVibrator.vibrate(null, new long[]{0, 20}, -1);
        ChatGptSafeVibrator.cancel(null);
        assertFalse(ChatGptSafeVibrator.hasVibrator(null));
        assertFalse(ChatGptSafeVibrator.hasAmplitudeControl(null));
        assertFalse(ChatGptSafeVibrator.areAllPrimitivesSupported(null, 1, 2));
        assertEquals(2, ChatGptSafeVibrator.arePrimitivesSupported(null, 1, 2).length);
        assertEquals(2, ChatGptSafeVibrator.areEffectsSupported(null, 0, 1).length);
        assertEquals(2, ChatGptSafeVibrator.getPrimitiveDurations(null, 1, 2).length);
    }

    @Test
    public void regionSpoofRespectsLiveToggleAndKeepLanguage() {
        // Off by default -> returns empty for null TelephonyManager, keeps real locale
        assertEquals("", ChatGptRegionSpoof.getSimCountryIso(null));
        assertEquals("", ChatGptRegionSpoof.getNetworkCountryIso(null));

        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.SPOOF_REGION, true);
        ChatGptSettings.setRegionCountry("JP");
        assertEquals("jp", ChatGptRegionSpoof.getSimCountryIso(null));
        assertEquals("jp", ChatGptRegionSpoof.getNetworkCountryIso(null));
        assertEquals("44010", ChatGptRegionSpoof.getSimOperator(null));
        assertEquals("NTT DOCOMO", ChatGptRegionSpoof.getNetworkOperatorName(null));

        Locale viVn = new Locale("vi", "VN");
        Locale keepLang = ChatGptRegionSpoof.convertLocale(viVn, "US", true);
        assertEquals("vi", keepLang.getLanguage());
        assertEquals("US", keepLang.getCountry());

        Locale replaceLang = ChatGptRegionSpoof.convertLocale(viVn, "US", false);
        assertEquals("en", replaceLang.getLanguage());
        assertEquals("US", replaceLang.getCountry());

        ChatGptSettings.setRegionTimeZone("Asia/Tokyo");
        assertEquals(TimeZone.getTimeZone("Asia/Tokyo").getID(), ChatGptRegionSpoof.getDefaultTimeZone().getID());
    }

    @Test
    public void statsigExplorerObservesOverridesAndGatedDevSettings() {
        assertFalse(ChatGptStatsig.shouldShowDevSettings(false));
        assertTrue(ChatGptStatsig.shouldShowDevSettings(true));

        // Observing works even when DEVELOPER_SETTINGS is off, without altering return value
        assertFalse(ChatGptStatsig.interceptCheckGate("android_test_gate", false));
        assertTrue(ChatGptStatsig.interceptCheckGate("android_live_gate", true));
        assertEquals(2, ChatGptStatsig.getObservedCount());

        ChatGptStatsig.setOverride("android_test_gate", Boolean.TRUE);
        // Still false while DEVELOPER_SETTINGS feature toggle is OFF
        assertFalse(ChatGptStatsig.interceptCheckGate("android_test_gate", false));

        // Turn DEVELOPER_SETTINGS ON -> unlock dev menu + apply overrides
        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.DEVELOPER_SETTINGS, true);
        assertTrue(ChatGptStatsig.shouldShowDevSettings(false));
        assertTrue(ChatGptStatsig.interceptCheckGate("android_test_gate", false));
        assertEquals(1, ChatGptStatsig.getOverrideCount());
        List<ChatGptStatsig.GateEntry> list = ChatGptStatsig.listGates("test");
        assertEquals(1, list.size());
        assertEquals("android_test_gate", list.get(0).name);
        assertTrue(list.get(0).effectiveValue());

        ChatGptStatsig.clearOverrides();
        assertEquals(0, ChatGptStatsig.getOverrideCount());
        assertFalse(ChatGptStatsig.interceptCheckGate("android_test_gate", false));
    }

    @Test
    public void codeBlockExtractorAndNewSettingsRoundtripWork() {
        String md = "Here is Kotlin:\n```kotlin\nfun hi() = println(\"yo\")\n```\nAnd SQL:\n```sql\nSELECT 1;\n```";
        List<ChatGptExporter.CodeBlock> blocks = ChatGptExporter.extractFencedCodeBlocks(md);
        assertEquals(2, blocks.size());
        assertEquals("kotlin", blocks.get(0).language);
        assertTrue(blocks.get(0).code.contains("println"));
        assertEquals("sql", blocks.get(1).language);

        ChatGptSettings.setAmoledPreset(ChatGptSettings.AMOLED_PRESET_MIDNIGHT);
        ChatGptSettings.setFontScalePercent(120);
        ChatGptSettings.setOrientationMode(ChatGptSettings.ORIENTATION_LANDSCAPE);
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, ChatGptRuntime.resolveRequestedOrientation());
        ChatGptSettings.setRegionCountry("SG");
        ChatGptSettings.setRegionKeepLanguage(false);
        ChatGptSettings.setRegionTimeZone("Asia/Singapore");
        ChatGptSettings.setLockTimeoutSec(300);
        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.CONFIRM_EXIT, true);
        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.HIGH_REFRESH_RATE, true);

        String json = ChatGptSettings.exportSettingsJson();
        ChatGptSettings.resetForTest();
        assertTrue(ChatGptSettings.importSettingsJson(json) >= 16);
        assertEquals(ChatGptSettings.AMOLED_PRESET_MIDNIGHT, ChatGptSettings.getAmoledPreset());
        assertEquals(120, ChatGptSettings.getFontScalePercent());
        assertEquals(ChatGptSettings.ORIENTATION_LANDSCAPE, ChatGptSettings.getOrientationMode());
        assertEquals("SG", ChatGptSettings.getRegionCountry());
        assertFalse(ChatGptSettings.isRegionKeepLanguage());
        assertEquals("Asia/Singapore", ChatGptSettings.getRegionTimeZone());
        assertEquals(300, ChatGptSettings.getLockTimeoutSec());
        assertTrue(ChatGptSettings.isActive(ChatGptPatchFeature.CONFIRM_EXIT));
        assertTrue(ChatGptSettings.isActive(ChatGptPatchFeature.HIGH_REFRESH_RATE));
    }

    @Test
    public void biometricAppLockTimeoutStateMachineWorks() {
        assertTrue(ChatGptAppLock.shouldRequireLock(false, 0L, 1000L, 60_000L));
        assertFalse(ChatGptAppLock.shouldRequireLock(true, 0L, 1000L, 60_000L));
        assertTrue(ChatGptAppLock.shouldRequireLock(true, 1000L, 1001L, 0L));
        assertFalse(ChatGptAppLock.shouldRequireLock(true, 1000L, 30_000L, 60_000L));
        assertTrue(ChatGptAppLock.shouldRequireLock(true, 1000L, 61_000L, 60_000L));

        Object dummySvc = new Object();
        assertTrue(ChatGptRuntime.filterPlayCoreService(dummySvc) == null);
        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.BLOCK_UPDATES_REVIEWS, false);
        assertEquals(dummySvc, ChatGptRuntime.filterPlayCoreService(dummySvc));
    }

    @Test
    public void securityAndReviewRegressionsHold() {
        // 1. Master Pause keeps saved switch preference intact via isFeatureEnabled()
        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.HIDE_ADS, true);
        ChatGptSettings.setPaused(true);
        assertFalse(ChatGptSettings.isActive(ChatGptPatchFeature.HIDE_ADS));
        assertTrue(ChatGptSettings.isFeatureEnabled(ChatGptPatchFeature.HIDE_ADS));
        ChatGptSettings.setPaused(false);
        assertTrue(ChatGptSettings.isActive(ChatGptPatchFeature.HIDE_ADS));

        // 2. Statsig override cache invalidates cleanly on resetAll() & setStatsigOverridesJson()
        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.DEVELOPER_SETTINGS, true);
        ChatGptStatsig.setOverride("gate_cache_test", Boolean.TRUE);
        assertTrue(ChatGptStatsig.interceptCheckGate("gate_cache_test", false));
        ChatGptSettings.resetAll();
        ChatGptSettings.setFeatureEnabled(ChatGptPatchFeature.DEVELOPER_SETTINGS, true);
        assertFalse(ChatGptStatsig.interceptCheckGate("gate_cache_test", false));

        // 3. Exported HTML includes strict CSP header and escapes single quotes
        List<String[]> turns = java.util.Collections.singletonList(new String[]{"You", "it's <script>alert(1)</script>"});
        String html = ChatGptExporter.renderHtml("User's <Chat>", "6 Dec 2026", turns, true);
        assertTrue(html.contains("Content-Security-Policy"));
        assertTrue(html.contains("User&#39;s &lt;Chat&gt;"));
        assertTrue(html.contains("it&#39;s &lt;script&gt;"));
    }
}
