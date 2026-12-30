package io.github.matheusfreiresdev.pickdiff.history;

/**
 * De onde vêm os dados da Riot API. O app usa o {@link RiotApiClient}; os
 * testes usam uma versão falsa, para não depender da internet nem da chave.
 * É o mesmo padrão do DataDragonSource.
 */
public interface RiotSource {

    /** JSON da conta (account-v1), com o PUUID. */
    String accountByRiotId(RiotId riotId);

    /** JSON com os ids das últimas partidas ranqueadas (match-v5), da mais nova para a mais antiga. */
    String rankedMatchIds(String puuid, int count);

    /** JSON de uma partida (match-v5). */
    String match(String matchId);

    /** JSON da liga Challenger da ranqueada solo/duo do BR (league-v4), com o PUUID de cada jogador. */
    String challengerLeague();
}
