# Messenger X0R — Feature & Capabilities Matrix

Comparison of **Messenger X0R (`kazexor-patches`, 51 modular patches)** against existing community Messenger patch suites audited during research:

| Capability | Messenger X0R (`kazexor-patches`) | HushMessenger (`v0.32.0`) | De-Vanced | Prophet1218 | rushiforai | quang-patches | FacebookGoodies |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **Target Verified on `589.0.0.118.98`** | **Yes (51/51)** | Locked to 588 | 586 only | 588 | 576 | 575 | 589 (Xposed) |
| **100% Non-Root (No LSPosed/Magisk)** | **Yes** | Yes | Yes | Yes | Yes | Yes | No (Root/Xposed) |
| **Zero Hardcoded `LX/*` / Version Locks** | **Yes** | No (~130 pins) | Partial | Yes | No | Yes | No |
| **100% Pure VI / EN Control Hub + Default-VI APK Option** | **Yes (Live + `-O defaultLanguage=vi`)** | EN only | No | No | No | No | No |
| **Zero-CPU-Spin Lock-Free Settings Cache** | **Yes** | No (#320) | N/A | N/A | N/A | N/A | N/A |
| **Cold-Start Deep Link (`M4aAppComponentFactory` Fix)** | **Yes** | No | No | No | No | No | No |
| **Master Pause + CrashGuard Safe Mode** | **Yes** | No | No | No | No | No | No |
| **JSON Settings Export & Import (Allowlisted v1)** | **Yes** | Open (#318) | No | No | No | No | No |
| **Coexistence & Trust Restore (Re-signed Builds)** | **Yes** | Yes | No | No | Partial | No | N/A |
| **Quicksnap & View Once Unlimited Replay + Anti-Seen (Classic + GraphQL + E2EE)** | **Yes** | No | No | No | No | No | No |
| **Save Quicksnap & View Once (Non-Root MediaStore Pill + Swipe Auto-Save + E2EE Save)** | **Yes** | No | No | No | No | No | No |
| **Quicksnap Select All Recipients (1-Tap + Auto Multi-Page Pagination)** | **Yes** | No | No | No | No | No | No |
| **Hide Read Receipts (Standard + E2EE MSYS)** | **Yes** | Yes | No | No | No | No | Yes |
| **Hide Delivery Receipts (`/t_dr_batch`, Monitor-Safe)** | **Yes** | Partial (#321) | No | No | No | No | No |
| **Hide Typing Indicator (Standard + E2EE)** | **Yes** | Yes | Yes | No | Yes | No | Yes |
| **Appear Offline (4 Channels, Keep Others' Dots)** | **Yes** | Yes | No | No | No | No | No |
| **Anonymous Stories + Hold Story at End** | **Yes** | Yes | No | No | Yes | No | Yes |
| **Keep Unsent Messages + Local Message Log (Incl. Muted)** | **Yes** | Muted bug (#322) | No | No | No | No | Partial |
| **Allow Screenshots (Android 14/15 + Quicksnap/View Once) + Secure Chat Guard** | **Yes (Conflict-Safe)** | Partial | No | No | Partial | No | No |
| **Hide Inbox Ads (`589+ AdContextData`)** | **Yes** | Broken on 589 | Yes (586) | No | Empty stub | No | Yes |
| **Remove Meta AI (Dynamic Prefix + Tabs/FAB/Summaries)** | **Yes** | Yes | Yes | No | Partial | No | No |
| **Full Tab & Inbox Declutter (Stories/Subtabs/PYMK/FB/Tabs)** | **Yes (9 patches)** | Yes | Partial | No | Partial | No | No |
| **Original Photo (20MB) + Video Passthrough (25MB) + xHE-AAC** | **Yes** | Yes | No | No | No | No | No |
| **Chat Head Video Fix + Photos Picker Fix & Package Redirect** | **Yes** | Partial | No | No | No | Partial | No |
| **Open Links Externally + Anti-Disappearing Swipe + Longer Notes + Open-Chat Sound** | **Yes** | Yes | Partial | No | No | No | No |
| **AMOLED Pure Black (Zero CPU Spin) + Liquid Glass Tab Bar** | **Yes** | CPU Spin (#320) | No | Glass only | No | No | No |
| **Analytics + Ad Dwell + MQTT Telemetry + PhoneID Blockers** | **Yes (4 patches)** | Yes | No | No | No | No | No |
