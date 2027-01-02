package io.github.matheusfreiresdev.pickdiff.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.analysis.LaneDeducer.Assignment;
import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.attributes.ChampionAttributes;
import io.github.matheusfreiresdev.pickdiff.attributes.DamageType;
import io.github.matheusfreiresdev.pickdiff.attributes.Scaling;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LaneDeducerTest {

    private static ChampionAttributes lanes(String id, Lane... lanes) {
        return new ChampionAttributes(id, List.of(lanes), DamageType.AD, 1, 1, Scaling.MID);
    }

    // O exemplo do print da Etapa 01: Nocturne, Xayah, Morgana e Azir
    private final LaneDeducer deducer = new LaneDeducer(new AttributesCatalog(List.of(
            lanes("Nocturne", Lane.JUNGLE, Lane.MID, Lane.TOP),
            lanes("Xayah", Lane.BOTTOM),
            lanes("Morgana", Lane.SUPPORT, Lane.MID, Lane.JUNGLE),
            lanes("Azir", Lane.MID),
            lanes("Syndra", Lane.MID, Lane.SUPPORT),
            lanes("Orianna", Lane.MID, Lane.BOTTOM)), "teste"));

    @Test
    @DisplayName("4 inimigos com rotas principais diferentes recebem essas 4 rotas, sem incerteza")
    void distinctMainLanes() {
        Map<String, Assignment> result = deducer.deduce(List.of("Nocturne", "Xayah", "Morgana", "Azir"), Map.of());

        assertEquals(Lane.JUNGLE, result.get("Nocturne").lane());
        assertEquals(Lane.BOTTOM, result.get("Xayah").lane());
        assertEquals(Lane.SUPPORT, result.get("Morgana").lane());
        assertEquals(Lane.MID, result.get("Azir").lane());
        assertTrue(result.values().stream().noneMatch(Assignment::uncertain));
    }

    @Test
    @DisplayName("uma rota corrigida pelo jogador nunca muda, e o resto é redistribuído")
    void fixedLaneIsKept() {
        // Azir corrigido para Suporte: a Morgana perde a rota principal e vai para outra
        Map<String, Assignment> result = deducer.deduce(List.of("Morgana", "Azir"), Map.of("Azir", Lane.SUPPORT));

        assertEquals(Lane.SUPPORT, result.get("Azir").lane());
        assertTrue(result.get("Azir").fixed());
        // Meio e Caçador são alternativas dela, com o mesmo peso: empate real, então "incerta"
        assertTrue(List.of(Lane.MID, Lane.JUNGLE).contains(result.get("Morgana").lane()));
        assertTrue(result.get("Morgana").uncertain());
        assertFalse(result.get("Morgana").fixed());
    }

    @Test
    @DisplayName("dois inimigos com a mesma rota principal geram rota incerta")
    void sameMainLaneIsUncertain() {
        // Syndra e Orianna são Meio; uma vai para a alternativa, e as duas opções empatam
        Map<String, Assignment> result = deducer.deduce(List.of("Syndra", "Orianna"), Map.of());

        assertTrue(result.get("Syndra").uncertain());
        assertTrue(result.get("Orianna").uncertain());
        assertEquals(1, result.values().stream().filter(a -> a.lane() == Lane.MID).count());
    }

    @Test
    @DisplayName("inimigo fora da base recebe uma rota que sobrou e aparece como incerto")
    void unknownChampionIsUncertain() {
        Map<String, Assignment> result = deducer.deduce(List.of("Xayah", "CampeaoNovo"), Map.of());

        assertEquals(Lane.BOTTOM, result.get("Xayah").lane());
        assertTrue(result.get("CampeaoNovo").uncertain());
        assertTrue(result.get("CampeaoNovo").lane() != Lane.BOTTOM);
    }

    @Test
    @DisplayName("draft sem inimigos não gera erro")
    void noEnemies() {
        assertTrue(deducer.deduce(List.of(), Map.of()).isEmpty());
    }

    @Test
    @DisplayName("acha o provável oponente da sua rota")
    void findsOpponent() {
        Map<String, Assignment> result = deducer.deduce(List.of("Xayah", "Nocturne"), Map.of());

        assertEquals(Optional.of("Nocturne"), LaneDeducer.opponent(result, Lane.JUNGLE));
        assertEquals(Optional.empty(), LaneDeducer.opponent(result, Lane.TOP));
    }
}
