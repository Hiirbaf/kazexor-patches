# KazeXor Patches — Verified APK Version & Static Audit Registry (`APK_VERSION_REGISTRY.md`)

> **Updated:** `2026-12-08T18:01:43Z` (**Wave R**) · **Bundle:** `patches-1.67.0.mpp`  
> **Static Verification:** **17/17 targets PASS** (**15/15 unique apps**) · **308/308 DEX files verified via `dexdump -c`** · **0 forbidden permissions added** · **Aurora 6/6 on 100% of builds**.

| Target | Package | Version | ABIs | Size (MB) | DEX (`dexdump -c`) | Aurora | SHA-256 (prefix) | Status |
| :--- | :--- | :--- | :--- | ---: | :---: | :---: | :--- | :---: |
| Instagram 457.0.0.55.73 (Clone com.instagram.x0r) | `com.instagram.x0r` | `457.0.0.55.73` | `arm64-v8a` | 169.62 | `36/36` | `6/6` | `85776831A37FA004` | `PASS` |
| Discord 356.11 (Clone com.discord.x0r) | `com.discord.x0r` | `356.11 - Stable` | `arm64-v8a` | 248.73 | `5/5` | `6/6` | `ACC9400611A7C515` | `PASS` |
| Messenger 589.0.0.118.98 (Clone com.facebook.orca.x0r) | `com.facebook.orca.x0r` | `589.0.0.118.98` | `arm64-v8a` | 114.7 | `21/21` | `6/6` | `F2E9D91CF7512EE5` | `PASS` |
| Facebook 589.0.0.103.55 (Clone com.facebook.katana.x0r) | `com.facebook.katana.x0r` | `589.0.0.103.55` | `arm64-v8a` | 139.18 | `36/36` | `6/6` | `820E7B1084A3FAEC` | `PASS` |
| Locket 1.247.3 | `com.locket.Locket` | `1.247.3` | `arm64-v8a, armeabi-v7a, x86, x86_64` | 193.48 | `7/7` | `6/6` | `58E37A78DF59A080` | `PASS` |
| Zalo 26.12.01 (Clone com.zing.zalo.clone) | `com.zing.zalo.clone` | `26.12.01` | `arm64-v8a, armeabi-v7a` | 178.96 | `8/8` | `6/6` | `2E2E910A67B232E4` | `PASS` |
| Google Maps 26.49.00 (Clone app.zaxor.android.apps.maps) | `app.zaxor.android.apps.maps` | `26.49.00.1032234246` | `arm64-v8a, armeabi-v7a, x86, x86_64` | 267.43 | `14/14` | `6/6` | `DC110222B467DA44` | `PASS` |
| SoundCloud 2026.12.03-release (Clone) | `com.soundcloud.android.zaxor` | `2026.12.03-release` | `arm64-v8a` | 54.34 | `12/12` | `6/6` | `2E21B1A76C71EB58` | `PASS` |
| Threads 457.0.0.57.74 ARM64 (Clone com.instagram.barcelona.zaxor) | `com.instagram.barcelona.zaxor` | `457.0.0.57.74` | `arm64-v8a` | 162.21 | `24/24` | `6/6` | `7BF78FA460BD19EB` | `PASS` |
| Threads 457.0.0.57.74 x86_64 (Emulator) | `com.instagram.barcelona` | `457.0.0.57.74` | `x86_64` | 174.26 | `24/24` | `6/6` | `E9ACDC98D1A42020` | `PASS` |
| Netflix 9.95.0 | `com.netflix.mediaclient` | `9.95.0 build 3 74918` | `arm64-v8a` | 62.39 | `8/8` | `6/6` | `7ECC343F0B853AE4` | `PASS` |
| Spotify 9.2.6.2785 (Clone) | `com.spotify.music.x0r` | `9.2.6.2785` | `arm64-v8a, armeabi-v7a, x86, x86_64` | 156.02 | `16/16` | `6/6` | `EA40C2D4CA99E9EE` | `PASS` |
| Chess.com 4.10.33-googleplay (Clone) | `com.chess.x0r` | `4.10.33-googleplay` | `arm64-v8a` | 223.66 | `10/10` | `6/6` | `77023A1C682CE401` | `PASS` |
| CapCut 20.5.0 (Clone com.lemon.lvoverseas.x0r) | `com.lemon.lvoverseas.x0r` | `20.5.0` | `arm64-v8a, armeabi-v7a` | 327.82 | `50/50` | `6/6` | `66BB8B71557A4CE8` | `PASS` |
| Google Photos 8.3.0 (Clone com.google.android.apps.photos.x0r) | `com.google.android.apps.photos.x0r` | `8.3.0.1035852144` | `arm64-v8a, armeabi-v7a, x86, x86_64` | 216.5 | `11/11` | `6/6` | `A3030E024FD5E57E` | `PASS` |
| Tinder 17.46.1 (Clone com.tinder.x0r) | `com.tinder.x0r` | `17.46.1` | `arm64-v8a` | 93.07 | `13/13` | `6/6` | `AD0528DA97D42EA3` | `PASS` |
| Tinder 17.45.0 (Compat) | `com.tinder` | `17.45.0` | `arm64-v8a` | 103.76 | `13/13` | `6/6` | `FF661CF52333ABB8` | `PASS` |

## Upstream Version Migration Probes

- **Threads `458.0.0.54.164` (`com.instagram.barcelona`):** Probed during Wave R (`45/62` passed, `17` failed). Meta stripped Jetpack Compose `sourceInformation` markers (`PostDenseUfi.kt:*`, `PostVideo.kt:*`, `FocusedProfilePictureScreen`, `BarcelonaMainTabsScreen`), matching why upstream `SysAdminDoc/HushThreads` also remains pinned to `457.0.0.57.74`. Wave R proactively hardened `playInternal` (`ThreadLocal<WeakReference<Object>>` zero-arg D8 guard) and dual `.repository.PermalinkScreenCoordinator` resolution for future migration.
