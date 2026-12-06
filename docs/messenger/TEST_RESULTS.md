# Messenger X0R — Automated & Real-Device Verification Results

All test results below are bound strictly to the final verified patch bundle and signed APKs built from branch `feat/messenger-patches`.

## 1. Verified Final Build Artifacts & Checksums

| Artifact | Size (bytes) | SHA-256 | Signature Verification |
| :--- | ---: | :--- | :--- |
| Stock APK (`com.facebook.orca` `589.0.0.118.98`, `versionCode 347826165`) | `186,915,162` | `8C47C0B71841075E076FBD46998017914DFCDC5472A57FBBDCFECDB1EA4CE97E` | Meta v3.1 (`911d6044...`) + Legacy (`e3f9e1e0...`) |
| **Patched APK — Full All-48 (`messenger-589-patched-all48.apk`)** | `118,962,718` | `7A70CF4700F99D10C8D841F2323A47B35C4AFD9C1C9EFF3345DDD5E807078BEF` | `apksigner verify`: **PASS** (APK Signature Scheme v2) |
| **Patched APK — Default-31 (`messenger-589-patched-default.apk`)** | `118,868,510` | `9A4360270273E55DA59BD17BCBCF1C2BB04B350ABE307DA98C18C12EAA184E56` | `apksigner verify`: **PASS** (APK Signature Scheme v2) |

---

## 2. Static, Unit, Contract, API & Bytecode Gates

| Gate | Command / Tool | Outcome | Details |
| :--- | :--- | :---: | :--- |
| Extension JUnit 4 Suite | `:extensions:messenger:test` | **PASS** | 8/8 unit tests (VI diacritic fold, Master Pause, conflict guard, JSON export/import round-trip & schema validation, Message Log & unsent capture, 25MB video passthrough cap, MQTT/Meta AI filters, delivery receipt & open-chat sound toggles). |
| Patch Contract & Non-Root Hygiene Suite | `:patches:test` (entire repository) | **PASS** | All existing multi-app tests + `MessengerExtensionSyncTest` (48 unique patches, 47/47 1:1 feature ID sync, verified Meta signatures, zero root/Xposed references). |
| Android API 26 Compatibility | `:patches:checkAndroidApi` (AnimalSniffer) | **PASS** | `0` API violations after D8 desugaring. |
| Morphe Bundle & Patch List | `:patches:buildAndroid :patches:generatePatchesList` | **PASS** | Generated `patches-1.12.0.mpp` and `patches-list.json` (`360` total repo patches across `6` apps, `48` Messenger patches). |
| Empirical Disassembly Check | `dexdump -d classes20.dex` | **PASS** | Confirmed `FbFragHookCalls=0` (zero global `FbFragmentActivity` hooks), `setMetaAiFlagPrefix=1`, `overrideMetaAiFlag=5` (all concrete `MobileConfigUnsafeContext.(J)Z` returns hooked). |
| Strict Patch Application (All-48) | `morphe-desktop-2.6.3-all.jar patch --validate` | **PASS** | `48 / 48` patches applied with `0` errors. |
| Strict Patch Application (Default-31) | `morphe-desktop-2.6.3-all.jar patch --validate` | **PASS** | `31 / 31` default-ON patches applied with `0` errors. |
| DEX Structural & Checksum Audit | `dexdump -c` on all 21 output DEX files | **PASS** | `21 / 21` DEX files passed (`0` failures). |
| SDK `d8` Verification on New/Modified DEXes | `d8 --min-api 28` on `classes20.dex`, `classes21.dex` | **PASS** | Exit code `0` on both extension DEX (`classes20.dex`) and patched-classes DEX (`classes21.dex`). *(Note: Stock unmodified Meta `classes15.dex` triggers an internal NPE in R8 `8.10.9-dev`; verified cleanly via `dexdump -c` and on-device ART `dex2oat`.)* |

---

## 3. Coordinated Real-Device Verification Matrix

All physical and non-root device testing acquired exclusive per-serial FIFO locks on BOTH host coordinators (`scripts/device_coordinator.py` and `tools/device-coordinator/zaxor_device_coordinator.py`), avoided disruptive global ADB commands and `logcat -c`, and released locks cleanly after teardown.

### 3A. Rooted Android 15 Physical Device (`Xiaomi 22081212G`, Serial `49d8c506`, SDK 35)

