package io.github.nilshb.csm.launch;

import java.io.IOException;

public interface SessionLauncher {

    LaunchOutcome launch(ResumeCommand command, TerminalHandover terminal) throws IOException, InterruptedException;

    enum LaunchOutcome {
        RAN_IN_THIS_TERMINAL,
        OPENED_IN_NEW_ZELLIJ_TAB
    }
}
