package io.github.matheusfreiresdev.pickdiff.client;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Lê a sessão da seleção de campeões. Campos conferidos no {@code /help} do
 * cliente (tipo TeamBuilderDirect-ChampSelectSession).
 *
 * <p>De propósito, NÃO lê {@code gameName}, {@code tagLine}, {@code puuid} nem
 * {@code summonerId}: a política da Riot proíbe identificar jogadores que o
 * jogo esconde, e o PickDiff não precisa saber quem são.
 */
public class ChampSelectParser {

    /** 0 = ninguém escolheu ainda. */
    static final int NO_CHAMPION = 0;

    private final ObjectMapper mapper = JsonMapper.builder().build();

    public ChampSelectSnapshot parse(String json) {
        JsonNode session = mapper.readTree(json);
        long me = session.path("localPlayerCellId").asLong(-1);

        Optional<Lane> myLane = Optional.empty();
        List<Integer> allies = new ArrayList<>();
        for (JsonNode player : session.path("myTeam").values()) {
            if (player.path("cellId").asLong() == me) {
                myLane = toLane(player.path("assignedPosition").asString(""));
            } else {
                champion(player).ifPresent(allies::add);
            }
        }
        List<Integer> enemies = new ArrayList<>();
        for (JsonNode player : session.path("theirTeam").values()) {
            champion(player).ifPresent(enemies::add);
        }

        // Bans: a lista pronta e as ações de ban já concluídas (conforme a fila,
        // o cliente preenche uma ou outra); o conjunto evita repetir
        Set<Integer> bans = new LinkedHashSet<>();
        JsonNode banLists = session.path("bans");
        for (JsonNode id : banLists.path("myTeamBans").values()) {
            addChampion(bans, id.asInt(NO_CHAMPION));
        }
        for (JsonNode id : banLists.path("theirTeamBans").values()) {
            addChampion(bans, id.asInt(NO_CHAMPION));
        }
        // "actions" é uma lista de turnos, e cada turno uma lista de ações
        for (JsonNode turn : session.path("actions").values()) {
            for (JsonNode action : turn.isArray() ? turn.values() : List.of(turn)) {
                if ("ban".equals(action.path("type").asString("")) && action.path("completed").asBoolean(false)) {
                    addChampion(bans, action.path("championId").asInt(NO_CHAMPION));
                }
            }
        }

        return new ChampSelectSnapshot(session.path("id").asString(""), myLane, allies, enemies, List.copyOf(bans));
    }

    private static Optional<Integer> champion(JsonNode player) {
        int id = player.path("championId").asInt(NO_CHAMPION);
        return id > NO_CHAMPION ? Optional.of(id) : Optional.empty();
    }

    private static void addChampion(Set<Integer> bans, int id) {
        if (id > NO_CHAMPION) {
            bans.add(id);
        }
    }

    /** Posições do cliente ("jungle", "utility"...) → rotas do PickDiff. Vazia em filas sem rota. */
    static Optional<Lane> toLane(String position) {
        return switch (position.toLowerCase()) {
            case "top" -> Optional.of(Lane.TOP);
            case "jungle" -> Optional.of(Lane.JUNGLE);
            case "middle" -> Optional.of(Lane.MID);
            case "bottom" -> Optional.of(Lane.BOTTOM);
            case "utility" -> Optional.of(Lane.SUPPORT);
            default -> Optional.empty();
        };
    }
}
