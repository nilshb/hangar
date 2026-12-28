package io.github.nilshb.hangar.launch;

import io.github.nilshb.hangar.session.Session;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public record ResumeCommand(Path workingDirectory, List<String> claudeCommand) {

    public static ResumeCommand forSession(Session session) {
        return new ResumeCommand(
                Path.of(session.cwd()),
                List.of("claude", "--resume", session.id()));
    }

    void requireExistingWorkingDirectory() throws IOException {
        if (workingDirectory.toString().isBlank() || !Files.isDirectory(workingDirectory)) {
            throw new IOException("Project directory no longer exists: " + workingDirectory);
        }
    }
}
