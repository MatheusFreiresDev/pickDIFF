package io.github.matheusfreiresdev.pickdiff.champion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChampionCatalogLoaderTest {

    private static final String ONE_CHAMPION = """
            {"data": {"Amumu": {"id": "Amumu", "key": "32", "name": "Amumu", "title": "a Múmia Triste",
              "image": {"full": "Amumu.png"}, "tags": ["Tank"]}}}
            """;
    private static final String TWO_CHAMPIONS = """
            {"data": {
              "Amumu": {"id": "Amumu", "key": "32", "name": "Amumu", "title": "a Múmia Triste", "image": {"full": "Amumu.png"}, "tags": ["Tank"]},
              "Bard": {"id": "Bard", "key": "432", "name": "Bardo", "title": "o Protetor Andarilho", "image": {"full": "Bard.png"}, "tags": ["Support"]}}}
            """;

    @TempDir
    Path root;

    private ChampionCache cache;
    private FakeSource source;
    private ChampionCatalogLoader loader;

    @BeforeEach
    void setUp() {
        cache = new ChampionCache(root);
        source = new FakeSource();
        loader = new ChampionCatalogLoader(source, cache);
    }

    @Test
    @DisplayName("com internet e sem cache: baixa e salva")
    void downloadsAndSavesOnFirstRun() {
        source.version = "16.24.1";
        source.championsJson = ONE_CHAMPION;

        ChampionCatalog catalog = loader.load();

        assertEquals("16.24.1", catalog.version());
        assertEquals(1, catalog.champions().size());
        assertFalse(catalog.offline());
        assertEquals("16.24.1", cache.load().orElseThrow().version());
    }

    @Test
    @DisplayName("com internet e mesma versão no cache: não baixa de novo")
    void usesCacheWhenVersionIsTheSame() {
        cache.save("16.24.1", ONE_CHAMPION);
        source.version = "16.24.1";

        ChampionCatalog catalog = loader.load();

        assertEquals(0, source.championDownloads);
        assertEquals(1, catalog.champions().size());
        assertFalse(catalog.offline());
    }

    @Test
    @DisplayName("com internet e versão nova: baixa e troca o cache")
    void downloadsWhenThereIsANewVersion() {
        cache.save("16.23.1", ONE_CHAMPION);
        source.version = "16.24.1";
        source.championsJson = TWO_CHAMPIONS;

        ChampionCatalog catalog = loader.load();

        assertEquals("16.24.1", catalog.version());
        assertEquals(2, catalog.champions().size());
        assertEquals("16.24.1", cache.load().orElseThrow().version());
    }

    @Test
    @DisplayName("sem internet e com cache: usa o cache e marca offline")
    void usesCacheWhenOffline() {
        cache.save("16.23.1", ONE_CHAMPION);
        source.online = false;

        ChampionCatalog catalog = loader.load();

        assertEquals("16.23.1", catalog.version());
        assertTrue(catalog.offline());
    }

    @Test
    @DisplayName("sem internet e sem cache: falha")
    void failsWhenOfflineWithoutCache() {
        source.online = false;

        assertThrows(DataDragonException.class, loader::load);
    }

    @Test
    @DisplayName("cache corrompido e sem internet: falha em vez de mostrar lixo")
    void corruptCacheCountsAsNoCache() {
        cache.save("16.24.1", "{ isto não é json");
        source.online = false;

        assertThrows(DataDragonException.class, loader::load);
    }

    @Test
    @DisplayName("cache corrompido e com internet: baixa de novo")
    void corruptCacheIsReplacedWhenOnline() {
        cache.save("16.24.1", "{ isto não é json");
        source.version = "16.24.1";
        source.championsJson = ONE_CHAMPION;

        assertEquals(1, loader.load().champions().size());
        assertEquals(1, source.championDownloads);
    }

    @Test
    @DisplayName("download com JSON inválido não estraga o cache que já existia")
    void invalidDownloadKeepsOldCache() {
        cache.save("16.23.1", ONE_CHAMPION);
        source.version = "16.24.1";
        source.championsJson = "<html>erro</html>";

        ChampionCatalog catalog = loader.load();

        assertEquals("16.23.1", catalog.version());
        assertTrue(catalog.offline());
        assertEquals("16.23.1", cache.load().orElseThrow().version());
    }

    /** Fonte falsa: simula a internet sem usar a rede. */
    private static class FakeSource implements DataDragonSource {
        boolean online = true;
        String version;
        String championsJson;
        int championDownloads;

        @Override
        public String fetchRealm() {
            requireOnline();
            return "{\"n\": {\"champion\": \"" + version + "\"}}";
        }

        @Override
        public String fetchChampions(String requestedVersion) {
            requireOnline();
            championDownloads++;
            return championsJson;
        }

        @Override
        public byte[] fetchIcon(String version, String imageFile) {
            throw new UnsupportedOperationException("o catálogo não baixa ícones");
        }

        private void requireOnline() {
            if (!online) {
                throw new DataDragonException("sem conexão (simulado)");
            }
        }
    }
}
