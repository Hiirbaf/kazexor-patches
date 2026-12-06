# Spotify X0R — Complete Patch Catalog (`v1.28.0`)

- **Target Package:** `com.spotify.music`
- **Verified Compatible Versions:** `9.2.6.2785` (`149179431`), `9.2.4.2659` (`148916405`), `9.2.4.2644` (`148916300`), plus version-resilient experimental fallback (`minSdk = 24`, zero hardcoded `Lp/*` descriptors).
- **In-App Control Hub Access:**
  1. **Floating `X0R` Pill** (draggable emerald button on `SpotifyMainActivity`; tap = Control Hub, long-press = Sleep Timer).
  2. **Dynamic Launcher Shortcut** (long-press Spotify icon → *Spotify X0R Settings / Cài đặt Spotify X0R*).
  3. **Deep Link:** `adb shell am start -a android.intent.action.VIEW -d zaxor-spotify://settings -p <package>` (works cold-start and warm-start).

---

## 1. Settings (1 Patch)

| Patch Name | Default | Options | Mechanism & Anchor |
|---|---:|---|---|
| **Settings menu** | ON | `defaultLanguage`: `auto` \| `vi` \| `en` | Hooks concrete `Application.onCreate()` (resolved via manifest superclass walk) and `SpotifyMainActivity.onCreate(Bundle)`, registers translucent deep-link `SpotifySettingsActivity` (`zaxor-spotify://settings`), CrashGuard Safe Mode (3-strike boot guard), Master Pause, localized `ShortcutManager` shortcut, and bilingual Obsidian-Emerald Control Hub. |

## 2. Playback & Audio (15 Patches)

| Patch Name | Default | Toggle Mode | Options / Mechanism |
|---|---:|---|---|
| **Shuffle+ (True random shuffle)** | ON | Live | Options: `replaceShuffleTap` (`false`), `cooldownHours` (`24`). Hooks Cosmos `NativeRouter` holder + Now Playing shuffle button; unbiased `SecureRandom` Fisher-Yates with recently-played cooldown. |
| **Shuffle+ from car & external controls** | OFF | Live | Intercepts `SetShufflingContext` command sender (`SpotifyShufflePlus.onShuffleCommand(Z)Z`) for Android Auto / Bluetooth triggers. |
| **Disable Smart Shuffle default** | ON | Restart | Dynamically resolves `smart_shuffle_as_default_for_liked_songs` and `smart_shuffle_as_default_for_playlist` RemoteConfig getters via `hookRemoteConfigBooleanFlag(...)`. |
| **Auto-skip explicit tracks** | OFF | Live | Observes Esperanto `PlayerBridge` track state and skips non-ad tracks with `explicit == true`. |
| **Auto-skip music videos** | OFF | Live | Observes Esperanto `PlayerBridge` track state and skips non-ad items with `mediaType == "video"`. |
| **Trash Bin (Auto-skip songs & artists)** | ON | Live | Local song/artist blocklist with 5-consecutive-skip loop guard and Spicetify Desktop JSON import/export. |
| **Keep Repeat One across track changes** | ON | Live | Detects manual skips while `repeatingTrack` was true and sends `SetRepeatingTrack(true)` via `PlayerBridge`. |
| **Play a random song from Library** | ON | Live | Quick Tool action fetching Library playlists (with Liked Songs fallback) and starting a random track via `ContextPlayer.Play`. |
| **Sleep timer dial & fade-out** | ON | Live | Interactive circular 5–180 min dial, customizable favorites, End of Track mode, +5 min extend, and smooth 30s fade-out. |
| **A-B section loop** | ON | Live | Marks A/B timestamps on active track, polls playback position (450ms), seeks back to A via `ContextPlayer.SeekTo`, auto-clears on track change. |
| **Audio Studio DSP (EQ, Bass & Loudness)** | ON | Live | Hooks `AudioTrack`/`MediaPlayer.getAudioSessionId()` and `AudioManager.generateAudioSessionId()` (7 sites on 9.2.6) and attaches standard Android `Equalizer` (12 studio presets), `BassBoost`, `LoudnessEnhancer`, and Safe Volume Ceiling. |
| **Native song speed menu (Zephyr)** | ON | Restart | Dynamically hooks `android-zephyr` RemoteConfig boolean flags (`enabled`, `track_context_menu_enabled`). |
| **Play along with other apps** | OFF | Live | Hooks every `OnAudioFocusChangeListener.onAudioFocusChange(I)V` implementation (4 classes on 9.2.6), preserving playback alongside games/maps while pausing automatically for `MODE_IN_CALL` / `MODE_IN_COMMUNICATION` / `MODE_RINGTONE`. |
| **Auto-pause on headset disconnect** | ON | Live | Registers `ACTION_AUDIO_BECOMING_NOISY` broadcast receiver (`RECEIVER_NOT_EXPORTED` on Android 13+) calling `pausePlayback`. |
| **Shake phone to skip or pause** | OFF | Live | Foreground-only accelerometer listener (unregistered on `onActivityPaused`), configurable action (`next`/`play_pause`) and sensitivity (`Low`/`Med`/`High`). |

