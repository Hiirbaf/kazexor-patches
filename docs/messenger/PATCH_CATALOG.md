# Messenger X0R — Complete Patch Catalog (`96` Modular Patches • Wave 2 Morphe Ultimate)

> 🇻🇳 Xem bản hướng dẫn 100% Tiếng Việt tại [`HUONG_DAN_VI.md`](HUONG_DAN_VI.md).

Target: **Facebook Messenger (`com.facebook.orca`)** — Verified on `589.0.0.118.98` (`versionCode 347826165`, `minSdk 28`, `arm64-v8a`) with forward-compatible structural bytecode matching (`0` hardcoded `LX/*` class names, `0` hardcoded MobileConfig/FRSC IDs, forward-compatible with `588.1.0.66.98` and newer builds).

- **Total Modular Patches**: `96` (`77` Default-ON + `19` Opt-In)
- **Extension Module**: `extensions/messenger` (`extensions/messenger.mpe`, pure Java, 16 classes, 95 `MessengerPatchFeature` entries synced 1:1 with Kotlin `MessengerFeatureId`, AnimalSniffer API 26 clean, `0` root dependencies)
- **Control Hub**: `Messenger X0R` 100% pure Vietnamese / English (`Tiếng Việt` / `English` / `Tự động`), configurable at patch time (`-O defaultLanguage=vi`), accessible via Messenger Settings banner, optional `⚙ X0R` quick pill on `MainActivity`, localized dynamic launcher shortcut (`zaxor_messenger_x0r_settings`), or cold/warm deep link `zaxor-messenger://settings`.

---

## 1. Setup & Coexistence (`5` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 1 | **Install beside Meta apps** | ON | Patch-time (`ACTIVE`) | Namespaces shared Meta signature permissions (`com.facebook.permission.prod.FB_APP_COMMUNICATION`, `receiver.permission.ACCESS`) in `AndroidManifest.xml` so re-signed Messenger installs cleanly alongside Facebook/Instagram/Threads. |
| 2 | **Restore screens on re-signed builds** | ON | Patch-time (`ACTIVE`) | Restores internal Meta signer verification (`PackageSigners`), FBNS push signature checks, and Threads/Instagram family-link hand-off fallback via `MessengerSignature`. |
| 3 | **Skip passkey sign-in** | ON | Live Toggle | Guards CredentialManager / FIDO passkey login entrypoints on re-signed builds so sign-in falls back cleanly to password or device approval instead of looping on attestation failures. |
| 4 | **Keep chat pop-ups** | ON | Live Toggle | Prevents Messenger's notification channel updater from demoting message channel importance to silent and restores heads-up importance unless manually lowered by the user. |
| 5 | **Keep a renamed copy working** | ON | Patch-time (`ACTIVE`) | Rewrites hardcoded `com.facebook.orca` package checks in encrypted backup prefs, TAM attachment URI guards, and push dedup providers via `MessengerCloneCompat` so cloned packages run cleanly. |

## 2. Settings & Control Hub (`1` patch)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 6 | **Settings menu** | ON | Core Hub | Hooks `MessengerApplication.onCreate`, intercepts `M4aAppComponentFactory.instantiateActivity` (bypassing cold-start splash redirect for `MessengerSettingsActivity`), registers `zaxor-messenger://settings` deep link & localized dynamic shortcut, injects Settings banner, optional `⚙ X0R` quick pill, and Wave 2 control modals (Hidden Words, Auto Reply, Custom Home Header, Refresh Rate, Story Ring Thickness, Bubbles Mode, Hidden Tabs). |

