package io.github.nilshb.hangar.session;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionRepositoryTest {

    private static final long ALIVE_PID = 1111;
    private static final long DEAD_PID = 2222;

    @TempDir
    Path claudeHome;

    private SessionRepository repository;

    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectories(claudeHome.resolve("projects/-home-nils-app"));
        Files.createDirectories(claudeHome.resolve("sessions"));
        repository = new SessionRepository(claudeHome, Set.of(ALIVE_PID)::contains);
    }

    @Test
    void customTitleWinsOverAiTitleAndFirstPrompt() throws IOException {
        writeTranscript("s1", Instant.ofEpochSecond(1000),
                userLine("/home/nils/app", "lag en app"),
                "{\"type\":\"ai-title\",\"aiTitle\":\"AI-tittel\"}",
                "{\"type\":\"custom-title\",\"customTitle\":\"Min tittel\"}");

        Session session = onlySession();

        assertEquals("Min tittel", session.title());
        assertEquals("/home/nils/app", session.cwd());
        assertEquals("app", session.projectName());
    }

    @Test
    void firstRealPromptIsUsedWhenNoTitleExists() throws IOException {
        writeTranscript("s1", Instant.ofEpochSecond(1000),
                userLine("/home/nils/app", "<command-name>/clear</command-name>"),
                userLine("/home/nils/app", "fiks\n  bugen   i parseren"));

        assertEquals("fiks bugen i parseren", onlySession().title());
    }

    @Test
    void sessionIsActiveOnlyWhenItsProcessIsAlive() throws IOException {
        writeTranscript("alive", Instant.ofEpochSecond(1000), userLine("/a", "hei"));
        writeTranscript("stale", Instant.ofEpochSecond(2000), userLine("/b", "hei"));
        writeLiveSession(ALIVE_PID, "alive", "min-sesjon", "busy", 1_500_000);
        writeLiveSession(DEAD_PID, "stale", null, "idle", 2_500_000);

        List<Session> sessions = repository.findAllOrderedActiveFirst();

        assertEquals(List.of("alive", "stale"), sessions.stream().map(Session::id).toList());
        Session alive = sessions.getFirst();
        assertTrue(alive.active());
        assertEquals("min-sesjon", alive.title());
        assertEquals(Optional.of("busy"), alive.status());
        assertEquals(Instant.ofEpochSecond(1500), alive.lastUsed());
        assertFalse(sessions.get(1).active());
    }

    @Test
    void liveSessionWithoutTranscriptIsStillListed() throws IOException {
        writeLiveSession(ALIVE_PID, "brand-new", null, "idle", 42);

        Session session = onlySession();

        assertTrue(session.active());
        assertEquals("(untitled)", session.title());
    }

    @Test
    void unreadableLinesAreIgnored() throws IOException {
        writeTranscript("s1", Instant.ofEpochSecond(1000), "{ikke json \"type\":\"user\"", userLine("/a", "hei"));

        assertEquals("hei", onlySession().title());
    }

    @Test
    void summaryHasAiTitleAndTheLatestPromptTheUserWrote() throws IOException {
        writeTranscript("s1", Instant.ofEpochSecond(1000),
                userLine("/a", "første spørsmål"),
                "{\"type\":\"ai-title\",\"aiTitle\":\"AI-tittel\"}",
                "{\"type\":\"custom-title\",\"customTitle\":\"Eget navn\"}",
                "{\"type\":\"last-prompt\",\"lastPrompt\":\"første spørsmål\"}",
                userLine("/a", "siste   spørsmål\n med linjeskift"),
                "{\"type\":\"user\",\"isCompactSummary\":true,\"message\":{\"content\":\"This session is being continued\"}}");

        SessionSummary summary = onlySession().summary();

        assertEquals(Optional.of("AI-tittel"), summary.aiTitle());
        assertEquals(Optional.of("siste spørsmål med linjeskift"), summary.latestPrompt());
    }

    @Test
    void recordedLastPromptIsUsedWhenNoTypedPromptIsFound() throws IOException {
        writeTranscript("s1", Instant.ofEpochSecond(1000),
                "{\"type\":\"last-prompt\",\"lastPrompt\":\"fra last-prompt\"}",
                "{\"type\":\"last-prompt\",\"leafUuid\":\"abc\"}");

        assertEquals(Optional.of("fra last-prompt"), onlySession().summary().latestPrompt());
    }

    private Session onlySession() {
        List<Session> sessions = repository.findAllOrderedActiveFirst();
        assertEquals(1, sessions.size());
        return sessions.getFirst();
    }

    private void writeTranscript(String sessionId, Instant lastModified, String... lines) throws IOException {
        Path file = claudeHome.resolve("projects/-home-nils-app/" + sessionId + ".jsonl");
        Files.write(file, List.of(lines));
        Files.setLastModifiedTime(file, FileTime.from(lastModified));
    }

    private void writeLiveSession(long pid, String sessionId, String name, String status, long updatedAtMillis) throws IOException {
        String nameField = name == null ? "" : ",\"name\":\"" + name + "\"";
        String json = "{\"pid\":%d,\"sessionId\":\"%s\",\"cwd\":\"/live\",\"status\":\"%s\",\"updatedAt\":%d%s}"
                .formatted(pid, sessionId, status, updatedAtMillis, nameField);
        Files.writeString(claudeHome.resolve("sessions/" + pid + ".json"), json);
    }

    private static String userLine(String cwd, String prompt) {
        String escapedPrompt = prompt.replace("\n", "\\n");
        return "{\"type\":\"user\",\"cwd\":\"%s\",\"message\":{\"role\":\"user\",\"content\":\"%s\"}}"
                .formatted(cwd, escapedPrompt);
    }
}
