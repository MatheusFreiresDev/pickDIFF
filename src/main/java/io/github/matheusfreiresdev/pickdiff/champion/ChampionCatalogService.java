package io.github.matheusfreiresdev.pickdiff.champion;

import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.concurrent.Task;

/**
 * O catálogo de campeões do app inteiro, carregado uma vez e compartilhado
 * entre as telas.
 *
 * <p>Expõe o catálogo e o estado do carregamento como <em>properties</em> do
 * JavaFX: cada tela registra um "ouvinte" e é avisada sozinha quando o
 * catálogo chega, sem que este serviço precise conhecer as telas.
 */
public class ChampionCatalogService {

    public enum Status { LOADING, READY, FAILED }

    private final ChampionCatalogLoader loader;

    // Wrapper: só esta classe altera; as telas recebem a versão somente leitura
    private final ReadOnlyObjectWrapper<ChampionCatalog> catalog = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyObjectWrapper<Status> status = new ReadOnlyObjectWrapper<>(Status.LOADING);

    public ChampionCatalogService(ChampionCatalogLoader loader) {
        this.loader = loader;
    }

    /** Catálogo atual; null até o primeiro carregamento dar certo. */
    public ReadOnlyObjectProperty<ChampionCatalog> catalogProperty() {
        return catalog.getReadOnlyProperty();
    }

    public ReadOnlyObjectProperty<Status> statusProperty() {
        return status.getReadOnlyProperty();
    }

    /**
     * Carrega numa thread separada. A interface continua respondendo enquanto
     * isso, e o resultado volta para a thread da interface.
     */
    public void load() {
        status.set(Status.LOADING);

        Task<ChampionCatalog> task = new Task<>() {
            @Override
            protected ChampionCatalog call() {
                return loader.load(); // roda fora da thread da interface
            }
        };
        // setOnSucceeded e setOnFailed já rodam na thread da interface
        task.setOnSucceeded(event -> {
            catalog.set(task.getValue());
            status.set(Status.READY);
        });
        task.setOnFailed(event -> status.set(Status.FAILED)); // mantém o catálogo anterior, se houver

        Thread thread = new Thread(task, "carregar-catalogo");
        thread.setDaemon(true); // não impede o app de fechar no meio do download
        thread.start();
    }
}
