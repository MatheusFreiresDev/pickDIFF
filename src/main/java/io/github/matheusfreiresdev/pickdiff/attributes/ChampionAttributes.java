package io.github.matheusfreiresdev.pickdiff.attributes;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.List;
import java.util.Objects;

/**
 * Atributos curados de um campeão: o que o Data Dragon não informa
 * (docs/pesquisa-riot.md) e o motor de análise precisa.
 *
 * @param lanes   rotas em que costuma ser jogado; a primeira é a principal
 * @param cc      controle de grupo, de 0 (nenhum) a 3 (muito)
 * @param engage  capacidade de iniciar lutas, de 0 a 3
 */
public record ChampionAttributes(String championId, List<Lane> lanes, DamageType damage,
                                 int cc, int engage, Scaling scaling) {

    public static final int MAX_LEVEL = 3;

    public ChampionAttributes {
        Objects.requireNonNull(championId, "championId");
        Objects.requireNonNull(damage, "damage");
        Objects.requireNonNull(scaling, "scaling");
        lanes = List.copyOf(lanes);
        if (lanes.isEmpty()) {
            throw new IllegalArgumentException(championId + ": precisa de pelo menos uma rota");
        }
        requireLevel(championId, "cc", cc);
        requireLevel(championId, "engage", engage);
    }

    private static void requireLevel(String id, String field, int value) {
        if (value < 0 || value > MAX_LEVEL) {
            throw new IllegalArgumentException(id + ": " + field + " fora da escala 0–3: " + value);
        }
    }
}
