package io.github.nilshb.csm.launch;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

final class ZellijTabLauncher implements SessionLauncher {

    private static final long ZELLIJ_TIMEOUT_SECONDS = 10;

    @Override
    public LaunchOutcome launch(ResumeCommand command, TerminalHandover terminal) throws IOException, InterruptedException {
        command.requireExistingWorkingDirectory();
        Process zellij = new ProcessBuilder(newTabArguments(command)).redirectErrorStream(true).start();
        zellij.getOutputStream().close();
        if (!zellij.waitFor(ZELLIJ_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            zellij.destroyForcibly();
            throw new IOException("zellij did not respond");
        }
        if (zellij.exitValue() != 0) {
            String output = new String(zellij.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
            throw new IOException("zellij failed: " + output);
        }
        return LaunchOutcome.OPENED_IN_NEW_ZELLIJ_TAB;
    }

    static List<String> newTabArguments(ResumeCommand command) {
        List<String> arguments = new ArrayList<>(List.of(
                "zellij", "action", "new-tab",
                "--cwd", command.workingDirectory().toString(),
                "--name", command.tabName(),
                "--close-on-exit",
                "--"));
        arguments.addAll(command.claudeCommand());
        return arguments;
    }
}
