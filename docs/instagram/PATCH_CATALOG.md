# Instagram X0R — Complete Patch Catalog (80 Verified Non-Root Patches)

All 80 patches target `com.instagram.android` (verified on official Meta-signed stable `457.0.0.55.73`, `minSdk 28`, 100% Non-Root). Every default-enabled patch (76 patches) plus all 4 opt-in patches (80/80 total) pass strict `morphe-cli --validate`, `apksigner verify`, and `dexdump -c` on all 35 emitted DEX files.

## 1. Setup & Coexistence (7 patches: 3 default, 4 opt-in)

| Patch Name | Default | Runtime / Build | Mechanism |
|---|---|---|---|
| **Install beside Meta apps** | Yes | Build-time | Namespaces `FB_APP_COMMUNICATION`, `RECEIVER_ACCESS`, and `RECEIVE_ADM_MESSAGE` (`protectionLevel=signature`) in manifest & DEX so patched Instagram installs cleanly alongside Messenger, Facebook, and Threads. |
| **Restore trust on re-signed builds** | Yes | Build-time | Own-certificate-only SHA-256 verification (`isOwnCertificate` / `areBothOwnCertificate`, single active signer via `getApkContentsSigners()`). |
| **Remove build expired popup** | Yes | Toggleable Live | Hooks `snooze_expiration_lockout_manager` (`igParamPReg(9)`) and Tigon build-expiry endpoints. |
| **Disable Play Store auto-updates** | Opt-in | Build-time | Bumps manifest `versionCode` to `2147483647` while rewriting `InstagramSignature.getOriginalVersionCode()` and spoofing `PackageInfo.versionCode` / `getLongVersionCode()` strictly for self. |
| **Clone Instagram side-by-side** | Opt-in | Build-time (`clonePackageName`, `cloneAppName`) | Expands relative `.Component` names, renames package/authorities/permissions and safe package literals so `com.instagram.x0r` installs beside stock Instagram. |
| **microG and GmsCore support** | Opt-in | Build-time | Injects `SPOOFED_PACKAGE_NAME`/`SIGNATURE` metadata and redirects `com.google.android.gms` / `c2dm` strings for de-Googled Android devices. |
| **Custom app name** | Opt-in | Build-time (`appName`) | Overrides launcher `android:label` cleanly in `AndroidManifest.xml` during finalize. |

## 2. Settings & Power Tools (5 patches)

| Patch Name | Default | Mode | Mechanism |
|---|---|---|---|
| **Settings menu** | Yes | Option: `defaultLanguage` (`auto`/`vi`/`en`) | Injects `InstagramSettingsActivity` (no `BROWSABLE` exposure), `Ig4aAppComponentFactory` exact-allowlist cold-start bypass, Obsidian Aurora Glass Hub, floating `⚙ X0R` pill (Home + Login), Settings banner, localized dynamic shortcut, Master Pause, CrashGuard Safe Mode, allowlisted JSON backup/restore, and GPL-3.0 §0 Licenses modal. |
| **Unlock internal Developer Options** | Yes | Toggleable (Restart) | Structural employee/developer gate unlock. |
| **Runtime MobileConfig override engine** | Yes | Toggleable Live | Hooks `__fbt_null__` MobileConfig getters (`Z`, `String`, `J`, `D`) with register-clobber guards and atomic volatile JSON override map swap. |
| **Media and ExoPlayer cache cleaner** | Yes | Tool (Live) | Measures and clears app caches asynchronously on `IO_POOL` with symlink protection. |
| **Offline usage insights** | Yes | Tool (Live) | Tracks persisted `yyyyMMdd` foreground minutes & sessions entirely on-device. |

## 3. Privacy & Ghost Mode (16 patches)

| Patch Name | Default | Mechanism |
|---|---|---|
| **View stories anonymously** | Yes | Hooks `PendingReelSeenStateStore`, `reel_media_owner_id`, and Tigon `/media/seen` endpoints. |
| **View live streams anonymously** | Yes | Blocks Tigon live viewer heartbeat & join beacons. |
| **Hide DM read receipts** | Yes | Intercepts `IGDirectItemSeenMutation`, records local seen IDs at `mark_thread_seen-`, reconciles inbox unread state locally, and gates Tigon `/seen`. |
| **Auto-mark DM read after reply** | Yes | Hooks `DirectThreadFragment.sendTextMessage` to open a 1500ms one-shot read-receipt window on reply. |
| **Hide typing indicator** | Yes | Blocks `indicate_activity` bytecode & Tigon endpoints. |
| **Hide active online status** | Yes | Blocks Tigon `/presence/` & active-status heartbeats. |
| **View Instants anonymously** | Yes | Blocks `IGQuickSnapUpdateSeenStateMutation`. |
| **View disappearing DM media anonymously** | Yes | Blocks Tigon `direct_v2/visual_threads` seen/replay/screenshot beacons. |
| **Block feed and Reels watch history** | Yes | Drops Tigon `clips/write_seen_state`, `feed/seen`, and `watch_time` beacons. |
| **Block screenshot and recording detection** | Yes | Hooks `FileObserver`, `ContentObserver`, Android 14+ `registerScreenCaptureCallback`, and Tigon screenshot endpoints. |
| **Allow screenshots everywhere** | Yes | Redirects `Window.setFlags`/`addFlags` (`INVOKE_SUPER`/`_RANGE` safe) with bidirectional App Lock `FLAG_SECURE` Shield precedence. |
| **Sanitize sharing links** | Yes | Redirects `ClipData.newPlainText`, `ClipboardManager.setText`, Share `Bundle`, and ShareVideo `String` to strip `igsh`/`utm_*`/`fbclid`/`si`. |
| **Custom sharing domain** | Yes | Rewrites copied/shared `instagram.com` links to validated custom embed domains (`kkinstagram.com`, `ddinstagram.com`, etc.). |
| **Open links in external browser** | Yes | Static `startActivityChecked(Context, Intent)` bridge unwrapping `l.instagram.com`/`lm.instagram.com` via strict `java.net.URI` host parsing + `http/https` + `CATEGORY_BROWSABLE`. |
| **PIN app lock and recents shield** | Yes | PBKDF2-HMAC-SHA256 (100,000 iters, 16B `SecureRandom` salt, `MessageDigest.isEqual`, 5-attempt exponential lockout, monotonic `SystemClock.elapsedRealtime()`) opaque lock overlay across both Instagram and `InstagramSettingsActivity` + `FLAG_SECURE` Recents shield. |
| **Per-app HTTP and SOCKS5 proxy** | Yes | Installs a non-root JVM `ProxySelector` configurable via the Security & Proxy modal (secrets excluded from JSON backups). |

