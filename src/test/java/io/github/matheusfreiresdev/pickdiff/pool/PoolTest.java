package io.github.matheusfreiresdev.pickdiff.pool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PoolTest {

    private static final PoolEntry SEJUANI = new PoolEntry("Sejuani", Lane.JUNGLE, Optional.of(Lane.TOP), Mastery.MAIN);
    private static final PoolEntry VI = PoolEntry.of("Vi", Lane.JUNGLE, Mastery.COMFORTABLE);
    private static final PoolEntry ANNIE = new PoolEntry("Annie", Lane.MID, Optional.of(Lane.SUPPORT), Mastery.COMFORTABLE);

    @Test
    @DisplayName("começa vazia")
    void startsEmpty() {
        assertTrue(new Pool().isEmpty());
    }

    @Test
    @DisplayName("adiciona campeões na ordem")
    void addsInOrder() {
        Pool pool = new Pool(List.of(SEJUANI, VI));

        assertEquals(List.of(SEJUANI, VI), pool.entries());
        assertTrue(pool.contains("Vi"));
    }

    @Test
    @DisplayName("não deixa o mesmo campeão entrar duas vezes")
    void rejectsDuplicate() {
        Pool pool = new Pool(List.of(SEJUANI));
        PoolEntry sejuaniAgain = PoolEntry.of("Sejuani", Lane.TOP, Mastery.LEARNING);

        assertThrows(IllegalArgumentException.class, () -> pool.add(sejuaniAgain));
        assertEquals(1, pool.size());
    }

    @Test
    @DisplayName("edita sem mudar a posição do campeão")
    void updatesInPlace() {
        Pool pool = new Pool(List.of(SEJUANI, VI));
        PoolEntry sejuaniTop = PoolEntry.of("Sejuani", Lane.TOP, Mastery.LEARNING);

        pool.update(sejuaniTop);

        assertEquals(List.of(sejuaniTop, VI), pool.entries());
    }

    @Test
    @DisplayName("não edita campeão que não está na pool")
    void rejectsUpdateOfMissingChampion() {
        assertThrows(IllegalArgumentException.class, () -> new Pool().update(VI));
    }

    @Test
    @DisplayName("remove campeões")
    void removes() {
        Pool pool = new Pool(List.of(SEJUANI, VI));

        assertTrue(pool.remove("Sejuani"));
        assertFalse(pool.remove("Sejuani"));
        assertEquals(List.of(VI), pool.entries());
    }

    @Test
    @DisplayName("agrupa pela rota principal, com todas as rotas presentes")
    void groupsByMainLane() {
        Map<Lane, List<PoolEntry>> groups = new Pool(List.of(SEJUANI, VI, ANNIE)).byMainLane();

        assertEquals(List.of(Lane.TOP, Lane.JUNGLE, Lane.MID, Lane.BOTTOM, Lane.SUPPORT), List.copyOf(groups.keySet()));
        assertEquals(List.of(SEJUANI, VI), groups.get(Lane.JUNGLE));
        assertEquals(List.of(ANNIE), groups.get(Lane.MID));
        assertTrue(groups.get(Lane.TOP).isEmpty()); // a secundária da Sejuani não conta
        assertTrue(groups.get(Lane.SUPPORT).isEmpty());
    }

    @Test
    @DisplayName("a lista devolvida não altera a pool")
    void returnedListsAreReadOnly() {
        Pool pool = new Pool(List.of(VI));

        assertThrows(UnsupportedOperationException.class, () -> pool.entries().clear());
        assertThrows(UnsupportedOperationException.class, () -> pool.byMainLane().get(Lane.JUNGLE).clear());
        assertEquals(1, pool.size());
    }
}
