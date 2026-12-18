package io.github.nilshb.csm.launch;

import java.io.IOException;

final class InTerminalLauncher implements SessionLauncher {

    @Override
    public LaunchOutcome launch(ResumeCommand command, TerminalHandover terminal) throws IOException, InterruptedException {
        command.requireExistingWorkingDirectory();
        ProcessBuilder claude = new ProcessBuilder(command.claudeCommand())
                .directory(command.workingDirectory().toFile())
                .inheritIO();
        terminal.runInForeground(claude);
        return LaunchOutcome.RAN_IN_THIS_TERMINAL;
    }
}
