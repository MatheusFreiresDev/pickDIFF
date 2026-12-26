package io.github.matheusfreiresdev.pickdiff.champion;

import java.util.List;
import java.util.Optional;

/**
 * Catálogo de campeões pronto para uso.
 *
 * @param version   versão dos dados ("16.24.1")
 * @param champions campeões em ordem alfabética
 * @param offline   true se veio do cache porque não havia conexão
 */
public record ChampionCatalog(String version, List<Champion> champions, boolean offline) {

    public ChampionCatalog {
        champions = List.copyOf(champions);
    }

    /** Campeão pelo id estável ("Chogath"). Vazio se o catálogo não o conhece. */
    public Optional<Champion> find(String championId) {
        // Busca linear: com ~170 campeões e uma pool pequena, um mapa não faria diferença
        return champions.stream().filter(champion -> champion.id().equals(championId)).findFirst();
    }

    /** Campeão pelo número que as partidas usam ({@code championId} = 31). */
    public Optional<Champion> findByKey(int key) {
        return champions.stream().filter(champion -> champion.key() == key).findFirst();
    }
}
