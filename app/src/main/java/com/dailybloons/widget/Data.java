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
 static JSONObject pairing(Context c, JSONObject upgrade){
  try(InputStream in=c.getAssets().open("pairings.json")){
   ByteArrayOutputStream bytes=new ByteArrayOutputStream(); byte[] buffer=new byte[4096]; int count;
   while((count=in.read(buffer))!=-1) bytes.write(buffer,0,count);
   String[] path=text(upgrade,"path").split("-"); int mainPath=0;
   for(int i=1;i<path.length;i++) if(Integer.parseInt(path[i])>Integer.parseInt(path[mainPath])) mainPath=i;
   String key=text(upgrade,"tower")+"|"+mainPath+"|"+upgrade.optInt("tier");
   return new JSONObject(bytes.toString("UTF-8")).optJSONObject(key);
  }catch(Exception e){return null;}
 }
 static String text(JSONObject u,String key){return u.optString(key,"");}
    static String price(JSONObject upgrade) {
        String cost = Data.text(upgrade, "cost").replace(",", "");
        if (cost.isEmpty()) return "Price unavailable";
        if (!cost.matches("[0-9]+")) return "$" + cost;
        return String.format(Locale.US, "$%,d", Long.parseLong(cost));
    }

    static String baseStats(JSONObject upgrade) {
        JSONObject base = upgrade.optJSONObject("base");
        if (base == null) return "";

        List<String> facts = new ArrayList<>();
        if ("N/A".equals(base.optString("damage"))) {
            JSONArray special = base.optJSONArray("special");
            if (special != null) {
                for (int i = 0; i < special.length(); i++) {
                    JSONObject fact = special.optJSONObject(i);
                    if (fact == null) continue;
                    String value = fact.optString("value");
                    switch (fact.optString("name")) {
                        case "Banana Count": facts.add(value + " bunches"); break;
                        case "Banana Income": facts.add("$" + value.replace("$", "") + " each"); break;
                        case "Banana Lifetime": facts.add(value.replace(" seconds", "s") + " to collect"); break;
                        default: facts.add(fact.optString("name") + " " + value);
                    }
                }
            }
        } else {
            facts.add(base.optString("damage") + " damage");
            facts.add(base.optString("pierce") + " pierce");
            facts.add(base.optString("attackSpeed") + "s/attack");
        }
        if (!"Banana Farm".equals(upgrade.optString("tower"))) {
            facts.add(base.optString("range") + " range");
        }
        return String.join("  ·  ", facts);
    }


 static String rating(JSONObject u){int rate=u.optInt("rate");return rate>0?rate+"/7":"Unrated";}
 static String reason(JSONObject u){String why=u.optString("tip", text(u,"why"));return why.isEmpty()?text(u,"desc"):why;}
 static Bitmap image(Context c,JSONObject u,int max){String file=text(u,"image");if(file.isEmpty())return null;try(InputStream in=c.getAssets().open(file)){BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1; Bitmap original=BitmapFactory.decodeStream(in,null,opts);if(original==null)return null;float ratio=Math.min(1f,(float)max/Math.max(original.getWidth(),original.getHeight()));return Bitmap.createScaledBitmap(original,Math.max(1,(int)(original.getWidth()*ratio)),Math.max(1,(int)(original.getHeight()*ratio)),true);}catch(IOException e){return null;}}
 static List<JSONObject> alternatives(Context c,JSONObject selected){List<JSONObject> out=new ArrayList<>();for(JSONObject u:all(c))if(text(u,"tower").equals(text(selected,"tower"))&&u.optInt("tier")==selected.optInt("tier")&&!text(u,"path").equals(text(selected,"path")))out.add(u);out.sort((a,b)->Integer.compare(b.optInt("rate"),a.optInt("rate")));return out;}
}
