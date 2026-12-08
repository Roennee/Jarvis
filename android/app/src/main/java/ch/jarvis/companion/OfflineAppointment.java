package ch.jarvis.companion;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class OfflineAppointment {
    private static final Pattern COMMAND = Pattern.compile(
        "^termin[:\\s]+(?:(heute|hüt|hüüt|morgen|morn|übermorgen|übermorn)|"
        + "(?:(?:am|nächsten|naechsten|kommenden)\\s+)?"
        + "(montag|dienstag|mittwoch|donnerstag|freitag|samstag|sonntag))"
        + "\\s+(?:um\\s+)?(\\d{1,2})(?:[:.]([0-5]\\d)|\\s+uhr)"
        + "\\s+(.+)$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final String[] WEEKDAYS = {
        "montag","dienstag","mittwoch","donnerstag","freitag","samstag","sonntag"
    };
    final String title;
    final ZonedDateTime start;

    private OfflineAppointment(String title, ZonedDateTime start) {
        this.title = title;
        this.start = start;
    }

    static OfflineAppointment parse(String input, ZonedDateTime now) {
        Matcher command = COMMAND.matcher(input.trim());
        if (!command.matches()) return null;
        LocalDate day = now.toLocalDate();
        if (command.group(1) != null) {
            String relative = command.group(1).toLowerCase(Locale.ROOT);
            if (relative.startsWith("über")) day = day.plusDays(2);
            else if (relative.startsWith("mor")) day = day.plusDays(1);
        } else {
            String weekday = command.group(2).toLowerCase(Locale.ROOT);
            for (int i = 0; i < WEEKDAYS.length; i++) {
                if (WEEKDAYS[i].equals(weekday)) {
                    day = day.with(TemporalAdjusters.next(DayOfWeek.of(i + 1)));
                    break;
                }
            }
        }
        int hour = Integer.parseInt(command.group(3));
        int minute = command.group(4) == null ? 0 : Integer.parseInt(command.group(4));
        if (hour > 23) return null;
        LocalDateTime localStart = day.atTime(hour, minute);
        if (now.getZone().getRules().getValidOffsets(localStart).size() != 1) return null;
        ZonedDateTime start = localStart.atZone(now.getZone());
        if (!start.isAfter(now)) return null;
        return new OfflineAppointment(command.group(5).trim(), start);
    }
}
