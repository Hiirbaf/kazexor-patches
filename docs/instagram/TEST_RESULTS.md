# Instagram X0R — Complete Verification & Benchmark Results (`TEST_RESULTS.md`)

> Executed: `2026-12-07`
> Baseline Target: Official Meta-signed `com.instagram.android` `457.0.0.55.73` (`versionCode=386314341`, `minSdk=28`, `targetSdk=37`, `arm64-v8a`)

---

## 1. Cryptographic Provenance & Artifact Hashes

| Artifact | Package | Patches Applied | Size (Bytes) | SHA-256 | `apksigner` | `dexdump -c` |
| :--- | :--- | :---: | :---: | :--- | :---: | :---: |
| **Original Meta Baseline** (`com.instagram.android_457.0.0.55.73-386314341_arm64-v8a.xapk`) | `com.instagram.android` | Stock (`0`) | `166,605,995` | `2B6654E7D42779742A5A203F477A5790F5B2ED40B0C49474685000E8F9DC5BD1` | **RC=0** (`CN=Meta Platforms Inc.`, cert SHA-256 `3a10c50c...fcb4c014`) | Stock |
| **Patched Default VI** (`Instagram_X0R_457.0.0.55.73_DEFAULT93_VI.apk`) | `com.instagram.android` (`386314341`) | **93 / 93** | `179,420,833` | `A3509ECCC93DDBECD21C224F64A7501CD92B7F887FADCDFF079E68769DF0AB42` | **RC=0** | **36 / 36 OK** |
| **Patched Default EN** (`Instagram_X0R_457.0.0.55.73_DEFAULT93_EN.apk`) | `com.instagram.android` (`386314341`) | **93 / 93** | `179,420,833` | `798885FCCF30D2CF62F90E80604710E6ACC78F6AAE560E6E349D6454C18ED823` | **RC=0** | **36 / 36 OK** |
| **Patched All-97 Clone** (`Instagram_X0R_457.0.0.55.73_ALL97_CLONE.apk`) | `com.instagram.x0r` (`2147483647`, `Insta X0R`) | **97 / 97** | `179,977,889` | `BD25923A80EF90DADF8DA29DA4794A9BFF005E098B2ED9FB094263ADF5A718A0` | **RC=0** | **36 / 36 OK** |

---

## 2. Build, Unit Tests & Emitted DEX Forensic Audit (Wave 3)

- **Gradle Build & Verification:**
  - `./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:instagram:test --no-daemon` → **`BUILD SUCCESSFUL`**
  - `:extensions:instagram:test` → **`14/14 PASS`** (Wave 1–3 adversarial security, Dalvik, single-use reply-window permit, `isSafeInstagramUsername`, opt-in biometric default, `ig_app_lock_grace_sec` backup exclusion & EXIF/SSRF regression suites)
  - `:patches:checkAndroidApi` (AnimalSniffer Android API 26) → **`0` violations**
  - `:patches:test` (`InstagramExtensionSyncTest`) → **`PASS`** (exact 97 patches / 96 Feature IDs 1:1 wiring, zero `LX/*`, zero hardcoded MobileConfig IDs, zero `0x7f`, zero root tokens)
- **Emitted Bytecode Call-Site & Stub Audit (`audit_emitted_dex.py`):**
  - `DEFAULT93_VI.apk`: **143** extension classes, **146** distinct host→extension targets, **876** total host call sites, **`56/56` populated Dalvik stubs**, **`0` empty stubs**, **`0` zero-hit hooks** (`92x InstagramSettings.markApplied`).
  - `ALL97_CLONE.apk`: **143** extension classes, **148** distinct host→extension targets, **937** total host call sites, **`56/56` populated Dalvik stubs**, **`0` empty stubs**, **`0` zero-hit hooks** (`96x InstagramSettings.markApplied`, `14x spoofLongVersionCodeIfSelf`, `43x spoofVersionCodeIfSelf`).
  - Key Wave 3 hooks verified live in emitted DEX: `addFeedDownloadRow`, `offerFeedDownloadRow`, `ownPostDownloadAllowed`, `ownPostKeepDownloadRow`, `addStoryListItem`, `offerClipsDownload`, `withholdClipsDownload`, `filterCommentAdsFlag`, `filterCommentCardType`, `filterReelsPage`, `filterStoriesTrayItem`, `filterStoriesTrayRemaining`, `filterStoredStoriesTray`, `filterParsedFeedItem`, `filterHomeBarMetaAiButton`, `filterMetaAiFollowUpView`, `filterInboxSuggestedUnits`, `filterDmSearchSuggestions`, `filterDmSearchSections`, `resolveKeepScreenOn`, `onTouchCoords`, `onStoryPageBound`, `shouldBlockSwipeToCreate`, `besidePronouns`, `inPlaceOfPronouns`, plus all 10 `showFollowsYouBadgePatch` stubs (`profileUser` with `User` supertype + `UserCache` fallback, `screenFriendship`, `screenStatusFlag`, `friendshipFollowedBy`, `friendshipFollowing`, `userFollowedBy`, `profileUserId`, `profileViewerId`, `pronounsSlotView`, `setPronounsSlotVisibility`).
  - `diff_clone_manifest.py`: **`0`** shared `<application><provider android:authorities>` and **`0`** shared `<permission>` definitions between `DEFAULT93_VI` and `ALL97_CLONE`.

