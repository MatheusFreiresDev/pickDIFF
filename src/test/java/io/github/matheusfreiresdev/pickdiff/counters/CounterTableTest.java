package io.github.matheusfreiresdev.pickdiff.counters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.history.LaneDuel;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CounterTableTest {

    @Test
    @DisplayName("o mesmo confronto, visto dos dois lados")
    void bothSides() {
        CounterTable table = new CounterTable();
        // Gragas (79) azul contra Warwick (19) vermelho: Warwick vence duas, Gragas uma
        table.add("BR1_1", List.of(new LaneDuel(Lane.JUNGLE, 79, 19, false)));
        table.add("BR1_2", List.of(new LaneDuel(Lane.JUNGLE, 19, 79, true)));
        table.add("BR1_3", List.of(new LaneDuel(Lane.JUNGLE, 79, 19, true)));

        assertEquals(new CounterTable.Duel(3, 1), table.duel(Lane.JUNGLE, 79, 19).orElseThrow());
        assertEquals(new CounterTable.Duel(3, 2), table.duel(Lane.JUNGLE, 19, 79).orElseThrow());
        assertTrue(table.duel(Lane.TOP, 79, 19).isEmpty()); // cada rota é uma conta
    }

    @Test
    @DisplayName("uma partida nunca é contada duas vezes")
    void countsMatchOnce() {
        CounterTable table = new CounterTable();
        List<LaneDuel> duels = List.of(new LaneDuel(Lane.MID, 1, 2, true), new LaneDuel(Lane.TOP, 3, 4, false));
        table.add("BR1_1", duels);
        table.add("BR1_1", duels);

        assertEquals(1, table.matches());
        assertEquals(2, table.duels());
    }

    @Test
    @DisplayName("salva e lê de volta igual")
    void roundTrip(@TempDir Path dir) {
        CounterStore store = new CounterStore(dir.resolve("counters.json"));
        CounterTable table = new CounterTable();
        table.add("BR1_9", List.of(new LaneDuel(Lane.JUNGLE, 79, 19, false)));
        store.save(table);

        CounterTable loaded = store.load();
        assertEquals(new CounterTable.Duel(1, 1), loaded.duel(Lane.JUNGLE, 19, 79).orElseThrow());
        assertTrue(loaded.hasCounted("BR1_9"));
    }

    @Test
    @DisplayName("arquivo ilegível vira tabela vazia (dá para coletar de novo)")
    void unreadableFile(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("counters.json");
        java.nio.file.Files.writeString(file, "{ quebrado");

        assertEquals(0, new CounterStore(file).load().matches());
    }
}
