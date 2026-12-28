package io.github.nilshb.hangar.ui;

import io.github.nilshb.hangar.session.Session;
import io.github.nilshb.hangar.session.SessionSummary;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SearchQueryTest {

    private static final Session SESSION = new Session(
            "id", "Salgsrapport mot databasen", "/home/nils/git/webshop-backend",
            Instant.EPOCH, OptionalLong.empty(), Optional.empty(), Optional.empty(),
            new SessionSummary(Optional.of("Sjekk av nattlig import"), Optional.of("Hvor mange rader ble lest inn i går?")));

    @Test
    void allWordsMustMatchSomewhereRegardlessOfCase() {
        assertTrue(matches("databasen SALGSRAPPORT"));
        assertTrue(matches("databasen rader"));
        assertFalse(matches("databasen postgres"));
    }

    @Test
    void searchesProjectAiTitleAndLatestPrompt() {
        assertTrue(matches("webshop-backend"));
        assertTrue(matches("nattlig import"));
        assertTrue(matches("i går"));
    }

    @Test
    void emptyQueryMatchesEverything() {
        assertTrue(matches("   "));
        assertTrue(new SearchQuery("  ").isEmpty());
    }

    private static boolean matches(String query) {
        return new SearchQuery(query).matches(SESSION);
    }
}
