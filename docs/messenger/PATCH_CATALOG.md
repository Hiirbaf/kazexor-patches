# Messenger X0R — Complete Patch Catalog (`51` Modular Patches)

> 🇻🇳 Xem bản hướng dẫn 100% Tiếng Việt tại [`HUONG_DAN_VI.md`](HUONG_DAN_VI.md).

Target: **Facebook Messenger (`com.facebook.orca`)** — Verified on `589.0.0.118.98` (`versionCode 347826165`, `minSdk 28`, `arm64-v8a`) with forward-compatible structural bytecode matching (`588.1.0.66.98` and experimental unpinned target).

- **Total Modular Patches**: `51` (`34` Default-ON + `17` Opt-In)
- **Extension Module**: `extensions/messenger` (`extensions/messenger.mpe`, pure Java, 12 classes, AnimalSniffer API 26 clean, 0 root dependencies)
- **Control Hub**: `Messenger X0R` 100% pure Vietnamese / English (`Tiếng Việt` / `English` / `Tự động`), configurable at patch time (`Default settings language`), accessible via Messenger Settings banner, optional `⚙ X0R` quick pill on `MainActivity`, localized dynamic launcher shortcut (`zaxor_messenger_x0r_settings`), or cold/warm deep link `zaxor-messenger://settings`.

---

## 1. Setup & Coexistence (`2` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 1 | **Install beside Meta apps** | ON | Patch-time (`ACTIVE`) | Namespaces shared Meta signature permissions (`com.facebook.permission.prod.FB_APP_COMMUNICATION`, `receiver.permission.ACCESS`) in `AndroidManifest.xml` so re-signed Messenger installs cleanly alongside Facebook/Instagram/Threads. |
| 2 | **Restore screens on re-signed builds** | ON | Patch-time (`ACTIVE`) | Restores internal Meta signer verification (`PackageSigners`), FBNS push signature checks, and Threads/Instagram family-link hand-off fallback via `MessengerSignature`. |

## 2. Settings & Control Hub (`1` patch)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 3 | **Settings menu** | ON | Core Hub | Hooks `MessengerApplication.onCreate`, intercepts `M4aAppComponentFactory.instantiateActivity` (bypassing cold-start splash redirect for `MessengerSettingsActivity`), registers `zaxor-messenger://settings` deep link & dynamic launcher shortcut, injects banner in `MessengerMePreferenceActivity` and optional `⚙ X0R` quick pill in `MainActivity`. |

## 3. Privacy & Ghost Mode (`10` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 4 | **Hide read receipts** | ON | Live Toggle | Guards both standard (`MARK_THREAD_AS_SEEN_JOB` / `broadcast_message_seen_internal`) and E2EE MSYS (`SHIMThreadWriterQuery` / `nativeSHIMTransportHybridThreadMarkThreadRead`) read-receipt dispatchers. |
| 5 | **Hide delivery receipts** | Opt-In | Live Toggle | Intercepts `DefaultSendDeliveryReceiptManager` (`send_delivery_receipt_batch`, `/t_dr_batch`) strictly after the batch is drained and `monitor-exit` completes, avoiding monitor leaks and retry backlog pile-up. |
| 6 | **Hide typing indicator** | ON | Live Toggle | Guards `ConversationTypingContext$sendActiveStateRunnable$1` and MSYS E2EE typing indicator emitters via `MessengerRuntime.shouldHideTyping()` / `outgoingTyping(boolean)`. |
| 7 | **Appear offline** | Opt-In | Live Toggle | Suppresses all 4 outbound presence/active-status reporting channels (MQTT presence publish, foreground/background state signals) while preserving inbound green active dots for other contacts. |
| 8 | **View stories anonymously** | ON | Live Toggle | Blocks outbound story-seen network mutations so viewed stories remain unseen on Meta servers. |
| 9 | **Keep & replay Quicksnap & View Once** | ON | Live Toggle | Blocks local + WorkManager + GraphQL `FBQuicksnapMarkSeenMutation` mark-seen on Quicksnap (`MsgrQuicksnapConsumptionRepositoryImpl`), AND blocks Classic (`EphemeralMediaOptimisticWriteHelper`), GraphQL (`UpdateEphemeralMediaStateMutation` + `ExecuteEphemeralMediaAction`), and E2EE MSYS (`SdkViewOnceActionSendBinder` + `MailboxFeature`) expiration/seen reports for View Once. |
| 10 | **Keep unsent messages** | ON | Live Toggle | Intercepts message revocation/unsend delta handlers and flags recalled messages in `MessengerMessageLog`. |
| 11 | **Message log** | ON | Live Toggle | Captures incoming message payloads (including muted conversations) into a bounded, atomic 1,500-entry local JSON store viewable and searchable (diacritic-insensitive, live VI/EN rendering) inside `Messenger X0R`. |
| 12 | **Allow screenshots & screen recording** | ON | Live Toggle (Mutual-Exclusion Guard) | Uses 1-for-1 register- and branch-safe `addWindowFlags`/`setWindowFlags` replacements on ephemeral & Quicksnap viewers (including `X.LmC` & `MsgrInstantsFilterDetailsSheet`), clears `should_block_screenshots` in E2EE `MediaViewFragment`, blocks `ExecuteEphemeralMediaAction` `SCREENSHOT` reports, and wraps Android 14/15 capture/recording callbacks. Automatically yields if `Secure chat` is enabled. |
| 13 | **Secure chat & hide in Recents** | Opt-In | Live Toggle (Mutual-Exclusion Guard) | Enforces `WindowManager.LayoutParams.FLAG_SECURE` on Messenger activities to hide chat content in Recents. Automatically disables `Allow screenshots` via conflict guard with localized notice. |

