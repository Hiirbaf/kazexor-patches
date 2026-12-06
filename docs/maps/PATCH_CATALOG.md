# Google Maps (`com.google.android.apps.maps`) — Complete 80-Patch Catalog

> **Target Version:** `26.47.00.1022347503` (`versionCode: 1068892333`, `minSdk: 29`)  
> **Total Public Patches:** **80** (**68 default-enabled**, **12 opt-in**)  
> **Non-Root Compatibility:** **80 / 80 (100% Non-Root; zero `su`/Magisk/Xposed/LSPosed required)**  
> **Strict Bytecode Validation:** Passed `morphe-desktop --validate --verify-with-sdk` (`73,710` classes across `14–15` DEX files) for both 68-patch default and 79-patch full opt-in builds.

---

## 1. Core Foundation, Package, Accounts & Integrity (15 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 1 | **Bypass Play Services checks** | Yes | Structural | Ungoogled / JohnInNL — allows re-signed & microG-free execution with Cronet fallback and Play Protect dialog suppression. |
| 2 | **Change package name** | Yes | Build-time (`app.zaxor.android.apps.maps`) | Side-by-side install alongside stock Google Maps. |
| 3 | **Change app name** | Yes | Build-time (`Zaxor Maps` + icon choice) | Custom launcher name and icon style on light/dark backgrounds. |
| 4 | **Customization screen** | Yes | Always available | Zaxor Bilingual Customization Hub (`VI/EN/Auto`) injected into Maps' Account Sheet with Live Search, Master Pause, Clipboard & SAF `.json` Backup/Restore, Reset & Live Diagnostics. |
| 5 | **Remove telemetry** | Yes | Structural | Blocks Firebase Installations check-ins, ad impression/click pings, logging, surveys, and federated learning (auto-adapts with microG-RE). |
| 6 | **Remove permissions** | Yes | Structural | Strips 11 invasive permissions (background location, activity recognition, contacts, mic, camera, `AD_ID`, etc.; auto-adapts with microG-RE). |
| 7 | **Remove sign-in prompts** | Yes | Structural | Removes first-launch "Make it your map", search "Tired of typing?", and account sheet sign-in clutter. |
| 8 | **Trim account menu** | Yes | Structural | Removes Timeline, Location sharing, Your data, and Help & feedback rows on ungoogled builds (auto-adapts with microG-RE). |
| 9 | **Add microG-RE support** | Opt-in | Build-time | Google account sign-in via microG-RE / ReVanced GmsCore (non-root side-by-side) with both `Status.startResolutionForResult` and AndroidX `ActivityResultRegistry` `IntentSender` crash guards. |
| 10 | **Add original microG support** | Opt-in | Build-time | Google account sign-in on signature-spoofing ROMs using original microG (mutually exclusive with microG-RE). |
| 11 | **Device certification fix** | Yes | Structural | Fangkampanat — suppresses `UncertifiedDeviceActivity` Play Protect lockout so Maps runs cleanly on uncertified devices, custom ROMs, Chinese firmware, and Android head units. |
| 12 | **Bypass in-app update prompts** | Yes | Yes (Default ON + Master Pause) | **Zaxor Wave 3** — blocks Play Core in-app update prompts (`Lbvpg;` / `Lbxyt;` / `Lahwh;`) so patched builds never nag to overwrite from Play Store. |
| 13 | **Spoof Play Store installer** | Yes | Yes (Default ON + Master Pause) | **Zaxor Wave 3** — reports `com.android.vending` to Maps' internal installer source checks (`Lbdtd;->a` & `Lcanm;->a`) for clean sideload compatibility. |
| 14 | **Change version code** | Opt-in | Build-time (`2147483647` configurable) | **Zaxor Wave 3** — sets `android:versionCode` (default `2147483647`) to stop Play Store / OEM app stores from auto-overwriting patched builds. |
| 15 | **Trust user certificates** | Opt-in | Build-time | **Zaxor Wave 3** — merges `<certificates src="system"/>` and `<certificates src="user" overridePins="true"/>` into `res/xml/network_security_config.xml` (`cleartextTrafficPermitted="false"`) for advanced local TLS debugging/proxy setups. |

