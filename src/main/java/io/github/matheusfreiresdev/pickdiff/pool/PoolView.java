package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.Champion;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalog;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogService;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogService.Status;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIcon;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIconLoader;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.ui.DotMeter;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Tela da pool: campeões agrupados pela rota principal (mockup, quadro 3).
 *
 * <p>Ela não carrega o catálogo: só observa o {@link ChampionCatalogService}
 * e se redesenha quando ele muda.
 */
public class PoolView extends VBox {

    private static final double ICON_SIZE = 32;

    private final ChampionCatalogService catalogService;
    private final ChampionIconLoader iconLoader;
    private final Pool pool;

    private final Label summary = new Label();
    private final Label catalogStatus = new Label();
    private final Button retry = new Button("Tentar de novo");
    private final VBox groups = new VBox(16);

    public PoolView(ChampionCatalogService catalogService, ChampionIconLoader iconLoader,
                    PoolStore poolStore, PoolStore.LoadResult savedPool) {
        super(12);
        this.catalogService = catalogService;
        this.iconLoader = iconLoader;
        this.pool = savedPool.pool();
        // poolStore será usado para salvar ao adicionar, editar e remover (5.4 e 5.5)

        Label title = new Label("Pool");
        title.getStyleClass().add("screen-title");
        summary.getStyleClass().add("text-muted");

        catalogStatus.setWrapText(true);
        retry.setOnAction(event -> catalogService.load());

        ScrollPane scroll = new ScrollPane(groups);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("champion-grid");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(title, summary, catalogStatus, retry);
        savedPool.backup().ifPresent(backup -> getChildren().add(backupNotice(backup.toString())));
        getChildren().addAll(scroll, legend());

        // Observadores: quando o catálogo ou o estado mudam, a tela se atualiza sozinha
        catalogService.catalogProperty().addListener((observable, before, now) -> refresh());
        catalogService.statusProperty().addListener((observable, before, now) -> refresh());
        refresh();
    }

    /** Redesenha tudo a partir da pool e do catálogo atuais. */
    private void refresh() {
        showCatalogStatus();

        int lanesUsed = (int) pool.byMainLane().values().stream().filter(list -> !list.isEmpty()).count();
        summary.setText(countText(pool.size(), lanesUsed));
        setShown(summary, !pool.isEmpty()); // um Label vazio ainda ocupa uma linha

        if (pool.isEmpty()) {
            groups.getChildren().setAll(emptyState());
            return;
        }
        ChampionCatalog catalog = catalogService.catalogProperty().get();
        groups.getChildren().clear();
        for (Map.Entry<Lane, List<PoolEntry>> group : pool.byMainLane().entrySet()) {
            groups.getChildren().add(laneGroup(group.getKey(), group.getValue(), catalog));
        }
    }

    private Node laneGroup(Lane lane, List<PoolEntry> entries, ChampionCatalog catalog) {
        Label name = new Label(lane.displayName().toUpperCase());
        Label count = new Label(String.valueOf(entries.size()));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(name, spacer, count);
        header.getStyleClass().add("pool-group-header");

        VBox group = new VBox(2, header);
        if (entries.isEmpty()) {
            Label empty = new Label("Nenhum campeão nesta rota");
            empty.getStyleClass().add("pool-empty-lane");
            empty.setMaxWidth(Double.MAX_VALUE);
            group.getChildren().add(empty);
        }
        for (PoolEntry entry : entries) {
            group.getChildren().add(row(entry, catalog));
        }
        return group;
    }

    private Node row(PoolEntry entry, ChampionCatalog catalog) {
        Optional<Champion> champion = catalog == null ? Optional.empty() : catalog.find(entry.championId());

        // Sem catálogo (ou campeão desconhecido): mostra o id e só as iniciais
        Node icon = champion
                .<Node>map(c -> new ChampionIcon(c, catalog.version(), iconLoader, ICON_SIZE))
                .orElseGet(() -> new ChampionIcon(entry.championId(), ICON_SIZE));
        Label name = new Label(champion.map(Champion::name).orElse(entry.championId()));
        name.getStyleClass().add("pool-row-name");
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);

        HBox row = new HBox(10, icon, name);
        row.getStyleClass().add("pool-row");
        row.setAlignment(Pos.CENTER_LEFT);
        entry.secondaryLane().ifPresent(lane -> {
            Label tag = new Label("+ " + lane.displayName());
            tag.getStyleClass().add("lane-tag");
            row.getChildren().add(tag);
        });
        DotMeter mastery = new DotMeter(entry.mastery().level(), Mastery.values().length);
        row.getChildren().add(mastery);
        return row;
    }

    private Node emptyState() {
        Label title = new Label("Sua pool está vazia");
        title.getStyleClass().add("empty-title");
        Label text = new Label("Adicione os campeões que você joga.");
        text.getStyleClass().add("text-muted");

        VBox box = new VBox(6, title, text);
        box.setAlignment(Pos.CENTER);
        box.setMinHeight(240);
        return box;
    }

    /** Legenda do rodapé: ●●● Main ●●○ Confortável ●○○ Aprendendo. */
    private Node legend() {
        HBox legend = new HBox(12);
        legend.setAlignment(Pos.CENTER_LEFT);
        for (Mastery mastery : List.of(Mastery.MAIN, Mastery.COMFORTABLE, Mastery.LEARNING)) {
            Label label = new Label(mastery.displayName());
            label.getStyleClass().add("legend-label");
            HBox item = new HBox(5, new DotMeter(mastery.level(), Mastery.values().length), label);
            item.setAlignment(Pos.CENTER_LEFT);
            legend.getChildren().add(item);
        }
        return legend;
    }

    private Node backupNotice(String backupPath) {
        Label notice = new Label("Sua pool anterior estava ilegível. Ela foi guardada em " + backupPath
                + " e uma pool nova foi iniciada.");
        notice.setWrapText(true);
        notice.getStyleClass().add("status-warning");
        return notice;
    }

    private void showCatalogStatus() {
        Status status = catalogService.statusProperty().get();
        ChampionCatalog catalog = catalogService.catalogProperty().get();

        String text = switch (status) {
            case LOADING -> "Carregando campeões…";
            case FAILED -> "Não foi possível baixar os campeões. Verifique sua conexão com a internet.";
            case READY -> catalog.offline()
                    ? "Sem conexão. Usando os dados salvos da versão " + catalog.version() + "."
                    : "";
        };
        catalogStatus.setText(text);
        catalogStatus.getStyleClass().setAll("label", switch (status) {
            case LOADING -> "text-muted";
            case FAILED -> "status-error";
            case READY -> "status-warning";
        });
        setShown(catalogStatus, !text.isEmpty());
        setShown(retry, status == Status.FAILED);
    }

    static String countText(int champions, int lanes) {
        return champions + (champions == 1 ? " campeão" : " campeões")
                + " em " + lanes + (lanes == 1 ? " rota" : " rotas");
    }

    /** Invisível e sem ocupar espaço (managed = false). */
    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }
}
