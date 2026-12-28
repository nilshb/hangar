package io.github.nilshb.hangar.ui;

import io.github.nilshb.hangar.session.Session;
import io.github.nilshb.hangar.session.SessionSummary;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SessionListViewTest {

    private final SessionListView view = new SessionListView();

    @Test
    void searchNarrowsTheListAndKeepsTheSelectedSessionWhenItStillMatches() {
        view.replaceSessionsKeepingSelection(List.of(session("lanterna tui"), session("athena"), session("lanterna emoji")));
        view.moveSelection(2);

        view.search(new SearchQuery("lanterna"));

        assertEquals(List.of("lanterna tui", "lanterna emoji"), titlesShown());
        assertEquals(Optional.of("lanterna emoji"), view.selected().map(Session::title));
        assertEquals(3, view.totalCount());
    }

    @Test
    void refreshKeepsTheSearchAndClearingShowsEverythingAgain() {
        view.search(new SearchQuery("athena"));
        view.replaceSessionsKeepingSelection(List.of(session("lanterna"), session("athena")));

        assertEquals(List.of("athena"), titlesShown());

        view.clearSearch();

        assertEquals(List.of("lanterna", "athena"), titlesShown());
        assertEquals(Optional.of("athena"), view.selected().map(Session::title));
    }

    @Test
    void searchWithoutMatchesSelectsNothing() {
        view.replaceSessionsKeepingSelection(List.of(session("lanterna")));

        view.search(new SearchQuery("finnes ikke"));

        assertEquals(List.of(), titlesShown());
        assertEquals(Optional.empty(), view.selected());
    }

    private List<String> titlesShown() {
        return view.sessions().stream().map(Session::title).toList();
    }

    private static Session session(String title) {
        return new Session(title, title, "/a", Instant.EPOCH, OptionalLong.empty(), Optional.empty(), Optional.empty(), SessionSummary.NONE);
    }
}
