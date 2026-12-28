package io.github.nilshb.hangar.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

class TranscriptReader {

    private static final String TRANSCRIPT_SUFFIX = ".jsonl";
    private static final int MAX_TEXT_LENGTH = 200;

    private final ObjectMapper json = new ObjectMapper();
    private final Map<Path, Transcript> cacheByFile = new HashMap<>();

    List<Transcript> readAll(Path projectsDir) {
        if (!Files.isDirectory(projectsDir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.find(projectsDir, 2, (path, attrs) -> isTranscriptFile(path, attrs.isRegularFile()))) {
            return files.map(this::readCached).flatMap(Optional::stream).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean isTranscriptFile(Path path, boolean regularFile) {
        return regularFile && path.getFileName().toString().endsWith(TRANSCRIPT_SUFFIX);
    }

    private Optional<Transcript> readCached(Path file) {
        try {
            FileTime lastModified = Files.getLastModifiedTime(file);
            Transcript cached = cacheByFile.get(file);
            if (cached != null && cached.lastModified().equals(lastModified.toInstant())) {
                return Optional.of(cached);
            }
            Transcript transcript = read(file, lastModified);
            cacheByFile.put(file, transcript);
            return Optional.of(transcript);
        } catch (IOException | UncheckedIOException e) {
            return Optional.empty();
        }
    }

    private Transcript read(Path file, FileTime lastModified) throws IOException {
        try (Stream<String> lines = Files.lines(file)) {
            var collector = new TranscriptCollector();
            lines.filter(TranscriptReader::mayCarryInterestingFields)
                    .map(this::parseLine)
                    .flatMap(Optional::stream)
                    .forEach(collector::accept);
            return new Transcript(file, sessionIdFrom(file), collector.cwd(), collector.bestTitle(),
                    collector.summary(), lastModified.toInstant());
        }
    }

    private static boolean mayCarryInterestingFields(String line) {
        return line.contains("\"type\":\"user\"")
                || line.contains("\"type\":\"custom-title\"")
                || line.contains("\"type\":\"ai-title\"")
                || line.contains("\"type\":\"last-prompt\"");
    }

    private static String sessionIdFrom(Path file) {
        String fileName = file.getFileName().toString();
        return fileName.substring(0, fileName.length() - TRANSCRIPT_SUFFIX.length());
    }

    private Optional<JsonNode> parseLine(String line) {
        try {
            return Optional.of(json.readTree(line));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static final class TranscriptCollector {
        private Optional<String> cwd = Optional.empty();
        private Optional<String> customTitle = Optional.empty();
        private Optional<String> aiTitle = Optional.empty();
        private Optional<String> firstPrompt = Optional.empty();
        private Optional<String> latestPrompt = Optional.empty();
        private Optional<String> recordedLastPrompt = Optional.empty();

        void accept(JsonNode record) {
            String type = record.path("type").asText();
            switch (type) {
                case "custom-title" -> customTitle = textOf(record, "customTitle").or(() -> customTitle);
                case "ai-title" -> aiTitle = textOf(record, "aiTitle").or(() -> aiTitle);
                case "last-prompt" -> recordedLastPrompt = textOf(record, "lastPrompt").or(() -> recordedLastPrompt);
                case "user" -> rememberUserRecord(record);
                default -> {
                }
            }
        }

        private void rememberUserRecord(JsonNode record) {
            if (cwd.isEmpty()) {
                cwd = textOf(record, "cwd");
            }
            if (isWrittenByUser(record)) {
                Optional<String> prompt = promptTextOf(record);
                firstPrompt = firstPrompt.or(() -> prompt);
                latestPrompt = prompt.or(() -> latestPrompt);
            }
        }

        private static boolean isWrittenByUser(JsonNode userRecord) {
            return !userRecord.path("isMeta").asBoolean(false)
                    && !userRecord.path("isCompactSummary").asBoolean(false);
        }

        private static Optional<String> promptTextOf(JsonNode userRecord) {
            JsonNode content = userRecord.path("message").path("content");
            if (!content.isTextual()) {
                return Optional.empty();
            }
            String text = content.asText().strip();
            boolean isSystemInjected = text.startsWith("<");
            return text.isEmpty() || isSystemInjected ? Optional.empty() : Optional.of(text);
        }

        private static Optional<String> textOf(JsonNode record, String field) {
            JsonNode value = record.path(field);
            return value.isTextual() && !value.asText().isBlank() ? Optional.of(value.asText()) : Optional.empty();
        }

        Optional<String> cwd() {
            return cwd;
        }

        Optional<String> bestTitle() {
            return customTitle.or(() -> aiTitle).or(() -> firstPrompt).map(TranscriptCollector::singleLine);
        }

        SessionSummary summary() {
            return new SessionSummary(
                    aiTitle.map(TranscriptCollector::singleLine),
                    latestPrompt.or(() -> recordedLastPrompt).map(TranscriptCollector::singleLine));
        }

        private static String singleLine(String text) {
            String collapsed = text.replaceAll("\\s+", " ").strip();
            return collapsed.length() > MAX_TEXT_LENGTH ? collapsed.substring(0, MAX_TEXT_LENGTH) : collapsed;
        }
    }
}
