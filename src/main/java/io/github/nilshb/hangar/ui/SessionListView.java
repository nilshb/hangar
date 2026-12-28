package io.github.nilshb.hangar.ui;

import io.github.nilshb.hangar.session.Session;

import java.util.List;
import java.util.Optional;

final class SessionListView {

    private List<Session> allSessions = List.of();
    private List<Session> sessions = List.of();
    private SearchQuery query = SearchQuery.NONE;
    private int selectedIndex;
    private int scrollOffset;

    void replaceSessionsKeepingSelection(List<Session> newSessions) {
        allSessions = List.copyOf(newSessions);
        showMatchingSessionsKeepingSelection();
    }

    void search(SearchQuery newQuery) {
        query = newQuery;
        showMatchingSessionsKeepingSelection();
    }

    void clearSearch() {
        search(SearchQuery.NONE);
    }

    SearchQuery query() {
        return query;
    }

    int totalCount() {
        return allSessions.size();
    }

    private void showMatchingSessionsKeepingSelection() {
        Optional<String> selectedId = selected().map(Session::id);
        sessions = allSessions.stream().filter(query::matches).toList();
        selectedIndex = selectedId.map(this::indexOf).orElse(0);
        clampSelection();
    }

    void moveSelection(int delta) {
        selectedIndex += delta;
        clampSelection();
    }

    void selectFirst() {
        selectedIndex = 0;
    }

    void selectLast() {
        selectedIndex = Math.max(0, sessions.size() - 1);
    }

    void scrollToKeepSelectionVisible(int visibleRows) {
        if (selectedIndex < scrollOffset) {
            scrollOffset = selectedIndex;
        } else if (selectedIndex >= scrollOffset + visibleRows) {
            scrollOffset = selectedIndex - visibleRows + 1;
        }
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, sessions.size() - visibleRows)));
    }

    List<Session> sessions() {
        return sessions;
    }

    int selectedIndex() {
        return selectedIndex;
    }

    int scrollOffset() {
        return scrollOffset;
    }

    long activeCount() {
        return allSessions.stream().filter(Session::active).count();
    }

    Optional<Session> selected() {
        return sessions.isEmpty() ? Optional.empty() : Optional.of(sessions.get(selectedIndex));
    }

    private int indexOf(String sessionId) {
        for (int i = 0; i < sessions.size(); i++) {
            if (sessions.get(i).id().equals(sessionId)) {
                return i;
            }
        }
        return 0;
    }

    private void clampSelection() {
        selectedIndex = Math.max(0, Math.min(selectedIndex, sessions.size() - 1));
    }
}
