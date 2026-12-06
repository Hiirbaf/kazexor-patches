package app.zaxor.extension.zalo.extras;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;

public class ZaxorExtrasTest {
    static final class FakeConversation {
        public final String c;
        FakeConversation(String c) { this.c = c; }
    }

    static final class FakeDivider {
        public final int c = 1;
    }

    enum FakeRowType { SAVED_MESSAGE, PROMOTE_BA }

    static final class FakeMenuRow {
        public final FakeRowType c;
        public final String p;
        FakeMenuRow(FakeRowType c, String p) { this.c = c; this.p = p; }
    }

    static final class FakeJsonHolder {
        private final JSONObject obj;
        FakeJsonHolder(JSONObject obj) { this.obj = obj; }
        public JSONObject e() { return obj; }
    }

    static final class FakeInner {
        public final FakeJsonHolder b;
        FakeInner(FakeJsonHolder b) { this.b = b; }
    }

    static final class FakePromoCard {
        public final FakeInner c;
        FakePromoCard(FakeInner c) { this.c = c; }
    }

    static final class FakeVideoConfig {
        public String a = "480p";
        public String b = "1300000";
        public String c = "1300000";
        public String d = "30";
        public String e = "baseline";
    }

    @Test
    public void highVideoQualityUpgradesAllFiveFields() {
        FakeVideoConfig cfg = new FakeVideoConfig();
        ZaxorExtras.applyHighVideoQuality(cfg);
        assertEquals("1080p", cfg.a);
        assertEquals("8000000", cfg.b);
        assertEquals("8000000", cfg.c);
        assertEquals("60", cfg.d);
        assertEquals("high", cfg.e);
    }

    @Test
    public void zStyleConversationFilterMatchesOnlyZStyleTitle() {
        assertTrue(ZaxorExtras.shouldHideZStyleConversation(new FakeConversation("zStyle \u2013 Phong c\u00e1ch Zalo")));
        assertTrue(ZaxorExtras.shouldHideZStyleConversation(new FakeConversation("zStyle - Phong c\u00e1ch Zalo")));
        assertFalse(ZaxorExtras.shouldHideZStyleConversation(new FakeConversation("My Cloud")));
        assertFalse(ZaxorExtras.shouldHideZStyleConversation(null));
    }

    @Test
    public void personalPromotionsFilterRemovesBusinessAndZStyleAndCollapsesDividers() throws Exception {
        FakeMenuRow keep = new FakeMenuRow(FakeRowType.SAVED_MESSAGE, "tab_me_saved_message");
        FakeDivider div1 = new FakeDivider();
        FakeMenuRow zBusiness = new FakeMenuRow(FakeRowType.PROMOTE_BA, "tab_me_promote_ba");
        FakeDivider div2 = new FakeDivider();
        JSONObject zStyleJson = new JSONObject() {
            @Override public String toString() {
                return "{\"title\":\"zStyle - N\u1ed5i b\u1eadt tr\u00ean Zalo\"}";
            }
        };
        FakePromoCard zStyleCard = new FakePromoCard(new FakeInner(new FakeJsonHolder(zStyleJson)));
        FakeDivider div3 = new FakeDivider();
        JSONObject safeCardJson = new JSONObject() {
            @Override public String toString() {
                return "{\"title\":\"zCloud backup\"}";
            }
        };
        FakePromoCard safeCard = new FakePromoCard(new FakeInner(new FakeJsonHolder(safeCardJson)));

        ArrayList<Object> rows = new ArrayList<>(Arrays.asList(
            keep, div1, zBusiness, div2, zStyleCard, div3, safeCard
        ));
        ZaxorExtras.filterPersonalPromotions(rows);
        assertEquals(Arrays.asList(keep, div1, safeCard), rows);
    }

    @Test
    public void backupIntervalKeepsOriginalWithoutContext() {
        assertEquals(86_400_000L, ZaxorExtras.overrideBackupInterval(86_400_000L));
    }

    @Test
    public void strangerNotificationsDefaultsToOffWithoutContext() {
        assertFalse(ZaxorExtras.isStrangerNotificationsEnabled());
    }

    @Test
    public void personalRowTagCleanerMatchesEachIndependentToggle() {
        assertTrue(ZaxorExtras.shouldHidePersonalRowTag("tab_me_promote_ba", null, true, false, false, false));
        assertTrue(ZaxorExtras.shouldHidePersonalRowTag(null, "PROMOTE_BA", true, false, false, false));
        assertFalse(ZaxorExtras.shouldHidePersonalRowTag("tab_me_qr_wallet", "QR_WALLET", true, false, false, false));
        assertTrue(ZaxorExtras.shouldHidePersonalRowTag("tab_me_qr_wallet", null, false, true, false, false));
        assertTrue(ZaxorExtras.shouldHidePersonalRowTag(null, "QR_WALLET", false, true, false, false));
        assertTrue(ZaxorExtras.shouldHidePersonalRowTag("tab_me_z_cloud", null, false, false, true, false));
        assertTrue(ZaxorExtras.shouldHidePersonalRowTag(null, "ZALO_CLOUD", false, false, true, false));
        assertTrue(ZaxorExtras.shouldHidePersonalRowTag("tab_me_business_tools", null, false, false, false, true));
        assertTrue(ZaxorExtras.shouldHidePersonalRowTag("tab_me_ba_iap", null, false, false, false, true));
        assertFalse(ZaxorExtras.shouldHidePersonalRowTag("tab_me_saved_message", "SAVED_MESSAGE", true, true, true, true));
    }

