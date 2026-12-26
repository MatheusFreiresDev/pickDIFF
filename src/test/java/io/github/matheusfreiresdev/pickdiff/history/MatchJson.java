package io.github.matheusfreiresdev.pickdiff.history;

/**
 * Monta respostas da Riot API para os testes. Só os campos documentados que o
 * PickDiff lê; uma resposta de verdade tem muitos outros, que são ignorados.
 * Partida com 4 jogadores: você e o oponente no Caçador, mais um Topo de cada lado.
 */
final class MatchJson {

    static final String MY_PUUID = "puuid-eu";

    private MatchJson() {
    }

    static String account(String puuid) {
        return "{\"puuid\":\"" + puuid + "\",\"gameName\":\"Fulano\",\"tagLine\":\"BR1\"}";
    }

    static String ids(String... ids) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < ids.length; i++) {
            json.append(i == 0 ? "" : ",").append('"').append(ids[i]).append('"');
        }
        return json.append(']').toString();
    }

    /** Partida normal de 30 minutos: você de campeão {@code myKey}, contra {@code opponentKey} no Caçador. */
    static String match(String id, long playedAt, int myKey, int opponentKey, boolean win, int k, int d, int a) {
        return match(id, playedAt, myKey, opponentKey, win, k, d, a, 1800, false);
    }

    static String match(String id, long playedAt, int myKey, int opponentKey, boolean win, int k, int d, int a,
                        long durationSeconds, boolean earlySurrender) {
        return """
                {
                  "metadata": { "matchId": "%s", "participants": ["%s", "aliado", "inimigo-top", "inimigo-jg"] },
                  "info": {
                    "gameCreation": %d,
                    "gameDuration": %d,
                    "queueId": 420,
                    "participants": [
                      { "puuid": "aliado", "championId": 266, "teamPosition": "TOP", "teamId": 100, "win": %b,
                        "kills": 1, "deaths": 1, "assists": 1, "gameEndedInEarlySurrender": %b },
                      { "puuid": "%s", "championId": %d, "teamPosition": "JUNGLE", "teamId": 100, "win": %b,
                        "kills": %d, "deaths": %d, "assists": %d, "gameEndedInEarlySurrender": %b },
                      { "puuid": "inimigo-top", "championId": 31, "teamPosition": "TOP", "teamId": 200, "win": %b,
                        "kills": 1, "deaths": 1, "assists": 1, "gameEndedInEarlySurrender": %b },
                      { "puuid": "inimigo-jg", "championId": %d, "teamPosition": "JUNGLE", "teamId": 200, "win": %b,
                        "kills": 1, "deaths": 1, "assists": 1, "gameEndedInEarlySurrender": %b }
                    ]
                  }
                }
                """.formatted(id, MY_PUUID, playedAt, durationSeconds,
                win, earlySurrender,
                MY_PUUID, myKey, win, k, d, a, earlySurrender,
                !win, earlySurrender,
                opponentKey, !win, earlySurrender);
    }
}
