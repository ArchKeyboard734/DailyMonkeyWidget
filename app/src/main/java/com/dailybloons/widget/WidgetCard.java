package com.dailybloons.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.SpannableStringBuilder;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

final class WidgetCard {
    private static final int GOLD = 0xffffce6b;
    private static final int MINT = 0xff9ae5ba;
    private final Context context;
    private final RemoteViews views;
    private final float density;
    private final float fontScale;
    private final TextPaint display = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final TextPaint body = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final int width;
    private final int height;
    private final int room;
    private final int padding;
    private String compactPlacement;
    private boolean featuredStatsVisible;

    WidgetCard(Context context, int widthDp, int heightDp) {
        this.context = context;
        views = new RemoteViews(context.getPackageName(), R.layout.widget);
        density = context.getResources().getDisplayMetrics().density;
        fontScale = context.getResources().getConfiguration().fontScale;
        display.setTypeface(context.getResources().getFont(R.font.luckiest_guy));
        width = Math.max(100, Math.min(600, widthDp));
        height = Math.max(90, heightDp);
        padding = dp(Math.min(width, height) >= 190 ? 12 : Math.min(width, height) >= 130 ? 9 : 6);
        room = dp(width) - 2 * padding;
        views.setViewPadding(R.id.card, padding, padding, padding, padding);
    }

    private int dp(float value) {
        return Math.round(value * density);
    }

    private int textSize(float size) {
        return dp(size * fontScale);
    }

    // The launcher can substitute its own fonts. Draw the display type here and
    // retain the original string as an accessibility label on each image.
    private Bitmap label(String text, int color, float size, int maxWidth, int maxLines, int maxHeight) {
        display.setColor(color);
        display.setTextSize(size);
        float longest = 1;
        for (String word : text.split(" ")) longest = Math.max(longest, display.measureText(word));
        int available = Math.max(1, maxWidth - dp(4));
        if (longest > available) display.setTextSize(size * available / longest);
        StaticLayout layout;
        do {
            layout = StaticLayout.Builder.obtain(text, 0, text.length(), display, available)
                    .setIncludePad(false)
                    .setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED)
                    .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                    .build();
            if (layout.getLineCount() <= maxLines && layout.getHeight() <= maxHeight) break;
            if (display.getTextSize() <= dp(8)) break;
            display.setTextSize(display.getTextSize() - 1);
        } while (true);

        Rect bounds = new Rect();
        int right = 0;
        int left = 0;
        int top = Integer.MAX_VALUE;
        int bottom = 0;
        for (int i = 0; i < layout.getLineCount(); i++) {
            display.getTextBounds(text, layout.getLineStart(i), layout.getLineEnd(i), bounds);
            left = Math.min(left, bounds.left);
            right = Math.max(right, bounds.right);
            top = Math.min(top, layout.getLineBaseline(i) + bounds.top);
            bottom = Math.max(bottom, layout.getLineBaseline(i) + bounds.bottom);
        }
        Bitmap result = Bitmap.createBitmap(right - left + dp(2), bottom - top + dp(2), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        canvas.translate(dp(1) - left, dp(1) - top);
        layout.draw(canvas);
        return result;
    }

    private void showLabel(int id, String text, Bitmap bitmap) {
        views.setImageViewBitmap(id, bitmap);
        views.setContentDescription(id, text);
    }

    private int header(JSONObject upgrade) {
        String path = Data.text(upgrade, "path");
        String rating = Data.rating(upgrade);
        String cost = Data.price(upgrade);
        int gap = dp(width < 185 ? 5 : 9);
        float size = Math.min(textSize(width < 240 ? 13 : 16), dp(19));
        display.setTextSize(size);
        float needed = display.measureText(path) * 1.3f + display.measureText(rating) + display.measureText(cost);
        size *= Math.min(1f, (room - gap * 2 - dp(7)) / needed);
        Bitmap pathImage = label(path, GOLD, size * 1.3f, room, 1, dp(36));
        Bitmap ratingImage = label(rating, GOLD, size, room, 1, dp(36));
        Bitmap priceImage = label(cost, MINT, size, room, 1, dp(36));
        showLabel(R.id.path, path, pathImage);
        showLabel(R.id.rating, rating, ratingImage);
        showLabel(R.id.price, cost, priceImage);
        views.setViewPadding(R.id.price, gap, 0, 0, 0);

        int remaining = room - pathImage.getWidth() - ratingImage.getWidth() - priceImage.getWidth() - gap;
        String terrain = Data.text(upgrade, "placement");
        String footprint = Data.text(upgrade, "footprint");
        String full = terrain + " · Footprint " + footprint;
        int metaSize = textSize(width < 240 ? 10 : 11);
        views.setTextViewTextSize(R.id.placement, TypedValue.COMPLEX_UNIT_PX, metaSize);
        body.setTextSize(metaSize);
        for (String item : new String[]{full, terrain + " · Size " + footprint, "Size " + footprint, terrain, ""}) {
            if (body.measureText(item) + dp(8) <= remaining || item.isEmpty()) {
                compactPlacement = item.isEmpty() ? full : null;
                views.setTextViewText(R.id.placement, item);
                break;
            }
        }
        return Math.max(pathImage.getHeight(), (int) Math.ceil(metaSize * 1.25f));
    }

