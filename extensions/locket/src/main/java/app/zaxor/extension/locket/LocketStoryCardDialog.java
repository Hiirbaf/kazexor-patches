// extensions/locket/src/main/java/app/zaxor/extension/locket/LocketStoryCardDialog.java
// Java / Android API 26+ / Interactive 9:16 Instagram & TikTok Story Card Studio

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
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.InputStream;
import java.util.List;

/**
 * Interactive 9:16 Story Card Studio converting any Locket photo (auto-loaded from latest local
 * draft or picked from Gallery via SAF) into an aesthetic watermark-free 1080x1920 IG/TikTok Story.
 */
final class LocketStoryCardDialog extends Dialog {

    private final Activity hostActivity;
    private final LocketTheme theme;
    private final Runnable onChanged;

    private String selectedTheme;
    private String captionText = "Golden hour Locket ✨";
    private String handleText = "@locket";

    private Bitmap sourcePhoto;
    private Bitmap previewCard;
    private ImageView previewImage;
    private final TextView[] themeChips = new TextView[LocketStoryCardRenderer.ALL_THEMES.length];

    LocketStoryCardDialog(Activity activity, LocketTheme theme, Runnable onChanged) {
        super(activity, android.R.style.Theme_Translucent_NoTitleBar);
        this.hostActivity = activity;
        this.theme = theme;
        this.onChanged = onChanged;
        this.selectedTheme = LocketStoryCardRenderer.normalizeTheme(
                LocketPatchesSettings.getOptionString(LocketPatchOption.STORY_CARD_THEME));
        this.sourcePhoto = loadInitialPhoto();
        buildUi();
        renderPreview();
    }

    @Override
    protected void onStart() {
        super.onStart();
        LocketSheetComponents.configureEdgeToEdgeWindow(this, true);
    }

    @Override
    protected void onStop() {
        LocketPatchesEntry.unregisterDialog(this);
        super.onStop();
        if (previewImage != null) {
            previewImage.setImageDrawable(null);
        }
        previewCard = null;
        sourcePhoto = null;
    }

