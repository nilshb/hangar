package io.github.nilshb.hangar.tab;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class TtyLocator {

    private static final Path PSEUDO_TERMINALS = Path.of("/dev/pts");

    private final Path procRoot;

    public TtyLocator(Path procRoot) {
        this.procRoot = procRoot;
    }

    public static TtyLocator onThisMachine() {
        return new TtyLocator(Path.of("/proc"));
    }

    public Path ttyOf(long pid) throws IOException {
        Path tty = standardInputOf(pid);
        if (!tty.startsWith(PSEUDO_TERMINALS)) {
            throw new IOException("The session is not running in a terminal tab");
        }
        return tty;
    }

    private Path standardInputOf(long pid) throws IOException {
        try {
            return Files.readSymbolicLink(procRoot.resolve(Long.toString(pid)).resolve("fd").resolve("0"));
        } catch (IOException | UnsupportedOperationException e) {
            throw new IOException("Could not find the session's terminal");
        }
    }
}
