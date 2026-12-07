# Threads X0R — Reverse Engineering & Ecosystem Research (`com.instagram.barcelona` `457.0.0.57.74`)

## 1. Target APK Anatomy (Verified Statically)

| Property | ARM64 (`arm64-v8a`) | x86_64 (`x86_64`) |
| :--- | :--- | :--- |
| Package Name | `com.instagram.barcelona` | `com.instagram.barcelona` |
| Official Version Name | `457.0.0.57.74` | `457.0.0.57.74` |
| Official Version Code | `512708498` | `512708510` |
| Distribution Format | Official Meta-signed Split XAPK (3 modules) | Official Meta-signed Split XAPK (3 modules) |
| Min / Target SDK | `minSdk 28` / `targetSdk 37` (`compileSdk 37`) | `minSdk 28` / `targetSdk 37` (`compileSdk 37`) |
| Stock XAPK SHA-256 | `2fc689721fa6754ee7eaf50a1314e8f3493ae398aa6c367c971531fbf8df9464` | `d801002d09fa812a413bb0e602d332e63a04945fb2ecfff0189400b3db368334` |
| DEX Structure | 20 original DEX files (`143,344–143,351` classes) | 20 original DEX files (`143,351` classes) |
| Main Entry Activity | `com.instagram.barcelona.mainactivity.BarcelonaActivity` (extends `com.instagram.base.activity.IgFragmentActivity`) | Same |

### Verified Bytecode Hook Anchors (Zero Hardcoded `LX/*` Profiles)
Every single one of the **58** Threads X0R patches resolves targets dynamically via structural fingerprints, Pando TreeJNI field hashes, string anchors, or framework call-site scans:

1. **Feed Page & Post Filtering (`FeedPageFilterPatch` + `FilterFeedPostsPatch` + `HideFeedTrendsPromoPatch`)**:
   - Intercepts Threads' feed page parser (`text_post_app_timeline` / Pando item models) and hydrates typed getters dynamically by exact Java `String.hashCode()` Pando keys:
     - `TextPostAppInfo`: `is_ghost_post` (`0xa8337285`), `share_info` (`0x9568e10e`), `link_preview_attachment` (`0x7898ae5f`)
     - `ShareInfo`: `reposted_post` (`0x8b04e78d`), `quoted_post` (`0x49216117`), `quoted_attachment_post` (`0x603b4d65`)
     - `Media`: `gen_ai_detection_method` (`Media.A1f()` → `LX/9el;.BOG()Ljava/lang/String;`, filtering out GraphQL `Tree.getTypeName()` and `NONE`/`UNKNOWN`/`*_UNSPECIFIED` values), author `User` (`is_verified` hash)
   - Also intercepts feed unit-type classification to suppress Trends / Topic clusters, Meta AI feed units, promo cards, and sponsored units cleanly without empty list gaps.

2. **Triple-Layer DM Ghost Mode (`DmGhostModePatches.kt`)**:
   - **Hide Typing Indicator**: Resolves outgoing typing mutation dispatcher via `"BcnPublishTypingIndicatorEventMutation"` + `"slide_publish_typing_indicator_event_mutation"` (`V` return) and injects a fast `DmGhostMode.blockTypingIndicator()` guard.
   - **Hide Read Receipts (3 layers)**:
     1. Slide read receipt processor (`"BcnMarkThreadReadMutationProcessor"`): locates the exact packed/sparse switch arm key inside coroutine `invokeSuspend`, traces the exact `$t` argument register passed to `<init>` to find the unique void processor (`LX/8qv;->EjH`), and invokes the Slide `LX/QmL;->E9G(null)` completion callback before returning early so `SendMutationManager` never stalls.
     2. Slide active-in-thread presence beacon (`"BcnMarkUserActiveInThreadProcessor"`, `LX/8xj;->EjH`): void guard invoking `LX/QmL;->E9G(null)` before `return-void`.
     3. Direct legacy seen dispatcher (`"mark_thread_seen-"`): void guard at method entry.

3. **Spoilers, Video Looping, Meta AI Upsells & UI-Only Verified Badges**:
   - **Auto-reveal spoiler text**: Matches `"SpanUtil::addSpoilerAnnotation"` (`V` return) and short-circuits spoiler annotation creation when enabled.
   - **Disable video looping**: Matches HeroPlayer `setLooping(Z)V` via `"HeroServicePlayer.setLooping"` + `"Set Looping"` and gates the boolean parameter through `VideoLooping.shouldLoop(Z)Z`.
   - **Hide Meta AI prompts**: Matches upsell eligibility check via `"ask_meta_ai_post_upsell_lifetime_count"` + `"ask_meta_ai_post_upsell_last_seen_time_ms"` (`Z` return) plus feed-unit filtering.
   - **Hide verified badges (UI-only)**: Hooks Jetpack Compose `InlineTextContentKt.appendInlineContent` (`LX/6wR;->A00`) via `VerifiedBadges.shouldSuppressInlineId(id)` on `"verified_badge"` (covering all 4 Compose badge renderers with zero false positives) plus multi-author array builders (`LX/5TE;->A00`), without mutating `User.isVerified()`.

