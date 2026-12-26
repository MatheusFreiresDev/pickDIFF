package io.github.matheusfreiresdev.pickdiff.champion;

import io.github.matheusfreiresdev.pickdiff.ui.Toggles;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import javafx.css.PseudoClass;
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
 *
 * <p>Cada tela diz quais campeões estão indisponíveis (na Pool: "já está na
 * pool"; no Draft: banidos e escolhidos) e o que fazer com o escolhido.
 */
public class ChampionPickerPane extends VBox {

    private static final double ICON_SIZE = 48;
    private static final double CELL_WIDTH = 56;
    private static final double GAP = 8;

    /** Estado visual de célula: o CSS decide a aparência (.picker-cell:highlighted). */
    private static final PseudoClass HIGHLIGHTED = PseudoClass.getPseudoClass("highlighted");

    private final TextField search = new TextField();
    private final ToggleGroup classFilter = new ToggleGroup();
    private final ToggleButton allClasses;
    private final TilePane grid = new TilePane(GAP, GAP);
    private final Label emptyMessage = new Label("Nenhum campeão encontrado.");

    /** Campeão → célula, na ordem alfabética do catálogo. */
    private final Map<Champion, Cell> cells = new LinkedHashMap<>();

    /** Motivo de um campeão estar indisponível ("Na pool", "Banido"...); vazio = disponível. */
    private Function<Champion, Optional<String>> unavailableReason = champion -> Optional.empty();
    private Consumer<Champion> onPick = champion -> { };
    private Champion highlighted;

    public ChampionPickerPane() {
        super(8);

        search.setPromptText("Buscar campeão · Enter escolhe o destacado · Esc fecha");
        search.textProperty().addListener((observable, before, now) -> applyFilter());
        search.setOnAction(event -> pickHighlighted()); // Enter no campo de busca

        grid.setPrefTileWidth(CELL_WIDTH);
        ScrollPane scroll = new ScrollPane(grid);
        scroll.setFitToWidth(true); // a grade quebra linha na largura do painel
        scroll.getStyleClass().add("champion-grid");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        emptyMessage.getStyleClass().add("text-muted");
        emptyMessage.setVisible(false);
        emptyMessage.setManaged(false);

        FlowPane chips = new FlowPane(4, 4);
        allClasses = chip("Todos", null);
        chips.getChildren().add(allClasses);
        for (ChampionClass championClass : ChampionClass.values()) {
            chips.getChildren().add(chip(championClass.displayName(), championClass));
        }
        classFilter.selectToggle(allClasses);
        Toggles.keepSelection(classFilter);
        classFilter.selectedToggleProperty().addListener((observable, previous, current) -> applyFilter());

        getChildren().addAll(search, chips, emptyMessage, scroll);
    }

    /** Monta as células do catálogo. Chamado quando o catálogo termina de carregar. */
    public void setCatalog(ChampionCatalog catalog, ChampionIconLoader iconLoader) {
        cells.clear();
        for (Champion champion : catalog.champions()) {
            cells.put(champion, new Cell(champion, catalog.version(), iconLoader));
        }
        applyFilter();
    }

    /**
     * Prepara o seletor para um novo uso: limpa a busca, volta para "Todos" e
     * aplica a regra de indisponível desta tela.
     *
     * @param unavailableReason por que um campeão não pode ser escolhido agora; o texto
     *                          aparece no lugar do nome dele. Vazio = disponível.
     * @param onPick           o que fazer com o campeão escolhido
     */
    public void prepare(Function<Champion, Optional<String>> unavailableReason, Consumer<Champion> onPick) {
        this.unavailableReason = unavailableReason;
        this.onPick = onPick;
        search.clear();
        classFilter.selectToggle(allClasses);
        cells.values().forEach(Cell::refreshAvailability);
        applyFilter();
    }

    /** Coloca o cursor na busca (chamar depois que o painel estiver na tela). */
    public void focusSearch() {
        search.requestFocus();
    }

    private ToggleButton chip(String text, ChampionClass championClass) {
        ToggleButton chip = new ToggleButton(text);
        chip.setUserData(championClass); // null = "Todos"
        chip.setToggleGroup(classFilter);
        chip.getStyleClass().add("chip");
        return chip;
    }

    private void applyFilter() {
        ChampionClass selectedClass = (ChampionClass) classFilter.getSelectedToggle().getUserData();
        Predicate<Champion> byClass = selectedClass == null
                ? champion -> true // "Todos"
                : ChampionSearch.byClass(selectedClass);
        Predicate<Champion> filter = ChampionSearch.byText(search.getText()).and(byClass);

        List<Champion> visible = new ArrayList<>();
        for (Champion champion : cells.keySet()) {
            if (filter.test(champion)) {
                visible.add(champion);
            }
        }
        grid.getChildren().setAll(visible.stream().map(champion -> cells.get(champion).node).toList());

        // Destaca o primeiro disponível: é ele que o Enter escolhe
        highlight(visible.stream().filter(this::isAvailable).findFirst());

        boolean nothingFound = visible.isEmpty() && !cells.isEmpty();
        emptyMessage.setVisible(nothingFound);
        emptyMessage.setManaged(nothingFound);
    }

    private void highlight(Optional<Champion> champion) {
        if (highlighted != null && cells.containsKey(highlighted)) {
            cells.get(highlighted).node.pseudoClassStateChanged(HIGHLIGHTED, false);
        }
        highlighted = champion.orElse(null);
        champion.ifPresent(c -> cells.get(c).node.pseudoClassStateChanged(HIGHLIGHTED, true));
    }

    private boolean isAvailable(Champion champion) {
        return unavailableReason.apply(champion).isEmpty();
    }

    private void pickHighlighted() {
        if (highlighted != null) {
            onPick.accept(highlighted);
        }
    }

    /** Uma célula da grade: ícone + nome (ou o texto de indisponível). */
    private final class Cell {
        private final Champion champion;
        private final VBox node;
        private final Label name;

        Cell(Champion champion, String version, ChampionIconLoader iconLoader) {
            this.champion = champion;
            name = new Label(champion.name());
            name.getStyleClass().add("champion-cell-name");
            name.setMaxWidth(CELL_WIDTH); // nomes longos terminam em "…"

            node = new VBox(4, new ChampionIcon(champion, version, iconLoader, ICON_SIZE), name);
            node.setAlignment(Pos.TOP_CENTER);
            node.getStyleClass().add("picker-cell");
            node.setOnMouseClicked(event -> {
                if (isAvailable(champion)) {
                    onPick.accept(champion);
                }
            });
        }

        void refreshAvailability() {
            Optional<String> reason = unavailableReason.apply(champion);
            node.setDisable(reason.isPresent()); // :disabled no CSS esmaece a célula
            name.setText(reason.orElse(champion.name()));
        }
    }
}
