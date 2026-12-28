package io.github.nilshb.hangar.ui;

import java.time.Duration;
import java.time.Instant;

record StatusMessage(String text, boolean error, Instant expiresAt) {

    private static final Duration VISIBLE_FOR = Duration.ofSeconds(5);

    static StatusMessage info(String text, Instant now) {
        return new StatusMessage(text, false, now.plus(VISIBLE_FOR));
    }

    static StatusMessage error(String text, Instant now) {
        return new StatusMessage(text, true, now.plus(VISIBLE_FOR));
    }

    boolean isVisibleAt(Instant now) {
        return now.isBefore(expiresAt);
    }
}
