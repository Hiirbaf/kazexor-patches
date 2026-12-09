## Summary / Tóm tắt

- **Target app(s) / Ứng dụng mục tiêu:** <!-- e.g. Instagram, Zalo, Messenger, Discord, CapCut, ... -->
- **Target APK version(s) / Phiên bản APK:** <!-- e.g. 457.0.0.55.73, 26.12.01 -->
- **Type / Loại thay đổi:** <!-- feat / fix / perf / docs / ci / chore -->
- **Related issue(s) / Issue liên quan:** <!-- e.g. Fixes #29, Refs #20 -->

## Changes & Root Cause / Thay đổi chính & Nguyên nhân gốc

-

## Engineering & Policy Compliance / Tuân thủ kỹ thuật & bảo mật

- [ ] **100% Non-Root Production:** Zero `su`, Magisk/LSPosed/Xposed, `Runtime.exec`, `SYSTEM_ALERT_WINDOW`, `QUERY_ALL_PACKAGES`, or `MANAGE_EXTERNAL_STORAGE`
- [ ] **Policy & Fair-Play Safe:** Preserves paid tiers/VIP/Pro/DRM/Widevine/billing/watermarks/View-Once privacy/Chess.com live-match fair-play
- [ ] **Zero Hardcoded Obfuscation:** Zero `LX/...`, `Lp/...`, or `0x7f......` hex resource IDs; structural fingerprints & dynamic resource lookup only
- [ ] **Bytecode & API 26+ Safety:** `RETURN_VOID` param hooks guarded (`ReturnVoidSafety`/`ReturnHookSafety`), `invoke-static/range` where applicable, API 28–35+ calls outlined into `Api28`/`Api29`/`Api30`/`Api31`/`Api33`
- [ ] **Reversible & Non-Blocking:** Every optional switch is wired end-to-end and cleanly reverts when toggled OFF; no synchronous disk I/O on Main Thread
- [ ] **License & Provenance:** Compatible upstream sources credited with exact commit SHA in `NOTICE` (zero `NOASSERTION`/`NONE` code copied)

## Verification Evidence / Bằng chứng kiểm chứng

- [ ] `./gradlew test :patches:buildAndroid :patches:checkAndroidApi :patches:generatePatchesList --no-daemon` passes locally (`0` API 26 violations)
- [ ] All 9 automated gates pass (`portfolio_quality_gate --strict-warnings`, `feature_gap_gate --strict`, `localization_quality_gate --strict`, `support_center_gate --strict`, `verify_return_hooks_audit --strict`, `test_discord_bootstrap.mjs`, `test_device_coordinator.py`, `test_crash_triage_engine.py`, `test_diagnostic_processor.py`)
- [ ] Real stock APK patched with Morphe CLI `--validate` (zero `--force`) & verified with `apksigner` *(when touching bytecode/UI)*
- [ ] Runtime ART `dex2oat` (`0` `VerifyError`) & live ON/OFF verified on physical Android / genuine non-root (`su = NO_SU`) *(when touching bytecode/UI)*
- [ ] No secrets, tokens, keystores, or APK/APKM/XAPK binaries committed
