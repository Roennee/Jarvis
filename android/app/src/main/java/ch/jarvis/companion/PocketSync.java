package ch.jarvis.companion;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;

/** Transfers changes with server revisions. Offline state stays in phone preferences. */
final class PocketSync {
    private static boolean running;
    private static final String[] FIELDS={"kind","text","list","done","time"};
    static synchronized void start(Context context){
        if(running)return;running=true;Context app=context.getApplicationContext();
        new Thread(()->{try{sync(app);}catch(Exception e){app.getSharedPreferences("phone",0).edit().putString("sync_status","Offline · Änderungen bleiben auf dem Handy").apply();}finally{synchronized(PocketSync.class){running=false;}}},"jarvis-collections-sync").start();
    }
    private static boolean same(JSONObject a,JSONObject b){
        if(a==null||b==null)return a==b;
        for(String key:FIELDS)if(!String.valueOf(a.opt(key)).equals(String.valueOf(b.opt(key))))return false;return true;
    }
    private static Set<String> keys(JSONObject object){Set<String> result=new HashSet<>();Iterator<String> it=object.keys();while(it.hasNext())result.add(it.next());return result;}
    static JSONObject snapshot(SharedPreferences p)throws Exception{
        JSONObject result=new JSONObject();JSONArray notes=new PocketStore(p).notes();
        for(int i=0;i<notes.length();i++){JSONObject n=notes.getJSONObject(i);result.put("note-"+n.getString("id"),new JSONObject().put("kind","note").put("text",n.getString("text")).put("time",n.getLong("time")));}
        JSONObject lists=new JSONObject(p.getString("lists","{}"));
        for(String name:keys(lists)){result.put("list-"+name,new JSONObject().put("kind","list").put("list",name));JSONArray items=lists.getJSONArray(name);
            for(int i=0;i<items.length();i++){JSONObject item=items.getJSONObject(i);result.put("item-"+item.getString("id"),new JSONObject().put("kind","item").put("list",name).put("text",item.getString("text")).put("done",item.optBoolean("done")).put("time",item.optLong("time")));}}
        return result;
    }
    private static <T> T onMain(java.util.concurrent.Callable<T> task)throws Exception{
        java.util.concurrent.FutureTask<T> future=new java.util.concurrent.FutureTask<>(task);
        new android.os.Handler(android.os.Looper.getMainLooper()).post(future);
        return future.get();
    }
    private static void sync(Context context)throws Exception{
        String base=VoiceClient.base(context);SharedPreferences p=context.getSharedPreferences("phone",0);
        JSONObject[] start=onMain(()->new JSONObject[]{snapshot(p),new JSONObject(p.getString("sync_records","{}"))});
        JSONObject before=start[0],known=start[1];
        JSONArray changes=new JSONArray();Set<String> all=keys(before);all.addAll(keys(known));
        for(String id:all){JSONObject local=before.optJSONObject(id),previous=known.optJSONObject(id);boolean deleted=local==null;
            if(previous!=null&&deleted==previous.optBoolean("deleted")&&(deleted||same(local,previous.optJSONObject("data"))))continue;
            changes.put(new JSONObject().put("id",id).put("base",previous==null?0:previous.getInt("rev")).put("deleted",deleted).put("data",deleted?previous.getJSONObject("data"):local));}
        String token=VoiceClient.json(VoiceClient.request(base,"/api/phone/status",null,"",5000)).getString("csrf");
        JSONObject response=VoiceClient.json(VoiceClient.request(base,"/api/pocket/sync",new JSONObject().put("changes",changes),token,20000));
        onMain(()->{applyResponse(p,before,known,response);return null;});
    }
    static void applyResponse(SharedPreferences p,JSONObject before,JSONObject known,JSONObject response)throws Exception{
        JSONObject records=response.getJSONObject("records"),merged=new JSONObject();
        for(String id:keys(records)){JSONObject record=records.getJSONObject(id);if(!record.getBoolean("deleted"))merged.put(id,record.getJSONObject("data"));}
            for(String id:keys(before))if(!records.has(id))merged.put(id,before.getJSONObject(id));
            JSONObject latest=snapshot(p);Set<String> ids=keys(before);ids.addAll(keys(latest));
            for(String id:ids)if(!same(before.optJSONObject(id),latest.optJSONObject(id))){if(latest.has(id))merged.put(id,latest.getJSONObject(id));else merged.remove(id);}
            JSONArray conflicts=response.optJSONArray("conflicts");int count=conflicts==null?0:conflicts.length();
            if(count>0){for(int i=0;i<count;i++){String id=conflicts.getString(i);JSONObject original=before.optJSONObject(id);if(original==null&&known.has(id))original=known.getJSONObject(id).getJSONObject("data");merged.put("note-"+UUID.randomUUID(),new JSONObject().put("kind","note").put("time",System.currentTimeMillis()).put("text","Abgleichkonflikt – bitte prüfen: "+String.valueOf(original)));}}
            JSONArray notes=new JSONArray();JSONObject lists=new JSONObject();
            java.util.List<String> ordered=new java.util.ArrayList<>(keys(merged));
            ordered.sort((a,b)->Long.compare(merged.optJSONObject(a).optLong("time"),merged.optJSONObject(b).optLong("time")));
            for(String id:ordered){JSONObject row=merged.getJSONObject(id);String kind=row.getString("kind");
                if(kind.equals("note"))notes.put(new JSONObject().put("id",id.startsWith("note-")?id.substring(5):id).put("text",row.getString("text")).put("time",row.getLong("time")));
                else {String name=row.getString("list");if(!lists.has(name))lists.put(name,new JSONArray());if(kind.equals("item"))lists.getJSONArray(name).put(new JSONObject().put("id",id.substring(5)).put("text",row.getString("text")).put("done",row.optBoolean("done")).put("time",row.optLong("time")));}}
            if(!p.edit().putString("notes",notes.toString()).putString("lists",lists.toString()).putString("sync_records",records.toString()).putString("sync_status",count>0?"Konflikt als Notiz gesichert":"Mit Desktop abgeglichen · "+new java.text.SimpleDateFormat("HH:mm",Locale.GERMAN).format(new Date())).commit())throw new java.io.IOException("Speichern fehlgeschlagen");

    }
}
