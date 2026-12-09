package ch.jarvis.companion;
import android.content.*;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
@RunWith(AndroidJUnit4.class)
public class PocketStoreTest {
    private SharedPreferences prefs;private PocketStore store;
    @Before public void setup(){prefs=InstrumentationRegistry.getInstrumentation().getTargetContext().getSharedPreferences("pocket-test",0);prefs.edit().clear().commit();store=new PocketStore(prefs);}
    @After public void clear(){prefs.edit().clear().commit();}
    @Test public void legacyNotesKeepTextAndTimeAndDeleteOnlySelectedId() throws Exception {
        prefs.edit().putString("notes","[{\"text\":\"gleich\",\"time\":10},{\"text\":\"gleich\",\"time\":20}]").commit();
        JSONArray before=store.notes();String first=before.getJSONObject(0).getString("id"),second=before.getJSONObject(1).getString("id");assertNotEquals(first,second);
        store.deleteNote(first);JSONArray after=new PocketStore(prefs).notes();assertEquals(1,after.length());assertEquals(second,after.getJSONObject(0).getString("id"));assertEquals(20,after.getJSONObject(0).getLong("time"));assertEquals("gleich",after.getJSONObject(0).getString("text"));
    }
    @Test public void listsPersistCompletionAndTargetedDeletion() throws Exception {
        store.add("Einkauf","Milch");store.add("To Do","Anrufen");store.add("Camping","Zelt");
        String id=store.items("Camping").getJSONObject(0).getString("id");store.item("Camping",id,false,true);
        store=new PocketStore(prefs);assertTrue(store.items("Camping").getJSONObject(0).getBoolean("done"));
        store.item("Camping",id,true,false);assertEquals(0,store.items("Camping").length());assertEquals(1,store.items("Einkauf").length());assertEquals(1,store.items("To Do").length());
    }
    @Test public void corruptStorageIsNotReplaced() throws Exception {
        prefs.edit().putString("lists","broken").commit();try{store.add("Einkauf","Milch");fail("Expected read failure");}catch(JSONException expected){}assertEquals("broken",prefs.getString("lists",""));
    }
    @Test public void listNamesAreCaseInsensitive() throws Exception {store.add("Camping","Zelt");store.add("camping","Wasser");assertEquals(2,store.items("Camping").length());assertEquals(3,store.names().size());}
}
