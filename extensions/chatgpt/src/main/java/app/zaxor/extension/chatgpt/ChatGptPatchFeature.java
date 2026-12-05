// extensions/chatgpt/src/main/java/app/zaxor/extension/chatgpt/ChatGptPatchFeature.java
// Java / Android API 26+ / Single-source-of-truth declarative registry for Zaxor ChatGPT features

package app.zaxor.extension.chatgpt;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Declarative registry for every patchable ChatGPT feature, synchronized 1:1 with Kotlin
 * {@code ChatGptFeatureId} constants (enforced by {@code ChatGptExtensionSyncTest}).
 */
public enum ChatGptPatchFeature {

    HIDE_ADS(
            "hide_ads",
            "cg_hide_ads",
            true,
            Section.DECLUTTER,
            ToggleMode.LIVE,
            "Hide ads",
            "Ẩn quảng cáo",
            "Hides sponsored ad cards below answers, carousels, and search ads",
            "Ẩn thẻ tài trợ dưới câu trả lời, băng chuyền và kết quả tìm kiếm"
    ),
    HIDE_UPGRADE_PROMPTS(
            "hide_upgrade_prompts",
            "cg_hide_upgrade_prompts",
            true,
            Section.DECLUTTER,
            ToggleMode.LIVE,
            "Hide upgrade prompts",
            "Ẩn lời mời nâng cấp",
            "Hides Try Plus/Go sheets, trial popups, referral invites, and the Settings upsell row",
            "Ẩn popup dùng thử Plus/Go, lời mời giới thiệu và dòng nâng cấp trong Cài đặt"
    ),
    HIDE_FOLLOW_UPS(
            "hide_follow_ups",
            "cg_hide_follow_ups",
            false,
            Section.DECLUTTER,
            ToggleMode.LIVE,
            "Hide follow-up suggestions",
            "Ẩn gợi ý câu hỏi tiếp theo",
            "Hides suggested next questions under answers and the floating follow-up button",
            "Ẩn các câu hỏi gợi ý bên dưới câu trả lời và nút nổi gợi ý"
    ),
    HIDE_UI_CLUTTER(
            "hide_ui_clutter",
            "cg_hide_ui_clutter",
            false,
            Section.DECLUTTER,
            ToggleMode.LIVE,
            "Hide UI clutter & promo banners",
            "Ẩn rác giao diện & banner quảng bá",
            "Hides disclaimer banners, app promos, eyebrow/beacon banners, inline surveys, and explore suggestions",
            "Ẩn banner cảnh báo, quảng cáo tính năng, khảo sát nội tuyến, biểu ngữ và gợi ý khám phá"
    ),
    HIDE_STARTER_PROMPTS(
            "hide_starter_prompts",
            "cg_hide_starter_prompts",
            false,
            Section.DECLUTTER,
            ToggleMode.LIVE,
            "Hide home starter prompts",
            "Ẩn gợi ý mở đầu ở màn hình chat mới",
            "Hides empty-state starter prompt tiles and suggestion rows on the New Chat screen for a clean canvas",
            "Ẩn toàn bộ thẻ gợi ý câu hỏi mẫu ở màn hình chat mới cho giao diện tối giản"
    ),
    HIDE_SIDEBAR_CLUTTER(
            "hide_sidebar_clutter",
            "cg_hide_sidebar_clutter",
            false,
            Section.DECLUTTER,
            ToggleMode.LIVE,
            "Hide sidebar extra sections",
            "Ẩn mục phụ trong thanh bên (Sidebar)",
            "Hides promotional and secondary sidebar rows (GPTs, plugins, voice placeholders, sites)",
            "Ẩn các mục phụ rườm rà trong thanh menu bên để chỉ tập trung vào danh sách đoạn chat"
    ),
    HIDE_DISCLAIMERS(
            "hide_disclaimers",
            "cg_hide_disclaimers",
            false,
            Section.DECLUTTER,
            ToggleMode.LIVE,
            "Hide chat & legal disclaimers",
            "Ẩn cảnh báo & miễn trừ trách nhiệm",
            "Hides repetitive 'ChatGPT can make mistakes', memory, finance, and regulated disclaimers",
            "Ẩn các dòng cảnh báo miễn trừ trách nhiệm lặp đi lặp lại trong giao diện hội thoại"
    ),
    BLOCK_UPDATES_REVIEWS(
            "block_updates_reviews",
            "cg_block_updates_reviews",
            true,
            Section.DECLUTTER,
            ToggleMode.LIVE,
            "Block update & review prompts",
            "Chặn nhắc cập nhật & đánh giá",
            "Blocks Google Play in-app update nags and automatic store rating dialogs",
            "Chặn popup ép cập nhật Google Play và hộp thoại xin đánh giá 5 sao"
    ),
    EXPORT_CHATS(
            "export_chats",
            "cg_export_chats",
            true,
            Section.CHATS_PRODUCTIVITY,
            ToggleMode.LIVE,
            "Export chats (MD / HTML / JSON / TXT)",
            "Xuất đoạn chat (MD / HTML / JSON / TXT)",
            "Adds Export chat to every chat's ⋮ menu plus bulk backup & local search in Settings",
            "Thêm nút Xuất đoạn chat vào menu ⋮ cùng sao lưu hàng loạt & tìm kiếm cục bộ"
    ),
    PLAIN_TEXT_COPY(
            "plain_text_copy",
            "cg_plain_text_copy",
            false,
            Section.CHATS_PRODUCTIVITY,
            ToggleMode.LIVE,
            "Copy answers as plain text",
            "Sao chép câu trả lời văn bản thuần",
            "Strips Markdown/HTML formatting (or only citations) while preserving code blocks",
            "Gỡ định dạng Markdown/HTML (hoặc chỉ xóa ký tự nguồn) nhưng giữ nguyên khối code"
    ),
    EXTERNAL_BROWSER(
            "external_browser",
            "cg_external_browser",
            false,
            Section.CHATS_PRODUCTIVITY,
            ToggleMode.LIVE,
            "Open links in external browser",
            "Mở liên kết bằng trình duyệt ngoài",
            "Opens links in your default browser app instead of ChatGPT's in-app tab",
            "Mở mọi liên kết bằng trình duyệt mặc định thay vì tab trong ứng dụng"
    ),
    CLEAN_TRACKING_URLS(
            "clean_tracking_urls",
            "cg_clean_tracking_urls",
            true,
            Section.CHATS_PRODUCTIVITY,
            ToggleMode.LIVE,
            "Clean tracking URLs",
            "Lọc tham số theo dõi liên kết",
            "Strips utm_source=chatgpt.com, fbclid, gclid, and referral query trackers from links",
            "Tự động cắt sạch utm_source=chatgpt.com, fbclid, gclid khỏi mọi link mở hoặc copy"
    ),
    PROMPT_LIBRARY(
            "prompt_library",
            "cg_prompt_library",
            true,
            Section.CHATS_PRODUCTIVITY,
            ToggleMode.LIVE,
            "Prompt library & quick templates",
            "Thư viện Prompt & mẫu nhanh",
            "Built-in VI/EN pro prompt templates + custom personal templates with 1-tap copy",
            "Kho mẫu prompt Việt/Anh chuyên nghiệp + tự tạo/sửa mẫu cá nhân sao chép 1 chạm"
    ),
    VOICE_MEDIA_SPEAKER(
            "voice_media_speaker",
            "cg_voice_media_speaker",
            false,
            Section.CHATS_PRODUCTIVITY,
            ToggleMode.LIVE,
            "Voice media speaker routing",
            "Đẩy giọng nói Voice ra loa ngoài Media",
            "Routes ChatGPT Voice output to the main media speaker instead of the quiet earpiece/VoIP stream",
            "Ép âm thanh Voice Mode phát qua loa ngoài chuẩn Media to rõ thay vì loa thoại bé tí"
    ),
    DEVELOPER_SETTINGS(
            "developer_settings",
            "cg_developer_settings",
            false,
            Section.CHATS_PRODUCTIVITY,
            ToggleMode.LIVE,
            "Developer Settings & Feature Flags",
            "Mở khóa Cài đặt Nhà phát triển & Cờ tính năng",
            "Unlocks ChatGPT's hidden Debug section (Developer Settings & Experiment Overrides) plus live Statsig gate explorer",
            "Mở khóa mục Debug ẩn của ChatGPT (Developer Settings & Experiment Overrides) kèm trình xem/ghi đè cờ Statsig"
    ),
    REMOVE_TELEMETRY(
            "remove_telemetry",
            "cg_remove_telemetry",
            true,
            Section.PRIVACY_SECURITY,
            ToggleMode.LIVE,
            "Remove telemetry & trackers",
            "Chặn theo dõi & telemetry",
            "Blocks Sentry, Datadog, Segment, Bitdrift, OAI analytics, and OpenAI CES event endpoints",
            "Chặn Sentry, Datadog, Segment, Bitdrift, OAI analytics và máy chủ sự kiện CES"
    ),
    TEMPORARY_BY_DEFAULT(
            "temporary_by_default",
            "cg_temporary_by_default",
            false,
            Section.PRIVACY_SECURITY,
            ToggleMode.LIVE,
            "Temporary chats by default",
            "Mặc định bật đoạn chat tạm thời",
            "Starts every new conversation as a temporary chat (not saved to history or training)",
            "Mọi cuộc trò chuyện mới tự động là chat tạm thời, không lưu lịch sử hay huấn luyện"
    ),
    SCREEN_CAPTURE_CONTROL(
            "screen_capture_control",
            "cg_screen_capture_control",
            false,
            Section.PRIVACY_SECURITY,
            ToggleMode.LIVE,
            "Screen capture protection",
            "Bảo vệ chụp màn hình & Đa nhiệm",
            "Applies FLAG_SECURE to hide chats from Recent Apps and screenshots (or explicitly allow capture)",
            "Bật FLAG_SECURE che nội dung chat ở màn hình Đa nhiệm & chống chụp lén (hoặc mở khóa chụp)"
    ),
    BIOMETRIC_APP_LOCK(
            "biometric_app_lock",
            "cg_biometric_app_lock",
            false,
            Section.PRIVACY_SECURITY,
            ToggleMode.LIVE,
            "Biometric / PIN app lock",
            "Khóa ứng dụng bằng vân tay / PIN",
            "Protects ChatGPT with standard Android biometric/PIN authentication on launch & resume",
            "Bảo vệ ChatGPT bằng xác thực vân tay, khuôn mặt hoặc mã PIN hệ thống khi mở ứng dụng"
    ),
    REMOVE_LOCATION_CONTACTS_PHONE(
            "remove_location_contacts_phone",
            null,
            true,
            Section.PRIVACY_SECURITY,
            ToggleMode.PATCH_TIME,
            "Strip location, contacts & phone permissions",
            "Gỡ quyền vị trí, danh bạ & điện thoại",
            "Manifest-level removal of location, contacts, phone-state, and SMS permissions",
            "Gỡ trực tiếp quyền vị trí, danh bạ, trạng thái cuộc gọi và gửi SMS khỏi Manifest"
    ),
    REMOVE_MIC_CAMERA(
            "remove_mic_camera",
            null,
            true,
            Section.PRIVACY_SECURITY,
            ToggleMode.PATCH_TIME,
            "Strip microphone & camera permissions",
            "Gỡ quyền micro & máy ảnh",
            "Manifest-level removal of RECORD_AUDIO, CAMERA, and hardware feature declarations",
            "Gỡ triệt để quyền micro, máy ảnh và khai báo phần cứng khỏi Manifest"
    ),
    BYPASS_SSL_PINNING(
            "bypass_ssl_pinning",
            null,
            true,
            Section.PRIVACY_SECURITY,
            ToggleMode.PATCH_TIME,
            "Bypass SSL pinning",
            "Bỏ qua SSL pinning (Dev/Proxy)",
            "Trusts user-installed CA certificates and disables OkHttp certificate pinning",
            "Tin cậy chứng chỉ CA người dùng và tắt OkHttp certificate pinning để bắt gói tin"
    ),
    CUSTOM_FONT(
            "custom_font",
            "cg_custom_font",
            true,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.RESTART,
            "Custom UI font",
            "Phông chữ giao diện tùy chỉnh",
            "Replaces ChatGPT's Compose, Valdi, and Spaces UI fonts with your selected TTF/OTF",
            "Thay toàn bộ phông chữ giao diện Compose, Valdi và Spaces bằng phông TTF/OTF của bạn"
    ),
    CUSTOM_MONOSPACE_FONT(
            "custom_monospace_font",
            "cg_custom_monospace_font",
            true,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.RESTART,
            "Custom monospace font",
            "Phông chữ khối code tùy chỉnh",
            "Replaces ChatGPT's code & monospace fonts across Compose, Valdi, and code spans",
            "Thay toàn bộ phông chữ hiển thị mã nguồn trong khung chat bằng phông monospace riêng"
    ),
    AMOLED_DARK_THEME(
            "amoled_dark_theme",
            "cg_amoled_dark_theme",
            true,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.RESTART,
            "AMOLED & Dark Theme Studio",
            "Chủ đề đen tuyền AMOLED & Dark Studio",
            "Remaps ChatGPT's Compose dark palette, system bars, and window backgrounds to Pure OLED Black, Midnight, or Obsidian",
            "Biến toàn bộ giao diện Compose tối sang Đen tuyền OLED #000000, Xanh đêm Midnight hoặc Obsidian"
    ),
    DISABLE_HAPTICS(
            "disable_haptics",
            "cg_disable_haptics",
            false,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.LIVE,
            "Disable haptic feedback & safe vibrator",
            "Tắt rung phản hồi & chống crash motor rung",
            "Silences Compose/streaming/UI vibrations across all Vibrator APIs and prevents crashes on no-vibrator devices",
            "Tắt triệt để rung khi AI xuất chữ/chạm nút qua toàn bộ Vibrator API và chống crash trên máy không có bộ rung"
    ),
    KEEP_SCREEN_AWAKE(
            "keep_screen_awake",
            "cg_keep_screen_awake",
            false,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.LIVE,
            "Keep screen awake",
            "Giữ màn hình luôn sáng",
            "Prevents screen dimming while waiting for long responses, Deep Research, or Voice Mode",
            "Không để màn hình tắt khi chờ câu trả lời dài, Deep Research hay trò chuyện Voice"
    ),
    FONT_SCALE(
            "font_scale",
            "cg_font_scale_enabled",
            false,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.RESTART,
            "Custom message font scale",
            "Tùy chỉnh cỡ chữ đọc chat (80%–140%)",
            "Scales ChatGPT text size independently from Android system font size (configurable in Fine-Tuning Options)",
            "Phóng to hoặc thu nhỏ cỡ chữ riêng cho ChatGPT từ 80% đến 140% không ảnh hưởng hệ thống"
    ),
    CONFIRM_EXIT(
            "confirm_exit",
            "cg_confirm_exit",
            false,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.LIVE,
            "Double-tap Back to exit",
            "Nhấn Back 2 lần để thoát ứng dụng",
            "Requires pressing Back twice within 2 seconds at the root screen to prevent accidentally closing ChatGPT",
            "Yêu cầu bấm Back 2 lần trong 2 giây để tránh lỡ tay thoát mất đoạn chat đang đọc dở"
    ),
    ORIENTATION_CONTROL(
            "orientation_control",
            "cg_orientation_control",
            false,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.LIVE,
            "Screen orientation control",
            "Điều khiển xoay màn hình (Ngang/Dọc/Tự do)",
            "Overrides ChatGPT's orientation lock (Force Auto-Rotate, Lock Portrait, or Lock Landscape for wide code blocks)",
            "Ép tự do xoay ngang xem bảng & khối code rộng, hoặc khóa cứng chế độ dọc/ngang theo ý muốn"
    ),
    HIGH_REFRESH_RATE(
            "high_refresh_rate",
            "cg_high_refresh_rate",
            false,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.LIVE,
            "Force high refresh rate (120Hz+)",
            "Ép tần số quét tối đa (120Hz+)",
            "Requests the display's maximum supported refresh rate mode for ultra-smooth chat scrolling",
            "Yêu cầu màn hình chạy ở tần số quét cao nhất (90/120/144Hz) giúp cuộn chat mượt tối đa"
    ),
    IMMERSIVE_FULLSCREEN(
            "immersive_fullscreen",
            "cg_immersive_fullscreen",
            false,
            Section.APPEARANCE_SYSTEM,
            ToggleMode.LIVE,
            "Immersive fullscreen mode",
            "Chế độ toàn màn hình (Immersive)",
            "Hides status & navigation bars for distraction-free reading; swipe edge anytime to reveal",
            "Ẩn thanh trạng thái & điều hướng mở rộng không gian đọc; vuốt mép màn hình để hiện lại"
    ),
    SPOOF_REGION(
            "spoof_region",
            "cg_spoof_region",
            false,
            Section.SYSTEM_INTEGRITY,
            ToggleMode.RESTART,
            "Spoof region & locale",
            "Giả mạo quốc gia & vùng miền",
            "Spoofs Locale, SIM/network country, carrier MCC/MNC, and optional TimeZone (US/GB/CA/AU/JP/DE/SG)",
            "Giả lập quốc gia, SIM/nhà mạng và múi giờ tùy chọn (Mỹ/Anh/Nhật/Đức/Sing...) để mở tính năng theo vùng"
    ),
    LOWER_MIN_SDK(
            "lower_min_sdk",
            null,
            true,
            Section.SYSTEM_INTEGRITY,
            ToggleMode.PATCH_TIME,
            "Lower minSdk version (Android 11+)",
            "Hạ minSdk hỗ trợ Android 11+",
            "Lowers AndroidManifest minSdkVersion from API 32 to API 30 so ChatGPT installs on Android 11 devices & head units",
            "Hạ yêu cầu minSdk từ API 32 xuống API 30 để cài mượt trên thiết bị Android 11 & màn hình ô tô"
    ),
    GMSCORE_SUPPORT(
            "gmscore_support",
            null,
            true,
            Section.SYSTEM_INTEGRITY,
            ToggleMode.PATCH_TIME,
            "GmsCore / MicroG support",
            "Hỗ trợ GmsCore / MicroG",
            "Routes Play services & FCM notifications through MicroG-RE with original cert spoofing",
            "Chuyển hướng dịch vụ Google & thông báo đẩy qua MicroG-RE kèm giả mạo chứng chỉ gốc"
    ),
    SPOOF_SIGNATURE(
            "spoof_signature",
            null,
            true,
            Section.SYSTEM_INTEGRITY,
            ToggleMode.PATCH_TIME,
            "Spoof app signature",
            "Giả mạo chữ ký ứng dụng",
            "Proxies PackageInfo.CREATOR to present OpenAI's original signing certificate to in-app checks",
            "Đánh lừa PackageInfo.CREATOR trả về chứng chỉ ký gốc của OpenAI cho các hàm kiểm tra nội bộ"
    ),
    SPOOF_INSTALL_SOURCE(
            "spoof_install_source",
            null,
            true,
            Section.SYSTEM_INTEGRITY,
            ToggleMode.PATCH_TIME,
            "Spoof install source",
            "Giả mạo nguồn cài đặt Play Store",
            "Reports Google Play (com.android.vending) as the installer via DEX and Binder hooks",
            "Báo nguồn cài đặt là Google Play Store qua cả DEX và Binder proxy"
    ),
    CLONE_PACKAGE(
            "clone_package",
            null,
            true,
            Section.SYSTEM_INTEGRITY,
            ToggleMode.PATCH_TIME,
            "Clone package",
            "Nhân bản gói cài song song",
            "Installs patched ChatGPT alongside the stock Play Store app under a custom package ID",
            "Cài song song bản ChatGPT Zaxor bên cạnh bản gốc bằng tên gói và tên ứng dụng riêng"
    ),
    CUSTOM_APP_NAME(
            "custom_app_name",
            null,
            true,
            Section.SYSTEM_INTEGRITY,
            ToggleMode.PATCH_TIME,
            "Custom app name",
            "Đổi tên ứng dụng hiển thị",
            "Changes ChatGPT's home-screen launcher label without modifying the package ID",
            "Đổi tên hiển thị của ứng dụng ngoài màn hình chính mà không đổi package ID"
    );

