package model;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import util.Json;

/** Curated behavior corpus. No database, credentials, network or generated answers. */
public final class BotQualityTests {
    public static void main(String[] args) throws Exception {
        int total=0,passed=0;
        List<String> results=new ArrayList<>();
        for(String line:Files.readAllLines(Path.of("test/BotQualityCases.tsv"),StandardCharsets.UTF_8)) {
            if(line.isBlank() || line.startsWith("#")) continue;
            String[] row=line.split("\t",-1);String type=row[0],question=row[1],expected=row[2],actual="";
            switch(type) {
                case "support" -> { var reply=ShopSupport.answer(question,null); actual=reply==null ? "" : reply.topic(); }
                case "family" -> actual=BotConversation.resolve(question,null,List.of()).family();
                case "purpose" -> actual=BotConversation.resolve(question,null,List.of()).purpose();
                case "budget" -> actual=String.valueOf(BotConversation.resolve(question,null,List.of()).max());
                case "blocked" -> actual=String.valueOf(ShopBot.guard(question)!=null);
                case "multi" -> actual=Objects.toString(ShopBot.local(question),"");
                default -> throw new IllegalArgumentException(type);
            }
            boolean ok=true;
            for(String part:expected.split("\\|")) ok &= type.equals("multi") ? actual.contains(part) : actual.equals(part);
            total++; if(ok) passed++;
            results.add("{\"question\":"+Json.quote(question)+",\"passed\":"+ok+",\"actual\":"+Json.quote(actual)+"}");
        }
        Files.createDirectories(Path.of("build/bot-quality"));
        String output=args.length>0 ? args[0] : "after";
        if(!output.matches("before|after")) throw new IllegalArgumentException();
        Files.writeString(Path.of("build/bot-quality/"+output+".json"),"{\"total\":"+total+",\"passed\":"+passed+",\"cases\":["+String.join(",",results)+"]}",StandardCharsets.UTF_8);
        System.out.println("BOT_QUALITY "+output+": "+passed+"/"+total+" (local behavior corpus, not a live-model benchmark)");
        if(!output.equals("before") && passed!=total) throw new AssertionError("Quality corpus has failures; inspect build/bot-quality/after.json");
    }
}
