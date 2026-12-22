package com.dailybloons.widget;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.text.Layout;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

/** Shared spacing, typography and touch targets for the expanded lesson. */
final class LessonViews {
    static final int PAGE = 0xff10151e;
    static final int SURFACE = 0xff1a222e;
    static final int EDGE = 0xff2e3b4c;
    static final int INK = 0xfff5f8fc;
    static final int SOFT = 0xffc7d2df;
    static final int MUTED = 0xffa4b5c9;
    static final int GOLD = 0xffffce6b;
    static final int BLUE = 0xff94d8f6;
    static final int GREEN = Changes.GAIN;

    final Activity context;
    final Typeface headline;
    final Typeface medium = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    final float scale;
    final float density;
    final int width;
    final boolean wide;
    final int margin;

    LessonViews(Activity context) {
        this.context = context;
        density = context.getResources().getDisplayMetrics().density;
        scale = context.getResources().getConfiguration().fontScale;
        int screen = context.getResources().getConfiguration().screenWidthDp;
        wide = screen >= 730 && scale <= 1.35f;
        margin = screen < 360 ? 12 : 16;
        int available = screen - 2 * margin;
        width = wide ? Math.min((available - 16) / 2, 510) : Math.min(available, 530);
        headline = context.getResources().getFont(R.font.luckiest_guy);
    }

    int dp(float value) {
        return Math.round(value * density);
    }

    GradientDrawable rounded(int fill, int edge, int radius) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(radius));
        if (edge != 0) shape.setStroke(Math.max(1, dp(1)), edge);
        return shape;
    }

    void touch(View view, String description, View.OnClickListener action) {
        if (description != null) view.setContentDescription(description);
        view.setFocusable(true);
        view.setClickable(true);
        view.setOnClickListener(action);
        view.setMinimumHeight(dp(48));
        view.setForeground(new RippleDrawable(ColorStateList.valueOf(0x33b1ddff), null,
                rounded(Color.WHITE, 0, 14)));
        view.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host,
                    android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(Button.class.getName());
            }
        });
    }

    LinearLayout box(int orientation) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(orientation);
        layout.setBaselineAligned(false);
        if (orientation == LinearLayout.HORIZONTAL) layout.setGravity(Gravity.CENTER_VERTICAL);
        return layout;
    }

    LinearLayout stack() { return box(LinearLayout.VERTICAL); }
    LinearLayout row() { return box(LinearLayout.HORIZONTAL); }

    void pad(View v, int left, int top, int right, int bottom) {
        v.setPadding(dp(left), dp(top), dp(right), dp(bottom));
    }

    void add(LinearLayout parent, View child, int top) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT);
        params.topMargin = dp(top);
        parent.addView(child, params);
    }

    void flex(LinearLayout parent, View child) {
        parent.addView(child, new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1));
    }

    void divider(LinearLayout parent, int inset, int top) {
        View line = new View(context);
        line.setBackgroundColor(EDGE);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(MATCH_PARENT, dp(1));
        params.setMargins(dp(inset), dp(top), dp(inset), 0);
        parent.addView(line, params);
    }

    TextView text(CharSequence content, float size, int ink) {
        TextView t = new TextView(context);
        t.setText(content);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(ink);
        t.setIncludeFontPadding(false);
        t.setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE);
        t.setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED);
        return t;
    }

    TextView strong(CharSequence content, float size, int ink) {
        TextView t = text(content, size, ink);
        t.setTypeface(medium);
        return t;
    }

    TextView display(String content, float size, int ink) {
        TextView t = text(content, size, ink);
        t.setTypeface(headline);
        t.setIncludeFontPadding(true);
        return t;
    }

    TextView paragraph(String content, int color) {
        TextView t = text(content, 14, color);
        t.setLineSpacing(dp(2), 1.04f);
        t.setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY);
        return t;
    }

    TextView action(String label, boolean primary, View.OnClickListener listener) {
        TextView t = strong(label, 14, primary ? PAGE : BLUE);
        t.setGravity(Gravity.CENTER);
        t.setBackground(rounded(primary ? BLUE : SURFACE, primary ? 0 : EDGE, 14));
        pad(t, 12, 12, 12, 12);
        touch(t, null, listener);
        return t;
    }

    ImageView portrait(JSONObject u, int size) {
        ImageView art = new ImageView(context);
        Bitmap bitmap = Data.image(context, u, dp(size));
        art.setImageBitmap(bitmap);
        art.setScaleType(ImageView.ScaleType.FIT_CENTER);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        art.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return art;
    }

    // Fit the longest word without forcing a fixed height or truncating multi-line names.
    void fitWords(TextView view, int availableDp) {
        float longest = 1;
        for (String word : view.getText().toString().split(" +")) {
            longest = Math.max(longest, view.getPaint().measureText(word));
        }
        int limit = dp(Math.max(1, availableDp - 3));
        if (longest > limit) view.setTextSize(TypedValue.COMPLEX_UNIT_PX,
                Math.max(dp(12), view.getTextSize() * limit / longest));
    }
}
