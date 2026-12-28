package io.github.nilshb.hangar.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

class LiveSessionReader {

    private final ObjectMapper json = new ObjectMapper();

    List<LiveSession> readAll(Path sessionsDir) {
        if (!Files.isDirectory(sessionsDir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(sessionsDir)) {
            return files
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .map(this::read)
                    .flatMap(Optional::stream)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Optional<LiveSession> read(Path file) {
        try {
            JsonNode node = json.readTree(file.toFile());
            if (!node.hasNonNull("pid") || !node.hasNonNull("sessionId")) {
                return Optional.empty();
            }
            return Optional.of(new LiveSession(
                    node.get("pid").asLong(),
                    node.get("sessionId").asText(),
                    node.path("cwd").asText(""),
                    nonBlankText(node, "name"),
                    nonBlankText(node, "status"),
                    updatedAtOf(node, file)));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static Optional<String> nonBlankText(JsonNode node, String field) {
        String value = node.path(field).asText("");
        return value.isBlank() ? Optional.empty() : Optional.of(value);
    }

    private static Instant updatedAtOf(JsonNode node, Path file) throws IOException {
        if (node.hasNonNull("updatedAt")) {
            return Instant.ofEpochMilli(node.get("updatedAt").asLong());
        }
        return Files.getLastModifiedTime(file).toInstant();
    }
}
