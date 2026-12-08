package app.zaxor.extension.instagram;

import org.junit.Before;
import org.junit.Test;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.*;

/**
 * Comprehensive unit test suite verifying all 16 Wave V Instagram features
 * in BOTH ON and OFF states, plus Master Pause and security/edge-case invariants.
 */
public class InstagramWaveVHelpersTest {

    private enum FakeInboxSectionV {
        HEADER,
        TRAY,
        THREADS,
        HIDDEN_REQUESTS,
        SPAM_REQUESTS
    }

    private enum FakeMediaOption {
        REPORT,
        BLOCK,
        WHY_YOU_ARE_SEEING_THIS,
        ABOUT_THIS_ACCOUNT,
        QR_CODE,
        REMIX,
        DOWNLOAD,
        SAVE
    }

    @Before
    public void setUp() {
        InstagramSettings.resetForTests();
        InstagramLogger.resetForTest();
        InstagramWaveVHelpers.resetForTests();
        for (InstagramPatchFeature f : InstagramPatchFeature.values()) {
            InstagramSettings.markApplied(f.id);
        }
    }

    // 1. AMBIENT_LIGHT_BACKDROP
    @Test
    public void ambientLightBackdropOnAndOff() {
        int[] brightSamples = new int[]{0xFFFF4080, 0xFF4080FF, 0xFF80FF40, 0xFFFFFFFF};

        // OFF: returns 0 (stock / transparent)
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.AMBIENT_LIGHT_BACKDROP, false);
        assertEquals(0, InstagramWaveVHelpers.computeAmbientGlowColor(brightSamples));

