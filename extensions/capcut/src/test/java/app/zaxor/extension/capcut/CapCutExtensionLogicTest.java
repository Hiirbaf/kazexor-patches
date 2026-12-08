package app.zaxor.extension.capcut;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.util.List;

import static org.junit.Assert.*;

public class CapCutExtensionLogicTest {
    @Before
    public void setUp() {
        CapCutSettings.clearForTests();
        CapCutLogger.clearForTests();
        CapCutAppLock.clearForTests();
    }

    @After
    public void tearDown() {
        CapCutSettings.clearForTests();
        CapCutLogger.clearForTests();
        CapCutAppLock.clearForTests();
    }

    @Test
    public void patchFeatureCatalogHas43UniqueToggleableFeatures() {
        CapCutPatchFeature[] all = CapCutPatchFeature.values();
        assertEquals(43, all.length);
        for (CapCutPatchFeature f : all) {
            assertSame(f, CapCutPatchFeature.byId(f.id));
            assertFalse(f.titleEn.isEmpty());
            assertFalse(f.titleVi.isEmpty());
            assertFalse(f.descEn.isEmpty());
            assertFalse(f.descVi.isEmpty());
        }
    }

    @Test
    public void settingsBackupImportProfilesAndMasterPauseWorkCleanly() {
        CapCutSettings.markApplied(CapCutPatchFeature.BLOCK_TELEMETRY_TRACKERS.id);
        CapCutSettings.markApplied(CapCutPatchFeature.BIOMETRIC_APP_LOCK.id);
        assertTrue(CapCutSettings.isFeatureActive(CapCutPatchFeature.BLOCK_TELEMETRY_TRACKERS));

        CapCutSettings.setMasterPaused(true);
        assertFalse(CapCutSettings.isFeatureActive(CapCutPatchFeature.BLOCK_TELEMETRY_TRACKERS));
        CapCutSettings.setFeatureToggled(CapCutPatchFeature.BIOMETRIC_APP_LOCK, true);
        assertTrue(CapCutSettings.isFeatureActive(CapCutPatchFeature.BIOMETRIC_APP_LOCK));
        CapCutSettings.setMasterPaused(false);

        CapCutSettings.setDimmerLevel(35);
        CapCutSettings.setEarSafePct(70);
        CapCutSettings.setLoudnessMb(400);
        String json = CapCutSettings.exportBackupJson();
        assertTrue(json.contains("\"format\": \"zaxor-capcut-x0r\""));

        CapCutSettings.clearForTests();
        assertTrue(CapCutSettings.importBackupJson(json) > 10);
        assertEquals(35, CapCutSettings.getDimmerLevel());
        assertEquals(70, CapCutSettings.getEarSafePct());
        assertEquals(400, CapCutSettings.getLoudnessMb());
        assertEquals(-1, CapCutSettings.importBackupJson("{\"format\":\"wrong\"}"));

        CapCutSettings.applyProfile("battery_saver");
        assertTrue(CapCutSettings.isFeatureToggledOn(CapCutPatchFeature.AMOLED_EDITOR_CANVAS));
        assertTrue(CapCutSettings.restoreUndoSnapshot());
    }

    @Test
    public void privacyBridgeSanitizesTrackingParamsAndPreservesFunctionalLinks() {
        String dirty = "Check https://www.capcut.com/template-detail/123?utm_source=ig&fbclid=abc&tt_from=copy&id=42#top";
        String clean = CapCutPrivacyBridge.sanitizeUrlsInText(dirty);
        assertEquals("Check https://www.capcut.com/template-detail/123?id=42#top", clean);

        String onlyTrackers = "https://capcut.com/v/9?utm_campaign=x&sec_uid=secret";
        assertEquals("https://capcut.com/v/9", CapCutPrivacyBridge.sanitizeSingleUrl(onlyTrackers));
    }