## 4. Ads & Meta AI (`7` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 13 | **Hide inbox ads** | ON | Live Toggle | Hooks `ThreadListItemSupplierImplementation` and filters out sponsored inbox rows whose `ThreadSummary` carries a non-null `AdContextData` field via cached type-based reflection. |
| 14 | **Remove Meta AI** | ON | Restart Toggle | Dynamically extracts the 7-digit Meta AI MobileConfig flag prefix from `SearchAiagentImplementationsKillSwitch` + `MobileConfigUnsafeContext`, and gates Meta AI FAB, AI/MUSE bottom tabs, AI toolbar button, and AI drawer items. |
| 15 | **Hide AI unread summaries** | ON | Live Toggle | Disables the in-chat Meta AI unread-message summary pill generator. |
| 16 | **Hide AI sticker tools** | ON | Restart Toggle | Hooks dynamic composite plugin gates (supporting Redex-staticized `(L<cls>;)Z` gates & string tables) for `KeyboardlsGeneratedtabCoreKillSwitch` and `GenAiSearchSuggestedRow`. |
| 17 | **Hide inbox & chat promotions** | ON | Restart Toggle | Hooks QuickPromotion threadlist/threadview/MSYS and `EventsQpKillSwitch` composite plugin gates. |
| 18 | **Hide business ad banners & prompts** | ON | Restart Toggle | Hooks `CTMAdsThreadViewBannerImplementation`, `SuggestedReplyKillSwitch`, and `SAYTKillSwitch` composite plugin gates. |
| 19 | **Hide growth & notes upsell prompts** | ON | Restart Toggle | Hooks `FriendingGrowthpromotioninboxunitKillSwitch` and Notes upsell prompt gates. |

## 5. Inbox & Tab Declutter (`9` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 20 | **Hide stories and notes tray** | Opt-In | Restart Toggle | Gates `FriendsInboxUnitKillSwitch` to hide the top Stories & Notes tray in Chats. |
| 21 | **Hide inbox subtabs** | Opt-In | Restart Toggle | Hooks `InboxSubtabsItemSupplierImplementation$onSubscribe$1` via `MessengerRuntime.inboxSubtabsEnabled(boolean)`. |
| 22 | **Hide People You May Know & Friend Requests** | ON | Restart Toggle | Gates `InboxPeopleYouMayKnowSectionKillSwitch`, `InboxPYMKThreadListEndKillSwitch`, and `FriendingFriendrequestinboxunitKillSwitch`. |
| 23 | **Hide Facebook buttons & shortcuts** | ON | Restart Toggle | Dynamically discovers all instance and Redex-staticized `(L<cls>;)Z` gates instantiating Facebook toolbar, Marketplace, Profile, Drawer, and Share-to-Facebook plugins. |
| 24 | **Hide People tab** | Opt-In | Restart Toggle | Hooks `PeopleTabContentImplementation` bottom navigation composite plugin gate. |
| 25 | **Hide Notifications tab** | Opt-In | Restart Toggle | Hooks `JewelTabContentImplementation` bottom navigation composite plugin gate. |
| 26 | **Hide Chat Moments & Reels badge** | ON | Restart Toggle | Hooks `NavigationMomentsfolderKillSwitch` and `ReelsBadgeKillSwitch` composite plugin gates. |
| 27 | **Hide avatar stickers tab** | Opt-In | Restart Toggle | Hooks `KeyboardlsAvatartabCoreKillSwitch` composite plugin gate. |
| 28 | **Hide Customize & Mark-as-read clutter** | Opt-In | Restart Toggle | Hooks `MarkReadMenuItemImplementation` and `ThreadSettingsCustomizeChatActionButton` composite plugin gates. |

