package io.github.matheusfreiresdev.pickdiff.counters;

import io.github.matheusfreiresdev.pickdiff.champion.Champion;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalog;
import io.github.matheusfreiresdev.pickdiff.history.RiotApiException;
import io.github.matheusfreiresdev.pickdiff.history.RiotSource;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;

/**
 * A tabela de counters para as telas: carrega do disco, coleta em segundo
 * plano quando o jogador pede e avisa a tela a cada partida nova.
 */
public class CounterService {

    public enum Status { NO_KEY, IDLE, COLLECTING, FAILED }

    /** Por coleta: umas 600 partidas levam cerca de 15 minutos com a chave pessoal. */
    static final int MATCHES_PER_RUN = 600;
    /** Grava no disco a cada N partidas, para não perder a coleta se o app fechar. */
    private static final int SAVE_EVERY = 25;

    private final Optional<RiotSource> riot;
    private final CounterStore store;
    private final CounterTable table;
    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyStringWrapper message = new ReadOnlyStringWrapper("");
    /** Muda a cada partida contada: as telas escutam para recalcular as sugestões. */
    private final ReadOnlyIntegerWrapper version = new ReadOnlyIntegerWrapper();
    private volatile boolean stopRequested;

    public CounterService(Optional<RiotSource> riot, CounterStore store) {
        this.riot = riot;
        this.store = store;
        this.table = store.load();
        status.set(riot.isEmpty() ? Status.NO_KEY : Status.IDLE);
        message.set(summary());
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    public ReadOnlyStringProperty messageProperty() {
        return message.getReadOnlyProperty();
    }

    public ReadOnlyIntegerProperty versionProperty() {
        return version.getReadOnlyProperty();
    }

    /** Consulta pelo id do campeão; o catálogo traduz para o número que a Riot usa nas partidas. */
    public CounterLookup lookup(ChampionCatalog catalog) {
        return (lane, myId, enemyId) -> {
            Optional<Integer> my = catalog.find(myId).map(Champion::key);
            Optional<Integer> enemy = catalog.find(enemyId).map(Champion::key);
            if (my.isEmpty() || enemy.isEmpty()) {
                return Optional.empty();
            }
            synchronized (table) {
                return table.duel(lane, my.get(), enemy.get());
            }
        };
    }

    public void start() {
        if (riot.isEmpty() || status.get() == Status.COLLECTING) {
            return;
        }
        stopRequested = false;
        status.set(Status.COLLECTING);
        message.set("Coletando partidas de elo alto… " + summary());
        CounterCollector collector = new CounterCollector(riot.get());
        Task<Integer> task = new Task<>() {
            @Override
            protected Integer call() throws InterruptedException {
                int[] sinceSave = {0};
                int added = collector.collect(table, MATCHES_PER_RUN, ignored -> {
                    if (++sinceSave[0] >= SAVE_EVERY) {
                        sinceSave[0] = 0;
                        saveQuietly();
                    }
                    Platform.runLater(() -> {
                        message.set("Coletando partidas de elo alto… " + summary());
                        version.set(version.get() + 1);
                    });
                }, () -> stopRequested || isCancelled());
                saveQuietly();
                return added;
            }
        };
        task.setOnSucceeded(event -> finish(Status.IDLE, summary()));
        task.setOnFailed(event -> {
            saveQuietly();
            Throwable error = task.getException();
            String reason = error instanceof RiotApiException riotError ? riotError.reason().userMessage()
                    : "Falha ao coletar counters";
            finish(Status.FAILED, reason + " · " + summary());
        });
        Thread thread = new Thread(task, "coletar-counters");
        thread.setDaemon(true);
        thread.start();
    }

    /** Para depois da partida atual; o que já foi contado fica salvo. */
    public void stop() {
        stopRequested = true;
    }

    private void finish(Status newStatus, String text) {
        status.set(newStatus);
        message.set(text);
        version.set(version.get() + 1);
    }

    private void saveQuietly() {
        try {
            synchronized (table) {
                store.save(table);
            }
        } catch (RuntimeException e) {
            // Disco cheio ou sem permissão: a coleta continua só na memória
        }
    }

    private String summary() {
        NumberFormat format = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"));
        synchronized (table) {
            return format.format(table.matches()) + " partidas de Challenger · "
                    + format.format(table.duels()) + " confrontos";
        }
    }

}
