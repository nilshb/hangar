package io.github.nilshb.hangar;

import io.github.nilshb.hangar.launch.SessionLauncher;
import io.github.nilshb.hangar.session.ClaudeHome;
import io.github.nilshb.hangar.session.SessionRenamer;
import io.github.nilshb.hangar.session.SessionRepository;
import io.github.nilshb.hangar.session.SessionTrash;
import io.github.nilshb.hangar.ui.SessionListScreen;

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
                new SessionLauncher())
                .run();
    }
}
