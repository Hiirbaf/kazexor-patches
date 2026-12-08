# CapCut X0R (`com.lemon.lvoverseas`) — Verification & Test Results

> **Target Stock APK:** `com.lemon.lvoverseas` `20.5.0` (`versionCode 20501600`, `minSdkVersion 23`, `targetSdkVersion 36`, official cert `6f33fd44...db31`)

## 1. Automated Unit, Bridge & Policy Gates
- `:extensions:capcut:test` — **PASS** (`CapCutExtensionLogicTest`: PBKDF2-100k PIN lock, settings persistence, draft notes vault, link sanitizer, audio controller)
- `:patches:test` — **PASS** (`CapCutExtensionSyncTest` + `ExtensionBridgeVerificationTest` `16/16` `.mpe` bundles)
- `:patches:checkAndroidApi` — **PASS** (AnimalSniffer Android API 26, `0` violations)
- `scripts/support_center_gate.py --strict` — **PASS** (`15/15` apps verified)
- `scripts/portfolio_quality_gate.py --strict-warnings` — **PASS** (`0` blockers, `0` warnings)

## 2. Live Stock APK Patching & Static Integrity (`20.5.0`)
- Verified via Morphe CLI `--validate` with **ALL 44/44** CapCut patches enabled (default + opt-in + side-by-side clone `com.lemon.lvoverseas.x0r`), `apksigner verify --min-sdk-version 24`, `aapt2 dump permissions` (`0` forbidden permissions), Aurora X0R v3.5 marker check, and `dexdump -c` across 100% of root DEX files.
- Live dual-device FIFO E2E execution results (Physical ARM64 Android 15 `49d8c506` & Genuine Non-Root Android 12L `127.0.0.1:16544`) recorded in Step 9 release validation.
