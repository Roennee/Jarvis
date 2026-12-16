package ch.jarvis.companion;

import java.util.*;
import java.util.regex.*;

/** Conservative offline routing. Explicit notes and appointments are handled first. */
final class ListCommand {
    final String list, text;
    final boolean show;
    private ListCommand(String list,String text,boolean show){this.list=list;this.text=text;this.show=show;}
    static String name(String value){
        String s=value.trim().replaceAll("[.!?]+$","").trim();
        if(s.matches("(?iu)einkauf(?:en|sliste)?|shopping"))return "Einkauf";
        if(s.matches("(?iu)to[ -]?do(?:s|[ -]liste)?|aufgaben(?:liste)?"))return "To Do";
        return s;
    }
    static ListCommand parse(String raw){
        String s=SwissCommand.normalize(raw);Matcher m;
        m=Pattern.compile("(?iu)^(?:zeige |öffne |meine )?(einkaufsliste|einkauf|shopping|to[ -]?dos?|aufgaben(?:liste)?)$").matcher(s);
        if(m.matches())return new ListCommand(name(m.group(1)),"",true);
        m=Pattern.compile("(?iu)^(?:zeige|öffne) (?:die )?liste (.+)$").matcher(s);
        if(m.matches())return new ListCommand(name(m.group(1)),"",true);
        m=Pattern.compile("(?iu)^(einkauf(?:sliste)?|shopping|to[ -]?do(?:s)?|aufgaben)(?:\\s*:\\s*|\\s+)(.+)$").matcher(s);
        if(m.matches())return new ListCommand(name(m.group(1)),m.group(2).trim(),false);
        m=Pattern.compile("(?iu)^liste ([^:]{1,60}):\\s*(.+)$").matcher(s);
        if(m.matches())return new ListCommand(name(m.group(1)),m.group(2).trim(),false);
        m=Pattern.compile("(?iu)^(?:setze|setz|packe|pack|schreibe|schreib|füge) (.+?) (?:auf|zur|zu) (?:die |der |meiner )?(einkaufsliste|einkauf|to[ -]?do(?:[ -]liste)?|aufgabenliste)(?: hinzu)?[.!]?$" ).matcher(s);
        if(m.matches())return new ListCommand(name(m.group(2)),m.group(1).trim(),false);
        m=Pattern.compile("(?iu)^(.+?) (?:auf|zur) (?:die |der |meine )?(einkaufsliste|to[ -]?do(?:[ -]liste)?|aufgabenliste)[.!]?$" ).matcher(s);
        if(m.matches())return new ListCommand(name(m.group(2)),m.group(1).trim(),false);
        if(s.matches("(?iu)^.+\\s+(?:kaufen|einkaufen|besorgen)[.!]?$"))return new ListCommand("Einkauf",s,false);
        if(s.matches("(?iu)^.+\\s+(?:anrufen|erledigen|reparieren|vereinbaren|überweisen)[.!]?$"))return new ListCommand("To Do",s,false);
        if(s.matches("(?iu)^(?:erinnere mich(?: daran)?|ich muss)\\s+.+"))return new ListCommand("To Do",s.replaceFirst("(?iu)^(?:erinnere mich(?: daran)?|ich muss)\\s+",""),false);
        return null;
    }
}
