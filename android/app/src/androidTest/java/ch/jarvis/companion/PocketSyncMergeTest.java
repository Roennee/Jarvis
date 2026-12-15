package ch.jarvis.companion;

import android.content.SharedPreferences;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class PocketSyncMergeTest {
    private SharedPreferences prefs;
    @Before public void setup(){prefs=InstrumentationRegistry.getInstrumentation().getTargetContext().getSharedPreferences("sync-merge-test",0);prefs.edit().clear().commit();}
    @After public void clear(){prefs.edit().clear().commit();}
    private JSONObject note(String text)throws Exception{return new JSONObject().put("kind","note").put("text",text).put("time",10);}
    private JSONObject record(JSONObject data,int rev,boolean deleted)throws Exception{return new JSONObject().put("data",data).put("rev",rev).put("deleted",deleted);}
    private JSONObject response(JSONObject records)throws Exception{return new JSONObject().put("records",records).put("conflicts",new JSONArray());}
    private void local(String text)throws Exception{prefs.edit().putString("notes",new JSONArray().put(new JSONObject().put("id","local").put("text",text).put("time",10)).toString()).commit();}
    @Test public void serverNotesKeepStableIdsAcrossRepeatedSync()throws Exception{
        local("Handy");JSONObject before=PocketSync.snapshot(prefs);
        JSONObject records=new JSONObject().put("note-local",record(note("Handy"),1,false)).put("note-desktop-1",record(note("Desktop"),1,false));
        PocketSync.applyResponse(prefs,before,new JSONObject(),response(records));
        assertEquals(2,new JSONArray(prefs.getString("notes","[]")).length());
        assertTrue(PocketSync.snapshot(prefs).has("note-desktop-1"));
        PocketSync.applyResponse(prefs,PocketSync.snapshot(prefs),records,response(records));
        assertEquals(2,new JSONArray(prefs.getString("notes","[]")).length());
    }
    @Test public void editsDuringNetworkRequestAndMissingServerRowsArePreserved()throws Exception{
        local("Vorher");JSONObject before=PocketSync.snapshot(prefs);local("Nachher");
        PocketSync.applyResponse(prefs,before,new JSONObject(),response(new JSONObject()));
        assertEquals("Nachher",new JSONArray(prefs.getString("notes","[]")).getJSONObject(0).getString("text"));
    }
    @Test public void serverDeletionRemovesSyncedNote()throws Exception{
        local("Alt");JSONObject before=PocketSync.snapshot(prefs),records=new JSONObject().put("note-local",record(note("Alt"),2,true));
        PocketSync.applyResponse(prefs,before,new JSONObject().put("note-local",record(note("Alt"),1,false)),response(records));
        assertEquals(0,new JSONArray(prefs.getString("notes","[]")).length());
    }
    @Test public void conflictsPreserveOriginalRequestAsReviewNote()throws Exception{
        local("Mein Wunsch");JSONObject before=PocketSync.snapshot(prefs),records=new JSONObject().put("note-local",record(note("Desktop gewinnt"),2,false));
        JSONObject reply=response(records).put("conflicts",new JSONArray().put("note-local"));
        PocketSync.applyResponse(prefs,before,new JSONObject(),reply);
        String notes=prefs.getString("notes","");assertTrue(notes.contains("Desktop gewinnt"));assertTrue(notes.contains("Mein Wunsch"));assertEquals(2,new JSONArray(notes).length());
    }
}
