package app.zaxor.extension.messenger;

/**
 * Canonical Messenger X0R feature catalog synced 1:1 with Kotlin {@code MessengerFeatureId}.
 *
 * <p>Every feature carries polished 100% Vietnamese ({@code titleVi}/{@code descVi}) and
 * 100% English ({@code titleEn}/{@code descEn}) copy.
 */
public enum MessengerPatchFeature {
    // ── Setup & Coexistence ─────────────────────────────────────────────────
    INSTALL_BESIDE_META_APPS(
            "install_beside_meta_apps", null, true, Section.SETUP, true,
            "Cài song song với ứng dụng Meta", "Install beside Meta apps",
            "Đổi tên quyền chữ ký trùng lặp để cài mượt cùng Facebook và Instagram.",
            "Namespaces shared signature permissions so Messenger installs alongside Facebook/Instagram."
    ),
    RESTORE_TRUST(
            "restore_trust", null, true, Section.SETUP, true,
            "Khôi phục tin cậy bản ký lại", "Restore screens on re-signed builds",
            "Sửa lỗi màn hình trắng, thông báo đẩy FBNS và mở liên kết Threads/Instagram trên bản APK đã ký lại.",
            "Fixes blank internal screens, FBNS push checks, and patched Threads/Instagram hand-offs."
    ),

    // ── Privacy & Ghost Mode ────────────────────────────────────────────────
    HIDE_READ_RECEIPTS(
            "hide_read_receipts", "msg_hide_read_receipts", true, Section.PRIVACY, false,
            "Ẩn trạng thái đã xem", "Hide read receipts",
            "Chặn gửi báo đã xem ở cả trò chuyện thường lẫn trò chuyện mã hóa E2EE.",
            "Blocks read receipt reports across both standard and E2EE MSYS conversations."
    ),
    HIDE_DELIVERY_RECEIPTS(
            "hide_delivery_receipts", "msg_hide_delivery_receipts", false, Section.PRIVACY, false,
            "Ẩn trạng thái đã nhận tin", "Hide delivery receipts",
            "Chặn gửi báo đã nhận tin nhắn an toàn sau khi xả hàng đợi, không tích tụ gói tin.",
            "Drops outbound /t_dr_batch delivery receipts cleanly after holder drain without queuing backlog."
    ),
    HIDE_TYPING_INDICATOR(
            "hide_typing_indicator", "msg_hide_typing", true, Section.PRIVACY, false,
            "Ẩn trạng thái đang gõ", "Hide typing indicator",
            "Chặn báo đang soạn tin ở cả trò chuyện thường lẫn trò chuyện mã hóa E2EE.",
            "Blocks outgoing typing indicators across both regular and E2EE MSYS chats."
    ),
    APPEAR_OFFLINE(
            "appear_offline", "msg_appear_offline", false, Section.PRIVACY, false,
            "Ẩn trạng thái trực tuyến (Vẫn thấy người khác)", "Appear offline (Keep others' active dots)",
            "Chặn báo trực tuyến chiều gửi đi ở cả 4 kênh nhưng vẫn nhìn thấy chấm xanh của bạn bè.",
            "Suppresses all 4 outbound presence channels while keeping other people's green active dots visible."
    ),
    ANONYMOUS_STORIES(
            "anonymous_stories", "msg_anonymous_stories", true, Section.PRIVACY, false,
            "Xem Tin (Story) ẩn danh", "View stories anonymously",
            "Xem Tin mà không gửi lượt đã xem về máy chủ Meta.",
            "Prevents Messenger from marking stories as seen on Meta servers."
    ),
    QUICKSNAP_VIEWONCE_REPLAY(
            "quicksnap_viewonce_replay", "msg_quicksnap_viewonce_replay", true, Section.PRIVACY, false,
            "Xem lại Quicksnap & Ảnh xem 1 lần", "Keep & replay Quicksnap & View Once",
            "Chặn đánh dấu đã xem và chống hết hạn ở cả Quicksnap lẫn Ảnh/Video xem 1 lần (chat thường & E2EE) để xem lại không giới hạn.",
            "Blocks seen/expired reports for both Quicksnap and View Once media (standard & E2EE) enabling unlimited replays."
    ),
    KEEP_UNSENT_MESSAGES(
            "keep_unsent_messages", "msg_keep_unsent", true, Section.PRIVACY, false,
            "Chống thu hồi tin nhắn", "Keep unsent messages",
            "Chặn lệnh xóa tin nhắn thu hồi và tự động đánh dấu tin bị gỡ trong Nhật ký tin nhắn.",
            "Blocks message revocation intents and flags recalled messages in Message Log."
    ),
    MESSAGE_LOG(
            "message_log", "msg_message_log", true, Section.PRIVACY, false,
            "Nhật ký tin nhắn (Cả chat tắt thông báo)", "Message log (Including muted chats)",
            "Lưu bản sao cục bộ tin nhắn đến (kể cả cuộc trò chuyện đã tắt chuông) để xem lại trong Messenger X0R.",
            "Records incoming messages locally (including muted chats) for viewing inside Messenger X0R."
    ),
    ALLOW_SCREENSHOTS(
            "allow_screenshots", "msg_allow_screenshots", true, Section.PRIVACY, false,
            "Cho phép chụp & quay màn hình không báo", "Allow screenshots & screen recording",
            "Gỡ chặn chụp/quay màn hình trên cả Quicksnap, Ảnh xem 1 lần E2EE và chặn cảm biến chụp màn hình (Android 14/15).",
            "Removes screenshot restrictions (including Quicksnap & E2EE View Once) and blocks Android 14/15 capture observers."
    ),
    SECURE_CHAT(
            "secure_chat", "msg_secure_chat", false, Section.PRIVACY, false,
            "Khóa riêng tư & ẩn xem trước đa nhiệm", "Secure chat & hide in Recents",
            "Che nội dung Messenger trong màn hình ứng dụng gần đây để bảo vệ tin nhắn riêng tư.",
            "Applies FLAG_SECURE to hide Messenger chat previews in Android Recents."
    ),

