# Threads X0R — Complete 58-Patch Catalog (`com.instagram.barcelona` `457.0.0.57.74`)

All 58 patches target `com.instagram.barcelona` (`457.0.0.57.74`, `minSdk 28`), compile cleanly with Android API 26 AnimalSniffer compliance, and run **100% non-root**.

## Core & Compatibility (`2` Default)
1. **Settings menu** (`default = true`) — Adds the native **Threads X0R** settings screen (accessible via Threads Settings row, long-pressing the Threads feed logo, dynamic launcher shortcut, `APPLICATION_PREFERENCES`, and `zaxor-threads://settings` deep link), live search, Master Pause, CrashGuard safe mode, JSON settings backup/restore, diagnostics export, in-app 12-language switcher (including 100% Vietnamese with 537 translated strings), local session filter stats, and safe media cache cleaner.
2. **Restore screens on re-signed builds** (`default = true`) — Restores Threads screens that reject re-signed APKs.

## Privacy & Stealth (`7` Default + `1` Opt-in)
3. **DM ghost mode — Hide read receipts** (`default = true`, starts off) — Triple-layer suppression of Slide read receipt mutations, active-in-thread presence beacons, and legacy Direct `mark_thread_seen-` requests.
4. **DM ghost mode — Hide typing indicator** (`default = true`, starts off) — Suppresses outgoing `BcnPublishTypingIndicatorEventMutation` typing indicators.
5. **Disable analytics** (`default = true`) — Suppresses Meta analytics uploads across `PIGEON`, `DEFAULT`, and `MQTT` channels.
6. **Disable screenshot detection** (`default = true`) — Blocks screenshot and Android 14+ screen-capture observer notifications.
7. **Sanitize sharing links** (`default = true`) — Strips Meta tracking query parameters (`xmt`, `slof`, `igsh`, etc.) from shared and copied links.
8. **Remove the advertising ID** (`default = true`) — Strips `AD_ID` permission from the manifest.
9. **Spoof SIM region** (`default = true`) — Spoofs SIM MCC/MNC/ISO country code locally for region-gated testing.
10. **Remove invasive permissions** (`default = false`, opt-in) — Strips 8 invasive manifest permissions (`DETECT_SCREEN_CAPTURE`, `DETECT_SCREEN_RECORDING`, `READ_CONTACTS`, `READ_PHONE_STATE`, `CALL_PHONE`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `ACCESS_MEDIA_LOCATION`).

## Security & Network (`4` Default + `1` Opt-in)
11. **App lock (Biometric & PIN)** (`default = true`, starts off) — Guards Threads with Android `BiometricPrompt` and/or a local salted SHA-256 PIN (4–8 digits) with configurable lock timeout (Immediate / 15s / 1m / 5m).
12. **Recents & screenshot privacy shield** (`default = true`, starts off) — Enforces `FLAG_SECURE` and Android 13+ `setRecentsScreenshotEnabled(false)` across all Threads activities.
13. **Allow screenshots everywhere** (`default = true`, starts off) — Strips `FLAG_SECURE` from Threads windows so protected content can be captured; automatically yields whenever App Lock or Recents Privacy Shield is active.
14. **Per-app HTTP proxy** (`default = true`, starts off) — Routes Threads JVM HTTP/HTTPS traffic through a user-configured app-scoped proxy with optional credentials (redacted from exports and diagnostic logs).
15. **Trust user-added certificates** (`default = false`, opt-in) — Adds user certificate store trust to Android's network security configuration.

## Feed & Content Control (`9` Default)
16. **Hide ads** (`default = true`) — Strips sponsored posts and injected ad units from For You and Following feeds.
17. **Hide suggested users** (`default = true`) — Removes suggested-account carousels and follow recommendation units.
18. **Hide feed trends & promo cards** (`default = true`, starts off) — Hides trending topic clusters and promotional banner units in feeds.
19. **Hide Meta AI prompts** (`default = true`, starts off) — Blocks Ask Meta AI post upsells and Meta AI feed units.
20. **Filter feed posts** (`default = true`, starts off) — Local multi-rule post filter supporting custom keywords, `#hashtags`, `@usernames`, `/regex/`, plus dedicated toggles for Reposts, Quote Posts, External Links, AI-labeled Posts, Ghost Posts, and Verified Accounts.
21. **Hide interest prompts** (`default = true`) — Removes interest-picker and topic onboarding cards.
22. **Hide ghost post bubbles** (`default = true`) — Removes floating ghost-post bubbles from the feed.
23. **Block background-return feed refresh** (`default = true`) — Preserves scroll position when returning to Threads from background.
24. **Disable video autoplay** (`default = true`) — Stops feed videos from auto-playing until tapped.
25. **Disable video looping** (`default = true`, starts off) — Stops videos at the end of playback instead of looping endlessly.

