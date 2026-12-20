package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.storage.AtomicFiles;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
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
 * Lê e grava a pool em {@code pool.json}.
 *
 * <p>A pool é trabalho do usuário, então nunca é apagada: se o arquivo estiver
 * ilegível, ele é renomeado e guardado, e o app começa com a pool vazia.
 *
 * <p>Formato (versão 1):
 * <pre>
 * {
 *   "format" : 1,
 *   "champions" : [ {
 *     "id" : "Sejuani", "mainLane" : "JUNGLE", "secondaryLane" : "TOP", "mastery" : "MAIN"
 *   } ]
 * }
 * </pre>
 * Rotas e domínio são gravados pelo nome da constante (JUNGLE), e não pelo
 * texto da tela ("Caçador"): o texto pode mudar, o nome da constante não.
 */
public class PoolStore {

    /** Sobe quando a estrutura do arquivo mudar; versões antigas serão convertidas. */
    static final int FORMAT = 1;

    private static final DateTimeFormatter BACKUP_SUFFIX = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH-mm-ss");

    private final Path file;
    private final ObjectMapper mapper = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT).build();

    public PoolStore(Path file) {
        this.file = file;
    }

    /** Lê a pool do disco. Nunca falha: no pior caso, devolve a pool vazia e o backup. */
    public LoadResult load() {
        if (!Files.exists(file)) {
            return new LoadResult(new Pool(), Optional.empty()); // primeira execução
        }
        try {
            return new LoadResult(parse(Files.readString(file, StandardCharsets.UTF_8)), Optional.empty());
        } catch (IOException | JacksonException | IllegalArgumentException e) {
            // Qualquer problema no conteúdo: guarda o arquivo e começa do zero
            return new LoadResult(new Pool(), Optional.of(backUpUnreadableFile()));
        }
    }

    public void save(Pool pool) {
        ObjectNode root = mapper.createObjectNode();
        root.put("format", FORMAT);
        ArrayNode champions = root.putArray("champions");
        for (PoolEntry entry : pool.entries()) {
            ObjectNode node = champions.addObject();
            node.put("id", entry.championId());
            node.put("mainLane", entry.mainLane().name());
            entry.secondaryLane().ifPresent(lane -> node.put("secondaryLane", lane.name()));
            node.put("mastery", entry.mastery().name());
        }
        try {
            AtomicFiles.write(file, mapper.writeValueAsString(root).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("Não foi possível salvar a pool em " + file, e);
        }
    }

    private Pool parse(String json) {
        JsonNode root = mapper.readTree(json);
        int format = root.path("format").asInt(-1);
        if (format != FORMAT) {
            throw new IllegalArgumentException("Formato de pool desconhecido: " + format);
        }
        List<PoolEntry> entries = new ArrayList<>();
        for (JsonNode node : required(root, "champions").values()) {
            JsonNode secondary = node.get("secondaryLane");
            entries.add(new PoolEntry(
                    required(node, "id").asString(),
                    Lane.valueOf(required(node, "mainLane").asString()), // valueOf: nome inválido → exceção
                    secondary == null ? Optional.empty() : Optional.of(Lane.valueOf(secondary.asString())),
                    Mastery.valueOf(required(node, "mastery").asString())));
        }
        return new Pool(entries); // campeão repetido no arquivo → exceção da própria Pool
    }

    private static JsonNode required(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new IllegalArgumentException("Campo ausente: " + field);
        }
        return value;
    }

    /** Renomeia o arquivo ruim para pool.json.ilegivel-2026-12-20T15-30-00. */
    private Path backUpUnreadableFile() {
        Path backup = file.resolveSibling(file.getFileName() + ".ilegivel-" + LocalDateTime.now().format(BACKUP_SUFFIX));
        try {
            Files.move(file, backup);
            return backup;
        } catch (IOException e) {
            // Não conseguiu renomear: melhor parar do que arriscar sobrescrever a pool depois
            throw new UncheckedIOException("A pool está ilegível e não foi possível guardar uma cópia: " + file, e);
        }
    }

    /**
     * Resultado da leitura.
     *
     * @param pool   a pool lida (vazia se o arquivo não existia ou estava ilegível)
     * @param backup onde o arquivo ilegível foi guardado, para avisar o usuário
     */
    public record LoadResult(Pool pool, Optional<Path> backup) {
    }
}
