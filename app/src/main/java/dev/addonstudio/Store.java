package dev.addonstudio;
import android.content.*;import org.json.*;import java.util.*;
final class Store {
 private final SharedPreferences p;private static final Object LOCK=new Object();
 Store(Context c){p=c.getApplicationContext().getSharedPreferences("addon_studio",0);}
 static JSONObject object(String s){try{return new JSONObject(s);}catch(Exception e){return new JSONObject();}}
 static JSONObject put(JSONObject o,String k,Object v){try{o.put(k,v);return o;}catch(JSONException e){throw new IllegalArgumentException(e);}}
 static JSONArray array(String s){try{return new JSONArray(s);}catch(Exception e){return new JSONArray();}}
 List<JSONObject> list(){synchronized(LOCK){JSONArray a=array(p.getString("providers","[]"));List<JSONObject> out=new ArrayList<>();for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null)out.add(o);}return out;}}
 void save(JSONObject obj){synchronized(LOCK){List<JSONObject> a=list();a.removeIf(o->o.optString("key").equals(obj.optString("key")));a.add(obj);p.edit().putString("providers",new JSONArray(a).toString()).apply();}}
 void remove(String key){synchronized(LOCK){List<JSONObject> a=list();a.removeIf(o->o.optString("key").equals(key));p.edit().putString("providers",new JSONArray(a).toString()).apply();}}
 void cacheDirectory(String md){p.edit().putString("directory",md).apply();}String cachedDirectory(){return p.getString("directory","");}
}
