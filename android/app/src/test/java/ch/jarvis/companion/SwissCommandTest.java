package ch.jarvis.companion;
import org.junit.Test;
import static org.junit.Assert.*;
public class SwissCommandTest {
    @Test public void opensExplicitDialectCommands(){assertEquals("Öffne Spotify",SwissCommand.normalize("Mach mer d'Spotify uf"));}
    @Test public void preservesPersonalText(){assertEquals("Merke dir Anja chunnt morn",SwissCommand.normalize("Märk der Anja chunnt morn"));assertEquals("Ich muss Mischa alüte",SwissCommand.normalize("Ig muess Mischa alüte"));}
    @Test public void routesShopping(){ListCommand c=ListCommand.parse("Tue mer Milch uf d Iichoufslischte");assertNotNull(c);assertEquals("Einkauf",c.list);assertEquals("Milch",c.text);}
    @Test public void doesNotGuessNegationOrConversation(){assertEquals("Mach Spotify nöd uf",SwissCommand.normalize("Mach Spotify nöd uf"));assertNull(ListCommand.parse("I ha geschter poschtet"));}
}
