package io.github.matheusfreiresdev.pickdiff.pool;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PoolEntryTest {

    @Test
    @DisplayName("aceita rota secundária diferente da principal")
    void acceptsDifferentSecondaryLane() {
        assertDoesNotThrow(() -> new PoolEntry("Sejuani", Lane.JUNGLE, Optional.of(Lane.TOP), Mastery.MAIN));
    }

    @Test
    @DisplayName("aceita ficar sem rota secundária")
    void acceptsNoSecondaryLane() {
        assertDoesNotThrow(() -> PoolEntry.of("Sejuani", Lane.JUNGLE, Mastery.MAIN));
    }

    @Test
    @DisplayName("recusa rota secundária igual à principal")
    void rejectsSecondaryEqualToMain() {
        assertThrows(IllegalArgumentException.class,
                () -> new PoolEntry("Sejuani", Lane.JUNGLE, Optional.of(Lane.JUNGLE), Mastery.MAIN));
    }

    @Test
    @DisplayName("recusa campos obrigatórios ausentes")
    void rejectsMissingFields() {
        assertThrows(NullPointerException.class, () -> PoolEntry.of("Sejuani", null, Mastery.MAIN));
        assertThrows(NullPointerException.class, () -> PoolEntry.of("Sejuani", Lane.JUNGLE, null));
        assertThrows(IllegalArgumentException.class, () -> PoolEntry.of(" ", Lane.JUNGLE, Mastery.MAIN));
    }
}