## 3. Privacy & Ghost Mode (`21` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 7 | **Hide read receipts** | ON | Live Toggle | Guards both standard (`MARK_THREAD_AS_SEEN_JOB` / `broadcast_message_seen_internal`) and E2EE MSYS (`SHIMThreadWriterQuery` / `nativeSHIMTransportHybridThreadMarkThreadRead`) read-receipt dispatchers. |
| 8 | **Hide delivery receipts** | Opt-In | Live Toggle | Intercepts `DefaultSendDeliveryReceiptManager` (`send_delivery_receipt_batch`, `/t_dr_batch`) strictly after the batch is drained and `monitor-exit` completes, avoiding monitor leaks and retry backlog pile-up. |
| 9 | **Hide typing indicator** | ON | Live Toggle | Guards `ConversationTypingContext$sendActiveStateRunnable$1` and MSYS E2EE typing indicator emitters via `MessengerRuntime.shouldHideTyping()` / `outgoingTyping(boolean)`. |
| 10 | **Appear offline** | Opt-In | Live Toggle | Suppresses all 4 outbound presence/active-status reporting channels (MQTT presence publish, foreground/background state signals) while preserving inbound green active dots for other contacts. |
| 11 | **View stories anonymously** | ON | Live Toggle | Blocks outbound story-seen network mutations so viewed stories remain unseen on Meta servers. |
| 12 | **Keep & replay Quicksnap & View Once** | ON | Live Toggle | Blocks local + WorkManager + GraphQL `FBQuicksnapMarkSeenMutation` mark-seen on Quicksnap (`MsgrQuicksnapConsumptionRepositoryImpl`), AND blocks Classic (`EphemeralMediaOptimisticWriteHelper`), GraphQL (`UpdateEphemeralMediaStateMutation` + `ExecuteEphemeralMediaAction`), and E2EE MSYS (`SdkViewOnceActionSendBinder` + `MailboxFeature`) expiration/seen reports for View Once. |
| 13 | **Keep unsent messages** | ON | Live Toggle | Intercepts message revocation/unsend delta handlers and flags recalled messages in `MessengerMessageLog`. |
| 14 | **Message log** | ON | Live Toggle | Captures incoming message payloads (including muted conversations) into a bounded, atomic 1,500-entry local JSON store viewable and searchable (diacritic-insensitive, live VI/EN rendering) inside `Messenger X0R`. |
| 15 | **Allow screenshots & screen recording** | ON | Live Toggle (Mutual-Exclusion Guard) | Uses 1-for-1 register- and branch-safe `addWindowFlags`/`setWindowFlags` replacements on ephemeral & Quicksnap viewers, clears `should_block_screenshots` in E2EE `MediaViewFragment`, blocks `ExecuteEphemeralMediaAction` `SCREENSHOT` reports, and wraps Android 14/15 capture/recording callbacks. Automatically yields if `Secure chat` is enabled. |
| 16 | **Secure chat & hide in Recents** | Opt-In | Live Toggle (Mutual-Exclusion Guard) | Enforces `WindowManager.LayoutParams.FLAG_SECURE` on Messenger activities to hide chat content in Recents. Automatically disables `Allow screenshots` via conflict guard with localized notice. |
| 17 | **Block Meta AI chats** | ON | Live Toggle | Intercepts thread-open dispatchers for Meta AI and AI studio bot thread IDs from search, links, and chat list so AI threads cannot accidentally open. |
| 18 | **Stop nearby Wi-Fi & Bluetooth scans** | ON | Live Toggle | Cancels background Wi-Fi/BLE/location scan schedulers and masks connected SSID/BSSID reads while exempting active WebRTC call diagnostics. |
| 19 | **Quiet incoming calls** | ON | Live Toggle | Gates incoming call ringtone (`"Maybe start ringing"`), vibration (`"Maybe start vibrate"`), and full-screen intent takeover while leaving Answer/Decline controls in the notification shade. |
| 20 | **Notify for restricted chats** | ON | Live Toggle | Overrides the restricted-thread notification suppression check so incoming messages from restricted accounts alert normally while keeping online status and read receipts hidden. |
| 21 | **Hide pictures on Blocked list** | ON | Live Toggle | Masks avatar image URLs/drawables inside the Privacy & Safety Blocked accounts screen while keeping display names and Unblock actions intact. |
| 22 | **Show 40-character recovery code** | ON | Live Toggle | Dynamically resolves `"Generate 40-character code"` from `assets/strings/default.frsc` and forces the 40-character E2EE recovery code option visible inside Message Storage settings. |
| 23 | **Hide messages with chosen words** | ON | Live Toggle + Keywords Modal | Hooks both thread-row preview strings and message-body string resolvers plus incoming notifications to mask matching user-configured keywords as `[đã ẩn]`/`[hidden]` locally. |
| 24 | **Ask before messaging strangers** | ON | Live Toggle | Holds the first Send tap in 1-on-1 conversations with non-friends (`CAN_REQUEST` / `OUTGOING_REQUEST`, checking inbound sender match) with a 5-second second-tap confirmation window. |
| 25 | **Hide call buttons** | ON | Live Toggle | Walks chat header / business bar / New Message action lists (depth-2 recursive match across wrapper holders) and strips audio/video call buttons. |
| 26 | **Ask before a call** | ON | Live Toggle | Wraps audio/video call button click handlers (including Kotlin `Function0` unwrapping) with a localized confirmation dialog before placing any call. |
| 27 | **Clear unread locally without sending Seen** | ON | Live Toggle | Tracks locally cleared unread timestamps in `MessengerPrivacySafetyHelpers`, reconciles `CURRENTLY_SUPPRESSED_UNREAD` with `Mark as unread` & server-side read clears, and adjusts unread badge counts via `invoke-static/range` without transmitting Seen receipts. |

