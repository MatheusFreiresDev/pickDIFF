package io.github.matheusfreiresdev.pickdiff.pool;

import io.github.matheusfreiresdev.pickdiff.champion.Champion;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalog;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogService;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogService.Status;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIcon;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIconLoader;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionPickerPane;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.counters.CounterService;
import io.github.matheusfreiresdev.pickdiff.history.MatchHistory;
import io.github.matheusfreiresdev.pickdiff.history.MatchHistoryService;
import io.github.matheusfreiresdev.pickdiff.history.PlayerStats;
import io.github.matheusfreiresdev.pickdiff.history.RiotApiClient;
import io.github.matheusfreiresdev.pickdiff.history.RiotId;
import io.github.matheusfreiresdev.pickdiff.ui.DotMeter;
import io.github.matheusfreiresdev.pickdiff.ui.PanelLayer;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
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
    private final PoolStore poolStore;
    private final PanelLayer panels;
    private final MatchHistoryService matchHistory;

    private final Label summary = new Label();
    private final Label catalogStatus = new Label();
    private final Button retry = new Button("Tentar de novo");
    private final Button add = new Button("+ Adicionar");
    private final VBox groups = new VBox(16);
    /** Criado uma vez e reaproveitado a cada abertura: os 173 ícones não são recriados. */
    private final ChampionPickerPane picker = new ChampionPickerPane();
    private final TextField riotIdField = new TextField();
    private final Button updateMatches = new Button("Atualizar partidas");
    private final Label historyStatus = new Label();
    private final CounterService counters;
    private final Button collectCounters = new Button("Coletar counters");
    private final Label countersStatus = new Label();

    public PoolView(ChampionCatalogService catalogService, ChampionIconLoader iconLoader,
                    PoolStore poolStore, PoolStore.LoadResult savedPool, PanelLayer panels,
                    MatchHistoryService matchHistory, CounterService counters) {
        super(12);
        this.catalogService = catalogService;
        this.iconLoader = iconLoader;
        this.pool = savedPool.pool();
        this.poolStore = poolStore;
        this.panels = panels;
        this.matchHistory = matchHistory;
        this.counters = counters;

        Label title = new Label("Pool");
        title.getStyleClass().add("screen-title");
        summary.getStyleClass().add("text-muted");

        // Sem catálogo não há o que escolher: o botão espera ele chegar
        add.getStyleClass().add("button-primary");
        add.setOnAction(event -> openPicker(Optional.empty()));
        add.disableProperty().bind(catalogService.catalogProperty().isNull());
        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox header = new HBox(title, headerSpacer, add);
        header.setAlignment(Pos.CENTER_LEFT);

        catalogStatus.setWrapText(true);
        retry.setOnAction(event -> catalogService.load());

        ScrollPane scroll = new ScrollPane(groups);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("champion-grid");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        getChildren().addAll(header, summary, historyBar(), historyStatus, countersBar(), catalogStatus, retry);
        savedPool.backup().ifPresent(backup -> getChildren().add(backupNotice(backup.toString())));
        getChildren().addAll(scroll, legend());

        // Observadores: quando o catálogo ou o estado mudam, a tela se atualiza sozinha
        catalogService.catalogProperty().addListener((observable, before, now) -> {
            picker.setCatalog(now, iconLoader);
            refresh();
        });
        catalogService.statusProperty().addListener((observable, before, now) -> refresh());
        matchHistory.historyProperty().addListener((observable, before, now) -> refresh());
        matchHistory.statusProperty().addListener((observable, before, now) -> showHistoryStatus());
        matchHistory.messageProperty().addListener((observable, before, now) -> showHistoryStatus());
        showHistoryStatus();
        refresh();
    }

    /** Riot ID + "Atualizar partidas": traz o desempenho real de cada campeão da pool. */
    private Node historyBar() {
        riotIdField.setPromptText("Seu Riot ID: Nome#TAG");
        MatchHistory saved = matchHistory.historyProperty().get();
        if (saved != null) {
            riotIdField.setText(saved.riotId());
        }
        riotIdField.setOnAction(event -> updateMatches()); // Enter no campo também atualiza
        updateMatches.setOnAction(event -> updateMatches());

        boolean noKey = matchHistory.statusProperty().get() == MatchHistoryService.Status.NO_KEY;
        riotIdField.setDisable(noKey);
        updateMatches.disableProperty().bind(
                matchHistory.statusProperty().isEqualTo(MatchHistoryService.Status.LOADING).or(
                        matchHistory.statusProperty().isEqualTo(MatchHistoryService.Status.NO_KEY)));

        HBox.setHgrow(riotIdField, Priority.ALWAYS);
        HBox bar = new HBox(8, riotIdField, updateMatches);
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    /**
     * Coleta de counters: partidas de Challenger do BR pela Riot API. Leva uns
     * 15 minutos por rodada; o botão também serve para parar.
     */
    private Node countersBar() {
        countersStatus.getStyleClass().add("legend-label");
        countersStatus.setWrapText(true);
        HBox.setHgrow(countersStatus, Priority.ALWAYS);
        countersStatus.setMaxWidth(Double.MAX_VALUE);
        collectCounters.setTooltip(new Tooltip("Baixa partidas de Challenger e conta quem vence quem em cada rota"));
        collectCounters.setOnAction(event -> {
            if (counters.statusProperty().get() == CounterService.Status.COLLECTING) {
                counters.stop();
            } else {
                counters.start();
            }
        });
        counters.statusProperty().addListener((observable, before, now) -> showCountersStatus());
        counters.messageProperty().addListener((observable, before, now) -> showCountersStatus());
        showCountersStatus();
        HBox bar = new HBox(8, countersStatus, collectCounters);
        bar.setAlignment(Pos.CENTER_LEFT);
        return bar;
    }

    private void showCountersStatus() {
        CounterService.Status status = counters.statusProperty().get();
        collectCounters.setText(status == CounterService.Status.COLLECTING ? "Parar" : "Coletar counters");
        collectCounters.setDisable(status == CounterService.Status.NO_KEY);
        countersStatus.setText(status == CounterService.Status.NO_KEY
                ? "Counters de elo alto precisam da chave da Riot."
                : "Counters: " + counters.messageProperty().get());
    }

    private void updateMatches() {
        Optional<RiotId> riotId = RiotId.parse(riotIdField.getText());
        if (riotId.isEmpty()) {
            historyStatus.setText("Digite o Riot ID no formato Nome#TAG.");
            historyStatus.getStyleClass().setAll("label", "status-error");
            setShown(historyStatus, true);
            return;
        }
        matchHistory.refresh(riotId.get());
    }

    private void showHistoryStatus() {
        MatchHistoryService.Status status = matchHistory.statusProperty().get();
        String text = status == MatchHistoryService.Status.NO_KEY
                ? "Para ver suas partidas, salve a chave da Riot na variável " + RiotApiClient.KEY_VARIABLE
                  + " e reabra o app."
                : matchHistory.messageProperty().get();
        historyStatus.setText(text);
        historyStatus.setWrapText(true);
        historyStatus.getStyleClass().setAll("label",
                status == MatchHistoryService.Status.FAILED ? "status-error" : "text-muted");
        setShown(historyStatus, !text.isEmpty());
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
        PlayerStats stats = matchHistory.stats(catalog);
        groups.getChildren().clear();
        for (Map.Entry<Lane, List<PoolEntry>> group : pool.byMainLane().entrySet()) {
            groups.getChildren().add(laneGroup(group.getKey(), group.getValue(), catalog, stats));
        }
    }

    private Node laneGroup(Lane lane, List<PoolEntry> entries, ChampionCatalog catalog, PlayerStats stats) {
        Label name = new Label(lane.displayName().toUpperCase());
        Label count = new Label(String.valueOf(entries.size()));
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(name, spacer, count);
        header.getStyleClass().add("pool-group-header");

        VBox group = new VBox(2, header);
        if (entries.isEmpty()) {
            // "Adicionar" daqui já abre o formulário com esta rota escolhida
            Hyperlink addHere = new Hyperlink("Adicionar");
            addHere.setOnAction(event -> openPicker(Optional.of(lane)));
            addHere.disableProperty().bind(catalogService.catalogProperty().isNull());
            HBox empty = new HBox(new Label("Nenhum campeão nesta rota ·"), addHere);
            empty.setAlignment(Pos.CENTER_LEFT);
            empty.getStyleClass().add("pool-empty-lane");
            group.getChildren().add(empty);
        }
        for (PoolEntry entry : entries) {
            group.getChildren().add(row(entry, catalog, stats));
        }
        return group;
    }

    private Node row(PoolEntry entry, ChampionCatalog catalog, PlayerStats stats) {
        Optional<Champion> champion = catalog == null ? Optional.empty() : catalog.find(entry.championId());

        // Sem catálogo (ou campeão desconhecido): mostra o id e só as iniciais
        Node icon = champion
                .<Node>map(c -> new ChampionIcon(c, catalog.version(), iconLoader, ICON_SIZE))
                .orElseGet(() -> new ChampionIcon(entry.championId(), ICON_SIZE));
        Label name = new Label(champion.map(Champion::name).orElse(entry.championId()));
        name.getStyleClass().add("pool-row-name");
        // Nome e, embaixo, o desempenho real: numa linha própria, para caber em 480 px
        VBox nameBox = new VBox(1, name);
        stats.champion(entry.championId()).ifPresent(record -> {
            Label line = new Label(statsText(record));
            line.getStyleClass().add("row-stats");
            nameBox.getChildren().add(line);
        });
        nameBox.setAlignment(Pos.CENTER_LEFT);
        nameBox.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(nameBox, Priority.ALWAYS);

        // Informação: "+ rota secundária" e o domínio
        HBox info = new HBox(10);
        info.setAlignment(Pos.CENTER_RIGHT);
        info.getStyleClass().add("row-info");
        entry.secondaryLane().ifPresent(lane -> {
            Label tag = new Label("+ " + lane.displayName());
            tag.getStyleClass().add("lane-tag");
            info.getChildren().add(tag);
        });
        info.getChildren().add(new DotMeter(entry.mastery().level(), Mastery.values().length));

        // Ações: no mesmo lugar, aparecem no lugar da informação (mockup, quadro 3).
        // Quem troca uma pela outra é o CSS, com :hover e :focus-within; assim os
        // botões continuam alcançáveis pelo Tab, o que não aconteceria com setVisible(false).
        Button edit = new Button("Editar");
        edit.getStyleClass().add("row-button");
        edit.setOnAction(event -> champion.ifPresent(c -> openEditForm(c, entry)));
        edit.setDisable(champion.isEmpty()); // sem catálogo não há como montar o formulário
        Button remove = new Button("Remover");
        remove.getStyleClass().addAll("row-button", "row-button-danger");
        remove.setOnAction(event -> confirmRemoval(entry, name.getText()));
        HBox actions = new HBox(6, edit, remove);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.getStyleClass().add("row-actions");

        StackPane trailing = new StackPane(info, actions);
        trailing.setAlignment(Pos.CENTER_RIGHT);

        HBox row = new HBox(10, icon, nameBox, trailing);
        row.getStyleClass().add("pool-row");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /** Passo 1: escolher o campeão (mockup, quadro 4). */
    private void openPicker(Optional<Lane> suggestedLane) {
        picker.prepare(champion -> pool.contains(champion.id()) ? Optional.of("Na pool") : Optional.empty(),
                champion -> openForm(champion, suggestedLane));
        VBox.setVgrow(picker, Priority.ALWAYS);
        panels.open(new VBox(12, PanelLayer.header("Adicionar campeão", panels::close), picker));
        // O foco só funciona depois que o painel entra na tela
        Platform.runLater(picker::focusSearch);
    }

    /** Passo 2: rotas e domínio (mockup, quadro 5). */
    private void openForm(Champion champion, Optional<Lane> suggestedLane) {
        showForm("Adicionar à pool", new PoolEntryForm(champion, version(), iconLoader,
                suggestedLane, Optional.empty(), Mastery.COMFORTABLE,
                entry -> saveChange(next -> next.add(entry)), panels::close));
    }

    /** O mesmo formulário, já preenchido com o que está na pool. */
    private void openEditForm(Champion champion, PoolEntry current) {
        showForm("Editar na pool", new PoolEntryForm(champion, version(), iconLoader,
                Optional.of(current.mainLane()), current.secondaryLane(), current.mastery(),
                entry -> saveChange(next -> next.update(entry)), panels::close));
    }

    private void showForm(String title, PoolEntryForm form) {
        VBox.setVgrow(form, Priority.ALWAYS);
        panels.open(new VBox(18, PanelLayer.header(title, panels::close), form));
    }

    /** Confirmação pequena, no próprio painel: remover é a única ação que perde dados. */
    private void confirmRemoval(PoolEntry entry, String championName) {
        Label question = new Label("Remover " + championName + " da pool?");
        question.getStyleClass().add("form-champion-name");
        Label detail = new Label("As rotas e o domínio dele serão apagados. Você pode adicioná-lo de novo depois.");
        detail.getStyleClass().add("text-muted");
        detail.setWrapText(true);
        Label error = new Label();
        error.getStyleClass().add("status-error");
        error.setWrapText(true);
        error.setManaged(false);

        Button cancel = new Button("Cancelar");
        cancel.setCancelButton(true);
        cancel.setOnAction(event -> panels.close());
        Button remove = new Button("Remover");
        remove.getStyleClass().add("button-danger");
        remove.setOnAction(event -> {
            if (!saveChange(next -> next.remove(entry.championId()))) {
                error.setText("Não foi possível salvar a pool no disco. Tente de novo.");
                error.setManaged(true);
            }
        });
        HBox buttons = new HBox(8, cancel, remove);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        VBox dialog = new VBox(12, question, detail, error, buttons);
        dialog.setMaxHeight(Region.USE_PREF_SIZE); // do tamanho do conteúdo, não da tela inteira
        panels.open(dialog);
        // Foco no "Cancelar": um Enter distraído não apaga nada
        Platform.runLater(cancel::requestFocus);
    }

    /**
     * Toda mudança na pool passa por aqui. A mudança é aplicada primeiro numa
     * cópia, e a cópia é que vai para o disco. Só se der certo a mudança é
     * repetida na pool da tela: ela nunca mostra algo que não foi salvo, e não
     * é preciso "desfazer" nada se o disco falhar.
     *
     * @return false se não conseguiu salvar (o painel continua aberto com o erro)
     */
    private boolean saveChange(Consumer<Pool> change) {
        Pool next = new Pool(pool.entries());
        change.accept(next);
        try {
            poolStore.save(next);
        } catch (UncheckedIOException e) {
            return false;
        }
        change.accept(pool);
        panels.close();
        refresh();
        return true;
    }

    private String version() {
        return catalogService.catalogProperty().get().version();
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

    /** "12 partidas · 58% · KDA 3,1" (KDA com vírgula, como no Brasil). */
    static String statsText(PlayerStats.Record record) {
        return record.games() + (record.games() == 1 ? " partida" : " partidas")
                + " · " + Math.round(record.winRate() * 100) + "%"
                + " · KDA " + String.format(Locale.forLanguageTag("pt-BR"), "%.1f", record.kda());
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
