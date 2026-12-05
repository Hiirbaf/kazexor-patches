// extensions/locket/src/main/java/app/zaxor/extension/locket/LocketI18n.java
// Java / Android API 26+ / Bilingual Vietnamese & English localization engine for Zaxor Locket UI

package app.zaxor.extension.locket;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Provides seamless bilingual Vietnamese and English UI strings across all Zaxor Locket dialogs,
 * feature toggles, option pickers, and toasts.
 *
 * <p>Defaults to {@link Language#AUTO}, which automatically renders Vietnamese when the device
 * locale is {@code vi} and English otherwise, while letting users force either language live from
 * the top of the settings sheet.
 */
@SuppressWarnings("unused")
public final class LocketI18n {

    public enum Language {
        AUTO("auto"),
        VI("vi"),
        EN("en");

        public final String id;

        Language(String id) {
            this.id = id;
        }

        public static Language fromId(String id) {
            if (id == null) {
                return AUTO;
            }
            String norm = id.trim().toLowerCase(Locale.US);
            for (Language l : values()) {
                if (l.id.equals(norm)) {
                    return l;
                }
            }
            return AUTO;
        }

        public String chipLabel() {
            switch (this) {
                case VI:
                    return "Tiếng Việt";
                case EN:
                    return "English";
                case AUTO:
                default:
                    return isVietnamese() ? "Tự động (VI)" : "Auto (EN)";
            }
        }

        public String pickerLabel() {
            switch (this) {
                case VI:
                    return "Tiếng Việt";
                case EN:
                    return "English";
                case AUTO:
                default:
                    return tr("Tự động (theo hệ thống)", "Auto (System default)");
            }
        }

        public String pickerDescription() {
            switch (this) {
                case VI:
                    return tr(
                            "Luôn hiển thị toàn bộ cài đặt bằng tiếng Việt",
                            "Always display all patch settings in Vietnamese"
                    );
                case EN:
                    return tr(
                            "Luôn hiển thị toàn bộ cài đặt bằng tiếng Anh",
                            "Always display all patch settings in English"
                    );
                case AUTO:
                default:
                    return tr(
                            "Tự động chọn Tiếng Việt khi máy dùng tiếng Việt, ngược lại dùng English",
                            "Automatically uses Vietnamese on Vietnamese devices and English otherwise"
                    );
            }
        }
    }

    private LocketI18n() {
    }

    /** Returns {@code true} when Vietnamese should be displayed for the active language setting. */
    public static boolean isVietnamese() {
        Language lang = LocketPatchesSettings.getLanguage();
        if (lang == Language.VI) {
            return true;
        }
        if (lang == Language.EN) {
            return false;
        }
        Locale def = Locale.getDefault();
        String code = def == null ? "" : def.getLanguage();
        return code != null && code.toLowerCase(Locale.US).startsWith("vi");
    }

    /** Selects Vietnamese or English text based on the active language setting. */
    public static String tr(String vi, String en) {
        return isVietnamese() ? vi : en;
    }

    /** Normalizes text to lowercase ASCII without Vietnamese diacritics for bilingual search. */
    public static String normalizeSearch(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        String lower = input.toLowerCase(Locale.US)
                .replace('đ', 'd')
                .replace('Đ', 'd');
        String nfd = Normalizer.normalize(lower, Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder(nfd.length());
        for (int i = 0; i < nfd.length(); i++) {
            char c = nfd.charAt(i);
            int type = Character.getType(c);
            if (type != Character.NON_SPACING_MARK) {
                out.append(c);
            }
        }
        return out.toString();
    }

    public static String sectionHeader(LocketPatchFeature.Section section) {
        if (section == null) {
            return "";
        }
        if (!isVietnamese()) {
            return section.header;
        }
        switch (section) {
            case GOLD_APPEARANCE:
                return "LOCKET GOLD & GIAO DIỆN";
            case CAMERA_MEDIA:
                return "CAMERA & PHƯƠNG TIỆN";
            case FEED_PRIVACY:
                return "BẢNG TIN & RIÊNG TƯ";
            case SYSTEM_TOOLS:
                return "TIỆN ÍCH & CÔNG CỤ";
            default:
                return section.header;
        }
    }

    public static String toggleModeLabel(LocketPatchFeature.ToggleMode mode) {
        if (mode == null) {
            return "";
        }
        if (!isVietnamese()) {
            return mode.label;
        }
        switch (mode) {
            case LIVE:
                return "TỨC THÌ";
            case RESTART:
                return "KHỞI ĐỘNG LẠI";
            case PATCH_TIME:
                return "KHI VÁ";
            default:
                return mode.label;
        }
    }

    public static String logModeLabel(LocketPatchesLogger.LogMode mode) {
        if (mode == null) {
            return "";
        }
        if (!isVietnamese()) {
            return mode.label;
        }
        switch (mode) {
            case OFF:
                return "Tắt";
            case STANDARD:
                return "Tiêu chuẩn";
            case DETAILED:
                return "Chi tiết";
            default:
                return mode.label;
        }
    }

    public static String logModeDescription(LocketPatchesLogger.LogMode mode) {
        if (mode == null) {
            return "";
        }
        if (!isVietnamese()) {
            return mode.description;
        }
        switch (mode) {
            case OFF:
                return "Tắt toàn bộ nhật ký lỗi, Logcat và ghi nhận sự cố";
            case STANDARD:
                return "Ghi lại lỗi, cảnh báo và sự kiện phiên chạy (Mặc định)";
            case DETAILED:
                return "Ghi chi tiết hook, cầu nối runtime, intent và dấu vết video";
            default:
                return mode.description;
        }
    }

    public static String featureTitle(LocketPatchFeature feature) {
        if (feature == null) {
            return "";
        }
        if (!isVietnamese()) {
            return feature.title;
        }
        switch (feature) {
            case UNLOCK_GOLD:
                return "Mở khóa Locket Gold";
            case GOLD_RING:
                return "Viền vàng ảnh đại diện";
            case GOLD_BADGE:
                return "Huy hiệu trái tim Gold";
            case BACKGROUND_BLUR:
                return "Làm mờ nền kính mờ";
            case DISABLE_HAPTICS:
                return "Tắt phản hồi rung";
            case FAST_CAMERA:
                return "Chụp camera siêu nhanh";
            case REMOVE_WATERMARKS:
                return "Xóa logo watermark khi chia sẻ";
            case VIDEO_UPLOAD:
                return "Đăng video từ thư viện";
            case DEFAULT_BACK_CAMERA:
                return "Mặc định mở camera sau";
            case HIGH_QUALITY_MEDIA:
                return "Ảnh & video chất lượng cao";
            case UNLOCK_OVERLAYS:
                return "Mở khóa toàn bộ nhãn chú thích";
            case SAVE_MOMENTS:
                return "Lưu & chia sẻ mọi khoảnh khắc";
            case UNLIMITED_CAPTIONS:
                return "Chú thích không giới hạn";
            case UNMIRROR_SELFIE:
                return "Chống lật gương camera trước";
            case UNLOCK_QR_CODE:
                return "Mở khóa mã QR & máy quét QR";
            case VIDEO_PASSTHROUGH:
                return "Giữ nguyên chất lượng video vuông";
            case SMOOTH_CAMERA_RENDER:
                return "Làm mượt giao diện camera";
            case PREVENT_DOUBLE_SHUTTER:
                return "Chống chụp đúp hai lần";
            case CAMERA_GRID_OVERLAY:
                return "Lưới căn bố cục camera";
            case ZOOM_TAP_STOPS:
                return "Tùy chỉnh các mức zoom nhanh";
            case VOLUME_ZOOM_AND_TIMER:
                return "Zoom bằng phím âm lượng & hẹn giờ";
            case FORCE_SILENT_SHUTTER:
                return "Ép tắt tiếng chụp ảnh";
            case GHOST_MODE:
                return "Chế độ ẩn danh xem Locket";
            case CHAT_GHOST_MODE:
                return "Chế độ ẩn danh tin nhắn";
            case UNSEND_DELETE:
                return "Thu hồi & xóa mọi lúc";
            case ANTI_UNSEND:
                return "Chống thu hồi tin nhắn";
            case COPY_TEXT:
                return "Nhấn giữ sao chép chú thích";
            case FULL_RES_AVATAR_SAVE:
                return "Xem & lưu ảnh đại diện full HD";
            case UNLOCK_CATCH_UP:
                return "Mở khóa thẻ Catch Up";
            case CUSTOM_QUICK_REACTIONS:
                return "Tùy chỉnh biểu cảm nhanh";
            case ACCOUNT_EXPORT_LINK:
                return "Xuất dữ liệu & sao chép link hồ sơ";
            case SCREENSHOT_PRIVACY:
                return "Riêng tư chụp & quay màn hình";
            case REMOVE_ADS:
                return "Chặn toàn bộ quảng cáo";
            case HIDE_UPSELLS:
                return "Ẩn lời mời nâng cấp & giới thiệu";
            case BYPASS_UPDATES:
                return "Bỏ qua ép cập nhật";
            case DISABLE_TRACKING:
                return "Tắt theo dõi & thống kê";
            case FIX_HISTORY_REACTIONS:
                return "Sửa lỗi thả cảm xúc trong Lịch sử";
            case EXACT_TIMESTAMPS:
                return "Hiển thị giờ chính xác";
            case REMOTE_CONFIG_EXPLORER:
                return "Ghi đè Firebase Remote Config";
            case WIDGET_CONTROL:
                return "Điều khiển làm mới Widget";
            case STREAK_NUDGE_SILENCER:
                return "Tắt thông báo nhắc chuỗi & Rollcall";
            case MICROPHONE_AUDIO:
                return "Quay video kèm âm thanh (Mic)";
            case EXTRA_CAPTION_PRESETS:
                return "Thêm 8 mẫu chú thích sẵn";
            case SHOW_USERNAMES:
                return "Hiện @username trong danh sách bạn bè";
            case BYPASS_SSL_PINNING:
                return "Bỏ qua SSL Pinning";
            case UPLOAD_SIZE_DEBUG:
                return "Hiện dung lượng tệp khi tải lên";
            case CAMERA_ROLL_HOME_PREVIEW:
                return "Xem trước ảnh thư viện trên camera";
            case FLASHLIST_GALLERY:
                return "Tăng tốc cuộn Lịch sử (FlashList)";
            case HIDE_HISTORY_FRIEND_CARD:
                return "Ẩn thẻ gợi ý kết bạn & mẹo nổi";
            case HIDE_ROLLCALL_BANNERS:
                return "Ẩn banner quảng bá Rollcall";
            case CAMERA_ORIENTATION_ROTATION:
                return "Xoay camera theo hướng cầm máy";
            case KEEP_SCREEN_AWAKE:
                return "Giữ màn hình luôn sáng";
            case CAMERA_BRIGHTNESS_BOOST:
                return "Tăng sáng màn hình tối đa (Đèn Selfie)";
            case CUSTOM_APP_NAME:
                return "Đổi tên ứng dụng ngoài màn hình";
            case FIX_WEATHER_LOCATION_OVERLAYS:
                return "Sửa lỗi Thời tiết & Vị trí";
            case IOS_SMOOTH_HISTORY_BOOST:
                return "Tối ưu Lịch sử mượt & xem hết ảnh như iOS";
            default:
                return feature.title;
        }
    }

    public static String featureSubtitle(LocketPatchFeature feature) {
        if (feature == null) {
            return "";
        }
        if (!isVietnamese()) {
            return feature.subtitle;
        }
        switch (feature) {
            case UNLOCK_GOLD:
                return "Mở tính năng Locket Gold phía máy khách, giữ icon ứng dụng, khung widget & giao diện tùy chỉnh";
            case GOLD_RING:
                return "Hiển thị viền vàng #FFB800 quanh ảnh đại diện cục bộ (vẫn giữ màu viền riêng nếu có)";
            case GOLD_BADGE:
                return "Hiển thị huy hiệu trái tim Gold trên Locket & hồ sơ của riêng bạn";
            case BACKGROUND_BLUR:
                return "Bật hiệu ứng kính mờ trên thanh điều hướng, thanh trả lời và các bảng kéo";
            case DISABLE_HAPTICS:
                return "Tắt rung phản hồi khi bấm camera, chuyển tab và các nút giao diện";
            case FAST_CAMERA:
                return "Chụp nhanh khung xem trước trên Android 14+ (đổi HDR/thiếu sáng lấy tốc độ)";
            case REMOVE_WATERMARKS:
                return "Gỡ chữ & logo Locket khi chia sẻ ảnh — có tác dụng ngay lập tức";
            case VIDEO_UPLOAD:
                return "Cho phép chọn video từ thư viện để đăng — tùy chỉnh dung lượng tối đa bên dưới";
            case DEFAULT_BACK_CAMERA:
                return "Mở sẵn camera sau mỗi khi vào ứng dụng thay vì camera selfie";
            case HIGH_QUALITY_MEDIA:
                return "Tải ảnh sắc nét (92%, 1440px+), quay video 1080p dài hơn và tải ảnh gốc trong Lịch sử";
            case UNLOCK_OVERLAYS:
                return "Mở khóa Nhạc, Thời tiết, Vị trí, Đánh giá, Chuỗi & mọi nhãn trang trí 24/7";
            case SAVE_MOMENTS:
                return "Mở khóa chia sẻ bài bị giới hạn, xuất thẳng video MP4 và xóa watermark Rewind";
            case UNLIMITED_CAPTIONS:
                return "Tăng giới hạn dòng/ký tự chú thích (12 dòng / 1.000 ký tự) & hiện đủ nội dung trong Lịch sử";
            case UNMIRROR_SELFIE:
                return "Lật ngang ảnh selfie camera trước để ảnh đăng lên giống đúng khung xem trước";
            case UNLOCK_QR_CODE:
                return "Bật thẻ hồ sơ QR 3D cảm biến nghiêng và máy quét mã QR kết bạn trong camera";
            case VIDEO_PASSTHROUGH:
                return "Bỏ qua nén lại bằng Media3 nếu video đã khớp khung vuông & giới hạn dung lượng";
            case SMOOTH_CAMERA_RENDER:
                return "Đưa cấu hình CameraConfig ra khỏi luồng JS đồng bộ giúp giao diện camera mượt hơn";
            case PREVENT_DOUBLE_SHUTTER:
                return "Chỉ chụp dự phòng ảnh đầy đủ khi khung xem trước thực sự chưa có ảnh";
            case CAMERA_GRID_OVERLAY:
                return "Vẽ lưới căn khung & nút bật nhanh trên màn hình chụp — không dính vào ảnh chụp";
            case ZOOM_TAP_STOPS:
                return "Tùy biến chu kỳ các mức zoom khi chạm nút zoom (vd: 0.5× · 1× · 2× · 3×)";
            case VOLUME_ZOOM_AND_TIMER:
                return "Dùng phím âm lượng để zoom (hoặc chụp/chỉnh loa) và thêm hẹn giờ đếm ngược 1–60 giây";
            case FORCE_SILENT_SHUTTER:
                return "Tắt hoàn toàn tiếng màn trập kể cả khi Remote Config bật hoặc máy vùng Nhật/Hàn";
            case GHOST_MODE:
                return "Không báo đã xem Locket của bạn bè và thêm nút con mắt để tự đánh dấu đã xem";
            case CHAT_GHOST_MODE:
                return "Ẩn trạng thái đã đọc trong chat 1-1 & nhóm (vẫn xóa chấm đỏ) và thêm nút tự đánh dấu";
            case UNSEND_DELETE:
                return "Mở thu hồi tin nhắn nhóm, gỡ giới hạn 24 giờ ở chat 1-1 và xóa mọi khoảnh khắc";
            case ANTI_UNSEND:
                return "Giữ lại tin nhắn chat 1-1 & nhóm khi đối phương thu hồi (lưu bền qua lần khởi động lại)";
            case COPY_TEXT:
                return "Nhấn giữ chú thích bất kỳ để sao chép tức thì, hỗ trợ cả khoảnh khắc trong chat nhóm";
            case FULL_RES_AVATAR_SAVE:
                return "Nhấn giữ ảnh đại diện bất kỳ để phóng to độ phân giải gốc và lưu về máy";
            case UNLOCK_CATCH_UP:
                return "Bật chồng thẻ vuốt Catch Up cho bài chưa xem & mục xem trước trong Cài đặt";
            case CUSTOM_QUICK_REACTIONS:
                return "Thay thanh cảm xúc nhanh mặc định bằng bộ emoji tự chọn của riêng bạn";
            case ACCOUNT_EXPORT_LINK:
                return "Mở mục Xuất dữ liệu tài khoản trong Quyền riêng tư và nút sao chép nhanh link hồ sơ";
            case SCREENSHOT_PRIVACY:
                return "Chặn cảnh báo chụp màn hình Android 14+, gỡ FLAG_SECURE & chặn Sentry chụp màn hình";
            case REMOVE_ADS:
                return "Tắt quảng cáo trong Lịch sử, chặn báo cáo quảng cáo và vô hiệu hóa SDK Nimbus";
            case HIDE_UPSELLS:
                return "Ẩn nút đăng ký Gold, hộp thoại mời nâng cấp và thông báo giới thiệu bạn bè";
            case BYPASS_UPDATES:
                return "Chặn cửa sổ ép cập nhật, luồng cập nhật Google Play và hộp thoại xin đánh giá";
            case DISABLE_TRACKING:
                return "Vô hiệu hóa AppsFlyer, Amplitude, Sentry và Firebase Analytics / Crashlytics / Sessions";
            case FIX_HISTORY_REACTIONS:
                return "Tự thêm cờ from_memory: true để thả cảm xúc trong Lịch sử ghi nhận chuẩn lên máy chủ";
            case EXACT_TIMESTAMPS:
                return "Hiển thị giờ và ngày chính xác thay cho dạng tương đối (2 giờ, 3 ngày) khắp ứng dụng";
            case REMOTE_CONFIG_EXPLORER:
                return "Áp dụng giá trị ghi đè Firebase Remote Config cục bộ (tức thì với Native, khởi động lại với JS)";
            case WIDGET_CONTROL:
                return "Tùy chỉnh chu kỳ cập nhật Widget ngoài màn hình chính hoặc mở ẩn thẳng vào camera";
            case STREAK_NUDGE_SILENCER:
                return "Mở bảng Cài đặt thông báo ẩn và tắt nhắc chuỗi hằng ngày cùng thông báo Rollcall";
            case MICROPHONE_AUDIO:
                return "Bật/tắt thu âm thanh khi quay video; đổi tức thì từ khay công cụ trên khung ngắm";
            case EXTRA_CAPTION_PRESETS:
                return "Thêm mục ✨ Ideas với 8 thẻ chú thích màu chuyển sắc (Fit check, Coffee run, Weekend...)";
            case SHOW_USERNAMES:
                return "Luôn hiển thị @username dưới tên người dùng trong tìm kiếm và gợi ý kết bạn";
            case BYPASS_SSL_PINNING:
                return "Tin cậy chứng chỉ CA người dùng và tắt kiểm tra chứng chỉ OkHttp để soi gói tin HTTPS";
            case UPLOAD_SIZE_DEBUG:
                return "Hiện thông báo Toast & log dung lượng tệp ảnh/video ngay trước khi tải lên máy chủ";
            case CAMERA_ROLL_HOME_PREVIEW:
                return "Hiển thị ảnh thu nhỏ mới nhất từ thư viện ngay trên màn hình chụp chính của Locket";
            case FLASHLIST_GALLERY:
                return "Bật bộ cuộn FlashList hiệu năng cao giúp lướt lưới Lịch sử 120Hz siêu mượt";
            case HIDE_HISTORY_FRIEND_CARD:
                return "Xóa thẻ gợi ý thêm bạn bị chèn trong Lịch sử và tự tắt các mẹo QR / tên người dùng";
            case HIDE_ROLLCALL_BANNERS:
                return "Ẩn các banner mời dùng Rollcall trên màn hình chính & hồ sơ nhưng vẫn xem được bài bạn bè";
            case CAMERA_ORIENTATION_ROTATION:
                return "Mở khóa xoay nút điều khiển & xoay hướng ảnh tự động khi cầm máy chụp ngang";
            case KEEP_SCREEN_AWAKE:
                return "Giữ màn hình không tắt hay giảm sáng khi đang mở Locket (tiện chụp hẹn giờ & đọc chat)";
            case CAMERA_BRIGHTNESS_BOOST:
                return "Đẩy độ sáng màn hình lên 100% làm đèn trợ sáng selfie đêm — có nút mặt trời trên camera";
            case CUSTOM_APP_NAME:
                return "Đổi tên hiển thị của Locket ngoài màn hình chính mà không đổi mã gói ứng dụng";
            case FIX_WEATHER_LOCATION_OVERLAYS:
                return "Khôi phục nhãn Thời tiết (MET Norway / wttr.in / Open-Meteo) & tìm Vị trí (OSM) bị chặn do App Check trên bản vá";
            case IOS_SMOOTH_HISTORY_BOOST:
                return "Mở bộ nhớ đệm 5.000 ảnh (90 ngày), tải trang nhanh gấp 3 lần, cache hồ sơ bạn bè 7 ngày, 24 luồng tải ảnh song song (OkHttp), đệm Glide 768 MB & tắt vòng lặp App Check gây khựng";
            default:
                return feature.subtitle;
        }
    }

    public static String optionTitle(LocketPatchOption option) {
        if (option == null) {
            return "";
        }
        if (!isVietnamese()) {
            return option.title;
        }
        switch (option) {
            case HQ_IMAGE_SIZE_PX:
                return "Kích thước ảnh tải lên";
            case HQ_IMAGE_QUALITY_PCT:
                return "Chất lượng nén JPEG";
            case HQ_VIDEO_RESOLUTION_PX:
                return "Độ phân giải quay video";
            case HQ_MAX_RECORDING_SEC:
                return "Thời lượng quay tối đa";
            case VIDEO_MAX_SIZE_MIB:
                return "Dung lượng video thư viện tối đa";
            case CAPTIONS_MAX_LINES:
                return "Số dòng chú thích tối đa";
            case CAPTIONS_MAX_MULTILINE_CHARS:
                return "Số ký tự tối đa (nhiều dòng)";
            case CAPTIONS_MAX_SINGLE_LINE_CHARS:
                return "Số ký tự tối đa (1 dòng)";
            case CAPTIONS_UNCAP_HISTORY:
                return "Hiện đầy đủ chú thích trong Lịch sử";
            case QUICK_REACTIONS_EMOJIS:
                return "Bộ emoji cảm xúc nhanh";
            case QUICK_REACTIONS_PIN_ORDER:
                return "Giữ cố định thứ tự emoji";
            case CATCH_UP_ALWAYS_OPEN:
                return "Luôn mở Catch Up khi chạm Widget";
            case UNSEND_SKIP_CONFIRMATION:
                return "Bỏ hộp thoại xác nhận";
            case GRID_STYLE:
                return "Kiểu lưới căn khung";
            case GRID_OPACITY_PCT:
                return "Độ đậm đường lưới";
            case GRID_QUICK_TOGGLE:
                return "Nút lưới trên khung ngắm";
            case ZOOM_TAP_STOPS_LIST:
                return "Danh sách mức zoom chạm nhanh";
            case TIMESTAMPS_24_HOUR:
                return "Định dạng giờ 24h";
            case TIMESTAMPS_ALWAYS_IN_CHAT:
                return "Luôn hiện giờ mọi tin nhắn";
            case WIDGET_REFRESH_MINUTES:
                return "Chu kỳ làm mới nền Widget";
            case ANTI_UNSEND_MODE:
                return "Chế độ lưu tin nhắn 1-1";
            case ANTI_UNSEND_RETENTION_HOURS:
                return "Tự xóa tin nhắn đã lưu sau";
            case ANTI_UNSEND_SHOW_BADGE:
                return "Gắn nhãn [unsent] lên tin thu hồi";
            case VOLUME_KEY_ACTION:
                return "Chức năng phím âm lượng";
            case CAMERA_SELF_TIMER_SEC:
                return "Hẹn giờ chụp camera";
            case TIMER_QUICK_TOGGLE:
                return "Nút hẹn giờ trên khung ngắm";
            case SILENCE_DAILY_STREAK_REMINDERS:
                return "Tắt nhắc chuỗi hằng ngày";
            case SILENCE_ROLLCALL_PROMPTS:
                return "Tắt lời nhắc Rollcall";
            case HIDE_STREAK_COUNTERS_UI:
                return "Ẩn số đếm chuỗi trên giao diện";
            case WIDGET_STEALTH_OPEN:
                return "Mở ẩn từ Widget thẳng vào camera";
            default:
                return option.title;
        }
    }

    public static String optionSubtitle(LocketPatchOption option) {
        if (option == null) {
            return "";
        }
        if (!isVietnamese()) {
            return option.subtitle;
        }
        switch (option) {
            case HQ_IMAGE_SIZE_PX:
                return "Độ phân giải ảnh tối đa gửi lên Locket (1020–2160 px)";
            case HQ_IMAGE_QUALITY_PCT:
                return "Mức chất lượng nén ảnh JPEG (80–100%)";
            case HQ_VIDEO_RESOLUTION_PX:
                return "Độ phân giải khung vuông khi quay video (720–2160p)";
            case HQ_MAX_RECORDING_SEC:
                return "Thời gian quay video tối đa mỗi lần (3–60 giây)";
            case VIDEO_MAX_SIZE_MIB:
                return "Giới hạn dung lượng video chọn từ thư viện trước khi nén (16–2047 MiB)";
            case CAPTIONS_MAX_LINES:
                return "Số dòng dọc tối đa trong khung nhập chú thích (4–30)";
            case CAPTIONS_MAX_MULTILINE_CHARS:
                return "Giới hạn ký tự cho chú thích nhiều dòng (200–5000)";
            case CAPTIONS_MAX_SINGLE_LINE_CHARS:
                return "Giới hạn ký tự cho chú thích 1 dòng trên nhãn (36–1000)";
            case CAPTIONS_UNCAP_HISTORY:
                return "Gỡ giới hạn cắt 4 dòng ở thẻ khoảnh khắc trong Lịch sử";
            case QUICK_REACTIONS_EMOJIS:
                return "Từ 1–9 emoji hiển thị trên thanh cảm xúc nhanh";
            case QUICK_REACTIONS_PIN_ORDER:
                return "Giữ đúng thứ tự bạn đặt thay vì tự sắp xếp theo tần suất dùng";
            case CATCH_UP_ALWAYS_OPEN:
                return "Mở Catch Up ngay cả khi không có khoảnh khắc mới chưa xem";
            case UNSEND_SKIP_CONFIRMATION:
                return "Thu hồi tin nhắn và xóa khoảnh khắc ngay không hỏi lại";
            case GRID_STYLE:
                return "Đường dẫn bố cục vẽ đè lên khung ngắm camera trực tiếp";
            case GRID_OPACITY_PCT:
                return "Độ rõ của đường lưới trên màn hình chụp (15–90%)";
            case GRID_QUICK_TOGGLE:
                return "Hiện nút lưới trên khung ngắm (chạm để bật/tắt, nhấn giữ để đổi kiểu)";
            case ZOOM_TAP_STOPS_LIST:
                return "Chu kỳ mức zoom khi chạm nút zoom (2–8 mức, từ 0.5× đến 10×)";
            case TIMESTAMPS_24_HOUR:
                return "Hiển thị 14:32 thay vì 2:32 PM ở mốc thời gian chính xác";
            case TIMESTAMPS_ALWAYS_IN_CHAT:
                return "Hiện giờ trên mọi bong bóng chat thay vì gộp tin nhắn gần nhau";
            case WIDGET_REFRESH_MINUTES:
                return "0 = Chỉ thủ công (thông báo đẩy vẫn chạy); <15 phút dùng AlarmManager";
            case ANTI_UNSEND_MODE:
                return "Kho đầy đủ bắt cả thu hồi ngoại tuyến & lưu qua khởi động lại; Lưu trực tiếp chỉ lưu lúc online; Chỉ RAM xóa khi tắt app";
            case ANTI_UNSEND_RETENTION_HOURS:
                return "Tự dọn tin nhắn thu hồi đã lưu (0 = Giữ mãi mãi, hoặc 1–8760 giờ)";
            case ANTI_UNSEND_SHOW_BADGE:
                return "Thêm tiền tố [unsent] vào trước tin nhắn đối phương đã thu hồi";
            case VOLUME_KEY_ACTION:
                return "Chọn hành động khi bấm nút Tăng / Giảm âm lượng ở màn hình camera";
            case CAMERA_SELF_TIMER_SEC:
                return "Đếm ngược trước khi chụp/quay (0 = Tắt, hoặc 1–60 giây; chạm nút chụp lần nữa để hủy)";
            case TIMER_QUICK_TOGGLE:
                return "Hiện nút hẹn giờ trên khung ngắm (chạm để đổi mức, nhấn giữ để tắt/bật lại)";
            case SILENCE_DAILY_STREAK_REMINDERS:
                return "Chặn thông báo DailyReminder cục bộ và hủy lịch nhắc hằng ngày tức thì";
            case SILENCE_ROLLCALL_PROMPTS:
                return "Chặn lời nhắc Rollcall hằng tuần nhưng vẫn giữ bài đăng & bình luận của bạn bè";
            case HIDE_STREAK_COUNTERS_UI:
                return "Ẩn biểu tượng đếm chuỗi lửa trên lịch và phần thống kê (khởi động lại để áp dụng)";
            case WIDGET_STEALTH_OPEN:
                return "Mở thẳng vào camera mà không bật Catch Up hay gửi thống kê mở từ Widget";
            default:
                return option.subtitle;
        }
    }

    public static String presetLabel(LocketPatchOption option, LocketPatchOption.Preset preset) {
        if (preset == null) {
            return "";
        }
        if (!isVietnamese() || option == null) {
            return preset.label;
        }
        String v = preset.value;
        switch (option) {
            case HQ_IMAGE_SIZE_PX:
                if ("1020".equals(v)) return "1020 px (Gốc)";
                if ("1440".equals(v)) return "1440 px (Mặc định)";
                if ("1920".equals(v)) return "1920 px (Full HD)";
                if ("2160".equals(v)) return "2160 px (4K — nên để chất lượng <= 92%)";
                return preset.label;
            case HQ_IMAGE_QUALITY_PCT:
                if ("83".equals(v)) return "83% (Gốc)";
                if ("90".equals(v)) return "90% (An toàn cho 2160px / 4K)";
                if ("92".equals(v)) return "92% (Mặc định)";
                if ("95".equals(v)) return "95% (Cao — 1440px–1920px)";
                if ("100".equals(v)) return "100% (Tối đa — dễ lỗi trên 1440px)";
                return preset.label;
            case HQ_VIDEO_RESOLUTION_PX:
                if ("720".equals(v)) return "720p (Gốc)";
                if ("1080".equals(v)) return "1080p (Mặc định)";
                if ("1440".equals(v)) return "1440p (2K)";
                if ("2160".equals(v)) return "2160p (4K)";
                return preset.label;
            case HQ_MAX_RECORDING_SEC:
                if ("10".equals(v)) return "10 giây (Gold gốc)";
                if ("15".equals(v)) return "15 giây (Mặc định)";
                if ("30".equals(v)) return "30 giây";
                if ("60".equals(v)) return "60 giây";
                return preset.label;
            case VIDEO_MAX_SIZE_MIB:
                if ("100".equals(v)) return "100 MiB (Gốc)";
                if ("256".equals(v)) return "256 MiB";
                if ("512".equals(v)) return "512 MiB (Mặc định)";
                if ("1024".equals(v)) return "1024 MiB (1 GiB)";
                return preset.label;
            case CAPTIONS_MAX_LINES:
                if ("4".equals(v)) return "4 dòng (Gốc)";
                if ("8".equals(v)) return "8 dòng";
                if ("12".equals(v)) return "12 dòng (Mặc định)";
                if ("20".equals(v)) return "20 dòng";
                return preset.label;
            case CAPTIONS_MAX_MULTILINE_CHARS:
                if ("200".equals(v)) return "200 ký tự (Gốc)";
                if ("500".equals(v)) return "500 ký tự";
                if ("1000".equals(v)) return "1000 ký tự (Mặc định)";
                if ("2500".equals(v)) return "2500 ký tự";
                return preset.label;
            case CAPTIONS_MAX_SINGLE_LINE_CHARS:
                if ("36".equals(v)) return "36 ký tự (Gốc)";
                if ("120".equals(v)) return "120 ký tự";
                if ("240".equals(v)) return "240 ký tự (Mặc định)";
                if ("500".equals(v)) return "500 ký tự";
                return preset.label;
            case QUICK_REACTIONS_EMOJIS:
                if (preset.label.startsWith("Classic")) return "Cổ điển (❤️ 🔥 😂 😭 💀)";
                if (preset.label.startsWith("Warm")) return "Ấm áp (❤️ 🥰 ✨ 🔥 😂)";
                if (preset.label.startsWith("Hype")) return "Cháy phố (🔥 💀 😭 💯 🫶)";
                return preset.label;
            case GRID_STYLE:
                if ("thirds".equals(v)) return "Quy tắc 1/3 (3×3)";
                if ("grid4".equals(v)) return "Lưới 4×4";
                if ("golden".equals(v)) return "Tỷ lệ vàng (φ)";
                if ("crosshair".equals(v)) return "Tâm chữ thập";
                return preset.label;
            case GRID_OPACITY_PCT:
                if ("25".equals(v)) return "25% (Mảnh nhẹ)";
                if ("40".equals(v)) return "40% (Mặc định)";
                if ("60".equals(v)) return "60% (Rõ nét)";
                return preset.label;
            case ZOOM_TAP_STOPS_LIST:
                if ("0.5, 1, 2, 3".equals(v)) return "0.5× · 1× · 2× · 3× (Mặc định)";
                if ("1, 2, 3".equals(v)) return "1× · 2× · 3× (Bỏ góc siêu rộng)";
                return preset.label;
            case WIDGET_REFRESH_MINUTES:
                if ("0".equals(v)) return "Chỉ thủ công (0 phút)";
                if ("5".equals(v)) return "5 phút (Báo thức)";
                if ("8".equals(v)) return "8 phút (Mặc định gốc)";
                if ("15".equals(v)) return "15 phút (Mặc định)";
                if ("30".equals(v)) return "30 phút";
                if ("60".equals(v)) return "60 phút";
                return preset.label;
            case ANTI_UNSEND_MODE:
                if ("vault".equals(v)) return "Kho đầy đủ (ngoại tuyến + lưu máy)";
                if ("live_unsent".equals(v)) return "Lưu thu hồi trực tiếp (giữ qua khởi động lại)";
                if ("memory".equals(v)) return "Chỉ trong phiên chạy (RAM)";
                return preset.label;
            case ANTI_UNSEND_RETENTION_HOURS:
                if ("0".equals(v)) return "Không bao giờ (giữ vĩnh viễn)";
                if ("1".equals(v)) return "1 giờ";
                if ("24".equals(v)) return "24 giờ";
                if ("72".equals(v)) return "3 ngày";
                if ("168".equals(v)) return "7 ngày (Mặc định)";
                if ("720".equals(v)) return "30 ngày";
                return preset.label;
            case VOLUME_KEY_ACTION:
                if ("zoom_stops".equals(v)) return "Zoom theo mức (tùy chỉnh)";
                if ("zoom_smooth".equals(v)) return "Zoom mượt (±0.5×)";
                if ("shutter".equals(v)) return "Nút chụp gốc";
                if ("system".equals(v)) return "Âm lượng hệ thống";
                return preset.label;
            case CAMERA_SELF_TIMER_SEC:
                if ("0".equals(v)) return "Tắt (0 giây)";
                return v + " giây";
            default:
                return preset.label;
        }
    }

    public static String unitLabel(String rawUnit) {
        if (!isVietnamese() || rawUnit == null || rawUnit.isEmpty()) {
            return rawUnit == null ? "" : rawUnit;
        }
        switch (rawUnit) {
            case "s":
                return "giây";
            case "min":
                return "phút";
            case "h":
                return "giờ";
            case "lines":
                return "dòng";
            case "chars":
                return "ký tự";
            default:
                return rawUnit;
        }
    }
}