## 4. Ads & Meta AI (`7` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 28 | **Hide inbox ads** | ON | Live Toggle | Hooks `ThreadListItemSupplierImplementation` and filters out sponsored inbox rows whose `ThreadSummary` carries a non-null `AdContextData` field via cached type-based reflection. |
| 29 | **Remove Meta AI** | ON | Restart Toggle | Dynamically extracts the 7-digit Meta AI MobileConfig prefix from `SearchAiagentImplementationsKillSwitch` + `MobileConfigUnsafeContext`, gates Meta AI FAB/tabs/toolbar/drawer, and filters `@Meta AI` mention suggestions via zero-scratch `filterAiMentionState`. |
| 30 | **Hide AI unread summaries** | ON | Live Toggle | Disables the in-chat Meta AI unread-message summary pill generator. |
| 31 | **Hide AI sticker tools** | ON | Restart Toggle | Hooks dynamic composite plugin gates (supporting Redex-staticized `(L<cls>;)Z` gates & string tables) for `KeyboardlsGeneratedtabCoreKillSwitch` and `GenAiSearchSuggestedRow`. |
| 32 | **Hide inbox & chat promotions** | ON | Restart Toggle | Hooks QuickPromotion threadlist/threadview/MSYS and `EventsQpKillSwitch` composite plugin gates. |
| 33 | **Hide business ad banners & prompts** | ON | Restart Toggle | Hooks `CTMAdsThreadViewBannerImplementation`, `SuggestedReplyKillSwitch`, and `SAYTKillSwitch` composite plugin gates. |
| 34 | **Hide growth & notes upsell prompts** | ON | Restart Toggle | Hooks `FriendingGrowthpromotioninboxunitKillSwitch` and Notes upsell prompt gates. |

