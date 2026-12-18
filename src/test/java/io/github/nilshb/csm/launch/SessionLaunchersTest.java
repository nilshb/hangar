package io.github.nilshb.csm.launch;

import io.github.nilshb.csm.session.Session;
import io.github.nilshb.csm.session.SessionSummary;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SessionLaunchersTest {

    @TempDir
    Path projectDir;

    @Test
    void opensNewZellijTabWhenRunningInsideZellij() {
        assertInstanceOf(ZellijTabLauncher.class, SessionLaunchers.forEnvironment(Map.of("ZELLIJ", "0")));
        assertInstanceOf(InTerminalLauncher.class, SessionLaunchers.forEnvironment(Map.of("TERM", "xterm")));
    }

    @Test
    void zellijTabRunsClaudeResumeInTheSessionsDirectory() {
        ResumeCommand command = ResumeCommand.forSession(session("abc-123", "Kort tittel", projectDir.toString()));

        assertEquals(List.of(
                        "zellij", "action", "new-tab",
                        "--cwd", projectDir.toString(),
                        "--name", "Kort tittel",
                        "--close-on-exit",
                        "--", "claude", "--resume", "abc-123"),
                ZellijTabLauncher.newTabArguments(command));
    }

    @Test
    void longTitlesAreShortenedForTheTabName() {
        ResumeCommand command = ResumeCommand.forSession(session("id", "a".repeat(80), projectDir.toString()));

        assertEquals(30, command.tabName().length());
    }

    @Test
    void refusesToResumeWhenTheProjectDirectoryIsGone() {
        ResumeCommand command = ResumeCommand.forSession(session("id", "t", projectDir.resolve("borte").toString()));
        TerminalHandover mustNotBeUsed = process -> {
            throw new AssertionError("terminalen skal ikke overleveres");
        };

        IOException error = assertThrows(IOException.class, () -> new InTerminalLauncher().launch(command, mustNotBeUsed));
        assertEquals("Project directory no longer exists: " + projectDir.resolve("borte"), error.getMessage());
    }

    @Test
    void inTerminalLauncherHandsTheTerminalToClaudeInTheSessionsDirectory() throws Exception {
        ResumeCommand command = ResumeCommand.forSession(session("abc-123", "t", projectDir.toString()));
        ProcessBuilder[] handedOver = new ProcessBuilder[1];

        new InTerminalLauncher().launch(command, process -> handedOver[0] = process);

        assertEquals(List.of("claude", "--resume", "abc-123"), handedOver[0].command());
        assertEquals(projectDir.toFile(), handedOver[0].directory());
    }

    private static Session session(String id, String title, String cwd) {
        return new Session(id, title, cwd, Instant.EPOCH, false, Optional.empty(), Optional.empty(), SessionSummary.NONE);
    }
}
