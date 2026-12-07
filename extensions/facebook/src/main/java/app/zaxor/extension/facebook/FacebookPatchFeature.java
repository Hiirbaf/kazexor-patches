// extensions/facebook/src/main/java/app/zaxor/extension/facebook/FacebookPatchFeature.java
// Java / Android API 26+ / Canonical 23-Feature Zero-Stub Registry for Facebook X0R (100% Non-Root, 589.0.0.103.55)

package app.zaxor.extension.facebook;

public enum FacebookPatchFeature {

    // 1. Ads & Commercial Blockers (3)
    HIDE_SPONSORED_POSTS("hide_sponsored_posts", Section.ADS, true, false,
            "Ẩn bài viết được tài trợ (Feed)", "Hide sponsored posts (Feed)",
            "Lọc bài Sponsored, Promotion và FBMultiAds ngay tại phễu GraphQLFeedUnitEdge không để lại khoảng trống.",
            "Filters Sponsored, Promotion, and FBMultiAds edges at GraphQLFeedUnitEdge with zero blank gaps."),
    HIDE_SPONSORED_STORIES("hide_sponsored_stories", Section.ADS, true, false,
            "Ẩn quảng cáo trong Tin (Stories)", "Hide sponsored stories",
            "Gỡ bỏ thẻ quảng cáo tài trợ trên cả 4 nguồn chèn tin trong trình xem Stories.",
            "Removes sponsored ad cards across all 4 verified bucket insertion sources in the story viewer."),
    BLOCK_AD_PREFETCH("block_ad_prefetch", Section.ADS, true, false,
            "Chặn tải ngầm quảng cáo & ML Ranker", "Block background ad prefetch & ML ranker",
            "Dừng 7 tác vụ WorkManager tải sẵn quảng cáo và bộ xếp hạng quảng cáo chạy ngầm để tiết kiệm pin.",
            "Stops 7 background WorkManager ad-prefetch & ML ad-ranking jobs to save battery and data."),

    // 2. Feed, Reels & AI Clean-Up (7)
    HIDE_SUGGESTED_POSTS("hide_suggested_posts", Section.FEED_AI, true, false,
            "Ẩn bài gợi ý, Nhóm gợi ý & PYMK", "Hide suggested, Groups & PYMK units",
            "Lọc bài 'Gợi ý cho bạn', Gợi ý kết bạn (PYMK), Nhóm gợi ý và thẻ Quick Promotion trên bảng tin.",
            "Filters 'Suggested for you', People You May Know, Suggested Groups, and Quick Promotion feed units."),
    HIDE_FEED_REELS("hide_feed_reels", Section.FEED_AI, true, false,
            "Ẩn dải Reels chen giữa bảng tin", "Hide Reels in news feed",
            "Ẩn các cụm video ngắn Reels/Shorts chen vào giữa bài viết của bạn bè trên Trang chủ.",
            "Removes inline Reels/Shorts shelves inserted between regular news feed posts."),
    HIDE_META_AI("hide_meta_ai", Section.FEED_AI, true, false,
            "Ẩn thẻ Meta AI trên bảng tin", "Hide Meta AI feed units",
            "Ẩn thẻ gợi ý Meta AI (XFBFBImplicitMetaAIFeedUnit) và khối GenAI trên bảng tin.",
            "Hides Meta AI feed cards (XFBFBImplicitMetaAIFeedUnit) and GenAI prompts in the News Feed."),
    HIDE_STORIES_TRAY("hide_stories_tray", Section.FEED_AI, false, false,
            "Ẩn thanh Tin (Stories) & Khám phá trên Feed", "Hide Stories tray & Discover units",
            "Ẩn khay StoriesTrayFeedUnit và DiscoverFeedUnit trên bảng tin cho giao diện tối giản.",
            "Hides StoriesTrayFeedUnit and DiscoverFeedUnit rows on Home for a minimal feed."),
    HIDE_MEMORIES_CARDS("hide_memories_cards", Section.FEED_AI, false, false,
            "Ẩn thẻ Kỷ niệm (On This Day)", "Hide Memories & Throwback cards",
            "Ẩn các thẻ kỷ niệm Throwback và chúc mừng bạn bè xen giữa bài viết trên bảng tin.",
            "Hides Throwback Memories and anniversary cards inserted between posts."),
    BLOCK_RETURN_REFRESH("block_return_refresh", Section.FEED_AI, true, false,
            "Chặn tự tải lại bảng tin khi quay lại app", "Block background-return feed refresh",
            "Giữ nguyên vị trí bài đang đọc khi rời ứng dụng rồi quay lại thay vì tự cuộn lên đầu.",
            "Preserves your feed scroll position when returning from background instead of auto-refreshing."),
    HIDE_POSTS_BY_KEYWORDS("hide_posts_by_keywords", Section.FEED_AI, false, false,
            "Ẩn bài viết chứa từ khóa tùy chọn", "Hide posts by custom keywords",
            "Tự động ẩn bài viết chứa từ khóa rác/spoiler cấu hình trực tiếp trong Aurora Hub.",
            "Automatically hides feed units matching custom muted keywords configured live in Aurora Hub."),