        // ON: returns subtle clamped ambient glow ARGB with alpha 0x58 and attenuated RGB <= 96
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.AMBIENT_LIGHT_BACKDROP, true);
        int glow = InstagramWaveVHelpers.computeAmbientGlowColor(brightSamples);
        assertNotEquals(0, glow);
        assertEquals(0x58, (glow >>> 24) & 0xFF);
        assertTrue(((glow >>> 16) & 0xFF) <= 96);
        assertTrue(((glow >>> 8) & 0xFF) <= 96);
        assertTrue((glow & 0xFF) <= 96);

        // Master Pause restores OFF behavior
        assertTrue(InstagramSettings.setMasterPaused(true));
        assertEquals(0, InstagramWaveVHelpers.computeAmbientGlowColor(brightSamples));
        assertTrue(InstagramSettings.setMasterPaused(false));
    }

    // 2. BLUR_REELS_LETTERBOX_BARS
    @Test
    public void blurReelsLetterboxBarsOnAndOff() {
        // OFF: stock strategy and false letterbox detection
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.BLUR_REELS_LETTERBOX_BARS, false);
        assertEquals("stock", InstagramWaveVHelpers.resolveLetterboxBlurStrategy(34));
        assertEquals("stock", InstagramWaveVHelpers.resolveLetterboxBlurStrategy(28));
        assertFalse(InstagramWaveVHelpers.shouldApplyLetterboxBlur(1080, 2400, 1080, 1920));

        // ON: API 31+ selects reflective RenderEffect, API 26-30 selects gradient fallback
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.BLUR_REELS_LETTERBOX_BARS, true);
        assertEquals("render_effect", InstagramWaveVHelpers.resolveLetterboxBlurStrategy(31));
        assertEquals("render_effect", InstagramWaveVHelpers.resolveLetterboxBlurStrategy(35));
        assertEquals("gradient_fallback", InstagramWaveVHelpers.resolveLetterboxBlurStrategy(26));
        assertEquals("gradient_fallback", InstagramWaveVHelpers.resolveLetterboxBlurStrategy(30));
        assertTrue(InstagramWaveVHelpers.shouldApplyLetterboxBlur(1080, 2400, 1080, 1920));
        assertFalse(InstagramWaveVHelpers.shouldApplyLetterboxBlur(1080, 1920, 1080, 1920));
    }

    // 3. HIDE_PROFILE_FOLLOWER_COUNTS
    @Test
    public void hideProfileFollowerCountsOnAndOff() {
        // OFF: preserves follower/following views and text
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_PROFILE_FOLLOWER_COUNTS, false);
        assertFalse(InstagramWaveVHelpers.shouldHideProfileFollowerCounts());
        assertFalse(InstagramWaveVHelpers.shouldHideProfileFollowerCountView("profile_header_followers_stacked_familiar"));
        assertEquals("12.4K", InstagramWaveVHelpers.filterProfileCountText("profile_header_familiar_followers_value", "12.4K"));

        // ON: hides follower/following views & counters while keeping posts count untouched
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_PROFILE_FOLLOWER_COUNTS, true);
        assertTrue(InstagramWaveVHelpers.shouldHideProfileFollowerCounts());
        assertTrue(InstagramWaveVHelpers.shouldHideProfileFollowerCountView("profile_header_followers_stacked_familiar"));
        assertTrue(InstagramWaveVHelpers.shouldHideProfileFollowerCountView("profile_header_following_stacked_familiar"));
        assertTrue(InstagramWaveODmProfileHelpers.shouldHideProfileFollowCountView("row_profile_header_textview_followers_count"));
        assertFalse(InstagramWaveVHelpers.shouldHideProfileFollowerCountView("profile_header_posts_count"));
        assertEquals("", InstagramWaveVHelpers.filterProfileCountText("profile_header_familiar_following_value", "321"));
        assertEquals("42", InstagramWaveVHelpers.filterProfileCountText("profile_header_posts_count", "42"));
    }

    // 4. HIDE_HIDDEN_DM_REQUESTS
    @Test
    public void hideHiddenDmRequestsOnAndOff() {
        FakeInboxSectionV[] stockSections = new FakeInboxSectionV[]{
                FakeInboxSectionV.HEADER,
                FakeInboxSectionV.TRAY,
                FakeInboxSectionV.THREADS,
                FakeInboxSectionV.HIDDEN_REQUESTS,
                FakeInboxSectionV.SPAM_REQUESTS
        };

        // OFF: inbox sections untouched
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_HIDDEN_DM_REQUESTS, false);
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_NOTES_TRAY, false);
        assertFalse(InstagramWaveVHelpers.shouldHideHiddenDmRequests());
        assertFalse(InstagramWaveVHelpers.shouldHideInboxSectionName("HIDDEN_REQUESTS"));
        assertEquals(5, InstagramPrivacyAndDmHelpers.filterInboxSections(stockSections).length);

        // ON: removes HIDDEN_REQUESTS and SPAM_REQUESTS sections while keeping HEADER/TRAY/THREADS
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_HIDDEN_DM_REQUESTS, true);
        assertTrue(InstagramWaveVHelpers.shouldHideHiddenDmRequests());
        assertTrue(InstagramWaveVHelpers.shouldHideHiddenRequestsEntryName("direct_inbox_hidden_requests_row"));
        Object[] filtered = InstagramPrivacyAndDmHelpers.filterInboxSections(stockSections);
        assertEquals(3, filtered.length);
        assertEquals(FakeInboxSectionV.HEADER, filtered[0]);
        assertEquals(FakeInboxSectionV.TRAY, filtered[1]);
        assertEquals(FakeInboxSectionV.THREADS, filtered[2]);
    }

    // 5. HIDE_REEL_AUTHOR_COMMENTS
    @Test
    public void hideReelAuthorCommentsOnAndOff() {
        List<String> comments = Arrays.asList(
                "Comment(username=creator_one, is_pinned=true, text=Check my bio)",
                "Comment(username=creator_one, text=Second creator reply)",
                "Comment(username=viewer_two, text=Awesome video!)"
        );

        // OFF: preserves pinned author comments and Pando boolean
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_REEL_AUTHOR_COMMENTS, false);
        assertFalse(InstagramWaveVHelpers.shouldHideReelAuthorComments());
        assertSame(comments, InstagramWaveVHelpers.filterReelOverlayComments(comments, "@creator_one"));
        assertEquals(Boolean.TRUE,
                InstagramNetworkAndFeedHelpers.filterPandoBoolean("has_pinned_comments".hashCode(), Boolean.TRUE));

        // ON: filters pinned/creator comments while keeping regular viewer comments
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_REEL_AUTHOR_COMMENTS, true);
        assertTrue(InstagramWaveVHelpers.shouldHideReelAuthorComments());
        List<?> filtered = InstagramWaveVHelpers.filterReelOverlayComments(comments, "@creator_one");
        assertEquals(1, filtered.size());
        assertTrue(filtered.get(0).toString().contains("viewer_two"));
        assertEquals(Boolean.FALSE,
                InstagramNetworkAndFeedHelpers.filterPandoBoolean("has_pinned_comments".hashCode(), Boolean.TRUE));
        assertEquals(Boolean.FALSE,
                InstagramNetworkAndFeedHelpers.filterPandoBoolean("is_pinned_by_creator".hashCode(), Boolean.TRUE));
    }

    // 6. HIDE_REELS_COMMENT_BAR
    @Test
    public void hideReelsCommentBarOnAndOff() {
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_REELS_COMMENT_BAR, false);
        assertFalse(InstagramWaveVHelpers.shouldHideReelsCommentBar());

        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_REELS_COMMENT_BAR, true);
        assertTrue(InstagramWaveVHelpers.shouldHideReelsCommentBar());
        assertTrue(InstagramWaveVHelpers.isReelsCommentBarEntryName("clips_comment_composer_container"));
        assertTrue(InstagramWaveVHelpers.isReelsCommentBarEntryName("clips_bottom_comment_bar"));
        assertFalse(InstagramWaveVHelpers.isReelsCommentBarEntryName("clips_like_button"));
    }

    // 7. HIDE_REELS_FOLLOW_BUTTON
    @Test
    public void hideReelsFollowButtonOnAndOff() {
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.CLEAN_UP_REELS, false);
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_REELS_FOLLOW_BUTTON, false);
        assertFalse(InstagramWaveVHelpers.shouldHideReelsFollowButton());
        assertTrue(InstagramWaveVHelpers.hideReelsFollowButtonFlag(1));
        assertFalse(InstagramWaveVHelpers.hideReelsFollowButtonFlag(0));

        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_REELS_FOLLOW_BUTTON, true);
        assertTrue(InstagramWaveVHelpers.shouldHideReelsFollowButton());
        assertFalse(InstagramWaveVHelpers.hideReelsFollowButtonFlag(1));
        assertFalse(InstagramWaveOPlaybackStoriesHelpers.hideReelFollowButtonFlag(1));
        assertTrue(InstagramWaveVHelpers.isReelsFollowButtonEntryName("clips_author_follow_button"));
    }

    // 8. HIDE_SAVE_BUTTONS
    @Test
    public void hideSaveButtonsOnAndOffAndOverflowCooperation() {
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_SAVE_BUTTONS, false);
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.CUSTOMIZE_THREE_DOT_MENU, false);
        assertFalse(InstagramWaveVHelpers.shouldHideSaveButtons());
        assertEquals(Boolean.TRUE,
                InstagramNetworkAndFeedHelpers.filterPandoBoolean("can_viewer_save".hashCode(), Boolean.TRUE));

        // ON standalone: hides UFI Save buttons and disables Pando can_viewer_save
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_SAVE_BUTTONS, true);
        assertTrue(InstagramWaveVHelpers.shouldHideSaveButtons());
        assertTrue(InstagramWaveVHelpers.isSaveButtonEntryName("row_feed_button_save"));
        assertTrue(InstagramWaveVHelpers.isSaveButtonEntryName("clips_ufi_save_button"));
        assertEquals(Boolean.FALSE,
                InstagramNetworkAndFeedHelpers.filterPandoBoolean("can_viewer_save".hashCode(), Boolean.TRUE));

        // When CUSTOMIZE_THREE_DOT_MENU moves Save into overflow, Pando can_viewer_save stays TRUE so overflow Save works
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.CUSTOMIZE_THREE_DOT_MENU, true);
        assertTrue(InstagramWaveVHelpers.shouldMoveSaveToOverflowMenu());
        assertEquals(Boolean.TRUE,
                InstagramNetworkAndFeedHelpers.filterPandoBoolean("can_viewer_save".hashCode(), Boolean.TRUE));
    }

    // 9. RESUME_REELS_AFTER_SCROLL
    @Test
    public void resumeReelsAfterScrollOnAndOffAndNearEndReset() {
        // OFF: returns 0 even if recorded
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.RESUME_REELS_AFTER_SCROLL, false);
        InstagramWaveVHelpers.recordReelPosition("reel_1001", 8_500, 30_000);
        assertEquals(0, InstagramWaveVHelpers.getSavedReelResumePositionMs("reel_1001"));

        // ON: records & restores position; ignores tiny (<1.5s) positions; clears when near end
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.RESUME_REELS_AFTER_SCROLL, true);
        InstagramWaveVHelpers.recordReelPosition("reel_short", 500, 30_000);
        assertEquals(0, InstagramWaveVHelpers.getSavedReelResumePositionMs("reel_short"));

        InstagramWaveVHelpers.recordReelPosition("reel_1001", 12_400, 30_000);
        assertEquals(12_400, InstagramWaveVHelpers.getSavedReelResumePositionMs("reel_1001"));

        // Completing near the end resets saved position to 0
        InstagramWaveVHelpers.recordReelPosition("reel_1001", 29_500, 30_000);
        assertEquals(0, InstagramWaveVHelpers.getSavedReelResumePositionMs("reel_1001"));

        // Toggling OFF immediately returns 0 (stock restart from 0:00)
        InstagramWaveVHelpers.recordReelPosition("reel_2002", 9_000, 25_000);
        assertEquals(9_000, InstagramWaveVHelpers.getSavedReelResumePositionMs("reel_2002"));
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.RESUME_REELS_AFTER_SCROLL, false);
        assertEquals(0, InstagramWaveVHelpers.getSavedReelResumePositionMs("reel_2002"));
    }

    // 10. FIND_ORIGINATING_REEL
    @Test
    public void findOriginatingReelOnAndOff() {
        InstagramWaveVHelpers.recordActiveReel("reel_99887766", "@alice_creator");

        // OFF: does not capture or expose originating Reel
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.FIND_ORIGINATING_REEL, false);
        InstagramWaveVHelpers.onProfileOpenedFromNavigation(new Object());
        assertNull(InstagramWaveVHelpers.getOriginatingReelId());
        assertFalse(InstagramWaveVHelpers.isOriginatingReel("reel_99887766"));

        // ON: captures originating Reel before profile navigation and matches it on return
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.FIND_ORIGINATING_REEL, true);
        InstagramWaveVHelpers.onProfileOpenedFromNavigation(new Object());
        assertEquals("reel_99887766", InstagramWaveVHelpers.getOriginatingReelId());
        assertEquals("alice_creator", InstagramWaveVHelpers.getOriginatingReelCreator());
        assertTrue(InstagramWaveVHelpers.isOriginatingReel("reel_99887766"));
        assertFalse(InstagramWaveVHelpers.isOriginatingReel("reel_other"));

        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.FIND_ORIGINATING_REEL, false);
        assertNull(InstagramWaveVHelpers.getOriginatingReelId());
    }

    // 11. EXPLORE_WITHOUT_PERSONALIZATION
    @Test
    public void exploreWithoutPersonalizationOnAndOff() {
        URI exploreUri = URI.create(
                "https://i.instagram.com/api/v1/discover/topical_explore/?max_id=cursor_2&seed_media_id=999&rank_token=abc&personalized=true&module=explore_popular");
        URI feedUri = URI.create(
                "https://i.instagram.com/api/v1/feed/timeline/?rank_token=keep_me&max_id=1");

        // OFF: returns exact input URI untouched
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.EXPLORE_WITHOUT_PERSONALIZATION, false);
        assertSame(exploreUri, InstagramWaveVHelpers.stripExplorePersonalizationUri(exploreUri));
        assertEquals(exploreUri.toString(), InstagramWaveVHelpers.filterExploreRequestUrl(exploreUri.toString()));

        // ON: strips seed/personalization params, adds is_nonpersonalized_explore=true, keeps pagination cursor & non-Explore URIs intact
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.EXPLORE_WITHOUT_PERSONALIZATION, true);
        URI sanitized = InstagramWaveVHelpers.stripExplorePersonalizationUri(exploreUri);
        String query = sanitized.getRawQuery();
        assertNotNull(query);
        assertTrue(query.contains("max_id=cursor_2"));
        assertTrue(query.contains("module=explore_popular"));
        assertTrue(query.contains("is_nonpersonalized_explore=true"));
        assertFalse(query.contains("seed_media_id"));
        assertFalse(query.contains("rank_token"));
        assertFalse(query.contains("personalized=true"));

        // Non-Explore endpoint must NEVER be mutated
        assertSame(feedUri, InstagramWaveVHelpers.stripExplorePersonalizationUri(feedUri));
    }

    // 12. KEEP_STORY_BUTTONS_BELOW
    @Test
    public void keepStoryButtonsBelowOnAndOff() {
        // OFF: returns stock margin untouched
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.KEEP_STORY_BUTTONS_BELOW, false);
        assertEquals(96, InstagramWaveVHelpers.computeStabilizedStoryBottomMarginPx(96, 1.5f, 3.0f));

        // ON: clamps inflated large font-scale margins while keeping normal fontScale=1.0 stable
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.KEEP_STORY_BUTTONS_BELOW, true);
        assertEquals(24, InstagramWaveVHelpers.computeStabilizedStoryBottomMarginPx(24, 1.0f, 3.0f));
        int stabilized = InstagramWaveVHelpers.computeStabilizedStoryBottomMarginPx(120, 1.6f, 3.0f);
        assertTrue("Expected stabilized margin between 18px and 48px, got " + stabilized,
                stabilized >= 18 && stabilized <= 48);
    }

    // 13. SWIPE_LEFT_OPEN_PROFILE
    @Test
    public void swipeLeftOpenProfileOnAndOff() {
        // OFF: horizontal left swipe is rejected
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.SWIPE_LEFT_OPEN_PROFILE, false);
        assertFalse(InstagramWaveVHelpers.isValidLeftSwipeToProfile(900f, 500f, 500f, 510f, 220L, 3.0f));

        // ON: brisk clean horizontal left swipe triggers; vertical scroll, right swipe, and tiny drag do NOT
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.SWIPE_LEFT_OPEN_PROFILE, true);
        assertTrue(InstagramWaveVHelpers.isValidLeftSwipeToProfile(900f, 500f, 500f, 520f, 220L, 3.0f));
        assertFalse("Vertical Reels scroll must NOT trigger profile swipe",
                InstagramWaveVHelpers.isValidLeftSwipeToProfile(600f, 900f, 520f, 300f, 220L, 3.0f));
        assertFalse("Rightward swipe must NOT trigger",
                InstagramWaveVHelpers.isValidLeftSwipeToProfile(200f, 500f, 700f, 505f, 220L, 3.0f));
        assertFalse("Too-short drag must NOT trigger",
                InstagramWaveVHelpers.isValidLeftSwipeToProfile(500f, 500f, 450f, 500f, 220L, 3.0f));
        assertFalse("Too-slow drag (>650ms) must NOT trigger",
                InstagramWaveVHelpers.isValidLeftSwipeToProfile(900f, 500f, 500f, 505f, 900L, 3.0f));
    }

    // 14. SWIPE_CHAT_MEDIA_GALLERY
    @Test
    public void swipeChatMediaGalleryOnAndOffAndEphemeralRejection() {
        // OFF: refuses recording and returns empty gallery
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.SWIPE_CHAT_MEDIA_GALLERY, false);
        assertFalse(InstagramWaveVHelpers.recordChatMediaItem("thread_7", "m1", "https://scontent.cdninstagram.com/1.jpg", false));
        assertTrue(InstagramWaveVHelpers.getChatMediaGallery("thread_7").isEmpty());
        assertNull(InstagramWaveVHelpers.resolveAdjacentChatMedia("thread_7", "m1", 1));

        // ON: records permanent items, strictly rejects ephemeral view-once media, and resolves prev/next neighbors
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.SWIPE_CHAT_MEDIA_GALLERY, true);
        assertTrue(InstagramWaveVHelpers.recordChatMediaItem("thread_7", "m1", "https://scontent.cdninstagram.com/1.jpg", false));
        assertFalse("Ephemeral view-once media MUST never enter chat gallery buffer",
                InstagramWaveVHelpers.recordChatMediaItem("thread_7", "m_ephem", "https://scontent.cdninstagram.com/e.jpg", true));
        assertTrue(InstagramWaveVHelpers.recordChatMediaItem("thread_7", "m2", "https://scontent.cdninstagram.com/2.jpg", false));
        assertTrue(InstagramWaveVHelpers.recordChatMediaItem("thread_7", "m3", "https://scontent.cdninstagram.com/3.jpg", false));

        List<InstagramWaveVHelpers.ChatMediaItem> gallery = InstagramWaveVHelpers.getChatMediaGallery("thread_7");
        assertEquals(3, gallery.size());
        assertEquals("m2", InstagramWaveVHelpers.resolveAdjacentChatMedia("thread_7", "m1", 1).mediaId);
        assertEquals("m1", InstagramWaveVHelpers.resolveAdjacentChatMedia("thread_7", "m2", -1).mediaId);
        assertEquals("m3", InstagramWaveVHelpers.resolveAdjacentChatMedia("thread_7", "m2", 1).mediaId);
        assertNull(InstagramWaveVHelpers.resolveAdjacentChatMedia("thread_7", "m3", 1));
    }

    // 15. CUSTOMIZE_THREE_DOT_MENU
    @Test
    public void customizeThreeDotMenuOnAndOffAndProtectedSafetyItems() {
        ArrayList<FakeMediaOption> stockMenu = new ArrayList<>(Arrays.asList(
                FakeMediaOption.REPORT,
                FakeMediaOption.BLOCK,
                FakeMediaOption.WHY_YOU_ARE_SEEING_THIS,
                FakeMediaOption.ABOUT_THIS_ACCOUNT,
                FakeMediaOption.QR_CODE,
                FakeMediaOption.REMIX,
                FakeMediaOption.DOWNLOAD
        ));

        // OFF: returns exact input untouched
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.CUSTOMIZE_THREE_DOT_MENU, false);
        assertSame(stockMenu, InstagramWaveVHelpers.filterThreeDotMenuArrayList(stockMenu));

        // ON + HIDE_SAVE_BUTTONS: strips clutter rows, protects REPORT/BLOCK/DOWNLOAD, and appends SAVE
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.CUSTOMIZE_THREE_DOT_MENU, true);
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.HIDE_SAVE_BUTTONS, true);
        ArrayList<?> filtered = InstagramWaveVHelpers.filterThreeDotMenuArrayList(stockMenu);
        assertTrue(filtered.contains(FakeMediaOption.REPORT));
        assertTrue(filtered.contains(FakeMediaOption.BLOCK));
        assertTrue(filtered.contains(FakeMediaOption.DOWNLOAD));
        assertTrue(filtered.contains(FakeMediaOption.SAVE));
        assertFalse(filtered.contains(FakeMediaOption.WHY_YOU_ARE_SEEING_THIS));
        assertFalse(filtered.contains(FakeMediaOption.QR_CODE));
        assertFalse(filtered.contains(FakeMediaOption.REMIX));

        // Attempting to hide protected REPORT via custom set must be ignored
        InstagramWaveVHelpers.setHiddenOverflowOptions(new HashSet<>(Arrays.asList("REPORT", "QR_CODE")));
        List<?> customFiltered = InstagramWaveVHelpers.filterThreeDotMenuOptions(stockMenu);
        assertTrue("Protected REPORT option must never be stripped", customFiltered.contains(FakeMediaOption.REPORT));
        assertFalse(customFiltered.contains(FakeMediaOption.QR_CODE));
    }

    // 16. REELS_QUICK_INTEREST_PILLS
    @Test
    public void reelsQuickInterestPillsOnAndOffAndLocalSuppression() {
        // OFF: returns 0 (neutral) and does not drop Reels
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.REELS_QUICK_INTEREST_PILLS, false);
        InstagramWaveVHelpers.recordReelInterestFeedback("reel_555000111", false);
        assertEquals(0, InstagramWaveVHelpers.getReelInterestFeedback("reel_555000111"));
        assertFalse(InstagramWaveVHelpers.shouldDropReelWaveV("Reel(media_id=555000111)", null));

        // ON: Interested (+1) keeps, Not Interested (-1) suppresses in Reels page filter
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.REELS_QUICK_INTEREST_PILLS, true);
        InstagramWaveVHelpers.recordReelInterestFeedback("reel_555000111", true);
        assertEquals(1, InstagramWaveVHelpers.getReelInterestFeedback("reel_555000111"));
        assertFalse(InstagramWaveVHelpers.shouldDropReelWaveV("Reel(media_id=555000111)", null));

        InstagramWaveVHelpers.recordReelInterestFeedback("reel_555000111", false);
        assertEquals(-1, InstagramWaveVHelpers.getReelInterestFeedback("reel_555000111"));
        assertTrue(InstagramWaveVHelpers.isReelMarkedNotInterested("reel_555000111"));
        assertTrue(InstagramWaveVHelpers.shouldDropReelWaveV("Reel(media_id=555000111)", null));

        // Toggling OFF immediately restores neutral state
        InstagramSettings.setFeatureEnabled(InstagramPatchFeature.REELS_QUICK_INTEREST_PILLS, false);
        assertEquals(0, InstagramWaveVHelpers.getReelInterestFeedback("reel_555000111"));
        assertFalse(InstagramWaveVHelpers.shouldDropReelWaveV("Reel(media_id=555000111)", null));
    }
}
