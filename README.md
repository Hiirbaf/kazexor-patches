# KazeXor Patches

Multi-app community patches for Android apps — featuring **Zalo (`com.zing.zalo` `26.12.01` ARM64 — 57 patches)** and **Locket Widget (`com.locket.Locket` `1.247.3` — 57 patches)** — compatible with Morphe.

Built with an integrated in-app **Zaxor Settings** menu inside Zalo's own Settings screen — most privacy, ad-blocking, media-saving, and quality upgrades work immediately out of the box and can be toggled live without re-patching.

## Quick Install (Morphe Manager)

Click the button below or manually add this repository URL in Morphe Manager: `https://github.com/K4Z3X0R/kazexor-patches`

<a href="https://morphe.software/add-source?github=K4Z3X0R/kazexor-patches">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

> **Target APKs:**
> - **Zalo:** Official Google Play / APKMirror `com.zing.zalo` **`26.12.01`** (`261201901`, `arm64-v8a` split `.apks`/`.apkm`).
> - **Locket Widget:** Official Google Play / APKMirror `com.locket.Locket` **`1.247.3`** (`636`, universal `.apkm`).

## Highlights — Locket Widget (57 Patches)

- **Bilingual Settings (`Cài đặt Zaxor Locket` — Vietnamese / English / Auto)** — Locket-styled bottom sheet with instant live language switching, diacritic-insensitive bilingual search, master Pause switch, **Firebase Remote Config Explorer**, **Public Profile / Celebrity Lookup (`locket.cam`)**, and diagnostic log export.
- **Gold, UI & Performance** — Unlock Gold, Gold avatar ring & self-only Gold badge, **FlashList fast gallery** (120Hz History grid recycler), Frosted background blur, Disable haptic feedback, Hide upgrade & invite prompts, opt-in **Custom app name**.
- **Camera & Media** — **Fix Weather & Location overlays** (restores live Weather via MET Norway / wttr.in / Open-Meteo failover & OSM Location search broken by Play Integrity / App Check on re-signed APKs), High-quality media (1440px+ 92% photos, 1080p extended video), Upload videos from camera roll, **Camera roll home preview**, **Camera orientation rotation**, **Camera brightness boost** (1-tap night selfie fill-light sun icon in viewfinder drawer), **Microphone toggle** (live viewfinder drawer button + auto `RECORD_AUDIO` permission), **Extra caption presets** (8 decorative gradient/emoji cards) + **Unlock all caption overlays 24/7**, Unlimited captions, Camera grid overlay, Volume zoom & self-timer, Extended zoom tap stops, Force-silent shutter, Default back camera, Faster camera shutter, Unmirror front camera, Lossless square video passthrough, Smooth camera UI render, Prevent double shutter firing, Remove share watermarks, Save & share any moment.
- **Feed, History & Privacy** — **iOS-smooth History & archive boost** (5,000-photo 90-day local archive, 3× larger History V4 pagination, 7-day friend profile cache for 100+ friends, 24× parallel OkHttp CDN downloads, 768 MiB Glide disk cache & silenced App Check refresh stalls), **Anti-unsend** (persistent retracted DM/Group message keeper), Unsend & delete (Group Chat unsend + no 24h limit + History delete), Ghost mode for Lockets & Chat (with manual mark-viewed/read icons), **Show usernames in friend lists**, **Hide History friend suggestions & nagging QR/username tooltips**, **Hide Rollcall banners**, Exact timestamps, Custom quick reactions, Fix reactions in History, Unlock Catch Up deck, Unlock 3D QR profile & scanner, Long-press copy captions, Full-res avatar viewer & save, Screenshot & recording privacy, Account export & copy link, Remove ads, Disable tracking & analytics.
- **Network, Widgets & Diagnostics** — Self-contained **Spoof Firebase signing certificate** (`X-Android-Cert`), **Keep screen awake** (live `FLAG_KEEP_SCREEN_ON`), Widget refresh control (custom interval & stealth open), Streak & nudge silencer, Bypass forced updates, opt-in **Bypass SSL pinning**, and opt-in **Upload size debug**.

## Highlights — Zalo (57 Patches)

