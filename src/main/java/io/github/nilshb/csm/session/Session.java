package io.github.nilshb.csm.session;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

public record Session(
        String id,
        String title,
        String cwd,
        Instant lastUsed,
        boolean active,
        Optional<String> status,
        Optional<Path> transcriptFile,
        SessionSummary summary) {

    public String projectName() {
        if (cwd == null || cwd.isBlank()) {
            return "";
        }
        int lastSlash = cwd.lastIndexOf('/');
        return lastSlash >= 0 ? cwd.substring(lastSlash + 1) : cwd;
    }
}
