package io.github.nilshb.csm.ui;

import io.github.nilshb.csm.session.Session;
import io.github.nilshb.csm.session.SessionSummary;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionMenuTest {

    @Test
    void inactiveSessionOffersAllActions() {
        ActionMenu menu = new ActionMenu(session(false));

        assertEquals(List.of(SessionAction.RESUME, SessionAction.RENAME, SessionAction.DELETE), menu.actions());
    }

    @Test
    void activeSessionOffersNoActions() {
        ActionMenu menu = new ActionMenu(session(true));

        menu.moveSelection(1);

        assertTrue(menu.actions().isEmpty());
        assertTrue(menu.selectedAction().isEmpty());
    }

    @Test
    void selectionWrapsAround() {
        ActionMenu menu = new ActionMenu(session(false));

        menu.moveSelection(-1);

        assertEquals(Optional.of(SessionAction.DELETE), menu.selectedAction());
    }

    private static Session session(boolean active) {
        return new Session("id", "t", "/a", Instant.EPOCH, active, Optional.empty(), Optional.empty(), SessionSummary.NONE);
    }
}
