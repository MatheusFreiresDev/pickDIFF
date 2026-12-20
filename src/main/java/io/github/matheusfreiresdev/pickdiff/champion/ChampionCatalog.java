package io.github.matheusfreiresdev.pickdiff.champion;

import java.util.List;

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
}
