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

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        if (ids.length == 0) return;
        JSONObject upgrade = Data.today(context);
        for (int id : ids) {
            Bundle options = manager.getAppWidgetOptions(id);
            int width = Math.max(110, Math.min(600, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)));
            int room = width - 20;
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget);
            views.setTextViewText(R.id.tower, Data.text(upgrade, "tower"));
            views.setTextViewText(R.id.why, Data.reason(upgrade));
            Bitmap image = Data.image(context, upgrade, 180);
            views.setViewVisibility(R.id.art, image == null ? View.GONE : View.VISIBLE);
            if (image != null) views.setImageViewBitmap(R.id.art, image);
            setLettering(context, views, R.id.heading, "DAILY BLOONS", 9, 0xffb6bac1, room - 44, 1);
            setLettering(context, views, R.id.path, Data.text(upgrade, "path"), 11, Color.WHITE, 36, 1);
            setLettering(context, views, R.id.name, Data.text(upgrade, "name"), 15, Color.WHITE, room - (image == null ? 6 : 60), 3);
            setLettering(context, views, R.id.rating, Data.rating(upgrade) + "  •  " + Data.price(upgrade), 12, Color.WHITE, room, 1);
            Intent intent = new Intent(context, MainActivity.class);
            PendingIntent open = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            views.setOnClickPendingIntent(R.id.card, open);
            manager.updateAppWidget(id, views);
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

