package com.dailybloons.widget;

import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

import org.json.JSONObject;

final class Changes {
    static final int GAIN = 0xff83e5af;
    static final int LOSS = 0xffffa080;
    static final int SHIFT = 0xff91d9f4;
    static final int OLD = 0xffb7c5d5;

    private Changes() {}

    // Benefit is explicit in the catalog. A shorter reload is good, a shorter stun is not.
    static int color(JSONObject change) {
        switch (change.optString("tone")) {
            case "loss": return LOSS;
            case "shift": return SHIFT;
            default: return GAIN;
        }
    }

    static void append(SpannableStringBuilder text, String value, int color, boolean bold) {
        int start = text.length();
        text.append(value);
        text.setSpan(new ForegroundColorSpan(color), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (bold) text.setSpan(new StyleSpan(Typeface.BOLD), start, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }

    static CharSequence summary(JSONObject change) {
        SpannableStringBuilder line = new SpannableStringBuilder();
        line.append(change.optString("label")).append("  ");
        if (change.has("from")) {
            append(line, change.optString("from"), OLD, false);
            line.append("\u00a0→\u00a0");
        }
        append(line, change.optString("to").replace(' ', '\u00a0'), color(change), true);
        return line;
    }

    // Only show a percentage when the two displayed quantities have matching units
    // and imply an exact, small, whole percent. Avoid percentages of percentages.
    static String relative(JSONObject change) {
        String old = change.optString("from");
        String next = change.optString("to");
        if (old.isEmpty() || old.startsWith("$") != next.startsWith("$")
                || old.endsWith("s") != next.endsWith("s")) return "";
        String pattern = "\\$?[0-9][0-9,]*(?:\\.[0-9]+)?s?";
        if (!old.matches(pattern) || !next.matches(pattern)) return "";
        double previous = Double.parseDouble(old.replaceAll("[$,s]", ""));
        double current = Double.parseDouble(next.replaceAll("[$,s]", ""));
        if (previous <= 0 || current <= 0) return "";
        double percent = 100d * (current - previous) / previous;
        long whole = Math.round(percent);
        if (whole == 0 || whole > 900 || Math.abs(whole - percent) > 0.0001) return "";
        return (whole < 0 ? "−" : "+") + Math.abs(whole) + "%";
    }

    static String spoken(JSONObject change) {
        String start = change.optString("label") + ", ";
        String previous = change.optString("from");
        String result = change.optString("to");
        if (previous.isEmpty()) return start + result;
        String direction = change.optString("tone", "gain");
        return start + "from " + previous + " to " + result
                + ("gain".equals(direction) ? ", improvement" : "loss".equals(direction) ? ", trade-off" : "");
    }
}