## Comments, Posts & Links (`6` Default)
26. **Filter comments** (`default = true`) — Filters spam replies by words, shop domains, or regex rules.
27. **Auto-reveal spoiler text** (`default = true`, starts off) — Reveals hidden spoiler text spans automatically without tapping.
28. **Hide post buttons** (`default = true`) — Individually hide Like, Reply, Repost, Share, or Save action buttons on posts and replies.
29. **Show exact post times** (`default = true`) — Displays exact timestamps alongside relative ages (plus hold-to-copy post text built into `Settings menu`).
30. **Open links in browser** (`default = true`) — Opens external post links directly in your system browser instead of Meta's in-app WebView.
31. **Custom share domain** (`default = true`, starts off) — Rewrites shared `threads.com` / `threads.net` URLs to `vxthreads.net`, `fixthreads.net`, or a custom validated hostname.

## Media & Downloads (`3` Default)
32. **Save photos and videos** (`default = true`) — Adds native non-root photo, video, and multi-page carousel downloads with progress notification, custom folder, filename template, and quality selector.
33. **Full size profile pictures** (`default = true`) — Tap any avatar to view and save the full-resolution profile photo.
34. **Max image quality** (`default = true`) — Requests highest available image resolution from Threads CDN.

## Display & Ergonomics (`6` Default)
35. **High refresh rate (120Hz / 90Hz)** (`default = true`, starts off) — Locks Threads windows to Max / 120Hz / 90Hz / 60Hz display modes.
36. **Disable HDR brightness boost** (`default = true`, starts off) — Forces SDR color mode and clamps Android 14+ HDR headroom to `1.0x`.
37. **OLED night dimmer & warm filter** (`default = true`, starts off) — Attaches a touch-transparent dimming (`0–75%`) and warm amber filter (`0–65%`) overlay to every Threads activity window.
38. **Keep screen awake** (`default = true`, starts off) — Applies `FLAG_KEEP_SCREEN_ON` while Threads is in the foreground.
39. **Allow landscape & split-screen** (`default = true`, starts off) — Sets `android:resizeableActivity="true"` and unlocks full sensor landscape rotation at runtime.
40. **Disable haptic feedback** (`default = true`, starts off) — Silences haptic vibrations across Compose and View interactions.

## Appearance & Interface (`11` Default)
41. **Pure black dark mode** (`default = true`) — Replaces dark gray backgrounds with true `#000000` AMOLED black.
42. **Dark theme palettes** (`default = true`, starts off) — Extends Pure Black with 6 curated OLED/dark palettes: AMOLED Black, Catppuccin Mocha, Nord Polar, Tokyo Night, Midnight Ocean, and Dracula.
43. **Custom accent color** (`default = true`, starts off) — Applies 8 curated accent presets plus Android 12+ Material You dynamic accent across Settings UI, Floating Tab Bar, and App Lock.
44. **Custom UI font scale** (`default = true`, starts off) — Independent in-app UI font scale (`80%–135%`) without altering system font size.
45. **Custom font** (`default = true`) — Loads user-supplied `.ttf`/`.otf` typefaces across Threads.
46. **Floating tab bar** (`default = true`) — Replaces the docked bottom bar with an accent-tinted floating glass pill bar.
47. **Hide verified badges** (`default = true`, starts off) — UI-only hiding of Compose verified checkmark badges without altering `User.isVerified()`.
48. **Hide the Activity badge** (`default = true`) — Hides the red notification badge dot on the Activity tab.
49. **Hide the Instagram button** (`default = true`) — Hides the Instagram cross-app shortcut in the profile header.
50. **Hide the Create group button** (`default = true`) — Hides the Create group prompt button.
51. **Disable swipe to Search** (`default = true`) — Prevents accidental left/right swipes into Search.
52. **Double-back to exit** (`default = true`, starts off) — Requires pressing Back twice within 2 seconds before exiting Threads.
53. **Threads X0R header logo** (`default = true`) — Displays the custom header logo at the top of the feed.

## Packaging & Coexistence (`5` Opt-in)
54. **Change package name** (`default = false`) — Clones Threads under a separate package name (e.g. `com.instagram.barcelona.zaxor`) with namespaced authorities/permissions for clean side-by-side installation.
55. **Change app name** (`default = false`) — Customizes launcher display name (e.g. `Threads X0R`).
56. **Custom launcher icon** (`default = false`) — Replaces launcher icons with the custom monochrome/branded vector icon.
57. **Change version code** (`default = false`) — Raises `versionCode` to `2147483647` to prevent Google Play auto-overwrite while spoofing the true version back to Threads.
58. **Remove share targets** (`default = false`) — Removes Threads from Android's incoming Share sheet while keeping outgoing sharing intact.
