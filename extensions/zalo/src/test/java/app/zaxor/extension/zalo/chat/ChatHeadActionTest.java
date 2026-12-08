package app.zaxor.extension.zalo.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.ViewGroup;
import org.junit.Test;

public class ChatHeadActionTest {
    @Test
    public void redirectsLivePhotoAndVideoCameraOnAndroid11Plus() {
        assertTrue(ChatHeadAction.shouldRedirectCamera(
            30, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 0, ChatHeadAction.DEFAULT_EDITOR_MODES));
        assertTrue(ChatHeadAction.shouldRedirectCamera(
            35, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 1, ChatHeadAction.DEFAULT_EDITOR_MODES));
        assertTrue(ChatHeadAction.shouldRedirectCamera(
            35, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 2, ChatHeadAction.DEFAULT_EDITOR_MODES));
        assertTrue(ChatHeadAction.shouldRedirectCamera(
            35, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 3, ChatHeadAction.DEFAULT_EDITOR_MODES));
        assertTrue(ChatHeadAction.shouldRedirectCamera(
            35, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 7, ChatHeadAction.DEFAULT_EDITOR_MODES));
    }

    @Test
    public void keepsGalleryPhotoAndVideoEditorInsideMiniChat() {
        assertFalse(ChatHeadAction.shouldRedirectCamera(
            35, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 4, ChatHeadAction.DEFAULT_EDITOR_MODES));
        assertFalse(ChatHeadAction.shouldRedirectCamera(
            35, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 5, ChatHeadAction.DEFAULT_EDITOR_MODES));
        assertFalse(ChatHeadAction.shouldRedirectCamera(
            35, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 9, new int[] { 4, 5, 9 }));
    }

    @Test
    public void ignoresPreAndroid11AndNonCameraViews() {
        assertFalse(ChatHeadAction.shouldRedirectCamera(
            29, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 0, ChatHeadAction.DEFAULT_EDITOR_MODES));
        assertFalse(ChatHeadAction.shouldRedirectCamera(
            35, "com.zing.zalo.ui.chat.ChatView", 0, ChatHeadAction.DEFAULT_EDITOR_MODES));
        assertFalse(ChatHeadAction.shouldRedirectCamera(
            35, null, 0, ChatHeadAction.DEFAULT_EDITOR_MODES));
    }

    @Test
    public void handlesNullEditorModesDefensively() {
        assertTrue(ChatHeadAction.shouldRedirectCamera(
            35, ChatHeadAction.ZALO_CAMERA_VIEW_CLASS, 0, null));
    }

    @Test
    public void passthroughMiniChatOverlayCapsAlphaOnAndroid12PlusSoSurroundingControlsStayInteractive() {
        // Minimized floating chat head: HostFrameLayout is FLAG_NOT_TOUCHABLE full-screen.
        // Android 12+ (API 31+) blocks underlying taps when alpha > maxObscuringOpacity (0.8f).
        float alphaA15 = ChatHeadAction.computeSafeOverlayAlpha(
            35, 1.0f, 0.8f, true, true, false);
        assertEquals(0.8f, alphaA15, 0.001f);

        // Respects stricter OEM/system max obscuring opacity if < 0.8f
        float strictAlpha = ChatHeadAction.computeSafeOverlayAlpha(
            35, 1.0f, 0.6f, true, true, false);
        assertEquals(0.6f, strictAlpha, 0.001f);

        // Pre-Android 12 (API 30) retains 1.0f
        float alphaA11 = ChatHeadAction.computeSafeOverlayAlpha(
            30, 1.0f, 0.8f, true, true, false);
        assertEquals(1.0f, alphaA11, 0.001f);

        // Invisible empty touch-proxy view (sdVar when maximized) gets 0.0f alpha
        float proxyAlpha = ChatHeadAction.computeSafeOverlayAlpha(
            35, 1.0f, 0.8f, true, true, true);
        assertEquals(0.0f, proxyAlpha, 0.001f);

        // Maximized active Mini Chat restores crisp 1.0f alpha when touchable again
        float activeAlpha = ChatHeadAction.computeSafeOverlayAlpha(
            35, 0.8f, 0.8f, false, true, false);
        assertEquals(1.0f, activeAlpha, 0.001f);

        // Hidden Mini Chat overlay drops to 0.0f alpha
        float hiddenAlpha = ChatHeadAction.computeSafeOverlayAlpha(
            35, 1.0f, 0.8f, false, false, false);
        assertEquals(0.0f, hiddenAlpha, 0.001f);

        // Hidden-then-shown overlay (0.0f -> visible) restores visible opacity cleanly
        assertEquals(0.8f, ChatHeadAction.computeSafeOverlayAlpha(35, 0.0f, 0.8f, true, true, false), 0.001f);
        assertEquals(1.0f, ChatHeadAction.computeSafeOverlayAlpha(30, 0.0f, 0.8f, true, true, false), 0.001f);
        assertEquals(1.0f, ChatHeadAction.computeSafeOverlayAlpha(35, 0.0f, 0.8f, false, true, false), 0.001f);
    }

