package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.Champion;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionClass;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIcon;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIconLoader;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.ui.Toggles;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Formulário de rota e domínio de um campeão da pool (mockup, quadro 5).
 *
 * <p>Só monta um {@link PoolEntry} válido e entrega a quem pediu: quem decide
 * se adiciona ou edita, e quem salva no disco, é a tela da pool.
 */
public class PoolEntryForm extends VBox {

    private static final double ICON_SIZE = 56;

    private final Champion champion;
    private final ToggleGroup mainLane = new ToggleGroup();
    private final ToggleGroup secondaryLane = new ToggleGroup();
    private final ToggleGroup mastery = new ToggleGroup();
    private final Button save = new Button("Salvar");
    private final Label error = new Label();

    /**
     * Os valores iniciais servem para a edição, ou para sugerir a rota
     * principal quando o usuário clicou em "Adicionar" dentro de um grupo.
     *
     * @param onSave recebe a entrada válida e devolve false se não conseguiu salvar
     */
    public PoolEntryForm(Champion champion, String version, ChampionIconLoader iconLoader,
                         Optional<Lane> initialMainLane, Optional<Lane> initialSecondaryLane, Mastery initialMastery,
                         Predicate<PoolEntry> onSave, Runnable onCancel) {
        super(18);
        this.champion = champion;

        // Rota principal: obrigatória, começa vazia se ninguém sugeriu
        FlowPane mainChips = new FlowPane(4, 4);
        for (Lane lane : Lane.values()) {
            mainChips.getChildren().add(chip(lane.displayName(), lane, mainLane));
        }
        Toggles.keepSelection(mainLane);

        // Rota secundária: "Nenhuma" + as 5 rotas; a igual à principal fica desabilitada
        FlowPane secondaryChips = new FlowPane(4, 4);
        ToggleButton none = chip("Nenhuma", null, secondaryLane);
        secondaryChips.getChildren().add(none);
        for (Lane lane : Lane.values()) {
            secondaryChips.getChildren().add(chip(lane.displayName(), lane, secondaryLane));
        }
        Toggles.keepSelection(secondaryLane);

        // Domínio: controle segmentado de 3 botões
        HBox masteryButtons = new HBox();
        masteryButtons.getStyleClass().add("segmented");
        for (Mastery level : Mastery.values()) {
            ToggleButton button = chip(level.displayName(), level, mastery);
            button.getStyleClass().setAll("toggle-button", "segment");
            button.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(button, Priority.ALWAYS);
            masteryButtons.getChildren().add(button);
        }
        Toggles.keepSelection(mastery);

        // Valores iniciais
        select(mainLane, initialMainLane.orElse(null));
        select(secondaryLane, initialSecondaryLane.orElse(null));
        select(mastery, initialMastery);
        mainLane.selectedToggleProperty().addListener((observable, before, now) -> syncSecondaryWithMain());
        syncSecondaryWithMain();

        // Salvar só fica disponível com a rota principal escolhida
        save.getStyleClass().add("button-primary");
        save.disableProperty().bind(mainLane.selectedToggleProperty().isNull());
        save.setDefaultButton(true); // Enter também salva
        save.setOnAction(event -> {
            if (!onSave.test(entry())) {
                showError("Não foi possível salvar a pool no disco. Tente de novo.");
            }
        });
        Button cancel = new Button("Cancelar");
        cancel.setOnAction(event -> onCancel.run());

        error.getStyleClass().add("status-error");
        error.setWrapText(true);
        error.setVisible(false);
        error.setManaged(false);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        HBox actions = new HBox(8, cancel, save);
        actions.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(
                championHeader(version, iconLoader),
                field("Rota principal *", mainChips),
                field("Rota secundária", secondaryChips),
                field("Domínio", masteryButtons),
                spacer, error, actions);
    }

    /** Mostra um erro de gravação sem fechar o formulário. */
    private void showError(String message) {
        error.setText(message);
        error.setVisible(true);
        error.setManaged(true);
    }

    /** O botão de rota secundária igual à principal fica desabilitado; se estava marcado, volta para "Nenhuma". */
    private void syncSecondaryWithMain() {
        Lane main = selected(mainLane);
        for (var toggle : secondaryLane.getToggles()) {
            ToggleButton button = (ToggleButton) toggle;
            boolean sameAsMain = main != null && main == button.getUserData();
            button.setDisable(sameAsMain);
            if (sameAsMain && button.isSelected()) {
                select(secondaryLane, null);
            }
        }
    }

    private PoolEntry entry() {
        return new PoolEntry(champion.id(), selected(mainLane),
                Optional.ofNullable(selected(secondaryLane)), selected(mastery));
    }

    private Node championHeader(String version, ChampionIconLoader iconLoader) {
        Label name = new Label(champion.name());
        name.getStyleClass().add("form-champion-name");
        Label classes = new Label(champion.classes().stream().sorted()
                .map(ChampionClass::displayName).collect(Collectors.joining(" · ")));
        classes.getStyleClass().add("text-muted");

        HBox header = new HBox(12, new ChampionIcon(champion, version, iconLoader, ICON_SIZE), new VBox(2, name, classes));
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }

    private static Node field(String label, Node control) {
        Label title = new Label(label);
        title.getStyleClass().add("field-label");
        return new VBox(6, title, control);
    }

    private static ToggleButton chip(String text, Object value, ToggleGroup group) {
        ToggleButton chip = new ToggleButton(text);
        chip.setUserData(value);
        chip.setToggleGroup(group);
        chip.getStyleClass().add("chip");
        return chip;
    }

    /** Marca o botão cujo valor é {@code value} (null = "Nenhuma" ou nada marcado). */
    private static void select(ToggleGroup group, Object value) {
        group.getToggles().stream()
                .filter(toggle -> toggle.getUserData() == value)
                .findFirst()
                .ifPresentOrElse(group::selectToggle, () -> group.selectToggle(null));
    }

    @SuppressWarnings("unchecked")
    private static <T> T selected(ToggleGroup group) {
        return group.getSelectedToggle() == null ? null : (T) group.getSelectedToggle().getUserData();
    }
}