## 3. Interface & Themes (13 Patches)

| Patch Name | Default | Toggle Mode | Options / Mechanism |
|---|---:|---|---|
| **Restore Home scroll position** | ON | Live | Hooks `viewDataHoldersSize` restore/serialize, `EvoLoadableResource :: startLoop`, carousel `LinkedHashMap`, and `RecyclerView` `HomeListBridge` to fix blank Home after Back and restore vertical & carousel scroll positions. |
| **Home pull-to-refresh** | ON | Restart | Hooks Spotify's built-in Home `SwipeRefreshLayout` feature flag getter via `SpotifyRuntime.shouldEnableHomePullToRefresh(Z)Z`. |
| **Now Playing scroll lock button** | ON | Live | Option: `scrollViewClass` (default `com.spotify.nowplaying.scroll.view.PeekScrollView`). Adds draggable padlock button blocking vertical `MotionEvent` & nested scroll while keeping horizontal swipes smooth. |
| **Custom AMOLED & curated dark palettes** | OFF | Patch-time | Options: `themePreset` (`amoled`, `catppuccin`, `nord`, `dracula`, `tokyo`, `ocean`, `aura_olive`), `customBackgroundHex`. Rewrites XML color resources (871 values) and Compose color surfaces. |
| **Dark & AMOLED Now Playing player** | ON | Live | Hooks `OverlayHidingGradientBackgroundView.setColor(I)V` and mini-player `Drawable.setTint(I)V` through live 7-palette selector `SpotifyPlayerTheme`. |
| **Custom app font & UI scale studio** | OFF | Restart | Applies 6 built-in font styles or SAF-imported `.ttf`/`.otf` font files and 85%–135% text scale across Activity windows. |
| **120Hz / 90Hz high refresh rate** | ON | Live | Selects highest supported `Display.Mode` refresh rate (`preferredDisplayModeId`) on every resumed Activity window. |
| **Hide podcasts & audiobooks shelves** | OFF | Live | Hooks `HomeStructure.sections_` getter preserving `Internal$ProtobufList` concrete type via `mutableCopyWithCapacity(int)` (never hides ad sections). |
| **Hide music video shelves on Home** | OFF | Live | Filters `watch_feed`/`video_carousel`/`music_video` shelves via `SpotifyPlayerTheme.filterHomeSections` (never hides ad sections). |
| **Audio-only mode (Disable Canvas & video)** | OFF | Live | Replaces `MediaCodec`/`MediaCodecList` video decoder calls via `SpotifyMediaFilter` (59 unified media calls across 40 classes). |
| **Minimal data saver (Block cover images)** | OFF | Live | Opt-in live `BitmapFactory`/`ImageDecoder`/`Drawable` decode skipper (preserves `inJustDecodeBounds` measurements). |
| **Screen comfort & OLED night dimmer** | ON | Live | Foreground `FLAG_KEEP_SCREEN_ON`, 1%–60% OLED night brightness dimmer, and non-clickable warm blue-light tint overlay. |
| **Floating X0R quick-access button** | ON | Live | Draggable emerald pill attached to `android.R.id.content` (`SpotifyMainActivity` & non-settings activities). |

