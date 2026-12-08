# CapCut X0R (`com.lemon.lvoverseas`) — Bug & Remediation Tracker

| ID | Severity | Description | Root Cause | Resolution | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| CAP-001 | High | `CapCutAppLock.derivePinHash` returned `null` in JVM unit tests | `android.util.Base64` stubs return `null` under `isReturnDefaultValues=true` | Switched to `java.util.Base64.getEncoder()/getDecoder()` (native Android API 26+ & pure JVM) | **FIXED & VERIFIED** |
| CAP-002 | Medium | Morphe `rawResourcePatch` deprecation warning in `CapCutDraftsAndStoragePatches.kt` | Legacy Morphe 2.6 API | Migrated to `patch(...)` + `listApkEntries` + `resourceFile` | **FIXED & VERIFIED** |
| CAP-003 | Medium | `apksigner verify` without `--min-sdk-version 24` flagged missing v1 `MANIFEST.MF` on `minSdk=23` CapCut APK | Morphe CLI signs using APK Signature Scheme v2 for Android 7.0+ (API 24+) | Verified with `apksigner verify --min-sdk-version 24` (`Verified using v2 scheme: true`, Android 7–18 compliant) | **VERIFIED** |
