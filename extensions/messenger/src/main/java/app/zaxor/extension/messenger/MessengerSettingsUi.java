package app.zaxor.extension.messenger;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.text.InputFilter;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/**
 * Framework-only Hush-grade UI toolkit for Messenger X0R (API 26+, zero XML resources).
 * Implements pure OLED pitch-black Dark mode and crisp Facebook/Messenger Light mode
 * with WCAG-verified contrast, crisp 1dp hairline cards, 40x24dp rounded-rect switches,
 * vector-icon rows, and overflow-safe wrapping chip bars.
 */
final class MessengerSettingsUi {
    static final int CARD_RADIUS = 10;

    final Context context;
    final boolean light;
    final int background;
    final int surface;
    final int card;
    final int dialog;
    final int text;
    final int muted;
    final int hint;
    final int accent;
    final int heading;
    final int accentFill;
    final int onAccent;
    final int line;
    final int switchOff;
    final int trackDisabled;
    final int thumbOff;
    final int ripple;
    final int infoSurface;
    final int infoBorder;
    final int warning;
    final int warningSurface;
    final int warningBorder;
    final int error;
    final int selection;

    MessengerSettingsUi(Context context, boolean light) {
        this.context = context;
        this.light = light;
        background = light ? 0xFFF0F2F5 : 0xFF000000;
        surface = light ? 0xFFFFFFFF : 0xFF000000;
        card = surface;
        dialog = surface;
        text = light ? 0xFF050505 : 0xFFF3F5F9;
        muted = light ? 0xFF65676B : 0xFFA6AFBE;
        hint = light ? 0xFF686B71 : 0xFF8B95A5;
        accent = light ? 0xFF0064E0 : 0xFF4599FF;
        heading = accent;
        accentFill = 0xFF0866FF;
        onAccent = 0xFFFFFFFF;
        line = light ? 0xFF84878C : 0xFF525C6C;
        switchOff = light ? 0xFF84878C : 0xFF6B7584;
        trackDisabled = half(switchOff);
        thumbOff = light ? 0xFF050505 : 0xFFFFFFFF;
        ripple = (accent & 0x00FFFFFF) | 0x30000000;
        infoSurface = light ? 0xFFE7F3FF : 0xFF0F1C2E;
        infoBorder = light ? 0xFFCFE3FB : 0xFF1D3350;
        warning = light ? 0xFF785100 : 0xFFFFCC67;
        warningSurface = light ? 0xFFFFEFC5 : 0xFF352800;
        warningBorder = light ? 0xFFF2D58C : 0xFF5C4600;
        error = light ? 0xFFB3261E : 0xFFFF8A80;
        selection = (accent & 0x00FFFFFF) | 0x44000000;
    }

    int dp(int value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static int half(int color) {
        return (color & 0x00FFFFFF) | ((color >>> 25) << 24);
    }

    static ColorStateList dimmedWhenDisabled(int color) {
        return new ColorStateList(
                new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{(color & 0x00FFFFFF) | 0x61000000, color});
    }

    LinearLayout column() {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.VERTICAL);
        return ll;
    }

    LinearLayout row() {
        LinearLayout ll = new LinearLayout(context);
        ll.setOrientation(LinearLayout.HORIZONTAL);
        ll.setGravity(Gravity.CENTER_VERTICAL);
        return ll;
    }

    TextView text(String value, float sizeSp, int color, boolean mediumOrBold) {
        TextView tv = new TextView(context);
        tv.setText(value);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        tv.setTextColor(color);
        tv.setFontFeatureSettings("kern");
        tv.setTypeface(Typeface.create(
                mediumOrBold && sizeSp < 18f ? "sans-serif-medium" : "sans-serif",
                mediumOrBold && sizeSp >= 18f ? Typeface.BOLD : Typeface.NORMAL));
        tv.setIncludeFontPadding(false);
        tv.setLineSpacing(dp(2), 1f);
        return tv;
    }

    TextView shimmerTitle(String value, float sizeSp) {
        TextView tv = text(value, sizeSp, text, true);
        tv.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        MessengerShimmerTitle.apply(tv, light);
        return tv;
    }

    TitleLine titleLine() {
        TitleLine tl = new TitleLine(context, dp(8));
        tl.setGravity(Gravity.CENTER_VERTICAL);
        return tl;
    }

    /** Places a title and an optional badge inline when both fit, or stacks the badge cleanly below on overflow. */
    static final class TitleLine extends LinearLayout {
        private final int gap;
        private TextView badge;

        TitleLine(Context context, int gap) {
            super(context);
            this.gap = gap;
            setOrientation(HORIZONTAL);
        }

