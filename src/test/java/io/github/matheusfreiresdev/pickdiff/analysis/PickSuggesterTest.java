package io.github.matheusfreiresdev.pickdiff.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.analysis.Suggestion.Kind;
import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.attributes.ChampionAttributes;
import io.github.matheusfreiresdev.pickdiff.attributes.DamageType;
import io.github.matheusfreiresdev.pickdiff.attributes.Scaling;
import io.github.matheusfreiresdev.pickdiff.champion.Champion;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.history.PlayerStats;
import io.github.matheusfreiresdev.pickdiff.history.PlayerStats.Record;
import io.github.matheusfreiresdev.pickdiff.pool.Mastery;
import io.github.matheusfreiresdev.pickdiff.pool.Pool;
import io.github.matheusfreiresdev.pickdiff.pool.PoolEntry;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import io.github.matheusfreiresdev.pickdiff.counters.CounterLookup;
import io.github.matheusfreiresdev.pickdiff.counters.CounterTable;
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
    @DisplayName("caso real do print: time 62% AP sem tendência extrema ainda recebe justificativas")
    void moderateTeamStillGetsReasons() {
        // Shen, Veigar, Sivir e Nami, simplificados: 1,5 de 4 físico = AD 38 · AP 62; iniciação máxima 2
        AttributesCatalog attributes = new AttributesCatalog(List.of(
                attr("Shen", Lane.TOP, DamageType.MIXED, 2, 2),
                attr("Veigar", Lane.MID, DamageType.AP, 2, 0),
                attr("Sivir", Lane.BOTTOM, DamageType.AD, 0, 1),
                attr("Nami", Lane.SUPPORT, DamageType.AP, 2, 1),
                attr("Vi", Lane.JUNGLE, DamageType.AD, 2, 3)), "teste");
        Pool pool = new Pool(List.of(PoolEntry.of("Vi", Lane.JUNGLE, Mastery.MAIN)));

        Suggestion vi = new PickSuggester(attributes)
                .suggest(List.of("Shen", "Veigar", "Sivir", "Nami"), List.of(), pool, Optional.of(Lane.JUNGLE))
                .getFirst();

        assertTrue(hasReason(vi, Kind.POSITIVE, "Equilibra o dano (AD 50 · AP 50)"));
        assertTrue(hasReason(vi, Kind.POSITIVE, "Melhor iniciação do time (3/3)"));
        assertTrue(hasReason(vi, Kind.POSITIVE, "Bastante controle"));
    }

    @Test
    @DisplayName("time sem nenhum campeão de início de jogo valoriza quem é forte cedo")
    void complementsScaling() {
        AttributesCatalog attributes = new AttributesCatalog(List.of(
                new ChampionAttributes("Late1", List.of(Lane.MID), DamageType.AP, 0, 0, Scaling.LATE),
                new ChampionAttributes("Late2", List.of(Lane.BOTTOM), DamageType.AD, 0, 0, Scaling.LATE),
                new ChampionAttributes("Early", List.of(Lane.JUNGLE), DamageType.MIXED, 0, 0, Scaling.EARLY)), "teste");
        Pool pool = new Pool(List.of(PoolEntry.of("Early", Lane.JUNGLE, Mastery.COMFORTABLE)));

        Suggestion only = new PickSuggester(attributes)
                .suggest(List.of("Late1", "Late2"), List.of(), pool, Optional.empty()).getFirst();

        assertTrue(hasReason(only, Kind.POSITIVE, "início de jogo"));
    }

    @Test
    @DisplayName("inimigos: controle contra iniciação forte, pressão cedo contra time que escala e aviso de dano")
    void enemyRules() {
        AttributesCatalog attributes = new AttributesCatalog(List.of(
                new ChampionAttributes("EnemyEngage", List.of(Lane.JUNGLE), DamageType.AD, 1, 3, Scaling.LATE),
                new ChampionAttributes("EnemyLate", List.of(Lane.BOTTOM), DamageType.AD, 0, 0, Scaling.LATE),
                new ChampionAttributes("Mine", List.of(Lane.MID), DamageType.AP, 2, 0, Scaling.EARLY)), "teste");
        Pool pool = new Pool(List.of(PoolEntry.of("Mine", Lane.MID, Mastery.COMFORTABLE)));

        Suggestion only = new PickSuggester(attributes)
                .suggest(List.of(), List.of("EnemyEngage", "EnemyLate"), pool, Optional.empty()).getFirst();

        assertTrue(hasReason(only, Kind.POSITIVE, "responder à iniciação"));
        assertTrue(hasReason(only, Kind.POSITIVE, "escala para o fim"));
        assertTrue(hasReason(only, Kind.WARNING, "físico (AD)"));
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
    @DisplayName("campeão banido nunca é sugerido")
    void skipsBanned() {
        Pool pool = new Pool(List.of(
                PoolEntry.of("ApJungle", Lane.JUNGLE, Mastery.MAIN),
                PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.LEARNING)));

        List<Suggestion> result = suggester.suggest(List.of(), List.of(), List.of("ApJungle"), pool,
                Optional.of(Lane.JUNGLE));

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

    @Test
    @DisplayName("boa taxa de vitória sobe o campeão, com o número de partidas no texto")
    void goodWinRateWeighs() {
        Pool pool = new Pool(List.of(
                PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.COMFORTABLE),
                PoolEntry.of("ApJungle", Lane.JUNGLE, Mastery.COMFORTABLE)));
        PlayerStats stats = new PlayerStats(Map.of("AdJungle", new Record(10, 7, 50, 30, 60)), Map.of());

        List<Suggestion> result = suggester.suggest(List.of(), List.of(), List.of(), pool,
                Optional.of(Lane.JUNGLE), stats, Optional.empty());

        assertEquals("AdJungle", result.getFirst().entry().championId());
        assertTrue(hasReason(result.getFirst(), Kind.POSITIVE, "70% de vitória com ele (10 partidas)"));
    }

    @Test
    @DisplayName("taxa de vitória baixa vira justificativa negativa")
    void badWinRate() {
        Pool pool = new Pool(List.of(PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.MAIN)));
        PlayerStats stats = new PlayerStats(Map.of("AdJungle", new Record(5, 1, 10, 30, 10)), Map.of());

        Suggestion only = suggester.suggest(List.of(), List.of(), List.of(), pool,
                Optional.of(Lane.JUNGLE), stats, Optional.empty()).getFirst();

        assertTrue(hasReason(only, Kind.NEGATIVE, "Só 20% de vitória com ele (5 partidas)"));
    }

    @Test
    @DisplayName("com menos de 3 partidas, a taxa de vitória não conta")
    void fewGamesIgnored() {
        Pool pool = new Pool(List.of(PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.MAIN)));
        PlayerStats stats = new PlayerStats(Map.of("AdJungle", new Record(2, 2, 10, 0, 10)), Map.of());

        Suggestion withStats = suggester.suggest(List.of(), List.of(), List.of(), pool,
                Optional.of(Lane.JUNGLE), stats, Optional.empty()).getFirst();
        Suggestion without = suggester.suggest(List.of(), List.of(), pool, Optional.of(Lane.JUNGLE)).getFirst();

        assertEquals(without.score(), withStats.score());
        assertTrue(withStats.reasons().stream().noneMatch(r -> r.text().contains("vitória")));
    }

    @Test
    @DisplayName("matchup contra o oponente provável: vitórias e derrotas no texto")
    void matchupAgainstOpponent() {
        Pool pool = new Pool(List.of(
                PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.COMFORTABLE),
                PoolEntry.of("ApJungle", Lane.JUNGLE, Mastery.COMFORTABLE)));
        PlayerStats stats = new PlayerStats(Map.of(), Map.of(
                "AdJungle", Map.of("Nocturne", new Record(4, 1, 0, 0, 0)),
                "ApJungle", Map.of("Nocturne", new Record(4, 3, 0, 0, 0))));
        Champion nocturne = new Champion("Nocturne", 56, "Nocturne", "o Eterno Pesadelo", Set.of(), "Nocturne.png");

        List<Suggestion> result = suggester.suggest(List.of(), List.of("Nocturne"), List.of(), pool,
                Optional.of(Lane.JUNGLE), stats, Optional.of(nocturne));

        assertEquals("ApJungle", result.getFirst().entry().championId());
        assertTrue(hasReason(result.getFirst(), Kind.POSITIVE, "Contra Nocturne: 3V–1D com ele"));
        assertTrue(hasReason(result.get(1), Kind.NEGATIVE, "Contra Nocturne: 1V–3D com ele"));
    }

    @Test
    @DisplayName("matchup empatado ou com 1 partida só não pesa")
    void matchupNeedsTrend() {
        Pool pool = new Pool(List.of(PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.MAIN)));
        PlayerStats stats = new PlayerStats(Map.of(), Map.of(
                "AdJungle", Map.of("Nocturne", new Record(2, 1, 0, 0, 0), "Amumu", new Record(1, 1, 0, 0, 0))));
        Champion nocturne = new Champion("Nocturne", 56, "Nocturne", "", Set.of(), "Nocturne.png");
        Champion amumu = new Champion("Amumu", 32, "Amumu", "", Set.of(), "Amumu.png");

        for (Champion opponent : List.of(nocturne, amumu)) {
            Suggestion only = suggester.suggest(List.of(), List.of(), List.of(), pool,
                    Optional.of(Lane.JUNGLE), stats, Optional.of(opponent)).getFirst();
            assertTrue(only.reasons().stream().noneMatch(r -> r.text().startsWith("Contra")));
        }
    }

    @Test
    @DisplayName("counter de elo alto: o campeão que perde o confronto troca de lugar com outro")
    void counterSwapsSuggestion() {
        // AdJungle é Main (mais pontos), mas perde para o Warwick em partidas de Challenger
        Pool pool = new Pool(List.of(
                PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.MAIN),
                PoolEntry.of("ApJungle", Lane.JUNGLE, Mastery.COMFORTABLE)));
        Champion warwick = new Champion("Warwick", 19, "Warwick", "", Set.of(), "Warwick.png");
        CounterLookup counters = (lane, myId, enemyId) -> lane == Lane.JUNGLE && enemyId.equals("Warwick")
                ? Optional.of(myId.equals("AdJungle") ? new CounterTable.Duel(40, 16) : new CounterTable.Duel(30, 17))
                : Optional.empty();

        List<Suggestion> result = suggester.suggest(List.of(), List.of("Warwick"), List.of(), pool,
                Optional.of(Lane.JUNGLE), PlayerStats.EMPTY, Optional.of(warwick), counters);

        assertEquals("ApJungle", result.getFirst().entry().championId());
        assertTrue(hasReason(result.getFirst(), Kind.POSITIVE, "Costuma vencer Warwick (57%, 30 partidas em elo alto)"));
        assertTrue(hasReason(result.get(1), Kind.NEGATIVE, "Warwick costuma vencer esse confronto (40%, 40 partidas"));
    }

    @Test
    @DisplayName("counter com poucas partidas ou equilibrado não pesa")
    void counterNeedsEnoughGames() {
        Pool pool = new Pool(List.of(PoolEntry.of("AdJungle", Lane.JUNGLE, Mastery.MAIN)));
        Champion warwick = new Champion("Warwick", 19, "Warwick", "", Set.of(), "Warwick.png");
        for (CounterTable.Duel duel : List.of(new CounterTable.Duel(10, 2), new CounterTable.Duel(60, 30))) {
            Suggestion only = suggester.suggest(List.of(), List.of("Warwick"), List.of(), pool,
                    Optional.of(Lane.JUNGLE), PlayerStats.EMPTY, Optional.of(warwick),
                    (lane, myId, enemyId) -> Optional.of(duel)).getFirst();
            assertTrue(only.reasons().stream().noneMatch(r -> r.text().contains("elo alto")));
        }
    }

    private static ChampionAttributes attr(String id, Lane lane, DamageType damage, int cc, int engage) {
        return new ChampionAttributes(id, List.of(lane), damage, cc, engage, Scaling.MID);
    }

    private static boolean hasReason(Suggestion suggestion, Kind kind, String fragment) {
        return suggestion.reasons().stream().anyMatch(r -> r.kind() == kind && r.text().contains(fragment));
    }
}