    // ── Ads & Meta AI ───────────────────────────────────────────────────────
    HIDE_INBOX_ADS(
            "hide_inbox_ads", "msg_hide_inbox_ads", true, Section.ADS_AI, false,
            "Chặn quảng cáo trong hộp thư", "Hide inbox ads (589+)",
            "Lọc sạch các dòng quảng cáo tài trợ hiển thị ngay trong danh sách cuộc trò chuyện.",
            "Filters sponsored ad thread rows (AdContextData) directly from the Messenger inbox."
    ),
    REMOVE_META_AI(
            "remove_meta_ai", "msg_remove_meta_ai", true, Section.ADS_AI, true,
            "Gỡ toàn diện Meta AI", "Remove Meta AI",
            "Ẩn nút nổi AI, mục AI/MUSE, nút thanh công cụ, mục menu AI và toàn bộ cờ cấu hình Meta AI.",
            "Removes Meta AI FAB, AI/MUSE tabs, toolbar buttons, drawer entries, and Meta AI MobileConfig flags."
    ),
    HIDE_AI_SUMMARIES(
            "hide_ai_summaries", "msg_hide_ai_summaries", true, Section.ADS_AI, false,
            "Ẩn tóm tắt tin chưa đọc bằng AI", "Hide AI unread summaries",
            "Ẩn nút 'Tóm tắt tin nhắn chưa đọc' của Meta AI trong khung trò chuyện.",
            "Hides the in-chat 'Summarize unread messages' Meta AI pill."
    ),
    HIDE_AI_STICKERS(
            "hide_ai_stickers", "msg_hide_ai_stickers", true, Section.ADS_AI, true,
            "Ẩn công cụ nhãn dán AI", "Hide AI sticker tools",
            "Ẩn mục tạo nhãn dán bằng AI và hàng gợi ý AI trong khay nhãn dán.",
            "Hides AI sticker generation tabs and GenAI suggested rows in the sticker tray."
    ),
    HIDE_PROMOTIONS(
            "hide_promotions", "msg_hide_promotions", true, Section.ADS_AI, true,
            "Ẩn khuyến mãi hộp thư & khung chat", "Hide inbox & chat promotions",
            "Chặn bảng quảng bá nhanh trong danh sách trò chuyện, khung chat và gợi ý sự kiện.",
            "Blocks QuickPromotion banners in thread lists, chats, and event prompts."
    ),
    HIDE_BUSINESS_PROMPTS(
            "hide_business_prompts", "msg_hide_business_prompts", true, Section.ADS_AI, true,
            "Ẩn quảng cáo & gợi ý doanh nghiệp", "Hide business ad banners & prompts",
            "Ẩn biểu ngữ nguồn quảng cáo, gợi ý trả lời nhanh và gợi ý gõ trong trò chuyện doanh nghiệp.",
            "Hides ad context banners, suggested replies, and business suggest-as-you-type prompts."
    ),
    HIDE_GROWTH_PROMPTS(
            "hide_growth_prompts", "msg_hide_growth_prompts", true, Section.ADS_AI, true,
            "Ẩn bảng mời dùng thử & mẹo Ghi chú", "Hide growth & notes upsell prompts",
            "Chặn thẻ quảng bá tính năng mới và bảng hướng dẫn Ghi chú gây phiền.",
            "Blocks growth promotion units and repetitive Notes tip sheets."
    ),

