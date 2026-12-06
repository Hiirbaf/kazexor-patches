# Google Maps (`com.google.android.apps.maps`) — Reverse Engineering & Multi-Repository Research

> **Target Application:** `com.google.android.apps.maps`  
> **Target Version:** `26.47.00.1022347503` (`versionCode: 1068892333`, `minSdk: 29`)  
> **Official APK Signing Certificates (Verified via `apksigner verify --print-certs`):**  
> - Signer #1 SHA-256: `7ce83c1b71f3d572fed04c8d40c5cb10ff75e6d87d9df6fbd53f0468c2905053` (Google LLC)  
> - Signer #2 SHA-256: `f0fd6c5b410f25cb25c3b53346c8972fae30f8ee7411df910480ad6b2d60db83` (Google LLC)

---

## 1. Upstream Repository Survey (All 14 Community Morphe Repositories)

All 14 public Morphe Google Maps patch repositories listed on Morphe's community directory were cloned, audited for GPL-3.0 license compatibility, analyzed for structural DEX stability on `26.47.00.1022347503`, and screened for root-free safety and policy compliance:

| # | Repository | License | Latest Upstream Target | Integrated Capabilities & Engineering Disposition |
|---|---|---|---|---|
| 1 | `johninnld/nl-morphe-patches` | GPL-3.0 | `26.47.00.1022347503` | Core 26.47-updated base (33 patches + `maps-car.mpe` native Android Auto host projection + external Waze/Flitsmeister alert receiver + System Voice + microG-RE/original microG + Power Saving + Offline Saved + Speed/Flock cameras). |
| 2 | `bearinmindcat/morphe-patches` | GPL-3.0 | `26.44.06.1006895251` | v2.10.4 refinements ported to `26.47.00.1022347503`: `ScrollRow.java`, `MediaPanel.java`, `ReviewCounts.java`, `AppLanguage.java`, `ScreenCapture.java`, `Res.java`, `SearchAds.java` (enhanced with case 10 sponsored row filtering), `HideScreenshotSharePatch`, `BetterOfflineMapsPatch` (register fix), `NavigationReviewCountsPatch` (26.47 `INVOKE_INTERFACE` fix), `BlackThemePatch` (`appLanguagePatch` dependency), `LightMapPatch`, `MapRegionPatch`, `RectangleShapesPatch`, `BluePinPatch`, `LegacyIconPatch`, `AnyMediaAppPatch`, `MediaPanelClosablePatch`. |
| 3 | `v1rtu0s/morphe-googlemaps-blitzer` | GPL-3.0 | `26.36.04.973607363` | Live Blitzer.de/Atudo mobile speed trap & radar alerts (`BlitzerMobileCamerasPatch` + `BlitzerCameraFeed.java`) wired directly into Maps' speed-camera overlay and chime pipeline. |
| 4 | `fangkampanat/google-maps-automotive-patches` | GPL-3.0 | `26.44.06` | Ported every mobile-applicable capability to `26.47.00.1022347503`: `BydBatteryRangePatch` (opt-in EV battery/range card), `BydMotionSensorsPatch` (opt-in BYD DiLink 3 `smi230` dead-reckoning IMU bridge with automatic quarter-turn calibration), `EvBatteryIconPatch` (opt-in color-coded EV arrival battery pill via `BatteryOnArrivalInfo`), and `ShortLinkExpanderPatch` (direct HTTPS `maps.app.goo.gl` expansion without Play Services). Verified via DEX probe that AAOS-only classes (`LimitedMapsActivity`, `EmbeddedClusterActivity`, `EmbeddedCentralDisplayReachabilityProvider`) do not exist in mobile `26.47.00`, and mobile GPS already requests `997 ms` (no `100 ms` DiLink 3 fast-GPS spam). |
| 5 | `ShindouAris/morphe-patches` | GPL-3.0 | `26.44.06.1006895251` | `ElevateRightNavButtonsPatch` (fixed for 26.47 `IF_EQZ`/`IF_NEZ` & `Laogx;->a`), `AllowMorpheYouTubeMusicPatch` (rewritten with clean scoped `<queries>`, zero `QUERY_ALL_PACKAGES`), `PictureInPictureTogglePatch`, `NoLiveUpdateNotificationPatch`. |
| 6 | `Dan1elTheMan1el/Morphe-Patches` | GPL-3.0 | `26.47.00.1022347503` | `ShowAllMapIconsWhileNavigatingPatch`, `NavigationVehicleInAllTravelModesPatch`, `FindHubPeopleOnAndroidAutoPatch`, `DittoNavatarPatch`, `PokemonGoAutoCatcherStatsPatch`. |
| 7 | `kennyric/byd-maps-patches` | GPL-3.0 | `26.44.06` | Cross-checked BYD EV instrumentation & Android Auto card structure; consolidated cleanly into `BydBatteryRangePatch` without duplicate hooks. |
| 8 | `Johnnycyan/waze-morphe-patches` | GPL-3.0 | `26.44.06` | Cross-checked Waze-to-Maps alert bridge protocol; supported via unified external alerts provider interface. |
| 9 | `fangkampanat/gmaps-patches` | GPL-3.0 | `26.44.06` | 100% integrated on `26.47.00.1022347503`: `DeviceCertificationPatch` (`UncertifiedDeviceActivity` suppression), `NavigationAudioRoutingPatch` (BYD stream 14 + customizable phone audio channels), `NavigationTtsEnhancementPatch` (TTS startup warmup + prefer synthesized street-name speech), `ActivityResultRegistry` `IntentSender` crash guard inside `MicrogLocationDialogPatch`, plus `PictureInPictureTogglePatch`. |
| 10 | `selim-durmus/ungoogled-maps-local-enhancements` | GPL-3.0 | `26.44.06` | `HomeWorkShortcutsPatch` + `LabelSearchSuggestionsPatch` (`HomeWorkShortcuts.java`, `LabelSuggestions.java`) unified into `maps.mpe` with zero cross-bundle hacks. |
| 11 | `shuili1013/Maps-AA-AnyMode-Morphe` | GPL-3.0 | `26.44.06` | `AndroidAutoTravelModesPatch` (100% structural rewrite for 26.47 with 1-arg `MapsCarModes.overrideSupportedMode(Object)` + `CarConnectionHandler` crash guard) and `AndroidAutoTemplateOnlyPatch`. |
| 12 | `richomeless/x-swipe-patch` | GPL-3.0 | Other / Maps | Audited; no Maps-specific unique patch missing from core navigation gestures. |
| 13 | `bartlomiejfornalczyk/morphe-patches` | GPL-3.0 | `26.44.06` | Audited; overlaps cleanly with core Ungoogled/Bearinmind ad-hiding & UI toggles. |
| 14 | `rhubarbshoelaces/morphe-patches` | GPL-3.0 | `26.44.06` | Audited; overlaps cleanly with core Ungoogled/Bearinmind privacy & navigation patches. |

