# Google Maps (`com.google.android.apps.maps`) — Complete 64-Patch Catalog

> **Target Version:** `26.47.00.1022347503` (`versionCode: 1068892333`, `minSdk: 29`)  
> **Total Public Patches:** **64** (**54 default-enabled**, **10 opt-in**)  
> **Non-Root Compatibility:** **64 / 64 (100% Non-Root; zero `su`/Magisk/Xposed/LSPosed required)**  
> **Strict Bytecode Validation:** Passed `morphe-cli --validate --verify-with-sdk` (73,649 classes across 14–15 DEX files) for both 54-patch default and 63-patch full opt-in builds.

---

## 1. Core Foundation, Package, Accounts & Privacy (11 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 1 | **Bypass Play Services checks** | Yes | Structural | Ungoogled / JohnInNL — allows re-signed & microG-free execution with Cronet fallback and Play Protect dialog suppression. |
| 2 | **Change package name** | Yes | Build-time (`app.zaxor.android.apps.maps`) | Side-by-side install alongside stock Google Maps. |
| 3 | **Change app name** | Yes | Build-time (`Zaxor Maps` + icon choice) | Custom launcher name and icon style on light/dark backgrounds. |
| 4 | **Customization screen** | Yes | Always available | Zaxor Bilingual Customization Hub (`VI/EN/Auto`) injected into Maps' Account Sheet with Live Search, Master Pause, JSON Backup/Restore, Reset & Live Diagnostics. |
| 5 | **Remove telemetry** | Yes | Structural | Blocks Firebase Installations check-ins, ad impression/click pings, logging, surveys, and federated learning (auto-adapts with microG-RE). |
| 6 | **Remove permissions** | Yes | Structural | Strips 11 invasive permissions (background location, activity recognition, contacts, mic, camera, `AD_ID`, etc.; auto-adapts with microG-RE). |
| 7 | **Remove sign-in prompts** | Yes | Structural | Removes first-launch "Make it your map", search "Tired of typing?", and account sheet sign-in clutter. |
| 8 | **Trim account menu** | Yes | Structural | Removes Timeline, Location sharing, Your data, and Help & feedback rows on ungoogled builds (auto-adapts with microG-RE). |
| 9 | **Add microG-RE support** | Opt-in | Build-time | Google account sign-in via microG-RE / ReVanced GmsCore (non-root side-by-side) with both `Status.startResolutionForResult` and AndroidX `ActivityResultRegistry` `IntentSender` crash guards. |
| 10 | **Add original microG support** | Opt-in | Build-time | Google account sign-in on signature-spoofing ROMs using original microG (mutually exclusive with microG-RE). |
| 11 | **Device certification fix** | Yes | Structural | Fangkampanat — suppresses `UncertifiedDeviceActivity` Play Protect lockout so Maps runs cleanly on uncertified devices, custom ROMs, Chinese firmware, and Android head units. |

---

## 2. Ad Blocking, Clutter & Privacy Utilities (5 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 11 | **Hide ads and clutter** | Yes | Yes (per-category + Master Pause) | Hides promoted pins & sponsored search rows (enhanced to filter BOTH protobuf oneof case `5` and case `10`), Gemini AI summaries, place-sheet business rows, Explore feed, and Explore/Contribute/You tabs. |
| 12 | **Account sheet cleanup** | Yes | Structural | Removes "More from this app" and preserves account sheet state returning from Settings/Customization. |
| 13 | **Hide screenshot share sheet** | Yes | Yes (+ Master Pause) | Bearinmind v2.10.4 — suppresses Maps' screenshot share sheet so Android scrolling screenshots work cleanly. |
| 14 | **Clean shared Maps links** | Yes | Yes (+ Master Pause) | **Zaxor Original** — strips `g_st`, `entry`, `coh`, `g_ep`, `utm_*`, `fbclid`, `gclid`, and tracking params from outgoing share intents. |
| 15 | **Proxy** | Yes | Yes (in Hub) | Routes all Maps HTTP & Cronet map-tile traffic through a user-configured HTTP proxy (e.g., Orbot `127.0.0.1:8118`) with fail-closed leak prevention. |

---

