package io.github.matheusfreiresdev.pickdiff.champion;

import io.github.matheusfreiresdev.pickdiff.champion.ChampionCache.CachedChampions;
import java.io.UncheckedIOException;
import java.util.Optional;

/**
 * Decide de onde vem o catálogo: internet ou cache (H1 do docs/mvp.md).
 *
 * <ul>
 *   <li>Com internet: consulta a versão do servidor BR. Se o cache já tem essa
 *       versão, usa o cache; senão baixa e salva.</li>
 *   <li>Sem internet, com cache: usa o cache e marca como offline.</li>
 *   <li>Sem internet, sem cache: lança {@link DataDragonException}.</li>
 * </ul>
 *
 * <p>Faz acesso à rede e ao disco: nunca chame na thread da interface.
 */
public class ChampionCatalogLoader {

    private final DataDragonSource source;
    private final ChampionCache cache;
    private final ChampionJsonParser parser = new ChampionJsonParser();

    public ChampionCatalogLoader(DataDragonSource source, ChampionCache cache) {
        this.source = source;
        this.cache = cache;
    }

    public ChampionCatalog load() {
        String version;
        try {
            version = parser.parseRealmChampionVersion(source.fetchRealm());
        } catch (DataDragonException e) {
            return cachedOrFail(e);
        }

        Optional<ChampionCatalog> cached = readCache(false);
        if (cached.isPresent() && cached.get().version().equals(version)) {
            return cached.get(); // nada mudou: não precisa baixar de novo
        }

        try {
            String json = source.fetchChampions(version);
            ChampionCatalog fresh = new ChampionCatalog(version, parser.parseChampions(json), false);
            saveQuietly(version, json); // só salva depois de confirmar que o JSON é válido
            return fresh;
        } catch (DataDragonException e) {
            return cachedOrFail(e);
        }
    }

    /** Se o disco falhar, o app segue com os dados baixados; só não terá modo offline. */
    private void saveQuietly(String version, String json) {
        try {
            cache.save(version, json);
        } catch (UncheckedIOException e) {
            System.err.println("Aviso: " + e.getMessage());
        }
    }

    private ChampionCatalog cachedOrFail(DataDragonException cause) {
        return readCache(true).orElseThrow(
                () -> new DataDragonException("Sem conexão e sem dados salvos", cause));
    }

    /** Cache com JSON corrompido conta como cache ausente. */
    private Optional<ChampionCatalog> readCache(boolean offline) {
        Optional<CachedChampions> cached = cache.load();
        if (cached.isEmpty()) {
            return Optional.empty();
        }
        try {
            CachedChampions saved = cached.get();
            return Optional.of(new ChampionCatalog(saved.version(), parser.parseChampions(saved.json()), offline));
        } catch (DataDragonException e) {
            return Optional.empty();
        }
    }
}
