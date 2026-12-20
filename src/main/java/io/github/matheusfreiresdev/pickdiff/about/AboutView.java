package io.github.matheusfreiresdev.pickdiff.about;

import javafx.scene.control.Label;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Tela Sobre: versão e o aviso legal obrigatório da Riot (H7). */
public class AboutView extends VBox {

    /** Texto exigido pela política da Riot (docs/pesquisa-riot.md, seção 6). */
    private static final String LEGAL_NOTICE =
            "PickDiff isn't endorsed by Riot Games and doesn't reflect the views or opinions of Riot Games "
            + "or anyone officially involved in producing or managing Riot Games properties. Riot Games, "
            + "and all associated properties are trademarks or registered trademarks of Riot Games, Inc.";

    public AboutView() {
        super(12);
        Label title = new Label("PickDiff");
        title.getStyleClass().add("screen-title");

        Label version = new Label("Versão 0.1.0");
        version.getStyleClass().add("text-muted");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label legalTitle = new Label("AVISO LEGAL");
        legalTitle.getStyleClass().add("section-label");
        Label legal = new Label(LEGAL_NOTICE);
        legal.setWrapText(true);
        legal.getStyleClass().add("legal-notice");

        getChildren().addAll(title, version, spacer, legalTitle, legal);
    }
}
