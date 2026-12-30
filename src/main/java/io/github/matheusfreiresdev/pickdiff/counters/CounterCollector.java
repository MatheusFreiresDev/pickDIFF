package io.github.matheusfreiresdev.pickdiff.counters;

import io.github.matheusfreiresdev.pickdiff.history.MatchJsonParser;
import io.github.matheusfreiresdev.pickdiff.history.RiotSource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Coleta confrontos de rota em partidas de jogadores Challenger do BR.
 *
 * <p>Caminho: liga Challenger (league-v4) → últimas partidas ranqueadas de
 * cada jogador (match-v5, só ids) → cada partida ainda não contada (match-v5).
 *
 * <p>Ritmo: a chave pessoal permite 100 chamadas a cada 2 minutos, ou seja,
 * uma a cada 1,2 s. O coletor espera {@code pauseMs} entre as chamadas para
 * nunca bater nesse limite; o RiotApiClient ainda trata um 429 se acontecer.
 */
public class CounterCollector {

    /** Partidas buscadas por jogador: as mais recentes, para refletir o patch atual. */
    static final int MATCHES_PER_PLAYER = 10;
    static final long DEFAULT_PAUSE_MS = 1250;

    private final RiotSource riot;
    private final MatchJsonParser parser = new MatchJsonParser();
    private final long pauseMs;

    public CounterCollector(RiotSource riot) {
        this(riot, DEFAULT_PAUSE_MS);
    }

    CounterCollector(RiotSource riot, long pauseMs) {
        this.riot = riot;
        this.pauseMs = pauseMs;
    }

    /**
     * Soma até {@code maxNewMatches} partidas novas na tabela.
     *
     * @param afterEachMatch chamado depois de cada partida contada (progresso e gravação)
     * @param cancelled      verdadeiro quando o jogador pediu para parar
     * @return quantas partidas novas foram contadas
     */
    public int collect(CounterTable table, int maxNewMatches, Consumer<CounterTable> afterEachMatch,
                       BooleanSupplier cancelled) throws InterruptedException {
        List<String> players = new ArrayList<>(parser.parseLeaguePuuids(riot.challengerLeague()));
        // Ordem aleatória: cada coleta começa por jogadores diferentes, e a tabela fica variada
        Collections.shuffle(players);
        int added = 0;
        for (String puuid : players) {
            if (added >= maxNewMatches || cancelled.getAsBoolean()) {
                break;
            }
            pause();
            for (String matchId : parser.parseMatchIds(riot.rankedMatchIds(puuid, MATCHES_PER_PLAYER))) {
                if (added >= maxNewMatches || cancelled.getAsBoolean()) {
                    break;
                }
                if (table.hasCounted(matchId)) {
                    continue; // dez jogadores Challenger podem estar na mesma partida
                }
                pause();
                table.add(matchId, parser.parseLaneDuels(riot.match(matchId)));
                added++;
                afterEachMatch.accept(table);
            }
        }
        return added;
    }

    private void pause() throws InterruptedException {
        if (pauseMs > 0) {
            Thread.sleep(pauseMs);
        }
    }
}