| Test Scenario | Final All-48 (`7A70CF47...`) | Evidence |
| :--- | :---: | :--- |
| Clean Install (`adb install -r -d`) | **PASS** (`18.93s`) | `Success`; `versionCode=2147483647`, `versionName=589.0.0.118.98`. |
| ART `dex2oat` Bytecode Verify (`cmd package compile -m verify -f`) | **PASS** (`4.33s`) | `Success` across all 21 DEX files on Android 15 ART. |
| Cold Launch (`com.facebook.orca`) | **PASS** (`pid 10670`) | Resumed `MSGBloksActivity`, zero crashes or ANRs. |
| Extension Init Log (`ZaxorMessenger`) | **PASS** (`applied=47`) | `Messenger X0R initialized (applied=47, safeMode=false)`. |
| Dynamic Launcher Shortcut (`ShortcutManager`) | **PASS** | Registered `zaxor_messenger_x0r_settings` (`Messenger X0R`). |
| Cold-Start Deep Link (`zaxor-messenger://settings`) | **PASS** | `MessengerSettingsActivity` opened directly from cold start (`v1.12.0 • 47 bản vá đã cài`). |
| Custom Pill Switch Visual Audit | **PASS** | Crisp blue (`#0A66FF`) / slate (`#394254`) rounded pill switches with pure white circular thumbs. |
| Live Bilingual Toggle (`AUTO` → `VI` → `EN`) | **PASS** | Instant in-place rebuild between Vietnamese and English. |
| Message & Unsent Log Viewer Modal | **PASS** | Opened `Message & Unsent Log` with filter box, Clear/Copy/Close controls. |
| Master Pause Live Round-Trip (`OFF` → `ON` → `OFF`) | **PASS** | UI states `[false, "true", "false"]` & Logcat `Master Pause -> true/false`. |
| Live Search + Feature Toggle (`Secure chat`) | **PASS** | Filtered cleanly to `Secure chat & hide in Recents`; toggled `false -> true`. |
| Mutual-Exclusion Conflict Guard (`Secure chat` → `Allow screenshots`) | **PASS** | Logcat confirmed `Conflict guard: disabled allow_screenshots because secure_chat was enabled`; UI verified `checked="false"`. |
| Persistence Across `am force-stop` + Cold Restart | **PASS** | `Secure chat` remained `true` after restart; `zaxor_messenger_patches.xml` verified directly (`msg_secure_chat=true`, `msg_allow_screenshots=false`, `msg_language=en`). |
| Backup JSON Export / Import Modal + Diagnostic Logs Modal | **PASS** | Verified full allowlisted JSON v1 schema (`zaxor-messenger-settings`) in Import dialog & live ring-buffer entries in Diagnostics modal. |
| Warm Relaunch & Idle CPU / Memory | **PASS** | `pid 12717`, `0%user / 779%idle` (sleeping, zero CPU spin), `TOTAL PSS: 304,608 KB`. |
| Full Timestamp-Scoped Logcat Audit | **PASS** | `0` fatal exceptions, `0` `VerifyError`/`NoSuchMethodError`/`NoClassDefFoundError`, `0` ANRs. |

*(Default-31 profile was additionally built & signed cleanly on `v1.12.0` (`9A436027...`, 31/31 applied, `apksigner` PASS) and previously verified end-to-end on `49d8c506` confirming uninstalled opt-in features are omitted from `Messenger X0R`.)*

### 3B. Genuine Non-Root Android 12 Device (`Asus ASUS_AI2205_A`, Serial `127.0.0.1:16544`, SDK 32, `release-keys`, `ro.debuggable=0`, `NO_SU`)

See [`NON_ROOT_COMPATIBILITY.md`](NON_ROOT_COMPATIBILITY.md) for the complete non-root evidence table (`Final All-48` APK `7A70CF4700F99D10C8D841F2323A47B35C4AFD9C1C9EFF3345DDD5E807078BEF`):
- **Install**: PASS (`10.49s`)
- **ART Verify**: PASS (`9.48s`)
- **Cold Launch + Init + Dynamic Shortcut + Cold-Start Deep Link**: PASS (`applied=47, safeMode=false`, `v1.12.0`)
- **Bilingual Switch + Message Log Modal + Master Pause + Search + Toggle + Conflict Guard + Force-Stop Persistence**: PASS
- **Warm Relaunch & Perf**: PASS (`400%idle`, `0%user`, `0%sys`, `TOTAL PSS: 245,508 KB`)
- **Logcat Audit**: PASS (`0` fatals, `0` verify errors, `0` ANRs)
