// extensions/locket/src/main/java/app/zaxor/extension/locket/LocketHalfFrameDialog.java
// Java / Android API 26+ / Interactive Olympus Pen F 35mm Half-Frame Diptych Studio

package app.zaxor.extension.locket;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;

/**
 * Interactive Studio for Olympus Pen F 35mm Half-Frame Diptych photography: live 1:1 split film
 * preview, Arm 2-Shot Half-Frame live capture toggle, Swap Left↔Right, 3 film-strip styles
 * (Kodak Sprocket / Classic Black / Minimal White), 2-photo SAF picker, and 1080×1080 DCIM export.
 */
final class LocketHalfFrameDialog extends Dialog {

    private final Activity hostActivity;
    private final LocketTheme theme;
    private final Runnable onChanged;

    private String style;
    private boolean swapSides;
    private Bitmap sampleLeft;
    private Bitmap sampleRight;
    private Bitmap previewComposite;

    private ImageView previewView;
    private TextView armBtn;
    private TextView swapBtn;
    private final TextView[] styleBtns = new TextView[3];

    private static final String[] STYLES = {
            LocketHalfFrameEngine.STYLE_KODAK_SPROCKET,
            LocketHalfFrameEngine.STYLE_CLASSIC_BLACK,
            LocketHalfFrameEngine.STYLE_MINIMAL_WHITE,
    };

    LocketHalfFrameDialog(Activity activity, LocketTheme theme, Runnable onChanged) {
        super(activity, android.R.style.Theme_Translucent_NoTitleBar);
        this.hostActivity = activity;
        this.theme = theme;
        this.onChanged = onChanged;
        this.style = LocketHalfFrameEngine.normalizeStyle(
                LocketPatchesSettings.getOptionString(LocketPatchOption.HALF_FRAME_STYLE));
        this.swapSides = LocketPatchesSettings.getOptionBoolean(LocketPatchOption.HALF_FRAME_SWAP_SIDES);
        this.sampleLeft = buildSampleHalf(640, 0xFF1D3557, 0xFF457B9D, "17A • LEFT");
        this.sampleRight = buildSampleHalf(640, 0xFF6B2737, 0xFFE07A5F, "18A • RIGHT");
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setCanceledOnTouchOutside(true);
        buildUi();
        renderPreview();
    }

