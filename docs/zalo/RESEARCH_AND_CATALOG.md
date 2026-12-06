# Zalo Patch Research & Feature Catalog (`com.zing.zalo` `26.12.01`)

> Total Zalo patches in bundle: **82** (`81` applied in `zalo-261201-zaxor-device-v92.apk`, `1` patch-time opt-in `Change Photos picker package` intentionally disabled by default).
> Target APK: `com.zing.zalo` `26.12.01` (`arm64-v8a`), clone package `com.zing.zalo.clone`.

## 1. Ecosystem Research Inventory

| Source | Platform / License | Key Insights & Ideas Evaluated | Integration Status |
|---|---|---|---|
| `Nezumi-2711/morphe-patches` | Morphe / GPL-3.0 | Core Zalo patch architecture, Zaxor Settings UI, call recording, rich text, Chat File Keeper, Bug Log registry | Core baseline retained & expanded |
| `zeldrisho/morphe-patches` | Morphe / GPL-3.0 | Drive/microG backup, expired media access, promo notification filter, telemetry hardening | Integrated & maintained |
| `amarinne/zalo-patch` | LSPosed / GPL-3.0 | Local bounded notification history vault, inbox controls, Me tab cleanup, link handling | Notification History vault ported rootless (`NotificationHistoryPatch`) |
| `ElectroHeavenVN/ZaloXposed` & `ElectroHeavenVN/morphe-patches` | Xposed & Morphe / GPL-3.0 | Original photo quality default, AMOLED theme, Mini Chat IME/behavior, MicroG | Original photo upgraded with live runtime toggle (`SendPhotoAsFilePatch`); Mini Chat camera/video fixed (`ChatHeadsPatch`) |
| `longkrichamp-sketch/ZaloX` | LSPosed / Open-source | Ghost mode, anti-recall, global `FLAG_SECURE` bypass, story stealth | Already covered + extended with voice-recording stealth |
| `ZaDark` | Desktop/Web Extension / MIT | Anti-snooping privacy blur shield for Inbox & Chat with 1-tap toggle | Original Android 12+ GPU `RenderEffect` + API 26–30 frosted scrim implementation (`MessageShieldPatch`) |
| `QWEA0/Liquid-Glass-Android` | Android / MIT | Liquid glass bottom navigation bar shader | Retained with MIT notices |
| Original DEX RE (`base.apk` `26.12.01`) | First-party static + dynamic analysis | `Lf5b;->b` friend-suggestion injector, `Lx8s` sticker/feed gates, `ChatRow.getCurrentTimeText` -> `La47.Z`, `Lrd4.C9` sticker dispatcher, `ChatView.I5` lifecycle, `Lbnn.a` voice recording type `2` | Implemented as 8 new patches + 2 major upgrades + 1 critical bug fix |

## 2. New & Upgraded Features Delivered (Batches 1 & 2)

| Patch / Feature | Patch ID | Default | Runtime Toggle | Summary |
|---|---|---|---|---|
| **Chat heads camera & video fix** | `chat-heads-instead-of-android-bubbles` | Patch opt-in | Built-in | Redirects live camera/video modes from Mini Chat overlay (`Lc44;`) to foreground `ZaloLauncherActivity` and collapses overlay so Android 11–15 `CameraService` never restricts camera access. Preserves gallery editor modes `4`/`5`. |
| **Pinned Settings Search & Reset** | `core` | Always on | Live UI | Accent-insensitive Vietnamese + English search bar pinned at top of `ZaxorSettingsPage` with clear button + `"Khôi phục cài đặt mặc định"` reset preserving local recall/notification vaults and account-scoped keys. |
| **Hide voice recording indicator** | `hide-text-typing` | Default patch / OFF | Live (`hide_voice_recording`) | Extends `SendTypingUseCase` (`Lbnn;->a`) to block voice recording events (`type == 2`) independently from text typing (`type == 0`). |
| **Notification history** | `notification-history` | Default patch / OFF | Live (`notification_history`) | Opt-in on-device bounded 500-entry per-account notification vault with dedup window, full-screen searchable viewer, category chips (`Tất cả`/`Tin nhắn`/`Cuộc gọi`/`Khác`), tap-to-copy, JSON export to `Download/Zaxor/`, and Clear All. |
| **Message shield** | `message-shield` | Default patch / OFF | Live (`message_shield` + 3 children) | Anti-snooping privacy blur for Inbox (`MessagesView`) & Chat (`ChatView`) using GPU `RenderEffect` (API 31+ via reflection for AnimalSniffer API 26 safety) + frosted scrim (API 26–30) and synced 1-tap floating Eye/Shield pill. |
| **Exact message timestamps** | `exact-message-timestamps` | Default patch / OFF | Live (`exact_timestamps`) | Hooks `La47;->Z(J)` (resolved via `ChatRow.getCurrentTimeText`) and `La47;->c0(JZ)` to render `HH:mm:ss` / `h:mm:ss a` precision using thread-local `SimpleDateFormat`. |
| **Keep screen on in chat** | `keep-screen-on-in-chat` | Default patch / OFF | Live (`keep_screen_on_in_chat`) | Applies `View.setKeepScreenOn(true)` on `ChatView`'s root view right after `super.onViewCreated`; automatically releases `FLAG_KEEP_SCREEN_ON` upon leaving chat. |
| **Confirm before sending stickers** | `confirm-before-sending-stickers` | Default patch / OFF | Live (`confirm_sticker_send`) | Dynamically extracts sticker `id` & `catId` fields from `StickerModel.<init>(JSONObject)` and requires double-tapping the same sticker within 2.5s before sending. |
| **Hide friend suggestions in Messages** | `hide-friend-suggestions-in-messages` | Default patch / OFF | Live (`hide_friend_suggestions`) | Hooks `Lf5b;->b(ArrayList)` (`FLAG_COLLAPSE_CONVERSATION_FOR_SHOW_SUGGEST` + `suggestfriend_title`) to skip injecting `"Làm quen với bạn mới"` / `"Có thể bạn quen"` cards without touching real chats. Live refresh via `MessagesTab.refreshList`. |
| **Hide sticker suggestions** | `hide-sticker-suggestions` | Default patch / OFF | Live (`hide_sticker_suggestions`) | Hooks `enable_suggest_sticker`, `useSuggestStickerV2`, and `useSuggestStickerOnFeed` gates to silence floating sticker suggestion popups while typing. |
| **Hide video section in Timeline** | `hide-video-section-in-timeline` | Default patch / OFF | Live (`hide_feed_video_section`) | Hooks `feedVideoEnable` to hide injected video / Zalo Video cards in the Timeline feed. |
| **Send photos in original quality** *(Upgraded)* | `send-photos-in-original-quality` | Default patch / ON | Live (`send_original_photos`) | Upgraded from hardcoded bytecode patch to runtime-toggleable feature (`Gửi ảnh chất lượng gốc`) in Zaxor Settings. |

