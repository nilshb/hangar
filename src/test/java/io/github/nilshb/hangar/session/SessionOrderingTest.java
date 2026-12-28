package io.github.nilshb.hangar.session;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SessionOrderingTest {

    @Test
    void activeSessionsComeFirstAndEachGroupIsMostRecentFirst() {
        Session oldActive = session("old-active", 100, true);
        Session newActive = session("new-active", 300, true);
        Session oldInactive = session("old-inactive", 50, false);
        Session newestInactive = session("newest-inactive", 999, false);

        List<Session> ordered = List.of(oldInactive, oldActive, newestInactive, newActive).stream()
                .sorted(SessionOrdering.ACTIVE_FIRST_THEN_MOST_RECENT)
                .toList();

        assertEquals(List.of("new-active", "old-active", "newest-inactive", "old-inactive"),
                ordered.stream().map(Session::id).toList());
    }

    private static Session session(String id, long epochSecond, boolean active) {
        return new Session(id, id, "/tmp", Instant.ofEpochSecond(epochSecond), active ? OptionalLong.of(1) : OptionalLong.empty(), Optional.empty(), Optional.empty(), SessionSummary.NONE);
    }
}