    @Test
    public void overlayFlagsEnforceNonTouchModalAndHiddenPassthrough() {
        // Hidden overlay MUST become NOT_TOUCHABLE | NOT_FOCUSABLE
        int hiddenFlags = ChatHeadAction.computeSafeOverlayFlags(
            ChatHeadAction.FLAG_NOT_TOUCH_MODAL, ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT, false);
        assertTrue((hiddenFlags & ChatHeadAction.FLAG_NOT_TOUCHABLE) != 0);
        assertTrue((hiddenFlags & ChatHeadAction.FLAG_NOT_FOCUSABLE) != 0);

        // Non-fullscreen focusable floating chat MUST include FLAG_NOT_TOUCH_MODAL so outside taps pass through
        int floatingFlags = ChatHeadAction.computeSafeOverlayFlags(0, 600, 800, true);
        assertTrue((floatingFlags & ChatHeadAction.FLAG_NOT_TOUCH_MODAL) != 0);
        assertEquals(0, floatingFlags & ChatHeadAction.FLAG_NOT_TOUCHABLE);

        // Passthrough (NOT_TOUCHABLE) overlay must also be NOT_FOCUSABLE
        int passthroughFlags = ChatHeadAction.computeSafeOverlayFlags(
            ChatHeadAction.FLAG_NOT_TOUCHABLE, ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT, true);
        assertTrue((passthroughFlags & ChatHeadAction.FLAG_NOT_FOCUSABLE) != 0);
    }

    @Test
    public void hideThenShowRestoresTouchableFlagsAndDimensionsCleanly() {
        Object viewToken = new Object();
        int[] fwh = { ChatHeadAction.FLAG_NOT_TOUCH_MODAL, 720, 960 };
        float[] alpha = { 1.0f };

        // 1) Hide active touchable Mini Chat overlay -> becomes NOT_TOUCHABLE | NOT_FOCUSABLE, alpha 0.0f
        ChatHeadAction.applyOverlaySanitization(viewToken, 35, 0.8f, false, false, fwh, alpha);
        assertTrue((fwh[0] & ChatHeadAction.FLAG_NOT_TOUCHABLE) != 0);
        assertTrue((fwh[0] & ChatHeadAction.FLAG_NOT_FOCUSABLE) != 0);
        assertEquals(0.0f, alpha[0], 0.001f);
        assertEquals(720, fwh[1]);
        assertEquals(960, fwh[2]);

        // 2) Repeated hide does NOT overwrite saved pre-hidden flags
        ChatHeadAction.applyOverlaySanitization(viewToken, 35, 0.8f, false, false, fwh, alpha);
        assertTrue((fwh[0] & ChatHeadAction.FLAG_NOT_TOUCHABLE) != 0);

        // 3) Show again -> restores original touchable + focusable + NOT_TOUCH_MODAL flags, dimensions, and 1.0f alpha
        ChatHeadAction.applyOverlaySanitization(viewToken, 35, 0.8f, true, false, fwh, alpha);
        assertEquals(0, fwh[0] & ChatHeadAction.FLAG_NOT_TOUCHABLE);
        assertEquals(0, fwh[0] & ChatHeadAction.FLAG_NOT_FOCUSABLE);
        assertTrue((fwh[0] & ChatHeadAction.FLAG_NOT_TOUCH_MODAL) != 0);
        assertEquals(720, fwh[1]);
        assertEquals(960, fwh[2]);
        assertEquals(1.0f, alpha[0], 0.001f);

        // 4) Plain View touch-proxy collapses to 0x0 while hidden/not-touchable and restores on show
        Object proxyToken = new Object();
        int[] pfwh = { 0, 1080, 2400 };
        float[] palpha = { 1.0f };
        ChatHeadAction.applyOverlaySanitization(proxyToken, 35, 0.8f, false, true, pfwh, palpha);
        assertEquals(0, pfwh[1]);
        assertEquals(0, pfwh[2]);
        ChatHeadAction.applyOverlaySanitization(proxyToken, 35, 0.8f, true, true, pfwh, palpha);
        assertEquals(1080, pfwh[1]);
        assertEquals(2400, pfwh[2]);
        assertEquals(0, pfwh[0] & ChatHeadAction.FLAG_NOT_TOUCHABLE);
        assertEquals(1.0f, palpha[0], 0.001f);
    }

