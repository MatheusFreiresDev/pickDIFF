package io.github.matheusfreiresdev.pickdiff.history;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;

/**
 * Um confronto de rota numa partida: o campeão do time azul contra o do
 * vermelho na mesma posição, e se o azul venceu. Os campeões vêm pelo número
 * (championId do match-v5).
 */
public record LaneDuel(Lane lane, int blueKey, int redKey, boolean blueWon) {
}
