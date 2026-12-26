package io.github.matheusfreiresdev.pickdiff.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class LockfileTest {

    @Test
    @DisplayName("lê porta e senha do formato nome:pid:porta:senha:protocolo")
    void parses() {
        Lockfile lockfile = Lockfile.parse("LeagueClient:11544:29774:senhaDeTeste:https\n").orElseThrow();

        assertEquals(29774, lockfile.port());
        assertEquals("senhaDeTeste", lockfile.password());
    }

    @Test
    @DisplayName("formato inesperado: trata como cliente fechado")
    void rejectsUnexpected() {
        assertTrue(Lockfile.parse("").isEmpty());
        assertTrue(Lockfile.parse("LeagueClient:1:porta:senha:https").isEmpty());
        assertTrue(Lockfile.parse("LeagueClient:1:2:senha:http").isEmpty());
    }

    @Test
    @DisplayName("a senha nunca aparece no texto do objeto")
    void hidesPassword() {
        assertFalse(Lockfile.parse("LeagueClient:1:2:segredo:https").orElseThrow().toString().contains("segredo"));
    }
}
