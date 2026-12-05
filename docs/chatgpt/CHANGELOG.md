# ChatGPT Patches Changelog

## v1.0.2 / `feat/chatgpt-patches` (2026-12-06)
### Added
- **40 Morphe Patches** for `com.openai.chatgpt` (`1.2026.335`, `1.2026.328`) across Declutter, Chats & Productivity, Privacy & Security, Appearance & Display, and System & Distribution.
- **21 Java Extension Classes** (`extensions/chatgpt/`) delivering a bilingual Vietnamese/English `ChatGPT X0R` Settings Hub, Master Pause, Prompt Library, 4-format Chat Exporter (`.md`, CSP-hardened `.html`, `.json`, `.txt`), Bulk Backup, Offline Diacritic-Insensitive Local Search, Fenced Code Block Extractor, Local SQLite Chat Analytics, Live Statsig Feature Flag Explorer, AMOLED Dark Theme Studio (Pure Black / Midnight / Obsidian), Fail-Closed Biometric/PIN App Lock, 15-API `SafeVibrator`, Region/Locale/TimeZone Spoofing, Custom UI & Monospace Font Engine, Signature + SigningInfo Spoofing, and Install Source Spoofing.
- **Contract & Unit Test Suite:** `ChatGptExtensionLogicTest.java` (16 JVM tests) & `ChatGptExtensionSyncTest.kt` (enforcing 40 patches, 39 1:1 feature IDs, and DEX bridge signatures).
- **Host-Wide Shared-Device FIFO Coordinator & ADB Broker:** `tools/device-coordinator/device_coordinator.py` with Windows OS mutex (`CreateMutexW`), atomic `fsync`/`os.replace` state persistence, dead-PID-only crash recovery (active lease + dead queued heads), strict ADB security broker, and 3 unit/concurrency/security tests.

### Security & Hardening
- Hardened `ChatGptSettingsActivity` (`android:exported="false"`), removed `BROWSABLE` category, and guarded `MainActivity` `zaxor-chatgpt://settings` intent handling with `ChatGptAppLock.isLocked()`.
- Enforced fail-closed behavior in `ChatGptLockActivity` and `FLAG_SECURE` propagation across `ChatGptSettingsDialog` and all sub-dialogs.
- Removed unconditional `HostnameVerifier` bypass from opt-in `BypassSslPinningPatch` (preserving TLS hostname verification).
- Added strict HTML CSP header, `&#39;` escaping, plaintext bulk-export confirmation, and API 33 `ClipDescription.EXTRA_IS_SENSITIVE`.
- Added full GPL-3.0 attributions for all 7 upstream ChatGPT projects in `NOTICE` and `THIRD_PARTY_NOTICES.md`.
