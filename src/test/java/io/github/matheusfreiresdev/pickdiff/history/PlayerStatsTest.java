package io.github.matheusfreiresdev.pickdiff.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PlayerStatsTest {

    /** Catálogo de mentira: 113 = Sejuani, 56 = Nocturne, 32 = Amumu. */
    private static final Map<Integer, String> IDS = Map.of(113, "Sejuani", 56, "Nocturne", 32, "Amumu");
    private static final IntFunction<Optional<String>> ID_FOR_KEY = key -> Optional.ofNullable(IDS.get(key));

    @Test
    @DisplayName("soma partidas, vitórias e KDA por campeão")
    void aggregatesByChampion() {
        PlayerStats stats = PlayerStats.of(List.of(
                match("1", 113, 56, true, 5, 1, 10),
                match("2", 113, 56, false, 1, 4, 3),
                match("3", 113, 32, true, 3, 0, 7),
                match("4", 32, 56, true, 2, 2, 2)), ID_FOR_KEY);

        PlayerStats.Record sejuani = stats.champion("Sejuani").orElseThrow();
        assertEquals(3, sejuani.games());
        assertEquals(2, sejuani.wins());
        assertEquals(1, sejuani.losses());
        assertEquals(2.0 / 3, sejuani.winRate(), 1e-9);
        assertEquals((9 + 20) / 5.0, sejuani.kda(), 1e-9);
        assertEquals(1, stats.champion("Amumu").orElseThrow().games());
    }

    @Test
    @DisplayName("separa o resultado contra cada oponente de rota")
    void aggregatesMatchups() {
        PlayerStats stats = PlayerStats.of(List.of(
                match("1", 113, 56, true, 0, 0, 0),
                match("2", 113, 56, false, 0, 0, 0),
                match("3", 113, 56, true, 0, 0, 0),
                match("4", 113, 32, false, 0, 0, 0)), ID_FOR_KEY);

        PlayerStats.Record vsNocturne = stats.matchup("Sejuani", "Nocturne").orElseThrow();
        assertEquals(3, vsNocturne.games());
        assertEquals(2, vsNocturne.wins());
        assertEquals(1, stats.matchup("Sejuani", "Amumu").orElseThrow().games());
        assertTrue(stats.matchup("Amumu", "Nocturne").isEmpty());
    }

    @Test
    @DisplayName("sem mortes, o KDA divide por 1")
    void kdaWithoutDeaths() {
        assertEquals(12.0, new PlayerStats.Record(1, 1, 4, 0, 8).kda(), 1e-9);
    }

    @Test
    @DisplayName("campeão que o catálogo não conhece é ignorado, sem erro")
    void skipsUnknownChampions() {
        PlayerStats stats = PlayerStats.of(List.of(
                match("1", 999, 56, true, 0, 0, 0),
                match("2", 113, 999, true, 0, 0, 0),
                new PlayerMatch("3", 3, 113, Lane.JUNGLE, true, 0, 0, 0, PlayerMatch.NO_OPPONENT)), ID_FOR_KEY);

        assertTrue(stats.champion("999").isEmpty());
        assertEquals(2, stats.champion("Sejuani").orElseThrow().games());
        assertTrue(stats.matchups().getOrDefault("Sejuani", Map.of()).isEmpty());
    }

    private static PlayerMatch match(String id, int me, int opponent, boolean win, int k, int d, int a) {
        return new PlayerMatch(id, Long.parseLong(id), me, Lane.JUNGLE, win, k, d, a, opponent);
    }
}
