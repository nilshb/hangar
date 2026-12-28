package io.github.nilshb.hangar.session;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class SessionTrash {

    private static final Pattern SAFE_SESSION_ID = Pattern.compile("[A-Za-z0-9-]+");
    private static final DateTimeFormatter TRASH_TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final Path claudeHome;
    private final Clock clock;

    public SessionTrash(Path claudeHome, Clock clock) {
        this.claudeHome = claudeHome;
        this.clock = clock;
    }

    public Path trashRoot() {
        return claudeHome.resolve("hangar-trash");
    }

    public Path moveToTrash(Session session) throws IOException {
        requireDeletable(session);
        Path trashDir = trashRoot().resolve(TRASH_TIMESTAMP.format(LocalDateTime.now(clock)) + "-" + session.id());
        for (Path source : existingFilesWithTranscriptLast(session)) {
            moveKeepingRelativePath(source, trashDir);
        }
        return trashDir;
    }

    private static void requireDeletable(Session session) {
        if (session.active()) {
            throw new IllegalStateException("Cannot delete an active session");
        }
        if (!SAFE_SESSION_ID.matcher(session.id()).matches()) {
            throw new IllegalArgumentException("Invalid session ID: " + session.id());
        }
    }

    private List<Path> existingFilesWithTranscriptLast(Session session) {
        Path transcript = session.transcriptFile()
                .orElseThrow(() -> new IllegalStateException("Session has no transcript file"));
        return Stream.of(
                        transcript.resolveSibling(session.id()),
                        claudeHome.resolve("session-env").resolve(session.id()),
                        claudeHome.resolve("file-history").resolve(session.id()),
                        transcript)
                .filter(Files::exists)
                .toList();
    }

    private void moveKeepingRelativePath(Path source, Path trashDir) throws IOException {
        Path target = trashDir.resolve(claudeHome.relativize(source));
        Files.createDirectories(target.getParent());
        Files.move(source, target);
    }
}