---

## 2. Ad Blocking, Clutter & Privacy Security (8 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 16 | **Hide ads and clutter** | Yes | Yes (per-category + Master Pause) | Hides promoted pins & sponsored search rows (filters BOTH protobuf oneof case `5` and case `10`), Gemini AI summaries, place-sheet business rows, Explore feed, and Explore/Contribute/You tabs. |
| 17 | **Account sheet cleanup** | Yes | Structural | Removes "More from this app" and preserves account sheet state returning from Settings/Customization. |
| 18 | **Hide screenshot share sheet** | Yes | Yes (+ Master Pause) | Bearinmind v2.10.4 — suppresses Maps' screenshot share sheet so Android scrolling screenshots work cleanly. |
| 19 | **Clean shared Maps links** | Yes | Yes (+ Master Pause) | **Zaxor Original** — strips `g_st`, `entry`, `coh`, `g_ep`, `utm_*`, `fbclid`, `gclid`, and tracking params from outgoing share intents. |
| 20 | **Hide Live View AR button** | Yes | Yes (Off by default + Master Pause) | **Zaxor Wave 3** — cleanly hides the Live View AR camera entry button (`LiveViewEntryViewModelImpl` / `Lpat;->h()Z`) from search/map UI. |
| 21 | **Biometric & PIN app lock** | Yes | Yes (Off by default + re-lock timeout; NOT bypassed by Master Pause) | **Zaxor Wave 3** — process-wide biometric/device-credential lock across `MapsActivity` and all secondary activities (`MapsWindowSecurity`), fail-closed, anti-cancel-loop, accessibility-isolated shield, auth-gated settings disable/reset, auto-passthrough if no device screen lock is enrolled. |
| 22 | **Recents & screenshot privacy shield** | Yes | Yes (Off / Recents-Only API 33+ / Full `FLAG_SECURE` + Master Pause) | **Zaxor Wave 3** — blanks Maps in Android Recents (`setRecentsScreenshotEnabled(false)` on Android 13+) or applies full `FLAG_SECURE` via per-`Window` bitmask arbitrator `MapsWindowSecurity`. |
| 23 | **Proxy** | Yes | Yes (in Hub) | Routes all Maps HTTP & Cronet map-tile traffic through a user-configured HTTP proxy (e.g., Orbot `127.0.0.1:8118`) with fail-closed leak prevention. |

---

