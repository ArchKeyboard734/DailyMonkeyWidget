package com.dailybloons.widget;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.Bitmap;
import android.view.View;
import android.widget.RemoteViews;
import org.json.JSONObject;
public class DailyWidget extends AppWidgetProvider {
 @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){JSONObject u=Data.today(context);for(int id:ids){RemoteViews v=new RemoteViews(context.getPackageName(),R.layout.widget);v.setTextViewText(R.id.tower,Data.text(u,"tower"));v.setTextViewText(R.id.name,Data.text(u,"name"));v.setTextViewText(R.id.path,Data.text(u,"path"));v.setTextViewText(R.id.rating,Data.rating(u)+"  •  "+Data.price(u));v.setTextViewText(R.id.why,Data.reason(u));Bitmap image=Data.image(context,u,180);v.setViewVisibility(R.id.art,image==null?View.GONE:View.VISIBLE);if(image!=null)v.setImageViewBitmap(R.id.art,image);Intent intent=new Intent(context,MainActivity.class);PendingIntent open=PendingIntent.getActivity(context,id,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);v.setOnClickPendingIntent(R.id.card,open);manager.updateAppWidget(id,v);}}
 @Override public void onReceive(Context c,Intent intent){super.onReceive(c,intent);String action=intent.getAction();if(!AppWidgetManager.ACTION_APPWIDGET_UPDATE.equals(action)){AppWidgetManager m=AppWidgetManager.getInstance(c);onUpdate(c,m,m.getAppWidgetIds(new ComponentName(c,DailyWidget.class)));}}
}
