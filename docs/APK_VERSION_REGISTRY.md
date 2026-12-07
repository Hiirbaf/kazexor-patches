# KazeXor Patches — Master Stock & Patched APK Version Registry (`APK_VERSION_REGISTRY.md`)

> **Verification Policy:** Every checksum below was computed directly from verified official stock packages and locally built, `apksigner verify`-checked, `dexdump -c`-verified signed output APKs tested on physical Android 15 (`49d8c506`) and genuine Non-Root Android 12 (`127.0.0.1:16544`, `SU=NO_SU`).

---

## 1. Verified Stock Baseline & Final Patched APK Checksums (All 10 Apps)

| App | Package Name | Primary Verified Version (`versionCode`) | Stock APK / Bundle SHA-256 | Final Verified Patched APK & Applied Count | Patched APK Size (B) | Patched APK SHA-256 | Bytecode & Signature Gate |
| :--- | :--- | :--- | :--- | :--- | ---: | :--- | :--- |
| **Messenger** | `com.facebook.orca` | `589.0.0.118.98` (`347826165`) | `8C47C0B71841075E076FBD46998017914DFCDC5472A57FBBDCFECDB1EA4CE97E` | `messenger-589.0.0.118.98-x0r-all162-vi.apk` (`162/162` stock-pkg, `164` total) | `120,289,822` | `9F3C971BA3B7BABEBBF03D227658A5CC1483F604ED7523C2470BA36C53B05948` | `apksigner RC=0` · `dexdump 21/21 PASS` |
| **Zalo** | `com.zing.zalo` | `26.12.01` (`261201901`) | `108086EF62E9BD4CB9D656E71358F67A4557D0D7CA58ECD132E3619E2B16EAE5` | `zalo-261201-w10-full-main.apk` (`124/124` main, `125/125` clone `1E6DF9A6...`, `127` total) | `187,228,785` | `CA8A501A08E721E527342C848F0C271DC7E3AC4725E8F5A81C6D369008E90A6C` | `apksigner RC=0` · `--validate PASS` |
| **Locket Widget** | `com.locket.Locket` | `1.247.3` (`636`) | `229432CD9F76F7387D19C9FC6DA8D89B5756D26F893469EFC088EE0D561532BA` | `locket-1.247.3-wave12.apk` (`122/122` default; `all126` `C4878070...`, `126` total) | Verified | `2D738E4D462224B412358B501E1AD787A572620DFD4077C7F9BC895B75E5FA61` | `apksigner RC=0` · HBC v96 + DEX PASS |
| **Google Maps** | `com.google.android.apps.maps` | `26.47.00.1022347503` (`1068892333`) | `9136B1919A1580DF6F6A351C2516B062A2C7F00A8554155F24D12285DDDC9CC5` | `zaxor-maps-26.47.00-waveC-default.apk` (`89/89` default, `101` total; `26.44.06` also verified) | `105,785,191` | `73011C0C071AEEF7FDD345464B687193ACC1FD929A20A26AA3C825141E104A6A` | `apksigner RC=0` · `dexdump 14/14 PASS` |
| **Instagram** | `com.instagram.android` | `457.0.0.55.73` (`386314341`) | `2B6654E7D42779742A5A203F477A5790F5B2ED40B0C49474685000E8F9DC5BD1` | `DEFAULT76_VI` (`76/76` default) · `ALL80_CLONE` `B582B929...` (`80/80` clone) | `178,028,134` | `B1F5F78967C03FBF3AFC2F2217B2EE4FAA4EB8A992A81EFCE0FD97CE7047D1B4` | `apksigner RC=0` · `dexdump 35/35 PASS` |
| **SoundCloud** | `com.soundcloud.android` | `2026.12.03-release` (`384050`) | `CEFD78A60F5EF0191E0AC297AC8A99647FC49EDB2F9E1789DF434172ED85A4BC` | `soundcloud-2026.12.03-x0r-all61.apk` (`61/61` stock-pkg, `62` total) | `56,470,058` | `517C98EC52910F37CDB00B8C486946D1C7CBB7D11696BFFCF1C6154E46E7F58D` | `apksigner RC=0` · `dexdump 10/10 PASS` |
| **Netflix** | `com.netflix.mediaclient` | `9.95.0 build 3 74918` (`74918`) | `CFF08A3063AE3D018F3E393B7EE6A8D44F0BA38B5960C6BFCE6B8FFA9023B362` | `netflix-9.95.0-74918-x0r-all60.apk` (`60/60` all patches) | `65,980,169` | `4178A092005B3551A9CA7591532AFF830BC63B0CE7D7B73172F57793FC1CCBEE` | `apksigner RC=0` · `dexdump 8/8 PASS` |
| **Threads** | `com.instagram.barcelona` | `457.0.0.57.74` (`512708498` / `512708510`) | ARM64: `2FC68972...F8DF9464`<br>x86_64: `D801002D...DB368334` | `51/51` Stock `71D82FF4...` · `54/54` ARM64 Clone `E3130D6F...` · `58/58` All-58 `A0663316...` | `181,836,568` (`182,004,504` all-58) | `A0663316AEC63ABE6287D99585104A353FF149A8F175833B6D68C77F93F69D2E` | `apksigner RC=0` · `dexdump 22/22 PASS` |
| **Chess.com** | `com.chess` | `4.10.33-googleplay` (`280151`) | `9429FB19BE003C2A6BEF07ABA3E49A7E5E792929330577EA1BC843E027CB103B` | `chess-x0r-4.10.33-patched.apk` (`45/45` default; `49/49` opt-in `2013B9DD...`; Wave E `LichessSecurity` + hardened `DoubleBackExit`/`AudioHapticsControl`/`LocalCustomTitle`/Stockfish UI/bilingual TTS) | `234,002,563` | `E46AF684C23FD9EFEE5CCF1CE65512D325BCD2FFFBA9CCA361635C0F867A0724` | `apksigner RC=0` · `dexdump 10/10 PASS` |
| **Spotify** | `com.spotify.music` | `9.2.6.2785` (`149179431`) & `9.2.4.2659` (`148916405`) | `9.2.6.2785`: `C046380C5CF0C069CD6AC13E645B99BD808CA59996C07BA3559762B217E465DE`<br>`9.2.4.2659` base: `D7B7140EDA172D68FF8C6AC5212A8647FD099B15F3CA6BE96DEBAF58E9AF636D` | `spotify-9.2.4.2659-x0r-true-all41-clone.apk` (`41/41` all-opt-in clone; `def22` `0E65002F...`) | `88,425,227` | `B131B2F7C5A68F0F5C311208F07745F47D99DDDFF7C6420580213D9AF7F7BFAD` | `apksigner RC=0` · `dexdump 16/16 PASS` |

---

## 2. Forward-Compatibility Probes (Honest Non-Claimed Targets)

- **Google Maps `26.49.00.1032234246`** (stock SHA-256 `E36B7A731FD804A60E282AE5946BAE6517A5C1F468784205A4C9D2F454008133`): Probed via Morphe CLI `--continue-on-error` -> **`62 / 89`** default patches already apply cleanly; remaining Android Auto projection (`maps-car`) & voice contract classes require upstream remapping, so `26.49` is **intentionally omitted** from `COMPATIBILITY_MAPS` until 100% green.