    // 3. Privacy & Anti-Tracking (5)
    BLOCK_AD_TELEMETRY("block_ad_telemetry", Section.PRIVACY, true, false,
            "Chặn Telemetry quảng cáo & Advertising ID", "Block ad telemetry & Advertising ID",
            "Chặn 6 tác vụ theo dõi quảng cáo/PrivacySandbox, chặn gửi AD_ID và trả hàng rỗng cho AttributionIdProvider.",
            "Blocks 6 ad-telemetry/PrivacySandbox jobs, stops AD_ID senders, and returns a null row from AttributionIdProvider."),
    BLOCK_SCREENSHOT_DETECTION("block_screenshot_detection", Section.PRIVACY, true, false,
            "Chặn phát hiện chụp & quay màn hình", "Block screenshot & recording detection",
            "Chặn ScreenshotContentObserver và các callback phát hiện chụp/quay màn hình Android 14/15 toàn ứng dụng.",
            "Blocks ScreenshotContentObserver and Android 14/15 screen-capture/recording callbacks app-wide."),
    SANITIZE_SHARING_LINKS("sanitize_sharing_links", Section.PRIVACY, true, false,
            "Làm sạch link chia sẻ (gỡ mibextid/sfnsn/fbclid)", "Sanitize shared links (strip tracking)",
            "Gỡ bỏ mibextid, extid, sfnsn, fbclid, utm_* và giải bọc l.facebook.com/l.php trên link sao chép/chia sẻ.",
            "Strips mibextid, extid, sfnsn, fbclid, utm_* and unwraps l.facebook.com/l.php on copied/shared links."),
    OPEN_LINKS_EXTERNALLY("open_links_externally", Section.PRIVACY, true, false,
            "Mở link web bằng trình duyệt ngoài", "Open web links in external browser",
            "Chuyển hướng link từ BrowserLite sang trình duyệt mặc định kèm làm sạch mã theo dõi (tôn trọng khóa ứng dụng).",
            "Redirects BrowserLite web URLs to Android's default browser with tracking stripped (App Lock safe)."),
    ALLOW_SCREENSHOTS("allow_screenshots", Section.PRIVACY, false, false,
            "Cho phép chụp màn hình ở trang bị khóa", "Allow screenshots on restricted screens",
            "Gỡ FLAG_SECURE do Facebook tự đặt mà không bao giờ ghi đè Lá chắn Đa nhiệm X0R của bạn.",
            "Clears Facebook-imposed FLAG_SECURE blocks without ever overriding your own X0R Recents Shield."),

    // 4. Display, Media & Navigation (2)
    DISABLE_HDR_BRIGHTNESS("disable_hdr_brightness", Section.MEDIA_NAV, true, false,
            "Tắt chói mắt HDR trên video & Reels", "Turn off blinding HDR brightness",
            "Chặn Facebook tự nâng dải màu HDR và kích sáng đột biến trên màn hình khi lướt video.",
            "Clamps Window HDR color mode & HDR headroom boosts so HDR videos never blind you."),
    LIQUID_GLASS_TAB_BAR("liquid_glass_tab_bar", Section.MEDIA_NAV, false, false,
            "Thanh điều hướng Kính Lỏng (Liquid Glass)", "Liquid glass floating tab bar",
            "Tạo hiệu ứng thanh điều hướng kính mờ nổi bo tròn sang trọng trên FbMainTabActivity.",
            "Styles the FbMainTabActivity navigation bar as a floating frosted liquid-glass capsule."),

