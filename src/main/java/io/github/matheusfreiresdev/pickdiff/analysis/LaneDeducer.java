package io.github.matheusfreiresdev.pickdiff.analysis;

import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.attributes.ChampionAttributes;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Deduz a rota de cada inimigo (mvp.md, H4b). O cliente não mostra a rota dos
 * inimigos, mas cada campeão costuma ir para poucas rotas.
 *
 * <p>Força bruta: testa todas as formas de pôr os inimigos nas rotas livres
 * (no máximo 5! = 120) e fica com a de maior soma de pesos. Com tão poucos
 * casos, é rápido e muito mais fácil de entender e testar que um algoritmo
 * de atribuição "esperto".
 */
public final class LaneDeducer {

    static final int MAIN_LANE_WEIGHT = 3;
    static final int ALTERNATIVE_LANE_WEIGHT = 1;
    /** Distribuições até esta distância da melhor também são plausíveis: geram "incerta". */
    static final int UNCERTAINTY_MARGIN = 1;

    /** A rota de um inimigo e o quanto confiamos nela. */
    public record Assignment(Lane lane, boolean uncertain, boolean fixed) {
    }

    private final AttributesCatalog attributes;

    public LaneDeducer(AttributesCatalog attributes) {
        this.attributes = attributes;
    }

    /**
     * @param enemies os inimigos escolhidos, na ordem dos slots
     * @param fixed   rotas corrigidas pelo jogador: nunca mudam
     * @return a rota de cada inimigo, na mesma ordem de {@code enemies}
     */
    public Map<String, Assignment> deduce(List<String> enemies, Map<String, Lane> fixed) {
        Set<Lane> freeLanes = EnumSet.allOf(Lane.class);
        List<String> free = new ArrayList<>();
        for (String id : enemies) {
            Lane lane = fixed.get(id);
            if (lane != null) {
                freeLanes.remove(lane);
            } else {
                free.add(id);
            }
        }

        // Todas as distribuições possíveis dos inimigos livres nas rotas livres
        List<Lane[]> options = new ArrayList<>();
        permute(free.size(), List.copyOf(freeLanes), new Lane[free.size()], new HashSet<>(), options);
        Lane[] best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Lane[] option : options) {
            int score = score(free, option);
            if (score > bestScore) { // ">" mantém a primeira em caso de empate: resultado estável
                bestScore = score;
                best = option;
            }
        }

        // Um inimigo é "incerto" se alguma distribuição quase tão boa o põe em outra rota
        Set<String> uncertain = new HashSet<>();
        for (Lane[] option : options) {
            if (score(free, option) >= bestScore - UNCERTAINTY_MARGIN) {
                for (int i = 0; i < free.size(); i++) {
                    if (option[i] != best[i]) {
                        uncertain.add(free.get(i));
                    }
                }
            }
        }

        Map<String, Assignment> result = new LinkedHashMap<>();
        for (String id : enemies) {
            Lane lane = fixed.get(id);
            if (lane != null) {
                result.put(id, new Assignment(lane, false, true));
                continue;
            }
            int index = free.indexOf(id);
            if (best == null || best[index] == null) {
                continue; // sem rota livre sobrando (não acontece com até 5 inimigos)
            }
            boolean noData = attributes.find(id).isEmpty(); // recebe a rota que sobrar
            result.put(id, new Assignment(best[index], noData || uncertain.contains(id), false));
        }
        return result;
    }

    /** O inimigo que provavelmente vai para a sua rota. */
    public static Optional<String> opponent(Map<String, Assignment> assignments, Lane myLane) {
        return assignments.entrySet().stream()
                .filter(entry -> entry.getValue().lane() == myLane)
                .map(Map.Entry::getKey)
                .findFirst();
    }

    private int score(List<String> free, Lane[] option) {
        int total = 0;
        for (int i = 0; i < free.size(); i++) {
            total += weight(free.get(i), option[i]);
        }
        return total;
    }

    int weight(String championId, Lane lane) {
        Optional<ChampionAttributes> champion = attributes.find(championId);
        if (champion.isEmpty() || lane == null) {
            return 0;
        }
        List<Lane> lanes = champion.get().lanes();
        if (lanes.getFirst() == lane) {
            return MAIN_LANE_WEIGHT;
        }
        return lanes.contains(lane) ? ALTERNATIVE_LANE_WEIGHT : 0;
    }

    /** Gera, por recursão, todas as formas de escolher uma rota diferente para cada posição. */
    private static void permute(int size, List<Lane> lanes, Lane[] current, Set<Lane> used, List<Lane[]> out) {
        int position = used.size();
        if (position == size || position == lanes.size()) {
            out.add(current.clone()); // se faltarem rotas, as posições restantes ficam null
            return;
        }
        for (Lane lane : lanes) {
            if (used.add(lane)) {
                current[position] = lane;
                permute(size, lanes, current, used, out);
                used.remove(lane);
                current[position] = null;
            }
        }
    }
}