## 3. UI, Display, Themes & Ergonomics (10 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 16 | **Black theme** | Yes | Yes (+ Master Pause) | True-black AMOLED dark theme across menus, navigation cards, and draw-time surfaces. |
| 17 | **Light map** | Yes | Yes (+ Master Pause) | Keeps map canvas light while menus stay dark/AMOLED. |
| 18 | **120 refresh rate** | Yes | Yes (Off by default) | Lifts Maps' internal 60 Hz frame-rate cap on 90/120/144 Hz displays. |
| 19 | **Rectangle shapes** | Yes | Yes (+ Master Pause) | Squares rounded UI corners and circular navigation buttons. |
| 20 | **Map region** | Yes | Yes (Country picker) | Overrides map country naming & border rendering region. |
| 21 | **Blue pin** | Yes | Structural | Chromium-blue flat map pin across product logos and search icon. |
| 22 | **Legacy icon** | Yes | Structural | Restores pre-2025 flat multicolor Google Maps pin icon. |
| 23 | **Keep screen awake** | Yes | Yes (Off by default + Master Pause) | **Zaxor Original** — applies standard `FLAG_KEEP_SCREEN_ON` even while browsing outside active navigation. |
| 24 | **Disable UI haptics toggle** | Yes | Yes (Off by default + Master Pause) | **Zaxor Original** — suppresses UI haptic vibration feedback when enabled. |
| 25 | **Live GPS speed & compass HUD** | Yes | Yes (Off by default + Master Pause + km/h/mph) | **Zaxor Original** — draggable floating HUD (speed, bearing, altitude, accuracy, 1-tap clean coordinate/OSM copy) with zero system overlay permission needed. |

---

## 4. Turn-by-Turn Navigation, Voice & Media (14 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 26 | **Zoom controls in navigation** | Yes | Yes (+ Master Pause) | Adds `+`, `−`, and reset camera tiles during active turn-by-turn navigation. |
| 27 | **Show all map icons while navigating** | Yes | Yes (+ Master Pause) | Dan1el — retains POIs (gas, food, shops), Home/Work, saved places, and Find Hub pins during navigation. |
| 28 | **Navigation vehicle in all travel modes** | Yes | Yes (+ Master Pause) | Dan1el — displays 3D driving navatar in walking, cycling, two-wheeler, taxi, and transit modes. |
| 29 | **Review counts in navigation search** | Yes | Yes (+ Master Pause) | Bearinmind v2.10.4 (fixed for 26.47 `INVOKE_INTERFACE`) — displays review count alongside ratings in navigation search. |
| 30 | **Picture-in-picture toggle** | Yes | Yes (Default ON + Master Pause) | ShindouAris — toggleable live PiP suppression when leaving active navigation. |
| 31 | **Disable Live Update notification** | Yes | Yes (Off by default + Master Pause) | ShindouAris — opts out of Android 15/16 promoted Live Update chips while preserving standard ongoing navigation notifications. |
| 32 | **Elevate right navigation buttons** | Yes | Yes (Toggle + live dp height + Master Pause) | ShindouAris (fixed for 26.47 `Laogx;->a`) — elevates right-side portrait nav buttons above media/bottom sheets. |
| 33 | **Use the system voice for navigation** | Yes | Yes (Off by default + Master Pause) | JohnInNL + Zaxor `VoiceSynthesisRouter` — uses system TTS engine (Sherpa-ONNX, Samsung TTS, etc.) without colliding with ElevenLabs. |
| 34 | **ElevenLabs voice for navigation** | Yes | Yes (Off by default + Master Pause) | Fangkampanat + Zaxor `VoiceSynthesisRouter` — AI navigation voice with in-app config UI, voice favorites, model selector, and instant fallback to System TTS / Google voice. |
| 35 | **Any media app** | Yes | Structural | Bearinmind v2.10.4 — exposes every Android Auto-compatible media app (Poweramp, etc.) in Navigation Media Settings. |
| 36 | **Allow Morphe YouTube Music mini player** | Yes | Build-time (package option) | ShindouAris (hardened with scoped `<queries>`, zero `QUERY_ALL_PACKAGES`) — connects Maps' built-in YTM mini-player to modded YTM. |
| 37 | **Media panel can be closed** | Yes | Structural | Bearinmind v2.10.4 — keeps navigation media toggle accessible above controls and makes media app row scrollable. |
| 38 | **Follow playing media** | Opt-in | Yes (Notification Access) | Shows currently playing media from apps that refuse direct Maps integration (Pocket Casts, TIDAL, etc.). |
| 39 | **Power saving mode** | Yes | Yes (Pixel Power Saving options) | Ports Pixel's ultra-minimal black navigation power-saving screen to all Android devices with speedometer, idle auto-switch, and low-FPS options. |
| 40 | **Navigation audio channel & BYD routing** | Yes | Yes (5 channels + Master Pause) | Fangkampanat + Zaxor — automatically routes guidance to BYD DiLink stream `14` on BYD head units, and lets phone users pick Alarm / Notification / Voice Call / Stock channels to separate nav volume from music. |
| 41 | **Navigation TTS warmup & synthesized speech** | Yes | Yes (+ Master Pause) | Fangkampanat + Zaxor — pre-warms the active TTS engine once on launch so early prompts never drop, and prefers full spoken street names over canned clips while preserving canned fallback. |

---

