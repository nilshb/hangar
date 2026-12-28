package io.github.nilshb.hangar.ui;

import io.github.nilshb.hangar.session.Session;
import io.github.nilshb.hangar.session.SessionSummary;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ActionMenuTest {

    @Test
    void inactiveSessionOffersAllActions() {
        ActionMenu menu = new ActionMenu(session(false));

        assertEquals(List.of(SessionAction.RESUME, SessionAction.RENAME, SessionAction.DELETE), menu.actions());
    }

    @Test
    void activeSessionOnlyOffersShowTab() {
        ActionMenu menu = new ActionMenu(session(true));

        menu.moveSelection(1);

        assertEquals(List.of(SessionAction.SHOW_TAB), menu.actions());
        assertEquals(Optional.of(SessionAction.SHOW_TAB), menu.selectedAction());
    }

    @Test
    void selectionWrapsAround() {
        ActionMenu menu = new ActionMenu(session(false));

        menu.moveSelection(-1);

        assertEquals(Optional.of(SessionAction.DELETE), menu.selectedAction());
    }

    private static Session session(boolean active) {
        return new Session("id", "t", "/a", Instant.EPOCH, active ? OptionalLong.of(1) : OptionalLong.empty(), Optional.empty(), Optional.empty(), SessionSummary.NONE);
    }
}
