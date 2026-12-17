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
    private ChargingListen chargingMonitor;
    private ConnectionBadge connectionBadge;
    private boolean germanFallback;
    private LinearLayout page;
    private ImageView wallpaper;
    private static final int PICK_WALLPAPER=82;
    private TextView reply;
    private EditText input;
    private SpeechRecognizer speech, downloadRecognizer;
    private VoiceOrb speak;
    private boolean listening, finalizing, sendSpeech, review, busy;
    private int requestGeneration;
    private boolean foreground;
    private TextClock clock;
    private final Handler syncHandler=new Handler(Looper.getMainLooper());
    private final Runnable syncTick=new Runnable(){public void run(){PocketSync.start(PhoneActivity.this);syncHandler.postDelayed(this,15000);}};
    private static final int PAPER=Color.rgb(229,232,226), MUTED=Color.rgb(149,155,150);

    @Override public void onCreate(Bundle saved){super.onCreate(saved);home();}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);}
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int size,int color){TextView v=new TextView(this);v.setText(value);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(10),0,dp(10));return v;}
    private void home(){
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);page.setGravity(Gravity.CENTER_HORIZONTAL);page.setPadding(dp(28),dp(18),dp(28),dp(18));
        page.setOnApplyWindowInsetsListener((v,i)->{if(Build.VERSION.SDK_INT>=30){android.graphics.Insets bars=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(28)+bars.left,dp(18)+bars.top,dp(28)+bars.right,dp(18)+bars.bottom);}else v.setPadding(dp(28)+i.getSystemWindowInsetLeft(),dp(18)+i.getSystemWindowInsetTop(),dp(28)+i.getSystemWindowInsetRight(),dp(18)+i.getSystemWindowInsetBottom());return i;});
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(page);
        FrameLayout background=new FrameLayout(this);
        background.setBackgroundColor(Color.rgb(13,16,15));
        wallpaper=new ImageView(this);
        wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
        wallpaper.setAlpha(.48f);
        wallpaper.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        background.addView(wallpaper,new FrameLayout.LayoutParams(-1,-1));
        background.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        setContentView(background);
        TextView title=text("Jarvis",24,PAPER);title.setContentDescription("Jarvis. Lange drücken für Werkzeuge und Rückweg.");title.setOnLongClickListener(v->{tools();return true;});page.addView(title);
        TextView connection=text("",12,MUTED);connection.setGravity(Gravity.CENTER);page.addView(connection);
        connectionBadge=new ConnectionBadge(this,connection);
        clock=new TextClock(this);clock.setFormat24Hour("HH:mm");clock.setFormat12Hour("HH:mm");clock.setTextSize(64);clock.setTextColor(PAPER);page.addView(clock);
        TextClock date=new TextClock(this);date.setFormat24Hour("EEEE, d. MMMM");date.setFormat12Hour("EEEE, d. MMMM");date.setTextColor(MUTED);date.setTextSize(16);page.addView(date);
        page.setFocusableInTouchMode(true);
        page.addView(new Space(this),new LinearLayout.LayoutParams(1,0,1));
        speak=new VoiceOrb(this);
        speak.setOnClickListener(v->voiceTap());
        page.addView(speak,new LinearLayout.LayoutParams(dp(160),dp(160)));
        input=new EditText(this);
        input.setBackground(null);
        input.setGravity(Gravity.CENTER);
        input.setTextColor(PAPER);
        input.setHintTextColor(MUTED);
        input.setSingleLine(true);
        input.setMinHeight(dp(48));
        input.setContentDescription("Wunsch eingeben");
        input.setOnFocusChangeListener((v,focused)->input.setHint(focused?"Schreib Jarvis …":""));
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener((v,action,event)->{
            if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_SEND)return false;
            if(!busy && speech==null)sendInput();
            return true;
        });
        page.addView(input,new LinearLayout.LayoutParams(-1,-2));
        reply=text("",16,MUTED);
        reply.setGravity(Gravity.CENTER);
        reply.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        page.addView(reply);
        page.addView(new Space(this),new LinearLayout.LayoutParams(1,0,2));
        page.requestFocus();
        updateWallpaper();
        RoleManager roles=getSystemService(RoleManager.class);
        if(!prefs().getBoolean("homeSetupOffered",false)&&roles!=null&&
                roles.isRoleAvailable(RoleManager.ROLE_HOME)&&!roles.isRoleHeld(RoleManager.ROLE_HOME)){
            prefs().edit().putBoolean("homeSetupOffered",true).apply();
            new AlertDialog.Builder(this).setTitle("Jarvis als Startbildschirm")
                .setMessage("Wähle Jarvis als Standard, damit dich die Home-Geste hierher bringt. Tippe unter den Kreis, um zu schreiben. Halte «Jarvis» gedrückt, um Werkzeuge zu öffnen.")
                .setPositiveButton("Einrichten",(dialog,which)->launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME)))
                .setNegativeButton("Später",null).show();
        }
    }

    private void sendInput(){
        String command=input.getText().toString();
        input.setText("");
        review=false;
        getSystemService(android.view.inputmethod.InputMethodManager.class)
            .hideSoftInputFromWindow(input.getWindowToken(),0);
        page.requestFocus();
        updateOrb();
        submit(command);
    }

    private android.content.SharedPreferences prefs(){return getSharedPreferences("phone",0);}
    void submit(String raw){
        String value=SwissCommand.normalize(raw);if(value.isEmpty())return;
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
        if(low.equals("listen")||low.equals("zeige listen")){collections();return;}
        ListCommand listCommand=ListCommand.parse(value);
        if(listCommand!=null){
            if(listCommand.show)showList(listCommand.list);else addListItem(listCommand.list,listCommand.text);
            return;
        }
        if(low.startsWith("auf die liste ")||low.startsWith("auf liste ")){chooseList(value.replaceFirst("(?iu)^auf (?:die )?liste ",""));return;}
        if(low.startsWith("öffne ")||low.startsWith("oeffne ")||low.startsWith("starte ")){openApp(value.substring(value.indexOf(' ')+1).trim());return;}
        if(low.equals("kamera")){launch(new Intent("android.media.action.STILL_IMAGE_CAMERA"));return;}
        if(low.equals("telefon")){launch(new Intent(Intent.ACTION_DIAL));return;}
        if(low.equals("dateien")){launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE));return;}
        if(low.equals("einstellungen")){launch(new Intent(Settings.ACTION_SETTINGS));return;}
        if(low.matches("termin(?:[:\\s].*)?")){openOfflineAppointment(value);return;}
        if(!matchInstalledApp(value))askJarvis(value);
    }
    private void openOfflineAppointment(String command){
        OfflineAppointment draft=OfflineAppointment.parse(command,java.time.ZonedDateTime.now());
        if(draft==null){
            input.setText(command);
            reply.setText("Gib einen zukünftigen Zeitpunkt und einen Titel an. Beispiel: Termin nächsten Samstag 17:30 Training mit Anja.");
            return;
        }
        Intent editor=new Intent(Intent.ACTION_INSERT,android.provider.CalendarContract.Events.CONTENT_URI)
            .putExtra(android.provider.CalendarContract.Events.TITLE,draft.title)
            .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME,draft.start.toInstant().toEpochMilli())
            .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME,draft.start.plusMinutes(30).toInstant().toEpochMilli());
        try{
            reply.setText("");
            startActivity(editor);
        }catch(ActivityNotFoundException e){
            input.setText(command);
            reply.setText("Keine Kalender-App zum Anlegen des Termins verfügbar.");
        }
    }
    private List<ResolveInfo> apps(){
        List<ResolveInfo> all=getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0);
        all.removeIf(a->a.activityInfo.packageName.equals(getPackageName()));
        all.sort(Comparator.comparing(a->a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)));return all;
    }
    private void openApp(String name){
        if(name.isEmpty()){reply.setText("Welche App möchtest du öffnen?");return;}
        if(matchInstalledApp(name))return;
        String q=name.toLowerCase(Locale.GERMAN);List<ResolveInfo> exact=new ArrayList<>(),partial=new ArrayList<>();
        for(ResolveInfo a:apps()){String label=a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.GERMAN);if(label.equals(q))exact.add(a);else if(label.contains(q))partial.add(a);}
        List<ResolveInfo> matches=exact.isEmpty()?partial:exact;
        if(matches.size()==1){launchApp(matches.get(0));return;}
        if(matches.isEmpty()){
            if(q.equals("kamera")||q.equals("telefon")||q.equals("dateien")||q.equals("einstellungen")){submit(q);return;}
            askJarvis("Öffne "+name);return;
        }chooseApps(matches);
    }
    private boolean matchInstalledApp(String name){
        List<ResolveInfo> installed=apps();
        List<String> labels=new ArrayList<>();
        for(ResolveInfo app:installed)labels.add(app.loadLabel(getPackageManager()).toString());
        List<ResolveInfo> matches=new ArrayList<>();
        for(int index:AppNameMatcher.best(name,labels))matches.add(installed.get(index));
        if(matches.isEmpty())return false;
        reply.setText("");
        if(matches.size()==1)launchApp(matches.get(0));else chooseApps(matches);
        return true;
    }
    private void chooseApps(List<ResolveInfo> list){String[] labels=new String[list.size()];for(int n=0;n<labels.length;n++)labels[n]=list.get(n).loadLabel(getPackageManager()).toString();
        new AlertDialog.Builder(this).setTitle("App auswählen").setItems(labels,(d,w)->launchApp(list.get(w))).setNegativeButton("Zurück",null).show();}
    private void launchApp(ResolveInfo app){launch(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(new ComponentName(app.activityInfo.packageName,app.activityInfo.name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));}
    private void launch(Intent intent){try{startActivity(intent);}catch(RuntimeException e){reply.setText("Diese Funktion ist auf dem Gerät nicht verfügbar.");}}
    private void tools(){
        new AlertDialog.Builder(this).setTitle("Jarvis").setItems(new String[]{"Notizen & Listen",ListeningService.active?"Zuhören stoppen":"Still zuhören","Termine & Aufgaben","Einstellungen","JEV-Experiment"},(d,w)->{
            switch(w){case 0:collections();break;case 1:if(ListeningService.active)ChargingListen.stop(this);else launch(new Intent(this,VoiceSettingsActivity.class).putExtra("listen_mode","silent"));break;
            case 2:launch(new Intent(this,MainActivity.class).putExtra("agenda_view","overview"));break;case 3:phoneSettings();break;case 4:launch(new Intent(this,MainActivity.class).putExtra("agenda_view","invest"));break;}
        }).setNegativeButton("Schliessen",null).show();
    }
    private void phoneSettings(){
        new AlertDialog.Builder(this).setTitle("Einstellungen").setItems(new String[]{"Verbindung & Sprache","Hintergrundbild","Startbildschirm wechseln","Alle Apps · Rückweg","Hilfe & weitere Funktionen"},(d,w)->{
            switch(w){case 0:launch(new Intent(this,VoiceSettingsActivity.class));break;case 1:wallpaperOptions();break;
            case 2:RoleManager rm=getSystemService(RoleManager.class);if(rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_HOME)&&!rm.isRoleHeld(RoleManager.ROLE_HOME))launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME));else launch(new Intent(Settings.ACTION_HOME_SETTINGS));break;
            case 3:chooseApps(apps());break;case 4:moreTools();break;}
        }).setNegativeButton("Zurück",(d,w)->tools()).show();
    }
    private void moreTools(){new AlertDialog.Builder(this).setTitle("Weitere Funktionen").setItems(new String[]{"Befehle","Jarvis-Gespräch","Android-Einstellungen"},(d,w)->{if(w==0)offlineCommands();else if(w==1)launch(new Intent(this,MainActivity.class));else launch(new Intent(Settings.ACTION_SETTINGS));}).setNegativeButton("Zurück",(d,w)->phoneSettings()).show();}
    private PocketStore pocket(){return new PocketStore(prefs());}
    private void storageError(){reply.setText("Daten konnten nicht gelesen oder gespeichert werden. Bitte erneut versuchen. Bestehende Daten werden nicht ersetzt.");}
    private void collections(){
        PocketSync.start(this);
        try{List<String> lists=pocket().names();List<String> labels=new ArrayList<>();labels.add("Notizen");labels.addAll(lists);
            new AlertDialog.Builder(this).setTitle("Notizen & Listen · "+prefs().getString("sync_status","Abgleich wird gestartet")).setItems(labels.toArray(new String[0]),(d,w)->{if(w==0)notes();else showList(lists.get(w-1));})
                .setNeutralButton("Neue Liste",(d,w)->{EditText name=new EditText(this);name.setHint("Listenname");AlertDialog create=new AlertDialog.Builder(this).setTitle("Neue Liste").setView(name).setPositiveButton("Erstellen",null).setNegativeButton("Abbrechen",null).create();create.setOnShowListener(v->create.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{try{String n=ListCommand.name(name.getText().toString());pocket().create(n);create.dismiss();showList(n);}catch(Exception e){name.setError("Bitte einen Namen mit 1–60 Zeichen eingeben.");}}));create.show();}).setNegativeButton("Schliessen",null).show();
        }catch(Exception e){storageError();}
    }
    private void chooseList(String body){
        if(body.trim().isEmpty()){collections();return;}
        try{List<String> lists=pocket().names();new AlertDialog.Builder(this).setTitle("Auf welche Liste?").setMessage(null).setItems(lists.toArray(new String[0]),(d,w)->addListItem(lists.get(w),body)).setNegativeButton("Abbrechen",null).show();}catch(Exception e){storageError();}
    }
    private void addListItem(String name,String body){
        try{if(body.trim().isEmpty())return;pocket().add(name,body.trim());reply.setText("Auf «"+ListCommand.name(name)+"»: "+body.trim());}catch(Exception e){storageError();}
    }
    private LinearLayout rowsView(){LinearLayout rows=new LinearLayout(this);rows.setOrientation(LinearLayout.VERTICAL);rows.setPadding(dp(18),dp(8),dp(18),dp(8));return rows;}
    private void showList(String name){
        try{JSONArray entries=pocket().items(name);LinearLayout rows=rowsView();
            if(entries.length()==0)rows.addView(text("Noch keine Einträge.",16,MUTED));
            final AlertDialog[] dialog=new AlertDialog[1];
            for(int i=0;i<entries.length();i++){
                JSONObject item=entries.getJSONObject(i);String id=item.getString("id"),body=item.getString("text");boolean done=item.optBoolean("done");
                LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);
                CheckBox check=new CheckBox(this);check.setText(body);check.setTextColor(PAPER);check.setChecked(done);check.setMinHeight(dp(48));
                if(done)check.setPaintFlags(check.getPaintFlags()|android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);
                check.setOnCheckedChangeListener((v,checked)->{try{pocket().item(name,id,false,checked);check.setPaintFlags(checked?check.getPaintFlags()|android.graphics.Paint.STRIKE_THRU_TEXT_FLAG:check.getPaintFlags()&~android.graphics.Paint.STRIKE_THRU_TEXT_FLAG);}catch(Exception e){dialog[0].dismiss();storageError();}});
                row.addView(check,new LinearLayout.LayoutParams(0,-2,1));
                Button remove=new Button(this);remove.setText("×");remove.setContentDescription("Eintrag löschen: "+body);remove.setMinWidth(dp(48));remove.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Eintrag löschen?").setMessage(body).setPositiveButton("Löschen",(d,w)->{try{pocket().item(name,id,true,false);dialog[0].dismiss();showList(name);}catch(Exception e){storageError();}}).setNegativeButton("Behalten",null).show());row.addView(remove,new LinearLayout.LayoutParams(dp(56),-2));rows.addView(row);
            }
            ScrollView scroll=new ScrollView(this);scroll.addView(rows);
            dialog[0]=new AlertDialog.Builder(this).setTitle(name).setView(scroll).setPositiveButton("Schliessen",null).setNeutralButton("Hinzufügen",(d,w)->{
                EditText entry=new EditText(this);entry.setHint("Neuer Eintrag");AlertDialog add=new AlertDialog.Builder(this).setTitle(name).setView(entry).setPositiveButton("Hinzufügen",null).setNegativeButton("Abbrechen",(x,y)->showList(name)).create();add.setOnShowListener(v->add.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{if(entry.getText().toString().trim().isEmpty()){entry.setError("Bitte einen Eintrag schreiben.");return;}try{pocket().add(name,entry.getText().toString().trim());add.dismiss();showList(name);}catch(Exception e){storageError();}}));add.show();
            }).setNegativeButton("Listen",(d,w)->collections()).create();dialog[0].show();
        }catch(Exception e){storageError();}
    }
    private void wallpaperOptions(){
        new AlertDialog.Builder(this).setTitle("Hintergrundbild")
            .setItems(new String[]{"Foto auswählen","Dunkler Hintergrund"},(dialog,choice)->{
                if(choice==0){
                    Intent picker=new Intent(Intent.ACTION_OPEN_DOCUMENT)
                        .addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
                    try{startActivityForResult(picker,PICK_WALLPAPER);}
                    catch(ActivityNotFoundException e){reply.setText("Die Fotoauswahl ist nicht verfügbar.");}
                }else{
                    replaceWallpaper(null);
                    updateWallpaper();
                }
            }).show();
    }
    private void replaceWallpaper(String next){
        String previous=prefs().getString("wallpaper",null);
        prefs().edit().putString("wallpaper",next).apply();
        if(previous!=null&&!previous.equals(next)){
            try{getContentResolver().releasePersistableUriPermission(Uri.parse(previous),Intent.FLAG_GRANT_READ_URI_PERMISSION);}
            catch(SecurityException ignored){}
        }
    }
    private void updateWallpaper(){
        String saved=prefs().getString("wallpaper",null);
        wallpaper.setImageDrawable(null);
        if(saved==null)return;
        try{wallpaper.setImageDrawable(decodeWallpaper(Uri.parse(saved)));}
        catch(java.io.IOException|RuntimeException e){reply.setText("Das Hintergrundbild ist nicht verfügbar.");}
    }
    private android.graphics.drawable.Drawable decodeWallpaper(Uri uri)throws java.io.IOException{
        return android.graphics.ImageDecoder.decodeDrawable(
            android.graphics.ImageDecoder.createSource(getContentResolver(),uri),(decoder,info,source)->{
                int size=Math.max(info.getSize().getWidth(),info.getSize().getHeight());
                decoder.setTargetSampleSize(Math.max(1,(size+1599)/1600));
            });
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=PICK_WALLPAPER||result!=RESULT_OK||data==null||data.getData()==null)return;
        Uri uri=data.getData();
        try{
            android.graphics.drawable.Drawable photo=decodeWallpaper(uri);
            getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
            replaceWallpaper(uri.toString());
            wallpaper.setImageDrawable(photo);
            reply.setText("");
        }catch(java.io.IOException|RuntimeException e){reply.setText("Das Foto konnte nicht als Hintergrund geöffnet werden.");}
    }

    private String notesText(){StringBuilder out=new StringBuilder();try{JSONArray notes=new JSONArray(prefs().getString("notes","[]"));for(int i=notes.length()-1;i>=0;i--){JSONObject n=notes.getJSONObject(i);out.append(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(n.getLong("time")))).append("\n").append(n.getString("text")).append("\n\n");}}catch(Exception e){return "Notizen konnten nicht gelesen werden.";}return out.length()==0?"Noch keine lokalen Notizen.":out.toString();}
    private void notes(){
        try{JSONArray entries=pocket().notes();LinearLayout rows=rowsView();final AlertDialog[] dialog=new AlertDialog[1];
            if(entries.length()==0)rows.addView(text("Noch keine lokalen Notizen.",16,MUTED));
            for(int i=entries.length()-1;i>=0;i--){JSONObject item=entries.getJSONObject(i);String id=item.getString("id"),body=item.getString("text");
                TextView content=text(java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.SHORT,java.text.DateFormat.SHORT).format(new Date(item.getLong("time")))+"\n"+body,16,PAPER);content.setTextIsSelectable(true);rows.addView(content);
                Button remove=new Button(this);remove.setText("Notiz löschen");remove.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Notiz löschen?").setMessage(body).setPositiveButton("Löschen",(d,w)->{try{pocket().deleteNote(id);dialog[0].dismiss();notes();}catch(Exception e){storageError();}}).setNegativeButton("Behalten",null).show());rows.addView(remove);
            }
            ScrollView scroll=new ScrollView(this);scroll.addView(rows);dialog[0]=new AlertDialog.Builder(this).setTitle("Notizen · auf diesem Handy").setView(scroll).setPositiveButton("Schliessen",null).setNeutralButton("Exportieren",(d,w)->exportNotes()).setNegativeButton("Listen",(d,w)->collections()).create();dialog[0].show();
        }catch(Exception e){storageError();}
    }
    private void exportNotes(){launch(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,notesText()),"Notizen sichern"));}
    private void offlineCommands(){
        new AlertDialog.Builder(this).setTitle("Offline-Befehle")
            .setMessage("App-Namen direkt eingeben: ChatGPT · Spotify · Spotfiy\nKamera · Telefon · Dateien · Einstellungen\nNotiz: Idee festhalten · Merke dir meine Idee\nZeige Notizen · Zeige Listen\nMilch kaufen → Einkauf\nMischa anrufen → To Do\nEinkauf: Milch und Brot · To Do: Rechnung prüfen\nListe Camping: Zelt\nAuf die Liste Batterie prüfen → Liste auswählen\nTermin nächsten Samstag 17:30 Training mit Anja\n\nZum Schreiben unter den Kreis tippen. Sprachbefehle funktionieren offline, wenn Androids lokales deutsches Sprachmodell verfügbar ist.")
            .setPositiveButton("Schliessen",null).show();
    }

    private void askJarvis(String command){
        if(busy)return;
        final String base;
        try{base=VoiceClient.base(this);}
        catch(Exception e){reply.setText("Jarvis-Adresse fehlt. Halte «Jarvis» gedrückt und öffne Verbindung & Sprache.");return;}
        if(command.length()>1200){reply.setText("Bitte kürze den Wunsch auf 1’200 Zeichen.");return;}

        Map<String,List<ResolveInfo>> candidates=new LinkedHashMap<>();
        for(ResolveInfo app:apps()){
            String label=app.loadLabel(getPackageManager()).toString().trim();
            if(!label.isEmpty()&&label.length()<=100){
                candidates.computeIfAbsent(label,key->new ArrayList<>()).add(app);
            }
        }
        List<String> names=new ArrayList<>(candidates.keySet());
        if(names.size()>160){
            String query=command.toLowerCase(Locale.GERMAN);
            names.sort(Comparator.comparing(name->!query.contains(name.toLowerCase(Locale.GERMAN))));
        }
        JSONArray available=new JSONArray(names.subList(0,Math.min(160,names.size())));
        int generation=++requestGeneration;
        busy=true;
        reply.setText("Jarvis denkt nach …");
        updateOrb();
        new Thread(()->{
            try{
                String token=VoiceClient.json(VoiceClient.request(base,"/api/phone/status",null,"",5000)).getString("csrf");
                JSONObject body=new JSONObject().put("text",command).put("apps",available);
                JSONObject result=VoiceClient.json(VoiceClient.request(base,"/api/phone/interpret",body,token,95000));
                runOnUiThread(()->{
                    if(!foreground||requestGeneration!=generation)return;
                    busy=false;updateOrb();
                    String name=result.optString("app");
                    List<ResolveInfo> matches=candidates.get(name);
                    if("open".equals(result.optString("action"))&&matches!=null&&names.indexOf(name)<160){
                        reply.setText("");
                        if(matches.size()==1)launchApp(matches.get(0));else chooseApps(matches);
                    }else reply.setText(result.optString("text","Ich konnte den Wunsch nicht eindeutig zuordnen."));
                });
            }catch(Exception e){
                runOnUiThread(()->{
                    if(!foreground||requestGeneration!=generation)return;
                    busy=false;updateOrb();
                    reply.setText("Jarvis konnte nicht antworten. Prüfe Tailscale und den Jarvis-Dienst auf dem Laptop. Offline-Befehle findest du durch langes Drücken auf «Jarvis».");
                });
            }
        },"jarvis-phone-command").start();
    }

    private void voiceTap(){
        if(busy)return;
        if(review){sendInput();return;}
        if(finalizing){sendSpeech=true;return;}
        if(listening){
            listening=false;finalizing=true;sendSpeech=true;updateOrb();
            try{speech.stopListening();}
            catch(RuntimeException e){resetVoice();reply.setText("Sprachaufnahme konnte nicht beendet werden.");}
            return;
        }
        listen();
    }
    private void updateOrb(){speak.show(listening,finalizing||busy,review);}
    private void resetVoice(){
        if(connectionBadge!=null)connectionBadge.phoneSpeech("");
        SpeechRecognizer previous=speech;
        speech=null;
        listening=false;finalizing=false;sendSpeech=false;
        if(previous!=null)previous.destroy();
        updateOrb();
    }
    private void listen(){germanFallback=false;listenLocal();}
    private void listenLocal(){
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},81);return;
        }
        if(Build.VERSION.SDK_INT<31||!SpeechRecognizer.isOnDeviceRecognitionAvailable(this)){
            reply.setText("Lokale Spracherkennung fehlt. Tippe unter den Kreis, um zu schreiben.");return;
        }
        try{
            SpeechRecognizer session=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            speech=session;
            session.setRecognitionListener(new RecognitionListener(){
                public void onReadyForSpeech(Bundle b){}
                public void onBeginningOfSpeech(){}
                public void onRmsChanged(float v){}
                public void onBufferReceived(byte[] b){}
                public void onEndOfSpeech(){if(speech==session){listening=false;finalizing=true;updateOrb();}}
                public void onError(int code){
                    if(speech!=session)return;
                    if(!germanFallback&&(code==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED||code==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)){
                        resetVoice();germanFallback=true;listenLocal();return;
                    }
                    resetVoice();
                    if(code==SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE){
                        reply.setText("Das deutsche Offline-Sprachpaket fehlt.");
                        new AlertDialog.Builder(PhoneActivity.this).setTitle("Deutsch offline einrichten")
                            .setMessage("Android braucht einmal Internet, um das Sprachpaket zu laden. Die Aufnahme selbst wird lokal erkannt.")
                            .setPositiveButton("Laden",(dialog,which)->downloadGerman())
                            .setNegativeButton("Später",null).show();
                    }else if(code==SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED){
                        reply.setText("Dieser lokale Sprachdienst unterstützt Deutsch nicht.");
                    }else reply.setText("Kein Sprachbefehl erkannt. Tippe erneut oder schreibe deinen Wunsch.");
                }
                public void onResults(Bundle b){
                    if(speech!=session)return;
                    boolean send=sendSpeech;
                    resetVoice();
                    ArrayList<String> found=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(found==null||found.isEmpty())return;
                    input.setText(found.get(0));
                    if(send)sendInput();else{review=true;updateOrb();}
                }
                public void onPartialResults(Bundle b){
                    if(speech!=session)return;
                    ArrayList<String> partial=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(partial!=null&&!partial.isEmpty())input.setText(partial.get(0));
                }
                public void onEvent(int n,Bundle b){}
            });
            reply.setText("Sprache · Handy offline / Android · "+(germanFallback?"Deutsch-Fallback":"Deutsch (Schweiz)"));
            connectionBadge.phoneSpeech("Sprache aktiv · Handy offline / Android · "+(germanFallback?"de-DE":"de-CH"));
            listening=true;updateOrb();
            session.startListening(germanSpeechIntent());
        }catch(RuntimeException e){resetVoice();reply.setText("Lokales Mikrofon konnte nicht gestartet werden.");}
    }
    private Intent germanSpeechIntent(){
        return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE,germanFallback?"de-DE":"de-CH")
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
    }
    private void downloadGerman(){
        if(Build.VERSION.SDK_INT<33){
            reply.setText("Lade Deutsch in Androids Einstellungen für Offline-Spracherkennung.");
            return;
        }
        closeDownload();
        try{
            SpeechRecognizer downloader=SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            downloadRecognizer=downloader;
            reply.setText("Android lädt Deutsch. Tippe danach wieder auf das Mikrofon.");
            if(Build.VERSION.SDK_INT>=34){
                downloader.triggerModelDownload(germanSpeechIntent(),getMainExecutor(),new ModelDownloadListener(){
                    public void onProgress(int percent){}
                    public void onSuccess(){finishDownload(downloader,"Deutsch ist bereit. Tippe auf das Mikrofon.");}
                    public void onScheduled(){finishDownload(downloader,"Android hat den Download eingeplant. Versuche es später erneut.");}
                    public void onError(int error){finishDownload(downloader,"Download fehlgeschlagen. Prüfe die Internetverbindung und das deutsche Offline-Sprachpaket in Android.");}
                });
            }else downloader.triggerModelDownload(germanSpeechIntent());
        }catch(RuntimeException e){
            closeDownload();
            reply.setText("Android konnte den Download nicht starten. Lade Deutsch in den Einstellungen für Offline-Spracherkennung.");
        }
    }
    private void finishDownload(SpeechRecognizer downloader,String message){
        if(downloadRecognizer!=downloader)return;
        closeDownload();
        reply.setText(message);
    }
    private void closeDownload(){
        SpeechRecognizer previous=downloadRecognizer;
        downloadRecognizer=null;
        if(previous!=null)previous.destroy();
    }
    @Override protected void onDestroy(){closeDownload();super.onDestroy();}
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code==81 && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED)listen();
    }
    @Override protected void onResume(){super.onResume();chargingMonitor=new ChargingListen(this,true);chargingMonitor.open();foreground=true;connectionBadge.start();syncHandler.removeCallbacks(syncTick);syncHandler.post(syncTick);}
    @Override protected void onPause(){if(chargingMonitor!=null){chargingMonitor.close();chargingMonitor=null;}
        connectionBadge.stop();syncHandler.removeCallbacks(syncTick);foreground=false;requestGeneration++;busy=false;resetVoice();
        super.onPause();
    }
    @Override public void onBackPressed(){
        requestGeneration++;busy=false;review=false;resetVoice();
        input.setText("");reply.setText("");page.requestFocus();
    }
}