    @Test
    public void hideShowPreservesHostFlagMutationsStripsDimAndCapsStackedOverlays() {
        ChatHeadAction.clearAllOverlayTrackingForTests();
        try {
            // 1) Host mutates FLAG_KEEP_SCREEN_ON (0x80) while hidden; Show MUST still restore touchability!
            Object token = new Object();
            int keepScreenOn = 0x80;
            int[] fwh = { ChatHeadAction.FLAG_NOT_TOUCH_MODAL | ChatHeadAction.FLAG_DIM_BEHIND, 720, 960 };
            float[] alpha = { 1.0f };
            float[] dim = { 0.45f };

            ChatHeadAction.applyOverlaySanitization(token, 35, 0.8f, false, false, fwh, alpha, dim);
            assertTrue((fwh[0] & ChatHeadAction.FLAG_NOT_TOUCHABLE) != 0);
            assertEquals("Hidden overlay must strip FLAG_DIM_BEHIND", 0, fwh[0] & ChatHeadAction.FLAG_DIM_BEHIND);
            assertEquals(0.0f, dim[0], 0.001f);

            // Simulate host toggling FLAG_KEEP_SCREEN_ON while minimized
            fwh[0] |= keepScreenOn;
            ChatHeadAction.applyOverlaySanitization(token, 35, 0.8f, true, false, fwh, alpha, dim);
            assertEquals("Touchability must restore despite host flag mutation", 0, fwh[0] & ChatHeadAction.FLAG_NOT_TOUCHABLE);
            assertEquals("Focusability must restore despite host flag mutation", 0, fwh[0] & ChatHeadAction.FLAG_NOT_FOCUSABLE);
            assertTrue("Host FLAG_KEEP_SCREEN_ON mutation must be preserved", (fwh[0] & keepScreenOn) != 0);
            assertTrue("Original FLAG_DIM_BEHIND restored when visible & touchable", (fwh[0] & ChatHeadAction.FLAG_DIM_BEHIND) != 0);
            assertEquals(0.45f, dim[0], 0.001f);

            // 2) Two simultaneous visible passthrough overlays must keep combined AOSP opacity <= 0.8f
            Object layer1 = new Object();
            Object layer2 = new Object();
            int[] f1 = { ChatHeadAction.FLAG_NOT_TOUCHABLE | ChatHeadAction.FLAG_DIM_BEHIND, 1080, 2400 };
            int[] f2 = { ChatHeadAction.FLAG_NOT_TOUCHABLE, 1080, 2400 };
            float[] a1 = { 1.0f };
            float[] a2 = { 1.0f };
            float[] d1 = { 0.5f };
            float[] d2 = { 0.0f };

            ChatHeadAction.applyOverlaySanitization(layer1, 35, 0.8f, true, false, f1, a1, d1);
            ChatHeadAction.applyOverlaySanitization(layer2, 35, 0.8f, true, false, f2, a2, d2);
            // Re-sync layer1 now that 2 layers are active
            ChatHeadAction.applyOverlaySanitization(layer1, 35, 0.8f, true, false, f1, a1, d1);

            double combined = 1.0 - (1.0 - a1[0]) * (1.0 - a2[0]);
            assertTrue("Stacked passthrough opacity (" + combined + ") must stay <= 0.80", combined <= 0.80);
            assertEquals(0, f1[0] & ChatHeadAction.FLAG_DIM_BEHIND);
            assertEquals(0.0f, d1[0], 0.001f);
        } finally {
            ChatHeadAction.clearAllOverlayTrackingForTests();
        }
    }
}
