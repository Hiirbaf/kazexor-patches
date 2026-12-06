package org.ungoogled.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/**
 * "Customization" screen, reached from the account sheet. Laid out like Maps'
 * own Settings screen (account sheet -> Settings): a 22 sp left-aligned title
 * with Maps' own close icon (gs_close_vd_theme_24) on the right, then plain
 * rows -- 16 sp title, 14 sp summary, 60 dp tall, no icons, no cards -- with
 * sizes measured pixel-for-pixel against that screen. Each toggle is shown
 * only when the patch it controls was included when Maps was patched.
 */
public final class CustomizationActivity extends Activity {
    // Maps' own palette: light = white / grey900 text / grey700 summary; dark = Material 3
    // neutral6 surface (#131314) / neutral90 text; Black theme = pure black surface.
    private static final int BG = 0xFFFFFFFF, TEXT = 0xFF1B1B1F, SUMMARY = 0xFF5F6368;
    private static final int BG_D = 0xFF131314, TEXT_D = 0xFFE3E3E3, SUMMARY_D = 0xFFC4C7C5;
    /**
     * Which page of this same screen: the main list; one of its sections (UI, Hide Telemetry,
     * Misc Features); or a page with its own account sheet row (Power Saving Options, Waze & external data source).
     */
    static final String EXTRA_PAGE = "org.ungoogled.ui.page";
    static final String PAGE_POWER = "power", PAGE_WAZE = "waze", PAGE_UI = "ui", PAGE_HIDE = "hide", PAGE_MISC = "misc", PAGE_CAR = "car", PAGE_NAV = "nav", PAGE_TOOLS = "tools";

    private String t(String vi, String en) {
        return app.zaxor.extension.maps.MapsI18n.t(this, vi, en);
    }

    private String title(String page) {
        if (PAGE_POWER.equals(page)) return t("Tiết kiệm pin điều hướng", "Power Saving Options");
        if (PAGE_WAZE.equals(page)) return t("Camera tốc độ & Nguồn ngoài", "Speed Cameras & External Alerts");
        if (PAGE_UI.equals(page)) return t("Giao diện & Hiển thị", "UI & Display");
        if (PAGE_HIDE.equals(page)) return t("Chặn quảng cáo & Quyền riêng tư", "Ads, Clutter & Privacy");
        if (PAGE_NAV.equals(page)) return t("Điều hướng, HUD & Giọng nói", "Navigation, HUD & Voice");
        if (PAGE_MISC.equals(page)) return t("Ngoại tuyến, Đã lưu & Mạng", "Offline, Saved & Network");
        if (PAGE_CAR.equals(page)) return "Android Auto";
        if (PAGE_TOOLS.equals(page)) return t("Sao lưu, Ngôn ngữ & Chẩn đoán", "Backup, Language & Diagnostics");
        return t("Tùy chỉnh Zaxor Maps", "Zaxor Maps Customization");
    }
    private boolean dark, black;
    private TextView proxySub;
    private TextView playingMediaSub;

    private String proxySummary() {
        String effective = Shapes.proxy(this);
        return effective.isEmpty() ? "Off" : effective;
    }

    @Override protected void onResume() {
        super.onResume();
        if (proxySub != null) proxySub.setText(proxySummary());
        if (playingMediaSub != null) playingMediaSub.setText(playingMediaSummary(true));
    }

    private int bg() { return black ? 0xFF000000 : dark ? BG_D : BG; }
    private int text() { return dark ? TEXT_D : TEXT; }
    private int summary() { return dark ? SUMMARY_D : SUMMARY; }

