package com.dailybloons.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Build;
import android.util.SizeF;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;

public class DailyWidget extends AppWidgetProvider {
    private static Bitmap lettering(Context context, String text, int sizeSp, int color, int widthDp, int maxLines) {
        float density = context.getResources().getDisplayMetrics().density;
        TextPaint paint = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
        paint.setTypeface(context.getResources().getFont(R.font.luckiest_guy));
        paint.setTextSize(sizeSp * context.getResources().getDisplayMetrics().scaledDensity);
        paint.setColor(color);
        int availableWidth = Math.max(1, Math.round(widthDp * density));
        int width = maxLines > 1 ? availableWidth : Math.min(availableWidth, (int) Math.ceil(paint.measureText(text)) + 2);
        StaticLayout layout = StaticLayout.Builder.obtain(text, 0, text.length(), paint, width)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setIncludePad(true)
                .setMaxLines(maxLines)
                .setEllipsize(TextUtils.TruncateAt.END)
                .build();
        Bitmap bitmap = Bitmap.createBitmap(width, Math.max(1, layout.getHeight()), Bitmap.Config.ARGB_8888);
        layout.draw(new Canvas(bitmap));
        return bitmap;
    }

    private static void setLettering(Context context, RemoteViews views, int id, String text, int size, int color, int width, int lines) {
        views.setImageViewBitmap(id, lettering(context, text, size, color, width, lines));
        views.setContentDescription(id, text);
    }

    private static String alternativeSummary(JSONObject alternative, boolean detailed) {
        String summary = Data.text(alternative, "path") + " " + Data.text(alternative, "name")
                + " · " + Data.rating(alternative) + " · " + Data.price(alternative);
        return detailed ? summary + " — " + Data.reason(alternative) : summary;
    }

    private static RemoteViews createViews(Context context, int id, JSONObject upgrade, List<JSONObject> alternatives, int width, int height) {
        width = Math.max(110, Math.min(600, width));
        int room = width - 20;
        boolean wide = width >= 185;
        boolean tall = wide && height >= 190;
        int leftColumn = Math.round(room * 1.25f / 2.25f);
        int leftWidth = wide ? leftColumn - 8 : room;
        int artWidth = wide ? 52 : 70;
        RemoteViews views = new RemoteViews(context.getPackageName(), wide ? R.layout.widget_wide : R.layout.widget);
        views.setTextViewText(R.id.tower, Data.text(upgrade, "tower"));
        if (wide) {
            if (tall || alternatives.isEmpty()) {
                views.setViewVisibility(R.id.why, View.GONE);
            } else {
                JSONObject alternative = alternatives.get(0);
                views.setTextViewText(R.id.why, "Compare " + Data.text(alternative, "path") + " " + Data.text(alternative, "name") + " · " + Data.rating(alternative) + " · " + Data.price(alternative));
            }
        } else {
            views.setTextViewText(R.id.why, Data.reason(upgrade));
        }
        Bitmap image = Data.image(context, upgrade, 180);
        views.setViewVisibility(R.id.art, image == null ? View.GONE : View.VISIBLE);
        if (image != null) views.setImageViewBitmap(R.id.art, image);
        setLettering(context, views, R.id.path, Data.text(upgrade, "path"), 19, 0xffffce6b, wide ? leftColumn : room, 1);
        setLettering(context, views, R.id.name, Data.text(upgrade, "name"), wide && width < 240 ? 13 : 15,
                Color.WHITE, Math.max(28, leftWidth - (image == null ? 6 : artWidth)), 3);
        setLettering(context, views, R.id.rating, Data.rating(upgrade) + "  •  " + Data.price(upgrade), 12, 0xffffce6b, leftWidth, 1);

        if (wide) {
            int rightWidth = room - leftColumn - 6;
            views.setTextViewText(R.id.placement, Data.text(upgrade, "placement") + " · Footprint " + upgrade.optString("footprint", "unknown"));
            setLettering(context, views, R.id.mechanics_label, "HOW IT WORKS", 10, 0xff8ad9e8, rightWidth, 1);
            views.setTextViewText(R.id.mechanics, Data.text(upgrade, "desc"));
            views.setViewVisibility(R.id.quick_alternative, View.GONE);
            views.setViewVisibility(R.id.expanded_facts, tall ? View.VISIBLE : View.GONE);
            if (tall) {
                setLettering(context, views, R.id.alternatives_label, "ALTERNATIVE PATHS", 11, 0xff8ad9e8, room, 1);
                views.setTextViewText(R.id.alternative_one, alternatives.size() > 0 ? alternativeSummary(alternatives.get(0), height >= 245) : "");
                views.setTextViewText(R.id.alternative_two, alternatives.size() > 1 ? alternativeSummary(alternatives.get(1), height >= 245) : "");
                JSONObject base = upgrade.optJSONObject("base");
                views.setViewVisibility(R.id.base_stats, base != null && height >= 215 ? View.VISIBLE : View.GONE);
                if (base != null) views.setTextViewText(R.id.base_stats, "Base stats: " + base.optString("damage", "—") + " damage · "
                        + base.optString("pierce", "—") + " pierce · " + base.optString("attackSpeed", "—") + "s · " + base.optString("range", "—") + " range");
                JSONObject pairing = Data.pairing(context, upgrade);
                String stats = pairing != null ? "Pairing: " + pairing.optString("advice") : Data.text(upgrade, "stats");
                views.setViewVisibility(R.id.extra_stats, height >= 270 && !stats.isEmpty() ? View.VISIBLE : View.GONE);
                views.setTextViewText(R.id.extra_stats, stats);
            }
        }
        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent open = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        views.setOnClickPendingIntent(R.id.card, open);
        return views;
    }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        if (ids.length == 0) return;
        JSONObject upgrade = Data.today(context);
        List<JSONObject> alternatives = Data.alternatives(context, upgrade);
        for (int id : ids) {
            Bundle options = manager.getAppWidgetOptions(id);
            if (Build.VERSION.SDK_INT >= 31) {
                ArrayList<SizeF> sizes = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
                if (sizes != null && !sizes.isEmpty()) {
                    Map<SizeF, RemoteViews> layouts = new LinkedHashMap<>();
                    for (SizeF size : sizes) {
                        layouts.put(size, createViews(context, id, upgrade, alternatives, Math.round(size.getWidth()), Math.round(size.getHeight())));
                    }
                    manager.updateAppWidget(id, new RemoteViews(layouts));
                    continue;
                }
            }
            int width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180);
            int height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180);
            manager.updateAppWidget(id, createViews(context, id, upgrade, alternatives, width, height));
        }
    }
    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        onUpdate(context, manager, new int[]{id});
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (Intent.ACTION_DATE_CHANGED.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action) || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            onUpdate(context, manager, manager.getAppWidgetIds(new ComponentName(context, DailyWidget.class)));
        }
    }
}








