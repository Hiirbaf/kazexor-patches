# KazeXor Patches — Master Application Registry (`APP_REGISTRY.md`)

> **Repository:** https://github.com/k4z3x0r/kazexor-patches  
> **Last Updated:** `2026-12-08T17:53:52Z` (**Wave R** — 1,600 Live Verified Patches, 15 Active Apps, Aurora X0R v3.5 53 Languages + 4 RTL, In-App Support Center, Zalo Issue #22 Fix & Shared D8 `RETURN_VOID` Hardening)  
> **Total Scale:** **`1,600` Non-Root Morphe Patches** (`1,600` Default-ON / `0` Opt-In) across **15 Active Android Applications** & **16 Extension Modules** (ChatGPT `com.openai.chatgpt` explicitly owner-removed in commit `42ab9f0`).

---

## 1. Authoritative 15-App Portfolio Inventory

| # | Application | Package Name | Total Patches (Default / Opt-In) | Non-Root Production Status |
| :---: | :--- | :--- | :---: | :--- |
| 1 | **Instagram** | `com.instagram.android` | **240** (`240` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 2 | **Discord** | `com.discord` | **199** (`199` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 3 | **Messenger** | `com.facebook.orca` | **167** (`167` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 4 | **Facebook** | `com.facebook.katana` | **151** (`151` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 5 | **Locket Widget** | `com.locket.Locket` | **137** (`137` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 6 | **Zalo** | `com.zing.zalo` | **132** (`132` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 7 | **Google Maps** | `com.google.android.apps.maps` | **102** (`102` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 8 | **SoundCloud** | `com.soundcloud.android` | **74** (`74` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 9 | **Netflix** | `com.netflix.mediaclient` | **71** (`71` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 10 | **Threads** | `com.instagram.barcelona` | **69** (`69` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 11 | **Spotify** | `com.spotify.music` | **63** (`63` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 12 | **Chess.com** | `com.chess` | **56** (`56` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 13 | **CapCut** | `com.lemon.lvoverseas` | **48** (`48` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 14 | **Google Photos** | `com.google.android.apps.photos` | **46** (`46` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |
| 15 | **Tinder** | `com.tinder` | **45** (`45` / `0`) | **VERIFIED 100% NON-ROOT (Wave R)** |

---

## 2. Universal Policy, Non-Root & Quality Invariants

- **100% Non-Root Production Runtime:** Zero `su`, Magisk, KernelSU, LSPosed, Xposed, `Runtime.exec`, `SYSTEM_ALERT_WINDOW`, `WRITE_SETTINGS`, `QUERY_ALL_PACKAGES`, `MANAGE_EXTERNAL_STORAGE`, or `REQUEST_INSTALL_PACKAGES` (enforced by `scripts/portfolio_quality_gate.py --strict-warnings`).
- **Zero DRM / Billing / Fair-Play / Anti-Tamper Bypasses:** Netflix Widevine L1 untouched (`PlayerActivity` explicitly excluded from Wave R browse filters), Spotify zero DRM/paywall/ad bypass, Chess.com strict post-game fair-play lock, Google Photos zero Pixel/storage spoofing, Discord zero Nitro/ToS exploits, Tinder zero server-entitlement spoofing, CapCut strictly policy-clean (zero `libluster.so` / `PGL` / `CrackingInterceptor` / VIP / watermark bypasses).
- **Aurora X0R v3.5 Global Localization & Support Center:** 53 verified locales (4 RTL: `ar`, `fa`, `he`, `ur`) × 192 keys = **10,176 verified strings**, plus privacy-preserving Support Center (`AuroraRedactor` 16 secret/PII patterns, `mailto:nguyenngocanhtuwork@gmail.com`, GitHub Issues, truthful unconfigured Telegram status) across **15/15 apps**.
- **Owner-Removed Exclusions:** ChatGPT (`com.openai.chatgpt`) was explicitly removed by repository owner in commit `42ab9f0` and remains excluded.