## 4. Privacy & Input (6 Patches)

| Patch Name | Default | Toggle Mode | Mechanism |
|---|---:|---|---|
| **Sanitize sharing & copied links** | ON | Live | 4-layer sanitization (`GenerateUrlResponse` → `ShareResult.<init>`, local share URL builder, 1-instruction `ClipData.newPlainText`, Android Share Sheet formatter) stripping `si`, `pi`, `pt`, `utm_*`, `fbclid`, `gclid`, `igshid`, `nd`, `dlsi`. |
| **Offline local listening statistics** | ON | Live | Tracks plays, listening minutes, peak listening hour, and Top 10 tracks/artists 100% locally in `zaxor_spotify_stats` `SharedPreferences`. |
| **Biometric / PIN lock & Recents shield** | OFF | Live | Injects `android.permission.USE_BIOMETRIC`, guards both Spotify and `SpotifySettingsActivity` with standard `BiometricPrompt` (`BIOMETRIC_WEAK \| DEVICE_CREDENTIAL` on API 30+) / custom PIN (excluded from JSON backup & preserved across Reset) + optional `FLAG_SECURE` recents privacy shield. |
| **Double-back to exit** | ON | Live | Hooks `SpotifyMainActivity.onBackPressed()` requiring two Back taps within 2 seconds on task root. |
| **Disable haptic feedback** | OFF | Live | 1-instruction replacement across all 33 `View.performHapticFeedback` call sites + window decor `setHapticFeedbackEnabled(false)`. |
| **Long-press volume keys to skip tracks** | OFF | Live | Hooks `SpotifyMainActivity.dispatchKeyEvent(KeyEvent)` mapping foreground Volume Up/Down long-presses to Next/Previous track. |

## 5. Car, Widgets & System (6 Patches)

| Patch Name | Default | Toggle Mode | Options / Mechanism |
|---|---:|---|---|
| **Fix third-party launchers widgets** | ON | Live | Hooks both legacy `BIND_APPWIDGET` boolean checks AND R8-inlined `PackageManager.checkPermission("android.permission.BIND_APPWIDGET", pkg)` inside `MediaProvider.openFile` on Spotify 9.2.4+/9.2.6+. |
| **Android Auto support (All car hosts)** | OFF | Patch-time | Opt-in: enables `CarAppBinder.getHostValidator` `allowAll`, MediaBrowser admission, 6 root checks, AA root provider, plus targeted Android 11+ `<queries>` intent visibility (`CarAppService` & `MediaBrowserService`, no broad `QUERY_ALL_PACKAGES`). |
| **Orientation lock & car landscape mode** | OFF | Live | Clears portrait lock on `SpotifyMainActivity` in manifest and provides live Auto / Portrait / Landscape / Full-Sensor orientation control. |
| **Custom launcher app name** | OFF | Patch-time | Option: `appName` (`Spotify X0R`). Updates `<application>` and matching activity/alias `android:label`. |
| **Change package name (Side-by-side install)** | OFF | Patch-time | Options: `packageName` (`com.spotify.music.x0r`), `appName` (`Spotify X0R`). Rewrites manifest package, custom permissions, non-prefixed & `@string/` provider authorities, and launcher label in `finalize`. |
| **Disable Play Store auto-updates** | OFF | Patch-time | Sets `android:versionCode="2147483647"` in `AndroidManifest.xml` while restoring the real stock `versionCode` across all 47 `PackageInfo.versionCode` and `getLongVersionCode()` read sites. |
