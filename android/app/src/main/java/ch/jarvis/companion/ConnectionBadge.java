package ch.jarvis.companion;

import android.app.*;
import android.os.*;
import android.widget.TextView;
import org.json.JSONObject;

/** Foreground heartbeat only. A reachable Jarvis is not a claim that a model is loaded. */
final class ConnectionBadge {
    private final Activity owner;
    private final TextView view;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private boolean running, pending;
    private int generation;
    private String summary="Laptop · Verbindung wird geprüft …",details="";
    private long checked;
    private String phoneSpeech="";
    void phoneSpeech(String value){phoneSpeech=value;render();}
    private final Runnable tick=new Runnable(){public void run(){render();check();if(running)handler.postDelayed(this,5000);}};
    ConnectionBadge(Activity owner,TextView view){this.owner=owner;this.view=view;
        view.setOnClickListener(v->new AlertDialog.Builder(owner).setTitle("Verbindung & Modelle").setMessage(details.isEmpty()?summary:details).setPositiveButton("OK",null).show());}
    void start(){running=true;generation++;checked=0;summary="Laptop · Verbindung wird geprüft …";handler.removeCallbacks(tick);handler.post(tick);}
    void stop(){running=false;generation++;handler.removeCallbacks(tick);}
    void render(){
        String local=!phoneSpeech.isEmpty()?phoneSpeech:ListeningService.wakeModelActive?"Wake-Word aktiv · Handy lokal / "+WakeModel.NAME:ListeningService.active?"Sprache · lokale Aufnahme, Verarbeitung auf Laptop":
            "Handy · Offline-Befehle; kein lokales Sprachmodell aktiv";
        String age=checked==0?"":" · vor "+Math.max(0,(SystemClock.elapsedRealtime()-checked)/1000)+" s geprüft";
        view.setText(summary+age+"\n"+local);
    }
    private void check(){
        if(pending)return;
        pending=true;int request=generation;
        new Thread(()->{
            String next,info;
            try{
                String base=VoiceClient.base(owner);
                JSONObject s=VoiceClient.json(VoiceClient.request(base,"/api/phone/status",null,"",3000));
                if(!s.has("configured")||!s.has("server_time"))throw new Exception("Kein kompatibler Jarvis-Dienst");
                JSONObject configured=s.getJSONObject("configured"),active=s.optJSONObject("active"),last=s.optJSONObject("last"),speech=s.optJSONObject("speech");
                next="Laptop · verbunden";
                JSONObject activeSpeech=speech==null?null:speech.optJSONObject("active");
                if(activeSpeech!=null&&!activeSpeech.optString("model").isEmpty())next+="\nSprache aktiv · Laptop · "+activeSpeech.optString("profile")+" / "+activeSpeech.optString("model");
                if(active!=null&&!active.optString("model").isEmpty())next+="\nKI aktiv · "+label(active);
                else next+="\nKI eingestellt · "+label(configured);
                info="Jarvis-Dienst erreichbar: "+base+"\n\nEingestellt: "+label(configured)+
                    "\nAktiv: "+(active==null||active.optString("model").isEmpty()?"keine KI-Anfrage":label(active))+
                    "\nZuletzt: "+(last==null||last.optString("model").isEmpty()?"noch keine bestätigte KI-Antwort":label(last)+" · "+last.optString("time"))+
                    "\n\nLaptop-Sprache: "+(speech==null?"unbekannt":speech.optString("profile")+" / "+speech.optString("model")+(speech.optBoolean("ready")?" · installiert":" · fehlt"))+
                    "\nHandy-KI: Offline-Befehle ohne LLM. Android-Spracherkennung wird nur beim Sprechen aktiv. Modellname wird von Android nicht offengelegt."+
                    "\n\nVerbunden bedeutet: Der Jarvis-Dienst antwortet. Ob Ollama oder ein Cloud-Anbieter die nächste Anfrage ausführen kann, steht erst nach deren Antwort fest.";
            }catch(Exception e){next="Laptop · nicht erreichbar / offline";info="Keine bestätigte Verbindung. Offline-Befehle und lokale Listen bleiben verfügbar. Tailscale, Laptop und Jarvis-Dienst prüfen. Bei älterem Server zuerst git pull --ff-only und bash update.sh ausführen.\n\nKein Handy-LLM in Jarvis eingebunden. Eine eingestellte Cloud-KI wird ebenfalls über den Laptop erreicht.";}
            final String result=next,description=info;
            owner.runOnUiThread(()->{pending=false;if(!running||request!=generation)return;summary=result;details=description;checked=SystemClock.elapsedRealtime();render();});
        },"jarvis-heartbeat").start();
    }
    private static String label(JSONObject model){return ("cloud".equals(model.optString("provider"))?"Online":"Laptop lokal")+" · "+model.optString("model","unbekannt");}
}