    @Test
    public void functionalHostAllowlistMatchesOfficialCapCutDomainsOnly() {
        CapCutSettings.markApplied(CapCutPatchFeature.ALLOW_FUNCTIONAL_HOSTS.id);
        assertTrue(CapCutHooks.shouldAllowFunctionalHost("editor-api.capcutapi.com"));
        assertTrue(CapCutHooks.shouldAllowFunctionalHost("www.capcut.com"));
        assertTrue(CapCutHooks.shouldAllowFunctionalHost("p16-sign.ibyteimg.com"));
        assertTrue(CapCutHooks.shouldAllowFunctionalHost("lf16-effectcdn-sg.ibytedtos.com"));
        assertTrue(CapCutHooks.shouldAllowFunctionalHost("sf16-sg.byteeffecttos-g.com"));
        assertTrue(CapCutHooks.shouldAllowFunctionalHost("sf16-va.tiktokcdn.com"));
        assertTrue(CapCutHooks.shouldAllowFunctionalHost("v16.tiktokcdn-us.com"));
        assertTrue(CapCutHooks.shouldAllowFunctionalHost("v16.tiktokcdn-eu.com"));
        // Telemetry subdomains on official roots must stay blocked
        assertFalse(CapCutHooks.shouldAllowFunctionalHost("mon.capcutapi.com"));
        assertFalse(CapCutHooks.shouldAllowFunctionalHost("log.capcutapi.com"));
        assertFalse(CapCutHooks.shouldAllowFunctionalHost("tt-gecko-sg.capcutapi.com"));
        assertFalse(CapCutHooks.shouldAllowFunctionalHost("ads.tiktokcdn.com"));
        // Unrelated or spoofing hosts rejected
        assertFalse(CapCutHooks.shouldAllowFunctionalHost("evil-capcutapi.com"));
        assertFalse(CapCutHooks.shouldAllowFunctionalHost("tracker.example.com"));
    }

    @Test
    public void notesVaultCrudAndJsonRoundTrip() {
        CapCutNotesVault.addNote("Travel Vlog", "01:15", "Add speed ramp transition");
        CapCutNotesVault.addNote("Review", "00:05", "Color grade LUT check");
        List<CapCutNotesVault.ProjectNote> notes = CapCutNotesVault.getNotes();
        assertEquals(2, notes.size());
        assertEquals("Review", notes.get(0).projectTitle);

        String json = CapCutNotesVault.exportJson();
        CapCutSettings.clearForTests();
        assertEquals(2, CapCutNotesVault.importJson(json));
        assertEquals(2, CapCutNotesVault.getNotes().size());
    }

    @Test
    public void draftManagerProtectsUserProjectsPathsAndFormatsBytes() {
        assertTrue(CapCutDraftManager.isProtectedDraftPath(new File("/storage/Android/data/com.lemon.lvoverseas/files/Projects/demo")));
        assertTrue(CapCutDraftManager.isProtectedDraftPath(new File("/data/user/0/com.lemon.lvoverseas/files/draft_content.json")));
        assertFalse(CapCutDraftManager.isProtectedDraftPath(new File("/data/user/0/com.lemon.lvoverseas/cache/thumbs/a.jpg")));
        assertEquals("1.5 MB", CapCutDraftManager.formatBytes(1536L * 1024L));
    }

    @Test
    public void appLockPbkdf2ValidationAndFormatChecks() {
        assertFalse(CapCutAppLock.isValidPinFormat("123"));
        assertFalse(CapCutAppLock.isValidPinFormat("abcd"));
        assertTrue(CapCutAppLock.isValidPinFormat("246810"));
        byte[] salt = new byte[] { 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16 };
        String h1 = CapCutAppLock.derivePinHash("246810", salt);
        String h2 = CapCutAppLock.derivePinHash("246810", salt);
        String h3 = CapCutAppLock.derivePinHash("246811", salt);
        assertNotNull(h1);
        assertEquals(h1, h2);
        assertNotEquals(h1, h3);
    }
}
