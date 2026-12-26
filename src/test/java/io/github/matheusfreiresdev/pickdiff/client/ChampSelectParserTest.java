package io.github.matheusfreiresdev.pickdiff.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Sessões montadas com os campos que o /help do cliente descreve
 * (TeamBuilderDirect-ChampSelectSession). Só os campos que o PickDiff lê.
 */
class ChampSelectParserTest {

    private final ChampSelectParser parser = new ChampSelectParser();

    /** Você (cellId 2) no Caçador com Sejuani; dois aliados escolheram, um ainda não. */
    private static final String RANKED = """
            {
              "id": "sessao-1",
              "localPlayerCellId": 2,
              "myTeam": [
                { "cellId": 0, "championId": 266, "assignedPosition": "top",     "gameName": "", "puuid": "" },
                { "cellId": 1, "championId": 0,   "assignedPosition": "middle" },
                { "cellId": 2, "championId": 113, "assignedPosition": "jungle" },
                { "cellId": 3, "championId": 222, "assignedPosition": "bottom" },
                { "cellId": 4, "championId": 0,   "assignedPosition": "utility" }
              ],
              "theirTeam": [
                { "cellId": 5, "championId": 56,  "assignedPosition": "" },
                { "cellId": 6, "championId": 0,   "assignedPosition": "" },
                { "cellId": 7, "championId": 103, "assignedPosition": "" }
              ],
              "actions": [
                [ { "id": 1, "actorCellId": 0, "championId": 157, "type": "ban", "completed": true },
                  { "id": 2, "actorCellId": 5, "championId": 238, "type": "ban", "completed": true },
                  { "id": 3, "actorCellId": 1, "championId": 99,  "type": "ban", "completed": false } ],
                [ { "id": 4, "actorCellId": 0, "championId": 266, "type": "pick", "completed": true } ]
              ],
              "bans": { "myTeamBans": [], "theirTeamBans": [], "numBans": 10 }
            }
            """;

    @Test
    @DisplayName("sua rota vem da posição atribuída a você")
    void readsMyLane() {
        assertEquals(Lane.JUNGLE, parser.parse(RANKED).myLane().orElseThrow());
    }

    @Test
    @DisplayName("aliados e inimigos: só quem já escolheu, e sem você")
    void readsTeams() {
        ChampSelectSnapshot snapshot = parser.parse(RANKED);

        assertEquals(List.of(266, 222), snapshot.allies());
        assertEquals(List.of(56, 103), snapshot.enemies());
        assertEquals("sessao-1", snapshot.sessionId());
    }

    @Test
    @DisplayName("bans: só as ações de ban concluídas")
    void readsCompletedBans() {
        assertEquals(List.of(157, 238), parser.parse(RANKED).bans());
    }

    @Test
    @DisplayName("bans também vindos da lista pronta, sem repetir")
    void readsBanLists() {
        String json = """
                { "id": "s", "localPlayerCellId": 0, "myTeam": [], "theirTeam": [], "actions": [],
                  "bans": { "myTeamBans": [157, 0], "theirTeamBans": [238, 157] } }
                """;

        assertEquals(List.of(157, 238), parser.parse(json).bans());
    }

    @Test
    @DisplayName("fila sem rota (às cegas ou personalizada): rota vazia")
    void noAssignedLane() {
        String json = """
                { "id": "s", "localPlayerCellId": 0,
                  "myTeam": [ { "cellId": 0, "championId": 0, "assignedPosition": "" } ],
                  "theirTeam": [], "actions": [], "bans": {} }
                """;

        assertTrue(parser.parse(json).myLane().isEmpty());
    }

    @Test
    @DisplayName("as 5 posições do cliente viram as rotas do PickDiff")
    void mapsPositions() {
        assertEquals(Lane.MID, ChampSelectParser.toLane("middle").orElseThrow());
        assertEquals(Lane.SUPPORT, ChampSelectParser.toLane("utility").orElseThrow());
        assertEquals(Lane.BOTTOM, ChampSelectParser.toLane("BOTTOM").orElseThrow());
    }
}