    // ── Inbox, Tabs & Declutter ─────────────────────────────────────────────
    HIDE_STORIES_TRAY(
            "hide_stories_tray", "msg_hide_stories_tray", false, Section.DECLUTTER, true,
            "Ẩn hàng Tin & Ghi chú", "Hide stories and notes tray",
            "Ẩn hàng bong bóng Tin và Ghi chú phía trên cùng danh sách đoạn chat.",
            "Hides the horizontal Stories and Notes tray at the top of the Chats tab."
    ),
    HIDE_INBOX_SUBTABS(
            "hide_inbox_subtabs", "msg_hide_inbox_subtabs", false, Section.DECLUTTER, true,
            "Ẩn thanh lọc phụ hộp thư", "Hide inbox subtabs",
            "Ẩn các thẻ lọc phụ (Đoạn chat / Kênh / Chưa đọc...) trên đầu hộp thư.",
            "Hides the secondary inbox subtab filter bar."
    ),
    HIDE_PYMK(
            "hide_pymk", "msg_hide_pymk", true, Section.DECLUTTER, true,
            "Ẩn gợi ý kết bạn & lời mời", "Hide People You May Know & Friend Requests",
            "Ẩn mục 'Những người bạn có thể biết' ở đầu/cuối danh sách chat và thẻ lời mời kết bạn.",
            "Hides PYMK inbox sections, end-of-list suggestions, and friend request cards."
    ),
    HIDE_FACEBOOK_BUTTONS(
            "hide_facebook_buttons", "msg_hide_facebook_buttons", true, Section.DECLUTTER, true,
            "Ẩn các nút & lối tắt Facebook", "Hide Facebook buttons & shortcuts",
            "Ẩn nút nhảy sang Facebook trên thanh công cụ, menu, trang cá nhân và nút chia sẻ Facebook.",
            "Hides Facebook toolbar shortcuts, drawer links, profile links, and share-to-Facebook buttons."
    ),
    HIDE_PEOPLE_TAB(
            "hide_people_tab", "msg_hide_people_tab", false, Section.DECLUTTER, true,
            "Ẩn mục Danh bạ", "Hide People tab",
            "Ẩn mục Danh bạ khỏi thanh điều hướng dưới cùng.",
            "Hides the People tab from the bottom navigation bar."
    ),
    HIDE_NOTIFICATIONS_TAB(
            "hide_notifications_tab", "msg_hide_notifications_tab", false, Section.DECLUTTER, true,
            "Ẩn mục Thông báo", "Hide Notifications tab",
            "Ẩn mục Thông báo khỏi thanh điều hướng dưới cùng.",
            "Hides the Notifications (Jewel) tab from the bottom navigation bar."
    ),
    HIDE_MOMENTS_REELS(
            "hide_moments_reels", "msg_hide_moments_reels", true, Section.DECLUTTER, true,
            "Ẩn Khoảnh khắc & huy hiệu Reels", "Hide Chat Moments & Reels badge",
            "Ẩn thư mục Khoảnh khắc trong menu và chấm huy hiệu Reels gây phân tâm.",
            "Hides the Chat Moments folder and distracting Reels badges."
    ),
    HIDE_AVATAR_STICKERS(
            "hide_avatar_stickers", "msg_hide_avatar_stickers", false, Section.DECLUTTER, true,
            "Ẩn mục nhãn dán Avatar", "Hide avatar stickers tab",
            "Ẩn mục nhãn dán Avatar 3D khỏi khay nhãn dán.",
            "Hides the Meta Avatar stickers tab from the sticker keyboard."
    ),
    HIDE_CHAT_MENU_CLUTTER(
            "hide_chat_menu_clutter", "msg_hide_chat_menu_clutter", false, Section.DECLUTTER, true,
            "Ẩn nút Tùy chỉnh & Đánh dấu đã đọc", "Hide Customize & Mark-as-read clutter",
            "Ẩn nút Tùy chỉnh trong chi tiết trò chuyện và mục Đánh dấu đã đọc khi nhấn giữ.",
            "Hides the Customize action button in chat details and Mark as read in long-press menus."
    ),