    @Test
    public void zaloUpdatePromptsHiddenDefaultsToOnWithoutContext() {
        assertTrue(ZaxorExtras.isZaloUpdatePromptsHidden());
    }

    @Test
    public void batch4OptInTogglesDefaultToOffAndTransformCleanly() {
        assertFalse(ZaxorExtras.isRatingPromptsBlocked());
        assertFalse(ZaxorExtras.isGlobalSearchCleaned());
        assertFalse(ZaxorExtras.isZCloudPromptsHidden());
        assertFalse(ZaxorExtras.isChatEffectsDisabled());
        assertFalse(ZaxorExtras.isTimelineZVideoTabHidden());
        assertFalse(ZaxorExtras.isChatListCallButtonHidden());
        assertFalse(ZaxorExtras.isMultiSelectLimitExpanded());
        assertFalse(ZaxorExtras.isCallVolumeBoostUnlocked());

        assertEquals("{\"items\":[1]}", ZaxorExtras.filterSearchTrendingJson("{\"items\":[1]}", false));
        assertEquals("[]", ZaxorExtras.filterSearchTrendingJson("{\"items\":[1]}", true));
        assertEquals(null, ZaxorExtras.filterSearchTrendingJson(null, false));
        assertEquals("[]", ZaxorExtras.filterSearchTrendingJson(null, true));
        assertEquals("", ZaxorExtras.filterSearchTrendingJson("", false));

        assertEquals(50, ZaxorExtras.expandLimit(50, 200, false));
        assertEquals(200, ZaxorExtras.expandLimit(50, 200, true));
        assertEquals(200, ZaxorExtras.expandLimit(200, 200, true));
        assertEquals(350, ZaxorExtras.expandLimit(350, 200, true));
        assertEquals(100, ZaxorExtras.expandLimit(9, 100, true));
        assertEquals(100, ZaxorExtras.expandLimit(0, 100, true));
        assertEquals(100, ZaxorExtras.expandLimit(-1, 100, true));

        // Pure enabled/disabled transforms across all Batch 4 helpers.
        assertEquals(1, ZaxorExtras.filterRatingPromptFlag(1, false));
        assertEquals(0, ZaxorExtras.filterRatingPromptFlag(1, true));
        assertEquals(1, ZaxorExtras.filterSearchIntFlag(1, false));
        assertEquals(0, ZaxorExtras.filterSearchIntFlag(1, true));
        assertEquals(1, ZaxorExtras.filterGifAutoPlayFlag(1, false));
        assertEquals(0, ZaxorExtras.filterGifAutoPlayFlag(1, true));
        assertEquals(1, ZaxorExtras.filterTimelineZVideoInt(1, false));
        assertEquals(0, ZaxorExtras.filterTimelineZVideoInt(1, true));
        assertTrue(ZaxorExtras.filterTimelineZVideoBool(true, false));
        assertFalse(ZaxorExtras.filterTimelineZVideoBool(true, true));
        assertFalse(ZaxorExtras.filterTimelineZVideoBool(false, false));
        assertEquals(1, ZaxorExtras.filterChatListCallButton(1, false));
        assertEquals(0, ZaxorExtras.filterChatListCallButton(1, true));
        assertEquals(0, ZaxorExtras.boostCallVolumeFlag(0, false));
        assertEquals(1, ZaxorExtras.boostCallVolumeFlag(0, true));

        // Without Android context, pass-through filters preserve original values untouched.
        assertEquals(1, ZaxorExtras.filterRatingPromptFlag(1));
        assertEquals(1, ZaxorExtras.filterSearchIntFlag(1));
        assertEquals(1, ZaxorExtras.filterGifAutoPlayFlag(1));
        assertEquals(1, ZaxorExtras.filterTimelineZVideoInt(1));
        assertTrue(ZaxorExtras.filterTimelineZVideoBool(true));
        assertEquals(1, ZaxorExtras.filterChatListCallButton(1));
        assertEquals(50, ZaxorExtras.expandMultiSelectMessages(50));
        assertEquals(9, ZaxorExtras.expandMaxPhotoChatSend(9));
        assertEquals(0, ZaxorExtras.boostCallVolumeFlag(0));
    }
}