## 3. Batch 3 — Power-User, Privacy & Declutter Wave (`v90`, 9 New Patches)

| Patch / Feature | Patch ID | Default | Runtime Toggle | Summary |
|---|---|---|---|---|
| **Notification burst cooldown** | `notification-burst-cooldown` | Default patch / OFF | Live picker (`notif_cooldown_sec`: `0/5/15/30/60s`) | Hooks `Lpzu;->f(I, Notification, myu)` to set `FLAG_ONLY_ALERT_ONCE` for rapid consecutive alerts from the same conversation inside a bounded synchronized LRU (128). Incoming calls (`CATEGORY_CALL`, `fullScreenIntent`, `CAT_CALL`) are never silenced. |
| **Auto-hide keyboard on scroll** | `auto-hide-keyboard-on-scroll` | Default patch / OFF | Live (`auto_hide_keyboard`) | Hooks both `SwipeItemListView.onInterceptTouchEvent` and `onTouchEvent` to dismiss the IME smoothly on vertical drags (`|dy| >= max(16, touchSlop)` and `|dy| > |dx| * 1.5f`), preserving horizontal swipe-to-reply. |
| **Hide preview in Recents** | `hide-preview-in-recents` | Default patch / OFF | Live (`hide_in_recents`) | Uses `Activity.setRecentsScreenshotEnabled(false)` (API 33+ via reflection for API 26 AnimalSniffer) without blocking in-app screenshots and without clobbering Zalo's own passcode/vault flags when OFF; API 26–32 pause veil skips multi-window/PiP and consumes touches. |
| **Selectable partial text copy** | `selectable-partial-text-copy` | Default patch / OFF | Live (`partial_text_copy`) | Hooks inside `Lzq00;->c`'s single-option copy branch (`size() == 1`) after `RichTextClipboard.onMessageCopy` and `Lnog;->a0`, opening a height-capped selectable `TextView` dialog (with `EXTRA_IS_SENSITIVE` on both substring copy and Copy all, preserving multi-option choosers and skipping raw wire JSON). |
| **Disable Timeline video autoplay** | `disable-timeline-video-autoplay` | Default patch / OFF | Live (`disable_video_autoplay`) | Hooks `Lrlr;->h0()I` (`SETTING_VIDEO_AUTO_PLAY_`) to return `0` (Never Autoplay) to save battery, RAM, and mobile data. |
| **Disable animated sticker autoplay** | `disable-animated-sticker-autoplay` | Default patch / OFF | Live (`disable_autoplay_stickers`) | Hooks all 5 `Lu4p;->c/d/e/f/g()Z` gates (`BANNER`, `BUBBLE`, `STICKER_PANEL`, `STICKER_REPLY`, `STICKER_POPUP`) to stop animated stickers and full-screen sticker popups. |
| **Hide Stories bar** | `hide-stories-bar` | Default patch / OFF | Live (`hide_stories`) | Hooks `Lycp;->d()Z` (`ENABLE_STORY`) to hide the Stories bar and story rings across Timeline, Contacts, and Profiles. |
| **Hide Birthday hub** | `hide-birthday-hub` | Default patch / OFF | Live (`hide_birthday_hub`) | Hooks `Lx02;->c()Z` (`features@contacttab@enable_birthday_hub`, gating all Contacts birthday red dots) and `Ligl;->h()Z` (`LAST_TIME_SHOW_NOTI_NEW_BIRTHDAY_TODAY_`) to hide Birthday Hub and daily birthday reminders. |
| **Hide chat tooltips** | `hide-chat-tooltips` | Default patch / OFF | Live (`hide_chat_tooltips`) | Hooks `ChatView;->g8(String, xfk)Z` (`tip.csc.sticker.trending`, `tip.zcloud.file.status`, `tip.community.auto_upgrade`) and `Lx8s;->C2/E2/i2()Z` (HD photo nag, remove-friend suggestion, missed-call popup). |

