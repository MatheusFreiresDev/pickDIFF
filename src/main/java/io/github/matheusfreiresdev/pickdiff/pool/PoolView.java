package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalog;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogLoader;
import javafx.concurrent.Task;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Tela da pool. Por enquanto só mostra o estado do catálogo de campeões
 * (Etapa 04); a pool em si chega na Etapa 05.
 */
public class PoolView extends VBox {

    private final ChampionCatalogLoader catalogLoader;
    private final Label status = new Label();
    private final Button retry = new Button("Tentar de novo");

    public PoolView(ChampionCatalogLoader catalogLoader) {
        super(12);
        this.catalogLoader = catalogLoader;

        Label title = new Label("Pool");
        title.getStyleClass().add("screen-title");

        status.setWrapText(true);
        retry.setOnAction(event -> loadCatalog());

        getChildren().addAll(title, status, retry);
        loadCatalog();
    }

    /**
     * Baixa o catálogo numa thread separada. A interface continua respondendo
     * enquanto isso, e o resultado volta para a thread da interface.
     */
    private void loadCatalog() {
        showStatus("Carregando campeões…", "text-muted");
        retry.setVisible(false);

        Task<ChampionCatalog> task = new Task<>() {
            @Override
            protected ChampionCatalog call() {
                return catalogLoader.load(); // roda fora da thread da interface
            }
        };
        // setOnSucceeded e setOnFailed já rodam na thread da interface
        task.setOnSucceeded(event -> showCatalog(task.getValue()));
        task.setOnFailed(event -> showError());

        Thread thread = new Thread(task, "carregar-catalogo");
        thread.setDaemon(true); // não impede o app de fechar no meio do download
        thread.start();
    }

    private void showCatalog(ChampionCatalog catalog) {
        int count = catalog.champions().size();
        if (catalog.offline()) {
            showStatus("Sem conexão. Usando os dados salvos: " + count + " campeões, versão " + catalog.version() + ".",
                    "status-warning");
        } else {
            showStatus(count + " campeões · versão " + catalog.version(), "text-muted");
        }
    }

    private void showError() {
        showStatus("Não foi possível baixar os campeões. Verifique sua conexão com a internet.", "status-error");
        retry.setVisible(true);
    }

    private void showStatus(String text, String styleClass) {
        status.setText(text);
        status.getStyleClass().setAll("label", styleClass);
    }
}
