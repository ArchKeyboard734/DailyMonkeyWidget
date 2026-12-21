package com.dailybloons.widget;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.time.LocalDate;
public class MainActivity extends Activity {
 private LinearLayout body;
 private LocalDate selectedDate;
 private int dp(int value){return Math.round(value*getResources().getDisplayMetrics().density);}
 private TextView text(String value,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(getResources().getFont(R.font.luckiest_guy));return v;}
 private void line(String value,int size,boolean bold){TextView v=text(value,size,bold?Color.WHITE:0xffced0d3,bold);v.setPadding(0,dp(3),0,dp(5));body.addView(v);}
 private void section(String title,String value){line(title,13,true);line(value,15,false);View spacer=new View(this);body.addView(spacer,new LinearLayout.LayoutParams(1,dp(7)));}
 @Override public void onCreate(Bundle bundle){super.onCreate(bundle);getWindow().setStatusBarColor(0xff17191c);getWindow().setNavigationBarColor(0xff17191c);selectedDate=bundle != null ? LocalDate.parse(bundle.getString("selectedDate", LocalDate.now().toString())) : LocalDate.now();render(Data.forDay(this, selectedDate), true);}
 @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putString("selectedDate",selectedDate.toString());}
 private void showDay(LocalDate date){selectedDate=date;render(Data.forDay(this,date),true);}
 private void render(JSONObject u, boolean daily){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(20),dp(20),dp(20),dp(32));body.setBackgroundColor(0xff17191c);scroll.addView(body);setContentView(scroll);
 line(daily ? "DAILY BLOONS  •  "+selectedDate : "ALTERNATIVE UPGRADE",12,true); LinearLayout navigation=new LinearLayout(this); Button previous=new Button(this);previous.setText("← Previous day");previous.setOnClickListener(v->showDay(selectedDate.minusDays(1)));navigation.addView(previous,new LinearLayout.LayoutParams(0,-2,1));Button next=new Button(this);next.setText("Next day →");next.setEnabled(selectedDate.isBefore(LocalDate.now()));next.setOnClickListener(v->showDay(selectedDate.plusDays(1)));navigation.addView(next,new LinearLayout.LayoutParams(0,-2,1));body.addView(navigation);LinearLayout hero=new LinearLayout(this);hero.setGravity(Gravity.CENTER_VERTICAL);android.graphics.Bitmap art=Data.image(this,u,320);if(art!=null){ImageView image=new ImageView(this);image.setImageBitmap(art);hero.addView(image,new LinearLayout.LayoutParams(dp(108),dp(108)));}LinearLayout titles=new LinearLayout(this);titles.setOrientation(LinearLayout.VERTICAL);titles.setPadding(dp(10),0,0,0);titles.addView(text(Data.text(u,"tower")+"  •  "+Data.text(u,"cls"),13,0xffced0d3,false));titles.addView(text(Data.text(u,"name"),24,Color.WHITE,true));titles.addView(text(Data.text(u,"path"),18,Color.WHITE,true));hero.addView(titles,new LinearLayout.LayoutParams(0,-2,1));body.addView(hero);
 line(Data.rating(u)+"  •  "+Data.price(u)+" Medium",21,true);section("Placement",Data.text(u,"placement")+"  •  Footprint "+u.optString("footprint","unknown"));section("Best use & value",Data.reason(u));section("How it works",Data.text(u,"desc")); JSONObject pairing=Data.pairing(this,u); if(pairing!=null){section("Pairs & crosspaths",pairing.optString("advice"));Button pairingSource=new Button(this);pairingSource.setText("Read pairing source");pairingSource.setOnClickListener(v->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(pairing.optString("source")))));body.addView(pairingSource);}else section("Pairs & crosspaths","Specific pairing advice is not available for this upgrade yet.");String stats=Data.text(u,"stats");if(!stats.isEmpty())section("Mechanics & stats",stats);else section("Mechanics & stats","Detailed numeric upgrade stats are unavailable from the source."); JSONObject base=u.optJSONObject("base");if(base!=null)section("Base tower stats","Damage "+base.optString("damage","N/A")+"  •  Pierce "+base.optString("pierce","N/A")+"\nAttack cooldown "+base.optString("attackSpeed","N/A")+" s  •  Range "+base.optString("range","N/A"));line("Other paths at tier "+u.optInt("tier"),14,true);for(JSONObject a:Data.alternatives(this,u)){TextView option=text(Data.text(a,"path")+"  "+Data.text(a,"name")+"  ·  "+Data.rating(a)+"  ·  "+Data.price(a)+"\n"+Data.reason(a),15,0xffe6e6e6,false);option.setPadding(0,dp(8),0,dp(8));option.setOnClickListener(v->render(a, false));body.addView(option);}section("Rating guide","1–7 is a subjective comparison with other paths at the same tier. Ratings are editorial estimates and depend on maps, buffs, modes and crosspaths. Prices and stats may change with balance patches.");Button source=new Button(this);source.setText("Read upgrade source");source.setOnClickListener(v->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(Data.text(u,"source")))));body.addView(source);Button today=new Button(this);today.setText("Today's upgrade");today.setOnClickListener(v->showDay(LocalDate.now()));body.addView(today);Button add=new Button(this);add.setText("Add home screen widget");add.setOnClickListener(v->{AppWidgetManager m=AppWidgetManager.getInstance(this);if(android.os.Build.VERSION.SDK_INT>=26&&m.isRequestPinAppWidgetSupported())m.requestPinAppWidget(new ComponentName(this,DailyWidget.class),null,null);else Toast.makeText(this,"Long-press your home screen and choose Widgets",Toast.LENGTH_LONG).show();});body.addView(add);}
}




