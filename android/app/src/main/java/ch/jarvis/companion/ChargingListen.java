package ch.jarvis.companion;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.service.voice.VoiceInteractionService;

/** Observes power in the visible app or the system-bound voice assistant. */
final class ChargingListen {
    private final Context context;
    private final boolean visible;
    private boolean registered;
    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent intent) { evaluate(); }
    };

    ChargingListen(Context context, boolean visible) {
        this.context = context;
        this.visible = visible;
    }

    static boolean plugged(Context context) {
        Intent battery = context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return battery != null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    static boolean enabled(Context context) {
        return context.getSharedPreferences("voice", 0).getBoolean("charge_auto", true);
    }

    static void pause(Context context) {
        context.getSharedPreferences("voice", 0).edit()
            .putBoolean("charge_paused", plugged(context)).apply();
    }

    static void stop(Context context) {
        pause(context);
        context.stopService(new Intent(context, ListeningService.class));
    }

    static void stopAuto(Context context) {
        if (ListeningService.autoActive) {
            context.stopService(new Intent(context, ListeningService.class));
        }
    }

    static boolean mayStart(boolean enabled, boolean powered, boolean paused,
            boolean permitted, boolean active, boolean recording) {
        return enabled && powered && !paused && permitted && !active && !recording;
    }

    void open() {
        if (registered) return;
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            context.registerReceiver(receiver, filter);
        }
        registered = true;
        evaluate();
    }

    void close() {
        if (registered) context.unregisterReceiver(receiver);
        registered = false;
    }

    void evaluate() {
        boolean powered = plugged(context);
        android.content.SharedPreferences prefs = context.getSharedPreferences("voice", 0);
        if (!powered) prefs.edit().putBoolean("charge_paused", false).apply();
        if (!powered || !enabled(context)) {
            stopAuto(context);
            prefs.edit().putString("charge_status", powered ? "Ladeautomatik ausgeschaltet" : "Wartet auf Stromversorgung").apply();
            return;
        }
        boolean permitted = context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
            && (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED);
        if (!mayStart(true, true, prefs.getBoolean("charge_paused", false), permitted,
                ListeningService.active, RecorderService.recording)) {
            String status = ListeningService.autoActive ? "Ladeautomatik hört still zu"
                : prefs.getBoolean("charge_paused", false) ? "Pausiert bis zum nächsten Einstecken"
                : !permitted ? "Mikrofon und Benachrichtigungen freigeben" : "Andere Aufnahme läuft";
            prefs.edit().putString("charge_status", status).apply();
            return;
        }
        if (!visible && !VoiceInteractionService.isActiveService(context,
                new ComponentName(context, JarvisAssistantService.class))) {
            prefs.edit().putString("charge_status", "Für Hintergrundstart Jarvis als digitalen Assistenten wählen").apply();
            return;
        }
        try {
            VoiceClient.base(context);
            context.startForegroundService(new Intent(context, ListeningService.class)
                .putExtra("mode", "silent").putExtra("charge_auto", true));
            prefs.edit().putString("charge_status", "Ladeautomatik startet stilles Zuhören").apply();
        } catch (Exception e) {
            prefs.edit().putString("charge_status", "Start nicht möglich. Jarvis-Adresse, Mikrofonfreigabe und Assistenten-Auswahl prüfen.").apply();
        }
    }
}
