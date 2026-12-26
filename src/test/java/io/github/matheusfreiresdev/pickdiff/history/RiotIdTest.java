package io.github.matheusfreiresdev.pickdiff.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RiotIdTest {

    @Test
    @DisplayName("lê nome e tag, inclusive nome com espaço")
    void parsesNameAndTag() {
        RiotId id = RiotId.parse(" Fulano de Tal #BR1 ").orElseThrow();

        assertEquals("Fulano de Tal", id.gameName());
        assertEquals("BR1", id.tagLine());
        assertEquals("Fulano de Tal#BR1", id.toString());
    }

    @Test
    @DisplayName("recusa texto sem nome ou sem tag")
    void rejectsIncomplete() {
        for (String text : new String[] {"Fulano", "#BR1", "Fulano#", "  #  ", ""}) {
            assertTrue(RiotId.parse(text).isEmpty(), text);
        }
    }

    @Test
    @DisplayName("maiúsculas não importam para dizer que é a mesma conta")
    void comparesIgnoringCase() {
        assertTrue(RiotId.parse("Fulano#BR1").orElseThrow().sameAs("fulano#br1"));
    }
}