---

## 2. Original Zaxor Engineering Additions

Beyond uniting all 14 community suites cleanly on `26.47.00.1022347503`, Zaxor introduces original non-root architecture and UX upgrades:

1. **Conflict-Free `VoiceSynthesisRouterPatch`**: Both `Use the system voice for navigation` and `ElevenLabs voice for navigation` previously hooked Maps' `SpeechQueue` / TTS factory independently, colliding when selected together. Zaxor routes through a single deterministic dispatcher (`ZaxorVoiceRouter`: Master Pause → ElevenLabs AI → System TTS → Stock Google Maps fallback) while skipping `ownExtensionClass()` during TTS constructor scanning.
2. **Unified Bilingual Customization Hub (`ZaxorCustomizationHub`, VI/EN/Auto)**:
   - Replaces flat lists with a searchable, 8-category Hub directly accessible from Google Maps' Account Sheet (`Customization` row).
   - **Global Master Pause** switch temporarily disables all runtime-toggleable cosmetic/UX/HUD/ad/voice hooks for instant side-by-side comparison and debugging without breaking Play Services compatibility.
   - **Live Search** (diacritic-insensitive Vietnamese & English keyword filter across all settings).
   - **JSON Settings Backup & Restore** (automatically redacts sensitive API keys such as `elevenlabs_api_key`).
   - **Safe Reset to Defaults** & **Live Diagnostics** (displays all active patch modules and live hook invocation counters).
