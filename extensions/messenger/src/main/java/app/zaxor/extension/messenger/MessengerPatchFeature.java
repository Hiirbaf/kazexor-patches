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
    SKIP_PASSKEY_LOGIN(
            "skip_passkey_login", "msg_skip_passkey_login", false, Section.SETUP, false,
            "Bỏ qua đăng nhập Passkey", "Skip passkey sign-in",
            "Tắt lời nhắc Passkey khi đăng nhập để tránh vòng lặp xác thực trên bản APK ký lại, chuyển sang duyệt thiết bị hoặc mật khẩu.",
            "Skips passkey prompts during sign-in so re-signed builds avoid attestation loops and fall back to password or device approval."
    ),
    KEEP_CHAT_POPUPS(
            "keep_chat_popups", "msg_keep_chat_popups", true, Section.SETUP, false,
            "Giữ thông báo bật lên của đoạn chat", "Keep chat pop-ups",
            "Ngăn Messenger tự hạ mức ưu tiên kênh thông báo tin nhắn xuống im lặng và tự nâng lại nếu chưa bị chỉnh thủ công.",
            "Prevents Messenger from demoting the chat notification channel importance and restores pop-ups automatically."
    ),
    CLONE_COMPAT(
            "clone_compat", null, true, Section.SETUP, true,
            "Giữ bản sao đổi tên gói chạy ổn định", "Keep a renamed copy working",
            "Sửa đường dẫn bộ nhớ sao lưu mã hóa, tệp đính kèm TAM và nhà cung cấp đẩy để bản sao đổi gói ứng dụng không bị treo.",
            "Fixes encrypted backup prefs, TAM attachment checks, and push dedup URIs so renamed/cloned Messenger packages run properly."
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
    BLOCK_META_AI_CHATS(
            "block_meta_ai_chats", "msg_block_meta_ai_chats", false, Section.PRIVACY, false,
            "Chặn mở đoạn chat với Meta AI", "Block Meta AI chats",
            "Ngăn mở khung trò chuyện riêng với Meta AI và bot AI từ tìm kiếm, liên kết hoặc danh sách đoạn chat.",
            "Blocks opening direct threads with Meta AI and AI bots from search, links, or the chat list."
    ),
    STOP_NEARBY_SCANS(
            "stop_nearby_scans", "msg_stop_nearby_scans", true, Section.PRIVACY, false,
            "Chặn quét Wi-Fi, Bluetooth & vị trí xung quanh", "Stop nearby Wi-Fi & Bluetooth scans",
            "Tắt bộ hẹn giờ quét Wi-Fi/Bluetooth/vị trí nền và ẩn tên/địa chỉ mạng Wi-Fi đang kết nối (trừ cuộc gọi WebRTC).",
            "Stops background Wi-Fi/Bluetooth/location scan timers and masks SSID/BSSID reads outside WebRTC calls."
    ),
    QUIET_INCOMING_CALLS(
            "quiet_incoming_calls", "msg_quiet_incoming_calls", false, Section.PRIVACY, false,
            "Cuộc gọi đến im lặng", "Quiet incoming calls",
            "Tắt đổ chuông, rung và màn hình cuộc gọi bật đè; cuộc gọi đến vẫn chờ gọn trên thanh thông báo.",
            "Silences incoming call ringtone, vibration, and full-screen takeover while keeping Answer/Decline in the shade."
    ),
    NOTIFY_RESTRICTED_CHATS(
            "notify_restricted_chats", "msg_notify_restricted_chats", false, Section.PRIVACY, false,
            "Thông báo cho đoạn chat bị hạn chế", "Notify for restricted chats",
            "Nhận thông báo tin nhắn từ người trong danh sách hạn chế trong khi họ vẫn không thấy trạng thái trực tuyến hay đã xem.",
            "Delivers notifications from restricted contacts while keeping your active status and read receipts hidden."
    ),
    HIDE_BLOCKED_PICTURES(
            "hide_blocked_pictures", "msg_hide_blocked_pictures", false, Section.PRIVACY, false,
            "Ẩn ảnh đại diện trong danh sách Chặn", "Hide pictures on Blocked list",
            "Ẩn ảnh đại diện của những tài khoản đã chặn trong mục Quyền riêng tư & an toàn, chỉ giữ lại tên và nút bỏ chặn.",
            "Hides profile pictures on the Blocked accounts list while keeping names and the Unblock button."
    ),
    SHOW_RECOVERY_CODE(
            "show_recovery_code", "msg_show_recovery_code", true, Section.PRIVACY, false,
            "Hiện mã khôi phục E2EE 40 ký tự", "Show 40-character recovery code",
            "Luôn hiển thị tùy chọn tạo mã khôi phục 40 ký tự trong cài đặt Bộ nhớ tin nhắn mã hóa đầu cuối.",
            "Restores the 40-character recovery code option inside end-to-end encrypted Message Storage settings."
    ),
    HIDE_KEYWORD_MESSAGES(
            "hide_keyword_messages", "msg_hide_keyword_messages", false, Section.PRIVACY, false,
            "Ẩn tin nhắn chứa từ khóa tùy chọn", "Hide messages with chosen words",
            "Che nội dung tin nhắn chứa từ khóa bạn nhập thành [đã ẩn] và tắt thông báo tương ứng ngay trên máy.",
            "Masks messages containing your chosen keywords as [hidden] locally and suppresses their notifications."
    ),
    CONFIRM_BEFORE_STRANGERS(
            "confirm_before_strangers", "msg_confirm_before_strangers", false, Section.PRIVACY, false,
            "Hỏi xác nhận trước khi nhắn người lạ", "Ask before messaging strangers",
            "Giữ lại lần bấm Gửi đầu tiên trong đoạn chat 1-1 với người chưa kết bạn; bấm lại trong 5 giây mới gửi đi.",
            "Holds the first Send tap in a 1-on-1 chat with non-friends who haven't messaged you; tap again within 5s to send."
    ),
    HIDE_CALL_BUTTONS(
            "hide_call_buttons", "msg_hide_call_buttons", false, Section.PRIVACY, false,
            "Ẩn nút gọi thoại & video", "Hide call buttons",
            "Gỡ bỏ nút gọi thoại và gọi video trên thanh tiêu đề đoạn chat, chat doanh nghiệp và màn tạo tin mới để tránh bấm nhầm.",
            "Removes audio and video call buttons from chat headers, business bars, and the New Message screen."
    ),
    CONFIRM_BEFORE_CALL(
            "confirm_before_call", "msg_confirm_before_call", false, Section.PRIVACY, false,
            "Hỏi xác nhận trước khi gọi", "Ask before a call",
            "Hiện hộp thoại xác nhận trước khi đổ chuông mỗi khi bấm nút gọi thoại hoặc gọi video.",
            "Shows a confirmation dialog before starting an audio or video call so stray taps never ring anyone."
    ),
    LOCAL_READ_STATE(
            "local_read_state", "msg_local_read_state", false, Section.PRIVACY, false,
            "Đánh dấu đã đọc cục bộ (không báo Đã xem)", "Clear unread locally without sending Seen",
            "Xóa chữ in đậm và số đếm chưa đọc trên máy khi bấm Đánh dấu đã đọc mà không gửi báo Đã xem lên máy chủ (tự hiện lại khi bấm Chưa đọc hoặc có tin mới).",
            "Clears bold unread indicators and badge counts locally on Mark-as-read without notifying the sender (restores on Mark as unread or new messages)."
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
    HIDE_RECENT_PHOTO_CARD(
            "hide_recent_photo_card", "msg_hide_recent_photo_card", false, Section.DECLUTTER, false,
            "Ẩn thẻ gợi ý ảnh vừa chụp", "Hide recent photo card",
            "Tắt thẻ gợi ý gửi ảnh chụp màn hình hoặc ảnh vừa chụp hiện phía trên ô soạn tin nhắn.",
            "Stops the quick-send card above the composer that suggests your most recent photo or screenshot."
    ),
    HIDE_INSTANTS_BUTTON(
            "hide_instants_button", "msg_hide_instants_button", false, Section.DECLUTTER, false,
            "Ẩn nút nổi + Instants", "Hide Instants + button",
            "Ẩn nút dấu cộng trượt ở cạnh phải danh sách đoạn chat và nút Instants dưới bong bóng chat.",
            "Hides the floating Instants/Quicksnap + button on the right edge of the inbox and under chat heads."
    ),
    HIDE_CREATE_STORY_TILE(
            "hide_create_story_tile", "msg_hide_create_story_tile", false, Section.DECLUTTER, false,
            "Ẩn ô Tạo tin ở đầu hàng Tin", "Hide Create story tile",
            "Gỡ bỏ ô Tạo tin ở đầu hàng Tin & Ghi chú phía trên danh sách đoạn chat.",
            "Removes the Create story tile at the start of the stories and notes row."
    ),
    HIDE_CALL_GAMES(
            "hide_call_games", "msg_hide_call_games", true, Section.DECLUTTER, false,
            "Ẩn trò chơi trong cuộc gọi video", "Hide games in calls",
            "Gỡ bỏ mục trò chơi trong menu cuộc gọi video để không ai mở nhầm khi đang gọi.",
            "Removes in-call games from video call menus and sharing lists."
    ),
    HIDE_NEW_MESSAGE_BUTTON(
            "hide_new_message_button", "msg_hide_new_message_button", false, Section.DECLUTTER, false,
            "Ẩn nút Soạn tin nhắn mới", "Hide new message button",
            "Gỡ nút soạn tin mới trên thanh đầu hộp thư (vẫn bắt đầu trò chuyện bình thường qua ô Tìm kiếm).",
            "Removes the Compose / New Message toolbar button from the top of the Chats screen."
    ),
    HIDE_VIEW_PROFILE_BUTTON(
            "hide_view_profile_button", "msg_hide_view_profile_button", false, Section.DECLUTTER, false,
            "Ẩn nút Xem trang cá nhân trong chat trống", "Hide View profile in empty chat",
            "Ẩn nút Xem trang cá nhân ở phần mở đầu khi tạo đoạn chat mới.",
            "Hides the View profile action button on the empty conversation header."
    ),
    HIDE_SEARCH_CLUTTER(
            "hide_search_clutter", "msg_hide_search_clutter", false, Section.DECLUTTER, false,
            "Ẩn gợi ý, Reels gần đây & người lạ trong Tìm kiếm", "Hide Suggested, Recent Reels & Strangers in Search",
            "Dọn sạch mục Gợi ý, Reels đã xem gần đây, bot AI và người chưa kết bạn khỏi kết quả Tìm kiếm.",
            "Removes null-state suggestions, recently viewed Reels, AI bots, and non-friends from Search results."
    ),
    KEEP_SEARCH_BAR(
            "keep_search_bar", "msg_keep_search_bar", false, Section.DECLUTTER, true,
            "Giữ thanh tìm kiếm dạng dài", "Keep the search bar",
            "Giữ nguyên thanh tìm kiếm rộng ở đầu danh sách đoạn chat thay vì bị thu gọn thành một biểu tượng nhỏ.",
            "Keeps the full search bar at the top of the chat list instead of collapsing it into a toolbar icon."
    ),
    RESTORE_OLD_EMOJI_DRAWER(
            "restore_old_emoji_drawer", "msg_restore_old_emoji_drawer", false, Section.DECLUTTER, true,
            "Giữ bảng Emoji cũ & khóa tìm kiếm Emoji", "Restore old emoji drawer & keep emoji search",
            "Tắt giao diện khay biểu tượng mới của Meta và giữ tìm kiếm luôn ở mục Emoji thay vì tự nhảy sang Sticker.",
            "Restores the classic emoji picker layout and stops emoji search from jumping into sticker search."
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
    SAVE_ANY_STORY(
            "save_any_story", "msg_save_any_story", true, Section.MEDIA, false,
            "Lưu mọi Tin (Story) của người khác", "Save any story",
            "Thêm tùy chọn Lưu vào menu dấu ba chấm (⋮) khi xem Tin ảnh hoặc video của bạn bè để tải thẳng về máy.",
            "Adds Messenger's native Save action to the More options menu on other people's photo and video stories."
    ),
    SAVE_VOICE_MESSAGES(
            "save_voice_messages", "msg_save_voice_messages", false, Section.MEDIA, false,
            "Lưu tin nhắn thoại khi phát", "Save voice messages you play",
            "Tự động lưu mỗi tin nhắn thoại bạn bấm nghe vào thư mục Recordings/Messenger (chống lưu trùng).",
            "Automatically saves played voice messages to Recordings/Messenger via non-root MediaStore (SHA-256 deduplicated)."
    ),
    OFFER_VIEW_ONCE_EVERYWHERE(
            "offer_view_once_everywhere", "msg_offer_view_once_everywhere", true, Section.MEDIA, false,
            "Bật tùy chọn Xem 1 lần ở mọi đoạn chat", "Offer View once in every chat",
            "Luôn hiển thị nút chuyển Xem 1 lần trong khay chọn ảnh của mọi cuộc trò chuyện, bao gồm cả nhóm chat.",
            "Offers the View once toggle inside the gallery picker across all conversations including group chats."
    ),
    PASTE_PHOTO_TO_COMPOSER(
            "paste_photo_to_composer", "msg_paste_photo_to_composer", false, Section.MEDIA, false,
            "Dán ảnh vào trình chỉnh sửa trước khi gửi", "Paste photo into composer",
            "Khi dán ảnh từ bàn phím hoặc bộ nhớ tạm, mở trình chỉnh sửa để xem trước/viết chú thích thay vì gửi thẳng ngay lập tức.",
            "Routes pasted non-GIF photos into Messenger's editor so you can caption or review before sending."
    ),
    CUSTOM_CHAT_SOUNDS(
            "custom_chat_sounds", "msg_custom_chat_sounds", true, Section.MEDIA, false,
            "Tùy chỉnh âm thanh trò chuyện & thông báo", "Custom chat & notification sounds",
            "Hỗ trợ thay thế âm thanh gửi tin, đã gửi, thông báo trong ứng dụng và âm báo tin nhắn mới bằng tệp âm thanh riêng.",
            "Supports replacing send, sent, in-app, and new-message sounds with your own audio files."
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
    TYPING_IN_CHAT_LIST(
            "typing_in_chat_list", "msg_typing_in_chat_list", true, Section.CONVERSATIONS, true,
            "Hiện trạng thái đang nhập ngoài danh sách chat", "Typing indicator in chat list",
            "Bật cờ hiển thị chữ đang nhập ngay trên dòng tin cuối ở danh sách đoạn chat mà không cần bấm mở khung chat.",
            "Enables Messenger's native typing indicator directly on conversation previews in the inbox list."
    ),
    CHAT_PREVIEW_LONG_PRESS(
            "chat_preview_long_press", "msg_chat_preview_long_press", true, Section.CONVERSATIONS, true,
            "Xem trước đoạn chat khi nhấn giữ (khung lớn)", "Preview chats on long press & bigger preview",
            "Bật khung xem trước khi nhấn giữ đoạn chat để đọc trộm không báo Đã xem, mở rộng 65% chiều cao và cho phép vuốt cuộn.",
            "Enables long-press chat peeking without marking read, expanded to 65% height with drag-to-scroll support."
    ),
    BOLD_ITALIC_TEXT(
            "bold_italic_text", "msg_bold_italic_text", true, Section.CONVERSATIONS, false,
            "Chữ đậm & chữ nghiêng trong khung chat", "Bold and italic text",
            "Thêm nút Đậm và Nghiêng vào thanh công cụ khi bôi đen chữ đang soạn (dùng ký tự Unicode hiển thị trên mọi thiết bị).",
            "Adds Bold and Italic formatting actions to the text selection menu using universal Unicode characters."
    ),
    AUTO_REPLY(
            "auto_reply", "msg_auto_reply", false, Section.CONVERSATIONS, false,
            "Tự động trả lời tin nhắn (hỗ trợ cả E2EE)", "Auto reply to messages",
            "Tự động hồi âm khi nhận tin nhắn khớp từ khóa hoặc mọi tin mới qua phản hồi thông báo (chống vòng lặp & giới hạn tần suất).",
            "Automatically replies to matching or all incoming messages via notification RemoteInput (works on E2EE with anti-loop cooldown)."
    ),
    HIDE_YOUR_STORY_ON_SHARE(
            "hide_your_story_on_share", "msg_hide_your_story_on_share", false, Section.CONVERSATIONS, false,
            "Ẩn mục Tin của bạn khi chia sẻ từ ứng dụng khác", "Hide Your story when sharing",
            "Gỡ mục Tin của bạn khỏi bảng chia sẻ của điện thoại và danh sách Gửi tới để tránh đăng nhầm lên Tin.",
            "Removes Messenger's Your Story target from the system share sheet and Send-to list to avoid accidental posts."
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
    HIDE_STORIES_TAB(
            "hide_stories_tab", "msg_hide_stories_tab", false, Section.APPEARANCE, true,
            "Ẩn mục Tin ở thanh điều hướng dưới", "Hide Stories tab",
            "Gỡ bỏ mục Tin khỏi thanh điều hướng dưới cùng.",
            "Removes the Stories tab from the bottom navigation bar."
    ),
    SHOW_HIDDEN_TABS(
            "show_hidden_tabs", "msg_show_hidden_tabs", false, Section.APPEARANCE, true,
            "Khôi phục các mục bị ẩn (Menu / Cài đặt / Instants)", "Show hidden bottom tabs (Menu / Settings / Instants)",
            "Bật lại các mục Menu, Danh bạ, Cài đặt hoặc Instants trên thanh điều hướng dưới nếu bị ẩn trên tài khoản của bạn.",
            "Restores hidden Menu, People, Settings, or Instants tabs to the bottom navigation bar."
    ),
    HIDE_TAB_LABELS(
            "hide_tab_labels", "msg_hide_tab_labels", false, Section.APPEARANCE, true,
            "Ẩn chữ dưới biểu tượng thanh điều hướng", "Hide tab labels",
            "Gỡ dòng chữ mô tả dưới thanh điều hướng dưới, chỉ giữ biểu tượng gọn gàng (vẫn giữ trợ năng đọc màn hình).",
            "Removes text labels under bottom bar icons for a cleaner minimal look while keeping accessibility descriptions."
    ),
    HIDE_TAB_BADGES(
            "hide_tab_badges", "msg_hide_tab_badges", false, Section.APPEARANCE, true,
            "Ẩn chấm đỏ & số đếm trên thanh điều hướng", "Hide tab badges",
            "Ẩn các chấm thông báo đỏ và số đếm trên thanh điều hướng dưới cùng và nút Facebook ở góc trên.",
            "Hides red unread dots and badge counters on bottom navigation tabs and the top Facebook button."
    ),
    USE_SYSTEM_EMOJI(
            "use_system_emoji", "msg_use_system_emoji", false, Section.APPEARANCE, true,
            "Dùng bộ Emoji gốc của điện thoại", "Use system emoji",
            "Hiển thị biểu tượng cảm xúc theo bộ phông Emoji của hệ thống thay vì bộ Emoji của Meta (giữ nguyên biểu tượng Thích).",
            "Renders emoji using your device's native system emoji font instead of Meta's bundled emoji."
    ),
    ALLOW_LANDSCAPE(
            "allow_landscape", "msg_allow_landscape", false, Section.APPEARANCE, true,
            "Cho phép xoay ngang màn hình", "Allow landscape",
            "Mở khóa xoay ngang theo cài đặt tự động xoay của máy để gõ phím rộng và xem ảnh/video thoải mái hơn.",
            "Unlocks landscape orientation following your phone's auto-rotate setting for wider typing and media viewing."
    ),
    SCREEN_REFRESH_RATE(
            "screen_refresh_rate", "msg_screen_refresh_rate", false, Section.APPEARANCE, false,
            "Tùy chỉnh tần số quét màn hình (60/90/120Hz)", "Screen refresh rate",
            "Yêu cầu màn hình chạy đúng tần số quét đã chọn (60Hz, 90Hz, 120Hz hoặc Tối đa) khi mở Messenger.",
            "Requests your preferred display refresh rate (60Hz, 90Hz, 120Hz, or Max) for Messenger windows."
    ),
    BLUR_BEHIND_MENUS(
            "blur_behind_menus", "msg_blur_behind_menus", false, Section.APPEARANCE, false,
            "Làm mờ nền phía sau menu (Android 12+)", "Blur behind menus (Android 12+)",
            "Tạo hiệu ứng làm mờ kính kiểu iPhone phía sau menu nhấn giữ tin nhắn, đoạn chat và các hộp thoại nổi.",
            "Adds native GPU backdrop blur behind long-press message/chat menus and popup sheets on Android 12+."
    ),
    SLIDE_CHAT_TRANSITIONS(
            "slide_chat_transitions", "msg_slide_chat_transitions", false, Section.APPEARANCE, false,
            "Hiệu ứng trượt ngang khi mở/đóng đoạn chat", "Slide chats in and out",
            "Tạo chuyển động trượt ngang mượt mà kiểu iOS mỗi khi mở đoạn chat hoặc vuốt quay về danh sách.",
            "Applies smooth iOS-style horizontal slide animations when opening and closing conversations."
    ),
    THIN_STORY_RINGS(
            "thin_story_rings", "msg_thin_story_rings", false, Section.APPEARANCE, false,
            "Viền vòng Tin mảnh gọn", "Thin story rings",
            "Thu mảnh đường viền màu quanh ảnh đại diện có Tin theo độ dày tùy chọn (tự ẩn luôn khi tắt hàng Tin).",
            "Draws thinner colored story rings around avatars at your chosen thickness (and hides rings when Stories tray is off)."
    ),
    CUSTOM_HOME_HEADER(
            "custom_home_header", "msg_custom_home_header", false, Section.APPEARANCE, false,
            "Tùy chỉnh tiêu đề Trang chủ", "Custom home header",
            "Thay dòng chữ biểu trưng Messenger ở đầu danh sách đoạn chat bằng tên hoặc dòng chữ riêng của bạn.",
            "Replaces the Messenger wordmark at the top of the inbox with your own custom text and optional centering."
    ),
    CUSTOM_LAUNCHER_ICON(
            "custom_launcher_icon", null, false, Section.APPEARANCE, true,
            "Đổi biểu tượng ứng dụng tối giản", "Custom launcher icon",
            "Đổi biểu tượng Messenger trên màn hình chính sang kiểu trắng trên nền đen hoặc đen trên nền trắng ngay khi vá.",
            "Restyles the adaptive launcher icon to minimal white-on-black or black-on-white at patch time."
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