## 6. Media & Picker Quality (`7` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 30 | **Send photos at original quality** | ON | Live Toggle | Hooks `DefaultMediaTranscoder` photo transcode pipeline to pass original JPEG payloads up to 20 MiB without destructive downscaling. |
| 31 | **Send videos without re-encoding** | ON | Live Toggle | Hooks `DefaultMediaTranscoder` video size/policy gate to enable direct passthrough up to 25 MiB without recompression. |
| 32 | **Fix videos that won't send (xHE-AAC)** | ON | Live Toggle | Detects xHE-AAC (`audio/mp4a-latm` profile 42) audio tracks before upload and re-encodes only the audio track to AAC-LC using Android's standard `MediaExtractor`/`MediaCodec`/`MediaMuxer`. |
| 33 | **Fix videos in chat heads** | ON | Live Toggle | Overrides `HeroPlayerSetting` / Groot video surface selection inside chat heads to use `TextureView` instead of broken `SurfaceView` overlays. |
| 34 | **Change Photos picker package** | Opt-In | Patch-time Option | Redirects Messenger's Google Photos media-tray shortcut to a user-specified package (e.g. patched Photos). |
| 35 | **Fix Photos picker button not opening** | ON | Patch-time (`ACTIVE`) | Bypasses Meta's fail-closed `SecureContextHelper` `IntentScope` block on `LaunchExternalMediaPickerEvent` and legacy external media pickers. |
| 36 | **Save Quicksnap & View Once media** | ON | Live Toggle + Auto-Save | Attaches a lifecycle-managed draggable `💾 Save / Lưu` pill on `MsgrQuicksnapViewerFragment` (with swipe-aware ViewPager2 Auto-Save) and `EphemeralMediaViewerFragment`, unlocks native Save/Forward on E2EE `MediaViewFragment`, and writes JPEG/PNG/WebP/MP4 via 100% non-root Android `MediaStore`. |

## 7. Conversations & UX (`6` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 37 | **Open links externally** | ON | Live Toggle | Hooks `GetInAppBrowserSkipReason` (`no_capability` / `user_prefers_external`) so links open in the user's system default browser. |
| 38 | **Disable disappearing messages swipe-up** | ON | Live Toggle | Guards `OverScrollActionBehavior` upward overscroll trigger to stop accidental disappearing-mode activation. |
| 39 | **Write longer notes** | ON | Live Chips (60/120/250/500) | Raises `NotesCreationFragment` `InputFilter.LengthFilter.mMax` dynamically to the limit chosen in `Messenger X0R`. |
| 40 | **Hold stories at the end** | Opt-In | Live Toggle | Guards automatic story advancement when the timer or video finishes so users advance manually. |
| 41 | **Play sound in open chat** | Opt-In | Live Toggle | Bridges the dropped in-app sound check in Messenger's message sound picker (`notif_processing` / `Play sound`) to trigger the standard in-app sound while respecting ringer & app sound settings. |
| 42 | **Quicksnap Select All recipients** | ON | Live Toggle | Structurally binds the shared audience Litho component (`mainRows`, `searchRows`, `uiState.isSearchMode`, `isLoadingMore`, `onToggleFn3`, `onLoadMoreFn0`) and attaches a lifecycle-managed draggable `✓ Select All / Chọn tất cả` ↔ `✕ Clear / Bỏ chọn` pill with multi-page auto-pagination to both `MsgrQuicksnapAudiencePickerFragment` and `MsgrQuicksnapListEditorFragment`. |

## 8. Appearance & UX (`5` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 40 | **AMOLED pure black theme** | Opt-In | Live Toggle | Applies `#000000` pure black window & root backgrounds in Night Mode at the Activity lifecycle layer — zero hot-path `Context.getColor` hooks, eliminating CPU spin. |
| 41 | **Liquid glass floating tab bar** | Opt-In | Live Toggle | Event-driven, throttled floating translucent rounded bottom navigation capsule (`GradientDrawable` translucency + elevation) with clean stock drawable/geometry restoration when toggled OFF. |
| 42 | **Enable chat heads & split screen** | ON | Restart Toggle | Bypasses `ActivityManager.isLowRamDevice()` chat-heads block and sets `android:resizeableActivity="true"` in `AndroidManifest.xml`. |
| 43 | **Keep screen awake** | Opt-In | Live Toggle | Applies `WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON` while Messenger activities are active. |
| 44 | **Custom app name** | Opt-In | Patch-time Option | Overrides `android:label` on `<application>` in `AndroidManifest.xml` (default option `"Messenger X0R"`). |

## 9. Tracking & System (`4` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 45 | **Stop analytics & attribution uploads** | ON | Live Toggle | Blocks `Analytics2` upload services/tasks, `XAnalytics` flush timers, and `LatStatusJob` ad attribution sync. |
| 46 | **Stop ad event & dwell time tracking** | ON | Live Toggle | Suppresses `inbox2_vr` visibility impression logging, ad click events, and `fb_ads_fine_grained_dwell` tracking. |
| 47 | **Stop MQTT telemetry & PhoneID sync** | ON | Live Toggle | Drops `/mqtt_health_stats` & `/t_rtc_log` telemetry publishes (falling back to plain MQTT pings) and blocks cross-app Meta `GET_PHONE_ID` package enumeration/broadcasts. |
| 48 | **Spoof package version** | Opt-In | Patch-time Option | Raises `android:versionCode` (default `2147483647`) in `AndroidManifest.xml` to prevent automatic Google Play overwrites. |