4. **Window, Display, Haptics, Font Scale & Security Hooks (`SecurityAndSystemPatches.kt`)**:
   - Hooks `IgFragmentActivity.attachBaseContext(Context)` for independent in-app UI font scaling (`80%–135%`) and `IgFragmentActivity.onBackPressed()` for Double-back to exit (respecting `FragmentManager`, `SupportFragmentManager`, and `OnBackPressedDispatcher`).
   - Relaxes `BarcelonaActivity`'s manifest `android:screenOrientation` to `"unspecified"` (preserving stock portrait at runtime while the toggle is off) so Android 12L+/14+ split-screen and tablet landscape work without letterboxing.
   - Reroutes `Window.setFlags(II)V`, `Window.addFlags(I)V`, and `SurfaceView.setSecure(Z)V` call sites to `WindowSecurityHook` (strict mutual-exclusion: pause-immune `App lock` and `Recents & screenshot privacy shield` ALWAYS override `Allow screenshots everywhere`).
   - Reroutes all `View.performHapticFeedback(I/II)Z` call sites to `HapticBlocker`.
   - Registers `ThreadsWindowController` (`Application.ActivityLifecycleCallbacks`) with strict per-`Window`/`Activity` ownership tracking (disabling any toggle never clobbers stock Threads flags), pause-immune `PBKDF2WithHmacSHA256` (`100k` iters) + BiometricPrompt (`BIOMETRIC_STRONG`) App Lock with 5-attempt exponential lockout and `dismissForLock()` deep-link immunity, `SettingsDialog` `FLAG_SECURE` + `FLAG_KEEP_SCREEN_ON` + live Night Dimmer, and host/port-pinned app-scoped HTTP/HTTPS proxy (feeds Meta Tigon's `TigonMNSServiceHolder` / `TigonServiceLayer` without clobbering Android system Wi-Fi proxy when disabled).

5. **Meta Redex DEX vs Android SDK `d8` (`R8 8.10.9-dev`)**:
   - Just like Meta's Messenger APK, Threads `457.0.0.57.74` ships Redex-optimized stock DEX files that trigger an internal `NullPointerException` inside SDK Build-Tools `36.0.0`'s `d8` when passed the unmodified stock `classes.dex`.
   - Therefore, bytecode verification uses a strict 4-layer pipeline:
     1. Morphe `--validate` structural bytecode verifier during patching,
     2. Android SDK `dexdump -c` across **every single DEX file** (all 22–23 DEXes, `0` failures),
     3. Android SDK `d8 --min-api 28` specifically on our newly generated extension & modified-class DEXes (`0` errors), and
     4. Real on-device Android ART `cmd package compile -m verify -f` (`dex2oat`, `Success`) + live UI & Logcat verification.

---

## 2. Upstream Ecosystem Comparison

| Upstream Bundle | Patches | Target Version | License | Absorbed & Upgraded in `Threads X0R` (`58` Patches) |
| :--- | :---: | :--- | :--- | :--- |
| `SysAdminDoc/HushThreads` | 34 | `457.0.0.57.74` | GPL-3.0 | 100% parity (34/34, verified at `c031846` / `v0.0.19`) + 100% Vietnamese l10n (`551` entries) + `zaxor-threads://settings` deep link + dynamic accent UI + expanded categories (`Security`, `Display`) |
| `zeldrisho/morphe-patches` | 6 | `453.0.0.56.79` | GPL-3.0 | 100% parity (Hide ads, Remove AD_ID, Change package name, Change app name, Hide suggested users, Sanitize sharing links) — upgraded to `457.0.0.57.74` |
| `durgesh0505/chiggi_morphe_patches` | 4 | `434.0.0.41.74` | GPL-3.0 | 100% parity (Hide ads, Remove AD_ID, Change package name, Change app name) — upgraded to `457.0.0.57.74` |
| `MrxSiN/ThreadsHideAds` & `kareemlukitomo/morphe-patches` | — | Legacy | GPL-3.0 | Cross-checked ad-removal & feed-unit anchors |
| **Threads X0R Original Innovations** | **+24** | **`457.0.0.57.74`** | **GPL-3.0** | DM Ghost Mode (Read Receipts + Typing), Feed Post Filter (Keywords/#/@/Regex/Reposts/Quotes/Links/AI/Ghost/Verified), Hide Feed Trends & Promo, Hide Meta AI Prompts, Auto-Reveal Spoilers, Disable Video Looping, Custom Share Domain (`vxthreads.net`/`fixthreads.net`), Hide Verified Badges (UI-only), 6 Curated Dark Theme Palettes, 9 Accent Colors (+ Material You), Biometric + Salted SHA-256 PIN App Lock, Recents Privacy Shield, Allow Screenshots Everywhere, Per-App HTTP Proxy, 120Hz/90Hz Refresh Rate, Disable HDR Boost, OLED Night Dimmer & Warm Filter, Independent UI Font Scale, Keep Screen Awake, Disable Haptic Feedback, Landscape & Split-Screen, Double-Back to Exit, Remove Invasive Permissions (8 manifest perms), In-App Language Switcher (12 langs incl. 100% Vietnamese), Local Session Filter Stats & Safe Media Cache Cleaner |
