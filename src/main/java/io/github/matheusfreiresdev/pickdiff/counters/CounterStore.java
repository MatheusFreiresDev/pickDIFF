package io.github.matheusfreiresdev.pickdiff.counters;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.storage.AtomicFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

/**
 * Grava a tabela de counters em {@code counters.json}. Como ela pode ser
 * coletada de novo da Riot, um arquivo ilegível vira uma tabela vazia.
 */
public class CounterStore {

    static final int FORMAT = 1;

    private final Path file;
    private final ObjectMapper mapper = JsonMapper.builder().build();

    public CounterStore(Path file) {
        this.file = file;
    }

    public CounterTable load() {
        CounterTable table = new CounterTable();
        if (!Files.exists(file)) {
            return table;
        }
        try {
            JsonNode root = mapper.readTree(Files.readString(file, StandardCharsets.UTF_8));
            if (root.path("format").asInt() != FORMAT) {
                return new CounterTable();
            }
            for (JsonNode id : root.path("matches").values()) {
                table.restoreMatch(id.asString());
            }
            for (JsonNode node : root.path("duels").values()) {
                table.restore(new CounterTable.Pair(Lane.valueOf(node.path("lane").asString()),
                                node.path("a").asInt(), node.path("b").asInt()),
                        new CounterTable.Count(node.path("games").asInt(), node.path("winsA").asInt()));
            }
            return table;
        } catch (IOException | JacksonException | IllegalArgumentException e) {
            return new CounterTable();
        }
    }

    public void save(CounterTable table) {
        ObjectNode root = mapper.createObjectNode();
        root.put("format", FORMAT);
        ArrayNode matches = root.putArray("matches");
        table.countedMatches().forEach(matches::add);
        ArrayNode duels = root.putArray("duels");
        for (Map.Entry<CounterTable.Pair, CounterTable.Count> entry : table.counts().entrySet()) {
            ObjectNode node = duels.addObject();
            node.put("lane", entry.getKey().lane().name());
            node.put("a", entry.getKey().first());
            node.put("b", entry.getKey().second());
            node.put("games", entry.getValue().games());
            node.put("winsA", entry.getValue().firstWins());
        }
        try {
            AtomicFiles.write(file, mapper.writeValueAsString(root).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível salvar os counters", e);
        }
    }
}
