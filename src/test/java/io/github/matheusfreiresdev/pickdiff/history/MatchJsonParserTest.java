package io.github.matheusfreiresdev.pickdiff.history;

import static io.github.matheusfreiresdev.pickdiff.history.MatchJson.MY_PUUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MatchJsonParserTest {

    private final MatchJsonParser parser = new MatchJsonParser();

    @Test
    @DisplayName("lê o PUUID da conta e a lista de ids")
    void readsAccountAndIds() {
        assertEquals("abc", parser.parsePuuid(MatchJson.account("abc")));
        assertEquals(List.of("BR1_1", "BR1_2"), parser.parseMatchIds(MatchJson.ids("BR1_1", "BR1_2")));
    }

    @Test
    @DisplayName("lê a partida do seu ponto de vista: campeão, rota, resultado e KDA")
    void readsMyMatch() {
        PlayerMatch match = parser.parseMatch(MatchJson.match("BR1_1", 1000, 113, 56, true, 7, 2, 9), MY_PUUID)
                .orElseThrow();

        assertEquals("BR1_1", match.matchId());
        assertEquals(1000, match.playedAt());
        assertEquals(113, match.championKey());
        assertEquals(Lane.JUNGLE, match.lane());
        assertTrue(match.win());
        assertEquals(7, match.kills());
        assertEquals(2, match.deaths());
        assertEquals(9, match.assists());
    }

    @Test
    @DisplayName("o oponente é quem estava no outro time, na mesma rota")
    void findsLaneOpponent() {
        PlayerMatch match = parser.parseMatch(MatchJson.match("BR1_1", 1000, 113, 56, false, 0, 0, 0), MY_PUUID)
                .orElseThrow();

        assertEquals(56, match.opponentKey()); // o Topo inimigo (31) não é o seu oponente
    }

    @Test
    @DisplayName("remake não conta: partida curta ou rendição antecipada")
    void skipsRemakes() {
        assertTrue(parser.parseMatch(MatchJson.match("BR1_1", 1000, 113, 56, false, 0, 0, 0, 200, false), MY_PUUID)
                .isEmpty());
        assertTrue(parser.parseMatch(MatchJson.match("BR1_1", 1000, 113, 56, false, 0, 0, 0, 900, true), MY_PUUID)
                .isEmpty());
    }

    @Test
    @DisplayName("partida em que o jogador não aparece é ignorada")
    void skipsOtherPlayersMatch() {
        assertTrue(parser.parseMatch(MatchJson.match("BR1_1", 1000, 113, 56, true, 0, 0, 0), "outra-pessoa")
                .isEmpty());
    }

    @Test
    @DisplayName("as 5 posições do match-v5 viram as rotas do PickDiff")
    void mapsPositions() {
        assertEquals(Lane.MID, MatchJsonParser.toLane("MIDDLE").orElseThrow());
        assertEquals(Lane.SUPPORT, MatchJsonParser.toLane("UTILITY").orElseThrow());
        assertTrue(MatchJsonParser.toLane("").isEmpty());
    }

    @Test
    @DisplayName("resposta fora do formato dá um erro claro")
    void rejectsUnexpectedFormat() {
        RiotApiException error = assertThrows(RiotApiException.class, () -> parser.parsePuuid("{}"));
        assertEquals(RiotApiException.Reason.UNEXPECTED_FORMAT, error.reason());
    }
}
