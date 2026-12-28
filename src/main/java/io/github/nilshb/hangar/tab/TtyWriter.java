package io.github.nilshb.hangar.tab;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

@FunctionalInterface
public interface TtyWriter {

    void write(Path tty, String text) throws IOException;

    static TtyWriter toDevice() {
        return (tty, text) -> Files.writeString(tty, text, StandardCharsets.UTF_8, StandardOpenOption.WRITE, StandardOpenOption.APPEND);
    }
}
