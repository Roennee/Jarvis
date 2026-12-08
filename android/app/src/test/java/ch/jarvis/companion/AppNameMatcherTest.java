package ch.jarvis.companion;

import java.util.List;
import org.junit.Test;
import static org.junit.Assert.*;

public class AppNameMatcherTest {
    @Test public void matchesPlainNamesTyposAndAdjacentSwaps(){
        List<String> apps=List.of("ChatGPT","Spotify","Maps");
        assertEquals(List.of(0),AppNameMatcher.best("chatGPT",apps));
        assertEquals(List.of(0),AppNameMatcher.best("ChatGTP",apps));
        assertEquals(List.of(1),AppNameMatcher.best("Spotfiy",apps));
        assertTrue(AppNameMatcher.best("Kannst du bitte Spotify öffnen",apps).isEmpty());
    }

    @Test public void exactBeatsFuzzyAndTiesRemainChoices(){
        assertEquals(List.of(1),AppNameMatcher.best("Maps",List.of("Mats","Maps")));
        assertEquals(List.of(0,1),AppNameMatcher.best("Masp",List.of("Maps","Mast")));
    }
}
