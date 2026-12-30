package io.github.matheusfreiresdev.pickdiff.draft;

import io.github.matheusfreiresdev.pickdiff.analysis.LaneDeducer;
import io.github.matheusfreiresdev.pickdiff.history.MatchHistoryService;
import io.github.matheusfreiresdev.pickdiff.client.ChampSelectSnapshot;
import io.github.matheusfreiresdev.pickdiff.client.ChampSelectWatcher;
import io.github.matheusfreiresdev.pickdiff.counters.CounterLookup;
import io.github.matheusfreiresdev.pickdiff.counters.CounterService;
import io.github.matheusfreiresdev.pickdiff.analysis.LaneDeducer.Assignment;
import io.github.matheusfreiresdev.pickdiff.analysis.PickSuggester;
import io.github.matheusfreiresdev.pickdiff.analysis.Suggestion;
import io.github.matheusfreiresdev.pickdiff.analysis.TeamProfile;
import io.github.matheusfreiresdev.pickdiff.attributes.AttributesCatalog;
import io.github.matheusfreiresdev.pickdiff.attributes.ChampionAttributes;
import io.github.matheusfreiresdev.pickdiff.champion.Champion;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalog;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionCatalogService;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIcon;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionIconLoader;
import io.github.matheusfreiresdev.pickdiff.champion.ChampionPickerPane;
import io.github.matheusfreiresdev.pickdiff.champion.Lane;
import io.github.matheusfreiresdev.pickdiff.pool.Mastery;
import io.github.matheusfreiresdev.pickdiff.pool.Pool;
import io.github.matheusfreiresdev.pickdiff.ui.DotMeter;
import io.github.matheusfreiresdev.pickdiff.ui.PanelLayer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.prefs.Preferences;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Tooltip;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Tela de draft, versão mínima: o jogador monta os times clicando nos slots e
 * vê a composição e até 3 sugestões da própria pool, cada uma com o porquê.
 *
 * <p>A rota de cada inimigo é deduzida (H4b) e pode ser corrigida pelo jogador.
 */
public class DraftView extends VBox {

    private static final int ALLY_SLOTS = 4; // você é o quinto
    private static final int ENEMY_SLOTS = 5;
    private static final int MAX_BANS = 10; // 5 por time; não separamos por time (validacao.md, L5)
    private static final double SLOT_ICON = 24;
    private static final double SUGGESTION_ICON = 32;
    /** Justificativas visíveis por card; as outras ficam na dica, para os 3 cards caberem na janela. */
    private static final int REASONS_SHOWN = 3;

    private final ChampionCatalogService catalogService;
    private final ChampionIconLoader iconLoader;
    private final Pool pool;
    private final AttributesCatalog attributes;
    private final PickSuggester suggester;
    private final LaneDeducer laneDeducer;
    private final PanelLayer panels;
    private final MatchHistoryService matchHistory;
    private final CounterService counters;
    /** Leitura da seleção de campeões no cliente; vazio quando a opção não está habilitada. */
    private final Optional<ChampSelectWatcher> liveDraft;
    private final Label liveStatus = new Label();
    /** Sessão aplicada por último: numa seleção nova, as correções de rota antigas saem. */
    private String appliedSession = "";
    private static final String LIVE_DRAFT_KEY = "liveDraft";
    private final Preferences preferences = Preferences.userNodeForPackage(DraftView.class);

    /** Estado do draft: ids dos campeões, null = slot vazio. */
    private final String[] allies = new String[ALLY_SLOTS];
    private final String[] enemies = new String[ENEMY_SLOTS];
    private final List<String> bans = new ArrayList<>();
    /** Rotas inimigas corrigidas pelo jogador: id do campeão -> rota fixa. */
    private final Map<String, Lane> enemyLaneFixes = new HashMap<>();
    private final ToggleGroup myLane = new ToggleGroup();

    private final ChampionPickerPane picker = new ChampionPickerPane();
    private final HBox suggestionsBox = new HBox(8); // cards lado a lado, como no mockup
    private final VBox allyColumn = new VBox(4);
    private final VBox enemyColumn = new VBox(4);
    private final Label allyProfile = new Label();
    private final Label enemyProfile = new Label();
    private final Label bansTitle = section("Bans");
    private final FlowPane bansBox = new FlowPane(4, 4);

