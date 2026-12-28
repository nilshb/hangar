package io.github.nilshb.hangar.tab;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TabMarkerTest {

    private static final Path TTY = Path.of("/dev/pts/7");
    private static final Path OTHER_TTY = Path.of("/dev/pts/8");
    private static final Instant NOW = Instant.parse("2026-12-22T10:00:00Z");

    private final List<String> written = new ArrayList<>();
    private final TabMarker marker = new TabMarker((tty, text) -> written.add(tty + ":" + text));

    @Test
    void savesTheTitleAndShowsTheMarker() throws Exception {
        marker.mark(TTY, "Kort tittel", NOW);

        assertEquals(List.of("/dev/pts/7:\u001b[22;0t\u001b]0;👉 Kort tittel\u0007"), written);
    }

    @Test
    void restoresTheTitleOnlyWhenTheMarkerHasExpired() throws Exception {
        marker.mark(TTY, "t", NOW);
        written.clear();

        marker.restoreDue(NOW.plus(Duration.ofSeconds(3)));
        assertEquals(List.of(), written);

        marker.restoreDue(NOW.plus(Duration.ofSeconds(4)));
        assertEquals(List.of("/dev/pts/7:\u001b[23;0t"), written);

        marker.restoreDue(NOW.plus(Duration.ofSeconds(10)));
        assertEquals(1, written.size());
    }

    @Test
    void markingAgainExtendsTheMarkerWithoutSavingTheMarkerAsTitle() throws Exception {
        marker.mark(TTY, "t", NOW);
        marker.mark(TTY, "t", NOW.plus(Duration.ofSeconds(3)));
        written.clear();

        marker.restoreDue(NOW.plus(Duration.ofSeconds(5)));
        assertEquals(List.of(), written);

        marker.restoreDue(NOW.plus(Duration.ofSeconds(7)));
        assertEquals(List.of("/dev/pts/7:\u001b[23;0t"), written);
    }

    @Test
    void secondMarkingOnlySetsTheTitle() throws Exception {
        marker.mark(TTY, "t", NOW);
        marker.mark(TTY, "t", NOW);

        assertEquals("/dev/pts/7:\u001b]0;👉 t\u0007", written.get(1));
    }

    @Test
    void restoreAllRestoresEveryMarkedTab() throws Exception {
        marker.mark(TTY, "a", NOW);
        marker.mark(OTHER_TTY, "b", NOW);
        written.clear();

        marker.restoreAll();

        assertEquals(List.of("/dev/pts/7:\u001b[23;0t", "/dev/pts/8:\u001b[23;0t"), written.stream().sorted().toList());
    }

    @Test
    void controlCharactersInTheTitleCannotEscapeTheTitleSequence() throws Exception {
        marker.mark(TTY, "ond\u0007\u001b[2Jtittel", NOW);

        assertEquals("/dev/pts/7:\u001b[22;0t\u001b]0;👉 ond[2Jtittel\u0007", written.getFirst());
    }
}
