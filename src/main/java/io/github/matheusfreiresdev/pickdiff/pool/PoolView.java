package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalog;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogLoader;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIconLoader;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionPickerPane;
import javafx.concurrent.Task;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Tela da pool. Por enquanto só mostra o estado do catálogo de campeões
 * (Etapa 04); a pool em si chega na Etapa 05.
 */
public class PoolView extends VBox {

    private final ChampionCatalogLoader catalogLoader;
    private final ChampionIconLoader iconLoader;
    private final Label status = new Label();
    private final Button retry = new Button("Tentar de novo");
    private final ChampionPickerPane picker = new ChampionPickerPane();

    public PoolView(ChampionCatalogLoader catalogLoader, ChampionIconLoader iconLoader) {
        super(12);
        this.catalogLoader = catalogLoader;
        this.iconLoader = iconLoader;

        Label title = new Label("Pool");
        title.getStyleClass().add("screen-title");

        status.setWrapText(true);
        retry.setOnAction(event -> loadCatalog());

        // Provisório: na Etapa 05 o seletor sai daqui e passa a abrir num painel
        VBox.setVgrow(picker, Priority.ALWAYS);

        getChildren().addAll(title, status, retry, picker);
        loadCatalog();
    }

    /**
     * Baixa o catálogo numa thread separada. A interface continua respondendo
     * enquanto isso, e o resultado volta para a thread da interface.
     */
    private void loadCatalog() {
        showStatus("Carregando campeões…", "text-muted");
        retry.setVisible(false);
        retry.setManaged(false); // invisível e sem ocupar espaço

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

        picker.setCatalog(catalog, iconLoader);
    }

    private void showError() {
        showStatus("Não foi possível baixar os campeões. Verifique sua conexão com a internet.", "status-error");
        retry.setVisible(true);
        retry.setManaged(true);
    }

    private void showStatus(String text, String styleClass) {
        status.setText(text);
        status.getStyleClass().setAll("label", styleClass);
    }
}
