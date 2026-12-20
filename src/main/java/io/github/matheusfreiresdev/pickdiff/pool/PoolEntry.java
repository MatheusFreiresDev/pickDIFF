package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.Objects;
import java.util.Optional;

/**
 * Um campeão da pool do jogador.
 *
 * <p>O construtor valida as regras: não existe um PoolEntry inválido. Quem
 * recebe um PoolEntry não precisa conferir nada de novo.
 *
 * @param championId    id estável do Data Dragon ("Chogath"), nunca o nome de exibição
 * @param mainLane      rota principal (obrigatória)
 * @param secondaryLane rota secundária (opcional, diferente da principal)
 * @param mastery       nível de domínio
 */
public record PoolEntry(String championId, Lane mainLane, Optional<Lane> secondaryLane, Mastery mastery) {

    public PoolEntry {
        Objects.requireNonNull(championId, "championId");
        Objects.requireNonNull(mainLane, "mainLane");
        Objects.requireNonNull(secondaryLane, "secondaryLane (use Optional.empty())");
        Objects.requireNonNull(mastery, "mastery");
        if (championId.isBlank()) {
            throw new IllegalArgumentException("championId vazio");
        }
        if (secondaryLane.filter(mainLane::equals).isPresent()) {
            throw new IllegalArgumentException("A rota secundária precisa ser diferente da principal");
        }
    }

    /** Atalho para campeões sem rota secundária. */
    public static PoolEntry of(String championId, Lane mainLane, Mastery mastery) {
        return new PoolEntry(championId, mainLane, Optional.empty(), mastery);
    }
}
