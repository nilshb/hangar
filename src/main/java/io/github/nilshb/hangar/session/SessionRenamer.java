package io.github.nilshb.hangar.session;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

public final class SessionRenamer {

    private final ObjectMapper json = new ObjectMapper();

    public void rename(Session session, String newTitle) throws IOException {
        if (session.active()) {
            throw new IllegalStateException("Rename an active session with /rename inside the session");
        }
        String title = newTitle.strip();
        if (title.isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        Path transcript = session.transcriptFile()
                .orElseThrow(() -> new IllegalStateException("Session has no transcript file"));
        appendLine(transcript, customTitleRecord(session.id(), title));
    }

    private String customTitleRecord(String sessionId, String title) throws IOException {
        ObjectNode record = json.createObjectNode()
                .put("type", "custom-title")
                .put("customTitle", title)
                .put("sessionId", sessionId);
        return json.writeValueAsString(record);
    }

    private static void appendLine(Path file, String line) throws IOException {
        String separator = endsWithNewline(file) ? "" : "\n";
        Files.writeString(file, separator + line + "\n", StandardOpenOption.APPEND);
    }

    private static boolean endsWithNewline(Path file) throws IOException {
        try (SeekableByteChannel channel = Files.newByteChannel(file)) {
            if (channel.size() == 0) {
                return true;
            }
            ByteBuffer lastByte = ByteBuffer.allocate(1);
            channel.position(channel.size() - 1).read(lastByte);
            return lastByte.get(0) == '\n';
        }
    }
}
