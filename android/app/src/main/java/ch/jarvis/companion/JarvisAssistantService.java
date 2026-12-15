package ch.jarvis.companion;

import android.service.voice.VoiceInteractionService;

/** Android keeps the selected voice assistant bound, including while locked. */
public class JarvisAssistantService extends VoiceInteractionService {
    static volatile boolean ready;
    private ChargingListen charging;

    @Override public void onReady() {
        super.onReady();
        if (charging != null) charging.close();
        charging = new ChargingListen(this, false);
        charging.open();
        ready = true;
    }

    @Override public void onShutdown() {
        ready = false;
        if (charging != null) charging.close();
        ChargingListen.stopAuto(this);
        super.onShutdown();
    }

    @Override public void onDestroy() {
        ready = false;
        if (charging != null) charging.close();
        super.onDestroy();
    }
}