## 5. Inbox & Tab Declutter (`18` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 35 | **Hide stories and notes tray** | Opt-In | Restart Toggle | Gates `FriendsInboxUnitKillSwitch` AND collapses the residual empty tray spacer height when enabled. |
| 36 | **Hide inbox subtabs** | Opt-In | Restart Toggle | Hooks `InboxSubtabsItemSupplierImplementation$onSubscribe$1` via `MessengerRuntime.inboxSubtabsEnabled(boolean)`. |
| 37 | **Hide People You May Know & Friend Requests** | ON | Restart Toggle | Gates `InboxPeopleYouMayKnowSectionKillSwitch`, `InboxPYMKThreadListEndKillSwitch`, and `FriendingFriendrequestinboxunitKillSwitch`. |
| 38 | **Hide Facebook buttons & shortcuts** | ON | Restart Toggle | Dynamically discovers all instance and Redex-staticized `(L<cls>;)Z` gates instantiating Facebook toolbar, Marketplace, Profile, Drawer, and Share-to-Facebook plugins. |
| 39 | **Hide People tab** | Opt-In | Restart Toggle | Hooks `PeopleTabContentImplementation` bottom navigation composite plugin gate. |
| 40 | **Hide Notifications tab** | Opt-In | Restart Toggle | Hooks `JewelTabContentImplementation` bottom navigation composite plugin gate. |
| 41 | **Hide Chat Moments & Reels badge** | ON | Restart Toggle | Hooks `NavigationMomentsfolderKillSwitch` and `ReelsBadgeKillSwitch` composite plugin gates. |
| 42 | **Hide avatar stickers tab** | Opt-In | Restart Toggle | Hooks `KeyboardlsAvatartabCoreKillSwitch` composite plugin gate. |
| 43 | **Hide Customize & Mark-as-read clutter** | Opt-In | Restart Toggle | Hooks `MarkReadMenuItemImplementation` and `ThreadSettingsCustomizeChatActionButton` composite plugin gates. |
| 44 | **Hide recent photo card** | ON | Live Toggle | Suppresses the composer's quick-send popup card suggesting the latest screenshot or camera roll photo. |
| 45 | **Hide Instants + button** | ON | Live Toggle | Suppresses the floating right-edge Instants/Quicksnap `+` FAB in inbox and under chat heads. |
| 46 | **Hide Create story tile** | ON | Live Toggle | Filters the "Create story" leading tile out of the Stories & Notes tray list while keeping friends' stories intact. |
| 47 | **Hide games in calls** | ON | Live Toggle | Gates in-call games entrypoints in video call action menus and sharing lists. |
| 48 | **Hide new message button** | ON | Live Toggle | Hides the top-bar New Message / Compose icon while keeping search-based conversation creation working. |
| 49 | **Hide View profile in empty chat** | ON | Live Toggle | Filters the "View profile" CTA button on empty conversation intro headers. |
| 50 | **Hide Suggested, Recent Reels & Strangers in Search** | ON | Live Toggle | Filters null-state suggestions, recently viewed Reels, AI bots, and non-friend stranger rows out of Search results. |
| 51 | **Keep the search bar** | ON | Restart Toggle | Forces the full-width search bar at the top of the Chats inbox instead of collapsing it into a toolbar magnifying glass icon. |
| 52 | **Restore old emoji drawer & keep emoji search** | ON | Restart Toggle | Gates Meta's redesigned emoji drawer (`A06()Z` + plugin gates) to restore the classic emoji picker and keep search scoped to Emoji rather than jumping to Stickers. |

## 6. Media & Picker Quality (`12` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 53 | **Send photos at original quality** | ON | Live Toggle | Hooks `DefaultMediaTranscoder` photo transcode pipeline to pass original JPEG payloads up to 20 MiB without destructive downscaling, preserving EXIF orientation. |
| 54 | **Send videos without re-encoding** | ON | Live Toggle | Hooks `DefaultMediaTranscoder` video size/policy gate to enable direct passthrough up to 25 MiB without recompression. |
| 55 | **Fix videos that won't send (xHE-AAC)** | ON | Live Toggle | Detects xHE-AAC (`audio/mp4a-latm` profile 42) audio tracks before upload (overflow-safe 64-bit `sefd` box walker + guaranteed temp cleanup) and remuxes only audio to AAC-LC via standard `MediaCodec`/`MediaMuxer`. |
| 56 | **Fix videos in chat heads** | ON | Live Toggle | Overrides `HeroPlayerSetting` / Groot video surface selection inside chat heads to use `TextureView` instead of broken `SurfaceView` overlays. |
| 57 | **Change Photos picker package** | Opt-In | Patch-time Option | Redirects Messenger's Google Photos media-tray shortcut to a user-specified package (e.g. patched Photos). |
| 58 | **Fix Photos picker button not opening** | ON | Patch-time (`ACTIVE`) | Bypasses Meta's fail-closed `SecureContextHelper` `IntentScope` block on `LaunchExternalMediaPickerEvent` and legacy external media pickers. |
| 59 | **Save Quicksnap & View Once media** | ON | Live Toggle + Auto-Save | Attaches a lifecycle-managed draggable `💾 Save / Lưu` pill on `MsgrQuicksnapViewerFragment` (with StateFlow swipe-aware Auto-Save) and `EphemeralMediaViewerFragment`, unlocks native Save/Forward on E2EE `MediaViewFragment`, and writes JPEG/PNG/WebP/MP4 via 100% non-root Android `MediaStore`. |
| 60 | **Save any story** | ON | Live Toggle | Unlocks Messenger's native Save menu item inside the `⋮` More options sheet on other people's photo and video stories. |
| 61 | **Save voice messages you play** | ON | Live Toggle | Intercepts played audio message playback streams and exports them via non-root `MediaStore` to `Recordings/Messenger` with SHA-256 deduplication. |
| 62 | **Offer View once in every chat** | ON | Live Toggle | Forces the gallery picker's View Once toggle available across standard, E2EE, and group conversations. |
| 63 | **Paste photo into composer** | ON | Live Toggle | Routes non-GIF clipboard/keyboard-pasted images into Messenger's media editor for preview & captioning instead of instant send. |
| 64 | **Custom chat & notification sounds** | Opt-In | Live Toggle | Hooks Messenger's sound resource resolver for send, sent, in-app, and incoming message audio cues to support custom user audio files. |

