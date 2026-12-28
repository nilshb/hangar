package io.github.nilshb.hangar.launch;

import io.github.nilshb.hangar.session.Session;
import io.github.nilshb.hangar.session.SessionSummary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SessionLauncherTest {

    @TempDir
    Path projectDir;

    @Test
    void refusesToResumeWhenTheProjectDirectoryIsGone() {
        ResumeCommand command = ResumeCommand.forSession(session("id", projectDir.resolve("borte").toString()));
        TerminalHandover mustNotBeUsed = process -> {
            throw new AssertionError("terminalen skal ikke overleveres");
        };

        IOException error = assertThrows(IOException.class, () -> new SessionLauncher().launch(command, mustNotBeUsed));
        assertEquals("Project directory no longer exists: " + projectDir.resolve("borte"), error.getMessage());
    }

    @Test
    void handsTheTerminalToClaudeInTheSessionsDirectory() throws Exception {
        ResumeCommand command = ResumeCommand.forSession(session("abc-123", projectDir.toString()));
        ProcessBuilder[] handedOver = new ProcessBuilder[1];

        new SessionLauncher().launch(command, process -> handedOver[0] = process);

        assertEquals(List.of("claude", "--resume", "abc-123"), handedOver[0].command());
        assertEquals(projectDir.toFile(), handedOver[0].directory());
    }

    private static Session session(String id, String cwd) {
        return new Session(id, "t", cwd, Instant.EPOCH, OptionalLong.empty(), Optional.empty(), Optional.empty(), SessionSummary.NONE);
    }
}
