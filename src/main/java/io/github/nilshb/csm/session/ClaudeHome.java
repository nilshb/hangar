package io.github.nilshb.csm.session;

import java.nio.file.Path;

public final class ClaudeHome {

    private ClaudeHome() {
    }

    public static Path ofCurrentUser() {
        return Path.of(System.getProperty("user.home"), ".claude");
    }
}