## 7. Conversations, Links & Notes (`11` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 65 | **Open links externally** | ON | Live Toggle | Hooks `GetInAppBrowserSkipReason` (`no_capability` / `user_prefers_external`) so links open in the user's system default browser. |
| 66 | **Disable disappearing messages swipe-up** | ON | Live Toggle | Guards `OverScrollActionBehavior` upward overscroll trigger to stop accidental disappearing-mode activation. |
| 67 | **Write longer notes** | ON | Live Chips (`60`/`120`/`250`/`500`) | Raises `NotesCreationFragment` `InputFilter.LengthFilter.mMax` dynamically to the limit chosen in `Messenger X0R`. |
| 68 | **Hold stories at the end** | Opt-In | Live Toggle | Guards automatic story advancement when the timer or video finishes so users advance manually. |
| 69 | **Play sound in open chat** | Opt-In | Live Toggle | Bridges the dropped in-app sound check in Messenger's message sound picker (`notif_processing` / `Play sound`) while respecting ringer & app sound settings. |
| 70 | **Quicksnap Select All recipients** | ON | Live Toggle | Structurally binds the shared audience Litho component (`mainRows`, `searchRows`, `uiState.isSearchMode`, `isLoadingMore`, `onToggleFn3`, `onLoadMoreFn0`) and attaches a draggable `✓ Select All / Chọn tất cả` ↔ `✕ Clear / Bỏ chọn` pill with multi-page auto-pagination to both `MsgrQuicksnapAudiencePickerFragment` and `MsgrQuicksnapListEditorFragment`. |
| 71 | **Typing indicator in chat list** | ON | Restart Toggle | Enables Messenger's native inbox-row typing indicator flag so typing status renders directly on chat previews. |
| 72 | **Preview chats on long press & bigger preview** | ON | Restart Toggle | Enables Redex-staticized long-press chat peeking (reading without sending Seen), expands preview sheet height to `65%`, and unlocks vertical drag-to-scroll. |
| 73 | **Bold and italic text** | ON | Live Toggle | Adds **Bold / Đậm** and **Italic / Nghiêng** actions to the composer text-selection ActionMode using universal Unicode Mathematical Alphanumeric characters. |
| 74 | **Auto reply to messages** | ON | Live Toggle + Rules Modal | Dispatches automatic replies via Android notification `RemoteInput` on a bounded `ThreadPoolExecutor` (works on E2EE) with keyword filtering, per-chat cooldown, self-echo prevention, and burst cap. |
| 75 | **Hide Your story when sharing** | ON | Live Toggle | Strips Messenger's "Your story" direct share target from the Android Share sheet and Send-to list to prevent accidental public story posts. |