    @Override
    protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(Color.TRANSPARENT);
            window.setNavigationBarColor(LocketTheme.COLOR_SHEET_BG);
            if (Build.VERSION.SDK_INT >= 30) {
                window.setDecorFitsSystemWindows(false);
                WindowInsetsController ctrl = window.getInsetsController();
                if (ctrl != null) {
                    ctrl.setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
                }
            }
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (previewView != null) {
            previewView.setImageDrawable(null);
        }
        previewComposite = null;
        sampleLeft = null;
        sampleRight = null;
    }

    private void buildUi() {
        int accent = LocketAccentColorEngine.getActiveAccentArgb();

        FrameLayout backdrop = new FrameLayout(hostActivity);
        backdrop.setBackgroundColor(LocketTheme.COLOR_BACKDROP);
        backdrop.setOnClickListener(v -> dismiss());

        LinearLayout sheet = new LinearLayout(hostActivity);
        sheet.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable sheetBg = new GradientDrawable();
        sheetBg.setColor(LocketTheme.COLOR_SHEET_BG);
        float r = theme.dp(24);
        sheetBg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        sheet.setBackground(sheetBg);
        sheet.setOnClickListener(v -> {});
        backdrop.addView(sheet, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));

        View handle = new View(hostActivity);
        GradientDrawable hBg = new GradientDrawable();
        hBg.setColor(0x4DFFFFFF);
        hBg.setCornerRadius(theme.dp(3));
        handle.setBackground(hBg);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(theme.dp(40), theme.dp(4));
        hlp.gravity = Gravity.CENTER_HORIZONTAL;
        hlp.topMargin = theme.dp(10);
        hlp.bottomMargin = theme.dp(8);
        sheet.addView(handle, hlp);

        // Header
        LinearLayout header = new LinearLayout(hostActivity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(theme.dp(20), theme.dp(4), theme.dp(16), theme.dp(8));

        TextView title = new TextView(hostActivity);
        title.setText(LocketI18n.tr("🎞️ Studio Phim Half-Frame 35mm", "🎞️ 35mm Half-Frame Diptych Studio"));
        title.setTextColor(LocketTheme.COLOR_WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView close = new TextView(hostActivity);
        close.setText("✕");
        close.setTextColor(LocketTheme.COLOR_WHITE_60);
        close.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        close.setPadding(theme.dp(10), theme.dp(4), theme.dp(6), theme.dp(4));
        close.setOnClickListener(v -> dismiss());
        header.addView(close);
        sheet.addView(header);

        ScrollView scroll = new ScrollView(hostActivity);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(hostActivity);
        body.setOrientation(LinearLayout.VERTICAL);
        final int baseBottomPad = theme.dp(36);
        body.setPadding(theme.dp(18), theme.dp(4), theme.dp(18), baseBottomPad);
        sheet.setOnApplyWindowInsetsListener((v, insets) -> {
            int bottomInset = Build.VERSION.SDK_INT >= 30
                    ? insets.getInsets(WindowInsets.Type.navigationBars()).bottom
                    : insets.getSystemWindowInsetBottom();
            body.setPadding(theme.dp(18), theme.dp(4), theme.dp(18), baseBottomPad + bottomInset);
            return insets;
        });

        // 1. Live Square Diptych Preview
        previewView = new ImageView(hostActivity);
        previewView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        previewView.setAdjustViewBounds(true);
        LinearLayout.LayoutParams pvp = new LinearLayout.LayoutParams(theme.dp(214), theme.dp(214));
        pvp.gravity = Gravity.CENTER_HORIZONTAL;
        pvp.bottomMargin = theme.dp(12);
        body.addView(previewView, pvp);

        // 2. Arm 2-Shot + Swap
        LinearLayout topRow = new LinearLayout(hostActivity);
        topRow.setOrientation(LinearLayout.HORIZONTAL);

        armBtn = buildChip("", LocketHalfFrameEngine.isArmed(), accent);
        armBtn.setOnClickListener(v -> {
            boolean next = !LocketHalfFrameEngine.isArmed();
            LocketHalfFrameEngine.setArmed(next);
            refreshArmAndSwap(accent);
            Toast.makeText(hostActivity,
                    next
                            ? LocketI18n.tr("🎞️ Đã bật Half-Frame 2 bước! Chụp 2 tấm liên tiếp trên camera",
                                    "🎞️ Half-Frame armed! Snap 2 photos in a row")
                            : LocketI18n.tr("Đã tắt chụp Half-Frame 2 bước", "Half-Frame live mode disarmed"),
                    Toast.LENGTH_SHORT).show();
            notifyChanged();
        });
        LinearLayout.LayoutParams al1 = new LinearLayout.LayoutParams(0, theme.dp(40), 1.35f);
        al1.rightMargin = theme.dp(6);
        topRow.addView(armBtn, al1);

        swapBtn = buildChip("", swapSides, accent);
        swapBtn.setOnClickListener(v -> {
            swapSides = !swapSides;
            LocketPatchesSettings.setOptionBoolean(hostActivity, LocketPatchOption.HALF_FRAME_SWAP_SIDES, swapSides);
            refreshArmAndSwap(accent);
            renderPreview();
            notifyChanged();
        });
        LinearLayout.LayoutParams al2 = new LinearLayout.LayoutParams(0, theme.dp(40), 1f);
        al2.leftMargin = theme.dp(6);
        topRow.addView(swapBtn, al2);
        LinearLayout.LayoutParams trlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        trlp.bottomMargin = theme.dp(14);
        body.addView(topRow, trlp);

        // 3. Film Style Selector
        body.addView(buildSectionLabel(LocketI18n.tr("KIỂU DẢI PHIM 35MM", "35MM FILM STRIP STYLE")));
        LinearLayout styleRow = new LinearLayout(hostActivity);
        styleRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] styleLabels = {
                LocketI18n.tr("Kodak 35mm", "Kodak Sprocket"),
                LocketI18n.tr("Đen Cổ Điển", "Classic Black"),
                LocketI18n.tr("Trắng Tối Giản", "Minimal White"),
        };
        for (int i = 0; i < STYLES.length; i++) {
            final String sVal = STYLES[i];
            TextView chip = buildChip(styleLabels[i], sVal.equals(style), accent);
            styleBtns[i] = chip;
            chip.setOnClickListener(v -> {
                style = sVal;
                LocketPatchesSettings.setOptionString(hostActivity, LocketPatchOption.HALF_FRAME_STYLE, sVal);
                refreshStyles(accent);
                renderPreview();
                notifyChanged();
            });
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, theme.dp(38), 1f);
            if (i > 0) slp.leftMargin = theme.dp(6);
            styleRow.addView(chip, slp);
        }
        LinearLayout.LayoutParams srlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srlp.bottomMargin = theme.dp(14);
        body.addView(styleRow, srlp);

        // 4. Pick 2 Gallery Photos
        body.addView(buildSectionLabel(LocketI18n.tr("GHÉP 2 ẢNH TỪ THƯ VIỆN (STUDIO)", "COMPOSE 2 GALLERY PHOTOS")));
        LinearLayout pickRow = new LinearLayout(hostActivity);
        pickRow.setOrientation(LinearLayout.HORIZONTAL);

        TextView pickLeft = buildChip(LocketI18n.tr("🖼️ Ảnh Trái (17A)", "🖼️ Left Shot (17A)"), false, accent);
        pickLeft.setOnClickListener(v -> pickPhotoViaSaf(true));
        LinearLayout.LayoutParams pl1 = new LinearLayout.LayoutParams(0, theme.dp(40), 1f);
        pl1.rightMargin = theme.dp(6);
        pickRow.addView(pickLeft, pl1);

        TextView pickRight = buildChip(LocketI18n.tr("🖼️ Ảnh Phải (18A)", "🖼️ Right Shot (18A)"), false, accent);
        pickRight.setOnClickListener(v -> pickPhotoViaSaf(false));
        LinearLayout.LayoutParams pl2 = new LinearLayout.LayoutParams(0, theme.dp(40), 1f);
        pl2.leftMargin = theme.dp(6);
        pickRow.addView(pickRight, pl2);

        LinearLayout.LayoutParams prlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        prlp.bottomMargin = theme.dp(14);
        body.addView(pickRow, prlp);

        // 5. Export 1080x1080 button
        TextView exportBtn = new TextView(hostActivity);
        exportBtn.setText(LocketI18n.tr("💾 Xuất Half-Frame 1080×1080 → DCIM/Locket",
                "💾 Export 1080×1080 Half-Frame → DCIM/Locket"));
        exportBtn.setTextColor(Color.BLACK);
        exportBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        exportBtn.setTypeface(Typeface.DEFAULT_BOLD);
        exportBtn.setGravity(Gravity.CENTER);
        GradientDrawable eBg = new GradientDrawable();
        eBg.setColor(accent);
        eBg.setCornerRadius(theme.dp(16));
        exportBtn.setBackground(eBg);
        exportBtn.setOnClickListener(v -> exportHalfFrame());
        body.addView(exportBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, theme.dp(46)));

        scroll.addView(body);
        sheet.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(backdrop);
        refreshArmAndSwap(accent);
    }

    private void pickPhotoViaSaf(final boolean isLeft) {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("image/*");
        LocketResultActivity.launch(hostActivity, pick, (resultCode, data) -> {
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
                return;
            }
            Bitmap decoded = decodeScaledUri(data.getData(), 1080);
            if (decoded == null) {
                Toast.makeText(hostActivity,
                        LocketI18n.tr("Không đọc được ảnh đã chọn", "Could not decode image"),
                        Toast.LENGTH_SHORT).show();
                return;
            }
            if (isLeft) {
                recycleSafely(sampleLeft);
                sampleLeft = decoded;
            } else {
                recycleSafely(sampleRight);
                sampleRight = decoded;
            }
            renderPreview();
        });
    }

    private Bitmap decodeScaledUri(Uri uri, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = hostActivity.getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                BitmapFactory.decodeStream(is, null, bounds);
            }
            int sample = 1;
            int largest = Math.max(bounds.outWidth, bounds.outHeight);
            while (largest / sample > maxSide * 2) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            try (InputStream is2 = hostActivity.getContentResolver().openInputStream(uri)) {
                if (is2 == null) return null;
                return BitmapFactory.decodeStream(is2, null, opts);
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private void exportHalfFrame() {
        Bitmap out = LocketHalfFrameEngine.composeHalfFrame(sampleLeft, sampleRight, style, swapSides, 1080);
        if (out == null) {
            return;
        }
        try {
            Uri saved = LocketHalfFrameEngine.exportToGallery(hostActivity, out);
            if (saved != null) {
                LocketPatchesLogger.info("HalfFrame", "Exported Half-Frame Diptych -> " + saved);
                Toast.makeText(hostActivity,
                        LocketI18n.tr("🎞️ Đã lưu ảnh Half-Frame 1080×1080 vào DCIM/Locket!",
                                "🎞️ Saved 1080×1080 Half-Frame to DCIM/Locket!"),
                        Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(hostActivity,
                        LocketI18n.tr("Xuất ảnh Half-Frame thất bại", "Half-Frame export failed"),
                        Toast.LENGTH_SHORT).show();
            }
        } finally {
            recycleSafely(out);
        }
    }

    private void renderPreview() {
        if (previewView == null || sampleLeft == null || sampleRight == null) {
            return;
        }
        Bitmap scaled = LocketHalfFrameEngine.composeHalfFrame(sampleLeft, sampleRight, style, swapSides, 512);
        if (scaled != null) {
            previewView.setImageBitmap(scaled);
            previewComposite = scaled;
        }
    }

    private void refreshArmAndSwap(int accent) {
        boolean armed = LocketHalfFrameEngine.isArmed();
        styleChip(armBtn, armed, accent);
        armBtn.setText(armed
                ? LocketI18n.tr("🎞️ Đang bật Half-Frame", "🎞️ Half-Frame Armed")
                : LocketI18n.tr("🎞️ Bật chụp 2 bước", "🎞️ Arm 2-Shot Mode"));
        styleChip(swapBtn, swapSides, accent);
        swapBtn.setText(LocketI18n.tr("⇄ Đảo Trái ↔ Phải", "⇄ Swap L ↔ R"));
    }

    private void refreshStyles(int accent) {
        for (int i = 0; i < STYLES.length; i++) {
            styleChip(styleBtns[i], STYLES[i].equals(style), accent);
        }
    }

    private void notifyChanged() {
        if (onChanged != null) {
            onChanged.run();
        }
    }

    private static Bitmap buildSampleHalf(int size, int cTop, int cBot, String caption) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0f, 0f, 0f, size, cTop, cBot, Shader.TileMode.CLAMP));
        c.drawRect(0f, 0f, size, size, p);
        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(0xDDFFFFFF);
        tp.setTextAlign(Paint.Align.CENTER);
        tp.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        tp.setTextSize(size * 0.068f);
        c.drawText(caption, size / 2f, size * 0.54f, tp);
        return bmp;
    }

    private TextView buildSectionLabel(String text) {
        TextView tv = new TextView(hostActivity);
        tv.setText(text);
        tv.setTextColor(LocketTheme.COLOR_WHITE_60);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = theme.dp(6);
        tv.setLayoutParams(lp);
        return tv;
    }

    private TextView buildChip(String text, boolean selected, int accent) {
        TextView tv = new TextView(hostActivity);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        styleChip(tv, selected, accent);
        return tv;
    }

    private void styleChip(TextView tv, boolean selected, int accent) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(theme.dp(12));
        if (selected) {
            bg.setColor(accent);
            tv.setTextColor(Color.BLACK);
        } else {
            bg.setColor(0xFF26262E);
            bg.setStroke(1, 0x33FFFFFF);
            tv.setTextColor(Color.WHITE);
        }
        tv.setBackground(bg);
    }

    private static void recycleSafely(Bitmap bmp) {
        if (bmp != null && !bmp.isRecycled()) {
            bmp.recycle();
        }
    }
}
