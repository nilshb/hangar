package io.github.nilshb.hangar.session;

import java.time.Instant;
import java.util.Optional;

record LiveSession(
        long pid,
        String sessionId,
        String cwd,
        Optional<String> name,
        Optional<String> status,
        Instant updatedAt) {
}
