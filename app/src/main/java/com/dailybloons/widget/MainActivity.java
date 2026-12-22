package com.dailybloons.widget;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;
import static com.dailybloons.widget.LessonViews.*;

public class MainActivity extends Activity {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);
    private static final DateTimeFormatter PAST = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private LessonViews ui;
    private ScrollView scroll;
    private LocalDate selected;
    private LocalDate opened;
    private String alternative;
    private boolean costsOpen;
    private boolean notesOpen;
    private boolean pairingOpen;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(PAGE);
        getWindow().setNavigationBarColor(PAGE);
        ui = new LessonViews(this);
        opened = LocalDate.now();
        selected = state == null ? opened : LocalDate.parse(state.getString("date", opened.toString()));
        if (state != null) {
            alternative = state.getString("alternative");
            costsOpen = state.getBoolean("costs");
            notesOpen = state.getBoolean("notes");
            pairingOpen = state.getBoolean("pairings");
        }
        render();
        if (state != null) scroll.post(() -> scroll.scrollTo(0, state.getInt("scroll")));
    }

    @Override protected void onResume() {
        super.onResume();
        LocalDate now = LocalDate.now();
        if (opened.equals(now)) return;
        if (selected.equals(opened) || selected.isAfter(now)) selectDay(now);
        else render();
        opened = now;
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("date", selected.toString());
        state.putString("alternative", alternative);
        state.putBoolean("costs", costsOpen);
        state.putBoolean("notes", notesOpen);
        state.putBoolean("pairings", pairingOpen);
        state.putInt("scroll", scroll.getScrollY());
    }

    private void selectDay(LocalDate day) {
        selected = day;
        showPath(null);
    }

    private void showPath(String path) {
        alternative = path;
        costsOpen = false;
        notesOpen = false;
        pairingOpen = false;
        render();
    }

    @Override public void onBackPressed() {
        if (alternative != null) showPath(null);
        else super.onBackPressed();
    }

    private void render() {
        JSONObject daily = Data.forDay(this, selected);
        JSONObject item = daily;
        if (alternative != null) {
            for (JSONObject candidate : Data.alternatives(this, daily)) {
                if (alternative.equals(candidate.optString("path"))) item = candidate;
            }
            if (item == daily) alternative = null;
        }
        setTitle(item.optString("name") + " · Daily Bloons");
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(PAGE);
        scroll.setClipToPadding(false);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout frame = ui.stack();
        frame.setGravity(Gravity.CENTER_HORIZONTAL);
        ui.pad(frame, ui.margin, 4, ui.margin, 24);
        scroll.addView(frame, MATCH_PARENT, WRAP_CONTENT);
        setContentView(scroll);

        LinearLayout page = ui.stack();
        frame.addView(page, ui.dp(ui.wide ? ui.width * 2 + 16 : ui.width), WRAP_CONTENT);
        ui.add(page, navigation(), 0);
        LinearLayout left = page;
        LinearLayout right = page;
        if (ui.wide) {
            LinearLayout halves = ui.row();
            halves.setGravity(Gravity.TOP);
            ui.add(page, halves, 0);
            left = ui.stack();
            right = ui.stack();
            halves.addView(left, ui.dp(ui.width), WRAP_CONTENT);
            halves.addView(new View(this), ui.dp(16), 1);
            halves.addView(right, ui.dp(ui.width), WRAP_CONTENT);
        }
        ui.add(left, overview(item), 7);
        ui.add(left, changeTable(item), 10);
        ui.add(right, playTip(item), ui.wide ? 7 : 10);
        ui.add(right, comparisons(item, daily), 14);
        ui.add(right, footer(item), 6);
    }

    private View navigation() {
        LinearLayout nav = ui.row();
        boolean today = selected.equals(LocalDate.now());
        if (alternative != null) {
            TextView back = ui.strong("←  Back to lesson", 15, BLUE);
            back.setGravity(Gravity.CENTER_VERTICAL);
            ui.pad(back, 6, 0, 0, 0);
            ui.touch(back, null, v -> showPath(null));
            ui.flex(nav, back);
            nav.addView(ui.strong("Other path", 14, MUTED));
            return nav;
        }
        nav.addView(pager(false, true));
        TextView date = ui.strong((today ? "Today  ·  " : "") + selected.format(today ? DATE : PAST),
                15, INK);
        date.setGravity(Gravity.CENTER);
        ui.flex(nav, date);
        nav.addView(pager(true, !today));
        return nav;
    }

    private View pager(boolean forward, boolean enabled) {
        TextView arrow = ui.text(forward ? "›" : "‹", 29, enabled ? BLUE : 0xff596676);
        arrow.setGravity(Gravity.CENTER);
        arrow.setBackground(ui.rounded(SURFACE, 0, 15));
        arrow.setLayoutParams(new LinearLayout.LayoutParams(ui.dp(48), ui.dp(48)));
        ui.touch(arrow, forward ? "Next day" : "Previous day",
                v -> selectDay(selected.plusDays(forward ? 1 : -1)));
        arrow.setEnabled(enabled);
        return arrow;
    }

    private View overview(JSONObject item) {
        LinearLayout card = ui.stack();
        GradientDrawable shade = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff22374b, SURFACE, 0xff18222e});
        shade.setCornerRadius(ui.dp(22));
        shade.setStroke(ui.dp(1), 0xff324455);
        card.setBackground(shade);
        LinearLayout hero = ui.row();
        ui.pad(hero, 12, 14, 14, 13);
        int size = ui.width < 325 || ui.scale > 1.25f ? 84 : ui.width < 375 ? 100 : 112;
        ImageView art = ui.portrait(item, size);
        GradientDrawable glow = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0x5548b0df, Color.TRANSPARENT});
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        glow.setGradientRadius(ui.dp(size * 0.53f));
        art.setBackground(glow);
        hero.addView(art);
        LinearLayout identity = ui.stack();
        ui.pad(identity, 12, 0, 0, 0);
        int room = ui.width - size - 38;
        TextView path = ui.display(item.optString("path"), 21, GOLD);
        TextView tower = ui.strong(item.optString("tower"), 14, BLUE);
        if (path.getPaint().measureText(path.getText().toString())
                + tower.getPaint().measureText(tower.getText().toString()) < ui.dp(room - 13)) {
            LinearLayout first = ui.row();
            first.addView(path);
            ui.pad(tower, 10, 0, 0, 0);
            ui.flex(first, tower);
            ui.add(identity, first, 0);
        } else {
            ui.add(identity, path, 0);
            ui.add(identity, tower, 1);
        }
        TextView title = ui.display(item.optString("name"), 27, INK);
        ui.fitWords(title, room);
        ui.add(identity, title, 4);
        String location = item.optString("cls") + " · " + item.optString("placement");
        String footprint = "Footprint " + item.optString("footprint");
        TextView meta = ui.text(location + " · " + footprint, 13, SOFT);
        if (measured(meta, meta.getText().toString()) > ui.dp(room)) {
            meta.setText(location + "\n" + footprint);
        }
        ui.add(identity, meta, 5);
        ui.flex(hero, identity);
        ui.add(card, hero, 0);
        ui.divider(card, 14, 0);

        LinearLayout prices = ui.row();
        ui.pad(prices, 8, 10, 8, 11);
        boolean largeType = ui.width < 205 * ui.scale;
        LinearLayout metrics = largeType ? ui.stack() : ui.row();
        metric(metrics, Data.perFarm(item) ? "Per Farm" : "Upgrade",
                Data.money(Data.cost(item)), GREEN, largeType);
        metric(metrics, "Total cost", Data.totalPrice(this, item), INK, largeType);
        metric(metrics, "Rating", Data.rating(item), GOLD, largeType);
        ui.flex(prices, metrics);

        LinearLayout breakdown = costDetails(item);
        TextView toggle = ui.strong(costsOpen ? "−" : "+", 20, BLUE);
        toggle.setGravity(Gravity.CENTER);
        prices.addView(toggle, ui.dp(25), WRAP_CONTENT);
        prices.setTag("costs");
        ui.touch(prices, null, v -> {
            costsOpen = !costsOpen;
            toggle.setText(costsOpen ? "−" : "+");
            breakdown.setVisibility(costsOpen ? View.VISIBLE : View.GONE);
            priceDescription(prices, item);
        });
        priceDescription(prices, item);
        ui.add(card, prices, 0);
        ui.add(card, breakdown, 0);
        return card;
    }

    private void priceDescription(View prices, JSONObject item) {
        prices.setContentDescription("Upgrade " + Data.price(item) + ", total from base "
                + Data.totalPrice(this, item) + ", rating " + Data.rating(item)
                + (costsOpen ? ". Hide price breakdown" : ". Show price breakdown"));
    }

    private void metric(LinearLayout metrics, String label, String value, int ink, boolean largeType) {
        LinearLayout block = largeType ? ui.row() : ui.stack();
        TextView number = ui.display(value, largeType ? 16 : 19, ink);
        TextView caption = ui.text(label, 12, SOFT);
        if (largeType) {
            ui.pad(block, 6, 0, 7, 0);
            ui.fitWords(number, (ui.width - 60) / 2);
            ui.flex(block, caption);
            block.addView(number);
            ui.add(metrics, block, metrics.getChildCount() == 0 ? 0 : 5);
        } else {
            block.setGravity(Gravity.CENTER);
            number.setGravity(Gravity.CENTER);
            caption.setGravity(Gravity.CENTER);
            ui.fitWords(number, (ui.width - 64) / 3);
            ui.fitWords(caption, (ui.width - 46) / 3);
            block.addView(number);
            block.addView(caption);
            ui.flex(metrics, block);
        }
    }

    private LinearLayout costDetails(JSONObject item) {
        LinearLayout box = ui.stack();
        ui.pad(box, 16, 0, 16, 13);
        ui.divider(box, 0, 0);
        ui.add(box, ui.strong("Build cost on Medium", 13, BLUE), 11);
        costLine(box, "Base " + item.optString("tower"), Data.money(item.optInt("baseCost")));
        for (JSONObject step : Data.pathSteps(this, item)) {
            costLine(box, step.optString("path") + "   " + step.optString("name"), Data.price(step));
        }
        if (Data.extraCosts(item)) {
            String note = Data.perFarm(item) ? "Assumes one Farm. Each extra Farm adds $5,000. Buying the Farms costs extra."
                    : "Beast Handler".equals(item.optString("tower")) ? "Excludes the three additional tier 4 Handlers needed to merge."
                    : "Sacrificed towers cost extra.";
            ui.add(box, ui.paragraph(note, GOLD), 10);
        }
        box.setTag("breakdown");
        box.setVisibility(costsOpen ? View.VISIBLE : View.GONE);
        return box;
    }

    private void costLine(LinearLayout parent, String label, String value) {
        LinearLayout line = ui.row();
        ui.flex(line, ui.text(label, 13, SOFT));
        TextView cost = ui.strong(value, 13, INK);
        ui.pad(cost, 10, 0, 0, 0);
        line.addView(cost);
        ui.add(parent, line, 7);
    }

    private LinearLayout panel() {
        LinearLayout panel = ui.stack();
        panel.setBackground(ui.rounded(SURFACE, EDGE, 19));
        ui.pad(panel, 15, 13, 15, 14);
        return panel;
    }

    private View changeTable(JSONObject item) {
        LinearLayout table = panel();
        table.setTag("changes");
        JSONArray changes = item.optJSONArray("changes");
        String before = Data.previousPath(item);
        String after = item.optString("path");
        TextView probe = ui.strong("", 15, INK);
        int oldWidth = ui.dp(39);
        int newWidth = ui.dp(39);
        for (int i = 0; i < changes.length(); i++) {
            JSONObject change = changes.optJSONObject(i);
            if (!change.has("from")) continue;
            oldWidth = Math.max(oldWidth, measured(probe, change.optString("from")));
            newWidth = Math.max(newWidth, measured(probe, change.optString("to")));
        }
        TextView title = ui.display("What changes", 18, INK);
        TextView paths = ui.strong(before + "  →  " + after, 13, BLUE);
        paths.setContentDescription("Compared with " + before + ", upgrading to " + after);
        int inner = ui.dp(ui.width - 30);
        if (measured(title, title.getText().toString()) + measured(paths, paths.getText().toString())
                + ui.dp(8) <= inner) {
            LinearLayout header = ui.row();
            ui.flex(header, title);
            header.addView(paths);
            ui.add(table, header, 0);
        } else {
            ui.add(table, title, 0);
            ui.add(table, paths, 2);
        }

        // A wide value in one row should not force all the other numbers onto a second line.
        boolean compact = inner - oldWidth - newWidth - ui.dp(34) < ui.dp(104 * ui.scale);
        int arrowWidth = Math.max(ui.dp(28), measured(probe, "→") + ui.dp(9));
        for (int i = 0; i < changes.length(); i++) {
            JSONObject change = changes.optJSONObject(i);
            String label = change.optString("label");
            String old = change.optString("from");
            String result = change.optString("to");
            TextView value = ui.strong(result, 15, Changes.color(change));
            value.setTag("after-" + i);
            TextView name = ui.text(label, 14, SOFT);
            int left = compact ? measured(probe, old) + ui.dp(3) : oldWidth;
            int right = compact ? measured(value, result) + ui.dp(3) : newWidth;
            int numbersWidth = old.isEmpty() ? measured(value, result) : left + right + arrowWidth;
            boolean vertical = (compact || old.isEmpty())
                    && measured(name, label) + numbersWidth + ui.dp(10) > inner;
            LinearLayout row = vertical ? ui.stack() : ui.row();
            row.setContentDescription(Changes.spoken(change));
            row.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
            String relative = Changes.relative(change);
            TextView delta = ui.strong(relative, 11.5f, Changes.color(change));
            int labelWidth = measured(name, label) + measured(delta, relative) + ui.dp(26);
            if (!relative.isEmpty() && labelWidth <= (vertical ? inner : inner - numbersWidth)) {
                LinearLayout caption = ui.row();
                ui.pad(name, 0, 0, 7, 0);
                caption.addView(name);
                ui.pad(delta, 5, 2, 5, 2);
                delta.setBackground(ui.rounded(0x22000000 | (Changes.color(change) & 0x00ffffff), 0, 6));
                caption.addView(delta);
                if (vertical) ui.add(row, caption, 0);
                else ui.flex(row, caption);
            } else if (vertical) {
                ui.add(row, name, 0);
            } else {
                ui.flex(row, name);
            }
            if (old.isEmpty()) {
                value.setGravity(vertical ? Gravity.START : Gravity.END);
                if (vertical) ui.add(row, value, 2);
                else row.addView(value);
            } else {
                LinearLayout numbers = ui.row();
                TextView previous = ui.text(old, 15, Changes.OLD);
                TextView arrow = ui.strong("→", 16, MUTED);
                arrow.setGravity(Gravity.CENTER);
                previous.setGravity(vertical ? Gravity.START : Gravity.CENTER);
                value.setGravity(vertical ? Gravity.START : Gravity.CENTER);
                if (numbersWidth > inner) {
                    // Keep the entire comparison together even with maximum Android font scaling.
                    float factor = (inner - arrowWidth - ui.dp(6)) / (float) (left + right);
                    previous.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, previous.getTextSize() * factor);
                    value.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, value.getTextSize() * factor);
                }
                numbers.addView(previous, vertical ? WRAP_CONTENT : left, WRAP_CONTENT);
                numbers.addView(arrow, arrowWidth, WRAP_CONTENT);
                numbers.addView(value, vertical ? WRAP_CONTENT : right, WRAP_CONTENT);
                if (vertical) ui.add(row, numbers, 3);
                else row.addView(numbers);
            }
            ui.add(table, row, i == 0 ? 10 : 8);
        }
        ui.divider(table, 0, 12);
        ui.add(table, ui.paragraph(item.optString("detail"), SOFT), 10);
        return table;
    }

    private int measured(TextView view, String text) {
        return (int) Math.ceil(view.getPaint().measureText(text)) + ui.dp(3);
    }

    private View playTip(JSONObject item) {
        LinearLayout card = ui.stack();
        card.setBackground(ui.rounded(0xff28251f, 0xff4a3e28, 17));
        ui.pad(card, 15, 12, 15, 13);
        ui.add(card, ui.display("How to use it", 17, GOLD), 0);
        ui.add(card, ui.paragraph(item.optString("tip"), 0xffffead0), 5);
        JSONObject pairing = Data.pairing(this, item);
        if (pairing != null) {
            TextView more = ui.strong(pairingOpen ? "Hide pairings  −" : "More pairings  +", 14, GOLD);
            more.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout details = ui.stack();
            ui.add(details, ui.paragraph(pairing.optString("advice"), SOFT), 2);
            ui.add(details, link("Pairing guide", pairing.optString("source")), 4);
            details.setVisibility(pairingOpen ? View.VISIBLE : View.GONE);
            ui.touch(more, null, v -> {
                pairingOpen = !pairingOpen;
                details.setVisibility(pairingOpen ? View.VISIBLE : View.GONE);
                more.setText(pairingOpen ? "Hide pairings  −" : "More pairings  +");
            });
            ui.add(card, more, 1);
            ui.add(card, details, 0);
            ui.pad(card, 15, 12, 15, 5);
        }
        return card;
    }

    private View comparisons(JSONObject item, JSONObject daily) {
        LinearLayout box = ui.stack();
        LinearLayout header = ui.row();
        ui.pad(header, 2, 0, 2, 0);
        ui.flex(header, ui.display("Other paths", 18, INK));
        header.addView(ui.strong("Tier " + item.optInt("tier"), 13, MUTED));
        ui.add(box, header, 0);

        LinearLayout options = ui.stack();
        options.setBackground(ui.rounded(SURFACE, EDGE, 18));
        for (JSONObject other : Data.alternatives(this, item)) {
            if (options.getChildCount() > 0) ui.divider(options, 12, 0);
            ui.add(options, alternativeRow(other, item, daily), 0);
        }
        ui.add(box, options, 9);
        return box;
    }

    private View alternativeRow(JSONObject other, JSONObject item, JSONObject daily) {
        LinearLayout row = ui.row();
        ui.pad(row, 10, 12, 13, 12);
        int size = ui.width < 330 || ui.scale > 1.3f ? 46 : 56;
        row.addView(ui.portrait(other, size));
        LinearLayout text = ui.stack();
        ui.pad(text, 11, 0, 0, 0);
        LinearLayout summary = ui.row();
        TextView name = ui.strong(other.optString("name"), 15, INK);
        ui.fitWords(name, ui.width - 96 - size);
        ui.flex(summary, name);
        TextView score = ui.strong(Data.rating(other), 14, GOLD);
        ui.pad(score, 6, 0, 0, 0);
        summary.addView(score);
        ui.add(text, summary, 0);
        SpannableStringBuilder costs = new SpannableStringBuilder();
        Changes.append(costs, other.optString("path"), BLUE, true);
        String total = Data.totalPrice(this, other);
        TextView probe = ui.text("", 12.5f, SOFT);
        int available = ui.dp(ui.width - 34 - size);
        boolean split = measured(probe, costs + "  ·  " + total + " total") > available - ui.dp(4);
        costs.append(split ? "\n" : "  ·  ").append(total).append("\u00a0total");
        if (!Data.extraCosts(other) && !Data.extraCosts(item)) {
            int difference = Data.total(this, other) - Data.total(this, item);
            String delta = difference == 0 ? "Same cost" :
                    Data.money(Math.abs(difference)) + (difference < 0 ? " less" : " more");
            boolean wraps = split || measured(probe, costs + "  ·  " + delta) > available - ui.dp(5);
            costs.append(wraps ? "\n" : "  ·  ");
            Changes.append(costs, delta.replace(' ', '\u00a0'), difference < 0 ? GREEN :
                    difference > 0 ? Changes.LOSS : MUTED, false);
        }
        ui.add(text, ui.text(costs, 12.5f, SOFT), 4);
        ui.add(text, ui.text(other.optString("brief"), 13.5f, SOFT), 4);
        ui.flex(row, text);
        String path = other.optString("path");
        row.setTag("compare-" + path);
        ui.touch(row, "Compare " + other.optString("name") + ", " + path + ", "
                + Data.rating(other) + ", " + total + " total. " + other.optString("brief"),
                v -> showPath(path.equals(daily.optString("path")) ? null : path));
        return row;
    }

    private View footer(JSONObject item) {
        LinearLayout bottom = ui.stack();
        LinearLayout info = ui.stack();
        ui.pad(info, 4, 0, 4, 10);
        ui.add(info, ui.paragraph("Prices use Medium difficulty. Totals include the base tower and every upgrade on the path, without discounts or crosspaths.", SOFT), 0);
        ui.add(info, ui.paragraph("Ratings compare the three paths at this tier on a 1–7 scale. Map layout, Monkey Knowledge and support can change the best choice.", MUTED), 8);
        ui.add(info, ui.paragraph("Stats assume no buffs or Monkey Knowledge unless stated. Some times are rounded.", MUTED), 8);
        ui.add(info, link("Tower source", item.optString("source")), 4);
        ui.add(info, link("Strategy and stat sources",
                "https://github.com/ArchKeyboard734/DailyMonkeyWidget/blob/main/docs/strategy.md"), 0);
        info.setVisibility(notesOpen ? View.VISIBLE : View.GONE);

        TextView expand = ui.strong(notesOpen ? "Prices, ratings & sources  −" : "Prices, ratings & sources  +", 14, MUTED);
        ui.pad(expand, 4, 0, 4, 0);
        expand.setGravity(Gravity.CENTER_VERTICAL);
        ui.touch(expand, null, v -> {
            notesOpen = !notesOpen;
            info.setVisibility(notesOpen ? View.VISIBLE : View.GONE);
            expand.setText(notesOpen ? "Prices, ratings & sources  −" : "Prices, ratings & sources  +");
        });
        ui.add(bottom, expand, 0);
        ui.add(bottom, info, 0);
        if (!selected.equals(LocalDate.now()) || alternative != null) {
            ui.add(bottom, ui.action("Today’s upgrade", false, v -> selectDay(LocalDate.now())), 4);
        }
        ui.add(bottom, ui.action("Add home screen widget", true, v -> pinWidget()), 8);
        return bottom;
    }

    private View link(String label, String url) {
        TextView link = ui.strong(label + "  ↗", 14, BLUE);
        link.setGravity(Gravity.CENTER_VERTICAL);
        ui.touch(link, label, v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "Open links with a browser to read the guide.", Toast.LENGTH_SHORT).show();
            }
        });
        return link;
    }

    private void pinWidget() {
        AppWidgetManager manager = AppWidgetManager.getInstance(this);
        if (!manager.isRequestPinAppWidgetSupported()
                || !manager.requestPinAppWidget(new ComponentName(this, DailyWidget.class), null, null)) {
            Toast.makeText(this, "Long-press your home screen, choose Widgets and find Daily Bloons.",
                    Toast.LENGTH_LONG).show();
        }
    }
}
