package io.github.matheusfreiresdev.pickdiff.app;

import io.github.matheusfreiresdev.pickdiff.about.AboutView;
import io.github.matheusfreiresdev.pickdiff.draft.DraftView;
import io.github.matheusfreiresdev.pickdiff.pool.PoolView;
import java.util.EnumMap;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Estrutura principal: barra lateral à esquerda e a tela atual no centro.
 *
 * <p>Cada tela é criada uma única vez e reaproveitada. Assim, ao sair do Draft
 * e voltar, o que estava montado continua lá.
 */
public class MainWindow extends BorderPane {

    private static final double SIDEBAR_WIDTH = 56;
    private static final double NAV_BUTTON_SIZE = 40;

    private final Map<Screen, Node> views = new EnumMap<>(Screen.class);
    private final ToggleGroup navigation = new ToggleGroup();

    public MainWindow(Stage stage, WindowStateStore windowState) {
        ToggleButton draft = navButton(Screen.DRAFT);
        ToggleButton pool = navButton(Screen.POOL);
        ToggleButton about = navButton(Screen.ABOUT);
        ToggleButton alwaysOnTop = alwaysOnTopButton(stage, windowState);

        // Espaço elástico: empurra "Sobre" e "Sempre no topo" para o rodapé da barra
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox sidebar = new VBox(8, draft, pool, spacer, about, alwaysOnTop);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setAlignment(Pos.TOP_CENTER);
        sidebar.setPadding(new Insets(12, 0, 12, 0));
        sidebar.setMinWidth(SIDEBAR_WIDTH);
        sidebar.setPrefWidth(SIDEBAR_WIDTH);

        setLeft(sidebar);

        navigation.selectedToggleProperty().addListener((observable, previous, current) -> {
            // Num ToggleGroup, clicar no botão já selecionado o desmarca.
            // Na navegação sempre há uma tela ativa, então desfazemos isso.
            if (current == null) {
                previous.setSelected(true);
                return;
            }
            show((Screen) current.getUserData());
        });
        navigation.selectToggle(draft);
    }

    private ToggleButton navButton(Screen screen) {
        ToggleButton button = new ToggleButton(screen.title());
        button.setUserData(screen);
        button.setToggleGroup(navigation);
        button.setTooltip(new Tooltip(screen.title()));
        styleAsSidebarButton(button);
        return button;
    }

    /** Liga e desliga "sempre no topo" e guarda a escolha (RNF9). */
    private ToggleButton alwaysOnTopButton(Stage stage, WindowStateStore windowState) {
        ToggleButton button = new ToggleButton("Topo");
        button.setSelected(stage.isAlwaysOnTop());
        button.setTooltip(new Tooltip("Sempre no topo"));
        styleAsSidebarButton(button);

        button.selectedProperty().addListener((observable, wasOn, isOn) -> {
            stage.setAlwaysOnTop(isOn);
            windowState.saveAlwaysOnTop(isOn);
        });
        return button;
    }

    private static void styleAsSidebarButton(ToggleButton button) {
        button.getStyleClass().add("nav-button");
        button.setMinSize(NAV_BUTTON_SIZE, NAV_BUTTON_SIZE);
        button.setPrefSize(NAV_BUTTON_SIZE, NAV_BUTTON_SIZE);
    }

    private void show(Screen screen) {
        setCenter(views.computeIfAbsent(screen, MainWindow::createView));
    }

    private static Node createView(Screen screen) {
        Node view = switch (screen) {
            case DRAFT -> new DraftView();
            case POOL -> new PoolView();
            case ABOUT -> new AboutView();
        };
        BorderPane.setMargin(view, new Insets(16, 12, 16, 12));
        return view;
    }
}