        void badge(TextView view) {
            this.badge = view;
            view.setSingleLine(true);
            addView(view, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            if (badge != null && getChildCount() == 2) {
                boolean fits = true;
                if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED) {
                    int unspec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
                    View title = getChildAt(0);
                    title.measure(unspec, unspec);
                    badge.measure(unspec, unspec);
                    int room = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
                    fits = title.getMeasuredWidth() + gap + badge.getMeasuredWidth() <= room;
                }
                setOrientation(fits ? HORIZONTAL : VERTICAL);
                LayoutParams params = (LayoutParams) badge.getLayoutParams();
                params.setMarginStart(fits ? gap : 0);
                params.topMargin = fits ? 0 : gap / 2;
                params.resolveLayoutDirection(getLayoutDirection());
            }
            super.onMeasure(widthSpec, heightSpec);
        }
    }

    TextView heading(String value) {
        Locale loc = MessengerI18n.isVietnamese() ? new Locale("vi", "VN") : Locale.ROOT;
        TextView tv = text(value.toUpperCase(loc), 12f, heading, true);
        tv.setLetterSpacing(0.055f);
        if (Build.VERSION.SDK_INT >= 28) {
            tv.setAccessibilityHeading(true);
        }
        return tv;
    }

    GradientDrawable shape(int fill, int border, int radiusDp) {
        return shape(fill, border, radiusDp, 1);
    }

