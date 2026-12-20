package io.github.matheusfreiresdev.pickdiff.champion;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChampionIconLoaderTest {

    /** Um PNG mínimo: a assinatura de 8 bytes e mais alguns bytes quaisquer. */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    @TempDir
    Path root;

    private ChampionCache cache;
    private IconSource source;
    private ChampionIconLoader loader;

    @BeforeEach
    void setUp() {
        cache = new ChampionCache(root);
        source = new IconSource();
        loader = new ChampionIconLoader(source, cache);
    }

    @Test
    @DisplayName("baixa o ícone e salva no cache")
    void downloadsAndSaves() throws IOException {
        source.response = PNG;

        Path file = loader.findOrDownload("16.24.1", "Nocturne.png");

        assertArrayEquals(PNG, Files.readAllBytes(file));
        assertEquals(1, source.downloads);
    }

    @Test
    @DisplayName("na segunda vez usa o cache e não baixa de novo")
    void usesCacheTheSecondTime() {
        source.response = PNG;

        loader.findOrDownload("16.24.1", "Nocturne.png");
        loader.findOrDownload("16.24.1", "Nocturne.png");

        assertEquals(1, source.downloads);
    }

    @Test
    @DisplayName("não salva uma resposta que não é PNG")
    void rejectsNonPng() {
        source.response = "<html>erro</html>".getBytes(StandardCharsets.UTF_8);

        assertThrows(DataDragonException.class, () -> loader.findOrDownload("16.24.1", "Nocturne.png"));
        assertTrue(cache.findIcon("16.24.1", "Nocturne.png").isEmpty());
    }

    @Test
    @DisplayName("ícones somem junto com a versão antiga")
    void iconsAreDeletedWithOldVersion() {
        source.response = PNG;
        cache.save("16.23.1", "{}");
        loader.findOrDownload("16.23.1", "Nocturne.png");

        cache.save("16.24.1", "{}");

        assertTrue(cache.findIcon("16.23.1", "Nocturne.png").isEmpty());
    }

    @Test
    @DisplayName("reconhece a assinatura do PNG")
    void recognizesPngSignature() {
        assertTrue(ChampionIconLoader.isPng(PNG));
        assertFalse(ChampionIconLoader.isPng(new byte[] {1, 2, 3}));
        assertFalse(ChampionIconLoader.isPng(new byte[0]));
    }

    private static class IconSource implements DataDragonSource {
        byte[] response;
        int downloads;

        @Override
        public String fetchRealm() {
            throw new UnsupportedOperationException();
        }

        @Override
        public String fetchChampions(String version) {
            throw new UnsupportedOperationException();
        }

        @Override
        public byte[] fetchIcon(String version, String imageFile) {
            downloads++;
            return response;
        }
    }
}
