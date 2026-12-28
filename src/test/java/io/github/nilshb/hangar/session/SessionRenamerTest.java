package io.github.nilshb.hangar.session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.OptionalLong;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SessionRenamerTest {

    private static final String SESSION_ID = "11111111-2222-3333-4444-555555555555";

    @TempDir
    Path claudeHome;

    private Path transcript;
    private SessionRepository repository;
    private final SessionRenamer renamer = new SessionRenamer();

    @BeforeEach
    void setUp() throws IOException {
        Path projectDir = Files.createDirectories(claudeHome.resolve("projects/-home-nils-app"));
        transcript = projectDir.resolve(SESSION_ID + ".jsonl");
        Files.writeString(transcript, "{\"type\":\"ai-title\",\"aiTitle\":\"Gammel tittel\"}");
        repository = new SessionRepository(claudeHome, Set.<Long>of()::contains);
    }

    @Test
    void renamedTitleIsWhatTheRepositoryReadsBack() throws IOException {
        renamer.rename(onlySession(), "  Nytt navn  ");

        assertEquals("Nytt navn", onlySession().title());
    }

    @Test
    void appendsOnItsOwnLineEvenWhenTheFileLacksATrailingNewline() throws IOException {
        renamer.rename(onlySession(), "Nytt navn");

        List<String> lines = Files.readAllLines(transcript);
        assertEquals(2, lines.size());
        assertEquals("{\"type\":\"custom-title\",\"customTitle\":\"Nytt navn\",\"sessionId\":\"" + SESSION_ID + "\"}",
                lines.get(1));
    }

    @Test
    void refusesBlankNamesAndActiveSessions() {
        Session inactive = onlySession();
        Session active = new Session(inactive.id(), inactive.title(), inactive.cwd(), inactive.lastUsed(),
                OptionalLong.of(1), inactive.status(), inactive.transcriptFile(), inactive.summary());

        assertThrows(IllegalArgumentException.class, () -> renamer.rename(inactive, "   "));
        assertThrows(IllegalStateException.class, () -> renamer.rename(active, "Nytt navn"));
    }

    private Session onlySession() {
        List<Session> sessions = repository.findAllOrderedActiveFirst();
        assertEquals(1, sessions.size());
        return sessions.getFirst();
    }
}