    // 5. System, Security & Coexistence (6)
    AMOLED_DARK_THEME("amoled_dark_theme", Section.SYSTEM, true, true,
            "Giao diện AMOLED Đen Tuyền (#000000)", "AMOLED pure black dark theme",
            "Chuyển các nền tối xám của Facebook trong resources sang đen thuần #000000 tiết kiệm pin OLED (vá tĩnh).",
            "Converts Facebook dark gray surfaces in resources to pure #000000 OLED black (build-time)."),
    OLED_DIMMER_120HZ("oled_dimmer_120hz", Section.SYSTEM, true, false,
            "Lọc dịu mắt OLED & Tần số quét 120Hz", "OLED night dimmer & 120Hz refresh",
            "Lớp phủ dịu mắt tùy chỉnh độ đậm/ấm/tự bật đêm (không cần quyền overlay) + ưu tiên 120Hz mượt mà.",
            "In-window warm/dim OLED comfort filter (intensity/warm/auto-night, zero overlay perm) + 120Hz refresh."),
    BIOMETRIC_APP_LOCK("biometric_app_lock", Section.SYSTEM, false, false,
            "Khóa vân tay, Mã PIN & Lá chắn Đa nhiệm", "Biometric/PIN lock & Recents shield",
            "Bảo vệ Facebook bằng BIOMETRIC_STRONG + PIN PBKDF2-100k, khóa chống chỉnh giờ & FLAG_SECURE che Đa nhiệm.",
            "Locks Facebook with BIOMETRIC_STRONG + PBKDF2-100k PIN, tamper-proof lockout, and FLAG_SECURE shield."),
    FLOATING_PILL_BACK_GUARD("floating_pill_back_guard", Section.SYSTEM, true, false,
            "Nút nổi nhanh X0R & Nhấn Back 2 lần thoát", "Floating X0R pill & double-back guard",
            "Nút nổi 'X0R' kéo thả mở nhanh Aurora Hub và xác nhận 2 lần nút Back ngay tại màn hình chính.",
            "Draggable frosted 'X0R' quick-access pill plus root-screen double-Back exit guard on FbMainTabActivity."),
    COEXIST_META_RESTORE_TRUST("coexist_meta_restore_trust", Section.SYSTEM, true, true,
            "Cài chung hệ sinh thái Meta & Sửa chữ ký", "Coexist with Meta apps & restore trust",
            "Đổi quyền FB_APP_COMMUNICATION/ACCESS cài cùng Messenger/Lite, khôi phục tự tin cậy ký lại & hỗ trợ x86 (vá tĩnh).",
            "Renames shared Meta permissions for Messenger/Lite coexistence, restores self-trust & fixes x86 start (build-time)."),
    CHANGE_PACKAGE_NAME("change_package_name", Section.SYSTEM, false, true,
            "Cài song song Facebook gốc (Clone)", "Install beside stock Facebook (Clone)",
            "Đổi gói thành com.facebook.katana.x0r, 5 quyền & 31 authority để cài cùng Facebook hệ thống sẵn trên máy (vá tĩnh).",
            "Renames package to com.facebook.katana.x0r, 5 permissions & 31 authorities to coexist with stock Facebook (build-time).");

    public enum Section {
        ADS("Chặn Quảng Cáo & Thương Mại", "Ads & Commercial Blockers"),
        FEED_AI("Bảng Tin, Reels & Meta AI", "Feed, Reels & AI Clean-Up"),
        PRIVACY("Quyền Riêng Tư & Chống Theo Dõi", "Privacy & Anti-Tracking"),
        MEDIA_NAV("Hiển Thị Video & Điều Hướng", "Display, Media & Navigation"),
        SYSTEM("Hệ Thống, Bảo Mật & Đồng Tồn Tại", "System, Security & Coexistence");

        public final String titleVi;
        public final String titleEn;

        Section(String titleVi, String titleEn) {
            this.titleVi = titleVi;
            this.titleEn = titleEn;
        }

        public String title(boolean vi) {
            return vi ? titleVi : titleEn;
        }
    }

    public final String id;
    public final Section section;
    public final boolean defaultEnabled;
    public final boolean buildTimeOnly;
    public final String titleVi;
    public final String titleEn;
    public final String descVi;
    public final String descEn;

    FacebookPatchFeature(String id, Section section, boolean defaultEnabled, boolean buildTimeOnly,
                         String titleVi, String titleEn, String descVi, String descEn) {
        this.id = id;
        this.section = section;
        this.defaultEnabled = defaultEnabled;
        this.buildTimeOnly = buildTimeOnly;
        this.titleVi = titleVi;
        this.titleEn = titleEn;
        this.descVi = descVi;
        this.descEn = descEn;
    }

    public String title(boolean vi) {
        return vi ? titleVi : titleEn;
    }

    public String description(boolean vi) {
        return vi ? descVi : descEn;
    }

    public static FacebookPatchFeature fromId(String id) {
        if (id == null) return null;
        for (FacebookPatchFeature f : values()) {
            if (f.id.equals(id)) return f;
        }
        return null;
    }
}
