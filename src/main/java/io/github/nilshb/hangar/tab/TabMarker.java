package io.github.nilshb.hangar.tab;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TabMarker {

    private static final Duration MARKED_FOR = Duration.ofSeconds(4);
    private static final String SAVE_TITLE = "\u001b[22;0t";
    private static final String RESTORE_TITLE = "\u001b[23;0t";
    private static final String MARKER = "👉 ";

    private final TtyWriter writer;
    private final Map<Path, Instant> restoreTimes = new HashMap<>();

    public TabMarker(TtyWriter writer) {
        this.writer = writer;
    }

    public void mark(Path tty, String title, Instant now) throws IOException {
        String saveIfNotMarked = restoreTimes.containsKey(tty) ? "" : SAVE_TITLE;
        writer.write(tty, saveIfNotMarked + setTitle(MARKER + title));
        restoreTimes.put(tty, now.plus(MARKED_FOR));
    }

    public void restoreDue(Instant now) {
        List<Path> due = restoreTimes.entrySet().stream()
                .filter(entry -> !now.isBefore(entry.getValue()))
                .map(Map.Entry::getKey)
                .toList();
        due.forEach(this::restore);
    }

    public void restoreAll() {
        List.copyOf(restoreTimes.keySet()).forEach(this::restore);
    }

    private void restore(Path tty) {
        restoreTimes.remove(tty);
        try {
            writer.write(tty, RESTORE_TITLE);
        } catch (IOException tabIsGone) {
        }
    }

    private static String setTitle(String title) {
        return "\u001b]0;" + withoutControlCharacters(title) + "\u0007";
    }

    private static String withoutControlCharacters(String text) {
        return text.replaceAll("\\p{Cntrl}", "");
    }
}
