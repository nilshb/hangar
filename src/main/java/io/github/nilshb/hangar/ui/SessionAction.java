package io.github.nilshb.hangar.ui;

import io.github.nilshb.hangar.session.Session;

import java.util.Arrays;
import java.util.List;

enum SessionAction {
    RESUME("Resume", false),
    RENAME("Rename", false),
    DELETE("Delete", false),
    SHOW_TAB("Show tab", true);

    private final String label;
    private final boolean forRunningSessions;

    SessionAction(String label, boolean forRunningSessions) {
        this.label = label;
        this.forRunningSessions = forRunningSessions;
    }

    String label() {
        return label;
    }

    static List<SessionAction> availableFor(Session session) {
        return Arrays.stream(values()).filter(action -> action.isAvailableFor(session)).toList();
    }

    private boolean isAvailableFor(Session session) {
        return session.active() == forRunningSessions;
    }
}
