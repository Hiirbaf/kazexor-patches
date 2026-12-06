# SoundCloud (`com.soundcloud.android`) Research Inventory

This document records the open-source repositories, Android customization techniques, DEX hook patterns, licensing requirements, and scope filtering decisions used to engineer the **Zaxor SoundCloud** Morphe patch suite (57 patches: 1 base Settings Hub + 56 toggleable/configurable feature patches).

## Target Application Metadata

- **Package**: `com.soundcloud.android`
- **Publisher SHA-256 Certificate**: `aff930d671fa0a57b8c41d1678cc2a8ea717075a74e346942a140afa441339d2`
- **Validated Target Versions**: `2026.12.03-release`, `2026.11.20-release`, `2026.11.02-release`, `2026.10.28-release`, `2026.09.09-release`, `2026.08.26-release`, plus experimental fallback (`minSdk = 29`)
- **Bundle Format**: `APKM` (`FormFactor.MOBILE`, icon accent `#FF5500`)

## Upstream Repositories & Sources Researched

| # | Repository / Source | License | Legitimate Techniques Adopted / Adapted | Items Explicitly Excluded (Scope Policy) |
|---|---|---|---|---|
| 1 | `longthree1/morphe-patches` | GPL-3.0 | Vietnamese UI localization (`values-vi` strings/plurals/arrays + `locales_config.xml`), live SDUI & system playlist label translation (`VietnameseLabels`), AMOLED dark surfaces, Android Auto Home & Queue, Hide Cast & Hide Message hooks | SoundCloud Go/Premium unlock, ad/upsell blocking, consent/analytics suppression |
| 2 | `johninnld/nl-morphe-patches` | GPL-3.0 | Original Android Auto GraphQL SDUI Home mapper (`HomeSections`, `HomeMapper`, `SduiHomeMapper`) and real Up Next queue exporter (`QueueExport`) with item selection; DEX structural research | SoundCloud Go unlock, 10-device limit bypass |
| 3 | `2kshoka/morphe-patches` | GPL-3.0 | Real-time Android 13+ AGSL Liquid Glass bottom capsule & mini-player (`LiquidGlassTabBar`, upgraded with live Zaxor Settings tuner), circular rotary Sleep Timer in track menu (`SleepTimer*`, upgraded with bilingual VI/EN UI, 30s smooth fade-out & end-of-track mode) | SoundCloud Go unlock, ad/upsell removal |
| 4 | `Hoo-dles/morphe-patches` | GPL-3.0 | AMOLED pure black `#000000` surface token palette | Premium unlock, telemetry disabling |
| 5 | `V4n1X/morphe-patches` | GPL-3.0 | Material You Monet dynamic wallpaper accent palette (`res/values-v31/colors.xml`), multi-version AMOLED theme improvements, OneTrust consent popup & telemetry gating concepts | DRM/device-limit circumvention |
| 6 | `kondratjev/morphe-patches` | GPL-3.0 | Multi-version compatibility metadata, SoundCloud publisher certificate verification, `READ_PHONE_STATE` removal & telemetry/consent hygiene | DRM/device-limit circumvention |
| 7 | `Allvoid/arsound` | GPL-3.0 | Media3 software `AudioProcessor` DSP (`SoftEffects`, 10-band EQ, preamp, bass shelf, Schroeder reverb, ITU-R BS.1770 loudness normalizer, zero-clip limiter), playback speed/pitch & retimed-title skip, smooth track crossfade, Android 14–17 `MediaService` foreground-service demotion guard, Play Along With Other Apps audio focus control, ExoPlayer stream cache capacity/pruning/storage fallback, Play Next FIFO queue ordering fix, hide pop-up comments, notification artwork authority fix, whole square cover art, custom waveform accent color, bottom navigation tab customization & start tab, Feed reposts & duplicate recommendations filter, 120Hz Likes scroll / smooth sheet collapse / progress ring / marquee / spinner / Read More / Top Fans optimizations, hide library import prompt banner, dynamic cover-tinted player widget heart, local listening statistics, disable screenshot share sheet, battery polling/Wi-Fi lock optimization, lower min SDK, smart telemetry blocker preserving `PlaybackSessionEvent`, MoEngage promo/nudge & SDUI upsell/ad placeholder blocking, `MediaNotificationManager` 5/sec rate-limit pacing & 5-mode Play Mode controller, LRCLIB synced lyrics + `MediaService` metadata capture, Up Next swipe-left Play Next, Likes Glance widget `BitmapFactory` placeholder fix, Android 8–10 legacy edge-to-edge guard, expanded queue-start / promoted / interstitial / banner ad guards, `READ_PHONE_STATE` removal | Track downloader/ripping (`ExternalDownloadMenuItem`), Widevine DRM `ShortLivedLicenseRepository` hooks, SSL pinning bypass (`CertificatePinner`/`HostnameVerifier`), DataDome anti-bot interception (`co.datadome.sdk`), 10-device limit bypass (`DeviceManagement`) |
| 8 | `lootdev78/psylos-morphe-patches` | GPL-3.0 | Original Hide Cast icon hook design | External downloader routing |

## Original Zaxor SoundCloud Innovations

1. **Unified Bilingual (VI/EN) Settings Hub (`Zaxor SoundCloud`)**: Searchable (Vietnamese diacritic-insensitive), live language switching (`AUTO` / `VI` / `EN`), Master Pause, one-tap Reset to Defaults, non-sensitive JSON backup/restore, and live DSP & hook health diagnostics.
2. **Accessibility & Spatial DSP Extensions in `SoftEffects`**:
   - **Mono Downmix** (single-earbud / single-sided hearing accessibility).
   - **Stereo L/R Balance** (`-100%` to `+100%` equal-attenuation click-free ramp).
   - **Mid/Side Stereo Width** (`50%` to `150%`).
   - **Safe Ear-Protection Volume Ceiling** (`-12 dB` to `0 dB` peak limiter ceiling).
   - 2 additional curated presets (`Podcast / Speech`, `Harman Reference`) for 14 studio presets total.
3. **End-of-Current-Track Sleep Timer & Coordinated Crossfade**: Pauses cleanly at the exact track boundary via `BaseExoPlayer` track-change hook and yields gracefully between Smooth Crossfade and 30-second Sleep Timer fade-out.
4. **Auto-Pause on Audio Output Disconnect (`SoundCloudNoisyGuard`)**: Process-level `ACTION_AUDIO_BECOMING_NOISY` safeguard preventing speaker blasts when headphones unplug or Bluetooth drops.
5. **Display Comfort & Ultra-Low Night Dimmer**: Combines `FLAG_KEEP_SCREEN_ON` with window brightness override down to 1% for dark-room listening.
6. **Custom `#RRGGBB` Hex Waveform Accent Picker**: Extends curated presets with arbitrary hex color input.
7. **Live-Tunable Liquid Glass Parameters**: Exposes transparency, blur radius, refraction depth, and RGB dispersion live through `LiquidGlassControls`.
8. **Strict Compliance & Non-Root Guardrail Test (`SoundCloudExtensionSyncTest`)**: Automated build-time test asserting zero root/`su` calls, zero DRM/payment/security bypass tokens, and 1:1 Kotlin/Java contract synchronization.
