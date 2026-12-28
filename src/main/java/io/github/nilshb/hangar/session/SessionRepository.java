package io.github.nilshb.hangar.session;

import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.function.Function;
import java.util.function.LongPredicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class SessionRepository {

    private static final String UNTITLED = "(untitled)";

    private final Path claudeHome;
    private final LongPredicate isProcessAlive;
    private final TranscriptReader transcriptReader = new TranscriptReader();
    private final LiveSessionReader liveSessionReader = new LiveSessionReader();

    public SessionRepository(Path claudeHome, LongPredicate isProcessAlive) {
        this.claudeHome = claudeHome;
        this.isProcessAlive = isProcessAlive;
    }

    public static SessionRepository forClaudeHome(Path claudeHome) {
        return new SessionRepository(claudeHome, pid -> ProcessHandle.of(pid).map(ProcessHandle::isAlive).orElse(false));
    }

    public List<Session> findAllOrderedActiveFirst() {
        Map<String, Transcript> transcriptsById = transcriptsById();
        Map<String, LiveSession> liveSessionsById = runningSessionsById();

        return Stream.concat(transcriptsById.keySet().stream(), liveSessionsById.keySet().stream())
                .distinct()
                .map(id -> toSession(id, Optional.ofNullable(transcriptsById.get(id)), Optional.ofNullable(liveSessionsById.get(id))))
                .sorted(SessionOrdering.ACTIVE_FIRST_THEN_MOST_RECENT)
                .toList();
    }

    private Map<String, Transcript> transcriptsById() {
        return transcriptReader.readAll(claudeHome.resolve("projects")).stream()
                .collect(Collectors.toMap(Transcript::sessionId, Function.identity(), SessionRepository::newest, LinkedHashMap::new));
    }

    private Map<String, LiveSession> runningSessionsById() {
        return liveSessionReader.readAll(claudeHome.resolve("sessions")).stream()
                .filter(live -> isProcessAlive.test(live.pid()))
                .collect(Collectors.toMap(LiveSession::sessionId, Function.identity(), (first, second) -> first));
    }

    private static Transcript newest(Transcript a, Transcript b) {
        return a.lastModified().isAfter(b.lastModified()) ? a : b;
    }

    private static Session toSession(String id, Optional<Transcript> transcript, Optional<LiveSession> live) {
        String title = live.flatMap(LiveSession::name)
                .or(() -> transcript.flatMap(Transcript::title))
                .orElse(UNTITLED);
        String cwd = live.map(LiveSession::cwd)
                .filter(dir -> !dir.isBlank())
                .or(() -> transcript.flatMap(Transcript::cwd))
                .orElse("");
        return new Session(id, title, cwd, lastUsed(transcript, live), pidOf(live),
                live.flatMap(LiveSession::status), transcript.map(Transcript::file),
                transcript.map(Transcript::summary).orElse(SessionSummary.NONE));
    }

    private static OptionalLong pidOf(Optional<LiveSession> live) {
        return live.map(session -> OptionalLong.of(session.pid())).orElse(OptionalLong.empty());
    }

    private static Instant lastUsed(Optional<Transcript> transcript, Optional<LiveSession> live) {
        Instant fromTranscript = transcript.map(Transcript::lastModified).orElse(Instant.EPOCH);
        Instant fromLive = live.map(LiveSession::updatedAt).orElse(Instant.EPOCH);
        return fromTranscript.isAfter(fromLive) ? fromTranscript : fromLive;
    }
}
