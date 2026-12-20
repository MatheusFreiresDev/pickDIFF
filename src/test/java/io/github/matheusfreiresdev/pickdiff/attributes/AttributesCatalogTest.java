package io.github.matheusfreiresdev.pickdiff.attributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AttributesCatalogTest {

    @Test
    @DisplayName("a base embutida carrega e é válida")
    void embeddedLoads() {
        AttributesCatalog catalog = AttributesCatalog.loadEmbedded();
        assertTrue(catalog.size() >= 40);
        ChampionAttributes sejuani = catalog.find("Sejuani").orElseThrow();
        assertEquals(Lane.JUNGLE, sejuani.lanes().getFirst());
    }

    @Test
    @DisplayName("campeão fora da base não é erro: vem vazio")
    void missingIsEmpty() {
        assertTrue(AttributesCatalog.loadEmbedded().find("CampeaoQueNaoExiste").isEmpty());
    }

    @Test
    @DisplayName("recusa nível fora da escala 0–3")
    void rejectsOutOfScale() {
        assertThrows(IllegalArgumentException.class,
                () -> new ChampionAttributes("Vi", List.of(Lane.JUNGLE), DamageType.AD, 4, 1, Scaling.MID));
    }

    @Test
    @DisplayName("recusa campeão sem rota")
    void rejectsNoLane() {
        assertThrows(IllegalArgumentException.class,
                () -> new ChampionAttributes("Vi", List.of(), DamageType.AD, 1, 1, Scaling.MID));
    }
}
