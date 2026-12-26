package io.github.matheusfreiresdev.pickdiff.client;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.List;
import java.util.Optional;

/**
 * O que o PickDiff usa da seleção de campeões, com os campeões pelo número
 * ({@code championId}). Nada sobre quem são os outros jogadores.
 *
 * @param sessionId identifica a seleção: muda a cada partida
 * @param myLane    sua rota, quando a fila define rotas
 * @param allies    campeões já escolhidos pelo seu time, sem você
 * @param enemies   campeões já escolhidos pelo time inimigo
 * @param bans      campeões banidos pelos dois times
 */
public record ChampSelectSnapshot(String sessionId, Optional<Lane> myLane,
                                  List<Integer> allies, List<Integer> enemies, List<Integer> bans) {

    public ChampSelectSnapshot {
        allies = List.copyOf(allies);
        enemies = List.copyOf(enemies);
        bans = List.copyOf(bans);
    }
}