    public DraftView(ChampionCatalogService catalogService, ChampionIconLoader iconLoader, Pool pool,
                     AttributesCatalog attributes, PanelLayer panels, MatchHistoryService matchHistory,
                     CounterService counters, Optional<ChampSelectWatcher> liveDraft) {
        super(12);
        this.catalogService = catalogService;
        this.iconLoader = iconLoader;
        this.pool = pool;
        this.attributes = attributes;
        this.suggester = new PickSuggester(attributes);
        this.laneDeducer = new LaneDeducer(attributes);
        this.panels = panels;
        this.matchHistory = matchHistory;
        this.counters = counters;
        this.liveDraft = liveDraft;

        Label title = new Label("Draft");
        title.getStyleClass().add("screen-title");
        Button clear = new Button("Limpar");
        clear.setTooltip(new Tooltip("Limpar o draft (Ctrl+L)"));
        clear.setOnAction(event -> clearDraft());
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(8, title, spacer);
        liveDraft.ifPresent(watcher -> header.getChildren().add(liveToggle(watcher)));
        header.getChildren().add(clear);
        header.setAlignment(Pos.CENTER_LEFT);
        liveStatus.getStyleClass().add("legend-label");
        liveStatus.setManaged(false);
        liveStatus.setVisible(false);

        // Sua rota: opcional. Sem rota, as sugestões olham a pool inteira.
        FlowPane laneChips = new FlowPane(4, 4);
        for (Lane lane : Lane.values()) {
            ToggleButton chip = new ToggleButton(lane.displayName());
            chip.setUserData(lane);
            chip.setToggleGroup(myLane);
            chip.getStyleClass().add("chip");
            laneChips.getChildren().add(chip);
        }
        myLane.selectedToggleProperty().addListener((observable, before, now) -> refresh());

        allyProfile.getStyleClass().add("profile-line");
        enemyProfile.getStyleClass().add("profile-line");
        allyProfile.setWrapText(true);
        enemyProfile.setWrapText(true);
        HBox.setHgrow(allyColumn, Priority.ALWAYS);
        HBox.setHgrow(enemyColumn, Priority.ALWAYS);
        allyColumn.setMaxWidth(Double.MAX_VALUE);
        enemyColumn.setMaxWidth(Double.MAX_VALUE);
        allyColumn.setPrefWidth(0); // as duas colunas dividem a largura por igual
        enemyColumn.setPrefWidth(0);
        HBox teams = new HBox(10, allyColumn, enemyColumn);

        Label shortcuts = new Label("Ctrl+1 aliado · Ctrl+2 inimigo · Ctrl+B ban · Ctrl+L limpa\n"
                + "Digite o começo do nome e aperte Enter; Esc fecha");
        shortcuts.getStyleClass().add("legend-label");
        shortcuts.setWrapText(true);

        Label footer = new Label("Atributos curados: " + attributes.size() + " campeões · "
                + attributes.reviewedPatch());
        footer.getStyleClass().add("legend-label");
        footer.setWrapText(true);

        VBox content = new VBox(12,
                section("Sua rota (opcional)"), laneChips,
                section("Sugestões da sua pool"), suggestionsBox,
                bansBox, teams, shortcuts, footer);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("champion-grid");
        VBox.setVgrow(scroll, Priority.ALWAYS);
        getChildren().addAll(header, liveStatus, scroll);

        catalogService.catalogProperty().addListener((observable, before, now) -> {
            picker.setCatalog(now, iconLoader);
            refresh();
        });
        // Partidas novas mudam as sugestões (taxa de vitória e matchups)
        matchHistory.historyProperty().addListener((observable, before, now) -> refresh());
        // A coleta de counters avança partida a partida: as sugestões acompanham
        counters.versionProperty().addListener((observable, before, now) -> refresh());
        // A pool pode ter mudado na outra tela: recalcula sempre que o Draft volta a aparecer
        sceneProperty().addListener((observable, before, now) -> {
            if (now != null) {
                registerShortcuts(now);
                refresh();
            }
        });
        refresh();
    }

    /**
     * Atalhos do draft (design/fluxos.md). Ficam na Scene, então funcionam com o foco
     * em qualquer lugar da janela; cada um confere se o Draft é a tela visível.
     * O {@code put} substitui o atalho anterior: registrar de novo não duplica.
     */
    private void registerShortcuts(Scene scene) {
        scene.getAccelerators().put(shortcut(KeyCode.DIGIT1), () -> whenActive(() -> pickInto(allies)));
        scene.getAccelerators().put(shortcut(KeyCode.DIGIT2), () -> whenActive(() -> pickInto(enemies)));
        scene.getAccelerators().put(shortcut(KeyCode.B), () -> whenActive(this::pickBan));
        scene.getAccelerators().put(shortcut(KeyCode.L), () -> whenActive(this::clearDraft));
    }

