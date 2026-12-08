package ch.jarvis.companion;

import java.time.ZonedDateTime;
import org.junit.Test;
import static org.junit.Assert.*;

public class OfflineAppointmentTest {
    private final ZonedDateTime now = ZonedDateTime.parse("2026-12-08T15:00:00+01:00[Europe/Zurich]");

    @Test public void usesTodayAndNextSaturday() {
        OfflineAppointment today = OfflineAppointment.parse("Termin heute 17:30 Training mit Anja", now);
        assertEquals("Training mit Anja", today.title);
        assertEquals(now.withHour(17).withMinute(30), today.start);
        OfflineAppointment saturday = OfflineAppointment.parse("Termin nächsten Samstag 17:30 Training mit Anja", now);
        assertEquals(now.plusDays(4).withHour(17).withMinute(30), saturday.start);
    }

    @Test public void rejectsPastTimesAndMissingTitle() {
        assertNull(OfflineAppointment.parse("Termin heute 12:30 Training", now));
        assertNull(OfflineAppointment.parse("Termin morgen 17:30", now));
    }
}