## 4. Ads & Meta AI (10 patches)

- **Hide Feed and inline sponsored ads**, **Hide Reels, Stories, and Explore ads**, **Hide suggested posts and netego units**, **Hide paid partnership posts**, **Remove Meta AI and Muse everywhere**, **Hide AI-labeled content**, **Hide Edits badges and Plus promos**, **Skip ad-data consent reminders**, **Hide shopping tags and promos**, **Hide turn-on-notifications prompts** — wired across `FeedItem` JSON parser, `Media` field parser (with confirmed-ad keys & ThreadLocal depth guard), Ad-Pod gate, `"hatch"` share target filter, `QuickPromotion` gate, Pando `LiveTreeJNI` boolean filter, and Tigon network layer.

## 5. Feed & Distraction-Free (8 patches)

- **Following-only Home feed** (in-place void `setFollowingHeader(Map)`), **Hide Home feed completely**, **Hide Reels cards inside Home feed**, **Hide Explore recommendation grid**, **Hide Stories tray on Home**, **Hide suggested stories in tray**, **Hide comments everywhere** (sheet blocker + null-safe UFI state builder), **Hide like counts** (Pando boolean filter).

## 6. Reels Controls (4 patches)

- **Disable Reels completely**, **Stop endless Reels scrolling** (`ViewPager2` input lock + pager gate), **Keep screen on while playing video** (register-safe `setKeepScreenOnBridge(View, boolean)` across 17 call sites), **Conscious Gate and Focus Lock** (persisted daily usage, crisp non-blurred gate with 15-min snooze, 24h cooldown Focus Lock).

## 7. Stories Controls (3 patches)

- **Disable Story swipe-up reply**, **Inspect hidden Story mentions** (`ReelViewerFragment.onCurrentActiveItemBound` local mention logger), **Hide profile Story Highlights**.

## 8. Direct Messages (6 patches)

- **Keep DM scroll position on reply** (`DirectThreadScrollBottomIntoViewportLayoutHelper.afterLayoutChildren` + hardened reply callback), **Hide Notes tray in Direct inbox** (`useComposeInbox` with `invoke-static/range` + Tigon notes endpoint), **Disable Vanish Mode swipe-up** (`RefreshableNestedScrollingParent.setRefreshingDistance`), **Unlimited replay for View Once media** (Tigon visual-media expire/replay block), **Hide suggested accounts in DMs** (Tigon ranked/suggested recipients filter), **Direct-only focus mode** (Tigon + `filterTabs` + `startTab`).

## 9. Media, Instants & Creation (7 patches)

- **Download Posts, Reels, and Stories HD** (`MediaOptionsOverflowHelper`, `ReelOptionsOverflowHelper`, `ClipsOrganicMoreOptionsHelper`, Scoped Storage `MediaStore` `IS_PENDING` 1→0 + orphan cleanup + HTTPS Meta CDN allowlist + 250 MB cap), **View and save HD profile pictures** (`UserDetailFragment` + avatar long-press), **Save Instants to gallery and vault** (QuickSnap structural capture + vault), **External downloader handoff** (Posts/Stories/Reels handoff), **High-quality photo and Story uploads** (`Bitmap.compress` static bridge boosting quality to 100%), **Preserve post caption draft fix** (register-liveness-verified Compose draft saver gated on `isActive(PRESERVE_POST_CAPTION)`), **Passive follower snapshot tracker** (hooked cleanly after `check-cast ..., FollowRowState` with non-destructive read + explicit Commit & Compare).

## 10. Appearance & Display (9 patches)

- **True AMOLED pure-black theme** (reversible overlay + `BasePrismColors`/`V2` `composeBlack` matching both 32-bit & 64-bit R8 Compose literals), **Custom Accent Color Studio** (live hub/pill/banner tinting), **Liquid Glass navigation bar** (reversible pill styling + `getEnforceTextureView`), **Customize bottom navigation tabs** (`filterTabs` + working `startTab`), **Force SDR display mode** (`Window.setColorMode` static bridge across 6 call sites), **High refresh rate display lock** (reversible `preferredDisplayModeId`), **AMOLED night dimmer and blue filter** (reversible touch-transparent tint), **Custom Home header text** (reversible action bar title replacement), **Suppress noisy refresh error toasts** (`Toast` subclass `show()` gate, off by default in settings).

## 11. Telemetry & System (5 patches)

- **Block Analytics2 and AD_ID trackers**, **Disable background diagnostics bloat**, **Force clean notification grouping** (26 void builder/notify call sites with zero register widening), **Reduce background wake-ups** (Tigon prefetch/sync gate), **Hide Repost and clutter action buttons** (Pando UFI filter).
