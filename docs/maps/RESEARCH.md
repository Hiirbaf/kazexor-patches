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
| 4 | `fangkampanat/google-maps-automotive-patches` | GPL-3.0 | `26.44.06` | Ported every mobile-applicable capability to `26.47.00.1022347503`: `BydBatteryRangePatch` (opt-in EV battery/range card), `BydMotionSensorsPatch` (opt-in BYD DiLink 3 `smi230` dead-reckoning IMU bridge with automatic quarter-turn calibration), `EvBatteryIconPatch` (opt-in color-coded EV arrival battery pill via `BatteryOnArrivalInfo`), and `ShortLinkExpanderPatch` (direct HTTPS `maps.app.goo.gl` expansion without Play Services). Verified via DEX probe that AAOS-only classes (`LimitedMapsActivity`, `EmbeddedClusterActivity`, `EmbeddedCentralDisplayReachabilityProvider`) do not exist in mobile `26.47.00`, and mobile GPS already requests `997 ms`. |
| 5 | `ShindouAris/morphe-patches` | GPL-3.0 | `26.44.06.1006895251` | `ElevateRightNavButtonsPatch` (fixed for 26.47 `IF_EQZ`/`IF_NEZ` & `Laogx;->a`), `AllowMorpheYouTubeMusicPatch` (rewritten with clean scoped `<queries>`, zero `QUERY_ALL_PACKAGES`), `PictureInPictureTogglePatch`, `NoLiveUpdateNotificationPatch`. |
| 6 | `Dan1elTheMan1el/Morphe-Patches` | GPL-3.0 | `26.47.00.1022347503` | `ShowAllMapIconsWhileNavigatingPatch`, `NavigationVehicleInAllTravelModesPatch`, `FindHubPeopleOnAndroidAutoPatch`, `DittoNavatarPatch`, `PokemonGoAutoCatcherStatsPatch`. |
| 7 | `kennyric/byd-maps-patches` | GPL-3.0 | `26.44.06` | Cross-checked BYD EV instrumentation & Android Auto card structure; consolidated cleanly into `BydBatteryRangePatch` without duplicate hooks. |
| 8 | `Johnnycyan/waze-morphe-patches` | GPL-3.0 | `26.44.06` | Cross-checked Waze-to-Maps alert bridge protocol; supported via unified external alerts provider interface. |
| 9 | `fangkampanat/gmaps-patches` | GPL-3.0 | `26.44.06` | 100% integrated on `26.47.00.1022347503`: `DeviceCertificationPatch`, `NavigationAudioRoutingPatch`, `NavigationTtsEnhancementPatch`, `ActivityResultRegistry` `IntentSender` crash guard inside `MicrogLocationDialogPatch`, plus `PictureInPictureTogglePatch`. |
| 10 | `selim-durmus/ungoogled-maps-local-enhancements` | GPL-3.0 | `26.44.06` | `HomeWorkShortcutsPatch` + `LabelSearchSuggestionsPatch` unified into `maps.mpe` with zero cross-bundle hacks. |
| 11 | `shuili1013/Maps-AA-AnyMode-Morphe` | GPL-3.0 | `26.44.06` | `AndroidAutoTravelModesPatch` (structural rewrite for 26.47 + `CarConnectionHandler` crash guard) and `AndroidAutoTemplateOnlyPatch`. |
| 12–14 | `richomeless/x-swipe-patch`, `bartlomiejfornalczyk/morphe-patches`, `rhubarbshoelaces/morphe-patches` | GPL-3.0 | `26.44.06` / Misc | Audited; overlaps cleanly with core Ungoogled/Bearinmind privacy, navigation, and UI suites. |

---

## 2. Wave 3 Ecosystem & Sibling-App Research (`64 → 80` Non-Root Patches)

In Wave 3, we surveyed proven non-root patterns across the broader Morphe / ReVanced ecosystem and KazeXor sibling apps (`Locket`, `Zalo`, `Messenger`, `SoundCloud`, `Netflix`), screened out stock-redundant items (verified `AndroidManifest.xml` in Maps `26.47.00` already declares `enableOnBackInvokedCallback=true`, `allowBackup=true`, and `resizeableActivity=true` — so zero placebo patches were added), and engineered **16 genuine, bytecode-verified Wave 3 patches**:

