package io.github.matheusfreiresdev.pickdiff.champion;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Converte os JSONs do Data Dragon em objetos do PickDiff.
 *
 * <p>Lemos o JSON como árvore (JsonNode) e escolhemos só os campos que usamos.
 * Os outros (stats, blurb, info...) são ignorados de propósito.
 */
public class ChampionJsonParser {

    private final ObjectMapper mapper = JsonMapper.builder().build();

    /** Lê o champion.json e devolve os campeões em ordem alfabética (pt_BR). */
    public List<Champion> parseChampions(String json) {
        JsonNode data = requireField(readTree(json), "data");

        List<Champion> champions = new ArrayList<>();
        for (JsonNode node : data.values()) {
            champions.add(toChampion(node));
        }
        // Collator ordena como um dicionário em português ("Ácido" junto do "A")
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));
        champions.sort(Comparator.comparing(Champion::name, collator));
        return List.copyOf(champions);
    }

    /** Lê o realms/br.json e devolve a versão dos dados de campeões ("16.24.1"). */
    public String parseRealmChampionVersion(String json) {
        JsonNode versions = requireField(readTree(json), "n");
        return requireField(versions, "champion").asString();
    }

    /** Converte o erro da Jackson (JSON quebrado) no erro do PickDiff. */
    private JsonNode readTree(String json) {
        try {
            return mapper.readTree(json);
        } catch (JacksonException e) {
            throw new DataDragonException("JSON inválido do Data Dragon", e);
        }
    }

    private Champion toChampion(JsonNode node) {
        Set<ChampionClass> classes = EnumSet.noneOf(ChampionClass.class);
        for (JsonNode tag : requireField(node, "tags").values()) {
            ChampionClass.fromRiotTag(tag.asString()).ifPresent(classes::add);
        }
        return new Champion(
                requireField(node, "id").asString(),
                Integer.parseInt(requireField(node, "key").asString()), // vem como texto: "31"
                requireField(node, "name").asString(),
                requireField(node, "title").asString(),
                classes,
                requireField(requireField(node, "image"), "full").asString());
    }

    /** Falha com uma mensagem clara se a Riot mudar o formato do arquivo. */
    private static JsonNode requireField(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            throw new DataDragonException("Campo ausente no JSON do Data Dragon: \"" + field + "\"");
        }
        return value;
    }
}
