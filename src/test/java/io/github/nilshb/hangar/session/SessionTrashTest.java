package io.github.nilshb.hangar.session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionTrashTest {

    private static final String SESSION_ID = "66666666-7777-8888-9999-000000000000";
    private static final String OTHER_SESSION_ID = "aaaaaaaa-0000-0000-0000-000000000000";
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-18T11:30:00Z"), ZoneId.of("Europe/Oslo"));

    @TempDir
    Path claudeHome;

    private Path projectDir;
    private SessionTrash trash;

    @BeforeEach
    void setUp() throws IOException {
        projectDir = Files.createDirectories(claudeHome.resolve("projects/-home-nils-app"));
        trash = new SessionTrash(claudeHome, FIXED_CLOCK);
    }

    @Test
    void movesEverythingBelongingToTheSessionAndKeepsRelativePaths() throws IOException {
        Path transcript = createFile(projectDir.resolve(SESSION_ID + ".jsonl"));
        createFile(projectDir.resolve(SESSION_ID + "/subagents/agent-1.jsonl"));
        createFile(claudeHome.resolve("session-env/" + SESSION_ID + "/env"));
        createFile(claudeHome.resolve("file-history/" + SESSION_ID + "/snapshot"));
        Path otherTranscript = createFile(projectDir.resolve(OTHER_SESSION_ID + ".jsonl"));

        Path trashDir = trash.moveToTrash(inactiveSession(SESSION_ID, transcript));

        assertEquals(claudeHome.resolve("hangar-trash/20261218-123000-" + SESSION_ID), trashDir);
        assertTrue(Files.exists(trashDir.resolve("projects/-home-nils-app/" + SESSION_ID + ".jsonl")));
        assertTrue(Files.exists(trashDir.resolve("projects/-home-nils-app/" + SESSION_ID + "/subagents/agent-1.jsonl")));
        assertTrue(Files.exists(trashDir.resolve("session-env/" + SESSION_ID + "/env")));
        assertTrue(Files.exists(trashDir.resolve("file-history/" + SESSION_ID + "/snapshot")));
        assertFalse(Files.exists(transcript));
        assertTrue(Files.exists(otherTranscript));
    }

    @Test
    void sessionWithOnlyATranscriptIsMoved() throws IOException {
        Path transcript = createFile(projectDir.resolve(SESSION_ID + ".jsonl"));

        Path trashDir = trash.moveToTrash(inactiveSession(SESSION_ID, transcript));

        assertTrue(Files.exists(trashDir.resolve("projects/-home-nils-app/" + SESSION_ID + ".jsonl")));
    }

    @Test
    void refusesActiveSessions() throws IOException {
        Path transcript = createFile(projectDir.resolve(SESSION_ID + ".jsonl"));
        Session active = new Session(SESSION_ID, "t", "/a", Instant.EPOCH, OptionalLong.of(1), Optional.empty(), Optional.of(transcript), SessionSummary.NONE);

        assertThrows(IllegalStateException.class, () -> trash.moveToTrash(active));
        assertTrue(Files.exists(transcript));
    }

    @Test
    void refusesIdsThatCouldEscapeTheClaudeDirectory() throws IOException {
        Path transcript = createFile(projectDir.resolve("...jsonl"));

        assertThrows(IllegalArgumentException.class, () -> trash.moveToTrash(inactiveSession("..", transcript)));
        assertTrue(Files.exists(claudeHome.resolve("projects")));
    }

    private static Session inactiveSession(String id, Path transcript) {
        return new Session(id, "t", "/a", Instant.EPOCH, OptionalLong.empty(), Optional.empty(), Optional.of(transcript), SessionSummary.NONE);
    }

    private static Path createFile(Path file) throws IOException {
        Files.createDirectories(file.getParent());
        return Files.writeString(file, "{}");
    }
}
