package io.github.matheusfreiresdev.pickdiff.app;

import io.github.matheusfreiresdev.pickdiff.about.AboutView;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogService;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIconLoader;
import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.history.MatchHistoryService;
import io.github.matheusfreiresdev.pickdiff.client.ChampSelectWatcher;
import io.github.matheusfreiresdev.pickdiff.counters.CounterService;
import java.util.Optional;
import io.github.matheusfreiresdev.pickdiff.pool.PoolStore;
import io.github.matheusfreiresdev.pickdiff.ui.PanelLayer;
import io.github.matheusfreiresdev.pickdiff.ui.Toggles;
import javafx.scene.layout.StackPane;
import io.github.matheusfreiresdev.pickdiff.draft.DraftView;
import io.github.matheusfreiresdev.pickdiff.pool.PoolView;
import java.util.EnumMap;
import java.util.Map;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

/**
 * Estrutura principal: barra lateral à esquerda e a tela atual no centro.
 *
 * <p>Cada tela é criada uma única vez, na abertura, e reaproveitada. Assim, ao
 * sair do Draft e voltar, o que estava montado continua lá.
 */
public class MainWindow extends BorderPane {

    private static final double SIDEBAR_WIDTH = 56;
    private static final double NAV_BUTTON_SIZE = 40;

    /** Ícone de alfinete do "sempre no topo" (grade 24×24). */
    private static final String PIN_ICON_PATH = "M9 4h6l-1 5 3 3H7l3-3-1-5zM12 12v8";

    private final Map<Screen, Node> views = new EnumMap<>(Screen.class);
    private final ToggleGroup navigation = new ToggleGroup();
    /** Centro da janela: a tela atual e, por cima dela, os painéis. */
    private final PanelLayer center = new PanelLayer();

    public MainWindow(Stage stage, WindowStateStore windowState, ChampionCatalogService catalogService,
                      ChampionIconLoader iconLoader, PoolStore poolStore, PoolStore.LoadResult savedPool,
                      MatchHistoryService matchHistory, CounterService counters,
                      Optional<ChampSelectWatcher> liveDraft) {
        views.put(Screen.DRAFT, withMargin(new DraftView(catalogService, iconLoader, savedPool.pool(),
                AttributesCatalog.loadEmbedded(), center, matchHistory, counters, liveDraft)));
        views.put(Screen.POOL, withMargin(new PoolView(catalogService, iconLoader, poolStore, savedPool, center,
                matchHistory, counters)));
        views.put(Screen.ABOUT, withMargin(new AboutView()));
        setCenter(center);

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

        Toggles.keepSelection(navigation); // sempre há uma tela ativa
        navigation.selectedToggleProperty().addListener((observable, previous, current) -> {
            if (current != null) {
                show((Screen) current.getUserData());
            }
        });
        navigation.selectToggle(draft);
    }

    private ToggleButton navButton(Screen screen) {
        ToggleButton button = new ToggleButton(screen.title(), icon(screen.iconPath()));
        button.setUserData(screen);
        button.setToggleGroup(navigation);
        button.setTooltip(new Tooltip(screen.title()));
        styleAsSidebarButton(button);
        return button;
    }

    /** Liga e desliga "sempre no topo" e guarda a escolha (RNF9). */
    private ToggleButton alwaysOnTopButton(Stage stage, WindowStateStore windowState) {
        ToggleButton button = new ToggleButton("Sempre no topo", icon(PIN_ICON_PATH));
        button.setSelected(stage.isAlwaysOnTop());
        button.setTooltip(new Tooltip("Sempre no topo"));
        styleAsSidebarButton(button);
        button.getStyleClass().add("pin-button");

        button.selectedProperty().addListener((observable, wasOn, isOn) -> {
            stage.setAlwaysOnTop(isOn);
            windowState.saveAlwaysOnTop(isOn);
        });
        return button;
    }

    /**
     * Botão quadrado só com ícone. O texto continua no botão (escondido por
     * GRAPHIC_ONLY) para leitores de tela saberem o nome dele.
     */
    private static void styleAsSidebarButton(ToggleButton button) {
        button.getStyleClass().add("nav-button");
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setMinSize(NAV_BUTTON_SIZE, NAV_BUTTON_SIZE);
        button.setPrefSize(NAV_BUTTON_SIZE, NAV_BUTTON_SIZE);
    }

    private static SVGPath icon(String path) {
        SVGPath icon = new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add("icon");
        return icon;
    }

    private void show(Screen screen) {
        center.setContent(views.get(screen)); // trocar de tela fecha o painel aberto
    }

    private static Node withMargin(Node view) {
        StackPane.setMargin(view, new Insets(16, 12, 16, 12));
        return view;
    }
}
