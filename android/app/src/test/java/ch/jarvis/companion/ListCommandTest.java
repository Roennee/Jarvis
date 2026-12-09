package ch.jarvis.companion;
import org.junit.Test;
import static org.junit.Assert.*;
public class ListCommandTest {
    private void routes(String command,String list,String text){ListCommand r=ListCommand.parse(command);assertNotNull(command,r);assertEquals(list,r.list);assertEquals(text,r.text);assertFalse(r.show);}
    @Test public void shoppingWithoutPrefix(){routes("Milch kaufen","Einkauf","Milch kaufen");routes("Brot besorgen","Einkauf","Brot besorgen");}
    @Test public void tasksWithoutPrefix(){routes("Mischa anrufen","To Do","Mischa anrufen");routes("Ich muss die Rechnung prüfen","To Do","die Rechnung prüfen");}
    @Test public void explicitDestinationWins(){routes("To Do: Milch kaufen","To Do","Milch kaufen");routes("Einkauf: Batterie für die Uhr","Einkauf","Batterie für die Uhr");}
    @Test public void naturalDestination(){routes("Setze Milch auf die Einkaufsliste","Einkauf","Milch");routes("Rechnung prüfen auf die To-Do-Liste","To Do","Rechnung prüfen");}
    @Test public void customList(){routes("Liste Camping: Zelt","Camping","Zelt");}
    @Test public void showListsDoesNotInsert(){assertTrue(ListCommand.parse("Zeige Einkaufsliste").show);assertTrue(ListCommand.parse("Öffne Liste Camping").show);}
    @Test public void ambiguousTextIsNotGuessed(){assertNull(ListCommand.parse("Batterie"));assertNull(ListCommand.parse("Spotify"));assertNull(ListCommand.parse("Wie geht es dir?"));}
    @Test public void notEveryReminderIsShopping(){routes("Erinnere mich daran den Arzt anzurufen","To Do","den Arzt anzurufen");}
}