    // ── Media & Quality ─────────────────────────────────────────────────────
    ORIGINAL_PHOTO_QUALITY(
            "original_photo_quality", "msg_original_photo", true, Section.MEDIA, false,
            "Gửi ảnh chất lượng gốc (Không nén)", "Send photos at original quality",
            "Giữ nguyên ảnh JPEG độ phân giải gốc (tối đa 20MB, giữ đúng góc xoay) thay vì bị nén mờ.",
            "Sends original JPEG image data (up to 20MB, preserving EXIF rotation) instead of re-encoding."
    ),
    ORIGINAL_VIDEO_PASSTHROUGH(
            "original_video_passthrough", "msg_original_video", true, Section.MEDIA, false,
            "Gửi video chất lượng gốc", "Send videos without re-encoding",
            "Bỏ qua bước nén giảm chất lượng video (trong giới hạn 25MB của Messenger) để giữ nguyên độ nét.",
            "Bypasses bitrate-driven video re-encoding (within Messenger's 25MB cap) to keep original quality."
    ),
    FIX_XHE_AUDIO_VIDEO(
            "fix_xhe_audio_video", "msg_fix_xhe_audio", true, Section.MEDIA, false,
            "Sửa lỗi không gửi được video (xHE-AAC)", "Fix videos that won't send (xHE-AAC)",
            "Tự động chuyển luồng âm thanh xHE-AAC sang AAC-LC chuẩn Android khi gửi hoặc chia sẻ video.",
            "Automatically converts xHE-AAC audio tracks to AAC-LC using Android MediaCodec when sharing/sending."
    ),
    FIX_CHAT_HEAD_VIDEO(
            "fix_chat_head_video", "msg_fix_chat_head_video", true, Section.MEDIA, false,
            "Sửa lỗi đen màn hình video bong bóng chat", "Fix videos in chat heads",
            "Khắc phục tình trạng video bị đen hoặc đứng khung hình khi mở trong bong bóng chat.",
            "Uses TextureView instead of SurfaceView in chat heads to eliminate black video frames."
    ),
    CHANGE_PHOTOS_PICKER_PACKAGE(
            "change_photos_picker_package", null, false, Section.MEDIA, true,
            "Đổi ứng dụng Google Photos khi chọn ảnh", "Change Photos picker package",
            "Mở bản Google Photos tùy chỉnh thay vì bản gốc khi chọn ảnh từ khay phương tiện.",
            "Routes the Messenger media-tray Google Photos shortcut to a custom patched Photos package."
    ),
    FIX_PHOTOS_PICKER(
            "fix_photos_picker", null, true, Section.MEDIA, true,
            "Sửa lỗi bấm nút Google Photos không mở", "Fix Photos picker button not opening",
            "Khắc phục lỗi chặn trình chọn ảnh bên ngoài trên cả khung soạn tin mới và cũ.",
            "Bypasses Meta's fail-closed SecureContextHelper IntentScope filter on external media pickers."
    ),
    SAVE_QUICKSNAP_VIEWONCE(
            "save_quicksnap_viewonce", "msg_save_quicksnap_viewonce", true, Section.MEDIA, false,
            "Lưu ảnh & video Quicksnap / Xem 1 lần", "Save Quicksnap & View Once media",
            "Thêm nút 💾 Lưu nổi (kéo thả được) trên Quicksnap & Xem 1 lần và mở khóa nút Lưu gốc ở chat mã hóa E2EE — lưu thẳng vào thư viện không cần root.",
            "Adds a draggable 💾 Save pill on Quicksnap & View Once viewers and unlocks native Save on E2EE View Once via non-root MediaStore."
    ),

