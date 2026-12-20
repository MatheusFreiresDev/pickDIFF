package io.github.matheusfreiresdev.pickdiff.attributes;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * A base curada de atributos, embutida no app (resources).
 *
 * <p>Ela vem com o app e não da internet: são valores mantidos por nós, revisados
 * a cada patch. Campeão fora da base não é erro: o motor o ignora e avisa.
 */
public class AttributesCatalog {

    private static final String RESOURCE = "champion-attributes.json";

    private final Map<String, ChampionAttributes> byId;
    private final String reviewedPatch;

    /** Público para os testes do motor montarem uma base pequena e controlada. */
    public AttributesCatalog(List<ChampionAttributes> champions, String reviewedPatch) {
        this.byId = new HashMap<>();
        for (ChampionAttributes attributes : champions) {
            if (byId.put(attributes.championId(), attributes) != null) {
                throw new IllegalArgumentException("Campeão repetido na base: " + attributes.championId());
            }
        }
        this.reviewedPatch = reviewedPatch;
    }

    /** Lê a base embutida no app. Um erro aqui é erro de programação: o arquivo vem com o app. */
    public static AttributesCatalog loadEmbedded() {
        try (InputStream in = AttributesCatalog.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Base de atributos não encontrada: " + RESOURCE);
            }
            return parse(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    static AttributesCatalog parse(InputStream in) {
        JsonNode root = new ObjectMapper().readTree(in);
        List<ChampionAttributes> champions = new ArrayList<>();
        for (JsonNode node : root.get("champions").values()) {
            List<Lane> lanes = new ArrayList<>();
            for (JsonNode lane : node.get("lanes").values()) {
                lanes.add(Lane.valueOf(lane.asString()));
            }
            champions.add(new ChampionAttributes(
                    node.get("id").asString(),
                    lanes,
                    DamageType.valueOf(node.get("damage").asString()),
                    node.get("cc").asInt(),
                    node.get("engage").asInt(),
                    Scaling.valueOf(node.get("scaling").asString())));
        }
        return new AttributesCatalog(champions, root.get("reviewedPatch").asString());
    }

    public Optional<ChampionAttributes> find(String championId) {
        return Optional.ofNullable(byId.get(championId));
    }

    public int size() {
        return byId.size();
    }

    public String reviewedPatch() {
        return reviewedPatch;
    }
}
