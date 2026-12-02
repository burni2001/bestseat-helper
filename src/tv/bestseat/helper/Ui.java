package tv.bestseat.helper;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

/** Shared UI building blocks. */
final class Ui {

    static int BACKGROUND;
    static int PANEL;
    static int ROW;
    static int ROW_FOCUSED;
    static int TEXT;
    static int TEXT_ON_FOCUS;
    static int TEXT_DIM;
    static int TEXT_DIM_FOCUSED;
    static int TRACK_OFF;
    static int PANEL_STROKE;
    static final int ACCENT = Color.rgb(74, 144, 255);
    static boolean light;
    static boolean glass;

    static {
        set(false, false);
    }

    private static final android.net.Uri THEME = android.net.Uri.parse("content://tv.bestseat.launcher.theme/theme");

    /** Take light/dark and glass from Best Seat's settings (dark, no glass when it is not installed). */
    static void apply(Context context) {
        boolean l = false;
        boolean g = false;
        int opacity = Glass.OPACITY_DEFAULT;
        try (android.database.Cursor c = context.getContentResolver().query(THEME, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                l = c.getInt(0) == 1;
                g = c.getInt(1) == 1;
                opacity = c.getInt(2);
            }
        } catch (RuntimeException e) {
            // Best Seat missing or too old: keep the defaults.
        }
        Glass.opacity = Math.max(0, Math.min(100, opacity));
        set(l, g);
    }

    private static void set(boolean l, boolean g) {
        light = l;
        glass = g;
        if (l) {
            BACKGROUND = Color.rgb(226, 228, 233);
            PANEL = g ? Color.argb(195, 250, 250, 252) : Color.rgb(250, 250, 252);
            ROW = Color.argb(200, 214, 217, 224);
            ROW_FOCUSED = Color.WHITE;
            TEXT = Color.rgb(22, 24, 28);
            TEXT_ON_FOCUS = Color.rgb(16, 18, 22);
            TEXT_DIM = Color.rgb(96, 100, 110);
            TEXT_DIM_FOCUSED = Color.rgb(96, 100, 110);
            TRACK_OFF = Color.rgb(170, 174, 182);
        } else {
            BACKGROUND = Color.rgb(10, 11, 14);
            PANEL = g ? Color.argb(185, 30, 30, 30) : Color.rgb(30, 30, 30);
            ROW = Color.argb(150, 60, 62, 70);
            ROW_FOCUSED = Color.rgb(236, 238, 242);
            TEXT = Color.WHITE;
            TEXT_ON_FOCUS = Color.rgb(16, 18, 22);
            TEXT_DIM = Color.rgb(160, 164, 172);
            TEXT_DIM_FOCUSED = Color.rgb(80, 84, 92);
            TRACK_OFF = Color.rgb(96, 98, 106);
        }
        PANEL_STROKE = Color.argb(l ? 41 : 26, 255, 255, 255);
    }

    /** Corner radius of rows. */
    static final int RADIUS_DP = 9;

    private Ui() {}