| Wave 3 Group | Verified `26.47.00` DEX / Resource Anchors | Shipped Patches |
|---|---|---|
| **Integrity & Update Defense** | Play Core `Lbvpg;` (`"com.google.android.play.core.install.BIND_UPDATE_SERVICE"`), `Lbvpg;->b()`, `Lbxyt;->c()`, `Lahwh;->c/d(Lbvoy;)Z`; `PackageManager.getInstallerPackageName` in `Lbdtd;->a` & `Lcanm;->a`; `AndroidManifest.xml` `versionCode`; `res/xml/network_security_config.xml` (`res/8GD.xml`, `0x7f170033`) | `BypassUpdatePromptsPatch`, `SpoofInstallerSourcePatch`, `ChangeVersionCodePatch` (opt-in), `TrustUserCertificatesPatch` (opt-in) |
| **Map UX & Native Feature Unlocks** | `ScalebarView.onAttachedToWindow()` (`"always"`) + `ScalebarView.d()` animator; `LiveViewEntryViewModelImpl` (`Lpat;->h()Z`); `Lbace;->eW` (`"speed_limits_ever_shown"`) in `Lawzk;->g`; `Lbace;->ga` (`"three_dimensional_buildings"`) + `Lcrbl;->p:Z` in `Lkrt;->r` & `Lawzk;->g`; `Shapes.wrap()` font scale; `Lod;->z(Lod;)V` ComponentActivity root back fallback | `AlwaysShowScaleBarPatch`, `HideLiveViewButtonPatch`, `UnlockSpeedLimitsSettingPatch`, `Unlock3dNavigationBuildingsPatch`, `CustomFontScalePatch`, `DoubleBackExitPatch` |
| **Display Comfort & Ergonomics** | `MapsActivity` `onResume` / `onWindowFocusChanged` via `findMapsActivityMethod()` (`WindowManager.LayoutParams.screenBrightness`, `DecorView` night dimmer scrim below lock shield, `Activity.setRequestedOrientation`, API 30+ `WindowInsetsController`) | `ScreenComfortPatch`, `OrientationAndImmersivePatch` |
| **Security, Location Privacy & Offline GPX** | `Application.ActivityLifecycleCallbacks` (`MapsWindowSecurity`) + per-`Window` `FLAG_SECURE` bitmask + API 33+ `setRecentsScreenshotEnabled(false)` + `KeyguardManager`; location ingestion (`Lajvg;->onLocationChanged`, `Lajpc;->onLocationChanged`, 3 `getLastKnownLocation` callers `Lmof;->N` / `Lalgf;->L` / `Lbgrw;->F`, GMS `LocationResult` callers `Lakqn;->a` / `Lbghx;->a`); standalone `MapsGpxRecorder` + pure-Java OLC Plus Code / DMS / External Nav (`MapsCoordToolkit`) + SAF `.json`/`.gpx` export | `AppLockPatch`, `PrivacyShieldPatch`, `VirtualLocationPatch`, `GpxTripRecorderPatch` |

---

## 3. Original Zaxor Engineering Architecture Highlights

1. **Conflict-Free `VoiceSynthesisRouterPatch`**: Deterministic dispatch (`Master Pause → ElevenLabs AI → System TTS → Stock Maps`) avoiding hook collisions while skipping `ownExtensionClass()` during TTS scanning.
2. **Process-Wide `MapsWindowSecurity` Lifecycle & `FLAG_SECURE` Arbitrator**: Registered once in `Shapes.processStart()` via `Application.ActivityLifecycleCallbacks`, eliminating `FLAG_SECURE` ownership races between `MapsPrivacyShield` and `MapsAppLock` via a per-`Window` bitmask (`OWNER_PRIVACY_SHIELD | OWNER_APP_LOCK`) and protecting all secondary sensitive Activities without false in-app re-locks.
3. **Unified Bilingual Customization Hub (`VI / EN / Auto`)**: Live diacritic-insensitive search across all 80 patches, Global Master Pause, Clipboard & SAF `.json` backup/restore (with strict typed allowlist & security-boundary exclusion), auth-gated Safe Reset, and Live Diagnostics with real-time hook counters.
4. **Structural `26.47.00.1022347503` Bytecode Engineering**: Resolved `BetterOfflineMapsPatch` `v20` register overflow, `NavigationReviewCountsPatch` `INVOKE_INTERFACE` shift, `AndroidAutoTravelModesPatch` zero-extra-register `Ltrw;->h` return guard, `AnyMediaAppPatch` + `AllowMorpheYouTubeMusicPatch` ordering independence, receiverless `markZaxorPatchedUnified` for Morphe 2.7 unified `patch(...)`, and strict scoped `<queries>` (zero `QUERY_ALL_PACKAGES`).