## 3. UI, Display, Themes & Ergonomics (15 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 24 | **Black theme** | Yes | Yes (+ Master Pause) | True-black AMOLED dark theme across menus, navigation cards, and draw-time surfaces. |
| 25 | **Light map** | Yes | Yes (+ Master Pause) | Keeps map canvas light while menus stay dark/AMOLED. |
| 26 | **120 refresh rate** | Yes | Yes (Off by default) | Lifts Maps' internal 60 Hz frame-rate cap on 90/120/144 Hz displays. |
| 27 | **Rectangle shapes** | Yes | Yes (+ Master Pause) | Squares rounded UI corners and circular navigation buttons. |
| 28 | **Map region** | Yes | Yes (Country picker) | Overrides map country naming & border rendering region. |
| 29 | **Blue pin** | Yes | Structural | Chromium-blue flat map pin across product logos and search icon. |
| 30 | **Legacy icon** | Yes | Structural | Restores pre-2025 flat multicolor Google Maps pin icon. |
| 31 | **Keep screen awake** | Yes | Yes (Off by default + Master Pause) | **Zaxor Original** — applies standard `FLAG_KEEP_SCREEN_ON` even while browsing outside active navigation with post-startup re-assert. |
| 32 | **Disable UI haptics toggle** | Yes | Yes (Off by default + Master Pause) | **Zaxor Original** — suppresses UI haptic vibration feedback when enabled. |
| 33 | **Live GPS speed & compass HUD** | Yes | Yes (Off by default + Master Pause + km/h/mph) | **Zaxor Original** — draggable floating HUD (speed, bearing, altitude, accuracy, `[VIRTUAL]`/`[MASKED]` & `REC(n)` indicators, 1-tap DMS / Google Plus Code / OSM / Waze / `geo:` external nav handoff & GPX toggle) with zero system overlay permission. |
| 34 | **Always show map scale bar** | Yes | Yes (Default ON + Master Pause) | **Zaxor Wave 3** — keeps `ScalebarView` permanently visible (`"always"` mode + suppresses fade-out animation) instead of hiding after zoom settles. |
| 35 | **Brightness boost & night dimmer** | Yes | Yes (Brightness 75/90/100% + Night Dimmer 20–75% + Master Pause) | **Zaxor Wave 3** — per-window outdoor brightness boost (`zero WRITE_SETTINGS`) and non-touchable AMOLED night dimmer scrim inside `DecorView` (`zero SYSTEM_ALERT_WINDOW`). |
| 36 | **Screen orientation & immersive mode** | Yes | Yes (5 Orientation Locks + Immersive Fullscreen + Master Pause) | **Zaxor Wave 3** — locks Portrait / Landscape / Reverse-Landscape / 360° Full Sensor and toggles edge-to-edge Immersive Fullscreen via API 30+ `WindowInsetsController` (with API 26–29 fallback). |
| 37 | **Custom UI font scale** | Yes | Yes (80%–130% + Master Pause) | **Zaxor Wave 3** — applies custom per-app font scaling cleanly in `Shapes.wrap()` without changing Android system font size. |
| 38 | **Double-back to exit** | Yes | Yes (Off by default + Master Pause) | **Zaxor Wave 3** — hooks `ComponentActivity` root Back fallback (`Lod;->z`) to require 2 Back presses within 2 seconds before exiting Maps. |

---

