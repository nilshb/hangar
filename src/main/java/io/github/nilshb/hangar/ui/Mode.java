package io.github.nilshb.hangar.ui;

import io.github.nilshb.hangar.session.Session;

sealed interface Mode {

    record Browsing() implements Mode {
    }

    record Searching(TextInput input) implements Mode {
    }

    record ChoosingAction(ActionMenu menu) implements Mode {
    }

    record Renaming(Session session, TextInput input) implements Mode {
    }

    record ConfirmingDelete(Session session) implements Mode {
    }
}
