package io.github.matheusfreiresdev.pickdiff.champion;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.TilePane;
import javafx.scene.layout.VBox;

/**
 * Seletor de campeões: busca, filtro por classe e grade
 * (docs/design/componentes.md, seção 4).
 *
 * <p>As células são criadas uma vez só. Filtrar apenas troca quais delas
 * estão na grade: nenhum ícone é recriado nem baixado de novo.
 */
public class ChampionPickerPane extends VBox {

    private static final double ICON_SIZE = 48;
    private static final double CELL_WIDTH = 56;
    private static final double GAP = 8;

    private final TextField search = new TextField();
    private final ToggleGroup classFilter = new ToggleGroup();
    private final TilePane grid = new TilePane(GAP, GAP);
    private final Label emptyMessage = new Label("Nenhum campeão encontrado.");

    /** Campeão → célula, na ordem alfabética do catálogo. */
    private final Map<Champion, Node> cells = new LinkedHashMap<>();

    public ChampionPickerPane() {
        super(8);

        search.setPromptText("Buscar campeão");
        search.textProperty().addListener((observable, before, now) -> applyFilter());

        grid.setPrefTileWidth(CELL_WIDTH);
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true); // a grade quebra linha na largura da janela
        scroll.getStyleClass().add("champion-grid");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        emptyMessage.getStyleClass().add("text-muted");
        emptyMessage.setVisible(false);
        emptyMessage.setManaged(false);

        getChildren().addAll(search, classChips(), emptyMessage, scroll);
    }

    /** Monta as células do catálogo. Chamado quando o catálogo termina de carregar. */
    public void setCatalog(ChampionCatalog catalog, ChampionIconLoader iconLoader) {
        cells.clear();
        for (Champion champion : catalog.champions()) {
            cells.put(champion, cell(champion, catalog.version(), iconLoader));
        }
        applyFilter();
    }

    /** Chips "Todos" + uma por classe. Sempre há exatamente uma selecionada. */
    private FlowPane classChips() {
        List<ToggleButton> chips = new ArrayList<>();
        chips.add(chip("Todos", null));
        for (ChampionClass championClass : ChampionClass.values()) {
            chips.add(chip(championClass.displayName(), championClass));
        }
        classFilter.selectToggle(chips.getFirst());

        classFilter.selectedToggleProperty().addListener((observable, previous, current) -> {
            if (current == null) {
                previous.setSelected(true); // clicar na chip já ativa não deixa o filtro vazio
                return;
            }
            applyFilter();
        });

        FlowPane row = new FlowPane(4, 4);
        row.getChildren().addAll(chips);
        return row;
    }

    private ToggleButton chip(String text, ChampionClass championClass) {
        ToggleButton chip = new ToggleButton(text);
        chip.setUserData(championClass); // null = "Todos"
        chip.setToggleGroup(classFilter);
        chip.getStyleClass().add("chip");
        return chip;
    }

    private Node cell(Champion champion, String version, ChampionIconLoader iconLoader) {
        Label name = new Label(champion.name());
        name.getStyleClass().add("champion-cell-name");
        name.setMaxWidth(CELL_WIDTH); // nomes longos terminam em "…"

        VBox cell = new VBox(4, new ChampionIcon(champion, version, iconLoader, ICON_SIZE), name);
        cell.setAlignment(Pos.TOP_CENTER);
        return cell;
    }

    private void applyFilter() {
        ChampionClass selectedClass = (ChampionClass) classFilter.getSelectedToggle().getUserData();
        Predicate<Champion> byClass = selectedClass == null
                ? champion -> true // "Todos"
                : ChampionSearch.byClass(selectedClass);
        Predicate<Champion> filter = ChampionSearch.byText(search.getText()).and(byClass);

        List<Node> visible = cells.entrySet().stream()
                .filter(entry -> filter.test(entry.getKey()))
                .map(Map.Entry::getValue)
                .toList();
        grid.getChildren().setAll(visible);

        boolean nothingFound = visible.isEmpty() && !cells.isEmpty();
        emptyMessage.setVisible(nothingFound);
        emptyMessage.setManaged(nothingFound);
    }
}
