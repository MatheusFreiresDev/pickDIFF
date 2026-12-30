package io.github.matheusfreiresdev.pickdiff.counters;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.history.RiotId;
import io.github.matheusfreiresdev.pickdiff.history.RiotSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CounterCollectorTest {

    /** Dois Challenger que jogaram a mesma partida M1; o segundo também jogou M2. */
    private static final class FakeRiot implements RiotSource {
        final List<String> matchCalls = new ArrayList<>();
        final Map<String, String> ids = Map.of("p1", "[\"M1\"]", "p2", "[\"M1\",\"M2\"]");

        @Override
        public String challengerLeague() {
            return "{\"tier\":\"CHALLENGER\",\"entries\":[{\"puuid\":\"p1\"},{\"puuid\":\"p2\"}]}";
        }

        @Override
        public String rankedMatchIds(String puuid, int count) {
            return ids.get(puuid);
        }

        @Override
        public String match(String matchId) {
            matchCalls.add(matchId);
            return """
                    { "metadata": { "matchId": "%s" }, "info": { "gameDuration": 1800, "participants": [
                      { "championId": 79, "teamPosition": "JUNGLE", "teamId": 100, "win": false },
                      { "championId": 19, "teamPosition": "JUNGLE", "teamId": 200, "win": true },
                      { "championId": 266, "teamPosition": "TOP", "teamId": 100, "win": false },
                      { "championId": 0,  "teamPosition": "", "teamId": 200, "win": true } ] } }
                    """.formatted(matchId);
        }

        @Override
        public String accountByRiotId(RiotId riotId) {
            throw new UnsupportedOperationException();
        }
    }

    @Test
    @DisplayName("conta cada partida uma vez, mesmo com vários Challenger nela")
    void collectsEachMatchOnce() throws InterruptedException {
        FakeRiot riot = new FakeRiot();
        CounterTable table = new CounterTable();

        int added = new CounterCollector(riot, 0).collect(table, 100, t -> { }, () -> false);

        assertEquals(2, added);
        assertEquals(2, riot.matchCalls.size());
        // Warwick venceu o Gragas nas duas; o Topo sem oponente na rota não conta
        assertEquals(new CounterTable.Duel(2, 2), table.duel(Lane.JUNGLE, 19, 79).orElseThrow());
        assertEquals(2, table.duels());
    }

    @Test
    @DisplayName("respeita o limite de partidas por coleta")
    void respectsLimit() throws InterruptedException {
        CounterTable table = new CounterTable();

        assertEquals(1, new CounterCollector(new FakeRiot(), 0).collect(table, 1, t -> { }, () -> false));
    }
}
