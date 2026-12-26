package io.github.matheusfreiresdev.pickdiff.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MatchHistoryStoreTest {

    @TempDir
    Path folder;

    @Test
    @DisplayName("salva e lê de volta o mesmo histórico")
    void roundTrip() {
        MatchHistoryStore store = new MatchHistoryStore(folder.resolve("matches.json"));
        MatchHistory history = new MatchHistory("Fulano#BR1", "abc", List.of(
                new PlayerMatch("BR1_2", 200, 113, Lane.JUNGLE, true, 7, 2, 9, 56),
                new PlayerMatch("BR1_1", 100, 113, Lane.TOP, false, 1, 5, 3, PlayerMatch.NO_OPPONENT)));

        store.save(history);

        assertEquals(history, store.load().orElseThrow());
    }

    @Test
    @DisplayName("sem arquivo ou com arquivo ilegível: começa sem histórico")
    void missingOrBroken() throws IOException {
        Path file = folder.resolve("matches.json");
        MatchHistoryStore store = new MatchHistoryStore(file);
        assertTrue(store.load().isEmpty());

        Files.writeString(file, "{ quebrado");
        assertTrue(store.load().isEmpty());
    }

    @Test
    @DisplayName("juntar partidas não repete e mantém da mais nova para a mais antiga")
    void mergesWithoutDuplicates() {
        MatchHistory history = new MatchHistory("Fulano#BR1", "abc", List.of(
                new PlayerMatch("BR1_1", 100, 113, Lane.JUNGLE, true, 0, 0, 0, 56)));

        MatchHistory merged = history.with(List.of(
                new PlayerMatch("BR1_1", 100, 113, Lane.JUNGLE, true, 0, 0, 0, 56),
                new PlayerMatch("BR1_2", 200, 113, Lane.JUNGLE, false, 0, 0, 0, 56)));

        assertEquals(List.of("BR1_2", "BR1_1"), merged.matches().stream().map(PlayerMatch::matchId).toList());
    }
}
