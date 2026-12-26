package io.github.matheusfreiresdev.pickdiff.champion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChampionCatalogTest {

    private static final Champion BARD = new Champion("Bard", 432, "Bardo", "o Protetor Andarilho",
            Set.of(ChampionClass.SUPPORT), "Bard.png");
    private static final ChampionCatalog CATALOG = new ChampionCatalog("16.24.1", List.of(BARD), false);

    @Test
    @DisplayName("acha pelo id estável")
    void findsById() {
        assertEquals(BARD, CATALOG.find("Bard").orElseThrow());
    }

    @Test
    @DisplayName("não acha pelo nome de exibição")
    void doesNotFindByDisplayName() {
        assertTrue(CATALOG.find("Bardo").isEmpty());
    }

    @Test
    @DisplayName("acha o campeão pelo número usado nas partidas")
    void findsByKey() {
        assertEquals(BARD, CATALOG.findByKey(432).orElseThrow());
        assertTrue(CATALOG.findByKey(9999).isEmpty());
    }
}
