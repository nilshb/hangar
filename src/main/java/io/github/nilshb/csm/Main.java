package io.github.nilshb.csm;

import io.github.nilshb.csm.launch.SessionLaunchers;
import io.github.nilshb.csm.session.ClaudeHome;
import io.github.nilshb.csm.session.SessionRenamer;
import io.github.nilshb.csm.session.SessionRepository;
import io.github.nilshb.csm.session.SessionTrash;
import io.github.nilshb.csm.ui.SessionListScreen;

import java.nio.file.Path;
import java.time.Clock;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        Path claudeHome = ClaudeHome.ofCurrentUser();
        new SessionListScreen(
                SessionRepository.forClaudeHome(claudeHome),
                new SessionRenamer(),
                new SessionTrash(claudeHome, Clock.systemDefaultZone()),
                SessionLaunchers.forEnvironment(System.getenv()))
                .run();
    }
}