## 5. Safety Cameras, Speeding & External Alerts (5 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 40 | **Speeding chime** | Yes | Yes (Off by default) | Plays Waze-style audio alert when exceeding speed limit. |
| 41 | **Speed cameras** | Yes | Yes (Off by default, radius selector) | Displays & alerts for fixed/red-light cameras from OpenStreetMap. |
| 42 | **Live mobile speed cameras (Blitzer.de)** | Yes | Yes (Off by default + Master Pause) | v1rtu0s — integrates live Blitzer.de/Atudo mobile radar alerts into Maps' camera overlay and chime system. |
| 43 | **Flock cameras** | Yes | Yes (Off by default) | Displays & chimes for Flock / ALPR cameras mapped by OpenStreetMap/DeFlock. |
| 44 | **Avoid Flock cameras** | Yes | Yes (Off by default) | Computes camera-free detours via BRouter when a route passes Flock cameras (drops detours >50% longer). |
| 45 | **Receive alerts from a third-party application** | Yes | Yes (Provider selector, Off by default) | JohnInNL — extendable road alert/speed/average-speed receiver supporting De-Waze, Flitsmeister, and bearinmind's Waze alert feed. |

---

## 6. Offline Maps, Local Saved Places & Location (4 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 46 | **Offline saved places** | Yes | Always available (`Local saved` row) | 100% on-device lists, notes, recent places, KML/Google Takeout `.zip` import/export, and local Timeline with GPX export. |
| 47 | **Better offline maps** | Yes | Yes (+ Master Pause) | Bearinmind v2.10.4 (fixed `v20` register bug) — removes area size cap, adds draggable selection edges/corners, multi-chunk splitting, and downloaded area visualization. |
| 48 | **Home and Work shortcuts** | Yes | Yes (+ Master Pause) | Selim Durmus — adds 1-tap Home & Work routing chips beside Maps' category carousel using Offline Saved Places. |
| 49 | **Label search suggestions** | Yes | Yes (+ Master Pause) | Selim Durmus — 100% on-device diacritic-insensitive matching of local Home, Work, labels, saved places, and recents at top of Maps search suggestions. |
| 50 | **Location provider toggle** | Yes | Yes (Android / microG-RE / Play Services) | Selects location backend cleanly and keeps Android network provider active indoors when fused providers are absent. |
| 51 | **Expand short Maps links** | Yes | Yes (+ Master Pause) | Fangkampanat + Zaxor — expands `https://maps.app.goo.gl/...` short links directly via a single validated HTTPS redirect hop without needing Play Services Firebase Dynamic Links. |

---

## 7. Android Auto, Automotive EV & Fun Extras (8 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 51 | **Native navigation for any Android Auto host** | Yes | Structural (`maps-car.mpe`) | JohnInNL — projects Maps' native car UI onto Google Android Auto and open community hosts (DriveDeck, Gearslip, MyCar, Flywheel, BetterAuto, AARE) with explicit scoped `<queries>`. |
| 52 | **Android Auto options** | Yes | Yes (Satellite, Startup Satellite, Keep Navatar) | Live-toggleable Android Auto visual preferences without re-patching. |
| 53 | **Android Auto travel modes & crash guard** | Yes | Yes (Any mode, Two-wheeler default, Crash guard) | Shuili1013 (rewritten structurally for 26.47) — unlocks motorcycle/two-wheeler routes on Android Auto + prevents re-signed `CarConnectionHandler` `SecurityException` crash. |
| 54 | **Android Auto template-only app** | Opt-in | Build-time | Shuili1013 — restricts AA manifest declaration strictly to navigation template mode for quirky head units. |
| 55 | **Find Hub people on Android Auto** | Opt-in | Build-time (pin size option) | Dan1el — displays Find Hub shared-location friends as high-res photo pins on Android Auto (for signed-in/microG builds). |
| 56 | **BYD EV battery & range on navigation card** | Opt-in | Yes (+ Master Pause) | Fangkampanat / Kennyric — appends live BYD EV battery % & remaining km from `byd-open-remote` to the navigation card. |
| 57 | **Ditto 3D navigation vehicle** | Opt-in | In-app 3D vehicle picker | Dan1el — adds animated Ditto to Maps' 3D navigation vehicle selector. |
| 58 | **Pokémon GO auto-catcher stats** | Opt-in | Yes (Notification Access) | Dan1el — draggable compact card showing catches, spins, and runaways from Pokémon GO auto-catchers. |
| 59 | **BYD dead-reckoning motion sensors** | Opt-in | Yes (+ Master Pause) | Fangkampanat — bridges BYD DiLink 3's fixed `smi230` car IMU into Maps' inertial dead-reckoning stage with automatic quarter-turn axis calibration (auto-inactive on phones). |
| 60 | **EV arrival battery icon** | Opt-in | Yes (+ Master Pause) | Fangkampanat — draws EV arrival battery estimates (`BatteryOnArrivalInfo`) as a color-coded horizontal battery pill with the percentage inside (green ≥50%, amber 20–49%, red <20%). |