## 4. Batch 4 — Anti-Annoyance, Search Hygiene & Power-User Wave (`v92`, 8 New Patches + 128-Bit Settings Bank)

| Patch / Feature | Patch ID | Default | Runtime Toggle | Summary |
|---|---|---|---|---|
| **Block rating prompts** | `block-rating-prompts` | Default patch / OFF | Live (`block_rating_prompts`) | Hooks `Lf8d;->c` (Play In-App Review interval gate), filters `platform.inapp_review.enable` in `Lu7d;->b` (preserving `this.b.D1(...)` action callbacks), and skips `RatingCallView` launch in `Lxu1;->invokeSuspend` with strict ART/CFG try-block & register invariants. |
| **Clean Global Search** | `clean-global-search` | Default patch / OFF | Live (`clean_global_search`) | Blocks auto-added Game Center (`Lpse;->i`) & Zalo Video (`Lpse;->j`) quick-access tiles, forces Global Search OA Ads (`Ltw1;->w`) to `0`, and returns empty JSON array `"[]"` (zero `JSONException` overhead) for trending autocomplete in both `Lika;->o` and `Lika;->invokeSuspend`. |
| **Hide zCloud prompts** | `hide-zcloud-prompts` | Default patch / OFF | Live (`hide_zcloud_prompts`) | Hooks `Lk830;->a` (Personal-tab zCloud migration red dots) and `Lt7u;->o` (`SMLZCloudRemindTabMe` upgrade/migration reminder sheet). |
| **Disable chat effects** | `disable-chat-effects` | Default patch / OFF | Live + `RestartPrompt` (`disable_chat_effects`) | Disables full-screen chat keyword effects (`Lx8s;->E1()Z`, `SERVER_ENABLE_EFFECT`) and forces GIF panel auto-play (`Lvfb;->a`, `features@chat.auto_play_gif.panel`) to `0`. Tracked via `RestartPrompt` for `Lg4m` cached GIF config. |
| **Hide Timeline ZVideo tab** | `hide-timeline-zvideo-tab` | Default patch / OFF | Live + `RestartPrompt` (`hide_timeline_zvideo_tab`) | Filters all 3 `La5v;->a` config gates (`enable_zvideo_timeline`, `ENABLE_FEATURE_TIMELINE_ZVIDEO_TAB_`, `zvideo_tab_badge@enable`) to hide the Zalo Video sub-tab and badge inside Timeline. Tracked via `RestartPrompt` for `Lg4m`/`Lmaq` singletons. |
| **Hide chat list call button** | `hide-chat-list-call-button` | Default patch / OFF | Live (`hide_chat_list_call_button`) | Filters `ENABLE_CALL_BACK_CHAT_LIST_%s` in `NormalMsgModuleView;->N` to hide quick 1-tap call-back buttons on missed-call rows in Messages list (live refresh via `MessagesTab.refreshList`). |
| **Expand multi-select limit** | `expand-multi-select-limit` | Default patch / OFF | Live + `RestartPrompt` (`expand_multi_select_limit`) | Raises client-side caps in `Lgo3;->a` to **200** selected messages (`max_number_of_selected_messages`) and **100** photos per chat send batch (`max_photo_chat_send`), never lowering higher server values (`Math.max`). Tracked via `RestartPrompt`. |
| **Boost call volume** | `boost-call-volume` | Default patch / OFF | Live (`boost_call_volume`) | Forces `ENABLE_BOOST_VOLUME_IN_CALL%s` (`ZmInCallActivity.p4`) to `1` in `ZmInCallActivity;->onCreate`, unlocking Zalo's native in-call volume boost popup when pressing hardware Volume Up at max call volume. |

### Architecture Notes & Intentionally Excluded Candidates
- **128-Bit `ZaxorSettingsPage` Bank:** Upgraded `EntryState` from a single 64-bit `features` bitmask to dual 64-bit banks (`features` + `features2` = 128 distinct slots) with full group-header gating and reflective bitmask uniqueness verification in `PatchTest`.
- **Intentionally Excluded (Honesty & Non-Root Client-Side Scope):** Server-entitled features (`Voice-to-Text E2EE`, `Feed Translate`) and generic `ZMediaPlayer.setSpeed` (which affects all media players, not just voice notes) were excluded; URL tracking-parameter stripping was already implemented inside `OpenLinksExternallyPatch.kt`.
