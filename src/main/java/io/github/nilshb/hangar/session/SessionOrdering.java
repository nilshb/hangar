package io.github.nilshb.hangar.session;

import java.util.Comparator;

public final class SessionOrdering {

    public static final Comparator<Session> ACTIVE_FIRST_THEN_MOST_RECENT =
            Comparator.comparing(Session::active).reversed()
                    .thenComparing(Comparator.comparing(Session::lastUsed).reversed());

    private SessionOrdering() {
    }
}