    private static KeyCombination shortcut(KeyCode key) {
        return new KeyCodeCombination(key, KeyCombination.SHORTCUT_DOWN); // Ctrl no Windows
    }

    /** Só age se o Draft está na tela e nenhum painel (seletor) está aberto. */
    private void whenActive(Runnable action) {
        if (getScene() != null && !panels.isOpen() && catalogService.catalogProperty().get() != null) {
            action.run();
        }
    }

    /** Abre o seletor para o próximo slot vazio do time; o campeão escolhido vai para ele. */
    private void pickInto(String[] team) {
        for (int i = 0; i < team.length; i++) {
            if (team[i] == null) {
                int index = i;
                openPicker(id -> setSlot(team, index, id));
                return;
            }
        }
    }

    private void pickBan() {
        if (bans.size() < MAX_BANS) {
            openPicker(id -> {
                bans.add(id);
                refresh();
            });
        }
    }

    private void refresh() {
        ChampionCatalog catalog = catalogService.catalogProperty().get();
        allyColumn.getChildren().setAll(columnHeader("Seu time"));
        for (int i = 0; i < ALLY_SLOTS; i++) {
            int index = i;
            allyColumn.getChildren().add(slot(allies[i], catalog, id -> setSlot(allies, index, id)));
        }
        allyColumn.getChildren().add(allyProfile);
        enemyColumn.getChildren().setAll(columnHeader("Inimigos"));
        Map<String, Assignment> enemyLanes = laneDeducer.deduce(picked(enemies), enemyLaneFixes);
        Optional<String> opponent = selectedLane().flatMap(lane -> LaneDeducer.opponent(enemyLanes, lane));
        for (int i = 0; i < ENEMY_SLOTS; i++) {
            int index = i;
            String id = enemies[i];
            Node row = slot(id, catalog, champion -> setSlot(enemies, index, champion));
            if (id != null && row instanceof HBox box) {
                Assignment assignment = enemyLanes.get(id);
                if (assignment != null) {
                    box.getChildren().add(1, laneMenu(id, assignment)); // entre o campeão e o ✕
                }
                if (opponent.filter(id::equals).isPresent()) {
                    Label vs = new Label("VS");
                    vs.setMinWidth(Region.USE_PREF_SIZE);
                    vs.getStyleClass().add("vs-tag");
                    box.getChildren().addFirst(vs);
                    box.getStyleClass().add("draft-slot-opponent");
                }
            }
            enemyColumn.getChildren().add(row);
        }
        enemyColumn.getChildren().add(enemyProfile);

        allyProfile.setText(profileText(TeamProfile.of(picked(allies), attributes)));
        enemyProfile.setText(profileText(TeamProfile.of(picked(enemies), attributes)));
        showBans(catalog);
        showSuggestions(catalog, opponent);
    }

    private void showSuggestions(ChampionCatalog catalog, Optional<String> opponent) {
        if (pool.isEmpty()) {
            suggestionsBox.getChildren().setAll(muted("Adicione campeões na Pool para receber sugestões."));
            return;
        }
        Optional<Champion> opponentChampion = catalog == null ? Optional.empty() : opponent.flatMap(catalog::find);
        List<Suggestion> suggestions = suggester.suggest(picked(allies), picked(enemies), bans, pool, selectedLane(),
                matchHistory.stats(catalog), opponentChampion,
                catalog == null ? CounterLookup.NONE : counters.lookup(catalog));
        if (suggestions.isEmpty()) {
            suggestionsBox.getChildren().setAll(muted("Nenhum campeão da sua pool disponível para esta rota."));
            return;
        }
        suggestionsBox.getChildren().setAll(suggestions.stream().map(s -> suggestionCard(s, catalog)).toList());
        for (Node card : suggestionsBox.getChildren()) {
            HBox.setHgrow(card, Priority.ALWAYS); // os cards dividem a largura por igual
        }
    }

