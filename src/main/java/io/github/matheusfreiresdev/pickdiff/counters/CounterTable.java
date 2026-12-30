package io.github.matheusfreiresdev.pickdiff.counters;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.history.LaneDuel;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Quem vence quem em cada rota, contado em partidas reais de elo alto.
 *
 * <p>Cada par é guardado uma vez só, com o campeão de número menor primeiro
 * ("Gragas contra Warwick" e "Warwick contra Gragas" são a mesma linha).
 * Também guarda os ids das partidas já contadas, para nunca contar duas vezes.
 */
public class CounterTable {

    /** Vitórias do campeão {@code first} (o de número menor) no par. */
    record Pair(Lane lane, int first, int second) {
    }

    /** Partidas do par e quantas o campeão de número menor venceu. */
    record Count(int games, int firstWins) {
    }

    /** O confronto visto pelo lado de quem pergunta. */
    public record Duel(int games, int wins) {
        public double winRate() {
            return games == 0 ? 0 : (double) wins / games;
        }
    }

    private final Map<Pair, Count> counts = new HashMap<>();
    private final Set<String> countedMatches = new LinkedHashSet<>();

    public boolean hasCounted(String matchId) {
        return countedMatches.contains(matchId);
    }

    /** Soma os confrontos de uma partida; ignora a partida se ela já foi contada. */
    public void add(String matchId, Iterable<LaneDuel> duels) {
        if (!countedMatches.add(matchId)) {
            return;
        }
        for (LaneDuel duel : duels) {
            if (duel.blueKey() == duel.redKey()) {
                continue; // espelho (só em filas especiais): não diz nada
            }
            boolean blueFirst = duel.blueKey() < duel.redKey();
            Pair pair = new Pair(duel.lane(), Math.min(duel.blueKey(), duel.redKey()),
                    Math.max(duel.blueKey(), duel.redKey()));
            boolean firstWon = blueFirst == duel.blueWon();
            counts.merge(pair, new Count(1, firstWon ? 1 : 0),
                    (a, b) -> new Count(a.games() + b.games(), a.firstWins() + b.firstWins()));
        }
    }

    /** Como {@code myKey} foi contra {@code enemyKey} nessa rota; vazio se nunca se enfrentaram. */
    public Optional<Duel> duel(Lane lane, int myKey, int enemyKey) {
        Count count = counts.get(new Pair(lane, Math.min(myKey, enemyKey), Math.max(myKey, enemyKey)));
        if (count == null) {
            return Optional.empty();
        }
        int myWins = myKey < enemyKey ? count.firstWins() : count.games() - count.firstWins();
        return Optional.of(new Duel(count.games(), myWins));
    }

    public int matches() {
        return countedMatches.size();
    }

    public int duels() {
        return counts.values().stream().mapToInt(Count::games).sum();
    }

    Map<Pair, Count> counts() {
        return Collections.unmodifiableMap(counts);
    }

    Set<String> countedMatches() {
        return Collections.unmodifiableSet(countedMatches);
    }

    /** Usado ao ler o arquivo salvo. */
    void restore(Pair pair, Count count) {
        counts.put(pair, count);
    }

    void restoreMatch(String matchId) {
        countedMatches.add(matchId);
    }
}
