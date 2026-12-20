package io.github.matheusfreiresdev.pickdiff.champion;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Entrega o arquivo do ícone de um campeão: do cache, ou baixando e salvando.
 *
 * <p>Os downloads rodam em poucas threads (4): com 173 campeões, abrir uma
 * conexão por ícone ao mesmo tempo sobrecarregaria a rede e o servidor.
 */
public class ChampionIconLoader {

    private static final int DOWNLOAD_THREADS = 4;

    /** Os 8 primeiros bytes de todo arquivo PNG. */
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private final DataDragonSource source;
    private final ChampionCache cache;
    private final ExecutorService executor = Executors.newFixedThreadPool(DOWNLOAD_THREADS, runnable -> {
        Thread thread = new Thread(runnable, "baixar-icone");
        thread.setDaemon(true);
        return thread;
    });

    public ChampionIconLoader(DataDragonSource source, ChampionCache cache) {
        this.source = source;
        this.cache = cache;
    }

    /**
     * Começa a buscar o ícone em segundo plano e devolve na hora uma "promessa"
     * (CompletableFuture) que se completa com o arquivo, ou com erro.
     */
    public CompletableFuture<Path> iconFile(String version, Champion champion) {
        return CompletableFuture.supplyAsync(() -> findOrDownload(version, champion.imageFile()), executor);
    }

    /** Síncrono: chamado nas threads de download (e direto nos testes). */
    Path findOrDownload(String version, String imageFile) {
        return cache.findIcon(version, imageFile).orElseGet(() -> {
            byte[] bytes = source.fetchIcon(version, imageFile);
            if (!isPng(bytes)) {
                // Sem esta checagem, uma página de erro seria salva como ícone para sempre
                throw new DataDragonException("O Data Dragon não devolveu um PNG para " + imageFile);
            }
            return cache.saveIcon(version, imageFile, bytes);
        });
    }

    static boolean isPng(byte[] bytes) {
        return bytes.length >= PNG_SIGNATURE.length
                && Arrays.equals(bytes, 0, PNG_SIGNATURE.length, PNG_SIGNATURE, 0, PNG_SIGNATURE.length);
    }
}
