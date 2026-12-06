# Zalo v90 Acceptance Test Matrix, Bug Fixes & Non-Root Compatibility Report

## 1. Exact Final Artifact Integrity

| Field | Verified Value |
|---|---|
| Target App | Zalo `com.zing.zalo` v`26.12.01` (`arm64-v8a`) |
| Installed Clone Package | `com.zing.zalo.clone` (app name: `Zalo X0R`) |
| Input `.apks` SHA-256 | `108086EF62E9BD4CB9D656E71358F67A4557D0D7CA58ECD132E3619E2B16EAE5` |
| Final Signed APK | `zalo-261201-zaxor-device-v90.apk` (`127,310,297` bytes) |
| Final APK SHA-256 | `945EB9A306CE512C4756408B7E8669DB706E16B17C08887413BA560CF18E1105` |
| Signer Certificate (`apksigner verify`) | `CN=Morphe`, SHA-256 `056a8a0aa000200314d869de9f10ab7fda6b298606e3165d77e747ef07fd841c` |
| Patch Bundle | `patches-1.5.2.mpp` — **73/73 applied** (of 74 total Zalo patches; `Change Photos picker package` intentionally disabled) |
| Unit Tests | `extensions:zalo`: `46/46` JUnit suites (`253/253` tests); `patches`: `45/45` suites (`99/99` tests) — **PASS** (`0` failures, `0` errors) |
| Static API Gate (`:patches:checkAndroidApi`) | **PASS** (AnimalSniffer Android API 26) |
| Test Device | Xiaomi 12T Pro (`22081212G`, serial `<REDACTED_DEVICE_SERIAL>`, Android 15 / API 35 HyperOS, KernelSU root for dev/test only) |
| Process Health (`v90`) | `pid1_same=True`, `pid2_same=True`, `logcat_fatals=0`, `zaxor_log_warn_err=0`, `ART verify=Success` |
| Memory Profile (`dumpsys meminfo`, `v90`) | `TOTAL PSS: 221,342 KB` (`Java Heap: 23,660 KB`, `Native Heap: 64,132 KB`) |

## 2. Feature Acceptance Test Matrix

