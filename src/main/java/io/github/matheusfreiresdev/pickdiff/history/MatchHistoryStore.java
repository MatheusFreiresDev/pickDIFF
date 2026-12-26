package io.github.matheusfreiresdev.pickdiff.history;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.storage.AtomicFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Lê e grava o histórico em {@code matches.json}.
 *
 * <p>Diferente da pool, o histórico pode ser baixado de novo da Riot: se o
 * arquivo estiver ilegível, ele é simplesmente ignorado e refeito na próxima
 * atualização.
 */
public class MatchHistoryStore {

    static final int FORMAT = 1;

    private final Path file;
    private final ObjectMapper mapper = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    public MatchHistoryStore(Path file) {
        this.file = file;
    }

    public Optional<MatchHistory> load() {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(parse(Files.readString(file, StandardCharsets.UTF_8)));
        } catch (IOException | JacksonException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public void save(MatchHistory history) {
        ObjectNode root = mapper.createObjectNode();
        root.put("format", FORMAT);
        root.put("riotId", history.riotId());
        root.put("puuid", history.puuid());
        ArrayNode matches = root.putArray("matches");
        for (PlayerMatch match : history.matches()) {
            ObjectNode node = matches.addObject();
            node.put("id", match.matchId());
            node.put("playedAt", match.playedAt());
            node.put("champion", match.championKey());
            node.put("lane", match.lane().name());
            node.put("win", match.win());
            node.put("kills", match.kills());
            node.put("deaths", match.deaths());
            node.put("assists", match.assists());
            node.put("opponent", match.opponentKey());
        }
        try {
            AtomicFiles.write(file, mapper.writeValueAsString(root).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível salvar as partidas em " + file, e);
        }
    }

    private MatchHistory parse(String json) {
        JsonNode root = mapper.readTree(json);
        if (root.path("format").asInt(-1) != FORMAT) {
            throw new IllegalArgumentException("Formato de histórico desconhecido");
        }
        List<PlayerMatch> matches = new ArrayList<>();
        for (JsonNode node : required(root, "matches").values()) {
            matches.add(new PlayerMatch(
                    required(node, "id").asString(),
                    required(node, "playedAt").asLong(),
                    required(node, "champion").asInt(),
                    Lane.valueOf(required(node, "lane").asString()),
                    required(node, "win").asBoolean(),
                    required(node, "kills").asInt(),
                    required(node, "deaths").asInt(),
                    required(node, "assists").asInt(),
                    required(node, "opponent").asInt()));
        }
        return new MatchHistory(required(root, "riotId").asString(), required(root, "puuid").asString(), matches);
    }

    private static JsonNode required(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new IllegalArgumentException("Campo ausente: " + field);
        }
        return value;
    }
}
