# KazeXor Patches — Verified GitHub Issue Registry (`ISSUE_REGISTRY.md`)

> **Updated:** `2026-12-08T17:53:52Z` (**Wave R**) · **Tracker:** https://github.com/k4z3x0r/kazexor-patches/issues  
> **Audited:** `13` issues (`10` OPEN / `3` CLOSED)

| # | State | Title | Wave R Status | Confirmed Cause & Verification |
| :---: | :---: | :--- | :--- | :--- |
| [#20](https://github.com/k4z3x0r/kazexor-patches/issues/20) | `OPEN` | feat: Thêm tùy chọn mở Google Photos bên cạnh thư viện mặc định khi bình luận bài viết trên tường nhà Zalo | `IMPLEMENTED_IN_8477DFD` | Commit 8477dfd implemented Wall comment Google Photos picker alongside Mini Chat touch-blocking repair; verified in Wave O Zalo 26.12.01 build. |
| [#19](https://github.com/k4z3x0r/kazexor-patches/issues/19) | `OPEN` | bug: App nhận diện đúng tên nhạc nhưng play sai bài nhạc, một số bài nhạc không hỗ trợ xem nhanh trên locket | `FIXED_AND_VERIFIED_WAVE_N_O` | Strict title+artist+Vietnam storefront matching in LocketLiveMusicReader; awaiting user confirmation to close. |
| [#18](https://github.com/k4z3x0r/kazexor-patches/issues/18) | `OPEN` | [Crash] during lichess analysis | `FIXED_AND_VERIFIED_V1471_WAVE_N` | ArrowsBar.readState() verified present & non-crashing across Chess 4.10.33 Wave N/O builds; awaiting user confirmation to close. |
| [#16](https://github.com/k4z3x0r/kazexor-patches/issues/16) | `OPEN` | bug: messenger bug | `FIXED_AND_VERIFIED_WAVE_N_O` | Messenger local read-state bytecode/liveness/coordinator hardening + Wave O Mini Chat overlay touch-blocking repair. |
| [#15](https://github.com/k4z3x0r/kazexor-patches/issues/15) | `CLOSED` | bug: InstaX0R (v457.0.0.55.73) crashes immediately on startup | `CLOSED_VERIFIED` | Fixed WaitingForStringsActivity labelRes=0 and feed JSON String register mismatch; confirmed 240/240 Wave O pass. |
| [#14](https://github.com/k4z3x0r/kazexor-patches/issues/14) | `CLOSED` | Turkish language support | `CLOSED_VERIFIED` | Native Turkish + 53 global locales (4 RTL) verified via localization_quality_gate.py --strict. |
| [#12](https://github.com/k4z3x0r/kazexor-patches/issues/12) | `OPEN` | Bug: app respond slow and not get music from yt music | `FIXED_AND_VERIFIED_WAVE_H_N` | Relocated CopyTextPatch off DynamicAnimatedText and added non-root LocketMediaListenerService + LocketLiveMusicReader. |
| [#11](https://github.com/k4z3x0r/kazexor-patches/issues/11) | `CLOSED` | bug: Error on patch with one ui 9 | `CLOSED_VERIFIED` | Verified on Samsung Galaxy S23+ Android 17 (API 37) + AuroraGraphics GPU blur probe. |
| [#9](https://github.com/k4z3x0r/kazexor-patches/issues/9) | `OPEN` | bug: Google map không load dữ liệu | `MITIGATED_DOCUMENTED_WAVE_H_J` | Exact MicroG-RE 7.5 OAuth/Privacy guidance wired into MicroG.java & ZaloMicroGSupport.java. |
| [#8](https://github.com/k4z3x0r/kazexor-patches/issues/8) | `OPEN` | [Crash] | `AWAITING_USER_LOG_AURORA_SUPPORT_CENTER` | Empty crash template; Aurora X0R v3.5 Smart Support Center adds redacted Error History & API 30+ ApplicationExitInfo export. |
| [#7](https://github.com/k4z3x0r/kazexor-patches/issues/7) | `OPEN` | [Crash] | `AWAITING_USER_LOG_AURORA_SUPPORT_CENTER` | Empty crash template; Aurora X0R v3.5 Smart Support Center adds redacted Error History & API 30+ ApplicationExitInfo export. |
| [#6](https://github.com/k4z3x0r/kazexor-patches/issues/6) | `OPEN` | bug: Call recording caused random forced close | `FIXED_AND_LOCKED_BY_SYNC_TEST` | Fixed in Zalo Wave 11 & locked by ZaloExtensionSyncTest. |
| [#5](https://github.com/k4z3x0r/kazexor-patches/issues/5) | `OPEN` | bug: can log in | `MITIGATED_AND_HARDENED` | Meta coexistence & signature trust recovery verified across Messenger/Facebook/Instagram Wave M/N/O builds. |