### Privacy & Anti-Recall
- **Keep recalled messages** *(enabled out of the box)* — keeps incoming recalled messages and photos with a **vivid crimson pill badge** (`Đã thu hồi` / `Recalled`) in both chat bubbles and media footers.
- **Read-only chats** *(new, toggleable)* — long-press any conversation to lock it read-only, preventing accidental messages, emoji reactions, quick-hearts, or calls.
- **Hide story views** *(enabled out of the box)* — watch Stories anonymously without sending socket view packets (`1343`/`1356`).
- **Hide text typing** — unified `26.12.01` `SendTypingUseCase` hook covering both 1-1 and group chats.
- **Hide read receipts** + in-chat **Mark as read** toolbar button + **Mark as read from notifications**.
- **Hide delivery receipts** & **View online status privately**.
- **Bypass conversation protection** — unblocks screenshots, screen recording, copying, forwarding, and media saving in protected chats.
- **Disable telemetry & Ad ID** — strips `AD_ID` permissions, silences Firebase Crashlytics sinks, forces Adtima LAT, and removes AdMob/DFP/IMA ad networks.

### Ad-Free & Clean Interface
- **Hide feed ads**, **Hide ads in Messages**, **Hide Zalo Video ads**, and **Disable sponsored and offline ads** *(Stories, Community, Adtima offline ads — all enabled out of the box)*.
- **Hide zStyle and zBusiness** *(toggleable)* — hides the zStyle conversation and removes zBusiness/zStyle promos in the Personal tab.
- **Filter promo notifications** *(toggleable)* & **Enable stranger notifications** *(opt-in toggle)*.
- **Hide OA accounts in Messages** (hide + auto-mute Official Accounts), **Hide Media Box**, **Hide Business Box**, **Mute @All notifications**.
- **Customize navigation tabs** (hide Discovery/Contacts/Timeline & reorder tabs), **Search recent contacts grid** *(5×2 grid for 10 recent contacts)*, **Liquid glass navigation bar**, and **Conversation glass menu**.
- **Chat avatar comet** *(customizable 5-color animated comet border)*, **AMOLED dark theme**, **Custom accent color**, **Custom app icon**, **Custom font**, **Custom sounds**.

### Media, Backup, Chat & Calls
- **Save media** — download profile avatars/covers, Stories, Zalo Videos (MP4 + HLS remux), feed videos, and post photos (with automatic JPEG XL → JPEG conversion).
- **Force highest video quality** *(toggleable)* — upgrades outgoing video compression to 1080p, 8 Mbps, 60 fps (`high` profile).
- **Send photos in original quality** & **Keep expired media accessible**.
- **Complete Google Drive Backup Suite**: **Drive backup via microG** *(includes Google Drive photo backup unlock)*, **Remove media backup age limit**, **Bypass Drive Contacts permission**, and **Configurable backup interval** *(1h / 3h / 6h / 12h / 24h)*.
- **Call recording** — 1-1 (native audio + video) and group calls (Java WebRTC audio + video) with optional auto-record & auto-send.
- **Hide call ended toast** *(toggleable)* & optional **Fix video call volume**.
- **Rich text formatting** (`Aa` composer toolbar), **Chat reaction picker**, **Unlimited quick messages** (local DB storage), **Message input lines**, **Chat heads instead of Android bubbles**, **Open links in external browser**.
- Optional **Chat File Keeper (ZVault)**, **Passcode relock grace**, **Clone package**, and **Change Photos picker package**.
- **Native signature fix** (`arm64-v8a` `libnative_utils.so`) & **Bug log** *(crash attribution, 1-tap share log, and opt-in 1-tap feedback gateway via [`feedback-worker/`](feedback-worker/DEPLOY.md) with 5-layer anti-spam → GitHub Issues + Telegram)*.

<!-- PATCHES_START -->
> **[v1.0.2](https://github.com/k4z3x0r/kazexor-patches/releases/tag/v1.0.2)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`main`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**114 patches** across **2 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | <img src="https://publicmetadata.co.uk/com.locket.Locket" width="24" height="24" align="absmiddle" alt=""> [**Locket Widget**](PATCHES.md#locket-widget-comlocketlocket) | 57 | `1.247.3`, `1.247.1` | [`com.locket.Locket`](https://play.google.com/store/apps/details?id=com.locket.Locket) |
| 2 | <img src="https://publicmetadata.co.uk/com.zing.zalo" width="24" height="24" align="absmiddle" alt=""> [**Zalo**](PATCHES.md#zalo-comzingzalo) | 57 | `26.12.01` | [`com.zing.zalo`](https://play.google.com/store/apps/details?id=com.zing.zalo) |
<!-- PATCHES_END -->

## Building Locally

```bash
./gradlew :patches:buildAndroid :patches:generatePatchesList :patches:test :extensions:zalo:test
```

The built `.mpp` bundle is written to `patches/build/libs/patches-*.mpp`.

## License & Attributions

KazeXor Patches is licensed under the [GNU General Public License v3.0](LICENSE). See [NOTICE](NOTICE) for full third-party attributions.
