package io.github.nilshb.csm.ui;

import io.github.nilshb.csm.session.Session;

import java.util.Arrays;
import java.util.List;

enum SessionAction {
    RESUME("Resume"),
    RENAME("Rename"),
    DELETE("Delete");

    private final String label;

    SessionAction(String label) {
        this.label = label;
    }

    String label() {
        return label;
    }

    static List<SessionAction> availableFor(Session session) {
        return Arrays.stream(values()).filter(action -> action.isAvailableFor(session)).toList();
    }

    private boolean isAvailableFor(Session session) {
        return !session.active();
    }
}