    // ── Conversations & UX ──────────────────────────────────────────────────
    OPEN_LINKS_EXTERNALLY(
            "open_links_externally", "msg_open_links_externally", true, Section.CONVERSATIONS, false,
            "Mở liên kết bằng trình duyệt ngoài", "Open links externally",
            "Luôn mở liên kết bằng trình duyệt mặc định của máy thay vì trình duyệt tích hợp trong Messenger.",
            "Always opens links in your system default browser instead of Messenger's in-app browser."
    ),
    DISABLE_DISAPPEARING_SWIPE(
            "disable_disappearing_swipe", "msg_disable_disappearing_swipe", true, Section.CONVERSATIONS, false,
            "Chặn vuốt lên bật tin nhắn tự hủy", "Disable disappearing messages swipe-up",
            "Ngăn việc vô tình vuốt mạnh lên trong khung chat làm bật chế độ tin nhắn tự hủy.",
            "Prevents accidental upward overscroll gestures from activating disappearing messages."
    ),
    WRITE_LONGER_NOTES(
            "write_longer_notes", "msg_longer_notes", true, Section.CONVERSATIONS, false,
            "Viết Ghi chú dài hơn (Tới 500 ký tự)", "Write longer notes (Up to 500 chars)",
            "Mở rộng giới hạn 60 ký tự mặc định của Ghi chú lên 120 / 250 / 500 ký tự.",
            "Raises the default 60-character Messenger Notes cap to 120 / 250 / 500 characters."
    ),
    HOLD_STORY_AT_END(
            "hold_story_at_end", "msg_hold_story_at_end", false, Section.CONVERSATIONS, false,
            "Giữ nguyên Tin (Story) khi hết giờ", "Hold stories at the end",
            "Không tự động chuyển sang Tin tiếp theo khi hết thanh thời gian; tự chạm hoặc vuốt để chuyển.",
            "Prevents stories from auto-advancing when the timer or video finishes."
    ),
    OPEN_CHAT_SOUND(
            "open_chat_sound", "msg_open_chat_sound", false, Section.CONVERSATIONS, false,
            "Phát âm báo khi đang mở khung chat", "Play sound in open chat",
            "Phát âm thanh tin nhắn đến ngay cả khi bạn đang mở sẵn cuộc trò chuyện đó (tôn trọng chế độ im lặng).",
            "Plays Messenger's in-app incoming message sound even while the conversation is open on screen."
    ),
    QUICKSNAP_SELECT_ALL(
            "quicksnap_select_all", "msg_quicksnap_select_all", true, Section.CONVERSATIONS, false,
            "Chọn tất cả người nhận Quicksnap (1 chạm)", "Quicksnap Select All recipients (1-tap)",
            "Thêm nút ✓ Chọn tất cả / Bỏ chọn (tự động tải thêm trang) trong màn hình chọn bạn bè & tạo danh sách gửi Quicksnap thay vì tích từng người.",
            "Adds a 1-tap ✓ Select All / Clear All pill with automatic pagination in Quicksnap audience picker and list editor screens."
    ),

    // ── Appearance & Performance ────────────────────────────────────────────
    AMOLED_DARK_THEME(
            "amoled_dark_theme", "msg_amoled_theme", false, Section.APPEARANCE, false,
            "Giao diện đen tuyền AMOLED (Tiết kiệm pin)", "AMOLED pure black theme (Zero CPU spin)",
            "Phủ nền đen tuyệt đối #000000 ở Chế độ tối ngay tầng cửa sổ, không gây nóng máy hay hao CPU.",
            "Applies pure #000000 backgrounds in Dark Mode at the Activity window layer without hot-path getColor hooks."
    ),
    LIQUID_GLASS_TAB_BAR(
            "liquid_glass_tab_bar", "msg_liquid_glass_bar", false, Section.APPEARANCE, false,
            "Thanh điều hướng kính mờ nổi", "Liquid glass floating tab bar",
            "Biến thanh điều hướng đáy thành thanh nổi bo tròn hiệu ứng kính mờ bán trong suốt và tự khôi phục khi tắt.",
            "Styles the bottom navigation bar as a floating translucent rounded glass capsule with automatic stock restore."
    ),
    ENABLE_CHAT_HEADS_SPLIT(
            "enable_chat_heads_split", "msg_enable_chat_heads", true, Section.APPEARANCE, true,
            "Bật Bong bóng chat & Chia đôi màn hình", "Enable chat heads & split screen",
            "Gỡ giới hạn RAM thấp chặn Bong bóng chat và bật đầy đủ chế độ chia đôi màn hình.",
            "Unlocks Chat Heads on low-RAM checks and enables full Android multi-window split screen."
    ),
    KEEP_SCREEN_AWAKE(
            "keep_screen_awake", "msg_keep_screen_awake", false, Section.APPEARANCE, false,
            "Giữ màn hình luôn sáng trong Messenger", "Keep screen awake",
            "Ngăn màn hình tự tắt khi đang đọc tin nhắn dài hoặc theo dõi cuộc trò chuyện.",
            "Applies FLAG_KEEP_SCREEN_ON while Messenger activities are in the foreground."
    ),
    CUSTOM_APP_NAME(
            "custom_app_name", null, false, Section.APPEARANCE, true,
            "Đổi tên hiển thị ứng dụng", "Custom app name",
            "Tùy chỉnh tên hiển thị của Messenger trên màn hình chính khi vá.",
            "Overrides the launcher display label of Messenger at patch time."
    ),

