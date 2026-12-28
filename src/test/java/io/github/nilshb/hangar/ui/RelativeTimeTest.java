package io.github.nilshb.hangar.ui;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RelativeTimeTest {

    private static final ZoneId OSLO = ZoneId.of("Europe/Oslo");
    private static final Instant NOW = Instant.parse("2026-12-18T12:00:00Z");

    @Test
    void describesRecentAndOldTimes() {
        assertEquals("now", describeAgo(Duration.ofSeconds(30)));
        assertEquals("5 min ago", describeAgo(Duration.ofMinutes(5)));
        assertEquals("3 h ago", describeAgo(Duration.ofHours(3)));
        assertEquals("yesterday", describeAgo(Duration.ofHours(30)));
        assertEquals("4 d ago", describeAgo(Duration.ofDays(4)));
        assertEquals("1 Oct 2026", RelativeTime.describe(Instant.parse("2026-10-01T10:00:00Z"), NOW, OSLO));
    }

    private static String describeAgo(Duration elapsed) {
        return RelativeTime.describe(NOW.minus(elapsed), NOW, OSLO);
    }
}
