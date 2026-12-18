package io.github.nilshb.csm.launch;

import io.github.nilshb.csm.session.Session;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public record ResumeCommand(Path workingDirectory, List<String> claudeCommand, String tabName) {

    private static final int MAX_TAB_NAME_LENGTH = 30;

    public static ResumeCommand forSession(Session session) {
        return new ResumeCommand(
                Path.of(session.cwd()),
                List.of("claude", "--resume", session.id()),
                tabNameFrom(session.title()));
    }

    void requireExistingWorkingDirectory() throws IOException {
        if (workingDirectory.toString().isBlank() || !Files.isDirectory(workingDirectory)) {
            throw new IOException("Project directory no longer exists: " + workingDirectory);
        }
    }

    private static String tabNameFrom(String title) {
        return title.length() > MAX_TAB_NAME_LENGTH ? title.substring(0, MAX_TAB_NAME_LENGTH - 1) + "…" : title;
    }
}
