package io.github.matheusfreiresdev.pickdiff.history;

import static io.github.matheusfreiresdev.pickdiff.history.MatchJson.MY_PUUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MatchHistoryUpdaterTest {

    private static final RiotId ME = RiotId.parse("Fulano#BR1").orElseThrow();

    @Test
    @DisplayName("primeira vez: busca a conta, a lista e cada partida")
    void firstUpdate() {
        FakeRiot riot = new FakeRiot();
        riot.ids = MatchJson.ids("BR1_2", "BR1_1");
        riot.matches.put("BR1_1", MatchJson.match("BR1_1", 100, 113, 56, true, 1, 1, 1));
        riot.matches.put("BR1_2", MatchJson.match("BR1_2", 200, 113, 56, false, 1, 1, 1));

        MatchHistory history = new MatchHistoryUpdater(riot).update(ME, Optional.empty(), (done, total) -> { });

        assertEquals(List.of("account", "ids", "match BR1_2", "match BR1_1"), riot.calls);
        assertEquals(MY_PUUID, history.puuid());
        assertEquals(List.of("BR1_2", "BR1_1"), history.matches().stream().map(PlayerMatch::matchId).toList());
    }

    @Test
    @DisplayName("partida já salva não é baixada de novo, e a conta não é perguntada outra vez")
    void onlyNewMatches() {
        FakeRiot riot = new FakeRiot();
        riot.ids = MatchJson.ids("BR1_3", "BR1_2");
        riot.matches.put("BR1_3", MatchJson.match("BR1_3", 300, 113, 56, true, 1, 1, 1));
        MatchHistory saved = new MatchHistory("fulano#br1", MY_PUUID, List.of(
                new PlayerMatch("BR1_2", 200, 113, io.github.matheusfreiresdev.pickdiff.champion.Lane.JUNGLE,
                        false, 0, 0, 0, 56)));

        MatchHistory history = new MatchHistoryUpdater(riot).update(ME, Optional.of(saved), (done, total) -> { });

        assertEquals(List.of("ids", "match BR1_3"), riot.calls);
        assertEquals(List.of("BR1_3", "BR1_2"), history.matches().stream().map(PlayerMatch::matchId).toList());
    }

    @Test
    @DisplayName("Riot ID diferente do salvo: começa um histórico novo")
    void otherAccountStartsOver() {
        FakeRiot riot = new FakeRiot();
        riot.ids = MatchJson.ids();
        MatchHistory saved = new MatchHistory("Outro#BR1", "puuid-outro", List.of(
                new PlayerMatch("BR1_9", 9, 113, io.github.matheusfreiresdev.pickdiff.champion.Lane.JUNGLE,
                        true, 0, 0, 0, 56)));

        MatchHistory history = new MatchHistoryUpdater(riot).update(ME, Optional.of(saved), (done, total) -> { });

        assertEquals(List.of("account", "ids"), riot.calls);
        assertEquals("Fulano#BR1", history.riotId());
        assertEquals(List.of(), history.matches());
    }

    @Test
    @DisplayName("remake é baixado, mas não entra no histórico")
    void remakeNotStored() {
        FakeRiot riot = new FakeRiot();
        riot.ids = MatchJson.ids("BR1_1");
        riot.matches.put("BR1_1", MatchJson.match("BR1_1", 100, 113, 56, false, 0, 0, 0, 180, false));

        MatchHistory history = new MatchHistoryUpdater(riot).update(ME, Optional.empty(), (done, total) -> { });

        assertEquals(List.of(), history.matches());
    }

    @Test
    @DisplayName("erro da API (chave expirada) chega a quem chamou, com o motivo")
    void apiErrorPropagates() {
        FakeRiot riot = new FakeRiot();
        riot.failWith = new RiotApiException(RiotApiException.Reason.INVALID_KEY, "403");

        RiotApiException error = assertThrows(RiotApiException.class,
                () -> new MatchHistoryUpdater(riot).update(ME, Optional.empty(), (done, total) -> { }));
        assertEquals(RiotApiException.Reason.INVALID_KEY, error.reason());
    }

    @Test
    @DisplayName("a Riot devolveu 429 com Retry-After? O cliente traduz os códigos no motivo certo")
    void statusCodes() {
        assertEquals(RiotApiException.Reason.INVALID_KEY, RiotApiClient.reasonFor(401));
        assertEquals(RiotApiException.Reason.INVALID_KEY, RiotApiClient.reasonFor(403));
        assertEquals(RiotApiException.Reason.NOT_FOUND, RiotApiClient.reasonFor(404));
        assertEquals(RiotApiException.Reason.RATE_LIMITED, RiotApiClient.reasonFor(429));
        assertEquals(RiotApiException.Reason.SERVER, RiotApiClient.reasonFor(503));
    }

    /** Finge ser a Riot API e anota cada chamada, para os testes contarem. */
    private static final class FakeRiot implements RiotSource {
        final List<String> calls = new ArrayList<>();
        final Map<String, String> matches = new HashMap<>();
        String ids = "[]";
        RiotApiException failWith;

        @Override
        public String accountByRiotId(RiotId riotId) {
            calls.add("account");
            if (failWith != null) {
                throw failWith;
            }
            return MatchJson.account(MY_PUUID);
        }

        @Override
        public String rankedMatchIds(String puuid, int count) {
            calls.add("ids");
            return ids;
        }

        @Override
        public String match(String matchId) {
            calls.add("match " + matchId);
            return matches.get(matchId);
        }

        @Override
        public String challengerLeague() {
            throw new UnsupportedOperationException("não usado no histórico do jogador");
        }
    }
}