3. **Original Non-Root Utility Patches**:
   - **Live GPS Speed & Compass HUD (`LiveGpsHudPatch` / `ZaxorLiveHudController`)**: Draggable floating overlay showing live speed (`km/h` or `mph`), compass bearing, altitude, GPS accuracy, and 1-tap clean coordinate/OSM copy using standard `LocationManager` + `SensorManager` (zero overlay system permissions required — attached inside Maps' own `Activity` window!).
   - **Keep Screen Awake (`KeepScreenAwakePatch`)**: Live-toggleable `WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON` for map browsing outside active turn-by-turn navigation.
   - **Disable UI Haptics (`DisableHapticsPatch`)**: Live-toggleable haptic feedback suppression respecting Master Pause.
   - **Clean Shared Maps Links (`CleanShareLinksPatch`)**: Strips tracking query parameters (`g_st`, `entry`, `coh`, `g_ep`, `utm_*`, `fbclid`, `gclid`, etc.) from outgoing Maps share intents before opening Android's share sheet.

---

## 3. Key `26.47.00.1022347503` Bytecode & Structural Discoveries

During DEX verification (`--validate --verify-with-sdk` across all 73,618 classes in 14–15 DEX files), six subtle `26.47.00.1022347503` incompatibilities were discovered and resolved structurally:

1. **`BetterOfflineMapsPatch` Register Range Overflow**: Upstream injected `iget-object` directly referencing `p0` on a method with high local register count (`v20`, causing `[7,24] Invalid register: v20`). Fixed by emitting `move-object/from16 v$first, p0` before `iget-object`.
2. **`NavigationReviewCountsPatch` Interface Dispatch Shift**: In `26.47.00.1022347503`, `Laoux;->a` invokes `INVOKE_INTERFACE Lbkdn;->b(Lbkdm;)Lcnnx;` (single object parameter) instead of a virtual 2-arg call. Updated the structural `factoryAt` matcher to support `INVOKE_INTERFACE` + single `L...;` parameter.
3. **`AndroidAutoTravelModesPatch` Register Pressure in `Lbuhi;->g()Lckmg;`**: The target method only had 1 local register available, making a 2-argument hook unsafe. Redesigned as a zero-extra-register 1-argument helper `MapsCarModes.overrideSupportedMode(Object)` that caches `Enum.valueOf(cls, "TWO_WHEELER")`.
4. **`MapsSystemVoicePatch` Self-Hook Collision**: Scanning all `TextToSpeech` constructors matched our own `ProviderSpeech.create` fallback inside `maps.mpe`. Fixed by guarding with `if (ownExtensionClass(cls.type)) return@classDefForEach`.
5. **`AnyMediaAppPatch` + `AllowMorpheYouTubeMusicPatch` Ordering Independence**: When `AllowMorpheYouTubeMusicPatch` ran alphabetically before `AnyMediaAppPatch`, the hardcoded `com.google.android.apps.youtube.music` string had already been rewritten. Fixed `AnyMediaAppPatch` to anchor on `MEDIA_BROWSER` + any `*.youtube.music` or `com.pandora.android` package string so both patches compose cleanly in any order.
6. **Clean `<queries>` Package Visibility (Zero `QUERY_ALL_PACKAGES`)**: Replaced overly broad manifest visibility patterns in Android Auto host discovery and Morphe YouTube Music integration with explicit `<queries><package .../>` and `<intent>` declarations, preserving strict non-root privacy hygiene.
