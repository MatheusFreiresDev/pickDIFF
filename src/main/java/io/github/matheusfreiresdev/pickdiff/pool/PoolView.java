package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalog;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogLoader;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIcon;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIconLoader;
import javafx.concurrent.Task;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;

/**
 * Tela da pool. Por enquanto só mostra o estado do catálogo de campeões
 * (Etapa 04); a pool em si chega na Etapa 05.
 */
public class PoolView extends VBox {

    private static final double ICON_SIZE = 48;
    private static final double GRID_GAP = 8;

    private final ChampionCatalogLoader catalogLoader;
    private final ChampionIconLoader iconLoader;
    private final Label status = new Label();
    private final Button retry = new Button("Tentar de novo");
    private final TilePane grid = new TilePane(GRID_GAP, GRID_GAP);

    public PoolView(ChampionCatalogLoader catalogLoader, ChampionIconLoader iconLoader) {
        super(12);
        this.catalogLoader = catalogLoader;
        this.iconLoader = iconLoader;

        Label title = new Label("Pool");
        title.getStyleClass().add("screen-title");

        status.setWrapText(true);
        retry.setOnAction(event -> loadCatalog());

        // Provisório: na Etapa 05 a grade vira o seletor de campeões
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true); // a grade quebra linha na largura da janela
        scroll.getStyleClass().add("champion-grid");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(title, status, retry, scroll);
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

        grid.getChildren().setAll(catalog.champions().stream()
                .map(champion -> new ChampionIcon(champion, catalog.version(), iconLoader, ICON_SIZE))
                .toList());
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
