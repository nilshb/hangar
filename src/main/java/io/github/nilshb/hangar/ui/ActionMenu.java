package io.github.nilshb.hangar.ui;

import io.github.nilshb.hangar.session.Session;

import java.util.List;
import java.util.Optional;

final class ActionMenu {

    private final Session session;
    private final List<SessionAction> actions;
    private int selectedIndex;

    ActionMenu(Session session) {
        this.session = session;
        this.actions = SessionAction.availableFor(session);
    }

    Session session() {
        return session;
    }

    List<SessionAction> actions() {
        return actions;
    }

    Optional<SessionAction> selectedAction() {
        return actions.isEmpty() ? Optional.empty() : Optional.of(actions.get(selectedIndex));
    }

    void moveSelection(int delta) {
        if (!actions.isEmpty()) {
            selectedIndex = Math.floorMod(selectedIndex + delta, actions.size());
        }
    }
}