## 8. Appearance & Performance (`17` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 76 | **AMOLED pure black theme** | Opt-In | Live Toggle | Applies `#000000` pure black window & root backgrounds in Night Mode at the Activity lifecycle layer — zero hot-path `Context.getColor` hooks, eliminating CPU spin. |
| 77 | **Liquid glass floating tab bar** | Opt-In | Live Toggle | Event-driven, throttled floating translucent rounded bottom navigation capsule (`GradientDrawable` translucency + elevation) with clean stock drawable/geometry restoration when toggled OFF. |
| 78 | **Enable chat heads & split screen** | ON | 3-Way Chips (`Chat Heads`/`Android Bubbles`/`Stock`) | Bypasses `ActivityManager.isLowRamDevice()`, adds 3-way floating mode selector (`chat_heads` / `bubbles` / `stock`), and sets `android:resizeableActivity="true"` in `AndroidManifest.xml`. |
| 79 | **Keep screen awake** | Opt-In | Live Toggle | Applies `WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON` while Messenger activities are active. |
| 80 | **Custom app name** | Opt-In | Patch-time Option | Overrides `android:label` on `<application>` in `AndroidManifest.xml` (default option `"Messenger X0R"`). |
| 81 | **Hide Stories tab** | ON | Restart Toggle | Removes the Stories tab from the bottom navigation bar list via `MessengerAppearanceNavHelpers`. |
| 82 | **Show hidden bottom tabs (Menu / Settings / Instants)** | ON | Restart Toggle + Per-Tab Chips | Safely clones read-only Kotlin `ListBuilder` tab lists into fresh mutable `ArrayList` and restores selected hidden Menu/People/Settings/Instants tabs (bounded BFS `visitedCount < 64`). |
| 83 | **Hide tab labels** | ON | Restart Toggle | Clears visible text under bottom navigation icons while preserving `contentDescription` for TalkBack accessibility. |
| 84 | **Hide tab badges** | ON | Restart Toggle | Suppresses red unread dots and badge counters on bottom bar items and the top Facebook button. |
| 85 | **Use system emoji** | ON | Restart Toggle | Hooks all `{Typeface, File}` bundled-font holders (skipping `/system/fonts/` and preserving the Like thumbs-up glyph) so Android renders native system emoji. |
| 86 | **Allow landscape** | ON | Restart Toggle | Removes portrait-only `screenOrientation` locks from Messenger activities so orientation follows Android's system auto-rotate setting. |
| 87 | **Screen refresh rate** | ON | Live Chips (`Max`/`120Hz`/`90Hz`/`60Hz`/`System`) | Applies `preferredDisplayModeId` on Activity windows for the selected refresh rate and cleanly restores `preferredDisplayModeId = 0` when set to System. |
| 88 | **Blur behind menus (Android 12+)** | ON | Live Toggle | Applies attach-gated, refcounted GPU `RenderEffect.createBlurEffect` backdrop blur behind long-press message/chat menus and reaction bars on API 31+. |
| 89 | **Slide chats in and out** | ON | Live Toggle | Applies smooth iOS-style horizontal slide activity/fragment transitions when opening and dismissing conversations. |
| 90 | **Thin story rings** | ON | Live Chips (`40%`/`55%`/`75%`) | Scales story ring stroke width to the chosen percentage and hides rings completely when `Hide stories and notes tray` is active. |
| 91 | **Custom home header** | ON | Live Toggle + Header Modal | Replaces Messenger's top-bar wordmark with custom user text (`CustomHeaderTextDrawable`) with optional horizontal centering. |
| 92 | **Custom launcher icon** | Opt-In | Patch-time Option | Restyles the adaptive launcher icon foreground/background layers to minimal monochrome white-on-black or black-on-white at patch time. |

## 9. Tracking & System (`4` patches)

| # | Patch Name | Default | Runtime Control | Technical Mechanism |
| :--- | :--- | :---: | :--- | :--- |
| 93 | **Stop analytics & attribution uploads** | ON | Live Toggle | Blocks `Analytics2` upload services/tasks, `XAnalytics` flush timers, and `LatStatusJob` ad attribution sync. |
| 94 | **Stop ad event & dwell time tracking** | ON | Live Toggle | Suppresses `inbox2_vr` visibility impression logging, ad click events, and `fb_ads_fine_grained_dwell` tracking. |
| 95 | **Stop MQTT telemetry & PhoneID sync** | ON | Live Toggle | Drops `/mqtt_health_stats` & `/t_rtc_log` telemetry publishes (falling back to plain MQTT pings) and blocks cross-app Meta `GET_PHONE_ID` package enumeration/broadcasts. |
| 96 | **Spoof package version** | Opt-In | Patch-time Option | Raises `android:versionCode` (default `2147483647`) in `AndroidManifest.xml` to prevent automatic Google Play overwrites. |
