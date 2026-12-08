package ch.jarvis.companion;

import android.content.*;
import android.content.pm.*;
import android.widget.*;
import android.view.*;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class PhoneTest {
    private Context context;
    @Before public void setup(){
        context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.getSharedPreferences("phone",0).edit().clear().putBoolean("homeSetupOffered",true).commit();
        context.getSharedPreferences("voice",0).edit().clear().commit();
    }
    @Test public void homeLaunchesWithoutServerAndSurvivesRecreation(){
        Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setPackage(context.getPackageName());
        assertEquals(PhoneActivity.class.getName(),context.getPackageManager().resolveActivity(home,PackageManager.MATCH_DEFAULT_ONLY).activityInfo.name);
        try(ActivityScenario<PhoneActivity> s=ActivityScenario.launch(PhoneActivity.class)){
            s.onActivity(a->{assertFalse(a.isFinishing());assertFalse(hasText(a.findViewById(android.R.id.content),"Erledigen"));assertFalse(hasText(a.findViewById(android.R.id.content),"Alle Apps"));});
            s.recreate();
            s.onActivity(a->assertTrue(hasText(a.findViewById(android.R.id.content),"Sprechen")));
        }
    }
    @Test public void notesPersistLocallyAndUnknownCommandsNeverBecomeActions(){
        try(ActivityScenario<PhoneActivity> s=ActivityScenario.launch(PhoneActivity.class)){
            s.onActivity(a->{a.submit("Notiz: Milch kaufen");assertTrue(context.getSharedPreferences("phone",0).getString("notes","").contains("Milch kaufen"));
                a.submit("Sende Micha eine Nachricht");assertTrue(hasText(a.findViewById(android.R.id.content),"Jarvis-Adresse fehlt."));});
            s.recreate();
            s.onActivity(a->assertTrue(context.getSharedPreferences("phone",0).getString("notes","").contains("Milch kaufen")));
        }
    }
    @Test public void emptyNoteDoesNotOverwriteSavedNotes(){
        try(ActivityScenario<PhoneActivity> s=ActivityScenario.launch(PhoneActivity.class)){
            s.onActivity(a->{a.submit("Notiz: behalten");String before=context.getSharedPreferences("phone",0).getString("notes","");a.submit("Notiz:");assertEquals(before,context.getSharedPreferences("phone",0).getString("notes",""));});
        }
    }
    private boolean hasText(View view,String needle){
        if(needle.contentEquals(view.getContentDescription()==null?"":view.getContentDescription()))return true;
        if(view instanceof TextView&&((TextView)view).getText().toString().contains(needle))return true;
        if(view instanceof ViewGroup){ViewGroup g=(ViewGroup)view;for(int i=0;i<g.getChildCount();i++)if(hasText(g.getChildAt(i),needle))return true;}return false;
    }
}
