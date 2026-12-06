# Patches

> Generated from `patches-list.json` — **v1.2.0** (`main`) · **170 patches** across **3 apps** · back to [README](README.md)

---

## Locket Widget (com.locket.Locket)

<img src="https://publicmetadata.co.uk/com.locket.Locket" width="48" height="48" alt="">

**Supported versions:** `1.247.3` `1.247.1`

| Patch | Details |
|---|---|
| **Account export &amp; copy link** | Unlocks Account Data Export in Privacy settings and 1-tap Copy Profile Link in the Invite sheet. [Toggle in Settings: Restart] |
| **Always-on flash (hold icon)** | Hold the camera flash icon to latch continuous hardware LED torch on across live preview, photo capture, and video recording, with automatic pause on review/background and 1-tap off. [Toggle in Settings: Restart]<br><sub>Options: Flash icon hold delay (ms), Turn off torch after capture</sub> |
| **Anti-unsend (keep retracted messages)** | Keeps DM and Group Chat messages visible when the other person unsends them, with persistent 1-on-1 DM storage across restarts, configurable auto-delete interval, and optional [unsent] badge. [Toggle in Settings: Restart]<br><sub>Options: 1-on-1 DM persistence mode, Auto-delete kept messages (hours), Mark kept messages as [unsent]</sub> |
| **App &amp; chat biometric lock** | Locks Locket launch/resume and/or Chat behind fingerprint, face, or device PIN with a recents privacy shield. Starts OFF in Settings until you enable it. [Toggle in Settings: Live]<br><sub>Options: Default lock scope, Default re-lock timeout (seconds)</sub> |
| **Auto-save sent moments** | Automatically saves a clean copy of every photo and/or video Moment you send directly into DCIM/Locket without saving discarded retakes or avatars. [Toggle in Settings: Live]<br><sub>Options: Auto-save media scope</sub> |
| **Bulk save moments** | Batch-downloads loaded History photos and videos in full quality to DCIM/Locket with original capture timestamps, friend/scope filters, and duplicate skip tracking. [Toggle in Settings: Live] |
| **Bypass SSL pinning** | Trusts user-installed CA certificates and disables OkHttp certificate pinning and hostname checks for HTTPS proxy inspection. [Patch-time opt-in] |
| **Bypass forced updates** | Prevents forced update dialogs, Google Play in-app update flows, and automatic review prompts. [Toggle in Settings: Live (native Play update flow)] |
| **Bypass remaining reCAPTCHA gates** | Disables broken Android reCAPTCHA checks on friending, group joins, username edits, data export, and signup that otherwise fail signature attestation on patched APKs. [Toggle in Settings: Restart] |
| **Camera brightness boost** | Adds a 1-tap max screen brightness boost (selfie fill-light / QR helper) in Settings and the camera viewfinder drawer. [Toggle in Settings: Live, default OFF] |
| **Camera grid overlay** | Draws a live composition grid (Rule of Thirds, 4x4, Golden Ratio, or Crosshair) and a quick toggle button on the viewfinder without appearing in captured photos. [Toggle in Settings: Live, default OFF]<br><sub>Options: Default grid layout, Default grid opacity (%), Show viewfinder quick toggle button</sub> |
| **Camera orientation rotation** | Unlocks automatic camera control rotation and orientation handling when holding the phone sideways. [Toggle in Settings: Restart] |
| **Camera roll home preview** | Unlocks the live thumbnail preview of your latest Camera Roll photo on Locket's home camera screen. [Toggle in Settings: Restart] |
| **Cap camera photo resolution** | Caps VisionCamera's default photo output fallback at 1440x1920 (FHD_4_3) instead of 12MP+ UHD_4_3 for ~4x faster photo capture and lower RAM usage. [Patch-time only] |
| **Chat conversation export** | Exports 1-on-1 DM threads (merging loaded messages and kept unsent vault entries) and full Group Chat histories to formatted .txt or structured .json files. [Toggle in Settings: Live]<br><sub>Options: Default export format</sub> |
| **Chat ghost mode** | Suppresses read receipts in 1-on-1 DMs and Group Chats (while clearing local badges) and adds a manual mark-as-read eye icon in chat headers. [Toggle in Settings: Restart (defaults OFF)] |
| **Custom app name** | Changes Locket's home-screen launcher name (for example 'Locket X0R' or 'Locket Gold') without changing the package ID. [Patch-time opt-in]<br><sub>Options: Launcher app name</sub> |
| **Custom quick reactions** | Replaces the Moment quick-reaction bar with your own custom emojis. [Toggle in Settings: Restart (defaults OFF)]<br><sub>Options: Quick-reaction emojis, Pin exact emoji order</sub> |
| **Default back camera** | Starts the main camera on the back lens instead of the front selfie camera. [Toggle in Settings: Restart] |
| **Default start tab** | Lets you choose whether a plain launcher cold start opens Camera, History, or Chat without affecting widget taps, notifications, or deep links. [Toggle in Settings: Restart]<br><sub>Options: Default start tab</sub> |
| **Disable haptic feedback** | Disables vibration and haptic feedback across camera, tabs, and buttons. [Toggle in Settings: Restart (defaults OFF)] |
| **Disable tracking and analytics** | Disables AppsFlyer, Amplitude, Sentry crash/tracing, Firebase Analytics/Performance/Crashlytics/Sessions, and native telemetry. [Toggle in Settings: Live (native dispatchers &amp; Promise hooks; manifest flags stay disabled)] |
| **Exact timestamps** | Replaces fuzzy relative dates (2h, 3d, just now) with compact exact clock times &amp; dates across History, Catch Up, and chat. [Toggle in Settings: Restart]<br><sub>Options: 24-hour clock, Always show chat timestamps</sub> |
| **Extended zoom tap stops** | Customize the camera zoom pill stop cycle (e.g. 0.5x / 1x / 3x or 0.5x / 1x / 2x / 3x) with live presets &amp; custom lists, safely clamped to each lens's hardware range. [Toggle in Settings: Restart]<br><sub>Options: Default zoom tap stops</sub> |
| **Extra caption presets** | Adds 8 decorative emoji &amp; gradient caption cards (Fit check, Coffee run, On my way, Weekend, Good vibes, Photo dump, Sunset, Late night) to the caption picker. [Patch-time only] |
| **Faster camera shutter** | Uses fast preview snapshots on Android 14+ (API 34+) instead of full-capture takePhoto. Trades HDR/low-light quality for shutter speed. [Toggle in Settings: Restart] |
| **Faster photo fallback** | Uses speed-first ZSL camera capture when Remote Config omits photo tuning and adds a live JPEG quality control (60–100%) on VisionCamera's PhotoOutputOptions. [Toggle in Settings: Live]<br><sub>Options: Default camera JPEG quality (%)</sub> |
| **Fix Weather &amp; Location overlays** | Restores live Weather (MET Norway / wttr.in / Open-Meteo failover) and Location search (OpenStreetMap Photon / Nominatim) overlays broken by App Check on re-signed APKs. [Toggle in Settings: Live] |
| **Fix reactions in History** | Includes from_memory: true in History reaction requests so reactions register on the server. [Patch-time only] |
| **FlashList fast gallery** | Enables Locket's high-performance FlashList gallery grid recycler for smoother 120Hz scrolling in History. [Toggle in Settings: Restart] |
| **Force crisp JPEG uploads** | Disables Android's WebP thumbnail down-conversion so Locket uploads crisp universal JPEG images matching iOS quality. [Toggle in Settings: Restart] |
| **Force-silent shutter** | Forces the camera shutter completely silent even when Remote Config sets shutterSound="on" or on JP/KR regional defaults, without affecting capture callbacks. [Toggle in Settings: Live] |
| **Frosted background blur** | Enables Locket's frosted glass background blur across navigation bars, reply bars, and sheets. [Toggle in Settings: Restart] |
| **Full-res avatar viewer &amp; save** | Long-press any profile avatar in chats, headers, or friend lists to preview it in full resolution and save it to Pictures/Locket. [Toggle in Settings: Live] |
| **Ghost mode** | Prevents Locket from marking viewed History moments as seen and adds a manual mark-as-viewed eye icon on friend moments. [Toggle in Settings: Restart (defaults OFF)] |
| **Hide History friend suggestions** | Removes injected friend-suggestion cards from the History feed and dismisses nagging QR &amp; username discovery tooltips. [Toggle in Settings: Restart] |
| **Hide Locket in Recents** | Blanks Locket's thumbnail in Android's Recent Apps switcher without requiring biometric lock and without breaking in-app screenshots on Android 13+. [Toggle in Settings: Live, default OFF] |
| **Hide Rollcall banners** | Hides intrusive Rollcall promotional banners on the Home camera and Profile screens without breaking friends' Rollcall posts. [Toggle in Settings: Restart] |
| **Hide upgrade and invite prompts** | Hides Gold subscription banners, feature discovery popups, settings upsells, and rewarded referral prompts. [Toggle in Settings: Restart] |
| **High refresh rate (120Hz)** | Locks Locket's display window to your screen's highest supported refresh rate (120Hz/144Hz, or optional 90Hz/60Hz cap) to prevent OEM 60Hz throttling. [Toggle in Settings: Live]<br><sub>Options: Default target refresh rate</sub> |
| **High-quality media** | Uploads high-quality photos (92% WebP/JPEG, 1440px+), unlocks 1080p extended camera video recording, and loads full-res photos in History. [Toggle in Settings: Restart]<br><sub>Options: Photo upload size (px), Photo upload quality (%), Camera video resolution (px), +2 more</sub> |
| **Keep screen awake** | Prevents the screen from dimming or sleeping while Locket is open (ideal for framing shots, self-timers, or reading History). [Toggle in Settings: Live, default OFF] |
| **Live camera filters (iOS &amp; Film)** | Adds 15 real-time GPU viewfinder &amp; capture filters (iOS Vivid, CPM35, D Classic, GRD R, Fuji Classic, Kodak 90s, B&amp;W Noir, Soft Pink, CineTeal...) switchable live from the camera drawer and Settings. [Toggle in Settings: Live]<br><sub>Options: Default camera filter, Show viewfinder filter button, Default filter intensity (%), +1 more</sub> |
| **Local friend feed mute** | Hides chosen friends' moments from your History feed and Catch Up deck locally without unadding or notifying them, while keeping recipient pickers intact. [Toggle in Settings: Restart] |
| **Locket Gold ring &amp; badge** | Shows the client-side Locket Gold avatar ring and self-only Gold heart badge locally. [Toggle in Settings: Restart (badge defaults OFF)] |
| **Long-press copy captions** | Long-press any moment caption to copy it to your clipboard, and enables copying captions on Group Chat moments from the chat menu. [Toggle in Settings: Live] |
| **Lossless square video passthrough** | Skips Media3 video re-encoding and stream-copies directly when a video already matches target square dimensions and upload size limit. [Toggle in Settings: Live] |
| **Microphone toggle** | Adds a live microphone mute/unmute toggle in the camera viewfinder drawer and Settings to record videos with or without sound, and auto-requests RECORD_AUDIO permission. [Toggle in Settings: Live] |
| **Minimalist home-screen widget** | Turns Locket's home-screen widget into a clean minimalist photo frame by selectively hiding caption overlays, sender avatar, unread/streak badges, or decorative frames live. [Toggle in Settings: Live, default OFF]<br><sub>Options: Hide widget captions &amp; overlays, Hide sender avatar badge, Hide unread &amp; streak badges, +1 more</sub> |
| **Monthly Rewind 24/7** | Unlocks Locket's Monthly Rewind video recap generator and Journal banner every day of the month instead of only during the brief end-of-month window. [Toggle in Settings: Restart] |
| **No-Crop gallery blur fit &amp; Polaroid** | Keeps full portrait/landscape gallery photos uncropped inside a 1:1 Gaussian-blurred background or white/black Polaroid frame instead of slicing them square. [Toggle in Settings: Live, default OFF]<br><sub>Options: Default No-Crop frame style</sub> |
| **Notification privacy shield** | Masks sender names, DM text, captions, and preview thumbnails on incoming push notifications (Lockscreen-only or Always Stealth mode) while keeping notification taps working. [Toggle in Settings: Live, default OFF]<br><sub>Options: Default privacy masking mode, Default masked text</sub> |
| **Per-friend notification mute** | Silences push notifications (moments, Group Chats, reactions, and Rollcalls) from chosen friends live while optionally still delivering their 1-on-1 direct messages. [Toggle in Settings: Live]<br><sub>Options: Allow 1-on-1 direct messages</sub> |
| **Prevent double shutter firing** | Prevents duplicate full-photo shutter fallback on snapshot errors unless the camera preview truly had no frame ready. [Toggle in Settings: Restart] |
| **Remote Config explorer** | Adds an in-app Firebase Remote Config browser &amp; typed override editor inside Locket Patches Settings (live for native getters, restart for JS). [Toggle in Settings: Live] |
| **Remove ads** | Disables history feed ads, ad reporting, client-side ad eligibility gates, and Nimbus ad SDK startup. [Toggle in Settings: Restart] |
| **Remove share watermarks** | Strips Locket overlay watermarks from shared History and Moment images while preserving normal saving and scaling. [Toggle in Settings: Live] |
| **Retro film date stamp** | Imprints a glowing 90s film-camera date stamp ('26 12 06) in the bottom-right corner of captured and uploaded Moment photos with 4 styles. [Toggle in Settings: Live, default OFF]<br><sub>Options: Default date stamp style, Default date stamp corner, Default LED glow color</sub> |
| **Save &amp; share any moment** | Unlocks History sharing on restricted/celebrity accounts, exports raw video Memories as MP4, and removes Rewind watermarks. [Toggle in Settings: Restart] |
| **Screenshot &amp; recording privacy** | Blocks Android 14+ screenshot detection callbacks, strips FLAG_SECURE restrictions, and disables Sentry UI screenshot capture. [Toggle in Settings: Live] |
| **Selfie screen-flash boost** | Boosts display brightness to 100% before front-camera capture (with configurable warm-up delay and guaranteed restore) and lets you customize the softbox flash color tone. [Toggle in Settings: Live (peak brightness) / Restart (tone &amp; delay)]<br><sub>Options: Default screen-flash color tone, Boost screen brightness to 100%, Flash warm-up delay (ms)</sub> |
| **Settings menu** | Adds a Locket-styled 'Locket Patches' bottom sheet inside Locket's Support settings to toggle patches live or on restart, plus a master Pause all patches switch.<br><sub>Options: Default diagnostic logging mode</sub> |
| **Show usernames in friend lists** | Always displays each account's @username under their display name in friend search results and suggestions. [Patch-time only] |
| **Smooth camera UI render** | Moves CameraConfig capture overrides off the synchronous React Native JS render thread to reduce camera UI jank. [Patch-time only] |
| **Spoof Firebase signing certificate** | Spoofs Locket's original release certificate SHA-1 for Firebase Installations, Remote Config, App Check, and Auth requests after re-signing. [Patch-time base dependency]<br><sub>Options: Original Firebase SHA-1</sub> |
| **Streak &amp; nudge silencer** | Unlocks Locket's built-in Notifications settings sheet, silences daily streak reminders and weekly Rollcall prompts live without muting friends' posts, and optionally hides streak UI counters. [Toggle in Settings: Live]<br><sub>Options: Silence daily streak reminders, Silence weekly Rollcall prompts, Hide streak counters in UI</sub> |
| **Unlimited captions** | Raises Moment caption line/character caps and displays full multi-line captions in History without 4-line truncation. [Toggle in Settings: Restart]<br><sub>Options: Max caption lines, Max multi-line characters, Max single-line characters, +1 more</sub> |
| **Unlock Catch Up deck** | Enables Locket's hidden swipeable Catch Up card stack on widget taps and exposes the Catch-Up Preview row in Settings. [Toggle in Settings: Restart]<br><sub>Options: Always open Catch Up on widget tap</sub> |
| **Unlock Gold** | Unlocks client-side Locket Gold features, preserves custom Gold app icons/widget frames/camera themes across launches, and unlocks the seasonal Year of the Horse app icon. [Toggle in Settings: Restart] |
| **Unlock QR code &amp; scanner** | Enables Locket's hidden 3D gyroscope QR profile card and in-app camera QR friend scanner. [Toggle in Settings: Restart] |
| **Unlock all caption overlays** | Unlocks Music, Weather, Location, Review, Streak, and all time-locked decorative camera overlays 24/7. [Toggle in Settings: Restart] |
| **Unmirror front camera** | Horizontally flips front-camera selfies so preview and uploaded photos match what you see. [Toggle in Settings: Restart (defaults OFF)] |
| **Unsend &amp; delete** | Unlocks Group Chat message unsend, removes the 24-hour DM unsend limit, and enables deleting any History moment. [Toggle in Settings: Restart]<br><sub>Options: Skip confirmation prompts</sub> |
| **Upload size debug** | Shows the exact photo/video file size as a toast and log entry right before Firebase Storage upload. [Toggle in Settings: Live, opt-in] |
| **Upload videos from camera roll** | Allows selecting and uploading videos from the device gallery alongside photos. [Patch-time only; requires Unlock Gold]<br><sub>Options: Max video file size (MiB)</sub> |
| **Video autoplay &amp; data saver** | Controls video moment autoplay (Always, Wi-Fi / unmetered only, or Tap to play), gates cellular video prefetching until tapped, and optionally starts videos muted with tap-to-unmute. [Toggle in Settings: Restart]<br><sub>Options: Video autoplay, Start videos muted</sub> |
| **Vietnamese viral caption pack** | Adds 12 Vietnamese Gen Z gradient caption cards (🇻🇳 Trend VN) and optional custom gradient caption cards to Locket's caption picker alongside Extra caption presets. [Toggle in Settings: Restart]<br><sub>Options: Custom gradient captions (optional)</sub> |
| **Volume zoom &amp; self-timer** | Repurposes volume keys on the camera screen to step zoom stops or zoom smoothly ±0.5x (or restore stock shutter / system volume), and adds a live customizable 1–60 s photo &amp; video self-timer with viewfinder countdown HUD. [Toggle in Settings: Live]<br><sub>Options: Default volume rocker action, Default camera self-timer (seconds), Show viewfinder timer button</sub> |
| **Widget refresh control** | Customize the home-screen widget background refresh interval (0 = Manual only, 1-14 min AlarmManager, 15-720 min WorkManager) with live rescheduling. [Toggle in Settings: Live]<br><sub>Options: Widget refresh interval (minutes), Stealth widget open</sub> |
| **iOS-smooth History &amp; archive boost** | Unlocks 5,000-moment local archive (90d cache), 3x faster History pagination, 7-day friend profile cache, 24x parallel CDN downloads (OkHttp), 768 MiB Glide disk cache, and silences App Check stalls for buttery iOS-like scrolling with 100+ friends. [Toggle in Settings: Restart] |

---

## Netflix (com.netflix.mediaclient)

<img src="https://publicmetadata.co.uk/com.netflix.mediaclient" width="48" height="48" alt="">

**Supported versions:** `9.95.0 build 3 74918` `9.94.0 build 2 74816` `9.93.0 build 8 74808` `9.92.0 build 9 74772`

| Patch | Details |
|---|---|
| **AMOLED dark theme** | Remaps dark gray backgrounds and Activity windows to pure #000000 AMOLED black dynamically. [Toggle in Settings: Live (recreate screen)]<br><sub>Options: Keep subtle elevated card contrast</sub> |
| **Auto-skip intros &amp; recaps** | Automatically taps Skip Intro and Skip Recap in Netflix's player. Individually toggleable in Netflix X0R Settings. [Toggle in Settings: Live]<br><sub>Options: Skip intros, Skip recaps</sub> |
| **Block telemetry &amp; analytics** | Strips Advertising ID / Install Referrer permissions, disables Firebase Analytics collection, and suppresses non-essential CL/Bugsnag telemetry uploads. [Toggle in Settings: Live]<br><sub>Options: Strip AD_ID &amp; Install Referrer permissions</sub> |
| **Bypass SSL pinning** | Trusts user-installed CA certificates via network_security_config and neutralizes OkHttp CertificatePinner / HostnameVerifier for HTTPS inspection proxies. [Patch-time opt-in] |
| **Bypass forced update** | Prevents Netflix from blocking playback or forcing an app upgrade via DeviceConfigData appMinVersion / maxAppLifeDays. [Toggle in Settings: Live] |
| **Bypass tamper protection** | Keeps a patched (re-signed) Netflix build from killing its own process after launch using bundled libnfkill.so. Non-root compatible and preserves Widevine L1. Required for all other Netflix patches. |
| **Custom app name** | Changes the Netflix launcher app name (default: Netflix X0R). [Patch-time]<br><sub>Options: App name</sub> |
| **Custom double-tap seek step** | Lets you customize double-tap forward/backward seek jump duration (5s, 10s, 15s, 20s, or 30s) live in Settings. [Toggle in Settings: Live]<br><sub>Options: Default double-tap seek step</sub> |
| **Custom hold-to-speedup rate** | Lets you customize Netflix's press-and-hold fast-forward speed (1.5x, 2.0x, 2.5x, or 3.0x) live in Settings. [Toggle in Settings: Live]<br><sub>Options: Default press-and-hold speed</sub> |
| **Disable autoplay** | Stops Netflix from auto-playing preview trailers while browsing and/or auto-advancing to the next episode. Each option is toggleable live in Settings. [Toggle in Settings: Live]<br><sub>Options: Stop preview autoplay, Stop next-episode autoplay</sub> |
| **Disable pause timeout** | Stops Netflix from closing the video player after several minutes of being paused, preserving your resume position. [Toggle in Settings: Live] |
| **Enable split-screen multi-window** | Sets android:resizeableActivity="true" on Netflix's application and player activities so split-screen and freeform windows work on all devices. [Patch-time] |
| **Hidden categories &amp; Surprise Me** | Bundles Netflix's 4,799+ secret genre codes with instant search, favorites, and a Surprise Me launcher activity accessible from Netflix X0R Settings. |
| **Hide device identifiers &amp; VPN** | Spoofs Settings.Secure android_id, hides VPN transport from NetworkCapabilities checks, and optionally reports Wi-Fi transport. [Toggle in Settings: Live]<br><sub>Options: Spoof Android ID, Hide VPN status, Spoof Wi-Fi connection</sub> |
| **Hide games rows** | Removes Netflix Games carousels and billboards from the Home feed. [Toggle in Settings: Live (pull-to-refresh)] |
| **Hide pause ads** | Prevents Netflix from presenting PauseAdsScreen and ModularPauseAdsScreen when playback is paused. [Toggle in Settings: Live] |
| **Keep playing in background** | Keeps Netflix playing when you leave the app or turn off the screen. [Toggle in Settings: Restart] |
| **Keep screen awake &amp; Sleep timer** | Applies FLAG_KEEP_SCREEN_ON during playback and connects the in-app Sleep Timer to PlayerActivity. [Toggle in Settings: Live] |
| **Keep screen brightness** | Stops Netflix from overriding your system screen brightness during playback. [Toggle in Settings: Live] |
| **Picture-in-Picture always on** | Keeps Picture-in-Picture available even when Netflix disables it for your device via server config. [Toggle in Settings: Live] |
| **Remove bottom navigation tabs** | Selectively hide Clips (Fast Laughs), New &amp; Hot (Up Next), Search, or My Netflix tabs from the bottom bar. [Toggle in Settings: Live (restart for bar redraw)]<br><sub>Options: Hide Clips / Fast Laughs tab, Hide New &amp; Hot / Up Next tab, Hide Search tab, +1 more</sub> |
| **Respect rotation lock** | Keeps the player on one side of landscape while auto-rotate is off instead of flipping upside down. [Toggle in Settings: Live] |
| **Settings menu** | Adds the bilingual (Vietnamese/English) 'Netflix X0R' settings hub via launcher shortcut and zaxor-netflix://settings with live toggles, Master Pause, Sleep Timer, Hidden Categories, JSON Backup, and Diagnostic Logs.<br><sub>Options: Default settings language</sub> |
| **Skip "Are you still watching?" prompt** | Automatically confirms Continue Watching when Netflix's binge-watching interrupter prompt appears. [Toggle in Settings: Live] |
| **Skip video ads** | Filters out pre-roll, mid-roll, and post-roll ad breaks from playback manifest models. [Toggle in Settings: Live] |

---

## Zalo (com.zing.zalo)

<img src="https://publicmetadata.co.uk/com.zing.zalo" width="48" height="48" alt="">

**Supported versions:** `26.12.01`

| Patch | Details |
|---|---|
| **AMOLED dark theme** | Use true-black backgrounds in Zalo's dark mode, with slightly lifted popups, sheets and chat bubbles, and a dimmed call screen that can be made true black in Zaxor Settings. |
| **Bug log** | Adds a Debugging section to Zaxor Settings with a local log, 1-tap feedback/bug reporting, and 1-tap log sharing. Errors, crashes and ANRs are always recorded and named by patch.<br><sub>Options: Feedback gateway URL</sub> |
| **Bypass Drive Contacts permission** | Allows Google Drive backup and restore account selection without requiring the Contacts permission. |
| **Bypass conversation protection** | Unblock screenshots, screen recording, forwarding, copying and saving media in protected conversations when enabled in Zaxor Settings. |
| **Call recording** | Adds a record button to the Zalo call screen for 1-1 and group calls, with options to auto-record voice, video and/or group calls and to auto-send each 1-1 recording to the other person. Voice recordings are saved as m4a (AAC) or ogg (Opus) in Music/ZaloRecordings; video calls (1-1, and group calls while a camera is on) can be recorded with picture as mp4 in Movies/ZaloRecordings. A popup shows how each recording is processed, saved and sent; it can be hidden into a chip and reopened. |
| **Change Photos picker package** | Redirects Zalo's built-in Google Photos media picker and provider checks to a patched Google Photos package (e.g. Morphe Photos) and adds it to AndroidManifest &lt;queries&gt;.<br><sub>Options: Photos package name</sub> |
| **Chat File Keeper** | Experimental: this patch is still being tested and may not work correctly yet. Backs up chat photos, videos, voice messages and files, encrypted, to your own S3 server and shows them again in the chat after Zalo deletes them from its servers. Set up in Zaxor Settings. |
| **Chat avatar comet** | Draws a customizable animated glowing comet border around avatars in chats and the conversation list. |
| **Chat heads instead of Android bubbles** | Use Zalo's overlay chat heads rather than native Android bubbles on Android 11 and newer. |
| **Chat reaction picker** | Allow the enabled chat reaction UI without a matching subscription package. |
| **Clone package** | Install an ARM64 Zalo clone alongside the original with a custom package and app name. Separate accounts are required.<br><sub>Options: Clone package name, Clone app name</sub> |
| **Configurable backup interval** | Lets you customize Zalo's automatic Drive backup interval (default 24h, or 1 / 3 / 6 / 12 hours) live in Zaxor Settings. |
| **Confirm before call** | Shows a native confirmation dialog before placing voice, video, or group calls from the chat header, toggleable in Zaxor Settings. |
| **Confirm before sending stickers** | Opt-in double-tap protection in Zaxor Settings to prevent accidentally sending stickers on a single tap. |
| **Conversation glass menu** | Applies the live Liquid Glass lens to the conversation long-press context menu when Liquid Glass is enabled. |
| **Custom accent color** | Choose Zalo's accent color and light header gradient in Zaxor Settings (Android 11+). Buttons, links, tabs, checkmarks and the header follow it, with white or black text picked for contrast. Applied after restarting Zalo. |
| **Custom app icon** | Adds launcher icon presets (Original, Nature, Glitch, Pixel, and an optional Custom icon from your own images) that can be switched in Zaxor Settings. The splash screen and Zalo notifications follow the selected icon. When a Custom icon is supplied, App info shows it regardless of the selected preset.<br><sub>Options: Custom icon: foreground, Custom icon: monochrome, Custom icon: notification, +2 more</sub> |
| **Custom font** | Choose a font in Zaxor Settings for Zalo's text, chat messages, info card, options, and contacts. |
| **Custom sounds** | Choose custom notification and incoming-call sounds in Zaxor Settings. |
| **Customize navigation tabs** | Hide and reorder the tabs of Zalo's main navigation bar in Zaxor Settings. The first tab opens when Zalo starts. |
| **Disable sponsored and offline ads** | Disables Story sponsored ads, Community ads, and Adtima offline ad gates while keeping messages and calls untouched. |
| **Disable telemetry &amp; Ad ID** | Strips Google Advertising ID permissions, disables Firebase Crashlytics telemetry uploads, forces Adtima Limit Ad Tracking (LAT), and removes third-party AdMob/DFP/IMA ad networks. |
| **Drive backup via microG** | Enable Google Drive photo backup and use microG for Drive accounts and authentication. |
| **Enable stranger notifications** | Adds an opt-in switch in Zaxor Settings to allow out-of-app notifications for Stranger Box messages. |
| **Exact message timestamps** | Opt-in toggle in Zaxor Settings to show exact seconds (HH:mm:ss) on chat message timestamps. |
| **Filter promo notifications** | Filters Timeline, Stories, and Zalo Video push notifications while keeping message, call, friend-request, and birthday notifications intact. Toggleable in Zaxor Settings. |
| **Fix video call volume** | Fixes very low incoming voice volume on video calls by re-applying the speaker route after the call connects. Only enable this if your video calls are too quiet on speaker. |
| **Force highest video quality** | Prefer 1080p, 8 Mbps, 60 fps when compressing outgoing videos instead of Zalo's lower defaults, toggleable in Zaxor Settings. |
| **Hide Business Box in Messages** | Hide the Business Box row in Messages when enabled in Zaxor Settings. |
| **Hide Media Box in Messages** | Hide the Media Box row in Messages when enabled in Zaxor Settings. |
| **Hide OA accounts in Messages** | Hide OA accounts in Messages and/or mute their notifications. Both options are configurable in Zaxor Settings. |
| **Hide Zalo Video ads** | Stop Zalo Video from loading sponsored videos, overlay, comment and outstream ads when enabled in Zaxor Settings. |
| **Hide Zalo update prompts** | Suppresses Zalo's native in-app update reminders, red warning badges, and Play Core update prompts, toggleable in Zaxor Settings. |
| **Hide ads in Messages** | Hide Z Instant Ads rows in Zalo's Messages page when enabled in Zaxor Settings. |
| **Hide call ended toast** | Suppresses the toast popup when the other party ends a call, toggleable in Zaxor Settings. |
| **Hide delivery receipts** | Suppress outgoing message delivery ACKs when enabled in Zaxor Settings. |
| **Hide feed ads** | Remove sponsored and advertising items from Zalo's user feed when enabled in Zaxor Settings. |
| **Hide friend suggestions in Messages** | Opt-in toggle in Zaxor Settings to hide "People you may know" friend suggestion cards from the Messages tab. |
| **Hide read receipts** | Keep outgoing read receipts private while retaining delivery ACKs when enabled in Zaxor Settings. Adds a Mark as read button to the chat toolbar for sending a read receipt on demand; the button can be hidden in Zaxor Settings. |
| **Hide sticker suggestions** | Opt-in toggle in Zaxor Settings to disable floating sticker auto-suggestion popups while typing in chats and feed. |
| **Hide story views** | Watch others' Zalo Stories anonymously without sending seen/view reports, toggleable in Zaxor Settings. |
| **Hide text typing** | Hide outgoing text typing and voice recording indicators in direct and group chats when enabled in Zaxor Settings. |
| **Hide video section in Timeline** | Opt-in toggle in Zaxor Settings to hide injected video and Zalo Video cards in the Timeline feed. |
| **Hide zStyle and zBusiness** | Hides the promotional zStyle conversation in Messages and zBusiness/zStyle banners in the Personal tab, toggleable in Zaxor Settings. |
| **Inbox filter chips** | Adds a quick horizontal filter bar (All, Unread, Direct, Groups, Strangers, OA) at the top of the Messages tab, toggleable in Zaxor Settings. |
| **Keep expired media accessible** | Prevents Zalo from marking old chat files and media as expired when still locally or remotely readable. |
| **Keep recalled messages** | Keep received messages and locally available photos after another user recalls them, when enabled in Zaxor Settings. |
| **Keep screen on in chat** | Opt-in toggle in Zaxor Settings to keep the display awake while viewing a chat conversation. |
| **Liquid glass navigation bar** | Turn the main-screen tab bar into a floating glass pill that content scrolls behind. Can be switched off in Zaxor Settings. |
| **Mark as read from notifications** | Adds Mark as read to chat, reaction, message error and missed Zalo call notifications, and Mark all as read when two or more conversations have notifications. Read receipts follow the Hide read receipts setting. |
| **Message input lines** | Adds a setting to change how many lines the chat message input shows before scrolling. |
| **Message shield** | Opt-in anti-snooping privacy blur for the Messages list and chat conversations with a 1-tap floating toggle button. |
| **Mute @All notifications** | Block @All and forced notifications in muted group chats. Configurable in Zaxor Settings and per group in the group options. |
| **Native signature fix** | Allow Zalo 26.12.01 ARM64 to start after patching and re-signing. ARMv7 is not supported. |
| **Notification history** | Opt-in local notification log (up to 500 entries per account) with search, category filters, copy, and JSON export in Zaxor Settings. |
| **Open links in external browser** | Applies Zalo's "Mở bằng trình duyệt web" choice (Settings &gt; Privacy &gt; Chọn cách mở link) to all links, including link-preview video cards, feed and comment links, group board/My Cloud links and scanned QR links. Zalo's own links (zalo.me) still open in Zalo. You must select "Mở bằng trình duyệt web" in that setting; with the default "Mở bằng Zalo" nothing changes. |
| **Passcode relock grace** | Adds 5, 10 and 30 minute options to Zalo's passcode lock timeout, plus a "When app closes or screen turns off" option that keeps Zalo unlocked while you switch apps and locks it when the screen turns off or Zalo is closed. |
| **Read-only chats** | Long-press a conversation in the Messages list to lock it read-only, preventing accidental messages, reactions, or calls. |
| **Remove media backup age limit** | Overrides BACKUP_MEDIA_LIMIT_TIME_DAY readers to 0 so Zalo backs up older media without an age cutoff. |
| **Rich text formatting** | Adds a formatting toolbar (Aa) to the message composer and sends bold, italic, underline, strikethrough, size, color, lists and indent as rich text that the Zalo app and Zalo Web display. Copying a formatted message or composer text and pasting it into the composer keeps the formatting. Toggle in Zaxor Settings. |
| **Save media** | Adds Save to Gallery for profile avatar, profile cover, Story, Zalo Video, feed videos, and post videos and photos. |
| **Search recent contacts grid** | Shows up to 10 recent searched contacts in a 5x2 grid inside Global Search V3, toggleable in Zaxor Settings. |
| **Send photos in original quality** | Unlocks Zalo's native original-photo quality option and selects it by default while preserving its normal quality picker, toggleable in Zaxor Settings. |
| **Unlimited quick messages** | Remove the client-side limit on the number of quick messages, ignoring the server-provided cap. |
| **View online status privately** | Hide your activity and show confirmed current-online status in the individual chat header when available. |

---