    /** Same override configuration every Maps Activity gets from the patched base class. */
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Shapes.wrap(base));
    }

    @Override protected void onCreate(Bundle savedInstanceState) {
        Screens.prepare(this);
        super.onCreate(savedInstanceState);
        // Follow Maps' theme, not the system's: Maps decides dark/light from its own
        // settings_preference/dark_mode (ON | OFF | FOLLOW_SYSTEM), see Shapes.enforceDark.
        black = Shapes.BLACK;
        String darkMode = getSharedPreferences("settings_preference", MODE_PRIVATE).getString("dark_mode", "FOLLOW_SYSTEM");
        boolean systemNight = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        dark = black || "ON".equals(darkMode) || (!"OFF".equals(darkMode) && systemNight);
        String page = getIntent().getStringExtra(EXTRA_PAGE);
        String pageTitle = title(page);
        setTitle(pageTitle);
        if (getActionBar() != null) getActionBar().hide();
        getWindow().getDecorView().setBackgroundColor(bg());
        getWindow().setStatusBarColor(bg());
        getWindow().setNavigationBarColor(bg());

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(bg());
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int[] sb = Shapes.barInsets(insets, false);
            v.setPadding(sb[0], sb[1], sb[2], sb[3]);
            return insets;
        });

        // header, as on Settings: 22 sp left-aligned title, Maps' close icon on the right
        android.widget.FrameLayout header = new android.widget.FrameLayout(this);
        header.setPadding(dp(20), dp(20), dp(20), dp(12));
        TextView title = new TextView(this);
        title.setText(pageTitle);
        title.setTextColor(text());
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        header.addView(title, new android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.START | Gravity.CENTER_VERTICAL));
        ImageView close = new ImageView(this);
        int closeRes = getResources().getIdentifier("gs_close_vd_theme_24", "drawable", getPackageName());
        close.setImageResource(closeRes != 0 ? closeRes : android.R.drawable.ic_menu_close_clear_cancel);
        close.setColorFilter(text());
        close.setContentDescription("Close");
        close.setOnClickListener(v -> finish());
        header.addView(close, new android.widget.FrameLayout.LayoutParams(dp(24), dp(24), Gravity.END | Gravity.CENTER_VERTICAL));
        root.addView(header);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, dp(4), 0, dp(24));

        if (PAGE_POWER.equals(page)) buildPowerPage(body);
        else if (PAGE_WAZE.equals(page)) buildWazePage(body);
        else if (PAGE_UI.equals(page)) buildUiPage(body);
        else if (PAGE_HIDE.equals(page)) buildHidePage(body);
        else if (PAGE_NAV.equals(page)) buildNavPage(body);
        else if (PAGE_MISC.equals(page)) buildMiscPage(body);
        else if (PAGE_CAR.equals(page)) buildCarPage(body);
        else if (PAGE_TOOLS.equals(page)) buildToolsPage(body);
        else buildMainPage(body);

        ScrollView sv = new ScrollView(this);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
    }

    /** The main Zaxor Customization Hub: live search, Master Pause, categorized sections, and tools. */
    private void buildMainPage(LinearLayout body) {
        // Real-time accent-insensitive search bar
        final android.widget.EditText searchBox = new android.widget.EditText(this);
        searchBox.setHint(t("Tìm cài đặt (VD: đen, camera, 120hz, pip, giọng nói…)", "Search settings (e.g. black, camera, 120hz, pip, voice…)"));
        searchBox.setTextColor(text());
        searchBox.setHintTextColor(summary());
        searchBox.setSingleLine(true);
        searchBox.setPadding(dp(16), dp(12), dp(16), dp(12));
        android.graphics.drawable.GradientDrawable searchBg = new android.graphics.drawable.GradientDrawable();
        searchBg.setColor(dark ? 0xFF1F2126 : 0xFFF1F3F4);
        searchBg.setCornerRadius(dp(12));
        searchBox.setBackground(searchBg);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.setMargins(dp(16), dp(4), dp(16), dp(10));
        body.addView(searchBox, slp);

        // Master Pause switch
        Switch masterPause = new Switch(this);
        masterPause.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.isMasterPaused());
        body.addView(toggleRow(
                t("Tạm dừng toàn bộ (Master Pause)", "Master Pause"),
                t("Tạm tắt mọi công tắc tùy chỉnh để so sánh hoặc gỡ lỗi (không ảnh hưởng kết nối Play Services)",
                        "Temporarily pause all optional runtime overrides for troubleshooting"),
                masterPause));
        masterPause.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
            app.zaxor.extension.maps.ZaxorMapsPrefs.setMasterPaused(this, on);
            restartSoon(b);
        });

        final LinearLayout sectionsContainer = new LinearLayout(this);
        sectionsContainer.setOrientation(LinearLayout.VERTICAL);
        body.addView(sectionsContainer);

        section(sectionsContainer, PAGE_UI, names(
                Shapes.blackThemePatched(), t("Chủ đề đen AMOLED", "Black theme"),
                Shapes.lightMapPatched(), t("Bản đồ sáng trên nền tối", "Light map"),
                Shapes.highRefreshPatched(), "120 Hz",
                Shapes.rectShapesPatched(), t("Bo góc vuông", "Rectangle shapes"),
                Shapes.mapRegionPatched(), t("Vùng bản đồ", "Map region"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.keepAwakePatched(), t("Giữ sáng màn hình", "Keep screen awake"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.disableHapticsPatched(), t("Tắt rung phản hồi", "Disable haptics"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.liveHudPatched(), t("HUD tốc độ & la bàn GPS", "Live GPS HUD")));
        section(sectionsContainer, PAGE_HIDE, names(
                Shapes.hideAdsPatched(), t("Quảng cáo & Tài trợ", "Sponsored ads"),
                Shapes.hideExplorePatched(), t("Bảng Khám phá", "Explore sheet"),
                Shapes.hideTabsPatched(), t("Thanh tab đáy", "Bottom tabs"),
                Shapes.hideDirectoryPatched(), t("Gợi ý địa chỉ", "Suggestions"),
                Shapes.hideAiPatched(), t("Tóm tắt Gemini AI", "AI summaries"),
                Shapes.screenshotSharePatched(), t("Chặn popup chụp màn hình", "Hide screenshot share"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.cleanSharePatched(), t("Xóa mã theo dõi link chia sẻ", "Clean share links")));
        section(sectionsContainer, PAGE_NAV, names(
                Shapes.navZoomPatched(), t("Nút zoom điều hướng", "Nav zoom controls"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.showNavIconsPatched(), t("Hiện đủ biểu tượng khi dẫn đường", "Show all map icons"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.navatarAllModesPatched(), t("Xe 3D mọi chế độ", "3D vehicle all modes"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.reviewCountsPatched(), t("Số đánh giá khi tìm đường", "Review counts"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.pipPatched(), t("Hình trong hình (PiP)", "Picture-in-picture"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.noLiveUpdatePatched(), t("Tắt Live Update", "No Live Update"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.elevateNavButtonsPatched(), t("Nâng nút điều hướng phải", "Elevate nav buttons"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.systemVoicePatched(), t("Giọng đọc hệ thống TTS", "System TTS voice"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.elevenLabsPatched(), "ElevenLabs AI",
                app.zaxor.extension.maps.ZaxorMapsPrefs.ttsEnhancePatched(), t("Khởi động sẵn & ưu tiên TTS", "TTS warmup & synthesized speech"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.navAudioRoutingPatched(), t("Kênh âm thanh điều hướng (BYD/Riêng)", "Nav audio channel (BYD/Custom)"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.evBatteryIconPatched(), t("Biểu tượng pin EV", "EV battery pill"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.bydBatteryPatched(), t("Pin & tầm chạy BYD", "BYD EV card")));
        section(sectionsContainer, PAGE_WAZE, names(
                Shapes.speedingChimePatched(), t("Chuông quá tốc độ", "Speeding chime"),
                Shapes.speedCamerasPatched(), t("Camera tốc độ OSM", "OSM Speed cameras"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.blitzerMobilePatched(), t("Bẫy tốc độ lưu động Blitzer.de", "Blitzer mobile traps"),
                Shapes.flockCamerasPatched(), t("Camera Flock ALPR", "Flock cameras"),
                Shapes.wazeAlertsPatched(), t("Cảnh báo Waze/Flitsmeister", "Third-party alerts")));
        section(sectionsContainer, PAGE_POWER, names(
                Shapes.powerSavingPatched(), t("Chế độ siêu tiết kiệm pin Pixel", "Pixel power saving mode")));
        section(sectionsContainer, PAGE_CAR, names(
                Shapes.carOptionsPatched(), t("Vệ tinh, xe 3D, khởi động", "Satellite, navatar, startup"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.aaAnyModePatched(), t("Mọi phương tiện & xe máy 2 bánh", "Any travel mode & two-wheeler"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.bydMotionSensorsPatched(), t("Cảm biến quán tính BYD IMU", "BYD dead-reckoning IMU")));
        section(sectionsContainer, PAGE_MISC, names(
                Shapes.betterOfflinePatched(), t("Bản đồ ngoại tuyến mở rộng", "Better offline maps"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.homeWorkChipsPatched(), t("Lối tắt Nhà & Cơ quan", "Home & Work shortcuts"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.labelSuggestionsPatched(), t("Gợi ý nhãn địa điểm cục bộ", "Label search suggestions"),
                app.zaxor.extension.maps.ZaxorMapsPrefs.shortLinkExpandPatched(), t("Mở link rút gọn maps.app.goo.gl", "Expand short Maps links"),
                Shapes.locationSourcePatched(), t("Nguồn vị trí GPS", "Location source"),
                Shapes.proxyPatched(), "Proxy",
                Shapes.playingMediaPatched(), t("Đồng bộ nhạc đang phát", "Follow playing media")));
        section(sectionsContainer, PAGE_TOOLS, t("Tiếng Việt / English · Sao lưu JSON · Đặt lại · Chẩn đoán", "Language · JSON Backup/Import · Reset · Diagnostics"));

        searchBox.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = app.zaxor.extension.maps.MapsI18n.normalizeSearch(s == null ? "" : s.toString());
                for (int i = 0; i < sectionsContainer.getChildCount(); i++) {
                    View child = sectionsContainer.getChildAt(i);
                    if (q.isEmpty()) {
                        child.setVisibility(View.VISIBLE);
                    } else {
                        String hay = app.zaxor.extension.maps.MapsI18n.normalizeSearch(collectTexts(child));
                        child.setVisibility(hay.contains(q) ? View.VISIBLE : View.GONE);
                    }
                }
            }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });
    }

    private static String collectTexts(View v) {
        if (v instanceof TextView) return ((TextView) v).getText().toString();
        if (v instanceof android.view.ViewGroup) {
            StringBuilder sb = new StringBuilder();
            android.view.ViewGroup vg = (android.view.ViewGroup) v;
            for (int i = 0; i < vg.getChildCount(); i++) {
                sb.append(' ').append(collectTexts(vg.getChildAt(i)));
            }
            return sb.toString();
        }
        return "";
    }

    /** A section's row: its title, what it holds, and its page when tapped. Left out when it holds nothing. */
    private void section(LinearLayout body, String page, String holds) {
        if (holds == null) return;
        LinearLayout r = rowBase(title(page), holds);
        r.setOnClickListener(v -> startActivity(Screens.intent(this, CustomizationActivity.class).putExtra(EXTRA_PAGE, page)));
        body.addView(r);
    }

    /** "A, B & C" of the names whose patch is present, from (present, name) pairs; null when none is. */
    private static String names(Object... pairs) {
        java.util.List<String> present = new java.util.ArrayList<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) if ((Boolean) pairs[i]) present.add((String) pairs[i + 1]);
        if (present.isEmpty()) return null;
        if (present.size() == 1) return present.get(0);
        return String.join(", ", present.subList(0, present.size() - 1)) + " & " + present.get(present.size() - 1);
    }

    /** Android Auto: car map options + any travel mode / two-wheeler controls. */
    private void buildCarPage(LinearLayout body) {
        if (Shapes.carOptionsPatched()) {
            Switch satellite = new Switch(this);
            satellite.setChecked(Shapes.carSatelliteEnabled(this));
            body.addView(toggleRow(t("Chế độ vệ tinh trên ô tô", "Satellite view in the car"),
                    t("Mở sẵn ảnh vệ tinh trên màn hình Android Auto", "The car map starts on satellite imagery instead of the plain map. A value you set in Maps still wins."),
                    satellite));
            satellite.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setCarSatellite(this, on);
                restartSoon(b);
            });

            Switch startup = new Switch(this);
            startup.setChecked(Shapes.satelliteOnStartupEnabled(this));
            body.addView(toggleRow(t("Khôi phục vệ tinh khi khởi động", "Restore satellite view on startup"),
                    t("Tự mở lại chế độ vệ tinh nếu phiên trước đang dùng", "Start on satellite when the last session used it. A value you set in Maps still wins."),
                    startup));
            startup.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setSatelliteOnStartup(this, on);
                restartSoon(b);
            });

            Switch navatar = new Switch(this);
            navatar.setChecked(Shapes.navatarKeepEnabled(this));
            body.addView(toggleRow(t("Giữ xe 3D (Navatar) trên ô tô", "Keep your navatar in the car"),
                    t("Giữ nguyên biểu tượng xe 3D của bạn trên màn hình xe", "Maps hides an automatically enabled navatar on car screens; this keeps the avatar and colour you already have."),
                    navatar));
            navatar.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setNavatarKeep(this, on);
                restartSoon(b);
            });
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.aaAnyModePatched()) {
            Switch anyMode = new Switch(this);
            anyMode.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_AA_ANY_MODE, true));
            body.addView(toggleRow(t("Cho phép mọi chế độ di chuyển trên Android Auto", "Allow any travel mode on Android Auto"),
                    t("Không còn báo lỗi ép chuyển sang ô tô khi dẫn đường xe máy 2 bánh trên Android Auto", "Android Auto accepts driving and two-wheeler (motorcycle) routes without refusing"),
                    anyMode));
            anyMode.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_AA_ANY_MODE, on));

            Switch twoWheeler = new Switch(this);
            twoWheeler.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_AA_ALWAYS_TWO_WHEELER, false));
            body.addView(toggleRow(t("Mặc định dẫn đường xe máy trên Android Auto", "Always two-wheeler on Android Auto"),
                    t("Tìm điểm đến trên màn hình xe sẽ ưu tiên lộ trình xe máy 2 bánh", "Destinations searched on the head unit default to two-wheeler routes"),
                    twoWheeler));
            twoWheeler.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_AA_ALWAYS_TWO_WHEELER, on));

            Switch skipPrivate = new Switch(this);
            skipPrivate.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_AA_SKIP_PRIVATE_CAR, true));
            body.addView(toggleRow(t("Bỏ qua kết nối riêng Android Auto (chống crash)", "Skip private Android Auto car connection"),
                    t("Chặn lỗi SecurityException chữ ký khi kết nối Android Auto bằng bản đã vá", "Prevents Wrong signature crash on re-signed Maps when connecting to Android Auto"),
                    skipPrivate));
            skipPrivate.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_AA_SKIP_PRIVATE_CAR, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.bydMotionSensorsPatched()) {
            Switch imu = new Switch(this);
            imu.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_BYD_MOTION_SENSORS, true));
            body.addView(toggleRow(t("Cảm biến quán tính BYD (Dead Reckoning)", "BYD dead-reckoning motion sensors"),
                    t("Dùng con quay hồi chuyển & gia tốc cố định của xe BYD DiLink khi mất GPS/đi hầm (tự bỏ qua trên điện thoại thường)",
                            "Feeds BYD DiLink's fixed car IMU into Maps dead reckoning between GPS fixes (auto-skipped on phones)"),
                    imu));
            imu.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_BYD_MOTION_SENSORS, on);
                restartSoon(b);
            });
        }
    }

    /** UI & Display: themes, hybrid light map, region, refresh rate, keep awake, haptics, live HUD. */
    private void buildUiPage(LinearLayout body) {
        if (Shapes.rectShapesPatched()) {
            Switch rect = new Switch(this);
            rect.setChecked(Shapes.enabled(this));
            body.addView(toggleRow(t("Bo góc vuông (Rectangle Shapes)", "Rectangle Shapes"),
                    t("Đổi nút tròn/oval sang khung vuông góc cạnh", "Changes circle & oval icons to squares & rectangles"), rect));
            rect.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setEnabled(this, on);
                restartSoon(b);
            });
        }

        if (Shapes.blackThemePatched()) {
            Switch black = new Switch(this);
            black.setChecked(Shapes.blackEnabled(this));
            body.addView(toggleRow(t("Chủ đề đen tuyền AMOLED", "Black theme"),
                    t("Đổi chủ đề trong Cài đặt Maps sẽ tự tắt mục này", "Choosing a theme in Maps settings turns this off"), black));
            black.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setBlackEnabled(this, on);
                restartSoon(b);
            });
        }

        if (Shapes.lightMapPatched()) {
            Switch lightMap = new Switch(this);
            lightMap.setChecked(Shapes.lightMapEnabled(this));
            body.addView(toggleRow(t("Bản đồ sáng trên giao diện tối (Light map)", "Light map (dark menus, light map)"),
                    t("Giữ nền bản đồ sáng dễ nhìn trong khi toàn bộ menu vẫn giữ chế độ tối/AMOLED", "Keeps the map canvas light while Maps' menus remain dark"), lightMap));
            lightMap.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setLightMapEnabled(this, on);
                restartSoon(b);
            });
        }

        if (Shapes.highRefreshPatched()) {
            Switch hz = new Switch(this);
            hz.setChecked(Shapes.highRefreshEnabled(this));
            body.addView(toggleRow(t("Mở khóa tần số quét 120 Hz", "120 refresh rate"),
                    t("Gỡ giới hạn 60 Hz trên bản đồ và giao diện", "Lifts Maps' 60 Hz cap to run at full screen refresh rate"), hz));
            hz.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setHighRefreshEnabled(this, on);
                restartSoon(b);
            });
        }

        if (Shapes.mapRegionPatched()) {
            final String[] codes = {"", "VN", "US", "GB", "DE", "NL", "FR", "JP", "KR", "SG", "AU", "CA", "TW", "IN"};
            final String[] labels = {
                    t("Mặc định của Maps (theo SIM/Mạng)", "Maps default (SIM/Network)"),
                    "Vietnam (VN)", "United States (US)", "United Kingdom (GB)", "Germany (DE)",
                    "Netherlands (NL)", "France (FR)", "Japan (JP)", "South Korea (KR)",
                    "Singapore (SG)", "Australia (AU)", "Canada (CA)", "Taiwan (TW)", "India (IN)"
            };
            String cur = Shapes.mapRegion(this);
            int curIdx = 0;
            for (int i = 0; i < codes.length; i++) if (codes[i].equalsIgnoreCase(cur)) curIdx = i;
            final int initIdx = curIdx;
            LinearLayout regRow = rowBase(t("Vùng bản đồ & biên giới (Map region)", "Map region (names & borders)"),
                    cur.isEmpty() ? labels[0] : cur.toUpperCase(java.util.Locale.ROOT));
            regRow.setOnClickListener(v -> choose(t("Chọn vùng bản đồ", "Choose map region"), labels, initIdx, which -> {
                Shapes.setMapRegion(this, codes[which]);
                restartSoon(v);
            }));
            body.addView(regRow);
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.keepAwakePatched()) {
            Switch awake = new Switch(this);
            awake.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_KEEP_AWAKE, false));
            body.addView(toggleRow(t("Giữ màn hình luôn sáng", "Keep screen awake"),
                    t("Áp dụng FLAG_KEEP_SCREEN_ON ngay cả khi xem bản đồ ngoài chế độ dẫn đường", "Keeps display awake on MapsActivity even outside navigation"), awake));
            awake.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_KEEP_AWAKE, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.disableHapticsPatched()) {
            Switch noHaptics = new Switch(this);
            noHaptics.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_DISABLE_HAPTICS, false));
            body.addView(toggleRow(t("Tắt rung phản hồi", "Disable haptics"),
                    t("Tắt rung khi nhấn chạm bản đồ và các nút điều khiển", "Suppresses UI haptic feedback vibrations inside Maps"), noHaptics));
            noHaptics.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_DISABLE_HAPTICS, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.liveHudPatched()) {
            Switch hud = new Switch(this);
            hud.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_LIVE_HUD, false));
            body.addView(toggleRow(t("HUD tốc độ, la bàn & tọa độ GPS nổi", "Live GPS HUD (Speed, Compass & Coords)"),
                    t("Hiển thị tốc độ GPS, hướng la bàn, độ cao; kéo thả được & chạm 1 lần để sao chép tọa độ sạch", "Draggable speed/compass/altitude pill on the map; tap to copy clean coordinates or OSM/Maps links"), hud));
            hud.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_LIVE_HUD, on));

            Switch imp = new Switch(this);
            imp.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_HUD_IMPERIAL, false));
            body.addView(toggleRow(t("Đơn vị HUD dùng mph (dặm/giờ)", "Live GPS HUD uses mph"),
                    t("Tắt = km/h, Bật = mph", "Off = km/h, On = mph"), imp));
            imp.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_HUD_IMPERIAL, on));
        }
    }

    /** Navigation, HUD & Voice controls. */
    private void buildNavPage(LinearLayout body) {
        if (Shapes.navZoomPatched()) {
            Switch navz = new Switch(this);
            navz.setChecked(Shapes.navZoomEnabled(this));
            body.addView(toggleRow(t("Nút phóng to/thu nhỏ khi dẫn đường", "Zoom controls in navigation"),
                    t("Thêm nút +, − và đặt lại góc nhìn ngay khi đang dẫn đường", "Adds +, − and reset tiles during turn-by-turn navigation"), navz));
            navz.setOnCheckedChangeListener((CompoundButton b, boolean on) -> Shapes.setNavZoomEnabled(this, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.showNavIconsPatched()) {
            Switch navIcons = new Switch(this);
            navIcons.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_SHOW_NAV_ICONS, true));
            body.addView(toggleRow(t("Giữ toàn bộ biểu tượng & ghim khi dẫn đường", "Show all map icons while navigating"),
                    t("Hiển thị cây xăng, quán ăn, Nhà/Cơ quan và địa điểm đã lưu khi đang dẫn đường", "Keeps POI icons, Home, Work and saved places visible during turn-by-turn"), navIcons));
            navIcons.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_SHOW_NAV_ICONS, on);
                restartSoon(b);
            });
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.navatarAllModesPatched()) {
            Switch allModes = new Switch(this);
            allModes.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_NAVATAR_ALL_MODES, true));
            body.addView(toggleRow(t("Hiện xe 3D ở mọi chế độ di chuyển", "3D vehicle in all travel modes"),
                    t("Dùng xe 3D ngay cả khi đi xe máy, xe đạp, đi bộ, taxi hoặc phương tiện công cộng", "Shows your 3D vehicle while navigating on foot, bike, two-wheeler, taxi, or transit"), allModes));
            allModes.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_NAVATAR_ALL_MODES, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.reviewCountsPatched()) {
            Switch revCounts = new Switch(this);
            revCounts.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_REVIEW_COUNTS, true));
            body.addView(toggleRow(t("Hiện số lượng đánh giá khi tìm đường", "Review counts in navigation search"),
                    t("Hiển thị số lượt đánh giá cạnh số sao trong kết quả tìm dọc tuyến", "Shows review counts next to star ratings on navigation search results"), revCounts));
            revCounts.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_REVIEW_COUNTS, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.pipPatched()) {
            Switch pip = new Switch(this);
            pip.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_PIP_ENABLED, true));
            body.addView(toggleRow(t("Cửa sổ Hình trong hình (Picture-in-Picture)", "Picture-in-picture mode"),
                    t("Tắt để không thu nhỏ cửa sổ dẫn đường khi thoát ra màn hình chính", "Turn off so navigation does not open a floating PiP window when leaving Maps"), pip));
            pip.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_PIP_ENABLED, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.noLiveUpdatePatched()) {
            Switch noLive = new Switch(this);
            noLive.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_NO_LIVE_UPDATE, false));
            body.addView(toggleRow(t("Tắt thông báo Live Update (Android 15/16)", "Disable Live Update notification"),
                    t("Dùng thông báo dẫn đường chuẩn thay cho thanh Live Update nổi", "Stops Maps requesting promoted Live Update notifications"), noLive));
            noLive.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_NO_LIVE_UPDATE, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.elevateNavButtonsPatched()) {
            Switch elev = new Switch(this);
            elev.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_ELEVATE_NAV_BUTTONS, true));
            body.addView(toggleRow(t("Nâng cụm nút điều hướng bên phải", "Elevate right navigation buttons"),
                    t("Nâng nút Tìm kiếm, Âm thanh, Báo cáo, Nhạc cao hơn trình phát nhạc", "Lifts Search/Sound/Report/Media FABs above the media player in portrait mode"), elev));
            elev.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_ELEVATE_NAV_BUTTONS, on));

            final int[] dpChoices = {120, 145, 165, 190, 220};
            final String[] dpLabels = {"120 dp", "145 dp", "165 dp (Default)", "190 dp", "220 dp"};
            int curDp = app.zaxor.extension.maps.ZaxorMapsPrefs.ELEVATE_NAV_DP;
            int idx = 2;
            for (int i = 0; i < dpChoices.length; i++) if (dpChoices[i] == curDp) idx = i;
            LinearLayout dpRow = rowBase(t("Độ cao nâng nút phải", "Right button elevation height"), curDp + " dp");
            TextView dpSub = (TextView) ((LinearLayout) dpRow.getChildAt(0)).getChildAt(1);
            final int initDpIdx = idx;
            dpRow.setOnClickListener(v -> choose(t("Chọn độ cao (dp)", "Select elevation (dp)"), dpLabels, initDpIdx, which -> {
                app.zaxor.extension.maps.ZaxorMapsPrefs.setInt(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_ELEVATE_NAV_DP, dpChoices[which]);
                dpSub.setText(dpChoices[which] + " dp");
            }));
            body.addView(dpRow);
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.systemVoicePatched()) {
            Switch sysVoice = new Switch(this);
            sysVoice.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_SYSTEM_VOICE, false));
            body.addView(toggleRow(t("Dùng giọng đọc TTS mặc định của hệ thống", "Use system TTS voice for navigation"),
                    t("Đọc chỉ đường bằng bộ tổng hợp giọng nói cài trong Android (VD: DriveDeck, Samsung, Sherpa-ONNX)", "Speaks turn-by-turn directions with Android's selected TTS engine"), sysVoice));
            sysVoice.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_SYSTEM_VOICE, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.elevenLabsPatched()) {
            LinearLayout elRow = rowBase(t("Giọng nói AI ElevenLabs", "ElevenLabs AI voice"),
                    app.waze.elevenlabs.extension.MapsBridge.settingsSummary(this));
            elRow.setOnClickListener(v -> {
                try {
                    startActivity(new android.content.Intent(this, app.waze.elevenlabs.extension.ElevenLabsActivity.class));
                } catch (Throwable err) {
                    Toast.makeText(this, "ElevenLabs settings unavailable", Toast.LENGTH_SHORT).show();
                }
            });
            body.addView(elRow);
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.bydBatteryPatched()) {
            Switch byd = new Switch(this);
            byd.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_BYD_BATTERY_CARD, true));
            body.addView(toggleRow(t("Hiện pin & tầm chạy BYD trên thẻ dẫn đường", "BYD battery & range in navigation card"),
                    t("Đọc dữ liệu từ byd-open-remote nếu có cài đặt", "Appends EV SoC and remaining range from byd-open-remote when installed"), byd));
            byd.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_BYD_BATTERY_CARD, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.ttsEnhancePatched()) {
            Switch ttsEnh = new Switch(this);
            ttsEnh.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_TTS_ENHANCEMENT, true));
            body.addView(toggleRow(t("Khởi động sẵn & ưu tiên đọc tên đường TTS", "TTS warmup & prefer synthesized speech"),
                    t("Nạp sẵn bộ đọc giọng nói khi mở Maps và ưu tiên đọc đủ tên đường thay vì âm thanh mẫu",
                            "Pre-binds TTS on launch to avoid dropped first prompts and prefers full spoken street names"), ttsEnh));
            ttsEnh.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_TTS_ENHANCEMENT, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.navAudioRoutingPatched()) {
            final String[] chLabels = {
                    t("Tự động (Kênh 14 xe BYD / Mặc định)", "Auto (BYD Navi 14 / Stock)"),
                    t("Kênh Báo thức (tách riêng âm lượng nhạc)", "Alarm channel (separate from music)"),
                    t("Kênh Thông báo", "Notification channel"),
                    t("Kênh Cuộc gọi (Bluetooth HFP)", "Voice call channel (Bluetooth HFP)"),
                    t("Mặc định của Maps (Stock)", "Maps stock stream")
            };
            int curCh = app.zaxor.extension.maps.MapsAudioRouting.clampChannel(
                    app.zaxor.extension.maps.ZaxorMapsPrefs.getInt(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_NAV_AUDIO_CHANNEL, 0));
            LinearLayout chRow = rowBase(t("Kênh âm thanh giọng nói điều hướng", "Navigation audio channel"), chLabels[curCh]);
            TextView chSub = (TextView) ((LinearLayout) chRow.getChildAt(0)).getChildAt(1);
            chRow.setOnClickListener(v -> {
                int now = app.zaxor.extension.maps.MapsAudioRouting.clampChannel(
                        app.zaxor.extension.maps.ZaxorMapsPrefs.getInt(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_NAV_AUDIO_CHANNEL, 0));
                choose(t("Chọn kênh âm thanh chỉ đường", "Choose navigation audio channel"), chLabels, now, which -> {
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setInt(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_NAV_AUDIO_CHANNEL, which);
                    chSub.setText(chLabels[which]);
                });
            });
            body.addView(chRow);
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.evBatteryIconPatched()) {
            Switch evPill = new Switch(this);
            evPill.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_EV_BATTERY_ICON, true));
            body.addView(toggleRow(t("Biểu tượng pin EV kèm phần trăm màu", "EV arrival battery percentage pill"),
                    t("Vẽ viên pin ngang tô màu xanh/vàng/đỏ chứa % pin dự kiến khi đến nơi (xe điện EV)",
                            "Draws a color-coded horizontal battery pill with arrival percentage inside for EV routes"), evPill));
            evPill.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_EV_BATTERY_ICON, on));
        }
    }

    /** Backup, Language, Reset & Live Diagnostics. */
    private void buildToolsPage(LinearLayout body) {
        final String[] langCodes = {app.zaxor.extension.maps.MapsI18n.LANG_AUTO, app.zaxor.extension.maps.MapsI18n.LANG_VI, app.zaxor.extension.maps.MapsI18n.LANG_EN};
        final String[] langLabels = {t("Tự động theo hệ thống", "Auto (Follow system)"), "Tiếng Việt", "English"};
        String curLang = app.zaxor.extension.maps.MapsI18n.getLanguageMode(this);
        int curLangIdx = 0;
        for (int i = 0; i < langCodes.length; i++) if (langCodes[i].equals(curLang)) curLangIdx = i;
        final int initLang = curLangIdx;
        LinearLayout langRow = rowBase(t("Ngôn ngữ giao diện Zaxor", "Zaxor UI language"), langLabels[curLangIdx]);
        langRow.setOnClickListener(v -> choose(t("Chọn ngôn ngữ", "Choose language"), langLabels, initLang, which -> {
            app.zaxor.extension.maps.MapsI18n.setLanguageMode(this, langCodes[which]);
            recreate();
        }));
        body.addView(langRow);

        LinearLayout exportRow = rowBase(t("Sao lưu cài đặt (JSON)", "Export settings (JSON)"),
                t("Sao chép toàn bộ công tắc vào bộ nhớ tạm (tự lọc bỏ khóa API nhạy cảm)", "Copies all non-sensitive toggles to clipboard (excludes API keys)"));
        exportRow.setOnClickListener(v -> app.zaxor.extension.maps.ZaxorDiagnosticsDialog.exportSettings(this));
        body.addView(exportRow);

        LinearLayout importRow = rowBase(t("Khôi phục cài đặt (JSON)", "Import settings (JSON)"),
                t("Dán chuỗi JSON đã sao lưu để khôi phục nhanh", "Paste previously exported JSON to restore settings"));
        importRow.setOnClickListener(v -> app.zaxor.extension.maps.ZaxorDiagnosticsDialog.showImportDialog(this, this::recreate));
        body.addView(importRow);

        LinearLayout resetRow = rowBase(t("Đặt lại mặc định an toàn", "Reset all settings to defaults"),
                t("Khôi phục mọi công tắc về trạng thái chuẩn ban đầu", "Restores all Zaxor & Customization switches to safe defaults"));
        resetRow.setOnClickListener(v -> app.zaxor.extension.maps.ZaxorDiagnosticsDialog.confirmReset(this, () -> restartSoon(resetRow)));
        body.addView(resetRow);

        LinearLayout diagRow = rowBase(t("Chẩn đoán & trạng thái bản vá", "Diagnostics & active patch inspector"),
                t("Xem danh sách module đang chạy và số lần kích hoạt hook thực tế", "Inspect active patches and live runtime hook hit counters"));
        diagRow.setOnClickListener(v -> app.zaxor.extension.maps.ZaxorDiagnosticsDialog.showDiagnostics(this));
        body.addView(diagRow);
    }

    /** Hide Telemetry: what Maps shows that it should not. */
    private void buildHidePage(LinearLayout body) {
        if (Shapes.hideAdsPatched()) {
            Switch ads = new Switch(this);
            ads.setChecked(Shapes.hideAdsEnabled(this));
            body.addView(toggleRow("Hide sponsored content", "Removes promoted pins & sponsored search results", ads));
            ads.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setHideAdsEnabled(this, on);
                restartSoon(b);
            });
        }

        if (Shapes.hideExplorePatched()) {
            Switch explore = new Switch(this);
            explore.setChecked(Shapes.hideExploreEnabled(this));
            body.addView(toggleRow("Hide explore sheet", null, explore));
            explore.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setHideExploreEnabled(this, on);
                restartSoon(b);
            });
        }

        if (Shapes.hideTabsPatched()) {
            Switch tabs = new Switch(this);
            tabs.setChecked(Shapes.hideTabsEnabled(this));
            body.addView(toggleRow("Hide bottom tabs", null, tabs));
            tabs.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                Shapes.setHideTabsEnabled(this, on);
                restartSoon(b);
            });
        }

        if (Shapes.hideDirectoryPatched()) {
            Switch directory = new Switch(this);
            directory.setChecked(Shapes.hideDirectoryEnabled(this));
            body.addView(toggleRow("Hide suggestions", null, directory));
            // read each time a place sheet opens, so no restart
            directory.setOnCheckedChangeListener((CompoundButton b, boolean on) -> Shapes.setHideDirectoryEnabled(this, on));
        }

        if (Shapes.hideAiPatched()) {
            Switch ai = new Switch(this);
            ai.setChecked(Shapes.hideAiEnabled(this));
            body.addView(toggleRow(t("Ẩn tóm tắt Gemini AI", "Hide AI"), null, ai));
            // read each time a place sheet opens, so no restart
            ai.setOnCheckedChangeListener((CompoundButton b, boolean on) -> Shapes.setHideAiEnabled(this, on));
        }

        if (Shapes.screenshotSharePatched()) {
            Switch ss = new Switch(this);
            ss.setChecked(Shapes.hideScreenshotShareEnabled(this));
            body.addView(toggleRow(t("Chặn popup chia sẻ khi chụp màn hình", "Hide screenshot share sheet"),
                    t("Khôi phục nút chụp cuộn màn hình trên Android 14+", "Stops Maps hijacking screenshots with its share popup"), ss));
            ss.setOnCheckedChangeListener((CompoundButton b, boolean on) -> Shapes.setHideScreenshotShareEnabled(this, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.cleanSharePatched()) {
            Switch clean = new Switch(this);
            clean.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_CLEAN_SHARE, true));
            body.addView(toggleRow(t("Làm sạch liên kết chia sẻ", "Clean share links"),
                    t("Tự cắt tham số theo dõi g_st, entry, utm_* khỏi link chia sẻ Maps", "Strips tracking parameters (g_st, entry, utm_*) from shared Maps URLs"), clean));
            clean.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_CLEAN_SHARE, on));
        }
    }

    /** Offline, Saved & Network. */
    private void buildMiscPage(LinearLayout body) {
        if (Shapes.betterOfflinePatched()) {
            Switch offline = new Switch(this);
            offline.setChecked(Shapes.betterOfflineEnabled(this));
            body.addView(toggleRow(t("Bản đồ ngoại tuyến mở rộng", "Better offline maps"),
                    t("Gỡ giới hạn vùng tải offline, kéo cạnh thay đổi kích thước & chia nhỏ vùng lớn", "Removes size cap, resizable box, auto-splits large offline regions"), offline));
            offline.setOnCheckedChangeListener((CompoundButton b, boolean on) -> Shapes.setBetterOfflineEnabled(this, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.homeWorkChipsPatched()) {
            Switch hw = new Switch(this);
            hw.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_HOME_WORK_CHIPS, true));
            body.addView(toggleRow(t("Lối tắt Nhà & Cơ quan", "Home and Work shortcuts"),
                    t("Thêm nút chọn nhanh Nhà/Cơ quan cục bộ ngay cạnh thanh danh mục", "Adds Home and Work quick chips beside Maps' category carousel"), hw));
            hw.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_HOME_WORK_CHIPS, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.labelSuggestionsPatched()) {
            Switch ls = new Switch(this);
            ls.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_LABEL_SUGGESTIONS, true));
            body.addView(toggleRow(t("Gợi ý tìm kiếm nhãn cục bộ", "Label search suggestions"),
                    t("Hiển thị địa điểm đã lưu cục bộ ở đầu khung gợi ý tìm kiếm (100% offline)", "Shows local saved places and labels above Maps' search suggestions"), ls));
            ls.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_LABEL_SUGGESTIONS, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.shortLinkExpandPatched()) {
            Switch sl = new Switch(this);
            sl.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_SHORT_LINK_EXPAND, true));
            body.addView(toggleRow(t("Mở trực tiếp link rút gọn maps.app.goo.gl", "Expand maps.app.goo.gl short links"),
                    t("Giải mã trực tiếp qua HTTPS không cần Google Play Services / Firebase Dynamic Links",
                            "Resolves maps.app.goo.gl redirects over HTTPS directly without Play Services"), sl));
            sl.setOnCheckedChangeListener((CompoundButton b, boolean on) ->
                    app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_SHORT_LINK_EXPAND, on));
        }

        if (Shapes.locationSourcePatched()) {
            // OsmAnd-style single choice. Every source is always listed; the two Play services ones
            // are greyed out and unselectable while they cannot answer. com.google.android.gms is
            // Google's or original microG; app.revanced.android.gms is microG-RE (issue #76).
            final String[] sources = {Shapes.SOURCE_ANDROID, Shapes.SOURCE_GOOGLE, Shapes.SOURCE_MICROG};
            final String[] options = {"Android location API", "Google Play Services or microG", "microG-RE"};
            final boolean[] usable = new boolean[sources.length];
            for (int i = 0; i < sources.length; i++) usable[i] = Shapes.locationSourceUsable(this, sources[i]);
            final int inUse = java.util.Arrays.asList(sources).indexOf(Shapes.locationSourceInUse(this));
            View locRow = row("Location source", options[inUse]);
            locRow.setOnClickListener(v -> {
                ChoiceAdapter adapter = new ChoiceAdapter(this, options, usable, text(), dark ? 0xFF6B6B6B : 0xFFB0B0B0);
                new AlertDialog.Builder(this, dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)
                        .setTitle("Location source")
                        .setSingleChoiceItems(adapter, inUse, (d, which) -> {
                            d.dismiss();
                            if (which == inUse) return;
                            Shapes.setLocationSource(this, sources[which]);
                            restartSoon(v);
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
            body.addView(locRow);
        }

        if (Shapes.proxyPatched()) {
            // its own screen (Enable / Host / Port), like OsmAnd's
            LinearLayout proxyRow = rowBase("Proxy", proxySummary());
            proxySub = (TextView) ((LinearLayout) proxyRow.getChildAt(0)).getChildAt(1);
            proxyRow.setOnClickListener(v -> startActivity(Screens.intent(this, ProxyActivity.class)));
            body.addView(proxyRow);
        }

        if (Shapes.playingMediaPatched()) {
            // Notification access is granted in Android's settings; the row says whether it is.
            boolean declared = Screens.declared(this, MediaListener.class);
            LinearLayout mediaRow = rowBase("Follow playing media", playingMediaSummary(declared));
            playingMediaSub = (TextView) ((LinearLayout) mediaRow.getChildAt(0)).getChildAt(1);
            if (declared) mediaRow.setOnClickListener(v -> openNotificationAccess());
            body.addView(mediaRow);
        }
    }

    /** Waze & external data source, opened from its own account sheet row: the speeding chime, speed cameras and Waze's alerts. */
    private void buildWazePage(LinearLayout body) {
        if (Shapes.speedingChimePatched()) {
            LinearLayout chimeRow = rowBase("Speeding chime", CHIME_LABELS[Shapes.speedingChime(this)]);
            TextView chimeSub = (TextView) ((LinearLayout) chimeRow.getChildAt(0)).getChildAt(1);
            chimeRow.setOnClickListener(v -> choose("Speeding chime", CHIME_LABELS, Shapes.speedingChime(this), which -> {
                // read on every speedometer change, so no restart
                Shapes.setSpeedingChime(this, which);
                chimeSub.setText(CHIME_LABELS[which]);
            }));
            body.addView(chimeRow);
        }

        if (Shapes.speedCamerasPatched()) {
            Switch cams = new Switch(this);
            cams.setChecked(SpeedCameras.enabled(this));
            body.addView(toggleRow("Speed cameras", "Alerts for cameras ahead. Downloads the cameras near you from OpenStreetMap", cams));
            Switch camsMap = new Switch(this);
            camsMap.setChecked(SpeedCameras.onMap(this));
            camsMap.setEnabled(cams.isChecked());
            body.addView(toggleRow("Speed cameras on the map", null, camsMap));
            if (Shapes.flockCamerasPatched()) {
                Switch flock = new Switch(this);
                flock.setChecked(SpeedCameras.flockEnabled(this));
                body.addView(toggleRow("Flock cameras", "Flock and other license plate readers, as DeFlock maps them. "
                        + "Downloads the ones near you from OpenStreetMap", flock));
                Switch flockMap = new Switch(this);
                flockMap.setChecked(SpeedCameras.flockOnMap(this));
                flockMap.setEnabled(flock.isChecked());
                body.addView(toggleRow("Flock cameras on the map", null, flockMap));
                Switch flockAlert = new Switch(this);
                flockAlert.setChecked(SpeedCameras.flockAlert(this));
                flockAlert.setEnabled(flock.isChecked());
                body.addView(toggleRow("Chime for a Flock camera ahead", null, flockAlert));
                // all read live, so no restart
                flock.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                    SpeedCameras.setFlockEnabled(this, on);
                    flockMap.setEnabled(on);
                    flockAlert.setEnabled(on);
                });
                if (Shapes.flockAvoidPatched()) {
                    Switch avoid = new Switch(this);
                    avoid.setChecked(SpeedCameras.flockAvoid(this));
                    avoid.setEnabled(flock.isChecked());
                    body.addView(toggleRow("Avoid Flock cameras", "Steers driving directions around them. The way around "
                            + "is worked out with BRouter, which gets your route's start and end", avoid));
                    flock.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                        SpeedCameras.setFlockEnabled(this, on);
                        flockMap.setEnabled(on);
                        flockAlert.setEnabled(on);
                        avoid.setEnabled(on);
                    });
                    // read live, so no restart
                    avoid.setOnCheckedChangeListener((CompoundButton b, boolean on) -> SpeedCameras.setFlockAvoid(this, on));
                }
                flockMap.setOnCheckedChangeListener((CompoundButton b, boolean on) -> SpeedCameras.setFlockOnMap(this, on));
                flockAlert.setOnCheckedChangeListener((CompoundButton b, boolean on) -> SpeedCameras.setFlockAlert(this, on));
            }
            // How much of the map around you is downloaded and drawn; read live, so no restart.
            LinearLayout areaRow = rowBase("Camera download area", SpeedCameras.AREA_LABELS[SpeedCameras.area(this)]);
            TextView areaSub = (TextView) ((LinearLayout) areaRow.getChildAt(0)).getChildAt(1);
            areaRow.setOnClickListener(v -> choose("Camera download area", SpeedCameras.AREA_LABELS, SpeedCameras.area(this), which -> {
                SpeedCameras.setArea(this, which);
                areaSub.setText(SpeedCameras.AREA_LABELS[which]);
            }));
            body.addView(areaRow);
            // What the downloads are doing now -- how many cameras, or what they wait for; tap to try again.
            LinearLayout camsNow = rowBase("Cameras now", cameraStatus());
            TextView camsNowSub = (TextView) ((LinearLayout) camsNow.getChildAt(0)).getChildAt(1);
            camsNow.setOnClickListener(v -> {
                SpeedCameras.retryNow();
                camsNowSub.setText(cameraStatus());
            });
            body.addView(camsNow);
            live(() -> camsNowSub.setText(cameraStatus()));
            // both read live, so no restart
            cams.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                SpeedCameras.setEnabled(this, on);
                camsMap.setEnabled(on);
            });
            camsMap.setOnCheckedChangeListener((CompoundButton b, boolean on) -> SpeedCameras.setOnMap(this, on));
        }

        if (app.zaxor.extension.maps.ZaxorMapsPrefs.blitzerMobilePatched()) {
            Switch blitz = new Switch(this);
            blitz.setChecked(app.zaxor.extension.maps.ZaxorMapsPrefs.getBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_BLITZER_MOBILE, false));
            body.addView(toggleRow(t("Bẫy tốc độ lưu động trực tiếp (Blitzer.de)", "Live mobile speed traps (Blitzer.de)"),
                    t("Tải điểm bắn tốc độ lưu động & rơ-moóc đo tốc độ theo thời gian thực lên bản đồ", "Fetches live community-reported mobile traps via Blitzer.de/Atudo API onto the map"), blitz));
            blitz.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
                app.zaxor.extension.maps.ZaxorMapsPrefs.setBool(this, app.zaxor.extension.maps.ZaxorMapsPrefs.KEY_BLITZER_MOBILE, on);
                SpeedCameras.refresh(this);
                SavedOnMap.refresh();
            });
        }

        if (Shapes.wazeAlertsPatched()) {
            buildExternalDataControls(body);
        }
    }

    private void buildNativeWarningControls(LinearLayout body) {
        String selected=ExternalTelemetry.source(this);
        if(!nl.johninnl.navigation.alerts.WarningProviders.supported(selected))return;
        String provider=nl.johninnl.navigation.alerts.WarningProviders.displayName(selected);
        nl.johninnl.navigation.alerts.WarningPreferences nativeChoices=ExternalTelemetry.warningPreferences(this,selected);
            LinearLayout outputRow=rowBase(provider+" warning audio",nativeChoices.summary(false));
            TextView outputSub=(TextView)((LinearLayout)outputRow.getChildAt(0)).getChildAt(1);
            outputRow.setOnClickListener(v->choose(provider+" warning audio",new String[]{"Voice","Tone","Silent"},nativeChoices.mode().ordinal(),which->{nativeChoices.mode(nl.johninnl.navigation.alerts.WarningAudioOwner.Mode.values()[which]);ExternalTelemetry.warningChoicesChanged();outputSub.setText(nativeChoices.summary(false));}));
            body.addView(outputRow);
            LinearLayout audioTypes=rowBase(provider+" warning categories","Choose audible warnings independently of map pins");
            audioTypes.setOnClickListener(v->chooseMany(provider+" warning categories",nl.johninnl.navigation.alerts.WarningPreferences.LABELS,nativeChoices.categories(),mask->{nativeChoices.categories(mask);ExternalTelemetry.warningChoicesChanged();}));
            body.addView(audioTypes);
            LinearLayout previewRow=rowBase("Parked audio preview","Play a labelled synthetic example using your current output and native mute settings");
            previewRow.setOnClickListener(v->ExternalTelemetry.previewWarning(this));body.addView(previewRow);
            LinearLayout recoveryRow=rowBase("Recover warning audio while parked","Open "+provider+"'s confirmation after stopping the previous receiver and speech engine");
            recoveryRow.setOnClickListener(v->ExternalTelemetry.recoverWarningAudio(this));body.addView(recoveryRow);
            if(nl.johninnl.navigation.alerts.WarningProviders.WAZE.equals(selected))body.addView(rowBase("Managed Waze output","Managed Waze alerts use these Maps audio choices. Waze's local camera-sound and below-limit settings apply only to Waze's own playback."));
    }

    /** Source controls are shared by the patched page and its rendered UI regression check. */
    void buildExternalDataControls(LinearLayout body) {
            LinearLayout nativeControls=new LinearLayout(this);nativeControls.setOrientation(LinearLayout.VERTICAL);
            LinearLayout sourceRow=rowBase("Navigation data source", ExternalTelemetry.LABELS[ExternalTelemetry.sourceIndex(this)]);
            TextView sourceSub=(TextView)((LinearLayout)sourceRow.getChildAt(0)).getChildAt(1);
            sourceRow.setOnClickListener(v->choose("Navigation data source",ExternalTelemetry.LABELS,ExternalTelemetry.sourceIndex(this),which->{ExternalTelemetry.select(this,ExternalTelemetry.SOURCES[which]);sourceSub.setText(ExternalTelemetry.LABELS[which]);nativeControls.removeAllViews();buildNativeWarningControls(nativeControls);}));
            body.addView(sourceRow);
            LinearLayout current=rowBase(getResources().getConfiguration().getLocales().get(0).getLanguage().equals("nl")?"Verbindingsstatus":"Connection status",ExternalTelemetry.status());
            TextView currentSub=(TextView)((LinearLayout)current.getChildAt(0)).getChildAt(1);
            current.setOnClickListener(v->WazeAlerts.ask());body.addView(current);
            live(()->currentSub.setText(ExternalTelemetry.status()));
            boolean dutch=getResources().getConfiguration().getLocales().get(0).getLanguage().equals("nl");
            LinearLayout location=rowBase(nl.johninnl.navigation.startup.ProviderSettings.locationTitle(dutch),"");
            TextView locationSub=(TextView)((LinearLayout)location.getChildAt(0)).getChildAt(1);
            Runnable updateLocation=()->{
                String selected=ExternalTelemetry.source(this);
                boolean supported=nl.johninnl.navigation.alerts.WarningProviders.supported(selected);
                location.setVisibility(supported?View.VISIBLE:View.GONE);
                if(supported)locationSub.setText(nl.johninnl.navigation.startup.ProviderSettings.locationHelp(nl.johninnl.navigation.alerts.WarningProviders.displayName(selected),dutch));
            };
            location.setOnClickListener(v->{
                if(!nl.johninnl.navigation.startup.ProviderSettings.openLocation(this,ExternalTelemetry.source(this)))
                    android.widget.Toast.makeText(this,dutch?"Kan de Android-appinstellingen niet openen":"Cannot open Android app settings",android.widget.Toast.LENGTH_LONG).show();
            });
            updateLocation.run();body.addView(location);live(updateLocation);
            body.addView(rowBase("Automatic provider startup", "De-Waze and Flitsmeister start silently and recover while this map is in use. Repatch both apps, complete provider setup and grant location access once. The older Waze bridge still needs Waze opened manually."));
            buildNativeWarningControls(nativeControls);body.addView(nativeControls);
            LinearLayout kindsRow = rowBase("Legacy map-pin and alert types", WazeAlerts.kindsSummary(this));
            TextView kindsSub = (TextView) ((LinearLayout) kindsRow.getChildAt(0)).getChildAt(1);
            kindsRow.setOnClickListener(v -> chooseMany("Road alert types", WazeAlerts.KIND_LABELS, WazeAlerts.kinds(this), mask -> {
                WazeAlerts.setKinds(this, mask); kindsSub.setText(WazeAlerts.kindsSummary(this));
            }));
            body.addView(kindsRow);
            Switch pins=new Switch(this);pins.setChecked(WazeAlerts.onMap(this));
            body.addView(toggleRow("Road alerts on the map", "Camera locations and road alerts at the positions supplied by the selected provider",pins));
            pins.setOnCheckedChangeListener((b,on)->WazeAlerts.setOnMap(this,on));
            Switch chime=new Switch(this);chime.setChecked(WazeAlerts.chime(this));
            body.addView(toggleRow("Chime for a road alert ahead", "Uses a reported approach distance, or an estimated position and heading check",chime));
            chime.setOnCheckedChangeListener((b,on)->WazeAlerts.setChime(this,on));
            Switch compact=new Switch(this);compact.setChecked(ExternalTelemetry.widgetEnabled(this));
            body.addView(toggleRow("Provider speed and average-speed control", "Use De-Waze or Flitsmeister values in Maps’ speed display; show observed average, progress and remaining distance separately. Maps supplies missing values",compact));
            compact.setOnCheckedChangeListener((b,on)->ExternalTelemetry.setWidget(this,on));


    }

    /** "Speed cameras: 42 cameras around you", and Flock cameras' line below it when that patch is in. */
    private String cameraStatus() {
        String out = "Speed cameras: " + SpeedCameras.status(false);
        if (Shapes.flockCamerasPatched()) out += "\nFlock cameras: " + SpeedCameras.status(true);
        if (app.zaxor.extension.maps.ZaxorMapsPrefs.blitzerMobilePatched()
                && app.zaxor.extension.maps.ZaxorMapsPrefs.BLITZER_MOBILE) {
            out += "\nBlitzer.de mobile traps: " + app.zaxor.extension.maps.BlitzerMobileCameras.cachedCount();
        }
        return out;
    }

    /** Runs [update] every second while this screen is open. */
    private void live(Runnable update) {
        Handler h = new Handler(Looper.getMainLooper());
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isFinishing() || isDestroyed()) return;
                try {
                    update.run();
                } catch (Throwable t) {
                    android.util.Log.w("UA", "customization status", t);
                }
                h.postDelayed(this, 1000L);
            }
        }, 1000L);
    }

    /** SpeedAlerts' choices, in order. */
    private static final String[] CHIME_LABELS = {"Off", "Past the speed limit", "When the speedometer turns red", "10 mph or 20 km/h over the limit"};
    private static final String[] IDLE_LABELS = {"Off", "After 15 seconds", "After 30 seconds", "After 1 minute", "After 2 minutes"};
    private static final String[] LOW_FPS_LABELS = {"Off", "While navigating", "Everywhere"};

    private static String idleSummary(int seconds) {
        for (int i = 0; i < PowerSaving.IDLE_CHOICES.length; i++) {
            if (PowerSaving.IDLE_CHOICES[i] == seconds) return IDLE_LABELS[i];
        }
        return seconds > 0 ? "After " + seconds + " seconds" : "Off";
    }

    private static String lowFpsSummary(int mode) {
        if (mode <= 0 || mode >= LOW_FPS_LABELS.length) return "Off";
        return LOW_FPS_LABELS[mode] + ": 15 fps and 30 Hz, as on the power saving screen";
    }

    /** Power Saving Options: Power saving mode itself, then the options around it. */
    private void buildPowerPage(LinearLayout body) {
        Switch power = new Switch(this);
        power.setChecked(PowerSaving.allPhones(this));
        body.addView(toggleRow("Power saving mode", "Enables the power saving mode from pixels for all devices", power));
        power.setOnCheckedChangeListener((CompoundButton b, boolean on) -> {
            PowerSaving.setAllPhones(this, on);
            // Maps asks whether to offer the feature when it starts
            restartSoon(b);
        });

        Switch unlocked = new Switch(this);
        unlocked.setChecked(PowerSaving.unlocked(this));
        body.addView(toggleRow("Open without locking", "A button in navigation opens the power saving screen", unlocked));
        // no restart: the navigation ticker adds and removes the button live
        unlocked.setOnCheckedChangeListener((CompoundButton b, boolean on) -> PowerSaving.setUnlocked(this, on));

        LinearLayout idleRow = rowBase("Auto-switch when idle", idleSummary(PowerSaving.idleSeconds(this)));
        TextView idleSub = (TextView) ((LinearLayout) idleRow.getChildAt(0)).getChildAt(1);
        idleRow.setOnClickListener(v -> {
            int current = 0;
            for (int i = 0; i < PowerSaving.IDLE_CHOICES.length; i++) {
                if (PowerSaving.IDLE_CHOICES[i] == PowerSaving.idleSeconds(this)) current = i;
            }
            choose("Auto-switch when idle", IDLE_LABELS, current, which -> {
                // read on every navigation tick, so no restart
                PowerSaving.setIdleSeconds(this, PowerSaving.IDLE_CHOICES[which]);
                idleSub.setText(IDLE_LABELS[which]);
            });
        });
        body.addView(idleRow);

        Switch speedo = new Switch(this);
        speedo.setChecked(PowerSaving.speedometer(this));
        body.addView(toggleRow("Speedometer", "Your speed and the speed limit on the power saving screen", speedo));
        // read each time the power saving screen opens, so no restart
        speedo.setOnCheckedChangeListener((CompoundButton b, boolean on) -> PowerSaving.setSpeedometer(this, on));

        LinearLayout fpsRow = rowBase("Lower frame rate", lowFpsSummary(PowerSaving.lowFps(this)));
        fpsRow.setOnClickListener(v -> choose("Lower frame rate", LOW_FPS_LABELS, PowerSaving.lowFps(this), which -> {
            if (which == PowerSaving.lowFps(this)) return;
            PowerSaving.setLowFps(this, which);
            // the window's rate is set when Maps starts
            restartSoon(v);
        }));
        body.addView(fpsRow);

        LinearLayout themeRow = rowBase("Power saving theme", themeSummary(PowerSaving.theme(this)));
        themeRow.setOnClickListener(v -> choose("Power saving theme", THEME_LABELS, PowerSaving.theme(this), which -> {
            if (which == PowerSaving.theme(this)) return;
            PowerSaving.setTheme(this, which);
            // the map picks its style when it is built
            restartSoon(v);
        }));
        body.addView(themeRow);
    }

    private static final String[] THEME_LABELS = {"Off", "While navigating", "Everywhere"};

    private static String themeSummary(int mode) {
        if (mode == PowerSaving.THEME_NAV) return "While navigating: the power saving screen's black map";
        if (mode == PowerSaving.THEME_ALL) return "Everywhere: the power saving screen's black map, roads only, no place names";
        return "Off";
    }

    private interface Choice { void chosen(int which); }

    /** A single-choice dialog in Maps' theme, as the Location source row uses. */
    private void choose(String title, String[] labels, int checked, Choice then) {
        new AlertDialog.Builder(this, dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)
                .setTitle(title)
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    d.dismiss();
                    then.chosen(which);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private interface Mask { void chosen(int mask); }

    /** A tick-list dialog in Maps' theme: bit i of [mask] is [labels][i]; OK hands the new mask on. */
    private void chooseMany(String title, String[] labels, int mask, Mask then) {
        boolean[] checked = new boolean[labels.length];
        for (int i = 0; i < labels.length; i++) checked[i] = (mask & (1 << i)) != 0;
        new AlertDialog.Builder(this, dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert)
                .setTitle(title)
                .setMultiChoiceItems(labels, checked, (d, which, on) -> checked[which] = on)
                .setPositiveButton("OK", (d, w) -> {
                    int out = 0;
                    for (int i = 0; i < checked.length; i++) if (checked[i]) out |= 1 << i;
                    then.chosen(out);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** Single-choice list whose unavailable entries (a location source that cannot answer) are
     *  greyed out and unselectable. */
    private static final class ChoiceAdapter extends android.widget.ArrayAdapter<String> {
        private final boolean[] available; private final int on, off;
        ChoiceAdapter(android.content.Context c, String[] items, boolean[] available, int on, int off) {
            super(c, android.R.layout.simple_list_item_single_choice, items);
            this.available = available; this.on = on; this.off = off;
        }
        @Override public boolean isEnabled(int position) { return available[position]; }
        @Override public boolean areAllItemsEnabled() {
            for (boolean a : available) if (!a) return false;
            return true;
        }
        @Override public View getView(int position, View convertView, android.view.ViewGroup parent) {
            View row = super.getView(position, convertView, parent);
            boolean enabled = isEnabled(position);
            row.setEnabled(enabled);
            if (row instanceof TextView) ((TextView) row).setTextColor(enabled ? on : off);
            return row;
        }
    }

    private void restartSoon(View v) {
        Toast.makeText(this, "Restarting Maps to apply", Toast.LENGTH_SHORT).show();
        v.postDelayed(() -> Shapes.restart(this), 600);
    }

    /** [title 16 sp / summary 14 sp] -- the Settings row, text only. */
    private String playingMediaSummary(boolean declared) {
        if (!declared) return "Not on a root mount install";
        return PlayingMedia.allowed(this) ? "On" : "Needs notification access";
    }

    private void openNotificationAccess() {
        android.content.ComponentName listener = new android.content.ComponentName(this, MediaListener.class);
        try {
            startActivity(new android.content.Intent("android.settings.NOTIFICATION_LISTENER_DETAIL_SETTINGS")
                    .putExtra("android.provider.extra.NOTIFICATION_LISTENER_COMPONENT_NAME", listener.flattenToString()));
        } catch (Throwable t) {
            startActivity(new android.content.Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"));
        }
    }

    private LinearLayout rowBase(String label, String sub) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(20), dp(10), dp(20), dp(10));
        r.setMinimumHeight(dp(60));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(text());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        col.addView(tv);
        if (sub != null) {
            TextView s = new TextView(this);
            s.setText(sub);
            s.setTextColor(summary());
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            col.addView(s);
        }
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        return r;
    }

    private View row(String label, String sub) { return rowBase(label, sub); }

    private View toggleRow(String label, String sub, Switch sw) {
        LinearLayout r = rowBase(label, sub);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginStart(dp(12));
        r.addView(sw, lp);
        r.setOnClickListener(v -> { if (sw.isEnabled()) sw.toggle(); });
        return r;
    }

    private int dp(int v) { return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()); }

    /**
     * The account sheet's "Customization" row: opens this screen and leaves the sheet open
     * behind it (when Keep account sheet open is applied; otherwise the flag is unread).
     * The row builder hands over its Activity, because the sheet calls row listeners with
     * a null View.
     */
    public static final class Open implements View.OnClickListener {
        private final android.content.Context context;

        public Open(android.content.Context context) { this.context = context; }

        @Override
        public void onClick(View v) {
            Shapes.SKIP_DISMISS = true;
            context.startActivity(Screens.intent(context, CustomizationActivity.class));
        }
    }

    /** The Power Saving Options row on the account sheet: this screen's power page, the sheet left open behind it. */
    public static final class OpenPower implements View.OnClickListener {
        private final android.content.Context context;

        public OpenPower(android.content.Context context) { this.context = context; }

        @Override
        public void onClick(View v) {
            Shapes.SKIP_DISMISS = true;
            context.startActivity(Screens.intent(context, CustomizationActivity.class).putExtra(EXTRA_PAGE, PAGE_POWER));
        }
    }

    /** The Waze & external data source row on the account sheet: this screen's Waze page, the sheet left open behind it. */
    public static final class OpenWaze implements View.OnClickListener {
        private final android.content.Context context;

        public OpenWaze(android.content.Context context) { this.context = context; }

        @Override
        public void onClick(View v) {
            Shapes.SKIP_DISMISS = true;
            context.startActivity(Screens.intent(context, CustomizationActivity.class).putExtra(EXTRA_PAGE, PAGE_WAZE));
        }
    }

    /**
     * The Power Saving Options row's icon: Android's battery saver, a battery outline with a
     * plus, cut out of Maps' own solid battery (gs_battery_full_fill1) so it is tinted like the
     * sheet's other icons, in every theme.
     */
    public static android.graphics.drawable.Drawable powerRowIcon(android.graphics.drawable.Drawable battery) {
        return battery == null ? null : new BatterySaverIcon(battery);
    }

    /** [battery] seen through a stencil on Maps' 24 x 24 icon grid: its walls, and a plus inside. */
    static final class BatterySaverIcon extends android.graphics.drawable.DrawableWrapper {
        private final android.graphics.Path stencil = new android.graphics.Path(), scaled = new android.graphics.Path();
        private final android.graphics.Matrix matrix = new android.graphics.Matrix();

        BatterySaverIcon(android.graphics.drawable.Drawable battery) {
            super(battery);
            stencil.setFillType(android.graphics.Path.FillType.EVEN_ODD);
            stencil.addRect(-1, -1, 25, 25, android.graphics.Path.Direction.CW);
            // The battery's inside, as Maps' empty battery (gs_battery_0_bar) has it ...
            stencil.addRect(9, 6, 15, 20, android.graphics.Path.Direction.CW);
            // ... with a plus in its middle, clear of the walls.
            float cx = 12, cy = 13, a = 2.2f, t = 0.9f;
            stencil.moveTo(cx - t, cy - a);
            stencil.lineTo(cx + t, cy - a);
            stencil.lineTo(cx + t, cy - t);
            stencil.lineTo(cx + a, cy - t);
            stencil.lineTo(cx + a, cy + t);
            stencil.lineTo(cx + t, cy + t);
            stencil.lineTo(cx + t, cy + a);
            stencil.lineTo(cx - t, cy + a);
            stencil.lineTo(cx - t, cy + t);
            stencil.lineTo(cx - a, cy + t);
            stencil.lineTo(cx - a, cy - t);
            stencil.lineTo(cx - t, cy - t);
            stencil.close();
        }

        @Override
        public void draw(android.graphics.Canvas c) {
            android.graphics.Rect b = getBounds();
            if (b.isEmpty()) return;
            matrix.setScale(b.width() / 24f, b.height() / 24f);
            matrix.postTranslate(b.left, b.top);
            stencil.transform(matrix, scaled);
            int saved = c.save();
            c.clipPath(scaled);
            super.draw(c);
            c.restoreToCount(saved);
        }
    }
}
