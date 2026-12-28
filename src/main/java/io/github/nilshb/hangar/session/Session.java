package io.github.nilshb.hangar.session;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalLong;

public record Session(
        String id,
        String title,
        String cwd,
        Instant lastUsed,
        OptionalLong pid,
        Optional<String> status,
        Optional<Path> transcriptFile,
        SessionSummary summary) {

    public boolean active() {
        return pid.isPresent();
    }

    public String projectName() {
        if (cwd == null || cwd.isBlank()) {
            return "";
        }
        int lastSlash = cwd.lastIndexOf('/');
        return lastSlash >= 0 ? cwd.substring(lastSlash + 1) : cwd;
    }
}
