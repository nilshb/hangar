package io.github.nilshb.hangar.session;

import java.util.Optional;

public record SessionSummary(Optional<String> aiTitle, Optional<String> latestPrompt) {

    public static final SessionSummary NONE = new SessionSummary(Optional.empty(), Optional.empty());
}
