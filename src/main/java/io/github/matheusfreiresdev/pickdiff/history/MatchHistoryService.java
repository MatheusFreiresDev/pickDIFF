package io.github.matheusfreiresdev.pickdiff.history;

import io.github.matheusfreiresdev.pickdiff.champion.Champion;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalog;
import java.io.UncheckedIOException;
import java.util.Optional;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;

/**
 * O histórico de partidas do app inteiro, no mesmo molde do
 * ChampionCatalogService: as telas observam as properties e se atualizam sozinhas.
 */
public class MatchHistoryService {

    public enum Status { NO_KEY, IDLE, LOADING, READY, FAILED }

    private final Optional<RiotSource> riot;
    private final MatchHistoryStore store;

    private final ReadOnlyObjectWrapper<MatchHistory> history = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyStringWrapper message = new ReadOnlyStringWrapper("");

    /** @param riot vazio quando não há chave no ambiente: o app funciona, só sem partidas novas */
    public MatchHistoryService(Optional<RiotSource> riot, MatchHistoryStore store) {
        this.riot = riot;
        this.store = store;
        // Arquivo local e pequeno: ler na thread da interface, como a pool
        store.load().ifPresent(history::set);
        status.set(riot.isPresent() ? Status.IDLE : Status.NO_KEY);
        message.set(riot.isPresent() ? summary(history.get()) : "");
    }

    /** Histórico atual; null se ainda não houver nenhum. */
    public ReadOnlyObjectProperty<MatchHistory> historyProperty() {
        return history.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    public ReadOnlyStringProperty messageProperty() {
        return message.getReadOnlyProperty();
    }

    /** Desempenho calculado do histórico atual; vazio sem histórico ou sem catálogo. */
    public PlayerStats stats(ChampionCatalog catalog) {
        MatchHistory current = history.get();
        if (current == null || catalog == null) {
            return PlayerStats.EMPTY;
        }
        return PlayerStats.of(current.matches(), key -> catalog.findByKey(key).map(Champion::id));
    }

    /** Busca as partidas novas numa thread separada e salva no disco. */
    public void refresh(RiotId riotId) {
        if (riot.isEmpty() || status.get() == Status.LOADING) {
            return;
        }
        status.set(Status.LOADING);
        message.set("Buscando partidas de " + riotId + "…");
        Optional<MatchHistory> saved = Optional.ofNullable(history.get());
        MatchHistoryUpdater updater = new MatchHistoryUpdater(riot.get());

        Task<MatchHistory> task = new Task<>() {
            @Override
            protected MatchHistory call() {
                MatchHistory updated = updater.update(riotId, saved, (done, total) ->
                        Platform.runLater(() -> message.set("Baixando partidas: " + done + " de " + total)));
                store.save(updated);
                return updated;
            }
        };
        task.setOnSucceeded(event -> {
            history.set(task.getValue());
            status.set(Status.READY);
            message.set(summary(task.getValue()));
        });
        task.setOnFailed(event -> {
            status.set(Status.FAILED);
            message.set(failureMessage(task.getException()));
        });
        Thread thread = new Thread(task, "atualizar-partidas");
        thread.setDaemon(true);
        thread.start();
    }

    static String summary(MatchHistory history) {
        if (history == null) {
            return "Digite seu Riot ID para ver o seu desempenho.";
        }
        int count = history.matches().size();
        return count + (count == 1 ? " partida ranqueada" : " partidas ranqueadas") + " de " + history.riotId();
    }

    static String failureMessage(Throwable error) {
        if (error instanceof RiotApiException riotError) {
            return riotError.reason().userMessage();
        }
        if (error instanceof UncheckedIOException) {
            return "As partidas foram baixadas, mas não foi possível salvá-las no disco.";
        }
        return "Não foi possível buscar as partidas.";
    }
}
