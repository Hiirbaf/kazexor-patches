# Google Maps (`com.google.android.apps.maps`) — Feature & Runtime Control Matrix

Every user-facing feature in **Zaxor Maps** is engineered for **maximum user choice**: live runtime toggles inside the bilingual (`VI` / `EN` / `Auto`) **Customization Hub** (`Account Sheet → Customization`), safe **Master Pause** override, JSON backup/restore (with automatic API key redaction), and **100% Non-Root operation**.

---

## Customization Hub Architecture (8 Live Categories)

| Hub Category (EN / VI) | Live Controls Included | Respects Master Pause | Non-Root |
|---|---|---|---|
| **Global Controls (Top Bar)** | Live Search (Vietnamese & English, diacritic-insensitive), **Master Pause** switch | Is Master Pause | Yes |
| **1. Display & UI / Giao diện & Hiển thị** | Rectangle shapes, AMOLED Black theme, Light map on dark UI, 120 Hz refresh rate unlock, Map region override, **Keep screen awake**, **Disable UI haptics**, **Live GPS Speed & Compass HUD**, HUD units (`km/h` / `mph`) | Yes | Yes |
| **2. Ad Blocking & Privacy / Chặn quảng cáo & Quyền riêng tư** | Hide sponsored pins & search results (case 5 + case 10), Hide Explore sheet, Hide bottom tabs, Hide address suggestions, Hide Gemini AI summaries, Suppress screenshot share popup, **Clean shared Maps links** | Yes | Yes |
| **3. Navigation, HUD & Voice / Điều hướng, HUD & Giọng nói** | Navigation zoom buttons (`+`/`−`/reset), Keep all map icons while navigating, 3D vehicle in all travel modes, Review counts in nav search, **Picture-in-Picture (PiP) toggle**, **Disable Android 15/16 Live Update notification**, **Elevate right nav buttons** (ON/OFF + live dp slider), **System TTS Voice**, **ElevenLabs AI Voice** (opens full config activity), **Navigation TTS warmup & synthesized speech**, **Navigation audio channel** (`Auto BYD 14/Stock`, `Alarm`, `Notification`, `Voice Call`, `Stock`), **EV arrival battery pill** (opt-in) | Yes | Yes |
| **4. Safety Cameras & External / Camera tốc độ & Nguồn ngoài** | Speeding chime, OSM Speed cameras (+ map pins & download radius), **Blitzer.de live mobile speed traps**, Flock ALPR cameras (+ BRouter avoidance), Third-party road alert provider (De-Waze / Flitsmeister / Waze feed) | Yes | Yes |
| **5. Navigation Power Saving / Tiết kiệm pin điều hướng** | Pixel Power Saving mode unlock, Open without locking button, Idle auto-switch, Speedometer overlay, Low FPS mode, Black map mode | Yes | Yes |
| **6. Android Auto** | Car satellite view, Restore satellite on startup, Keep 3D navatar on car screen, **Allow all travel modes**, **Default two-wheeler (motorcycle) mode**, **CarConnectionHandler crash guard**, **BYD EV battery & range** (opt-in), **BYD dead-reckoning IMU motion sensors** (opt-in) | Yes | Yes |
| **7. Offline, Saved & Network / Ngoại tuyến, Đã lưu & Mạng** | Better offline maps (unlimited resize & multi-chunk), **Home & Work quick chips**, **Local label search suggestions**, **Expand short `maps.app.goo.gl` links directly over HTTPS**, Location source (Android / microG-RE / Play Services), HTTP Proxy (`127.0.0.1:8118` fail-closed) | Yes | Yes |
| **8. Backup, Language & Diagnostics / Sao lưu, Ngôn ngữ & Chẩn đoán** | **Live UI Language** (`Auto` / `Tiếng Việt` / `English`), **JSON Settings Backup** (copies safe JSON to clipboard, strips `elevenlabs_api_key` & secrets), **JSON Settings Restore** (validates & restores safe keys), **Safe Reset to Defaults**, **Live Diagnostics** (shows active patch inventory + real-time hook hit counters) | Always accessible | Yes |

---

## Privacy & Safe-Default Guarantees

1. **Zero Silent External Network Calls**: All optional external data feeds (OSM Speed Cameras, Flock ALPR, BRouter detours, Blitzer.de live traps, ElevenLabs AI TTS, third-party alert providers, Ditto asset download) are **OFF by default** until explicitly opted in by the user.
2. **Secret Redaction on Export**: `ZaxorMapsBackup.exportJson()` strictly allowlists safe preference keys and explicitly excludes `elevenlabs_api_key` (and any future credential key), verified by automated unit tests (`ZaxorMapsExtensionTest`) and independent security audit.
3. **Zero System-Overlay or Root Permissions**: `ZaxorLiveHudController` attaches directly inside Google Maps' `Activity` `DecorView` (`FrameLayout`) — requiring neither `SYSTEM_ALERT_WINDOW` nor root access.
4. **Master Pause Safety Contract**: Toggling **Master Pause** ON suppresses cosmetic, HUD, keep-awake, haptics, ad-hiding, link-cleaning, voice-router, and UI hooks immediately (and cleans up `FLAG_KEEP_SCREEN_ON` and HUD overlays live) while **never** disabling `Bypass Play Services checks`, so Maps remains usable and crash-free for troubleshooting.