    private Node suggestionCard(Suggestion suggestion, ChampionCatalog catalog) {
        String id = suggestion.entry().championId();
        Optional<Champion> champion = catalog == null ? Optional.empty() : catalog.find(id);
        Node icon = champion.<Node>map(c -> new ChampionIcon(c, catalog.version(), iconLoader, SUGGESTION_ICON))
                .orElseGet(() -> new ChampionIcon(id, SUGGESTION_ICON));
        Label name = new Label(champion.map(Champion::name).orElse(id));
        name.getStyleClass().add("pool-row-name");
        name.setMinWidth(0); // nome longo vira "..." em vez de alargar o card
        Mastery mastery = suggestion.entry().mastery();
        Label masteryName = new Label(mastery.displayName());
        masteryName.getStyleClass().add("legend-label");
        HBox masteryRow = new HBox(4, new DotMeter(mastery.level(), Mastery.values().length), masteryName);
        masteryRow.setAlignment(Pos.CENTER_LEFT);
        HBox top = new HBox(8, icon, name);
        top.setAlignment(Pos.CENTER_LEFT);

        // O domínio vai numa linha própria, com a largura inteira do card
        VBox card = new VBox(6, top, masteryRow);
        // Primeiro o que pesa contra, depois a favor, por fim os avisos
        List<Suggestion.Reason> ordered = suggestion.reasons().stream()
                .sorted(java.util.Comparator.comparingInt(r -> switch (r.kind()) {
                    case NEGATIVE -> 0;
                    case POSITIVE -> 1;
                    case WARNING -> 2;
                }))
                .toList();
        for (Suggestion.Reason reason : ordered.subList(0, Math.min(REASONS_SHOWN, ordered.size()))) {
            // Símbolo + cor: o significado não depende só da cor (identidade.md)
            String symbol = switch (reason.kind()) {
                case POSITIVE -> "+ ";
                case NEGATIVE -> "− ";
                case WARNING -> "! ";
            };
            Label line = new Label(symbol + reason.text());
            line.setWrapText(true);
            line.getStyleClass().addAll("reason-line", "reason-" + reason.kind().name().toLowerCase());
            card.getChildren().add(line);
        }
        if (ordered.size() > REASONS_SHOWN) {
            Label more = new Label("+" + (ordered.size() - REASONS_SHOWN) + " na dica");
            more.getStyleClass().add("legend-label");
            card.getChildren().add(more);
        }
        // A dica mostra todas as justificativas, inclusive as escondidas
        Tooltip all = new Tooltip(ordered.stream()
                .map(r -> (r.kind() == Suggestion.Kind.POSITIVE ? "+ " : r.kind() == Suggestion.Kind.NEGATIVE ? "− " : "! ") + r.text())
                .collect(java.util.stream.Collectors.joining("\n")));
        all.setWrapText(true);
        all.setMaxWidth(320);
        Tooltip.install(card, all);
        card.getStyleClass().add("suggestion-card");
        // Largura base igual para os 3 (o HBox reparte a sobra por igual). Não usar 0: o JavaFX
        // calcula a altura do card com essa largura, e o texto quebraria a cada letra.
        card.setPrefWidth(120);
        card.setMinWidth(0);
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    /** Um slot: vazio mostra "+ Escolher"; preenchido mostra o campeão e um ✕ para limpar. */
    private Node slot(String championId, ChampionCatalog catalog, Consumer<String> setter) {
        Button pick = new Button();
        pick.getStyleClass().add("draft-slot");
        pick.setMaxWidth(Double.MAX_VALUE);
        pick.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(pick, Priority.ALWAYS);
        pick.setDisable(catalog == null); // sem catálogo não há o que escolher
        pick.setOnAction(event -> openPicker(setter));

        if (championId == null) {
            pick.setText("+ Escolher");
            return pick;
        }
        Optional<Champion> champion = catalog == null ? Optional.empty() : catalog.find(championId);
        pick.setText(champion.map(Champion::name).orElse(championId));
        pick.setGraphic(champion.<Node>map(c -> new ChampionIcon(c, catalog.version(), iconLoader, SLOT_ICON))
                .orElseGet(() -> new ChampionIcon(championId, SLOT_ICON)));
        if (attributes.find(championId).isEmpty()) {
            pick.setText(pick.getText() + " !"); // aviso: fora da base curada
        }

        pick.setMinWidth(0); // o nome encolhe ("Noctu…") antes de empurrar o ✕ para fora
        Button clear = new Button("✕");
        clear.setMinWidth(Region.USE_PREF_SIZE);
        clear.getStyleClass().add("panel-close");
        clear.setAccessibleText("Limpar slot");
        clear.setOnAction(event -> setter.accept(null));
        HBox row = new HBox(2, pick, clear);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    /**
     * A rota de um inimigo: "Meio" (deduzida), "Meio?" (incerta) ou "Meio ✓" (corrigida).
     * O símbolo repete o que a cor diz, para não depender só dela.
     */
    private Node laneMenu(String championId, Assignment assignment) {
        String suffix = assignment.fixed() ? " ✓" : assignment.uncertain() ? "?" : "";
        MenuButton menu = new MenuButton(assignment.lane().displayName() + suffix);
        menu.setMinWidth(Region.USE_PREF_SIZE);
        menu.getStyleClass().add("lane-menu");
        if (assignment.fixed()) {
            menu.getStyleClass().add("lane-fixed");
            menu.setTooltip(new Tooltip("Rota corrigida por você"));
        } else if (assignment.uncertain()) {
            menu.getStyleClass().add("lane-uncertain");
            menu.setTooltip(new Tooltip("Rota incerta: clique para corrigir"));
        } else {
            menu.setTooltip(new Tooltip("Rota deduzida: clique para corrigir"));
        }
        MenuItem automatic = new MenuItem("Automático");
        automatic.setDisable(!assignment.fixed());
        automatic.setOnAction(event -> {
            enemyLaneFixes.remove(championId);
            refresh();
        });
        menu.getItems().addAll(automatic, new SeparatorMenuItem());
        for (Lane lane : Lane.values()) {
            MenuItem item = new MenuItem(lane.displayName());
            item.setOnAction(event -> {
                // Dois inimigos não podem estar fixos na mesma rota: a correção nova vence
                enemyLaneFixes.values().remove(lane);
                enemyLaneFixes.put(championId, lane);
                refresh();
            });
            menu.getItems().add(item);
        }
        return menu;
    }

    private Optional<Lane> selectedLane() {
        return Optional.ofNullable(myLane.getSelectedToggle()).map(toggle -> (Lane) toggle.getUserData());
    }

    /** Bans: ícones pequenos (clique remove) e um botão para banir mais, até 10. */
    private void showBans(ChampionCatalog catalog) {
        bansTitle.setText("BANS · " + bans.size() + "/" + MAX_BANS);
        bansBox.getChildren().setAll(bansTitle); // título e ícones numa linha só
        for (String id : bans) {
            Optional<Champion> champion = catalog == null ? Optional.empty() : catalog.find(id);
            Node icon = champion.<Node>map(c -> new ChampionIcon(c, catalog.version(), iconLoader, SLOT_ICON))
                    .orElseGet(() -> new ChampionIcon(id, SLOT_ICON));
            Button ban = new Button(champion.map(Champion::name).orElse(id), icon);
            ban.setContentDisplay(ContentDisplay.GRAPHIC_ONLY); // o nome fica para leitores de tela
            ban.getStyleClass().add("ban-chip");
            ban.setTooltip(new Tooltip("Remover ban"));
            ban.setOnAction(event -> {
                bans.remove(id);
                refresh();
            });
            bansBox.getChildren().add(ban);
        }
        if (bans.size() < MAX_BANS) {
            Button add = new Button("+ Ban");
            add.setDisable(catalog == null);
            add.setOnAction(event -> pickBan());
            bansBox.getChildren().add(add);
        }
    }

    private void openPicker(Consumer<String> setter) {
        List<String> inDraft = picked(allies);
        inDraft.addAll(picked(enemies));
        picker.prepare(champion -> bans.contains(champion.id()) ? Optional.of("Banido")
                : inDraft.contains(champion.id()) ? Optional.of("No draft") : Optional.empty(), champion -> {
            setter.accept(champion.id());
            panels.close();
        });
        VBox.setVgrow(picker, Priority.ALWAYS);
        panels.open(new VBox(12, PanelLayer.header("Escolher campeão", panels::close), picker));
        Platform.runLater(picker::focusSearch);
    }

    /**
     * "Ao vivo": lê a seleção de campeões do cliente e preenche o draft sozinho.
     * A escolha fica salva entre aberturas do app.
     */
    private ToggleButton liveToggle(ChampSelectWatcher watcher) {
        ToggleButton toggle = new ToggleButton("Ao vivo");
        toggle.getStyleClass().add("chip");
        toggle.setTooltip(new Tooltip("Ler picks e bans do cliente do League (só leitura)"));
        watcher.statusProperty().addListener((observable, before, now) -> showLiveStatus(now));
        watcher.snapshotProperty().addListener((observable, before, now) -> applySnapshot(now));
        toggle.selectedProperty().addListener((observable, wasOn, isOn) -> {
            preferences.putBoolean(LIVE_DRAFT_KEY, isOn);
            if (isOn) {
                watcher.start();
            } else {
                watcher.stop();
            }
        });
        toggle.setSelected(preferences.getBoolean(LIVE_DRAFT_KEY, false));
        return toggle;
    }

    private void showLiveStatus(ChampSelectWatcher.Status status) {
        String text = switch (status) {
            case OFF -> "";
            case CLIENT_CLOSED -> "Ao vivo: cliente do League não encontrado";
            case WAITING -> "Ao vivo: esperando a seleção de campeões…";
            case IN_CHAMP_SELECT -> "● Ao vivo: lendo a seleção de campeões";
        };
        liveStatus.setText(text);
        liveStatus.setVisible(!text.isEmpty());
        liveStatus.setManaged(!text.isEmpty());
    }

    /**
     * Copia a seleção do cliente para o draft. Os campeões chegam pelo número
     * e viram ids pelo catálogo. Correções de rota feitas à mão continuam
     * valendo enquanto o campeão estiver no draft.
     */
    private void applySnapshot(ChampSelectSnapshot snapshot) {
        ChampionCatalog catalog = catalogService.catalogProperty().get();
        if (snapshot == null || catalog == null) {
            return;
        }
        if (!snapshot.sessionId().equals(appliedSession)) {
            appliedSession = snapshot.sessionId();
            enemyLaneFixes.clear();
        }
        fillTeam(allies, ids(snapshot.allies(), catalog));
        fillTeam(enemies, ids(snapshot.enemies(), catalog));
        bans.clear();
        ids(snapshot.bans(), catalog).stream().limit(MAX_BANS).forEach(bans::add);
        enemyLaneFixes.keySet().retainAll(picked(enemies));
        // Fila sem rota definida (normal às cegas, personalizada): mantém a rota escolhida à mão
        snapshot.myLane().ifPresent(lane -> myLane.getToggles().stream()
                .filter(toggle -> toggle.getUserData() == lane)
                .findFirst()
                .ifPresent(myLane::selectToggle));
        refresh();
    }

    private static List<String> ids(List<Integer> keys, ChampionCatalog catalog) {
        return keys.stream()
                .map(key -> catalog.findByKey(key).map(Champion::id))
                .flatMap(Optional::stream) // campeão que o catálogo ainda não conhece fica de fora
                .toList();
    }

    private static void fillTeam(String[] team, List<String> champions) {
        Arrays.fill(team, null);
        for (int i = 0; i < Math.min(team.length, champions.size()); i++) {
            team[i] = champions.get(i);
        }
    }

    private void setSlot(String[] team, int index, String championId) {
        if (team[index] != null) {
            enemyLaneFixes.remove(team[index]); // a correção era daquele campeão
        }
        team[index] = championId;
        refresh();
    }

    private void clearDraft() {
        Arrays.fill(allies, null);
        Arrays.fill(enemies, null);
        bans.clear();
        enemyLaneFixes.clear();
        myLane.selectToggle(null);
        refresh();
    }

    /** "AD 67 · AP 33 · CC 4 · Iniciação 3/3", mais o aviso de quem ficou de fora. */
    private String profileText(TeamProfile profile) {
        if (profile.withData() == 0 && profile.missing().isEmpty()) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        if (profile.withData() > 0) {
            int ad = profile.physicalPercent();
            text.append("AD ").append(ad).append(" · AP ").append(100 - ad)
                    .append("\nCC ").append(profile.totalCc())
                    .append(" · Iniciação ").append(profile.maxEngage()).append("/").append(ChampionAttributes.MAX_LEVEL);
        }
        if (!profile.missing().isEmpty()) {
            text.append(text.isEmpty() ? "" : "\n").append("! Sem dados: ").append(String.join(", ", profile.missing()));
        }
        return text.toString();
    }

    private static List<String> picked(String[] team) {
        return Arrays.stream(team).filter(Objects::nonNull).collect(java.util.stream.Collectors.toList());
    }

    private static Label section(String text) {
        Label label = new Label(text.toUpperCase());
        label.getStyleClass().add("section-label");
        return label;
    }

    private static Label columnHeader(String text) {
        return section(text);
    }

    private static Label muted(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("text-muted");
        label.setWrapText(true);
        return label;
    }
}