| ID | Feature | ON State Verified | OFF State Verified | Persistence | Status |
|---|---|---|---|---|---|
| `ZALO-FIX-001` | Mini Chat camera & video redirect | Camera ID 0 & 1 opened cleanly via foreground `ZaloLauncherActivity`, 0 restricted errors | Gallery editor modes `4`/`5` & Main App camera untouched | N/A | **VERIFIED FIXED** |
| `ZALO-UX-001` | Settings Search & Reset All Defaults | VI accent-insensitive (`giay`, `ket ban`, `goi y nhan`, `muc video`, `anh goc`), EN (`blur`, `sticker`), clear button, empty state (`zzzzzzz`), Reset confirm dialog | Clearing restores full list without clobbering dynamic child rows; Backup export `LEAKED_KEYS=0` | Verified | **VERIFIED PASS** |
| `ZALO-B1-001` | Hide voice recording indicator | `hide_voice_recording=true` toggled via UI Search | `hide_voice_recording=false` toggled via UI Search | Verified | **VERIFIED PASS** |
| `ZALO-B1-002` | Notification history vault & viewer | `notification_history=true`, `NotificationHistoryPage` opens cleanly (Search + 4 category chips) | `notification_history=false`, excluded from `SettingsBackup` | Verified | **VERIFIED PASS** |
| `ZALO-B1-003` | Message shield (Inbox & Chat blur + FAB) | `renderEffect=true` on Inbox & Chat, 3 children expand, FAB (`🛡 Đang che` <-> `👁 Đang mở`) toggles live | `message_shield=false`, FAB `GONE`, blur cleared | Verified | **VERIFIED PASS** |
| `ZALO-B1-004` | Exact message timestamps | Chat bubbles render exact seconds (`22:31:43`, `13:26:51`) | `exact_timestamps=false` reverts to `HH:mm` (`exact_sec_count=0`) | Verified | **VERIFIED PASS** |
| `ZALO-B1-005` | Keep screen on in chat | `KEEP_SCREEN_ON` flag active in `ChatView`, auto-clears on `MainTab` | `keep_screen_on_in_chat=false` leaves `KEEP_SCREEN_ON` unset in `ChatView` | Verified | **VERIFIED PASS** |
| `ZALO-B1-006` | Confirm before sending stickers | 1st tap blocked (`id=1289 cat=58`), 2nd tap within 2.5s confirmed & sent | `confirm_sticker_send=false` persisted | Verified | **VERIFIED PASS** |
| `ZALO-B2-001` | Hide friend suggestions in Messages | Live on `v87`/`v88`: `SuggestFriendItem=0, SeeMore=0, SplitList=0, LabelModule=0` | Live on `v87`/`v88`: `SuggestFriendItem=3, SeeMore=1, SplitList=1, LabelModule=1` | Verified | **VERIFIED FIXED** |
| `ZALO-B2-002` | Hide sticker suggestions | `hide-sticker-suggestions/Hook` fired live, toggle ON persisted | Toggle OFF persisted | Verified | **VERIFIED PASS** |
| `ZALO-B2-003` | Hide video section in Timeline | `hide-video-section-in-timeline/Hook` fired live on Timeline tab, toggle ON persisted | Toggle OFF persisted | Verified | **VERIFIED PASS** |
| `ZALO-B2-004` | Send photos in original quality (toggle) | Default `true`, `false->true` verified live | `true->false` verified live | Verified | **VERIFIED PASS** |
| `ZALO-B3-001` | Notification burst cooldown | Live picker in `Cài đặt Zalo X0R` (`15 giây` -> `notif_cooldown_sec=15`); JUnit LRU + call-exclusion pass | Picker reset (`Tắt` -> `0`) verified; `SettingsBackup` & `SettingsReset` round-trip verified | Verified | **VERIFIED PASS** |
| `ZALO-B3-002` | Auto-hide keyboard on scroll | Live verified on `v89` & `v90` (600ms slow 120px vertical drag): `mInputShown: True -> False` | Restored `false`, horizontal swipe-to-reply guarded in `ChatOptionsTest` | Verified | **VERIFIED PASS** |
| `ZALO-B3-003` | Hide preview in Recents | `hide-preview-in-recents/Hook` + `RecentsPrivacy installed nativeApi=true` live on `v90`; UI row verified | Restored `false`; does not clobber Zalo's own `setRecentsScreenshotEnabled(false)` | Verified | **VERIFIED PASS** |
| `ZALO-B3-004` | Selectable partial text copy | Strict `73/73` patch + ART `verify=Success`, UI row verified, `PartialTextCopyTest` (wire-JSON + sensitive copy) pass | Restored `false`; `size()==1` single-option branch preserves Rich Text & multi-option choosers | Verified | **VERIFIED PASS** |
| `ZALO-B3-005` | Disable Timeline video autoplay | `disable-timeline-video-autoplay/Hook` fired live on Timeline visit; UI row verified | Restored `false` | Verified | **VERIFIED PASS** |
| `ZALO-B3-006` | Disable animated sticker autoplay | `disable-animated-sticker-autoplay/Hook` fired live in chat; all 5 `Lu4p` gates patched; UI row verified | Restored `false` | Verified | **VERIFIED PASS** |
| `ZALO-B3-007` | Hide Stories bar | `hide-stories-bar/Hook` fired live; UI row verified | Restored `false` | Verified | **VERIFIED PASS** |
| `ZALO-B3-008` | Hide Birthday hub | `hide-birthday-hub/Hook` fired live (`Lx02.c` + `Ligl.h`); UI row verified | Restored `false` | Verified | **VERIFIED PASS** |
| `ZALO-B3-009` | Hide chat tooltips | `hide-chat-tooltips/Hook` fired live (`ChatView.g8` + 3 `Lx8s` gates); UI row verified | Restored `false` | Verified | **VERIFIED PASS** |

## 3. Defects Diagnosed & Repaired During Testing

