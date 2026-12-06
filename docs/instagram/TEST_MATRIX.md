# Instagram X0R — Test Matrix (`TEST_MATRIX.md`)

> Target APK: `com.instagram.android` `457.0.0.55.73` (`versionCode=386314341`, `minSdk=28`, `targetSdk=37`, `arm64-v8a`)
> Suite: **80 verified patches** (`76` default + `4` opt-in; `79` canonical Feature IDs + `Settings menu`).

---

## 1. Automated Build, Unit, Bytecode & Static Verification Matrix

| Layer | Command / Tool | Scope | Pass Criteria | Status |
| :--- | :--- | :--- | :--- | :---: |
| **Extension Unit Tests** | `./gradlew :extensions:instagram:test` | `InstagramExtensionTest` (10 suites): VI/EN 0-leak purity across all 79 IDs, diacritic-free search, PBKDF2 PIN hashing & 5-attempt lockout, allowlist JSON backup/restore redaction, MobileConfig `Z/String/J/D` overrides, URL sanitizer, Master Pause & CrashGuard | `10/10 PASS`, `0` skipped | **PASS** |
| **Android API Compatibility** | `./gradlew :patches:checkAndroidApi` | AnimalSniffer check on desugared patches JAR against Android API 26+ signatures | `0` API violations | **PASS** |
| **Patch Build & Bundle** | `./gradlew :patches:buildAndroid :patches:generatePatchesList` | Full multi-app Morphe `.mpp` bundle + `patches-list.json` metadata generation | `BUILD SUCCESSFUL`, valid `.mpp` | **PASS** |
| **Sync & Contract Tests** | `./gradlew :patches:test` | `InstagramExtensionSyncTest`: 1:1 parity between 79 canonical Feature IDs and Kotlin patches (80 total with Settings menu), zero `LX/*` hardcoded classes, zero hardcoded 64-bit MobileConfig IDs, zero `0x7f` IDs, zero root/su/LSPosed tokens | `100% PASS` | **PASS** |
| **Morphe Patch Validation (3 Variants)** | `morphe-cli patch --validate` | `DEFAULT76_VI` (`76` applied), `DEFAULT76_EN` (`76` applied), `ALL80_CLONE` (`80` applied) on official Meta-signed `457.0.0.55.73` `.xapk` | `RC=0` on all 3 variants | **PASS** |
| **Cryptographic Signature Verification** | `apksigner verify --print-certs` | Original Meta `.xapk` (base + splits) and all 3 patched APKs | `RC=0` on original & all 3 patched APKs | **PASS** |
| **Dalvik Bytecode Verifier** | `dexdump -c` | Every DEX file (`classes.dex` .. `classes35.dex`) in all 3 patched APKs | **`35/35 OK`** on all 3 variants | **PASS** |
| **Emitted DEX Call-Site Audit** | `audit_emitted_dex.py` | Verify extension classes, manifest declarations, and actual host call sites in emitted DEXes | `62` distinct targets / `377` calls (`DEFAULT76`); `64` targets / `438` calls (`ALL80_CLONE`, `79/79 markApplied`) | **PASS** |
| **Clone Manifest Isolation Audit** | `diff_clone_manifest.py` | Diff `<application><provider android:authorities>` and `<permission>` between `DEFAULT76_VI` and `ALL80_CLONE` | `0` shared `<application><provider>` authorities, `0` shared permissions | **PASS** |

---

## 2. Real-Device & Genuine Non-Root E2E Test Matrix

All ADB operations were strictly serialized via `scripts/device_coordinator.py` FIFO locks.

| Test Case | Physical Android 15 Flagship (`49d8c506`, `Xiaomi 12T Pro`, `arm64-v8a`, SDK 35) | Genuine Non-Root Android 12 (`127.0.0.1:16544`, `ASUS_AI2205_A`, `which_su=NO_SU`, SDK 32) |
| :--- | :---: | :---: |
| **T01:** Clean non-root `adb install` (`DEFAULT76_VI.apk`) | **PASS** (`Success`) | **PASS** (`Success`) |
| **T02:** ART `cmd package compile -m verify -f` | **PASS** (`Success`) | **PASS** (`Success`) |
| **T03:** Cold-start `zaxor-instagram://settings` Hub in pure VI (`0` EN leaks) | **PASS** (`1033ms`, `0` leaks) | **PASS** (`4411ms`, `0` leaks) |
| **T04:** Live 3-way language toggle `VI → EN` (`0` VI leaks) | **PASS** (`0` leaks) | **PASS** (`0` leaks) |
| **T05:** Diacritic-free Vietnamese search (`"chan quang cao"`) | **PASS** (`5` hits) | **PASS** (`5` hits) |
| **T06:** 1-Tap Ghost Preset (`26/79 → 35/79`) | **PASS** | **PASS** |
| **T07:** Interactive PIN (PBKDF2) / `FLAG_SECURE` / Proxy Modal | **PASS** | **PASS** |
| **T08:** Diagnostics Modal (`AppliedPatches` runtime count) | **PASS** (`AppliedPatches: 75`) | **PASS** (`AppliedPatches: 75`) |
| **T09:** Licenses Modal (`GPL-3.0 §0 / §5(d)` + `NO WARRANTY`) | **PASS** | **PASS** |
| **T10:** Orientation / Rotation Stress Test | **PASS** (`0` `WindowLeaked`) | **PASS** (`0` `WindowLeaked`) |
| **T11:** Dynamic Launcher Shortcut (`zaxor_instagram_x0r_settings`) | **PASS** (`flags=0x85`) | **PASS** (`flags=0x85`) |
| **T12:** Cold-start `InstagramMainActivity` → Bloks Signed-Out & BG/FG survival | **PASS** (`pid=22805`, `TotalTime: 830ms`, `PSS ~290 MB`) | **PASS** (`pid=11688`, `TotalTime: 1222ms`, `PSS ~229 MB`, idle CPU `1.0%`) |
| **T13:** Side-by-Side Coexistence Install (`com.instagram.android` + `com.instagram.x0r`) | **PASS** (`both_installed_simultaneously: true`, `clone_dexopt: Success`) | **PASS** (`both_installed_simultaneously: true`, `clone_dexopt: Success`) |
| **T14:** Side-by-Side Clone Cold Launch (`InstagramSettingsActivity` + `InstagramMainActivity`, `79 patches applied`) | **PASS** (`TotalTime: 4163ms` Hub, `288ms` Main, `pid=29186` alive, `0` crashes) | **ENV-LIMITED** (Intel `houdini` x86_64 translator quirk in stock `libbreakpad.so` after `Instagram X0R runtime ready (79 patches applied)`; native `arm64-v8a` PASS) |
| **T15:** Full Logcat Audit (`0` FATAL / `0` VerifyError / `0` WindowLeaked / `0` ANR) | **PASS** (`0` fatals) | **PASS** (`0` fatals on MAIN) |
| **T16:** Post-Test Device Hygiene Cleanup | **PASS** (clean uninstall + FIFO release) | **PASS** (clean uninstall + FIFO release) |
