package com.dailybloons.widget;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;

final class Data {
    private static List<JSONObject> catalog;
    private static JSONObject pairings;

    private Data() {}

    private static String asset(Context context, String file) throws IOException {
        try (InputStream in = context.getAssets().open(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    // Treat catalog entries as read-only. Browsing and resizing share one decoded catalog.
    static synchronized List<JSONObject> all(Context context) {
        if (catalog == null) {
            try {
                JSONArray entries = new JSONArray(asset(context, "upgrades.json"));
                List<JSONObject> items = new ArrayList<>(entries.length());
                for (int i = 0; i < entries.length(); i++) items.add(entries.getJSONObject(i));
                catalog = Collections.unmodifiableList(items);
            } catch (IOException | JSONException e) {
                throw new IllegalStateException("Upgrade catalog unavailable", e);
            }
        }
        return catalog;
    }

    static JSONObject today(Context context) {
        return forDay(context, LocalDate.now());
    }

    static JSONObject forDay(Context context, LocalDate date) {
        List<JSONObject> items = new ArrayList<>(all(context));
        long day = date.toEpochDay();
        long cycle = Math.floorDiv(day, (long) items.size());
        Collections.shuffle(items, new Random(cycle * 7919 + 48271));
        return items.get((int) Math.floorMod(day, (long) items.size()));
    }

    static int pathIndex(JSONObject upgrade) {
        String path = text(upgrade, "path");
        if (path.charAt(0) != '0') return 0;
        return path.charAt(2) != '0' ? 1 : 2;
    }

    static String previousPath(JSONObject upgrade) {
        int position = pathIndex(upgrade) * 2;
        char[] path = text(upgrade, "path").toCharArray();
        path[position]--;
        return new String(path);
    }

    static synchronized JSONObject pairing(Context context, JSONObject upgrade) {
        if (pairings == null) {
            try {
                pairings = new JSONObject(asset(context, "pairings.json"));
            } catch (IOException | JSONException e) {
                pairings = new JSONObject();
            }
        }
        String key = text(upgrade, "tower") + "|" + pathIndex(upgrade) + "|" + upgrade.optInt("tier");
        return pairings.optJSONObject(key);
    }

    static String text(JSONObject upgrade, String key) {
        return upgrade.optString(key, "");
    }

    static String money(int amount) {
        return String.format(Locale.US, "$%,d", amount);
    }

    static int cost(JSONObject upgrade) {
        return Integer.parseInt(text(upgrade, "cost").replace(",", ""));
    }

    static boolean perFarm(JSONObject upgrade) {
        return "Monkeyopolis".equals(text(upgrade, "name"));
    }

    static String price(JSONObject upgrade) {
        return money(cost(upgrade)) + (perFarm(upgrade) ? "+" : "");
    }

    static String rating(JSONObject upgrade) {
        int rate = upgrade.optInt("rate");
        return rate > 0 ? rate + "/7" : "Unrated";
    }

    static List<JSONObject> pathSteps(Context context, JSONObject upgrade) {
        List<JSONObject> steps = new ArrayList<>(5);
        for (JSONObject other : all(context)) {
            if (text(other, "tower").equals(text(upgrade, "tower"))
                    && pathIndex(other) == pathIndex(upgrade)
                    && other.optInt("tier") <= upgrade.optInt("tier")) {
                steps.add(other);
            }
        }
        steps.sort(Comparator.comparingInt(item -> item.optInt("tier")));
        return steps;
    }

    static int total(Context context, JSONObject upgrade) {
        int sum = upgrade.optInt("baseCost");
        for (JSONObject step : pathSteps(context, upgrade)) sum += cost(step);
        return sum;
    }

    static boolean extraCosts(JSONObject upgrade) {
        String tower = text(upgrade, "tower");
        return perFarm(upgrade) || ("Beast Handler".equals(tower) && upgrade.optInt("tier") == 5)
                || ("Super Monkey".equals(tower) && pathIndex(upgrade) == 0 && upgrade.optInt("tier") >= 4);
    }

    static String totalPrice(Context context, JSONObject upgrade) {
        return money(total(context, upgrade)) + (extraCosts(upgrade) ? "+" : "");
    }

    static Bitmap image(Context context, JSONObject upgrade, int max) {
        String file = text(upgrade, "image");
        if (file.isEmpty()) return null;
        try (InputStream in = context.getAssets().open(file)) {
            Bitmap original = BitmapFactory.decodeStream(in);
            if (original == null) return null;
            float ratio = Math.min(1f, (float) max / Math.max(original.getWidth(), original.getHeight()));
            return Bitmap.createScaledBitmap(original, Math.max(1, (int) (original.getWidth() * ratio)),
                    Math.max(1, (int) (original.getHeight() * ratio)), true);
        } catch (IOException e) {
            return null;
        }
    }

    static List<JSONObject> alternatives(Context context, JSONObject selected) {
        List<JSONObject> others = new ArrayList<>(2);
        for (JSONObject other : all(context)) {
            if (text(other, "tower").equals(text(selected, "tower"))
                    && other.optInt("tier") == selected.optInt("tier")
                    && !text(other, "path").equals(text(selected, "path"))) others.add(other);
        }
        others.sort((a, b) -> Integer.compare(b.optInt("rate"), a.optInt("rate")));
        return others;
    }
}
