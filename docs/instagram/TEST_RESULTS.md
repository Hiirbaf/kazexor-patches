# Instagram X0R — Complete Verification & Benchmark Results (`TEST_RESULTS.md`)

> Executed: `2026-12-07`
> Baseline Target: Official Meta-signed `com.instagram.android` `457.0.0.55.73` (`versionCode=386314341`, `minSdk=28`, `targetSdk=37`, `arm64-v8a`)

---

## 1. Cryptographic Provenance & Artifact Hashes

| Artifact | Package | Patches Applied | Size (Bytes) | SHA-256 | `apksigner` | `dexdump -c` |
| :--- | :--- | :---: | :---: | :--- | :---: | :---: |
| **Original Meta Baseline** (`com.instagram.android_457.0.0.55.73-386314341_arm64-v8a.xapk`) | `com.instagram.android` | Stock (`0`) | `166,605,995` | `2B6654E7D42779742A5A203F477A5790F5B2ED40B0C49474685000E8F9DC5BD1` | **RC=0** (`CN=Meta Platforms Inc.`, cert SHA-256 `3a10c50c...fcb4c014`) | Stock |
| **Patched Default VI** (`Instagram_X0R_457.0.0.55.73_DEFAULT76_VI.apk`) | `com.instagram.android` (`386314341`) | **76 / 76** | `178,028,134` | `B1F5F78967C03FBF3AFC2F2217B2EE4FAA4EB8A992A81EFCE0FD97CE7047D1B4` | **RC=0** | **35 / 35 OK** |
| **Patched Default EN** (`Instagram_X0R_457.0.0.55.73_DEFAULT76_EN.apk`) | `com.instagram.android` (`386314341`) | **76 / 76** | `178,028,134` | `57481D36734FED8413CF1B70696D3DE402DF017CB11E13BBD5FA351E55900EAA` | **RC=0** | **35 / 35 OK** |
| **Patched All-80 Clone** (`Instagram_X0R_457.0.0.55.73_ALL80_CLONE.apk`) | `com.instagram.x0r` (`2147483647`, `Insta X0R`) | **80 / 80** | `178,622,054` | `B582B929933C4E94A03CF377E7B95691E32AF1456C9B1F0A2C91F5B5F97EFC1A` | **RC=0** | **35 / 35 OK** |

---

## 2. Build, Unit Tests & Emitted DEX Audit

- **Gradle Build & Verification:**
  - `./gradlew :patches:buildAndroid :patches:test :extensions:instagram:test --no-daemon` → **`BUILD SUCCESSFUL`**
  - `:extensions:instagram:test` → **`10/10 PASS`**
  - `:patches:checkAndroidApi` (AnimalSniffer) → **`0` violations**
  - `:patches:test` (`InstagramExtensionSyncTest`) → **`PASS`** (exact 80 patches / 79 Feature IDs 1:1 wiring, zero `LX/*`, zero hardcoded MobileConfig IDs, zero `0x7f`, zero root tokens)
- **Emitted Bytecode Call-Site Audit (`audit_emitted_dex.py`):**
  - `DEFAULT76_VI.apk`: **88** extension classes, **62** distinct extension targets, **377** host bytecode call sites, `has_settings_activity=true`, `has_deeplink_scheme=true`, `raw_meta_receive_perm_left=false`.
  - `ALL80_CLONE.apk`: **88** extension classes, **64** distinct extension targets, **438** host bytecode call sites (`79x InstagramSettings.markApplied`, `43x spoofVersionCodeIfSelf`, `14x spoofLongVersionCodeIfSelf`, `7x/7x/7x/7x` MobileConfig `Z/D/J/String`, `2x isOwnCertificate`).
  - `diff_clone_manifest.py`: **`0`** shared `<application><provider android:authorities>` and **`0`** shared `<permission>` definitions between `DEFAULT76_VI` and `ALL80_CLONE` (only `<queries><provider android:authorities="com.facebook.pages.app.ig4work.tokenhandoff"/>` remains as a read-only package-visibility query).

---

## 3. Physical Flagship ARM64 Android 15 Results (`49d8c506`)

