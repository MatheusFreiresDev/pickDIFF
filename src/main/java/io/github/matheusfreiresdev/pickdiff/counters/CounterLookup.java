package io.github.matheusfreiresdev.pickdiff.counters;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.Optional;

/**
 * Pergunta "como X foi contra Y nesta rota?", pelo id do campeão. Separada do
 * CounterService para o motor de análise não depender de JavaFX.
 */
@FunctionalInterface
public interface CounterLookup {

    CounterLookup NONE = (lane, myId, enemyId) -> Optional.empty();

    Optional<CounterTable.Duel> duel(Lane lane, String myId, String enemyId);
}
