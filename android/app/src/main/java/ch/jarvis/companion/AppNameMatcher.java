package ch.jarvis.companion;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class AppNameMatcher {
    static String normalize(String value) {
        return Normalizer.normalize(value.toLowerCase(Locale.ROOT).replace("ß","ss"),
            Normalizer.Form.NFKD).replaceAll("[^\\p{L}\\p{N}]","");
    }

    static List<Integer> best(String input,List<String> labels) {
        List<Integer> result=new ArrayList<>();
        if(input.length()>100||input.trim().split("\\s+").length>3)return result;
        String query=normalize(input);
        if(query.isEmpty())return result;
        int limit=query.length()<4?0:query.length()<8?1:2;
        int best=limit;
        for(int i=0;i<labels.size();i++){
            String label=normalize(labels.get(i));
            if(Math.abs(query.length()-label.length())>limit)continue;
            int distance=distance(query,label);
            if(distance>best)continue;
            if(distance<best){result.clear();best=distance;}
            result.add(i);
        }
        return result;
    }

    private static int distance(String a,String b){
        int[][] table=new int[a.length()+1][b.length()+1];
        for(int i=0;i<=a.length();i++)table[i][0]=i;
        for(int j=0;j<=b.length();j++)table[0][j]=j;
        for(int i=1;i<=a.length();i++){
            for(int j=1;j<=b.length();j++){
                int change=table[i-1][j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1);
                table[i][j]=Math.min(change,1+Math.min(table[i-1][j],table[i][j-1]));
                if(i>1&&j>1&&a.charAt(i-1)==b.charAt(j-2)&&a.charAt(i-2)==b.charAt(j-1)){
                    table[i][j]=Math.min(table[i][j],1+table[i-2][j-2]);
                }
            }
        }
        return table[a.length()][b.length()];
    }
}