- **Device:** Xiaomi 12T Pro (`22081212G`), Android `15` (SDK `35`), `arm64-v8a`, `release-keys`.
- **Main Build (`DEFAULT76_VI.apk`):**
  - Install: `Performing Streamed Install` → **`Success`**
  - ART `dexopt verify`: **`Success`**
  - Cold-start Control Hub (`zaxor-instagram://settings`): **`LaunchState: COLD`**, **`TotalTime: 1033ms`**, pure VI (`0` EN leaks), `26/79 tính năng đang bật`
  - Live language switch `VI → EN`: **`PASS`** (`0` VI leaks)
  - Diacritic-free search (`"chan quang cao"`): **`PASS`** (`5` matches)
  - 1-Tap Ghost preset (`Ẩn danh`): **`PASS`** (`26/79 → 35/79`)
  - Diagnostics modal: **`AppliedPatches: 75`** (`75` default IDs + `Settings menu` = `76/76`)
  - Licenses modal (`GPL-3.0`): **`PASS`**
  - Rotation stress: **`PASS`** (`0` `WindowLeaked`)
  - Dynamic shortcut: **`PASS`** (`zaxor_instagram_x0r_settings`, `flags=0x85 [DynIc-rStr]`)
  - Cold-start `InstagramMainActivity` → `BloksSignedOutFragmentActivity`: **`TotalTime: 830ms`**, alive `pid=22805` across BG/FG cycles, **`TOTAL PSS: 296,719 KB`** (~290 MB)
  - Logcat audit: **`0` FATAL / `0` VerifyError / `0` WindowLeaked / `0` ANR / `0` X0R errors**
- **Side-by-Side Clone Build (`ALL80_CLONE.apk` installed alongside `DEFAULT76_VI.apk`):**
  - Simultaneous install (`com.instagram.android` + `com.instagram.x0r`): **`both_installed_simultaneously: true`**
  - Clone version metadata: `versionCode=2147483647 minSdk=28 targetSdk=37 versionName=457.0.0.55.73` (`application-label:'Insta X0R'`)
  - Clone ART `dexopt verify`: **`Success`**
  - Clone runtime init: **`Instagram X0R runtime ready (79 patches applied)`** (79 IDs + Settings menu = **80/80**)
  - Clone cold-start `InstagramSettingsActivity`: **`LaunchState: COLD`**, **`TotalTime: 4163ms`**, both Activity (`#48049`) and `InstagramSettingsDialog` (`#48050`) surfaces committed cleanly
  - Clone `InstagramMainActivity` → `BloksSignedOutFragmentActivity`: **`TotalTime: 288ms`**, same `pid=29186` alive
  - Logcat audit: **`0` FATAL / `0` breakpad crashes / `0` VerifyError**, clean uninstall verified.

---

## 4. Genuine Non-Root Android 12 Results (`127.0.0.1:16544`)

- **Device:** `ASUS_AI2205_A`, Android `12` (SDK `32`), `release-keys`, `which_su=NO_SU`, **`su_root_available=false`**, **`genuine_non_root=true`**.
- **Main Build (`DEFAULT76_VI.apk`):**
  - Install & ART `dexopt verify`: **`Success`** / **`Success`**
  - Cold-start Control Hub (`zaxor-instagram://settings`): **`LaunchState: COLD`**, **`TotalTime: 4411ms`**, `0` EN leaks in VI
  - Live `VI → EN` switch: **`PASS`** (`0` VI leaks)
  - Diacritic-free search (`"chan quang cao"`): **`PASS`** (`5` matches)
  - Ghost preset (`26/79 → 35/79`), Rotation stress, Dynamic shortcut: **`ALL PASS`**
  - Interactive Modals verified on genuine non-root:
    - **PIN (PBKDF2) / `FLAG_SECURE` Shield / HTTP-SOCKS5 Proxy**: **`PASS`**
    - **Diagnostics**: **`AppliedPatches: 75`**
    - **Licenses (`GPL-3.0` + `NO WARRANTY`)**: **`PASS`**
  - Cold-start `InstagramMainActivity`: **`TotalTime: 1222ms`**, alive `pid=11688`, **`TOTAL PSS: 234,770 KB`** (~229 MB), idle CPU **`1.0%`**
  - Logcat audit: **`0` FATAL / `0` VerifyError / `0` WindowLeaked / `0` ANR / `0` X0R errors**
- **Side-by-Side Coexistence (`com.instagram.android` + `com.instagram.x0r`):**
  - Simultaneous non-root install: **`both_installed_simultaneously: true`**
  - Clone ART `dexopt verify`: **`Success`**
  - Runtime note: `Instagram X0R runtime ready (79 patches applied)` logged cleanly; x86_64 emulator `houdini` translator faults inside stock `libbreakpad.so (force_dlopen+180)` when translating the renamed `arm64-v8a` package `com.instagram.x0r`, whereas native `arm64-v8a` hardware (`49d8c506`) runs `com.instagram.x0r` with `0` crashes. Both packages uninstalled cleanly after testing.
