package io.github.matheusfreiresdev.pickdiff.history;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.history.RiotApiException.Reason;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lê as respostas da Riot API. Usa só campos documentados do account-v1 e do
 * match-v5 ({@code puuid}, {@code championId}, {@code teamPosition}, {@code teamId},
 * {@code win}, {@code kills}, {@code deaths}, {@code assists}...).
 */
public class MatchJsonParser {

    /** Abaixo disso, a partida foi um "remake": não diz nada sobre o campeão. */
    static final long MIN_GAME_SECONDS = 300;

    private final ObjectMapper mapper = JsonMapper.builder().build();

    public String parsePuuid(String accountJson) {
        return required(readTree(accountJson), "puuid").asString();
    }

    public List<String> parseMatchIds(String json) {
        List<String> ids = new ArrayList<>();
        for (JsonNode id : readTree(json).values()) {
            ids.add(id.asString());
        }
        return ids;
    }

    /**
     * A partida vista pelo jogador do PUUID. Vazio quando ela não serve para
     * estatística: remake, partida sem rota definida ou jogador ausente.
     */
    public Optional<PlayerMatch> parseMatch(String json, String puuid) {
        JsonNode root = readTree(json);
        JsonNode info = required(root, "info");
        if (info.path("gameDuration").asLong(0) < MIN_GAME_SECONDS) {
            return Optional.empty();
        }
        JsonNode participants = required(info, "participants");
        JsonNode me = null;
        for (JsonNode participant : participants.values()) {
            if (puuid.equals(participant.path("puuid").asString(""))) {
                me = participant;
            }
        }
        if (me == null || me.path("gameEndedInEarlySurrender").asBoolean(false)) {
            return Optional.empty();
        }
        Optional<Lane> lane = toLane(me.path("teamPosition").asString(""));
        if (lane.isEmpty()) {
            return Optional.empty(); // sem rota (fila sem posições): não dá para falar em matchup
        }

        // Oponente: quem estava no outro time, na mesma posição
        int opponentKey = PlayerMatch.NO_OPPONENT;
        for (JsonNode participant : participants.values()) {
            if (participant.path("teamId").asInt() != me.path("teamId").asInt()
                    && participant.path("teamPosition").asString("").equals(me.path("teamPosition").asString())) {
                opponentKey = participant.path("championId").asInt(PlayerMatch.NO_OPPONENT);
            }
        }

        return Optional.of(new PlayerMatch(
                required(required(root, "metadata"), "matchId").asString(),
                info.path("gameCreation").asLong(0),
                required(me, "championId").asInt(),
                lane.get(),
                required(me, "win").asBoolean(),
                me.path("kills").asInt(0),
                me.path("deaths").asInt(0),
                me.path("assists").asInt(0),
                opponentKey));
    }

    /** PUUIDs dos jogadores de uma liga (league-v4). */
    public List<String> parseLeaguePuuids(String json) {
        List<String> puuids = new ArrayList<>();
        for (JsonNode entry : required(readTree(json), "entries").values()) {
            String puuid = entry.path("puuid").asString("");
            if (!puuid.isEmpty()) {
                puuids.add(puuid);
            }
        }
        return puuids;
    }

    /**
     * Os confrontos de rota de uma partida: em cada posição, o campeão do time
     * azul (100) contra o do vermelho (200). Vazio para remake e rendição
     * antecipada, que não dizem nada sobre o confronto.
     */
    public List<LaneDuel> parseLaneDuels(String json) {
        JsonNode info = required(readTree(json), "info");
        if (info.path("gameDuration").asLong(0) < MIN_GAME_SECONDS) {
            return List.of();
        }
        JsonNode blue = null;
        List<LaneDuel> duels = new ArrayList<>();
        JsonNode participants = required(info, "participants");
        for (JsonNode participant : participants.values()) {
            if (participant.path("gameEndedInEarlySurrender").asBoolean(false)) {
                return List.of();
            }
        }
        for (JsonNode a : participants.values()) {
            if (a.path("teamId").asInt() != 100) {
                continue;
            }
            Optional<Lane> lane = toLane(a.path("teamPosition").asString(""));
            if (lane.isEmpty()) {
                continue;
            }
            for (JsonNode b : participants.values()) {
                if (b.path("teamId").asInt() == 200
                        && b.path("teamPosition").asString("").equals(a.path("teamPosition").asString())) {
                    duels.add(new LaneDuel(lane.get(), a.path("championId").asInt(), b.path("championId").asInt(),
                            a.path("win").asBoolean()));
                }
            }
        }
        return duels;
    }

    /** Nomes de posição do match-v5 → rotas do PickDiff. */
    static Optional<Lane> toLane(String teamPosition) {
        return switch (teamPosition) {
            case "TOP" -> Optional.of(Lane.TOP);
            case "JUNGLE" -> Optional.of(Lane.JUNGLE);
            case "MIDDLE" -> Optional.of(Lane.MID);
            case "BOTTOM" -> Optional.of(Lane.BOTTOM);
            case "UTILITY" -> Optional.of(Lane.SUPPORT);
            default -> Optional.empty();
        };
    }

    private JsonNode readTree(String json) {
        try {
            return mapper.readTree(json);
        } catch (JacksonException e) {
            throw new RiotApiException(Reason.UNEXPECTED_FORMAT, "JSON inválido da Riot API", e);
        }
    }

    private static JsonNode required(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new RiotApiException(Reason.UNEXPECTED_FORMAT, "Campo ausente na resposta da Riot API: \"" + field + "\"");
        }
        return value;
    }
}
