package io.github.nilshb.hangar.session;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

record Transcript(Path file, String sessionId, Optional<String> cwd, Optional<String> title, SessionSummary summary,
                  Instant lastModified) {
}
