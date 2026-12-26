package io.github.matheusfreiresdev.pickdiff.champion;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Só as regras de texto: não precisa abrir janela nem iniciar o JavaFX. */
class ChampionIconTest {

    @Test
    @DisplayName("iniciais ignoram apóstrofo, ponto e espaço")
    void initialsSkipPunctuation() {
        assertEquals("CH", ChampionIcon.initials("Cho'Gath"));
        assertEquals("DR", ChampionIcon.initials("Dr. Mundo"));
        assertEquals("NO", ChampionIcon.initials("Nocturne"));
    }

    @Test
    @DisplayName("iniciais de nome com uma letra só")
    void initialsOfShortName() {
        assertEquals("X", ChampionIcon.initials("X"));
    }

    @Test
    @DisplayName("tooltip com nome, título e classes em ordem fixa")
    void tooltipText() {
        Champion nocturne = new Champion("Nocturne", 56, "Nocturne", "o Eterno Pesadelo",
                Set.of(ChampionClass.FIGHTER, ChampionClass.ASSASSIN), "Nocturne.png");

        assertEquals("Nocturne\no Eterno Pesadelo\nLutador · Assassino", ChampionIcon.tooltipText(nocturne));
    }
}
