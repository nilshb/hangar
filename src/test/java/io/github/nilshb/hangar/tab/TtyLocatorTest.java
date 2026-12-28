package io.github.nilshb.hangar.tab;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TtyLocatorTest {

    @TempDir
    Path procRoot;

    @Test
    void findsThePseudoTerminalOnTheProcessStandardInput() throws Exception {
        standardInputOf(42, Path.of("/dev/pts/7"));

        assertEquals(Path.of("/dev/pts/7"), new TtyLocator(procRoot).ttyOf(42));
    }

    @Test
    void refusesProcessesThatAreNotInATerminalTab() throws Exception {
        standardInputOf(42, Path.of("/dev/null"));

        IOException error = assertThrows(IOException.class, () -> new TtyLocator(procRoot).ttyOf(42));
        assertEquals("The session is not running in a terminal tab", error.getMessage());
    }

    @Test
    void reportsMissingProcesses() {
        IOException error = assertThrows(IOException.class, () -> new TtyLocator(procRoot).ttyOf(42));
        assertEquals("Could not find the session's terminal", error.getMessage());
    }

    private void standardInputOf(long pid, Path target) throws IOException {
        Path fdDir = Files.createDirectories(procRoot.resolve(Long.toString(pid)).resolve("fd"));
        Files.createSymbolicLink(fdDir.resolve("0"), target);
    }
}