    private StaticLayout measure(CharSequence text, int pixels, int available) {
        body.setTextSize(pixels);
        return StaticLayout.Builder.obtain(text, 0, text.length(), body, Math.max(1, available - dp(2)))
                .setIncludePad(false)
                .setBreakStrategy(Layout.BREAK_STRATEGY_BALANCED)
                .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
                .build();
    }

    private int singleLineSize(String text, int size, int available) {
        body.setTextSize(size);
        int limit = Math.max(1, available - dp(3));
        while (size > 1 && body.measureText(text) > limit) body.setTextSize(--size);
        return size;
    }

    private int comparisons(List<JSONObject> alternatives, int space) {
        views.removeAllViews(R.id.rows);
        int rowHeight = textSize(14) + dp(5);
        int heading = textSize(13) + dp(5);
        boolean both = space >= 2 * rowHeight + heading + dp(1) && alternatives.size() > 1;
        boolean portraits = both && width >= 265 && height >= 260
                && space >= heading + dp(1) + 2 * (dp(9) + Math.max(dp(32), textSize(28)));
        if (portraits) rowHeight = Math.max(dp(32), textSize(14)) + dp(9);
        int rowWidth = room - (portraits ? dp(40) : 0);
        int detailLines = 1;
        for (JSONObject alt : alternatives) {
            if (singleLineSize(Data.text(alt, "brief"), textSize(11), rowWidth) < textSize(9.5f)) detailLines = 2;
        }
        int detailHeight = (1 + detailLines) * textSize(14) + dp(portraits ? 9 : 5) - rowHeight;
        detailHeight = Math.max(0, detailHeight);
        boolean details = both && space >= 2 * (rowHeight + detailHeight) + heading + dp(1);
        boolean visible = !alternatives.isEmpty() && width >= 180 && space >= rowHeight + dp(1);
        views.setViewVisibility(R.id.comparisons, visible ? View.VISIBLE : View.GONE);
        if (!visible) return 0;
        views.setViewVisibility(R.id.alternatives_label, both ? View.VISIBLE : View.GONE);
        views.setViewPadding(R.id.alternatives_label, 0, dp(5), 0, 0);
        int priceWidth = 0;
        body.setTextSize(textSize(11));
        body.setTypeface(Typeface.DEFAULT_BOLD);
        for (JSONObject alternative : alternatives) {
            priceWidth = Math.max(priceWidth, (int) Math.ceil(body.measureText(Data.price(alternative))));
        }
        int count = both ? 2 : 1;
        for (int i = 0; i < count; i++) {
            JSONObject alternative = alternatives.get(i);
            RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.comparison);
            String path = (both ? "" : "Alt  ") + Data.text(alternative, "path");
            String name = Data.text(alternative, "name");
            String rating = Data.rating(alternative);
            String cost = Data.price(alternative);
            int free = rowWidth - dp(21) - Math.round(body.measureText(path)) - priceWidth;
            int priceInset = priceWidth - Math.round(body.measureText(cost)) + dp(8);
            body.setTypeface(Typeface.DEFAULT);
            float nameWidth = body.measureText(name);
            boolean fitsPrice = nameWidth * 0.87f <= free;
            if (!fitsPrice) free += priceWidth + dp(8);
            int nameSize = singleLineSize(name, textSize(11), free);
            body.setTypeface(Typeface.DEFAULT_BOLD);
            body.setTextSize(textSize(11));
            boolean fitsRating = fitsPrice && nameWidth + body.measureText(rating) + dp(3) <= free;
            row.setTextViewTextSize(R.id.other_name, TypedValue.COMPLEX_UNIT_PX, nameSize);
            row.setViewVisibility(R.id.other_price, fitsPrice ? View.VISIBLE : View.GONE);
            row.setViewPadding(R.id.row, 0, dp(portraits ? 9 : 5), 0, 0);
            row.setViewVisibility(R.id.other_art, portraits ? View.VISIBLE : View.GONE);
            if (portraits) row.setImageViewBitmap(R.id.other_art, Data.image(context, alternative, dp(32)));
            row.setTextViewText(R.id.other_path, path);
            row.setTextViewText(R.id.other_name, name);
            row.setTextViewText(R.id.other_rating, rating);
            row.setViewVisibility(R.id.other_rating, fitsRating ? View.VISIBLE : View.GONE);
            row.setTextViewText(R.id.other_price, cost);
            row.setViewPadding(R.id.other_price, priceInset, 0, 0, 0);
            row.setViewVisibility(R.id.other_use, details ? View.VISIBLE : View.GONE);
            if (details) {
                String benefit = Data.text(alternative, "brief");
                body.setTypeface(Typeface.DEFAULT);
                int size = detailLines == 1 ? singleLineSize(benefit, textSize(11), rowWidth) : textSize(11);
                row.setTextViewTextSize(R.id.other_use, TypedValue.COMPLEX_UNIT_PX, size);
                row.setInt(R.id.other_use, "setMaxLines", detailLines);
                row.setTextViewText(R.id.other_use, benefit);
                body.setTypeface(Typeface.DEFAULT_BOLD);
                body.setTextSize(textSize(11));
            }
            views.addView(R.id.rows, row);
        }
        body.setTypeface(Typeface.DEFAULT);
        return dp(1) + (both ? heading : 0) + count * (rowHeight + (details ? detailHeight : 0));
    }

    // Reserve room only for complete tips and stat lines. Keep spare space for the portrait.
    private int facts(JSONObject upgrade, int space, boolean primaryStat) {
        String tip = Data.text(upgrade, "tip");
        int gap = dp(6);
        StaticLayout tipLayout = measure(tip, textSize(11), room);
        boolean showTip = width >= 180 && !tip.isEmpty() && tipLayout.getLineCount() <= 3
                && space >= gap + tipLayout.getHeight() + dp(2);
        views.setViewVisibility(R.id.extra_stats, showTip ? View.VISIBLE : View.GONE);
        if (showTip) {
            views.setViewPadding(R.id.extra_stats, 0, 0, 0, gap);
            views.setTextViewText(R.id.extra_stats, tip);
            space -= gap + tipLayout.getHeight() + dp(2);
        }
        CharSequence extra = compactPlacement;
        boolean includesStats = false;
        if (width >= 180) {
            JSONArray changes = upgrade.optJSONArray("changes");
            SpannableStringBuilder stats = new SpannableStringBuilder();
            boolean paired = !upgrade.optString("feature").isEmpty();
            if (changes != null && (primaryStat || paired)) {
                for (int i = primaryStat ? 1 : 0; i < changes.length(); i++) {
                    JSONObject change = changes.optJSONObject(i);
                    // The feature line already names the new ability. Give extra space to numbers.
                    if (paired && i > 0 && !change.optString("to").matches(".*[0-9].*")) continue;
                    CharSequence next = Changes.summary(change);
                    if (Layout.getDesiredWidth(next, statPaint()) > room - dp(4)) continue;
                    if (stats.length() > 0) {
                        if (Layout.getDesiredWidth(stats, statPaint()) + Layout.getDesiredWidth(next, statPaint())
                                + dp(18) > room) break;
                        stats.append("   ·   ");
                    }
                    stats.append(next);
                }
            }
            includesStats = stats.length() > 0;
            if (!includesStats) {
                stats.append("Total from base  ");
                Changes.append(stats, Data.totalPrice(context, upgrade), MINT, true);
            }
            extra = stats;
        }
        if (extra == null) extra = "";
        StaticLayout extras = measure(extra, textSize(11), room);
        boolean showExtra = extra.length() > 0 && extras.getLineCount() == 1
                && space >= gap + extras.getHeight() + dp(2);
        views.setViewVisibility(R.id.additional_fact, showExtra ? View.VISIBLE : View.GONE);
        featuredStatsVisible = showExtra && includesStats;
        if (showExtra) {
            views.setViewPadding(R.id.additional_fact, 0, 0, 0, gap);
            views.setTextViewText(R.id.additional_fact, extra);
            space -= gap + extras.getHeight() + dp(2);
        }
        return space;
    }

    private TextPaint statPaint() {
        body.setTextSize(textSize(11));
        return body;
    }

    RemoteViews bind(JSONObject upgrade, List<JSONObject> alternatives) {
        int area = dp(height) - padding * 2 - header(upgrade);
        boolean inline = width >= 240 && area >= dp(67);
        int target = Math.min(area, dp(36) + textSize(inline ? 31 : 33));
        int extra = area - target;
        extra -= comparisons(alternatives, extra);
        JSONArray changes = upgrade.optJSONArray("changes");
        JSONObject first = changes == null ? null : changes.optJSONObject(0);
        // Keep the compact explanation for abilities and other effects without a previous value.
        String feature = upgrade.optString("feature");
        boolean primaryStat = feature.isEmpty() && first != null && first.has("from") && width >= 180
                && Layout.getDesiredWidth(Changes.summary(first), statPaint()) <= room - dp(3);
        int main = target + facts(upgrade, extra, primaryStat);
        int gap = dp(width < 180 ? 5 : 8);
        int iconSize = Math.min(dp(94), Math.round(room * (inline ? 0.30f : 0.38f)));
        iconSize = Math.min(iconSize, main - dp(6));
        Bitmap art = Data.image(context, upgrade, iconSize);
        views.setViewVisibility(R.id.art, art == null ? View.GONE : View.VISIBLE);
        if (art != null) {
            views.setImageViewBitmap(R.id.art, art);
            views.setViewPadding(R.id.art, 0, dp(3), 0, dp(3));
        }
        int titleWidth = room;
        if (art != null) {
            titleWidth -= art.getWidth() + gap;
            views.setViewPadding(R.id.identity, gap, 0, 0, 0);
        }
        String tower = Data.text(upgrade, "tower");
        String name = Data.text(upgrade, "name");
        int towerSize = singleLineSize(tower, textSize(11), titleWidth);
        views.setTextViewTextSize(R.id.tower, TypedValue.COMPLEX_UNIT_PX, towerSize);
        views.setTextViewText(R.id.tower, tower);

        int effect = inline ? R.id.inline_effect : R.id.full_effect;
        views.setViewVisibility(R.id.inline_effect, inline ? View.VISIBLE : View.GONE);
        views.setViewVisibility(R.id.full_effect, inline ? View.GONE : View.VISIBLE);
        CharSequence benefit = primaryStat ? Changes.summary(first) : Data.text(upgrade, "brief");
        int effectWidth = inline ? titleWidth : room;
        int available = main - (int) Math.ceil(towerSize * 1.25f) - dp(10);
        int effectSize = textSize(width < 220 ? 11 : 12);
        int reserve = dp(width < 140 ? 23 : 27);
        boolean combined = false;
        if (!feature.isEmpty() && first != null && width >= 180) {
            if (featuredStatsVisible) {
                benefit = feature;
            } else {
                // On short cards the effect must remain clear even when secondary rows do not fit.
                CharSequence pair = new SpannableStringBuilder(feature).append("\n").append(Changes.summary(first));
                StaticLayout candidate = measure(pair, effectSize, effectWidth);
                if (candidate.getLineCount() == 2 && candidate.getHeight() + reserve <= available) {
                    benefit = pair;
                    combined = true;
                }
            }
        }
        StaticLayout lines = measure(benefit, effectSize, effectWidth);
        while (lines.getHeight() + reserve > available && effectSize > dp(9.5f)) {
            lines = measure(benefit, --effectSize, effectWidth);
        }
        views.setTextViewTextSize(effect, TypedValue.COMPLEX_UNIT_PX, effectSize);
        views.setInt(effect, "setMaxLines", lines.getLineCount());
        views.setTextViewText(effect, benefit);
        views.setContentDescription(effect, combined ? feature + " " + Changes.spoken(first)
                : primaryStat ? Changes.spoken(first) : benefit.toString());
        if (!inline) views.setViewPadding(effect, 0, 0, 0, dp(4));

        int titleSize = width < 160 ? 14 : inline ? 19 : 17;
        int titleHeight = available - lines.getHeight();
        int lineLimit = titleWidth < dp(90) || titleHeight >= dp(46) ? 3 : 2;
        Bitmap title = label(name, Color.WHITE, textSize(titleSize), titleWidth, lineLimit, titleHeight);
        showLabel(R.id.name, name, title);
        views.setViewPadding(R.id.name, 0, dp(2), 0, dp(2));
        return views;
    }
}
