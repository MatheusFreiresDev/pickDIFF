package io.github.matheusfreiresdev.pickdiff.analysis;

import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.attributes.ChampionAttributes;
import io.github.matheusfreiresdev.pickdiff.attributes.Scaling;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Perfil de composição de um time (H5): dano, controle, iniciação e escalamento.
 *
 * @param withData       quantos campeões tinham atributos curados
 * @param missing        ids sem atributos (ignorados no cálculo)
 * @param physicalShare  fração do dano que é física, de 0 a 1 (só faz sentido se withData > 0)
 * @param totalCc        soma do controle de grupo (0 a 3 por campeão)
 * @param maxEngage      a melhor iniciação do time (0 a 3)
 */
public record TeamProfile(int withData, List<String> missing, double physicalShare,
                          int totalCc, int maxEngage, Map<Scaling, Integer> scaling) {

    public TeamProfile {
        missing = List.copyOf(missing);
        scaling = Map.copyOf(scaling);
    }

    public static TeamProfile of(List<String> championIds, AttributesCatalog attributes) {
        List<String> missing = new ArrayList<>();
        Map<Scaling, Integer> scaling = new EnumMap<>(Scaling.class);
        for (Scaling phase : Scaling.values()) {
            scaling.put(phase, 0);
        }
        int withData = 0;
        double physical = 0;
        int totalCc = 0;
        int maxEngage = 0;

        for (String id : championIds) {
            var found = attributes.find(id);
            if (found.isEmpty()) {
                missing.add(id);
                continue;
            }
            ChampionAttributes champion = found.get();
            withData++;
            physical += champion.damage().physicalShare();
            totalCc += champion.cc();
            maxEngage = Math.max(maxEngage, champion.engage());
            scaling.merge(champion.scaling(), 1, Integer::sum);
        }
        double share = withData == 0 ? 0.5 : physical / withData;
        return new TeamProfile(withData, missing, share, totalCc, maxEngage, scaling);
    }

    /** Percentual de dano físico arredondado, para a tela ("AD 60 · AP 40"). */
    public int physicalPercent() {
        return (int) Math.round(physicalShare * 100);
    }
}
