package io.github.matheusfreiresdev.pickdiff.champion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ChampionSearchTest {

    private static final Champion CHOGATH = champion("Chogath", "Cho'Gath", ChampionClass.TANK, ChampionClass.MAGE);
    private static final Champion DR_MUNDO = champion("DrMundo", "Dr. Mundo", ChampionClass.TANK);
    private static final Champion BARD = champion("Bard", "Bardo", ChampionClass.SUPPORT);
    private static final Champion NOCTURNE = champion("Nocturne", "Nocturne", ChampionClass.FIGHTER, ChampionClass.ASSASSIN);
    private static final List<Champion> ALL = List.of(CHOGATH, DR_MUNDO, BARD, NOCTURNE);

    @Test
    @DisplayName("ignora apóstrofo e maiúsculas")
    void ignoresApostropheAndCase() {
        assertTrue(ChampionSearch.byText("CHOGATH").test(CHOGATH));
    }

    @Test
    @DisplayName("ignora ponto e espaço")
    void ignoresDotAndSpace() {
        assertTrue(ChampionSearch.byText("drmundo").test(DR_MUNDO));
        assertTrue(ChampionSearch.byText("dr mundo").test(DR_MUNDO));
    }

    @Test
    @DisplayName("ignora acentos")
    void ignoresAccents() {
        assertEquals("mumia", ChampionSearch.normalize("Múmia"));
    }

    @Test
    @DisplayName("acha pelo meio do nome")
    void findsByPartOfName() {
        assertTrue(ChampionSearch.byText("gath").test(CHOGATH));
    }

    @Test
    @DisplayName("acha pelo nome em pt_BR e pelo id em inglês")
    void findsByPortugueseNameOrId() {
        assertTrue(ChampionSearch.byText("bardo").test(BARD));
        assertTrue(ChampionSearch.byText("bard").test(BARD));
    }

    @Test
    @DisplayName("texto vazio aceita todos")
    void emptyQueryMatchesAll() {
        assertEquals(4, ALL.stream().filter(ChampionSearch.byText("")).count());
        assertEquals(4, ALL.stream().filter(ChampionSearch.byText("  ")).count());
    }

    @Test
    @DisplayName("texto sem correspondência não aceita nenhum")
    void unknownQueryMatchesNone() {
        assertFalse(ALL.stream().anyMatch(ChampionSearch.byText("xyz")));
    }

    @Test
    @DisplayName("filtra por classe")
    void filtersByClass() {
        List<Champion> tanks = ALL.stream().filter(ChampionSearch.byClass(ChampionClass.TANK)).toList();

        assertEquals(List.of(CHOGATH, DR_MUNDO), tanks);
    }

    @Test
    @DisplayName("combina texto e classe")
    void combinesTextAndClass() {
        List<Champion> result = ALL.stream()
                .filter(ChampionSearch.byText("o").and(ChampionSearch.byClass(ChampionClass.TANK)))
                .toList();

        assertEquals(List.of(CHOGATH, DR_MUNDO), result);
    }

    private static Champion champion(String id, String name, ChampionClass... classes) {
        return new Champion(id, 0, name, "título", Set.of(classes), id + ".png");
    }
}
