package io.github.matheusfreiresdev.pickdiff.champion;

import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;

/**
 * Ícone de um campeão (docs/design/componentes.md, seção 3.1).
 *
 * <p>Duas camadas: as iniciais embaixo e a imagem por cima. Enquanto a imagem
 * não chega, ou se ela falhar, as iniciais aparecem.
 */
public class ChampionIcon extends StackPane {

    private static final double CORNER_RADIUS = 6;

    private final ImageView image = new ImageView();

    public ChampionIcon(Champion champion, String version, ChampionIconLoader iconLoader, double size) {
        this(champion.name(), size);
        Tooltip.install(this, new Tooltip(tooltipText(champion)));

        iconLoader.iconFile(version, champion).thenAccept(file ->
                // O download terminou numa thread de fundo: a tela só pode ser
                // alterada na thread da interface, por isso o runLater.
                // O último "true" do Image também lê o arquivo em segundo plano.
                Platform.runLater(() -> image.setImage(new Image(file.toUri().toString(), size, size, true, true, true))));
        // Se falhar, não fazemos nada: as iniciais continuam visíveis
    }

    /**
     * Só as iniciais, sem imagem: para quando o catálogo ainda não chegou ou
     * não conhece o campeão (por exemplo, cache antigo e sem internet).
     */
    public ChampionIcon(String name, double size) {
        getStyleClass().add("champion-icon");
        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);

        Label initials = new Label(initials(name));
        initials.getStyleClass().add("champion-initials");

        image.setFitWidth(size);
        image.setFitHeight(size);
        Rectangle clip = new Rectangle(size, size); // cantos arredondados na imagem
        clip.setArcWidth(CORNER_RADIUS * 2);
        clip.setArcHeight(CORNER_RADIUS * 2);
        image.setClip(clip);

        getChildren().addAll(initials, image);
    }

    /** "Cho'Gath" vira "CH", "Dr. Mundo" vira "DR". */
    static String initials(String name) {
        String letters = name.codePoints()
                .filter(Character::isLetter)
                .limit(2)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
        return letters.toUpperCase();
    }

    /** "Nocturne", "o Eterno Pesadelo", "Lutador · Assassino". */
    static String tooltipText(Champion champion) {
        String classes = champion.classes().stream()
                .sorted() // ordem do enum, sempre a mesma
                .map(ChampionClass::displayName)
                .collect(Collectors.joining(" · "));
        return champion.name() + "\n" + champion.title() + "\n" + classes;
    }
}
