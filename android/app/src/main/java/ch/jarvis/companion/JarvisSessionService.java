package ch.jarvis.companion;

import android.content.Intent;
import android.os.Bundle;
import android.service.voice.*;

/** The system assistant gesture opens the existing Jarvis phone interface. */
public class JarvisSessionService extends VoiceInteractionSessionService {
    @Override public VoiceInteractionSession onNewSession(Bundle args) {
        return new VoiceInteractionSession(this) {
            @Override public void onShow(Bundle args, int flags) {
                super.onShow(args, flags);
                startAssistantActivity(new Intent(JarvisSessionService.this, PhoneActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                hide();
            }
        };
    }
}
