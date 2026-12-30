package io.github.matheusfreiresdev.pickdiff;

import io.github.matheusfreiresdev.pickdiff.app.MainWindow;
import io.github.matheusfreiresdev.pickdiff.app.WindowBounds;
import io.github.matheusfreiresdev.pickdiff.app.WindowStateStore;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCache;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogLoader;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogService;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIconLoader;
import io.github.matheusfreiresdev.pickdiff.champion.DataDragonClient;
import io.github.matheusfreiresdev.pickdiff.client.ChampSelectWatcher;
import io.github.matheusfreiresdev.pickdiff.counters.CounterService;
import io.github.matheusfreiresdev.pickdiff.counters.CounterStore;
import io.github.matheusfreiresdev.pickdiff.history.MatchHistoryService;
import io.github.matheusfreiresdev.pickdiff.history.MatchHistoryStore;
import io.github.matheusfreiresdev.pickdiff.history.RiotApiClient;
import io.github.matheusfreiresdev.pickdiff.history.RiotSource;
import io.github.matheusfreiresdev.pickdiff.pool.PoolStore;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import javafx.application.Application;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;

/**
 * Ponto de entrada do PickDiff.
 *
 * <p>O JavaFX controla o ciclo de vida: {@link #launch} inicia o toolkit,
 * cria uma instância desta classe e chama {@link #start} na thread da interface.
 */
public class PickDiffApp extends Application {

    /** Tamanho da área de conteúdo definido no design (docs/design/fluxos.md, D1). */
    private static final double CONTENT_WIDTH = 480;
    private static final double CONTENT_HEIGHT = 720;
    private static final double MIN_HEIGHT = 600;

    private final WindowStateStore windowState = new WindowStateStore();

    @Override
    public void start(Stage stage) {
        // Antes da MainWindow: o botão "sempre no topo" lê o estado atual da janela
        stage.setAlwaysOnTop(windowState.loadAlwaysOnTop());

        // Aqui o app é "montado": cada peça recebe as dependências de que precisa
        DataDragonClient dataDragon = new DataDragonClient();
        ChampionCache cache = new ChampionCache(cacheDirectory());
        ChampionCatalogService catalogService = new ChampionCatalogService(new ChampionCatalogLoader(dataDragon, cache));

        // A pool é um arquivo pequeno e local: ler aqui mesmo, na thread da interface, é instantâneo
        PoolStore poolStore = new PoolStore(dataDirectory().resolve("pool.json"));
        PoolStore.LoadResult savedPool = poolStore.load();

        // Sem a variável PICKDIFF_RIOT_KEY (ex.: no PC de um amigo), o app funciona sem as partidas
        Optional<RiotSource> riot = RiotApiClient.fromEnvironment().map(client -> client);
        MatchHistoryService matchHistory = new MatchHistoryService(
                riot, new MatchHistoryStore(dataDirectory().resolve("matches.json")));
        // Counters de elo alto: a mesma chave, outro arquivo
        CounterService counters = new CounterService(riot, new CounterStore(dataDirectory().resolve("counters.json")));

        // Leitura da seleção de campeões (LCU): só com -Dpickdiff.liveDraft=true, ligado no
        // mvnw javafx:run. O pacote para amigos não liga, enquanto a Riot não responder
        // sobre a LCU (docs/pesquisa-riot.md, 3.1)
        Optional<ChampSelectWatcher> liveDraft = Boolean.getBoolean("pickdiff.liveDraft")
                ? Optional.of(new ChampSelectWatcher())
                : Optional.empty();

        MainWindow root = new MainWindow(stage, windowState, catalogService,
                new ChampionIconLoader(dataDragon, cache), poolStore, savedPool, matchHistory, counters, liveDraft);
        catalogService.load();

        Scene scene = new Scene(root, CONTENT_WIDTH, CONTENT_HEIGHT);
        scene.getStylesheets().add(PickDiffApp.class.getResource("theme.css").toExternalForm());

        stage.setTitle("PickDiff");
        // Ícone da janela e da barra de tarefas; o Windows escolhe o tamanho que precisar
        for (int size : new int[] {16, 32, 64, 256}) {
            stage.getIcons().add(new Image(PickDiffApp.class
                    .getResource("icons/pickdiff-" + size + ".png").toExternalForm()));
        }
        stage.setScene(scene);
        stage.setMinWidth(CONTENT_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);

        restoreBounds(stage);
        stage.setOnHiding(event -> saveBounds(stage));

        stage.show();
    }

    /** Volta para a última posição, se ela ainda estiver visível num monitor conectado. */
    private void restoreBounds(Stage stage) {
        windowState.loadBounds()
                .filter(bounds -> bounds.isReachableOn(connectedScreens()))
                .ifPresentOrElse(bounds -> {
                    stage.setX(bounds.x());
                    stage.setY(bounds.y());
                    stage.setWidth(bounds.width());
                    stage.setHeight(bounds.height());
                }, stage::centerOnScreen);
    }

    /** Minimizada ou maximizada, a posição não representa onde o usuário deixou a janela. */
    private void saveBounds(Stage stage) {
        if (stage.isIconified() || stage.isMaximized()) {
            return;
        }
        windowState.saveBounds(new WindowBounds(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight()));
    }

    /**
     * Pasta do cache: %LOCALAPPDATA%\PickDiff\cache, o lugar padrão do Windows
     * para dados que o app pode baixar de novo.
     */
    private static Path cacheDirectory() {
        String localAppData = System.getenv("LOCALAPPDATA");
        Path base = localAppData != null ? Path.of(localAppData) : Path.of(System.getProperty("user.home"));
        return base.resolve("PickDiff").resolve("cache");
    }

    /**
     * Pasta dos dados do usuário: %APPDATA%\PickDiff. Diferente do cache, o que
     * fica aqui não pode ser baixado de novo.
     */
    private static Path dataDirectory() {
        String appData = System.getenv("APPDATA");
        Path base = appData != null ? Path.of(appData) : Path.of(System.getProperty("user.home"));
        return base.resolve("PickDiff");
    }

    /** Área útil de cada monitor (sem a barra de tarefas). */
    private static List<WindowBounds> connectedScreens() {
        return Screen.getScreens().stream()
                .map(Screen::getVisualBounds)
                .map(PickDiffApp::toWindowBounds)
                .toList();
    }

    private static WindowBounds toWindowBounds(Rectangle2D rect) {
        return new WindowBounds(rect.getMinX(), rect.getMinY(), rect.getWidth(), rect.getHeight());
    }

    public static void main(String[] args) {
        launch(args);
    }
}
