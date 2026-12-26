package io.github.matheusfreiresdev.pickdiff.client;

import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import tools.jackson.core.JacksonException;

/**
 * Pergunta ao cliente do League, uma vez por segundo, como está a seleção de
 * campeões. Só lê; nunca envia nada ao cliente.
 *
 * <p>Por que perguntar de tempos em tempos (polling) em vez de ouvir eventos
 * pelo WebSocket do cliente? É uma chamada local, barata, e o código fica bem
 * mais simples. Um segundo de atraso não muda nada num turno de 30 segundos.
 */
public class ChampSelectWatcher {

    public enum Status {
        /** Leitura desligada pelo jogador. */
        OFF,
        /** Cliente do League fechado (ou ainda abrindo). */
        CLIENT_CLOSED,
        /** Cliente aberto, mas fora da seleção de campeões. */
        WAITING,
        /** Na seleção de campeões: o draft está sendo lido. */
        IN_CHAMP_SELECT
    }

    private static final long INTERVAL_MS = 1000;

    private final LeagueClientApi api = new LeagueClientApi();
    private final ChampSelectParser parser = new ChampSelectParser();
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "ler-selecao-de-campeoes");
        thread.setDaemon(true); // não impede o app de fechar
        return thread;
    });

    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>(Status.OFF);
    /** Última sessão lida; continua aqui depois que a seleção acaba, para consulta. */
    private final ReadOnlyObjectWrapper<ChampSelectSnapshot> snapshot = new ReadOnlyObjectWrapper<>();

    private ScheduledFuture<?> task;
    private String lastJson;

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<ChampSelectSnapshot> snapshotProperty() {
        return snapshot.getReadOnlyProperty();
    }

    public void start() {
        if (task == null) {
            status.set(Status.CLIENT_CLOSED);
            task = executor.scheduleWithFixedDelay(this::poll, 0, INTERVAL_MS, TimeUnit.MILLISECONDS);
        }
    }

    public void stop() {
        if (task != null) {
            task.cancel(false);
            task = null;
        }
        lastJson = null;
        status.set(Status.OFF);
    }

    /** Roda na thread de leitura; o resultado volta para a thread da interface. */
    private void poll() {
        // O lockfile é lido toda vez: a porta e a senha mudam quando o cliente reinicia
        Optional<Lockfile> lockfile = Lockfile.find();
        if (lockfile.isEmpty()) {
            publish(Status.CLIENT_CLOSED, null);
            return;
        }
        try {
            Optional<String> json = api.champSelectSession(lockfile.get());
            if (json.isEmpty()) {
                publish(Status.WAITING, null);
                return;
            }
            if (json.get().equals(lastJson)) {
                publish(Status.IN_CHAMP_SELECT, null); // nada mudou desde a última leitura
                return;
            }
            lastJson = json.get();
            publish(Status.IN_CHAMP_SELECT, parser.parse(json.get()));
        } catch (IOException | JacksonException e) {
            publish(Status.CLIENT_CLOSED, null); // cliente fechando, reiniciando ou resposta incompleta
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void publish(Status newStatus, ChampSelectSnapshot newSnapshot) {
        Platform.runLater(() -> {
            if (task == null) {
                return; // desligado enquanto a leitura acontecia
            }
            status.set(newStatus);
            if (newSnapshot != null) {
                snapshot.set(newSnapshot);
            }
        });
    }
}
