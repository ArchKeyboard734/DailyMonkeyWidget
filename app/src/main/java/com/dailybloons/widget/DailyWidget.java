package com.dailybloons.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Build;
import android.util.SizeF;
import android.widget.RemoteViews;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DailyWidget extends AppWidgetProvider {
    private static RemoteViews createViews(Context context, int id, JSONObject upgrade, List<JSONObject> alternatives, int width, int height) {
        RemoteViews views = new WidgetCard(context, width, height).bind(upgrade, alternatives);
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
                if (sizes != null && !sizes.isEmpty() && sizes.size() <= 16) {
                    Map<SizeF, RemoteViews> layouts = new LinkedHashMap<>();
                    for (SizeF size : sizes) {
                        layouts.put(size, createViews(context, id, upgrade, alternatives, Math.round(size.getWidth()), Math.round(size.getHeight())));
                    }
                    manager.updateAppWidget(id, new RemoteViews(layouts));
                    continue;
                }
            }
            // Older launchers give the two orientations as ranges of dimensions.
            int minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 140);
            int minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140);
            int maxWidth = Math.max(minWidth, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH));
            int maxHeight = Math.max(minHeight, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT));
            RemoteViews portrait = createViews(context, id, upgrade, alternatives, minWidth, maxHeight);
            if (maxWidth == minWidth && maxHeight == minHeight) {
                manager.updateAppWidget(id, portrait);
            } else {
                RemoteViews landscape = createViews(context, id, upgrade, alternatives, maxWidth, minHeight);
                manager.updateAppWidget(id, new RemoteViews(landscape, portrait));
            }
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