    public enum Section {
        DECLUTTER("Declutter & Ad-Free", "Dọn dẹp & Chặn quảng cáo"),
        CHATS_PRODUCTIVITY("Chats & Productivity", "Trò chuyện & Năng suất"),
        PRIVACY_SECURITY("Privacy & Security", "Quyền riêng tư & Bảo mật"),
        APPEARANCE_SYSTEM("Appearance & Experience", "Giao diện & Trải nghiệm"),
        SYSTEM_INTEGRITY("System & Integrity", "Hệ thống & Tương thích");

        public final String titleEn;
        public final String titleVi;

        Section(String titleEn, String titleVi) {
            this.titleEn = titleEn;
            this.titleVi = titleVi;
        }

        public String title() {
            return ChatGptI18n.t(titleEn, titleVi);
        }
    }

    public enum ToggleMode {
        LIVE,
        RESTART,
        PATCH_TIME
    }

    public final String id;
    public final String prefKey;
    public final boolean defaultEnabled;
    public final Section section;
    public final ToggleMode toggleMode;
    public final String titleEn;
    public final String titleVi;
    public final String summaryEn;
    public final String summaryVi;

    private static final Map<String, ChatGptPatchFeature> BY_ID;

    static {
        Map<String, ChatGptPatchFeature> map = new HashMap<>();
        for (ChatGptPatchFeature f : values()) {
            map.put(f.id, f);
        }
        BY_ID = Collections.unmodifiableMap(map);
    }

    ChatGptPatchFeature(
            String id,
            String prefKey,
            boolean defaultEnabled,
            Section section,
            ToggleMode toggleMode,
            String titleEn,
            String titleVi,
            String summaryEn,
            String summaryVi
    ) {
        this.id = id;
        this.prefKey = prefKey;
        this.defaultEnabled = defaultEnabled;
        this.section = section;
        this.toggleMode = toggleMode;
        this.titleEn = titleEn;
        this.titleVi = titleVi;
        this.summaryEn = summaryEn;
        this.summaryVi = summaryVi;
    }

    public static ChatGptPatchFeature byId(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public String title() {
        return ChatGptI18n.t(titleEn, titleVi);
    }

    public String summary() {
        return ChatGptI18n.t(summaryEn, summaryVi);
    }

    public boolean isToggleable() {
        return prefKey != null && toggleMode != ToggleMode.PATCH_TIME;
    }
}
