package ch.jarvis.companion;

/** Only explicit command scaffolding is translated. Names and note bodies stay intact. */
final class SwissCommand {
    static String normalize(String raw){
        String s=raw.trim();
        s=s.replaceFirst("(?iu)^(?:hey|hei|h\u00e4i) jarvis[,!]?\\s+", "");
        if(s.matches("(?iu).*\\b(?:nöd|nid|nit|nicht|kei|keine)\\b.*"))return s;
        if(s.matches("(?iu)^(?:mach|mache)(?: mer| mir)? .+ (?:uf|auf)[.!]?$"))
            return "Öffne "+s.replaceFirst("(?iu)^(?:mach|mache)(?: mer| mir)? ","").replaceFirst("(?iu) (?:uf|auf)[.!]?$","").replaceFirst("(?iu)^d['’]","");
        s=s.replaceFirst("(?iu)^(?:\u00f6ffne mer|\u00f6ffne|\u00f6ffn|starte)\\s+", "Öffne ");
        s=s.replaceFirst("(?iu)^(?:zeig mer|zeig mir|zeig) (?:mini |d['’]? ?)?(?:iichoufslischte|iichaufslischte|eichoufslischte|poschtilischte)[.!]?$", "Zeige Einkaufsliste");
        s=s.replaceFirst("(?iu)^(?:notiz|notize)\\s*:\\s*", "Notiz: ");
        s=s.replaceFirst("(?iu)^(?:merk|m\u00e4rk) (?:der|dir)\\s+", "Merke dir ");
        s=s.replaceFirst("(?iu)^(?:i|ig|ich) (?:muess|mues|muss)\\s+", "Ich muss ");
        s=s.replaceFirst("(?iu)^(?:setz|tue|tu|schrib|schriib|pack)(?: mer| mir)? (.+?) (?:uf|uf d|uf mini|uf d['’]) (?:iichoufslischte|iichaufslischte|eichoufslischte|poschtilischte)[.!]?$", "Einkauf: $1");
        return s;
    }
}