    static int dp(Context context, int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                context.getResources().getDisplayMetrics()));
    }

    /** Text in Roboto, bold with slight letter spacing. */
    static TextView text(Context context, CharSequence value, int sp, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        view.setTextColor(color);
        // Like Best Seat: medium for labels, bold only for large titles.
        view.setTypeface(Typeface.create(bold && sp < 22 ? "sans-serif-medium" : (bold ? "sans-serif-medium" : "sans-serif"),
                bold && sp >= 22 ? Typeface.BOLD : Typeface.NORMAL));
        view.setMaxLines(1);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    /** Small upper-case heading for sections. */
    static TextView caption(Context context, String value) {
        TextView view = text(context, value.toUpperCase(), 12, TEXT_DIM, true);
        view.setLetterSpacing(0.12f);
        return view;
    }

    /** Focusable row that gets brighter and grows slightly with focus. */
    static LinearLayout row(Context context) {
        return row(context, RADIUS_DP, RADIUS_DP);
    }

    /**
     * Like row(), with its own top and bottom corners, for rows that belong together.
     */
    static LinearLayout row(Context context, int topDp, int bottomDp) {
        // Glass: pill rows, as in Best Seat.
        float t = glass && topDp == RADIUS_DP ? dp(context, 999) : dp(context, topDp);
        float b = glass && bottomDp == RADIUS_DP ? dp(context, 999) : dp(context, bottomDp);
        float[] radii = {t, t, t, t, b, b, b, b};
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        // Same metrics as Best Seat's settings rows.
        row.setPadding(dp(context, 14), dp(context, 4), dp(context, 14), dp(context, 4));
        row.setMinimumHeight(dp(context, 33));
        row.setFocusable(true);
        row.setClickable(true);
        row.setBackground(fill(ROW, radii));
        row.setOnFocusChangeListener((v, has) -> {
            v.setBackground(fill(has ? ROW_FOCUSED : ROW, radii));
            tint((android.view.ViewGroup) v, has);
            v.animate().scaleX(has ? 1.03f : 1f).scaleY(has ? 1.03f : 1f)
                    .translationZ(has ? dp(context, 8) : 0).setDuration(140).start();
        });
        return row;
    }

    private static GradientDrawable fill(int color, float[] radii) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadii(radii);
        return d;
    }

    /** Text colour of a row follows its focus (dark on the light focus fill); dim texts are tagged TRUE. */
    static void tint(android.view.ViewGroup row, boolean focused) {
        for (int i = 0; i < row.getChildCount(); i++) {
            android.view.View c = row.getChildAt(i);
            if (c instanceof android.view.ViewGroup) {
                tint((android.view.ViewGroup) c, focused);
            } else if (c instanceof TextView && !(c instanceof Switch)) {
                boolean dim = Boolean.TRUE.equals(c.getTag());
                ((TextView) c).setTextColor(focused ? (dim ? TEXT_DIM_FOCUSED : TEXT_ON_FOCUS)
                        : (dim ? TEXT_DIM : TEXT));
            } else if (c instanceof android.widget.ImageView) {
                ((android.widget.ImageView) c).setImageTintList(ColorStateList.valueOf(focused ? TEXT_ON_FOCUS : TEXT));
            }
        }
    }

    /** Value text on the right of a row: stays grey. */
    static TextView dimText(Context context, CharSequence value, int sp) {
        TextView t = text(context, value, sp, TEXT_DIM, false);
        t.setTag(Boolean.TRUE);
        return t;
    }

    /** Panel of a dialog: translucent in glass mode, with a fine light edge. */
    static GradientDrawable panel(Context context, int radiusDp) {
        GradientDrawable d = glass ? new GlassPanel(context.getResources().getDisplayMetrics().density)
                : new GradientDrawable();
        d.setColor(PANEL);
        d.setCornerRadius(dp(context, radiusDp));
        d.setStroke(Math.max(1, dp(context, 1) / 2), PANEL_STROKE);
        return d;
    }

    /** Page frame like Best Seat's settings: title on top, icon and hint left, list right. */
    static final class Shell {
        final FrameLayout root;
        final LinearLayout list;
        final TextView title;
        final android.widget.ImageView icon;
        final FrameLayout hintHolder;
        android.widget.ScrollView scroll;

        Shell(FrameLayout root, LinearLayout list, TextView title, android.widget.ImageView icon,
                FrameLayout hintHolder) {
            this.root = root;
            this.list = list;
            this.title = title;
            this.icon = icon;
            this.hintHolder = hintHolder;
        }
    }

    static Shell shell(android.app.Activity a, String titleText, int glyph) {
        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(BACKGROUND);
        // The root clips the list to its box, so scrolled rows never draw over the title.
        root.setClipChildren(true);
        TextView title = text(a, titleText, 26, TEXT_DIM, true);
        title.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        tp.topMargin = dp(a, 28);
        root.addView(title, tp);

        android.widget.ImageView icon = new android.widget.ImageView(a);
        icon.setBackground(panelFill(Color.argb(light ? 215 : 80, 255, 255, 255), dp(a, 60)));
        int ip = dp(a, 64);
        icon.setPadding(ip, ip, ip, ip);
        if (glyph != 0) {
            setGlyph(icon, glyph);
        }
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(dp(a, 269), dp(a, 269));
        ilp.leftMargin = dp(a, 128);
        ilp.topMargin = dp(a, 119);
        root.addView(icon, ilp);

        FrameLayout hintHolder = new FrameLayout(a);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(dp(a, 400),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.leftMargin = dp(a, 128 + 135 - 200);
        hlp.topMargin = dp(a, 119 + 269 + 22);
        root.addView(hintHolder, hlp);

        android.widget.ScrollView scroll = new android.widget.ScrollView(a);
        // Clip to the list box, else scrolled rows draw over the title.
        scroll.setClipChildren(true);
        scroll.setClipToPadding(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(dp(a, 24));
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setClipChildren(false);
        list.setClipToPadding(false);
        int pad = dp(a, 8);
        list.setPadding(pad, pad, pad, dp(a, 40));
        scroll.addView(list);
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(dp(a, 406),
                android.view.ViewGroup.LayoutParams.MATCH_PARENT);
        slp.leftMargin = dp(a, 522);
        slp.topMargin = dp(a, 86);
        root.addView(scroll, slp);
        Shell s = new Shell(root, list, title, icon, hintHolder);
        s.scroll = scroll;
        return s;
    }

    private static final int OPENS_KEY = 0x7f0f0001;

    /** Marks a row that leads one level deeper: it shows an arrow, and the right arrow key opens it. */
    static void setOpens(android.view.View row, boolean opens) {
        row.setTag(OPENS_KEY, opens);
    }

    /** The small arrow at the end of a row that opens a deeper level. */
    static TextView chevron(Context context) {
        TextView t = dimText(context, "\u203A", 17);
        t.setPadding(dp(context, 10), 0, 0, 0);
        return t;
    }

    /** Right arrow opens the focused row if it leads one level deeper, like OK. True when handled. */
    static boolean rightOpens(Activity a, android.view.KeyEvent event) {
        if (event.getKeyCode() != android.view.KeyEvent.KEYCODE_DPAD_RIGHT) return false;
        android.view.View v = a.getCurrentFocus();
        if (v == null || !Boolean.TRUE.equals(v.getTag(OPENS_KEY))) return false;
        if (event.getAction() == android.view.KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
            v.performClick();
        }
        return true;
    }

    /** Group heading like Best Seat's settings: small, upper case, dim, not focusable. */
    static TextView section(Context context, String value, boolean first) {
        TextView t = text(context, value.toUpperCase(java.util.Locale.ROOT), 13, TEXT_DIM, true);
        t.setPadding(dp(context, 14), dp(context, first ? 0 : 14), 0, dp(context, 6));
        return t;
    }

    /** Crisp vector glyph (IconDrawable kind) in the text colour. */
    static void setGlyph(android.widget.ImageView view, int kind) {
        view.setImageDrawable(new IconDrawable(kind));
        view.setImageTintList(ColorStateList.valueOf(light ? TEXT : Color.WHITE));
    }

    /** Small glyph for a row; tint follows the row focus (see tint()). */
    static android.widget.ImageView rowGlyph(Context context, int kind) {
        android.widget.ImageView v = new android.widget.ImageView(context);
        v.setImageDrawable(new IconDrawable(kind));
        v.setImageTintList(ColorStateList.valueOf(TEXT));
        return v;
    }

    private static GradientDrawable panelFill(int color, float radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    /** Switch for display only. The row toggles it. */
    static Switch toggle(Context context) {
        Switch toggle = new Switch(context);
        toggle.setFocusable(false);
        toggle.setClickable(false);
        int[][] states = {{android.R.attr.state_checked}, {}};
        toggle.setThumbTintList(new ColorStateList(states,
                new int[] {Color.WHITE, Color.rgb(170, 170, 178)}));
        toggle.setTrackTintList(new ColorStateList(states,
                new int[] {ACCENT, TRACK_OFF}));
        return toggle;
    }

    /** Layout params for an element that fills the rest of the row. */
    static LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    }

    /**
     * Page that scrolls once it is taller than the screen (TV: 960×540 dp). Shorter pages stay
     * centred. It scrolls with the focus by itself.
     */
    static android.view.View scrollPage(android.app.Activity a, android.view.View column, int widthDp) {
        android.widget.ScrollView scroll = new android.widget.ScrollView(a);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipChildren(false);
        android.widget.FrameLayout inner = new android.widget.FrameLayout(a);
        inner.setClipChildren(false);
        inner.setClipToPadding(false);
        inner.setPadding(0, dp(a, 32), 0, dp(a, 32));
        inner.addView(column, new android.widget.FrameLayout.LayoutParams(dp(a, widthDp),
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER));
        scroll.addView(inner, new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        return scroll;
    }
}