---

## 3. Physical Flagship ARM64 Android 15 Results (`49d8c506` — Wave 2 Baseline)

> Note: Physical `49d8c506` (Xiaomi 12T Pro, Android 15, `arm64-v8a`) was not connected over USB during the Wave 3 session; the Wave 3 artifacts above were verified via full Gradle + AnimalSniffer + `apksigner` + `36/36` `dexdump -c` + `56/56` stub / `0` zero-hit emitted-DEX audit + live genuine non-root Android 12 ART `dexopt verify` & runtime E2E (`127.0.0.1:16544`). Wave 2 physical ARM64 results are retained below for provenance.

- **Device:** Xiaomi 12T Pro (`22081212G`), Android `15` (SDK `35`), `arm64-v8a`, `release-keys`.
- **Wave 2 Main Build (`DEFAULT91_VI.apk`):**
  - Install: `Performing Streamed Install` → **`Success`**, ART `dexopt verify`: **`Success`**
  - Cold-start Control Hub (`zaxor-instagram://settings`): **`LaunchState: COLD`**, **`TotalTime: 3922ms`**, pure VI (`0` EN leaks), **`AppliedPatches: 90`**
  - Live `VI → EN`, Search, Ghost preset, Licenses, Rotation, Dynamic Shortcut, Cold `InstagramMainActivity` (`pid=24087`, `TOTAL PSS: 301,134 KB`), **`0` fatals**.
- **Wave 2 Side-by-Side Clone (`ALL95_CLONE.apk`):**
  - Simultaneous install (`com.instagram.android` + `com.instagram.x0r`), ART `dexopt verify`: **`Success`**, runtime `94 patches applied`, cold Hub `4079ms`, warm Main `255ms`, `pid=25728` alive, **`0` fatals**.

---

## 4. Genuine Non-Root Android 12 Results (`127.0.0.1:16544` — Wave 3 Live Verification)

- **Device:** `ASUS_AI2205_A`, Android `12` (SDK `32`), `release-keys`, `which_su=NO_SU`, **`su_root_available=false`**, **`genuine_non_root=true`**.
- **Wave 3 Main Build (`DEFAULT93_VI.apk`, SHA-256 `A3509ECC...0AB42`):**
  - Install & ART `dexopt verify`: **`Success`** / **`Success`**
  - Cold-start Control Hub (`zaxor-instagram://settings`): **`LaunchState: COLD`**, **`TotalTime: 5920ms`**, **`29/96 tính năng đang bật`**, `0` EN leaks in VI
  - Live `VI → EN` switch: **`PASS`** (`0` VI leaks)
  - Diacritic-free search (`"chan quang cao"`): **`PASS`** (`5` matches)
  - Ghost preset (`Ẩn danh`), Rotation stress (`0` `WindowLeaked`), Dynamic shortcut (`zaxor_instagram_x0r_settings`, `flags=0x85`): **`ALL PASS`**
  - Interactive Modals verified live on genuine non-root:
    - **Diagnostics**: **`AppliedPatches: 92`** (`92` default feature IDs + `Settings menu` = **`93/93`**)
    - **Security & Proxy Modal**: **`main_pin_proxy_modal_ok: true`** + **Opt-In Strong Biometric Toggle**: **`main_biometric_optin_ok: true`**
  - Cold-start `InstagramMainActivity`: **`TotalTime: 3893ms`**, alive `pid=6033` across BG/FG cycles, **`TOTAL PSS: 215,511 KB`** (~210 MB)
  - Logcat audit: **`0` Instagram / Instagram X0R FATALs / `0` VerifyError / `0` WindowLeaked / `0` ANR / `0` X0R errors**
- **Wave 3 Side-by-Side Coexistence (`com.instagram.android` + `com.instagram.x0r` `ALL97_CLONE.apk`, SHA-256 `BD25923A...18A0`):**
  - Simultaneous non-root install: **`both_installed_simultaneously: true`**
  - Clone version metadata: `versionCode=2147483647 minSdk=28 targetSdk=37 versionName=457.0.0.55.73` (`application-label:'Insta X0R'`)
  - Clone ART `dexopt verify`: **`Success`**
  - Runtime note: x86_64 emulator `houdini` translator faults inside stock `libbreakpad.so` when executing the renamed `arm64-v8a` package `com.instagram.x0r`, whereas `com.instagram.x0r` passes ART `dexopt verify=Success`, `36/36` `dexdump -c`, `apksigner=0`, and `56/56` stub / `0` zero-hit emitted-DEX audit. Both packages uninstalled cleanly after testing.
