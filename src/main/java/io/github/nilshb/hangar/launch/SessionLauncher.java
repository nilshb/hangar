package io.github.nilshb.hangar.launch;

import java.io.IOException;

public final class SessionLauncher {

    public void launch(ResumeCommand command, TerminalHandover terminal) throws IOException, InterruptedException {
        command.requireExistingWorkingDirectory();
        ProcessBuilder claude = new ProcessBuilder(command.claudeCommand())
                .directory(command.workingDirectory().toFile())
                .inheritIO();
        terminal.runInForeground(claude);
    }
}
