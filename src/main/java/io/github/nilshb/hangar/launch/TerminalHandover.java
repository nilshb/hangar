package io.github.nilshb.hangar.launch;

import java.io.IOException;

@FunctionalInterface
public interface TerminalHandover {

    void runInForeground(ProcessBuilder process) throws IOException, InterruptedException;
}