## 4. Turn-by-Turn Navigation, Voice & Media (19 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 39 | **Zoom controls in navigation** | Yes | Yes (+ Master Pause) | Adds `+`, `−`, and reset camera tiles during active turn-by-turn navigation. |
| 40 | **Show all map icons while navigating** | Yes | Yes (+ Master Pause) | Dan1el — retains POIs (gas, food, shops), Home/Work, saved places, and Find Hub pins during navigation. |
| 41 | **Navigation vehicle in all travel modes** | Yes | Yes (+ Master Pause) | Dan1el — displays 3D driving navatar in walking, cycling, two-wheeler, taxi, and transit modes. |
| 42 | **Review counts in navigation search** | Yes | Yes (+ Master Pause) | Bearinmind v2.10.4 (fixed for 26.47 `INVOKE_INTERFACE`) — displays review count alongside ratings in navigation search. |
| 43 | **Picture-in-picture toggle** | Yes | Yes (Default ON + Master Pause) | ShindouAris — toggleable live PiP suppression when leaving active navigation. |
| 44 | **Disable Live Update notification** | Yes | Yes (Off by default + Master Pause) | ShindouAris — opts out of Android 15/16 promoted Live Update chips while preserving standard ongoing navigation notifications. |
| 45 | **Elevate right navigation buttons** | Yes | Yes (Toggle + live dp height + Master Pause) | ShindouAris (fixed for 26.47 `Laogx;->a`) — elevates right-side portrait nav buttons above media/bottom sheets. |
| 46 | **Unlock Speed Limits setting** | Yes | Yes (Default ON + Master Pause) | **Zaxor Wave 3** — forces `"speed_limits_ever_shown"` (`Lbace;->eW`) true in Navigation Settings so the native Speed Limits toggle stays accessible worldwide. |
| 47 | **Unlock 3D buildings in navigation** | Yes | Yes (Default ON + Master Pause) | **Zaxor Wave 3** — bypasses server gate `Lcrbl;->p:Z` for `"three_dimensional_buildings"` (`Lbace;->ga`) in Navigation Settings and 3D render checks (`Lkrt;->r`, `Lawzk;->g`). |
| 48 | **GPX trip recorder & coordinate toolkit** | Yes | Yes (Start/Stop + SAF `.gpx` Export + Share + HUD Toolkit) | **Zaxor Wave 3** — 100% offline GPX 1.1 trip logger (`MapsGpxRecorder`, respects `MapsVirtualLocation`, zero storage permission via SAF `"wt"`), pure-Java Google Plus Code (OLC) & DMS formatter, and 1-tap handoff to OsmAnd / Waze / Organic Maps. |
| 49 | **Use the system voice for navigation** | Yes | Yes (Off by default + Master Pause) | JohnInNL + Zaxor `VoiceSynthesisRouter` — uses system TTS engine (Sherpa-ONNX, Samsung TTS, etc.) without colliding with ElevenLabs. |
| 50 | **ElevenLabs voice for navigation** | Yes | Yes (Off by default + Master Pause) | Fangkampanat + Zaxor `VoiceSynthesisRouter` — AI navigation voice with in-app config UI, voice favorites, model selector, and instant fallback to System TTS / Google voice. |
| 51 | **Any media app** | Yes | Structural | Bearinmind v2.10.4 — exposes every Android Auto-compatible media app (Poweramp, etc.) in Navigation Media Settings. |
| 52 | **Allow Morphe YouTube Music mini player** | Yes | Build-time (package option) | ShindouAris (hardened with scoped `<queries>`, zero `QUERY_ALL_PACKAGES`) — connects Maps' built-in YTM mini-player to modded YTM. |
| 53 | **Media panel can be closed** | Yes | Structural | Bearinmind v2.10.4 — keeps navigation media toggle accessible above controls and makes media app row scrollable. |
| 54 | **Follow playing media** | Opt-in | Yes (Notification Access) | Shows currently playing media from apps that refuse direct Maps integration (Pocket Casts, TIDAL, etc.). |
| 55 | **Power saving mode** | Yes | Yes (Pixel Power Saving options) | Ports Pixel's ultra-minimal black navigation power-saving screen to all Android devices with speedometer, idle auto-switch, and low-FPS options. |
| 56 | **Navigation audio channel & BYD routing** | Yes | Yes (5 channels + Master Pause) | Fangkampanat + Zaxor — automatically routes guidance to BYD DiLink stream `14` on BYD head units, and lets phone users pick Alarm / Notification / Voice Call / Stock channels to separate nav volume from music. |
| 57 | **Navigation TTS warmup & synthesized speech** | Yes | Yes (+ Master Pause) | Fangkampanat + Zaxor — pre-warms the active TTS engine once on launch so early prompts never drop, and prefers full spoken street names over canned clips while preserving canned fallback. |

---

## 5. Safety Cameras, Speeding & External Alerts (6 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 58 | **Speeding chime** | Yes | Yes (Off by default) | Plays Waze-style audio alert when exceeding speed limit. |
| 59 | **Speed cameras** | Yes | Yes (Off by default, radius selector) | Displays & alerts for fixed/red-light cameras from OpenStreetMap. |
| 60 | **Live mobile speed cameras (Blitzer.de)** | Yes | Yes (Off by default + Master Pause) | v1rtu0s — integrates live Blitzer.de/Atudo mobile radar alerts into Maps' camera overlay and chime system. |
| 61 | **Flock cameras** | Yes | Yes (Off by default) | Displays & chimes for Flock / ALPR cameras mapped by OpenStreetMap/DeFlock. |
| 62 | **Avoid Flock cameras** | Yes | Yes (Off by default) | Computes camera-free detours via BRouter when a route passes Flock cameras (drops detours >50% longer). |
| 63 | **Receive alerts from a third-party application** | Yes | Yes (Provider selector, Off by default) | JohnInNL — extendable road alert/speed/average-speed receiver supporting De-Waze, Flitsmeister, and bearinmind's Waze alert feed. |

---

