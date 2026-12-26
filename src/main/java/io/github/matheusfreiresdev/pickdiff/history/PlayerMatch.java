package io.github.matheusfreiresdev.pickdiff.history;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;

/**
 * Uma partida do ponto de vista do jogador: só o que as estatísticas usam.
 * Campeões guardados pelo número ({@code championId}), como a Riot manda;
 * a conversão para o id do Data Dragon é feita na hora de calcular.
 *
 * @param opponentKey campeão do inimigo na mesma rota; {@link #NO_OPPONENT} se não houver
 */
public record PlayerMatch(String matchId, long playedAt, int championKey, Lane lane, boolean win,
                          int kills, int deaths, int assists, int opponentKey) {

    public static final int NO_OPPONENT = 0;

    public boolean hasOpponent() {
        return opponentKey != NO_OPPONENT;
    }
}
