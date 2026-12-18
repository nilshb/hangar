package io.github.nilshb.csm.ui;

import io.github.nilshb.csm.session.Session;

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
