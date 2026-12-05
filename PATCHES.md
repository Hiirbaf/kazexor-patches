# Patches

> Generated from `patches-list.json` — **v1.0.3** (`main`) · **154 patches** across **3 apps** · back to [README](README.md)

---

## ChatGPT (com.openai.chatgpt)

<img src="https://publicmetadata.co.uk/com.openai.chatgpt" width="48" height="48" alt="">

**Supported versions:** `1.2026.335` `1.2026.328`

| Patch | Details |
|---|---|
| **AMOLED dark theme** | Remaps ChatGPT's Jetpack Compose dark theme palette, XML night colors, Activity window background, status/navigation bars, and View dark fills to Pure Black (#000000), Midnight Navy, or Obsidian while leaving Light mode untouched. [Toggle in Settings: Restart, opt-in]<br><sub>Options: AMOLED dark theme preset, Keep elevated cards slightly lifted (#0E0E0E)</sub> |
| **Biometric / PIN app lock** | Locks ChatGPT with Android's standard Fingerprint, Face, PIN, or Pattern screen lock on launch and resume after a configurable timeout. 100% non-root. [Toggle in Settings: Live, default OFF]<br><sub>Options: Default re-lock timeout</sub> |
| **Block in-app update &amp; review prompts** | Prevents Google Play Core in-app update nags and automatic store review popups (including R8-obfuscated Play Core calls) so your patched ChatGPT version stays undisturbed. [Toggle in Settings: Live] |
| **Bypass SSL pinning** | Trusts user-installed CA certificates via network_security_config (preserving TLS hostname verification) and neutralizes OkHttp CertificatePinner for HTTPS debugging proxies (mitmproxy, Charles, HTTP Toolkit). [Patch-time opt-in] |
| **Clean tracking URLs** | Automatically strips utm_source=chatgpt.com, utm_*, fbclid, gclid, and referral tracking parameters from every link opened or copied from ChatGPT. [Toggle in Settings: Live] |
| **Clone package** | Changes ChatGPT's package ID, provider authorities, custom permissions, and launcher label so you can install patched ChatGPT side-by-side with the stock app. [Patch-time opt-in]<br><sub>Options: Clone package name, Clone launcher app name</sub> |
| **Copy answers as plain text** | Copies ChatGPT responses as clean plain text (no ** stars, # headings, or private citation tokens) while preserving code blocks, or keeps Markdown with citations stripped. [Toggle in Settings: Live, default OFF]<br><sub>Options: Default copy sanitizer mode</sub> |
| **Custom app name** | Changes ChatGPT's home-screen launcher name (for example 'ChatGPT X0R') without modifying the package ID. [Patch-time opt-in]<br><sub>Options: Launcher app name</sub> |
| **Custom font** | Replaces ChatGPT's Compose, Design System, Valdi, and Spaces UI fonts with your own TTF/OTF font (supports variable weights and OpenType features). [Toggle in Settings: Restart, opt-in]<br><sub>Options: Custom UI font (.ttf / .otf), OpenType font feature settings</sub> |
| **Custom monospace font** | Replaces ChatGPT's code-block and inline monospace fonts across Compose, Valdi, direct Typeface.MONOSPACE spans, and Spaces previews. [Toggle in Settings: Restart, opt-in]<br><sub>Options: Custom monospace font (.ttf / .otf)</sub> |
| **Developer settings &amp; Feature Flag Explorer** | Unlocks ChatGPT's hidden Debug / Developer Settings &amp; Experiment Overrides menu in Settings and powers the live Statsig Feature Flag Explorer with local client-side boolean overrides. [Toggle in Settings: Live / Restart, default OFF] |
| **Disable haptic feedback &amp; SafeVibrator** | Silences continuous vibration while ChatGPT streams responses and wraps all 14 android.os.Vibrator calls with crash-proof SafeVibrator guards for tablets and custom ROMs. [Toggle in Settings: Live, default OFF] |
| **Double-tap Back to exit** | Requires pressing Back twice within 2 seconds on the root screen before closing ChatGPT to prevent accidental exits. [Toggle in Settings: Live, default OFF] |
| **Export chats (MD / HTML / JSON / TXT &amp; Bulk)** | Adds 'Export chat' to every conversation's ⋮ menu supporting Markdown, print-ready HTML, JSON, and Plain Text, plus offline Local Chat Search and Bulk Backup in Zaxor ChatGPT Settings. [Toggle in Settings: Live]<br><sub>Options: Default export format, Open Share sheet after export</sub> |
| **Force high refresh rate (120Hz+)** | Requests the display's maximum supported refresh rate mode (90Hz / 120Hz / 144Hz) on ChatGPT's window for silky-smooth scrolling without root. [Toggle in Settings: Live, default OFF] |
| **GmsCore support** | Routes Google Play services and FCM push notifications through MicroG-RE (app.revanced.android.gms) with automatic X-Android-Cert spoofing and legacy Credential Manager routing. Use email/password login if Play Integrity blocks Google sign-in. [Patch-time opt-in]<br><sub>Options: Original signature SHA-1 (optional)</sub> |
| **Hide UI clutter &amp; tooltips** | Hides non-essential disclaimer banners, inline ad surveys, beacon/onboarding banners, promo cards, and preview branding using verified Compose SentryTags. [Toggle in Settings: Live, default OFF] |
| **Hide ads** | Hides sponsored ad cards below answers, horizontal ad carousels, and sponsored search overlays on the Free and Go plans without altering responses. [Toggle in Settings: Live] |
| **Hide chat &amp; legal disclaimers** | Hides repetitive bottom and inline disclaimer notices (AI mistakes, memory, finance, regulated disclaimers) for a cleaner reading flow. [Toggle in Settings: Live, default OFF] |
| **Hide follow-up suggestions** | Hides suggested next questions below answers, writing-block follow-ups, and the floating follow-up button. [Toggle in Settings: Live, default OFF] |
| **Hide sidebar extra sections** | Hides secondary and promotional sidebar items (GPTs, plugins, sites, voice placeholders, rooms) to keep your navigation drawer focused strictly on chats. [Toggle in Settings: Live, default OFF] |
| **Hide starter prompts** | Hides suggested starter prompt chips and empty-state suggestion cards on the New Chat screen for a clean minimal canvas. [Toggle in Settings: Live, default OFF] |
| **Hide upgrade prompts** | Hides Try Plus/Go trial sheets, upgrade banners, referral invite sheets, and the Upgrade row in Settings. [Toggle in Settings: Live] |
| **Immersive fullscreen mode** | Hides status and navigation bars via standard Android WindowInsetsController for maximum reading space; swipe from any edge to temporarily reveal bars. [Toggle in Settings: Live, default OFF] |
| **In-app font scale** | Scales ChatGPT's text size independently of system settings (80% – 140%) via MainActivity.attachBaseContext. [Toggle in Settings: Restart, default OFF]<br><sub>Options: Default font scale (%)</sub> |
| **Keep screen awake** | Applies FLAG_KEEP_SCREEN_ON while ChatGPT is open so your display never dims during Deep Research, long code generations, or Voice Mode. [Toggle in Settings: Live, default OFF] |
| **Lower minSdkVersion (Android 10/11)** | Lowers ChatGPT's AndroidManifest.xml minSdkVersion from API 32 (Android 12L) to API 30 (Android 11) or API 29 (Android 10) for older devices. [Patch-time opt-in]<br><sub>Options: Target minSdkVersion</sub> |
| **Open links in external browser** | Opens web citations and links directly in your system default browser instead of ChatGPT's in-app Custom Tab. [Toggle in Settings: Live, default OFF] |
| **Prompt library &amp; quick templates** | Adds a curated bilingual (Vietnamese/English) Pro Prompt Library plus unlimited personal custom prompt templates with 1-tap copy inside Zaxor ChatGPT Settings. [Toggle in Settings: Live] |
| **Remove location, contacts &amp; phone permissions** | Strips location, contacts, phone-state, and SMS permissions from AndroidManifest.xml while preserving chat, files, voice framework, and push notifications. [Patch-time opt-in] |
| **Remove microphone &amp; camera permissions** | Removes RECORD_AUDIO, CAMERA, FOREGROUND_SERVICE_MICROPHONE, and camera/mic uses-feature entries from AndroidManifest.xml so OS access cannot be granted. Voice Mode and in-app camera capture will be disabled; file picker &amp; notifications keep working. [Patch-time opt-in] |
| **Remove telemetry &amp; trackers** | Blocks Sentry crash/replay, Datadog RUM, Segment, Bitdrift session replay, OpenAI CES event endpoints, Valdi analytics, and AD_ID/install-referrer permissions without affecting chats, login, or push notifications. [Toggle in Settings: Live] |
| **Screen capture protection** | Adds a live FLAG_SECURE privacy shield to hide sensitive ChatGPT conversations from screenshots, screen recording, and the Recent Apps switcher (or explicitly allow capture). [Toggle in Settings: Live, default OFF]<br><sub>Options: Default screen capture mode</sub> |
| **Screen orientation control** | Allows full auto-rotation, portrait lock, or landscape lock across ChatGPT screens and overrides app-forced orientation locks live. [Toggle in Settings: Live, default OFF]<br><sub>Options: Default orientation mode</sub> |
| **Settings menu** | Adds a bilingual (Vietnamese/English) 'ChatGPT X0R' settings hub right inside ChatGPT Settings with live toggles, Master Pause, Prompt Library, Local Chat Search, Bulk Export, and JSON Backup.<br><sub>Options: Default settings language</sub> |
| **Spoof app signature** | Proxies PackageInfo.CREATOR at startup so in-app PackageManager certificate checks see OpenAI's original signing certificate after Morphe re-signs the APK. Does not bypass server-side Play Integrity hardware attestation. [Patch-time opt-in]<br><sub>Options: Certificate Base64 override (optional)</sub> |
| **Spoof install source** | Reports Google Play Store (com.android.vending) as ChatGPT's install source across PackageManager/InstallSourceInfo DEX call sites and ActivityThread.sPackageManager. [Patch-time opt-in]<br><sub>Options: Store package to impersonate</sub> |
| **Spoof region &amp; locale** | Overrides Locale, LocaleList, TelephonyManager SIM/network country &amp; carrier, and optional TimeZone reported inside ChatGPT. Change country/timezone anytime in ChatGPT X0R Settings. [Toggle in Settings: Restart, default OFF]<br><sub>Options: Default spoofed country (ISO 2-letter), Keep system UI language, Default spoofed timezone (optional)</sub> |
| **Temporary chats by default** | Starts every new ChatGPT conversation in Temporary Chat mode so chats are not saved to history or used for model training. [Toggle in Settings: Live, default OFF] |
| **Voice media speaker routing** | Routes ChatGPT Voice Mode audio to the normal full-volume media speaker instead of the quiet VoIP call stream, with automatic Bluetooth/wired headphone detection. [Toggle in Settings: Live, default OFF]<br><sub>Options: Respect Bluetooth &amp; wired headphones</sub> |

---

## Locket Widget (com.locket.Locket)

<img src="https://publicmetadata.co.uk/com.locket.Locket" width="48" height="48" alt="">

**Supported versions:** `1.247.3` `1.247.1`

| Patch | Details |
|---|---|
| **Account export &amp; copy link** | Unlocks Account Data Export in Privacy settings and 1-tap Copy Profile Link in the Invite sheet. [Toggle in Settings: Restart] |
| **Anti-unsend (keep retracted messages)** | Keeps DM and Group Chat messages visible when the other person unsends them, with persistent 1-on-1 DM storage across restarts, configurable auto-delete interval, and optional [unsent] badge. [Toggle in Settings: Restart]<br><sub>Options: 1-on-1 DM persistence mode, Auto-delete kept messages (hours), Mark kept messages as [unsent]</sub> |
| **Bypass SSL pinning** | Trusts user-installed CA certificates and disables OkHttp certificate pinning and hostname checks for HTTPS proxy inspection. [Patch-time opt-in] |
| **Bypass forced updates** | Prevents forced update dialogs, Google Play in-app update flows, and automatic review prompts. [Toggle in Settings: Live (native Play update flow)] |
| **Camera brightness boost** | Adds a 1-tap max screen brightness boost (selfie fill-light / QR helper) in Settings and the camera viewfinder drawer. [Toggle in Settings: Live, default OFF] |
| **Camera grid overlay** | Draws a live composition grid (Rule of Thirds, 4x4, Golden Ratio, or Crosshair) and a quick toggle button on the viewfinder without appearing in captured photos. [Toggle in Settings: Live, default OFF]<br><sub>Options: Default grid layout, Default grid opacity (%), Show viewfinder quick toggle button</sub> |
| **Camera orientation rotation** | Unlocks automatic camera control rotation and orientation handling when holding the phone sideways. [Toggle in Settings: Restart] |
| **Camera roll home preview** | Unlocks the live thumbnail preview of your latest Camera Roll photo on Locket's home camera screen. [Toggle in Settings: Restart] |
| **Chat ghost mode** | Suppresses read receipts in 1-on-1 DMs and Group Chats (while clearing local badges) and adds a manual mark-as-read eye icon in chat headers. [Toggle in Settings: Restart (defaults OFF)] |
| **Custom app name** | Changes Locket's home-screen launcher name (for example 'Zaxor Locket' or 'Locket Gold') without changing the package ID. [Patch-time opt-in]<br><sub>Options: Launcher app name</sub> |
| **Custom quick reactions** | Replaces the Moment quick-reaction bar with your own custom emojis. [Toggle in Settings: Restart (defaults OFF)]<br><sub>Options: Quick-reaction emojis, Pin exact emoji order</sub> |
| **Default back camera** | Starts the main camera on the back lens instead of the front selfie camera. [Toggle in Settings: Restart] |
| **Disable haptic feedback** | Disables vibration and haptic feedback across camera, tabs, and buttons. [Toggle in Settings: Restart (defaults OFF)] |
| **Disable tracking and analytics** | Disables AppsFlyer, Amplitude, Sentry crash/tracing, Firebase Analytics/Performance/Crashlytics/Sessions, and native telemetry. [Toggle in Settings: Live (native dispatchers &amp; Promise hooks; manifest flags stay disabled)] |
| **Exact timestamps** | Replaces fuzzy relative dates (2h, 3d, just now) with compact exact clock times &amp; dates across History, Catch Up, and chat. [Toggle in Settings: Restart]<br><sub>Options: 24-hour clock, Always show chat timestamps</sub> |
| **Extended zoom tap stops** | Customize the camera zoom pill stop cycle (e.g. 0.5x / 1x / 3x or 0.5x / 1x / 2x / 3x) with live presets &amp; custom lists, safely clamped to each lens's hardware range. [Toggle in Settings: Restart]<br><sub>Options: Default zoom tap stops</sub> |
| **Extra caption presets** | Adds 8 decorative emoji &amp; gradient caption cards (Fit check, Coffee run, On my way, Weekend, Good vibes, Photo dump, Sunset, Late night) to the caption picker. [Patch-time only] |
| **Faster camera shutter** | Uses fast preview snapshots on Android 14+ (API 34+) instead of full-capture takePhoto. Trades HDR/low-light quality for shutter speed. [Toggle in Settings: Restart] |
| **Fix Weather &amp; Location overlays** | Restores live Weather (MET Norway / wttr.in / Open-Meteo failover) and Location search (OpenStreetMap Photon / Nominatim) overlays broken by App Check on re-signed APKs. [Toggle in Settings: Live] |
| **Fix reactions in History** | Includes from_memory: true in History reaction requests so reactions register on the server. [Patch-time only] |
| **FlashList fast gallery** | Enables Locket's high-performance FlashList gallery grid recycler for smoother 120Hz scrolling in History. [Toggle in Settings: Restart] |
| **Force-silent shutter** | Forces the camera shutter completely silent even when Remote Config sets shutterSound="on" or on JP/KR regional defaults, without affecting capture callbacks. [Toggle in Settings: Live] |
| **Frosted background blur** | Enables Locket's frosted glass background blur across navigation bars, reply bars, and sheets. [Toggle in Settings: Restart] |
| **Full-res avatar viewer &amp; save** | Long-press any profile avatar in chats, headers, or friend lists to preview it in full resolution and save it to Pictures/Locket. [Toggle in Settings: Live] |
| **Ghost mode** | Prevents Locket from marking viewed History moments as seen and adds a manual mark-as-viewed eye icon on friend moments. [Toggle in Settings: Restart (defaults OFF)] |
| **Hide History friend suggestions** | Removes injected friend-suggestion cards from the History feed and dismisses nagging QR &amp; username discovery tooltips. [Toggle in Settings: Restart] |
| **Hide Rollcall banners** | Hides intrusive Rollcall promotional banners on the Home camera and Profile screens without breaking friends' Rollcall posts. [Toggle in Settings: Restart] |
| **Hide upgrade and invite prompts** | Hides Gold subscription banners, feature discovery popups, settings upsells, and rewarded referral prompts. [Toggle in Settings: Restart] |
| **High-quality media** | Uploads high-quality photos (92% WebP/JPEG, 1440px+), unlocks 1080p extended camera video recording, and loads full-res photos in History. [Toggle in Settings: Restart]<br><sub>Options: Photo upload size (px), Photo upload quality (%), Camera video resolution (px), +1 more</sub> |
| **Keep screen awake** | Prevents the screen from dimming or sleeping while Locket is open (ideal for framing shots, self-timers, or reading History). [Toggle in Settings: Live, default OFF] |
| **Locket Gold ring &amp; badge** | Shows the client-side Locket Gold avatar ring and self-only Gold heart badge locally. [Toggle in Settings: Restart (badge defaults OFF)] |
| **Long-press copy captions** | Long-press any moment caption to copy it to your clipboard, and enables copying captions on Group Chat moments from the chat menu. [Toggle in Settings: Live] |
| **Lossless square video passthrough** | Skips Media3 video re-encoding and stream-copies directly when a video already matches target square dimensions and upload size limit. [Toggle in Settings: Live] |
| **Microphone toggle** | Adds a live microphone mute/unmute toggle in the camera viewfinder drawer and Settings to record videos with or without sound, and auto-requests RECORD_AUDIO permission. [Toggle in Settings: Live] |
| **Prevent double shutter firing** | Prevents duplicate full-photo shutter fallback on snapshot errors unless the camera preview truly had no frame ready. [Toggle in Settings: Restart] |
| **Remote Config explorer** | Adds an in-app Firebase Remote Config browser &amp; typed override editor inside Locket Patches Settings (live for native getters, restart for JS). [Toggle in Settings: Live] |
| **Remove ads** | Disables history feed ads, ad reporting, client-side ad eligibility gates, and Nimbus ad SDK startup. [Toggle in Settings: Restart] |
| **Remove share watermarks** | Strips Locket overlay watermarks from shared History and Moment images while preserving normal saving and scaling. [Toggle in Settings: Live] |
| **Save &amp; share any moment** | Unlocks History sharing on restricted/celebrity accounts, exports raw video Memories as MP4, and removes Rewind watermarks. [Toggle in Settings: Restart] |
| **Screenshot &amp; recording privacy** | Blocks Android 14+ screenshot detection callbacks, strips FLAG_SECURE restrictions, and disables Sentry UI screenshot capture. [Toggle in Settings: Live] |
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
| **Volume zoom &amp; self-timer** | Repurposes volume keys on the camera screen to step zoom stops or zoom smoothly ±0.5x (or restore stock shutter / system volume), and adds a live customizable 1–60 s photo &amp; video self-timer with viewfinder countdown HUD. [Toggle in Settings: Live]<br><sub>Options: Default volume rocker action, Default camera self-timer (seconds), Show viewfinder timer button</sub> |
| **Widget refresh control** | Customize the home-screen widget background refresh interval (0 = Manual only, 1-14 min AlarmManager, 15-720 min WorkManager) with live rescheduling. [Toggle in Settings: Live]<br><sub>Options: Widget refresh interval (minutes), Stealth widget open</sub> |
| **iOS-smooth History &amp; archive boost** | Unlocks 5,000-moment local archive (90d cache), 3x faster History pagination, 7-day friend profile cache, 24x parallel CDN downloads (OkHttp), 768 MiB Glide disk cache, and silences App Check stalls for buttery iOS-like scrolling with 100+ friends. [Toggle in Settings: Restart] |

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
| **Hide read receipts** | Keep outgoing read receipts private while retaining delivery ACKs when enabled in Zaxor Settings. Adds a Mark as read button to the chat toolbar for sending a read receipt on demand; the button can be hidden in Zaxor Settings. |
| **Hide story views** | Watch others' Zalo Stories anonymously without sending seen/view reports, toggleable in Zaxor Settings. |
| **Hide text typing** | Hide outgoing text typing in direct and group chats when enabled in Zaxor Settings. |
| **Hide zStyle and zBusiness** | Hides the promotional zStyle conversation in Messages and zBusiness/zStyle banners in the Personal tab, toggleable in Zaxor Settings. |
| **Inbox filter chips** | Adds a quick horizontal filter bar (All, Unread, Direct, Groups, Strangers, OA) at the top of the Messages tab, toggleable in Zaxor Settings. |
| **Keep expired media accessible** | Prevents Zalo from marking old chat files and media as expired when still locally or remotely readable. |
| **Keep recalled messages** | Keep received messages and locally available photos after another user recalls them, when enabled in Zaxor Settings. |
| **Liquid glass navigation bar** | Turn the main-screen tab bar into a floating glass pill that content scrolls behind. Can be switched off in Zaxor Settings. |
| **Mark as read from notifications** | Adds Mark as read to chat, reaction, message error and missed Zalo call notifications, and Mark all as read when two or more conversations have notifications. Read receipts follow the Hide read receipts setting. |
| **Message input lines** | Adds a setting to change how many lines the chat message input shows before scrolling. |
| **Mute @All notifications** | Block @All and forced notifications in muted group chats. Configurable in Zaxor Settings and per group in the group options. |
| **Native signature fix** | Allow Zalo 26.12.01 ARM64 to start after patching and re-signing. ARMv7 is not supported. |
| **Open links in external browser** | Applies Zalo's "Mở bằng trình duyệt web" choice (Settings &gt; Privacy &gt; Chọn cách mở link) to all links, including link-preview video cards, feed and comment links, group board/My Cloud links and scanned QR links. Zalo's own links (zalo.me) still open in Zalo. You must select "Mở bằng trình duyệt web" in that setting; with the default "Mở bằng Zalo" nothing changes. |
| **Passcode relock grace** | Adds 5, 10 and 30 minute options to Zalo's passcode lock timeout, plus a "When app closes or screen turns off" option that keeps Zalo unlocked while you switch apps and locks it when the screen turns off or Zalo is closed. |
| **Read-only chats** | Long-press a conversation in the Messages list to lock it read-only, preventing accidental messages, reactions, or calls. |
| **Remove media backup age limit** | Overrides BACKUP_MEDIA_LIMIT_TIME_DAY readers to 0 so Zalo backs up older media without an age cutoff. |
| **Rich text formatting** | Adds a formatting toolbar (Aa) to the message composer and sends bold, italic, underline, strikethrough, size, color, lists and indent as rich text that the Zalo app and Zalo Web display. Copying a formatted message or composer text and pasting it into the composer keeps the formatting. Toggle in Zaxor Settings. |
| **Save media** | Adds Save to Gallery for profile avatar, profile cover, Story, Zalo Video, feed videos, and post videos and photos. |
| **Search recent contacts grid** | Shows up to 10 recent searched contacts in a 5x2 grid inside Global Search V3, toggleable in Zaxor Settings. |
| **Send photos in original quality** | Unlocks Zalo's native original-photo quality option and selects it by default while preserving its normal quality picker. |
| **Unlimited quick messages** | Remove the client-side limit on the number of quick messages, ignoring the server-provided cap. |
| **View online status privately** | Hide your activity and show confirmed current-online status in the individual chat header when available. |

---