    // ── Tracking & System ───────────────────────────────────────────────────
    BLOCK_ANALYTICS(
            "block_analytics", "msg_block_analytics", true, Section.TRACKING, false,
            "Chặn gửi dữ liệu phân tích & quảng cáo", "Stop analytics & attribution uploads",
            "Chặn toàn bộ dịch vụ tải lên phân tích hành vi và đồng bộ mã quảng cáo chạy ngầm.",
            "Blocks Analytics2 upload services, bound tasks, XAnalytics timers, and LatStatusJob ad attribution."
    ),
    BLOCK_AD_DWELL_TRACKING(
            "block_ad_dwell_tracking", "msg_block_ad_dwell", true, Section.TRACKING, false,
            "Chặn theo dõi quảng cáo & thời gian nhìn", "Stop ad event & dwell time tracking",
            "Chặn gửi sự kiện đo vùng hiển thị hộp thư, lượt nhấn quảng cáo và nhật ký thời gian dừng mắt.",
            "Blocks inbox visibility impressions (inbox2_vr), ad click events, and fine-grained dwell logging."
    ),
    BLOCK_MQTT_PHONEID(
            "block_mqtt_phoneid", "msg_block_mqtt_phoneid", true, Section.TRACKING, false,
            "Chặn đo đạc MQTT & đồng bộ mã thiết bị", "Stop MQTT telemetry & PhoneID sync",
            "Thay gói thống kê sức khỏe MQTT bằng ping thuần và chặn quét danh sách ứng dụng Meta đồng bộ PhoneID.",
            "Replaces /mqtt_health_stats with plain pings and stops cross-app Meta PhoneID enumeration/broadcasts."
    ),
    SPOOF_PACKAGE_VERSION(
            "spoof_package_version", null, false, Section.TRACKING, true,
            "Chống Google Play tự cập nhật ghi đè", "Spoof package version",
            "Nâng mã phiên bản lên mức tối đa để ngăn Google Play tự động cập nhật đè mất bản vá.",
            "Raises android:versionCode to prevent automatic Google Play overwrites."
    );

    public enum Section {
        SETUP("Nền tảng & Tương thích", "Setup & Coexistence"),
        PRIVACY("Quyền riêng tư & Tàng hình", "Privacy & Ghost Mode"),
        ADS_AI("Chặn Quảng cáo & Meta AI", "Ads & Meta AI"),
        DECLUTTER("Dọn dẹp Hộp thư & Thanh điều hướng", "Inbox & Tab Declutter"),
        MEDIA("Ảnh, Video & Trình chọn", "Media & Picker Quality"),
        CONVERSATIONS("Trò chuyện, Liên kết & Ghi chú", "Conversations, Links & Notes"),
        APPEARANCE("Giao diện & Trải nghiệm", "Appearance & UX"),
        TRACKING("Chặn Theo dõi & Hệ thống", "Tracking & System");

        public final String titleVi;
        public final String titleEn;

        Section(String titleVi, String titleEn) {
            this.titleVi = titleVi;
            this.titleEn = titleEn;
        }
    }

    public final String id;
    public final String prefKey;
    public final boolean defaultEnabled;
    public final Section section;
    public final boolean restartRequired;
    public final String titleVi;
    public final String titleEn;
    public final String descVi;
    public final String descEn;

    MessengerPatchFeature(
            String id,
            String prefKey,
            boolean defaultEnabled,
            Section section,
            boolean restartRequired,
            String titleVi,
            String titleEn,
            String descVi,
            String descEn
    ) {
        this.id = id;
        this.prefKey = prefKey;
        this.defaultEnabled = defaultEnabled;
        this.section = section;
        this.restartRequired = restartRequired;
        this.titleVi = titleVi;
        this.titleEn = titleEn;
        this.descVi = descVi;
        this.descEn = descEn;
    }

    public boolean isToggleable() {
        return prefKey != null;
    }

    public static MessengerPatchFeature byId(String id) {
        if (id == null) return null;
        for (MessengerPatchFeature f : values()) {
            if (f.id.equals(id)) return f;
        }
        return null;
    }
}
