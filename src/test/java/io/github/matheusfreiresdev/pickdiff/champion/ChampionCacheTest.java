package io.github.matheusfreiresdev.pickdiff.champion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.matheusfreiresdev.pickdiff.champion.ChampionCache.CachedChampions;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChampionCacheTest {

    /** O JUnit cria uma pasta temporária nova para cada teste e apaga no fim. */
    @TempDir
    Path root;

    @Test
    @DisplayName("cache vazio na primeira execução")
    void emptyAtFirstRun() {
        assertTrue(new ChampionCache(root.resolve("nao-existe")).load().isEmpty());
    }

    @Test
    @DisplayName("devolve o que foi salvo, com a versão")
    void returnsWhatWasSaved() {
        ChampionCache cache = new ChampionCache(root);
        cache.save("16.24.1", "{\"data\": {}}");

        assertEquals(new CachedChampions("16.24.1", "{\"data\": {}}"), cache.load().orElseThrow());
    }

    @Test
    @DisplayName("versão nova substitui e apaga a antiga")
    void newVersionReplacesOld() {
        ChampionCache cache = new ChampionCache(root);
        cache.save("16.23.1", "antigo");
        cache.save("16.24.1", "novo");

        assertEquals("16.24.1", cache.load().orElseThrow().version());
        assertFalse(Files.exists(root.resolve("16.23.1")));
    }

    @Test
    @DisplayName("mantém acentos ao salvar e ler")
    void keepsAccents() {
        ChampionCache cache = new ChampionCache(root);
        cache.save("16.24.1", "a Múmia Triste");

        assertEquals("a Múmia Triste", cache.load().orElseThrow().json());
    }
}