## 6. Offline Maps, Local Saved Places & Location Privacy (7 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 64 | **Offline saved places** | Yes | Always available (`Local saved` row) | 100% on-device lists, notes, recent places, KML/Google Takeout `.zip` import/export, and local Timeline with GPX export. |
| 65 | **Better offline maps** | Yes | Yes (+ Master Pause) | Bearinmind v2.10.4 (fixed `v20` register bug) — removes area size cap, adds draggable selection edges/corners, multi-chunk splitting, and downloaded area visualization. |
| 66 | **Home and Work shortcuts** | Yes | Yes (+ Master Pause) | Selim Durmus — adds 1-tap Home & Work routing chips beside Maps' category carousel using Offline Saved Places. |
| 67 | **Label search suggestions** | Yes | Yes (+ Master Pause) | Selim Durmus — 100% on-device diacritic-insensitive matching of local Home, Work, labels, saved places, and recents at top of Maps search suggestions. |
| 68 | **Location provider toggle** | Yes | Yes (Android / microG-RE / Play Services) | Selects location backend cleanly and keeps Android network provider active indoors when fused providers are absent. |
| 69 | **Expand short Maps links** | Yes | Yes (+ Master Pause) | Fangkampanat + Zaxor — expands `https://maps.app.goo.gl/...` short links directly via a single validated HTTPS redirect hop without needing Play Services Firebase Dynamic Links. |
| 70 | **Virtual GPS & location privacy mask** | Yes | Yes (Off / Privacy Jitter `±100m–5km` / Teleport Pin + Presets & Custom Lat/Lng + Master Pause) | **Zaxor Wave 3** — 100% in-app non-root location privacy mask & virtual teleport across `LocationListener`, `getLastKnownLocation`, GMS `LocationResult`, `MapsLiveHud`, and `MapsGpxRecorder` (strips real extras/altitude/bearing; zero mock-location developer option needed). |

---

## 7. Android Auto, Automotive EV & Fun Extras (10 Patches)

| # | Patch Name | Default | Runtime Toggle | Primary Source / Notes |
|---|---|---|---|---|
| 71 | **Native navigation for any Android Auto host** | Yes | Structural (`maps-car.mpe`) | JohnInNL — projects Maps' native car UI onto Google Android Auto and open community hosts (DriveDeck, Gearslip, MyCar, Flywheel, BetterAuto, AARE) with explicit scoped `<queries>`. |
| 72 | **Android Auto options** | Yes | Yes (Satellite, Startup Satellite, Keep Navatar) | Live-toggleable Android Auto visual preferences without re-patching. |
| 73 | **Android Auto travel modes & crash guard** | Yes | Yes (Any mode, Two-wheeler default, Crash guard) | Shuili1013 (rewritten structurally for 26.47) — unlocks motorcycle/two-wheeler routes on Android Auto + prevents re-signed `CarConnectionHandler` `SecurityException` crash. |
| 74 | **Android Auto template-only app** | Opt-in | Build-time | Shuili1013 — restricts AA manifest declaration strictly to navigation template mode for quirky head units. |
| 75 | **Find Hub people on Android Auto** | Opt-in | Build-time (pin size option) | Dan1el — displays Find Hub shared-location friends as high-res photo pins on Android Auto (for signed-in/microG builds). |
| 76 | **BYD EV battery & range on navigation card** | Opt-in | Yes (+ Master Pause) | Fangkampanat / Kennyric — appends live BYD EV battery % & remaining km from `byd-open-remote` to the navigation card. |
| 77 | **Ditto 3D navigation vehicle** | Opt-in | In-app 3D vehicle picker | Dan1el — adds animated Ditto to Maps' 3D navigation vehicle selector. |
| 78 | **Pokémon GO auto-catcher stats** | Opt-in | Yes (Notification Access) | Dan1el — draggable compact card showing catches, spins, and runaways from Pokémon GO auto-catchers. |
| 79 | **BYD dead-reckoning motion sensors** | Opt-in | Yes (+ Master Pause) | Fangkampanat — bridges BYD DiLink 3's fixed `smi230` car IMU into Maps' inertial dead-reckoning stage with automatic quarter-turn axis calibration (auto-inactive on phones). |
| 80 | **EV arrival battery icon** | Opt-in | Yes (+ Master Pause) | Fangkampanat — draws EV arrival battery estimates (`BatteryOnArrivalInfo`) as a color-coded horizontal battery pill with the percentage inside (green ≥50%, amber 20–49%, red <20%). |