    private Bitmap loadInitialPhoto() {
        try {
            List<LocketDraftsManager.DraftItem> drafts = LocketDraftsManager.listDrafts(hostActivity);
            if (!drafts.isEmpty() && drafts.get(0).imageFile != null && drafts.get(0).imageFile.isFile()) {
                Bitmap b = decodeScaledFile(drafts.get(0).imageFile, 1440);
                if (b != null) return b;
            }
        } catch (Throwable ignored) {
        }
        Bitmap fallback = Bitmap.createBitmap(540, 540, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(fallback);
        Paint p = new Paint();
        p.setShader(new LinearGradient(0f, 0f, 540f, 540f, 0xFFFF7E5F, 0xFFFEB47B, Shader.TileMode.CLAMP));
        c.drawRect(0f, 0f, 540f, 540f, p);
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setColor(0xEEFFFFFF);
        t.setTextAlign(Paint.Align.CENTER);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(42f);
        c.drawText("LOCKET MOMENT", 270f, 285f, t);
        return fallback;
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

        LinearLayout header = new LinearLayout(hostActivity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(theme.dp(20), theme.dp(4), theme.dp(16), theme.dp(8));

        TextView title = new TextView(hostActivity);
        title.setText(LocketI18n.tr("✨ Studio Thẻ Story IG / TikTok 9:16", "✨ IG / TikTok 9:16 Story Card Studio"));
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
        body.setPadding(theme.dp(18), theme.dp(4), theme.dp(18), theme.dp(24));

        // 1. Live 9:16 Preview Card
        previewImage = new ImageView(hostActivity);
        previewImage.setScaleType(ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams pvp = new LinearLayout.LayoutParams(theme.dp(152), theme.dp(270));
        pvp.gravity = Gravity.CENTER_HORIZONTAL;
        pvp.bottomMargin = theme.dp(12);
        body.addView(previewImage, pvp);

        // 2. Theme Carousel
        final HorizontalScrollView hsv = new HorizontalScrollView(hostActivity);
        hsv.setHorizontalScrollBarEnabled(false);
        hsv.setClipToPadding(false);
        LinearLayout chipRow = new LinearLayout(hostActivity);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        boolean vi = LocketI18n.isVietnamese();
        for (int i = 0; i < LocketStoryCardRenderer.ALL_THEMES.length; i++) {
            final String tid = LocketStoryCardRenderer.ALL_THEMES[i];
            final TextView chip = new TextView(hostActivity);
            chip.setText(LocketStoryCardRenderer.themeDisplayName(tid, vi));
            chip.setPadding(theme.dp(12), theme.dp(8), theme.dp(12), theme.dp(8));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            chip.setTypeface(Typeface.DEFAULT_BOLD);
            styleChip(chip, tid.equals(selectedTheme), accent);
            themeChips[i] = chip;
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = theme.dp(6);
            chip.setOnClickListener(v -> {
                selectedTheme = tid;
                hsv.smoothScrollTo(Math.max(0, chip.getLeft() - theme.dp(24)), 0);
                LocketPatchesSettings.setOptionString(hostActivity, LocketPatchOption.STORY_CARD_THEME, tid);
                for (int k = 0; k < LocketStoryCardRenderer.ALL_THEMES.length; k++) {
                    styleChip(themeChips[k], LocketStoryCardRenderer.ALL_THEMES[k].equals(selectedTheme), accent);
                }
                renderPreview();
                if (onChanged != null) onChanged.run();
            });
            chipRow.addView(chip, clp);
        }
        hsv.addView(chipRow);
        LinearLayout.LayoutParams hsvLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hsvLp.bottomMargin = theme.dp(10);
        body.addView(hsv, hsvLp);

        // 3. Caption & Handle Inputs
        EditText capInput = buildInput(LocketI18n.tr("Chú thích trên thẻ Story...", "Story caption text..."), captionText);
        capInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                captionText = s != null ? s.toString() : "";
                renderPreview();
            }
        });
        body.addView(capInput);

        EditText handleInput = buildInput(LocketI18n.tr("Tên / @handle dưới chân thẻ...", "Footer name / @handle..."), handleText);
        handleInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                handleText = s != null ? s.toString() : "";
                renderPreview();
            }
        });
        body.addView(handleInput);

        // 4. Actions: Pick Photo + Export + Share
        LinearLayout row = new LinearLayout(hostActivity);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, theme.dp(42));
        rlp.topMargin = theme.dp(6);

        TextView pickBtn = buildActionBtn(LocketI18n.tr("🖼 Chọn ảnh", "🖼 Pick Photo"), false, accent);
        pickBtn.setOnClickListener(v -> pickPhoto());
        LinearLayout.LayoutParams b1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        b1.rightMargin = theme.dp(5);
        row.addView(pickBtn, b1);

        TextView exportBtn = buildActionBtn(LocketI18n.tr("💾 Lưu 9:16", "💾 Save 9:16"), true, accent);
        exportBtn.setOnClickListener(v -> exportAndShare(false));
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        b2.leftMargin = theme.dp(3);
        b2.rightMargin = theme.dp(3);
        row.addView(exportBtn, b2);

        TextView shareBtn = buildActionBtn(LocketI18n.tr("📤 Chia sẻ", "📤 Share"), false, accent);
        shareBtn.setOnClickListener(v -> exportAndShare(true));
        LinearLayout.LayoutParams b3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        b3.leftMargin = theme.dp(5);
        row.addView(shareBtn, b3);
        body.addView(row, rlp);

        scroll.addView(body);
        sheet.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LocketSheetComponents.applyBottomInsets(backdrop, sheet, 0, 0, 0, theme.dp(8), true);
        setContentView(backdrop);
    }

    private void pickPhoto() {
        Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("image/*");
        LocketResultActivity.launch(hostActivity, pick, (code, data) -> {
            if (code != Activity.RESULT_OK || data == null || data.getData() == null
                    || !isShowing() || !LocketTheme.isActivityAlive(hostActivity)) {
                return;
            }
            Bitmap bmp = decodeScaledUri(data.getData(), 1440);
            if (bmp != null) {
                sourcePhoto = bmp;
                renderPreview();
            }
        });
    }

    private Bitmap decodeScaledFile(java.io.File file, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            int largest = Math.max(bounds.outWidth, bounds.outHeight);
            while (largest / (sample * 2) >= maxSide) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Bitmap decodeScaledUri(Uri uri, int maxSide) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = hostActivity.getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                BitmapFactory.decodeStream(is, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            int sample = 1;
            int largest = Math.max(bounds.outWidth, bounds.outHeight);
            while (largest / (sample * 2) >= maxSide) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            try (InputStream is2 = hostActivity.getContentResolver().openInputStream(uri)) {
                if (is2 == null) return null;
                return BitmapFactory.decodeStream(is2, null, opts);
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    private void exportAndShare(boolean openShareSheet) {
        Bitmap full = LocketStoryCardRenderer.renderStoryCard(
                sourcePhoto, selectedTheme, captionText, handleText, null,
                LocketStoryCardRenderer.EXPORT_WIDTH, LocketStoryCardRenderer.EXPORT_HEIGHT);
        if (full == null) return;
        try {
            Uri uri = LocketStoryCardRenderer.exportStoryCard(hostActivity, full);
            if (uri == null) {
                Toast.makeText(hostActivity, LocketI18n.tr("Lưu thẻ Story thất bại", "Story card save failed"), Toast.LENGTH_SHORT).show();
                return;
            }
            LocketPatchesLogger.info("StoryCard", "Exported 1080x1920 Story Card (" + selectedTheme + ") -> " + uri);
            if (openShareSheet) {
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("image/jpeg");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                hostActivity.startActivity(Intent.createChooser(share, LocketI18n.tr("Chia sẻ thẻ Story", "Share Story Card")));
            } else {
                Toast.makeText(hostActivity,
                        LocketI18n.tr("Đã lưu thẻ Story 1080×1920 vào DCIM/Locket!", "Saved 1080×1920 Story Card to DCIM/Locket!"),
                        Toast.LENGTH_SHORT).show();
            }
        } finally {
            if (!full.isRecycled()) full.recycle();
        }
    }

    private void renderPreview() {
        if (previewImage == null || sourcePhoto == null) return;
        Bitmap next = LocketStoryCardRenderer.renderStoryCard(
                sourcePhoto, selectedTheme, captionText, handleText, null, 360, 640);
        if (next != null) {
            previewCard = next;
            previewImage.setImageBitmap(next);
        }
    }

    private EditText buildInput(String hint, String initial) {
        EditText et = new EditText(hostActivity);
        et.setHint(hint);
        et.setText(initial);
        et.setSingleLine(true);
        et.setTextColor(LocketTheme.COLOR_WHITE);
        et.setHintTextColor(LocketTheme.COLOR_WHITE_50);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        et.setPadding(theme.dp(12), theme.dp(10), theme.dp(12), theme.dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(LocketTheme.COLOR_CARD_BG);
        bg.setCornerRadius(theme.dp(12));
        bg.setStroke(theme.dp(1), LocketTheme.COLOR_WHITE_08);
        et.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = theme.dp(8);
        et.setLayoutParams(lp);
        return et;
    }

    private TextView buildActionBtn(String text, boolean primary, int accent) {
        TextView tv = new TextView(hostActivity);
        tv.setText(text);
        tv.setGravity(Gravity.CENTER);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(theme.dp(12));
        if (primary) {
            bg.setColor(accent);
            tv.setTextColor(0xFF111114);
        } else {
            bg.setColor(LocketTheme.COLOR_WHITE_08);
            bg.setStroke(theme.dp(1), 0x22FFFFFF);
            tv.setTextColor(LocketTheme.COLOR_WHITE);
        }
        tv.setBackground(bg);
        return tv;
    }

    private void styleChip(TextView tv, boolean active, int accent) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(theme.dp(11));
        if (active) {
            bg.setColor((accent & 0x00FFFFFF) | 0x33000000);
            bg.setStroke(theme.dp(1), accent);
            tv.setTextColor(accent);
        } else {
            bg.setColor(LocketTheme.COLOR_WHITE_08);
            bg.setStroke(theme.dp(1), 0x22FFFFFF);
            tv.setTextColor(LocketTheme.COLOR_WHITE);
        }
        tv.setBackground(bg);
    }

    private static void recycleSafely(Bitmap b) {
        if (b != null && !b.isRecycled()) b.recycle();
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
    }
}