    GradientDrawable shape(int fill, int border, int radiusDp, int strokeDp) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        if (border != 0 && strokeDp > 0) {
            d.setStroke(dp(strokeDp), border);
        }
        return d;
    }

    GradientDrawable cardShape() {
        return shape(card, line, CARD_RADIUS);
    }

    GradientDrawable paddedShape(int fill, int radiusDp, final int sidesPx, final int endsPx) {
        GradientDrawable d = new GradientDrawable() {
            @Override
            public boolean getPadding(Rect padding) {
                padding.set(sidesPx, endsPx, sidesPx, endsPx);
                return true;
            }
        };
        d.setColor(fill);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }

    Drawable interactive(int fill, int border, int radiusDp) {
        return interactive(fill, border, radiusDp, accent, 1);
    }

    Drawable interactive(int fill, int border, int radiusDp, int focusColor, int strokeDp) {
        StateListDrawable states = new StateListDrawable();
        int disabledFill = fill == accentFill ? (fill & 0x00FFFFFF) | 0x61000000 : fill;
        int disabledBorder = border == 0 ? 0 : (line & 0x00FFFFFF) | 0x61000000;
        states.addState(new int[]{-android.R.attr.state_enabled}, shape(disabledFill, disabledBorder, radiusDp, strokeDp));
        states.addState(new int[]{android.R.attr.state_focused}, shape(fill, focusColor, radiusDp, Math.max(2, strokeDp)));
        states.addState(new int[]{android.R.attr.state_selected}, shape(fill, fill == accentFill ? border : focusColor, radiusDp, strokeDp));
        states.addState(new int[]{}, shape(fill, border, radiusDp, strokeDp));
        return new RippleDrawable(ColorStateList.valueOf(ripple), states, shape(0xFFFFFFFF, 0, radiusDp));
    }

    /** Full-bleed horizontal hairline bar (top and bottom 1dp lines). */
    Drawable hairlineStrip(int fill) {
        LayerDrawable ld = new LayerDrawable(new Drawable[]{
                shape(line, 0, 0),
                new InsetDrawable(shape(fill, 0, 0), 0, dp(1), 0, dp(1))
        });
        return new RippleDrawable(ColorStateList.valueOf(ripple), ld, shape(0xFFFFFFFF, 0, 0));
    }

    LayerDrawable rowWithIcon(Drawable base, int iconKind, int startDp, boolean chevron, int endDp) {
        Drawable glyph = MessengerVectorIcons.icon(context, iconKind, heading);
        LayerDrawable ld = chevron
                ? new LayerDrawable(new Drawable[]{base, glyph, MessengerVectorIcons.chevron(muted, dp(2), 0)})
                : new LayerDrawable(new Drawable[]{base, glyph});
        ld.setLayerGravity(1, Gravity.START | Gravity.CENTER_VERTICAL);
        ld.setLayerSize(1, dp(24), dp(24));
        ld.setLayerInsetRelative(1, dp(startDp), 0, 0, 0);
        if (chevron) {
            ld.setLayerGravity(2, Gravity.END | Gravity.CENTER_VERTICAL);
            ld.setLayerSize(2, dp(16), dp(24));
            ld.setLayerInsetRelative(2, 0, 0, dp(endDp), 0);
        }
        return ld;
    }

    TextView notice(String value, boolean caution) {
        TextView tv = text(value, 13f, caution ? warning : muted, false);
        tv.setPadding(dp(12), dp(10), dp(12), dp(10));
        tv.setBackground(caution
                ? shape(warningSurface, warningBorder, 8)
                : shape(infoSurface, infoBorder, 8));
        return tv;
    }

    Button button(String label) {
        Button b = new Button(context);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setTextColor(new ColorStateList(
                new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{muted, heading}));
        b.setMinHeight(dp(48));
        b.setMinimumHeight(dp(48));
        b.setMinWidth(dp(64));
        b.setMinimumWidth(dp(64));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setBackground(interactive(card, line, 12, heading, 2));
        b.setStateListAnimator(null);
        return b;
    }

    Button primaryButton(String label) {
        Button b = button(label);
        b.setTextColor(new ColorStateList(
                new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{muted, onAccent}));
        b.setBackground(interactive(accentFill, 0, 12, accentFill, 0));
        return b;
    }

    Button destructiveButton(String label) {
        Button b = button(label);
        b.setTextColor(new ColorStateList(
                new int[][]{{-android.R.attr.state_enabled}, {}},
                new int[]{muted, error}));
        b.setBackground(interactive(card, line, 12, error, 2));
        return b;
    }

    Button compactChoice(String label, boolean selected) {
        Button b = new Button(context);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        b.setAllCaps(false);
        b.setTypeface(Typeface.create(selected ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        b.setTextColor(selected ? onAccent : text);
        b.setMinHeight(dp(36));
        b.setMinimumHeight(dp(36));
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(13), dp(6), dp(13), dp(6));
        b.setBackground(interactive(selected ? accentFill : surface, selected ? 0 : line, 9, heading, 1));
        b.setStateListAnimator(null);
        return b;
    }

    EditText field(String placeholder, int maxLength, boolean singleLine) {
        EditText et = new EditText(context);
        et.setId(View.generateViewId());
        et.setHint(placeholder);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f);
        et.setSingleLine(singleLine);
        et.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
        if (maxLength > 0) {
            et.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        }
        et.setTextColor(text);
        et.setHintTextColor(hint);
        et.setHighlightColor(selection);
        et.setMinHeight(dp(48));
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        et.setBackground(interactive(surface, switchOff, 12, heading, 2));
        if (Build.VERSION.SDK_INT >= 29) {
            tintDrawable(et.getTextCursorDrawable());
            tintDrawable(et.getTextSelectHandle());
            tintDrawable(et.getTextSelectHandleLeft());
            tintDrawable(et.getTextSelectHandleRight());
        }
        return et;
    }

    private void tintDrawable(Drawable d) {
        if (d != null) {
            try {
                d.mutate().setTint(accent);
            } catch (Throwable ignored) {}
        }
    }

    LinearLayout panel() {
        LinearLayout p = column();
        p.setPadding(dp(14), dp(12), dp(14), dp(12));
        p.setBackground(cardShape());
        return p;
    }

    void add(LinearLayout parent, View child, int topDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(topDp);
        parent.addView(child, lp);
    }

    void rule(LinearLayout parent, int topDp) {
        View v = new View(context);
        v.setBackgroundColor(line);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
        lp.topMargin = dp(topDp);
        parent.addView(v, lp);
    }

    /**
     * HushMessenger/HushGram signature 40x24dp rounded-rect Switch:
     * 20x20dp thumb (4dp radius) gliding smoothly inside a 40x24dp track (6dp radius).
     */
    @SuppressWarnings("deprecation")
    Switch toggle(String title, String description, boolean checked) {
        Switch sw = new Switch(context);
        sw.setContentDescription(title + (description == null || description.isEmpty() ? "" : ". " + description));
        sw.setShowText(false);
        sw.setSplitTrack(false);
        sw.setSwitchMinWidth(dp(40));
        sw.setMinWidth(dp(48));
        sw.setMinHeight(dp(48));
        sw.setMinimumWidth(dp(48));
        sw.setMinimumHeight(dp(48));
        sw.setGravity(Gravity.CENTER);
        sw.setThumbTintList(null);
        sw.setTrackTintList(null);

        int[][] states = {
                {-android.R.attr.state_enabled, android.R.attr.state_checked},
                {-android.R.attr.state_enabled},
                {android.R.attr.state_checked},
                {}
        };
        int[] thumbs = {half(onAccent), half(thumbOff), onAccent, thumbOff};
        int[] tracks = {trackDisabled, trackDisabled, accentFill, switchOff};
        StateListDrawable handles = new StateListDrawable();
        StateListDrawable rails = new StateListDrawable();
        for (int i = 0; i < states.length; i++) {
            GradientDrawable handle = paddedShape(thumbs[i], 4, dp(2), 0);
            handle.setSize(dp(20), dp(20));
            handles.addState(states[i], new InsetDrawable(handle, 0, dp(2), 0, dp(2)));

            GradientDrawable rail = paddedShape(tracks[i], 6, dp(4), dp(2));
            rail.setSize(dp(40), dp(24));
            rails.addState(states[i], rail);
        }
        sw.setThumbDrawable(handles);
        sw.setTrackDrawable(rails);
        sw.setBackground(interactive(0x00000000, 0, 8));
        sw.setChecked(checked);
        sw.refreshDrawableState();
        return sw;
    }

    /** Builds a crisp Hush-styled sheet dialog with rounded bordered card, top divider over actions, and responsive height. */
    Dialog createStyledDialog(Activity activity, String title, View bodyView, View actionsView) {
        Dialog dlg = new Dialog(activity,
                light ? android.R.style.Theme_Material_Light_Dialog : android.R.style.Theme_Material_Dialog);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout shell = column();
        shell.setBackground(shape(dialog, line, 14));
        shell.setPadding(dp(18), dp(18), dp(18), dp(14));

        TextView titleTv = shimmerTitle(title, 20f);
        add(shell, titleTv, 0);

        if (bodyView != null) {
            add(shell, bodyView, 12);
        }
        if (actionsView != null) {
            rule(shell, 14);
            add(shell, actionsView, 12);
        }

        dlg.setContentView(shell);
        Window w = dlg.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.min(
                    Math.round(activity.getResources().getDisplayMetrics().widthPixels * 0.92f),
                    dp(460));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            w.clearFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        return dlg;
    }

    int modalScrollMaxHeight(Activity activity) {
        int h = activity.getResources().getDisplayMetrics().heightPixels;
        return Math.max(dp(150), Math.min(dp(280), Math.round(h * 0.36f)));
    }

    /** Overflow-safe horizontal wrapping container for choice chips & right-aligned modal actions. */
    static final class WrapFlowLayout extends ViewGroup {
        private final int hGap;
        private final int vGap;
        private final boolean alignEnd;

        WrapFlowLayout(Context ctx, int hGapPx, int vGapPx) {
            this(ctx, hGapPx, vGapPx, false);
        }

        WrapFlowLayout(Context ctx, int hGapPx, int vGapPx, boolean alignEnd) {
            super(ctx);
            this.hGap = hGapPx;
            this.vGap = vGapPx;
            this.alignEnd = alignEnd;
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int maxW = MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED
                    ? Integer.MAX_VALUE
                    : Math.max(0, MeasureSpec.getSize(widthMeasureSpec) - getPaddingLeft() - getPaddingRight());
            int x = 0;
            int y = 0;
            int rowH = 0;
            int usedW = 0;
            int childWSpec = maxW == Integer.MAX_VALUE
                    ? MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
                    : MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.AT_MOST);
            int childHSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);

            for (int i = 0; i < getChildCount(); i++) {
                View c = getChildAt(i);
                if (c.getVisibility() == GONE) continue;
                c.measure(childWSpec, childHSpec);
                int cw = c.getMeasuredWidth();
                int ch = c.getMeasuredHeight();
                if (x > 0 && x + hGap + cw > maxW) {
                    usedW = Math.max(usedW, x);
                    x = cw;
                    y += rowH + vGap;
                    rowH = ch;
                } else {
                    x = (x == 0) ? cw : (x + hGap + cw);
                    rowH = Math.max(rowH, ch);
                }
            }
            usedW = Math.max(usedW, x);
            int totalH = y + rowH + getPaddingTop() + getPaddingBottom();
            int totalW = (alignEnd && maxW != Integer.MAX_VALUE) ? (maxW + getPaddingLeft() + getPaddingRight())
                    : (usedW + getPaddingLeft() + getPaddingRight());
            setMeasuredDimension(
                    resolveSize(totalW, widthMeasureSpec),
                    resolveSize(totalH, heightMeasureSpec));
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int maxW = Math.max(0, (r - l) - getPaddingLeft() - getPaddingRight());
            int count = getChildCount();
            int idx = 0;
            int y = getPaddingTop();
            while (idx < count) {
                int rowStart = idx;
                int rowW = 0;
                int rowH = 0;
                while (idx < count) {
                    View c = getChildAt(idx);
                    if (c.getVisibility() == GONE) { idx++; continue; }
                    int cw = c.getMeasuredWidth();
                    int ch = c.getMeasuredHeight();
                    if (rowW > 0 && rowW + hGap + cw > maxW) break;
                    rowW = (rowW == 0) ? cw : (rowW + hGap + cw);
                    rowH = Math.max(rowH, ch);
                    idx++;
                }
                int x = getPaddingLeft() + (alignEnd ? Math.max(0, maxW - rowW) : 0);
                for (int i = rowStart; i < idx; i++) {
                    View c = getChildAt(i);
                    if (c.getVisibility() == GONE) continue;
                    int cw = c.getMeasuredWidth();
                    int ch = c.getMeasuredHeight();
                    c.layout(x, y, x + cw, y + ch);
                    x += cw + hGap;
                }
                y += rowH + vGap;
            }
        }
    }
}
