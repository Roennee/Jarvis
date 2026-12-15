package ch.jarvis.companion;

import org.junit.Test;
import static org.junit.Assert.*;

public class ChargingListenTest {
    @Test public void poweredAndPermittedStartsOnlyWhenIdle(){
        assertTrue(ChargingListen.mayStart(true,true,false,true,false,false));
        assertFalse(ChargingListen.mayStart(true,true,false,true,true,false));
        assertFalse(ChargingListen.mayStart(true,true,false,true,false,true));
    }
    @Test public void unplugDisableAndManualPausePreventStart(){
        assertFalse(ChargingListen.mayStart(true,false,false,true,false,false));
        assertFalse(ChargingListen.mayStart(false,true,false,true,false,false));
        assertFalse(ChargingListen.mayStart(true,true,true,true,false,false));
        assertFalse(ChargingListen.mayStart(true,true,false,false,false,false));
    }
}
