package ch.jarvis.companion;

import android.Manifest;
import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.speech.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.*;

/** A local-first home screen. No server or microphone is started at launch. */
public class PhoneActivity extends Activity {
    private LinearLayout page;
    private TextView reply;
    private EditText input;
    private SpeechRecognizer speech;
    private Button speak;
    private TextClock clock;
    private static final int PAPER=Color.rgb(229,232,226), MUTED=Color.rgb(149,155,150);

    @Override public void onCreate(Bundle saved){super.onCreate(saved);home();}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);home();}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(10),0,dp(10));return v;}
    private Button button(String label,Runnable action){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(PAPER);b.setOnClickListener(v->action.run());return b;}
    private void home(){
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setPadding(dp(28),dp(18),dp(28),dp(18));page.setBackgroundColor(Color.rgb(13,16,15));
        page.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(28)+bars.left,dp(18)+bars.top,dp(28)+bars.right,dp(18)+bars.bottom);}else v.setPadding(dp(28)+i.getSystemWindowInsetLeft(),dp(18)+i.getSystemWindowInsetTop(),dp(28)+i.getSystemWindowInsetRight(),dp(18)+i.getSystemWindowInsetBottom());return i;});
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(page);setContentView(scroll);
        TextView title=text("Jarvis",24,PAPER);title.setContentDescription("Jarvis. Lange drücken für Werkzeuge und Rückweg.");title.setOnLongClickListener(v->{tools();return true;});page.addView(title);
        clock=new TextClock(this);clock.setFormat24Hour("HH:mm");clock.setFormat12Hour("HH:mm");clock.setTextSize(64);clock.setTextColor(PAPER);page.addView(clock);
        TextClock date=new TextClock(this);date.setFormat24Hour("EEEE, d. MMMM");date.setFormat12Hour("EEEE, d. MMMM");date.setTextColor(MUTED);date.setTextSize(16);page.addView(date);
        Space gap=new Space(this);page.addView(gap,new LinearLayout.LayoutParams(1,dp(35)));
        page.addView(text("Was kann ich für dich tun?",25,PAPER));
        page.setFocusableInTouchMode(true);
        input=new EditText(this);input.setTextColor(PAPER);input.setHintTextColor(MUTED);input.setHint("Zum Beispiel: Öffne Kamera");input.setMinLines(1);input.setMaxLines(4);input.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);page.addView(input);
        page.addView(button("Erledigen",()->submit(input.getText().toString())));
        speak=button("Sprechen",this::listen);page.addView(speak);
        reply=text("Apps öffnen und Notizen speichern – auch ohne Laptop.",16,MUTED);reply.setTextIsSelectable(true);page.addView(reply);
        page.addView(button("Jarvis-Gespräch",()->startActivity(new Intent(this,MainActivity.class))));
        page.addView(text("Weniger Bildschirm. Mehr Leben.",13,MUTED));
        if(!prefs().getBoolean("introduced",false)){
            new AlertDialog.Builder(this).setTitle("Dein ruhiger Startbildschirm")
                .setMessage("Tippe oder sprich: Öffne Kamera, Notiz: Milch kaufen, Zeige Notizen.\n\nDein versteckter Rückweg: Jarvis oben lange drücken. Dort findest du alle Apps, Einrichtung und den normalen Pixel-Startbildschirm.\n\nSprachtext wird vor dem Ausführen angezeigt. Das bisherige Jarvis-Gespräch benötigt weiterhin den Laptop.")
                .setPositiveButton("Los geht’s",(d,w)->prefs().edit().putBoolean("introduced",true).apply()).show();
        }
    }
    private android.content.SharedPreferences prefs(){return getSharedPreferences("phone",0);}
    void submit(String raw){
        String value=raw.trim();if(value.isEmpty())return;
        String low=value.toLowerCase(Locale.GERMAN);
        if(low.startsWith("notiz:")||low.startsWith("notiz ")||low.startsWith("merke dir ")){
            String body=value.substring(low.startsWith("merke dir ")?10:6).trim();
            if(body.isEmpty()){reply.setText("Was soll ich mir merken?");return;}
            try{JSONArray notes=new JSONArray(prefs().getString("notes","[]"));notes.put(new JSONObject().put("text",body).put("time",System.currentTimeMillis()));
                if(!prefs().edit().putString("notes",notes.toString()).commit()){reply.setText("Notiz konnte nicht gespeichert werden. Bitte erneut versuchen.");return;}
                input.setText("");reply.setText("Auf deinem Handy gespeichert: "+body);
            }catch(Exception e){reply.setText("Notiz konnte nicht gespeichert werden.");}return;
        }
        if(low.equals("notizen")||low.equals("zeige notizen")||low.equals("meine notizen")){notes();return;}
        if(low.startsWith("öffne ")||low.startsWith("oeffne ")||low.startsWith("starte ")){openApp(value.substring(value.indexOf(' ')+1).trim());return;}
        if(low.equals("kamera")){launch(new Intent("android.media.action.STILL_IMAGE_CAMERA"));return;}
        if(low.equals("telefon")){launch(new Intent(Intent.ACTION_DIAL));return;}
        if(low.equals("dateien")){launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE));return;}
        if(low.equals("einstellungen")){launch(new Intent(Settings.ACTION_SETTINGS));return;}
        reply.setText("Für diesen Wunsch öffne das Jarvis-Gespräch. Lokal verstehe ich bisher: Öffne [App], Notiz: [Text], Zeige Notizen, Kamera, Telefon und Dateien.");
    }
    private List<ResolveInfo> apps(){
        List<ResolveInfo> all=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        all.removeIf(a->a.activityInfo.packageName.equals(getPackageName()));
        all.sort(Comparator.comparing(a->a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)));return all;
    }
    private void openApp(String name){
        if(name.isEmpty()){reply.setText("Welche App möchtest du öffnen?");return;}
        String q=name.toLowerCase(Locale.GERMAN);List<ResolveInfo> exact=new ArrayList<>(),partial=new ArrayList<>();
        for(ResolveInfo a:apps()){String label=a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.GERMAN);if(label.equals(q))exact.add(a);else if(label.contains(q))partial.add(a);}
        List<ResolveInfo> matches=exact.isEmpty()?partial:exact;
        if(matches.size()==1){launchApp(matches.get(0));return;}
        if(matches.isEmpty()){
            if(q.equals("kamera")||q.equals("telefon")||q.equals("dateien")||q.equals("einstellungen")){submit(q);return;}
            reply.setText("Keine passende App gefunden. Versuche den angezeigten App-Namen.");return;
        }chooseApps(matches);
    }
    private void chooseApps(List<ResolveInfo> list){String[] labels=new String[list.size()];for(int n=0;n<labels.length;n++)labels[n]=list.get(n).loadLabel(getPackageManager()).toString();
        new AlertDialog.Builder(this).setTitle("App auswählen").setItems(labels,(d,w)->launchApp(list.get(w))).setNegativeButton("Zurück",null).show();}
    private void launchApp(ResolveInfo app){launch(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(new ComponentName(app.activityInfo.packageName,app.activityInfo.name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));}
    private void launch(Intent intent){try{startActivity(intent);}catch(RuntimeException e){reply.setText("Diese Funktion ist auf dem Gerät nicht verfügbar.");}}
    private void tools(){new AlertDialog.Builder(this).setTitle("Werkzeuge").setItems(new String[]{"Alle Apps","Lokale Notizen","Als Startbildschirm verwenden","Pixel-Startbildschirm wählen","Android-Einstellungen","Jarvis-Verbindung & Sprache","Notizen exportieren"},(d,w)->{
        switch(w){case 0:chooseApps(apps());break;case 1:notes();break;case 2:RoleManager rm=getSystemService(RoleManager.class);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME)&&!rm.isRoleHeld(RoleManager.ROLE_HOME))launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME));else launch(new Intent(Settings.ACTION_HOME_SETTINGS));break;case 3:launch(new Intent(Settings.ACTION_HOME_SETTINGS));break;case 4:launch(new Intent(Settings.ACTION_SETTINGS));break;case 5:launch(new Intent(this,VoiceSettingsActivity.class));break;case 6:exportNotes();break;}
    }).setNegativeButton("Schliessen",null).show();}
    private String notesText(){StringBuilder out=new StringBuilder();try{JSONArray notes=new JSONArray(prefs().getString("notes","[]"));for(int i=notes.length()-1;i>=0;i--){JSONObject n=notes.getJSONObject(i);out.append(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(n.getLong("time")))).append("\n").append(n.getString("text")).append("\n\n");}}catch(Exception e){return "Notizen konnten nicht gelesen werden.";}return out.length()==0?"Noch keine lokalen Notizen.":out.toString();}
    private void notes(){TextView content=text(notesText(),16,PAPER);content.setTextIsSelectable(true);content.setPadding(dp(22),dp(12),dp(22),dp(12));ScrollView scroll=new ScrollView(this);scroll.addView(content);new AlertDialog.Builder(this).setTitle("Notizen · auf diesem Handy").setView(scroll).setPositiveButton("Schliessen",null).setNeutralButton("Exportieren",(d,w)->exportNotes()).show();}
    private void exportNotes(){launch(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,notesText()),"Notizen sichern"));}
    private void listen(){
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},81);return;}
        if(Build.VERSION.SDK_INT<31||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){reply.setText("Lokale Spracherkennung ist nicht verfügbar. Bitte tippen oder das bestehende Jarvis-Gespräch verwenden.");return;}
        try{
            if(speech!=null)speech.destroy();speech=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            speech.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){speak.setText("Ich höre zu …");}
                public void onBeginningOfSpeech(){} public void onRmsChanged(float v){} public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){speak.setText("Sprechen");}
                public void onError(int code){speak.setText("Sprechen");reply.setText("Spracherkennung nicht verfügbar ("+code+"). Prüfe das deutsche Offline-Sprachmodell oder tippe deinen Wunsch.");}
                public void onResults(Bundle b){speak.setText("Sprechen");ArrayList<String> found=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(found!=null&&!found.isEmpty()){input.setText(found.get(0));reply.setText("Bitte prüfen und auf Erledigen tippen.");}}
                public void onPartialResults(Bundle b){} public void onEvent(int n,Bundle b){}
            });
            Intent request=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"de-DE").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
            speech.startListening(request);
        }catch(RuntimeException e){speak.setText("Sprechen");reply.setText("Lokales Mikrofon konnte nicht gestartet werden. Bitte tippen.");}
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){super.onRequestPermissionsResult(code,permissions,results);if(code==81){if(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)listen();else reply.setText("Du kannst deinen Wunsch weiterhin eintippen.");}}
    @Override protected void onPause(){if(speech!=null){speech.destroy();speech=null;}if(speak!=null)speak.setText("Sprechen");super.onPause();}
    @Override public void onBackPressed(){home();}
}