1. **Mini Chat Camera Restriction (`v84`):** Android 15 `CameraService` blocks camera access from background overlay (`MiniChatService` / `Lc44;`). Repaired by hooking `Lb44;->L0` for `instance-of Lc44;` to collapse Mini Chat and forward live capture modes to foreground `ZaloLauncherActivity`.
2. **`HideFriendSuggestionsPatch` `v86` Fingerprint & Hook Target (`v87`):**
   - Defect 1: Morphe instruction filter order in `MessagesAdapterSubmitFingerprint` placed `MODE_SELECTED` before `IGET_OBJECT MessagesView`. Fixed filter ordering.
   - Defect 2: Live test on `v86` revealed `Ls9h;->q(I)` remaps `Lxeq.a` integers, so filtering raw `Lxeq.a` in `Ls9h;->W` did not suppress `SuggestFriendItemModuleView`. Traced `NEW Lxeq(8)` directly to dedicated injector `Lf5b;->b(ArrayList)` (`FLAG_COLLAPSE_CONVERSATION_FOR_SHOW_SUGGEST` + `suggestfriend_title`). Replaced reflection filter with a 6-instruction early return at `Lf5b;->b`, removing 169 lines of dead code and passing live 0 <-> 3 ON/OFF verification on `v87`.

3. **Independent Code Review & Security Audit Remediation (`v88`):**
   - **`SendPhotoAsFilePatch.kt` Dalvik Branch-Label Retention (HIGH):** Replaced `addInstructionsWithLabels(hdIndex, ...)` with in-place `replaceInstruction(hdIndex, ...)` + `addInstructionsWithLabels(hdIndex + 1, ...)` so incoming conditional branches from both entitlement predicates land on the `isOriginalPhotoQualityEnabled()` guard. Verified via Android 15 ART verifier (`cmd package compile -m verify -f` = `Success`).
   - **`MessageShield.java` `WeakHashMap` Strong-Reference Leak & Lazy Overlay Allocation (HIGH):** Converted all 4 View fields in `ShieldHost` to `WeakReference`, added `OnAttachStateChangeListener` detach cleanup, deferred FAB/veil creation until Message Shield is enabled, and synchronized `supportsRenderEffect()` probe ordering. Resulted in `TOTAL PSS` dropping to `254,545 KB` on `v88`.
   - **`SettingsBackup.java` + `ZaxorPrefs.java` + `SettingsReset.java` + `RestartPrompt.java` + `ZaxorSettingsPage.java` (MEDIUM):** Converted `SettingsBackup.isBackupableKey()` to an explicit 90-key typed allowlist (`PORTABLE_PREF_TYPES`, rejecting `custom_notification_sound`, `custom_ringtone`, arbitrary unknown keys, and type-mismatched payloads); guarded `ZaxorPrefs.bool()` against `ClassCastException`; restored native `OnlineStatus` sharing in `SettingsReset.resetAll()`; null-checked `onLater` in `RestartPrompt.ask()`; prevented double restart prompt on Reset dismiss.
   - **`SettingsSearch.java` + `ZaloUi.java` + `NotificationHistory.java` + `NotificationHistoryPage.java` (MEDIUM/LOW):** Cleared `SEARCH_HIDDEN_KEY` inside `ZaloUi.setChildRowVisible`/`settleChildRow`; added `InputFilter.LengthFilter(128)` to search bars; added monotonic `CLEAR_GENERATION`, 2 MiB file cap, in-memory cache, `getApplicationContext()` export capture, 150 ms debounced search, 80-card pagination, and Android 13+ `EXTRA_IS_SENSITIVE` clipboard flag.
   - **`ChatHeadAction.java` + `ChatHeadsPatch.kt` (LOW):** Fixed volatile read order in `readCameraMode()` and removed unused `ChatPostureFingerprint`.
   - **`scripts/device_coordinator.py` (HIGH/MEDIUM/LOW):** Redacted tokens in `enqueue()`, blocked re-acquire token hijack, added dead-queued-head eviction + `cancel` subcommand, defaulted CLI `--pid` to `os.getppid()`, upgraded `--check-device` to `ps -A -o PID,ARGS`, configured 64-bit `WinDLL("kernel32", use_last_error=True)` ctypes handles, hardened `_load()` schema validation + SHA-256 serial suffix + POSIX `0o700`/`0o600` perms, and resolved `adb` dynamically without hardcoded local user paths (`8/8` self-tests PASS).

