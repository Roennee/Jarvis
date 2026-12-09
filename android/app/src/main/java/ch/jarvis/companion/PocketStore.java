package ch.jarvis.companion;

import android.content.SharedPreferences;
import org.json.*;
import java.io.IOException;
import java.util.*;

/** Existing notes keep their text/time; identifiers prevent deleting the wrong row. */
final class PocketStore {
    private final SharedPreferences prefs;
    PocketStore(SharedPreferences prefs){this.prefs=prefs;}
    JSONArray notes() throws Exception {
        JSONArray rows=new JSONArray(prefs.getString("notes","[]"));boolean changed=false;
        for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);if(!row.has("id")){row.put("id",UUID.randomUUID().toString());changed=true;}}
        if(changed)write("notes",rows.toString());return rows;
    }
    private JSONObject lists() throws Exception{return new JSONObject(prefs.getString("lists","{}"));}
    List<String> names() throws Exception {
        Set<String> names=new TreeSet<>(String.CASE_INSENSITIVE_ORDER);names.add("Einkauf");names.add("To Do");
        Iterator<String> keys=lists().keys();while(keys.hasNext())names.add(keys.next());return new ArrayList<>(names);
    }
    private String canonical(JSONObject all,String name){Iterator<String> keys=all.keys();while(keys.hasNext()){String key=keys.next();if(key.equalsIgnoreCase(name))return key;}return name;}
    JSONArray items(String name) throws Exception {JSONObject all=lists();String key=canonical(all,name);return all.has(key)?all.getJSONArray(key):new JSONArray();}
    void create(String name) throws Exception {
        name=ListCommand.name(name);if(name.isEmpty()||name.length()>60)throw new IOException("Listenname muss 1–60 Zeichen haben.");
        JSONObject all=lists();String key=canonical(all,name);if(!all.has(key)){all.put(key,new JSONArray());write("lists",all.toString());}
    }
    void add(String list,String body) throws Exception {
        create(list);JSONObject all=lists();String key=canonical(all,ListCommand.name(list));JSONArray rows=all.getJSONArray(key);
        rows.put(new JSONObject().put("id",UUID.randomUUID().toString()).put("text",body).put("done",false).put("time",System.currentTimeMillis()));
        write("lists",all.toString());
    }
    void deleteNote(String id) throws Exception {JSONArray rows=notes();remove(rows,id);write("notes",rows.toString());}
    void item(String list,String id,boolean delete,boolean done) throws Exception {
        JSONObject all=lists();JSONArray rows=all.getJSONArray(canonical(all,list));
        if(delete)remove(rows,id);else for(int i=0;i<rows.length();i++)if(id.equals(rows.getJSONObject(i).getString("id")))rows.getJSONObject(i).put("done",done);
        write("lists",all.toString());
    }
    private void remove(JSONArray rows,String id) throws Exception {for(int i=rows.length()-1;i>=0;i--)if(id.equals(rows.getJSONObject(i).getString("id")))rows.remove(i);}
    private void write(String key,String value) throws IOException {if(!prefs.edit().putString(key,value).commit())throw new IOException("Speichern fehlgeschlagen. Bitte erneut versuchen.");}
}
