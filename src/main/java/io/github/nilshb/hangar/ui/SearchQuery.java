package io.github.nilshb.hangar.ui;

import io.github.nilshb.hangar.session.Session;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

record SearchQuery(String text) {

    static final SearchQuery NONE = new SearchQuery("");

    boolean isEmpty() {
        return terms().isEmpty();
    }

    boolean matches(Session session) {
        String searchable = searchableTextOf(session);
        return terms().stream().allMatch(searchable::contains);
    }

    private List<String> terms() {
        return Arrays.stream(normalized(text).split("\\s+"))
                .filter(term -> !term.isEmpty())
                .toList();
    }

    private static String searchableTextOf(Session session) {
        return Stream.of(
                        Optional.of(session.title()),
                        Optional.of(session.projectName()),
                        session.summary().aiTitle(),
                        session.summary().latestPrompt())
                .flatMap(Optional::stream)
                .map(SearchQuery::normalized)
                .collect(Collectors.joining("\n"));
    }

    private static String normalized(String text) {
        return text.strip().toLowerCase(Locale.ROOT);
    }
}
