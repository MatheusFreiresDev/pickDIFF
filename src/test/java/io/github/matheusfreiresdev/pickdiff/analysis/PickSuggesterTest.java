package io.github.matheusfreiresdev.pickdiff.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.analysis.Suggestion.Kind;
import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.attributes.ChampionAttributes;
import io.github.matheusfreiresdev.pickdiff.attributes.DamageType;
import io.github.matheusfreiresdev.pickdiff.attributes.Scaling;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.pool.Mastery;
import io.github.matheusfreiresdev.pickdiff.pool.Pool;
import io.github.matheusfreiresdev.pickdiff.pool.PoolEntry;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Base pequena e controlada: os testes não dependem dos valores curados de verdade. */
class PickSuggesterTest {

    private static final AttributesCatalog ATTRIBUTES = new AttributesCatalog(List.of(
            attr("AdTop", Lane.TOP, DamageType.AD, 0, 0),
            attr("AdMid", Lane.MID, DamageType.AD, 0, 0),
            attr("AdBot", Lane.BOTTOM, DamageType.AD, 0, 0),
            attr("ApJungle", Lane.JUNGLE, DamageType.AP, 0, 0),
            attr("AdJungle", Lane.JUNGLE, DamageType.AD, 0, 0),
            attr("TankJungle", Lane.JUNGLE, DamageType.MIXED, 3, 3)), "teste");

    private final PickSuggester suggester = new PickSuggester(ATTRIBUTES);

    @Test
    @DisplayName("time muito AD: o campeão AP sobe e o AD desce")
    void balancesDamage() {
        Pool pool = new Pool(List.of(
                PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.COMFORTABLE),
                PoolEntry.of("ApJungle", Lane.JUNGLE, Mastery.COMFORTABLE)));

        List<Suggestion> result = suggester.suggest(List.of("AdTop", "AdMid", "AdBot"), List.of(), pool,
                Optional.of(Lane.JUNGLE));

        assertEquals("ApJungle", result.getFirst().entry().championId());
        assertTrue(hasReason(result.getFirst(), Kind.POSITIVE, "Equilibra o dano"));
        assertTrue(hasReason(result.get(1), Kind.NEGATIVE, "ainda mais AD"));
    }

    @Test
    @DisplayName("time sem iniciação: o campeão com iniciação ganha justificativa")
    void addsEngage() {
        Pool pool = new Pool(List.of(PoolEntry.of("TankJungle", Lane.JUNGLE, Mastery.COMFORTABLE)));

        Suggestion only = suggester.suggest(List.of("AdTop"), List.of(), pool, Optional.of(Lane.JUNGLE)).getFirst();

        assertTrue(hasReason(only, Kind.POSITIVE, "iniciação"));
        assertTrue(hasReason(only, Kind.POSITIVE, "controle de grupo"));
    }

    @Test
    @DisplayName("domínio pesa: Main vence Aprendendo quando a composição empata")
    void masteryWeighs() {
        Pool pool = new Pool(List.of(
                PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.LEARNING),
                PoolEntry.of("ApJungle", Lane.JUNGLE, Mastery.MAIN)));

        List<Suggestion> result = suggester.suggest(List.of(), List.of(), pool, Optional.of(Lane.JUNGLE));

        assertEquals("ApJungle", result.getFirst().entry().championId());
    }

    @Test
    @DisplayName("não sugere campeão já escolhido por qualquer time nem de outra rota")
    void skipsTakenAndOtherLanes() {
        Pool pool = new Pool(List.of(
                PoolEntry.of("ApJungle", Lane.JUNGLE, Mastery.MAIN),
                PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.MAIN),
                PoolEntry.of("AdMid", Lane.MID, Mastery.MAIN)));

        List<Suggestion> result = suggester.suggest(List.of(), List.of("ApJungle"), pool, Optional.of(Lane.JUNGLE));

        assertEquals(List.of("AdJungle"), result.stream().map(s -> s.entry().championId()).toList());
    }

    @Test
    @DisplayName("rota secundária entra, com penalidade e justificativa")
    void secondaryLane() {
        Pool pool = new Pool(List.of(
                new PoolEntry("AdMid", Lane.MID, Optional.of(Lane.JUNGLE), Mastery.MAIN)));

        Suggestion only = suggester.suggest(List.of(), List.of(), pool, Optional.of(Lane.JUNGLE)).getFirst();

        assertTrue(hasReason(only, Kind.NEGATIVE, "rota secundária"));
    }

    @Test
    @DisplayName("campeão sem atributos ainda aparece, com aviso")
    void missingAttributes() {
        Pool pool = new Pool(List.of(PoolEntry.of("Desconhecido", Lane.JUNGLE, Mastery.MAIN)));

        Suggestion only = suggester.suggest(List.of(), List.of(), pool, Optional.of(Lane.JUNGLE)).getFirst();

        assertTrue(hasReason(only, Kind.WARNING, "Sem atributos"));
    }

    @Test
    @DisplayName("no máximo 3 sugestões")
    void atMostThree() {
        Pool pool = new Pool(List.of(
                PoolEntry.of("AdTop", Lane.TOP, Mastery.MAIN), PoolEntry.of("AdMid", Lane.MID, Mastery.MAIN),
                PoolEntry.of("AdBot", Lane.BOTTOM, Mastery.MAIN), PoolEntry.of("ApJungle", Lane.JUNGLE, Mastery.MAIN)));

        assertEquals(3, suggester.suggest(List.of(), List.of(), pool, Optional.empty()).size());
    }

    @Test
    @DisplayName("perfil do time: percentual de dano físico e iniciação máxima")
    void teamProfile() {
        TeamProfile profile = TeamProfile.of(List.of("AdTop", "TankJungle", "Desconhecido"), ATTRIBUTES);

        assertEquals(2, profile.withData());
        assertEquals(List.of("Desconhecido"), profile.missing());
        assertEquals(75, profile.physicalPercent()); // (1 + 0,5) / 2
        assertEquals(3, profile.maxEngage());
    }

    private static ChampionAttributes attr(String id, Lane lane, DamageType damage, int cc, int engage) {
        return new ChampionAttributes(id, List.of(lane), damage, cc, engage, Scaling.MID);
    }

    private static boolean hasReason(Suggestion suggestion, Kind kind, String fragment) {
        return suggestion.reasons().stream().anyMatch(r -> r.kind() == kind && r.text().contains(fragment));
    }
}
