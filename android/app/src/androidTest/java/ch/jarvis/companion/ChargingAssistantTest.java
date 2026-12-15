package ch.jarvis.companion;

import android.content.*;
import android.content.pm.*;
import android.os.*;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;
import java.io.*;

@RunWith(AndroidJUnit4.class)
public class ChargingAssistantTest {
    private String shell(String command) throws Exception {
        try (ParcelFileDescriptor fd=InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command);
             InputStream input=new FileInputStream(fd.getFileDescriptor());
             ByteArrayOutputStream output=new ByteArrayOutputStream()) {
            byte[] buffer=new byte[1024];int count;
            while((count=input.read(buffer))!=-1)output.write(buffer,0,count);
            return output.toString("UTF-8").trim();
        }
    }

    @Test public void systemBindsAssistantWithProtectedSession() throws Exception {
        Context context=InstrumentationRegistry.getInstrumentation().getTargetContext();
        PackageManager pm=context.getPackageManager();
        ComponentName assistant=new ComponentName(context,JarvisAssistantService.class);
        ServiceInfo service=pm.getServiceInfo(assistant,PackageManager.GET_META_DATA);
        assertEquals("android.permission.BIND_VOICE_INTERACTION",service.permission);
        assertNotNull(service.metaData);
        assertTrue(service.metaData.getInt("android.voice_interaction")!=0);
        ServiceInfo session=pm.getServiceInfo(new ComponentName(context,JarvisSessionService.class),0);
        assertEquals("android.permission.BIND_VOICE_INTERACTION",session.permission);
        String previous=shell("settings get secure voice_interaction_service");
        assertTrue(previous.isEmpty()||previous.equals("null")||previous.matches("[A-Za-z0-9_.$/]+"));
        android.content.SharedPreferences prefs=context.getSharedPreferences("voice",0);
        boolean hadSetting=prefs.contains("charge_auto"),enabled=prefs.getBoolean("charge_auto",true);
        prefs.edit().putBoolean("charge_auto",false).commit();
        try {
            shell("settings put secure voice_interaction_service "+assistant.flattenToString());
            long deadline=SystemClock.elapsedRealtime()+15000;
            while(!JarvisAssistantService.ready&&SystemClock.elapsedRealtime()<deadline)Thread.sleep(100);
            assertTrue("Android must parse metadata and call the assistant's onReady",JarvisAssistantService.ready);
            assertFalse("Metadata test must not start recording",ListeningService.autoActive);
        } finally {
            if(previous.isEmpty()||previous.equals("null"))shell("settings delete secure voice_interaction_service");
            else shell("settings put secure voice_interaction_service "+previous);
            if(hadSetting)prefs.edit().putBoolean("charge_auto",enabled).commit();
            else prefs.edit().remove("charge_auto").commit();
        }
    }
}