4. **Batch 3 Fingerprint & Independent Code Review Remediation (`v89 -> v90`):**
   - **Exact Bitmask `accessFlags` (`v89`):** Updated `Lu4p;->c/d/f/g()Z` and `Lx02;->c()Z` fingerprints to exact `PUBLIC STATIC FINAL` matching `26.12.01` DEX (`73/73` strict patch pass).
   - **Independent `code-reviewer` Audit Fixes (`v90`, 4 HIGH / 4 MEDIUM / 2 LOW):**
     - `HideChatTooltipsPatch.kt` (HIGH): Enforced exact instance+wide `paramSlots` free-register guard (`registerCount - paramSlots >= 1`).
     - `CopyMessagePartPatch.kt` (HIGH): Moved capture to `optionsListIdx + 1` via `move-object/from16` and hooked inside `size() == 1` branch via `invoke-virtual/range`, preserving `RichTextClipboard.onMessageCopy`, `Lnog;->a0`, multi-option choosers, and 4-bit register limits; added wire-JSON guard, substring `EXTRA_IS_SENSITIVE`, `ScrollView.onMeasure` height cap, and `try/catch` in `PartialTextCopy.java`.
     - `AutoHideKeyboardPatch.kt` + `ChatOptions.java` (HIGH): Hooked both `onInterceptTouchEvent` and `onTouchEvent`, lowered vertical drag threshold to `max(16, touchSlop)` with vertical dominance (`|dy| > |dx| * 1.5f`), and wrapped in `try/catch`; verified live on slow 600ms 120px drag (`mInputShown: True -> False`).
     - `RecentsPrivacy.java` + `HideInRecentsPatch.kt` (MEDIUM): Tracked per-Activity Zaxor disable state so OFF never clobbers Zalo's own passcode/vault Recents protection, skipped API 26–32 cover in multi-window/PiP with `clickable/focusable` + `bringToFront`, added `Hits.hidePreviewInRecents()`, and installed after `ZaxorLog.install`.
     - `NotificationCooldown.java` + `ZaxorSettingsPage.java` + tests (LOW): Added `CATEGORY_CALL`/`fullScreenIntent` call exclusion and empty `id==0` key guard; refreshed runtime state in Settings Restore; expanded `SettingsBackupTest` & `SettingsResetTest` to cover all 9 Batch 3 keys (`253/253` Zalo unit tests PASS).

## 4. Non-Root Compatibility Audit

- **Static Code Audit:** Scanned `extensions/zalo/src/main` and `patches/src/main/kotlin/app/zaxor/patches/zalo` for `su`, `Runtime.getRuntime`, `ProcessBuilder`, `xposed`, `lsposed`, `magisk`, `kernelsu`, `apatch`, `WRITE_SECURE_SETTINGS`, `INJECT_EVENTS`, `MOUNT_UNMOUNT` -> **0 production matches**.
- **Secrets Audit:** Scanned `extensions/zalo/src/main` for hardcoded credentials/tokens -> **0 leaked secrets**; `SettingsBackup` enforces a 99-key explicit allowlist (`BACKUP_LEAKED_KEYS=0`).
- **Runtime Sandbox Proof (`v90`):** Verified `com.zing.zalo.clone` runs strictly as unprivileged `u0_a295` inside SELinux domain `u:r:untrusted_app` with zero root/su capability.
- **Honest Verification Limitation:** No separate non-rooted physical Android device or Android AVD emulator (`emulator.exe`) is installed on this Windows host, so end-to-end non-root acceptance on a second non-rooted device remains **NOT TESTED** and is explicitly noted here.

## 5. Shared-Device FIFO Coordinator Evidence

- Coordinator: [`scripts/device_coordinator.py`](../../scripts/device_coordinator.py) + [`scripts/test_device_coordinator.py`](../../scripts/test_device_coordinator.py) (`8/8` self-tests PASS).
- Enforced OS-backed Windows Named Mutex, persistent FIFO queue per device serial (`<REDACTED_DEVICE_SERIAL>`), duplicate-job dedup with token redaction, cryptographic ownership tokens (`42` on stale token), dead-waiter eviction, dead-PID recovery, and active `ps -A -o PID,ARGS` device-side test runner detection.
- Live-proven coordinating concurrently alongside `antigravity-locket` and `zaxor-netflix-agent` on the same physical device; final queue state verified clean (`active: null`, `queue_length: 0`, all Zalo jobs `RELEASED`).
