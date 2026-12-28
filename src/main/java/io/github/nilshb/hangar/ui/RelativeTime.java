package io.github.nilshb.hangar.ui;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class RelativeTime {

    private static final DateTimeFormatter OLD_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private RelativeTime() {
    }

    static String describe(Instant then, Instant now, ZoneId zone) {
        Duration elapsed = Duration.between(then, now);
        if (elapsed.toMinutes() < 1) {
            return "now";
        }
        if (elapsed.toHours() < 1) {
            return elapsed.toMinutes() + " min ago";
        }
        if (elapsed.toDays() < 1) {
            return elapsed.toHours() + " h ago";
        }
        long calendarDays = calendarDaysBetween(then, now, zone);
        if (calendarDays <= 1) {
            return "yesterday";
        }
        if (calendarDays < 30) {
            return calendarDays + " d ago";
        }
        return OLD_DATE.format(then.atZone(zone));
    }

    private static long calendarDaysBetween(Instant then, Instant now, ZoneId zone) {
        return LocalDate.ofInstant(now, zone).toEpochDay() - LocalDate.ofInstant(then, zone).toEpochDay();
    }
}
