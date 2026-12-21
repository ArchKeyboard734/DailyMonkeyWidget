package com.dailybloons.widget;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import org.json.*;
import java.io.*;
import java.time.LocalDate;
import java.util.*;
final class Data {
 static List<JSONObject> all(Context c) {
  try(InputStream in=c.getAssets().open("upgrades.json")) { ByteArrayOutputStream bytes=new ByteArrayOutputStream(); byte[] b=new byte[8192]; int n; while((n=in.read(b))!=-1) bytes.write(b,0,n); JSONArray arr=new JSONArray(bytes.toString("UTF-8")); List<JSONObject> result=new ArrayList<>(); for(int i=0;i<arr.length();i++)result.add(arr.getJSONObject(i)); return result; } catch(Exception e){throw new IllegalStateException("Upgrade catalog unavailable",e);}
 }
 static JSONObject today(Context c){ return forDay(c, LocalDate.now()); }
 static JSONObject forDay(Context c, LocalDate date){ List<JSONObject> list=all(c); long day=date.toEpochDay(); long cycle=Math.floorDiv(day,list.size()); Collections.shuffle(list,new Random(cycle*7919+48271)); return list.get(Math.floorMod(day,list.size())); }
 static String text(JSONObject u,String key){return u.optString(key,"");}
 static String price(JSONObject u){String cost=text(u,"cost");return cost.isEmpty()?"Price unavailable":"$"+cost;}
 static String rating(JSONObject u){int rate=u.optInt("rate");return rate>0?rate+"/7":"Unrated";}
 static String reason(JSONObject u){String why=text(u,"why");return why.isEmpty()?text(u,"desc"):why;}
 static Bitmap image(Context c,JSONObject u,int max){String file=text(u,"image");if(file.isEmpty())return null;try(InputStream in=c.getAssets().open(file)){BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1; Bitmap original=BitmapFactory.decodeStream(in,null,opts);if(original==null)return null;float ratio=Math.min(1f,(float)max/Math.max(original.getWidth(),original.getHeight()));return Bitmap.createScaledBitmap(original,Math.max(1,(int)(original.getWidth()*ratio)),Math.max(1,(int)(original.getHeight()*ratio)),true);}catch(IOException e){return null;}}
 static List<JSONObject> alternatives(Context c,JSONObject selected){List<JSONObject> out=new ArrayList<>();for(JSONObject u:all(c))if(text(u,"tower").equals(text(selected,"tower"))&&u.optInt("tier")==selected.optInt("tier")&&!text(u,"path").equals(text(selected,"path")))out.add(u);out.sort((a,b)->Integer.compare(b.optInt("rate"),a.optInt("rate")));return out;}
}


