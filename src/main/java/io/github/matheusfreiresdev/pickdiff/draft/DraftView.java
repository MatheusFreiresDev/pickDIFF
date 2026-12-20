package io.github.matheusfreiresdev.pickdiff.draft;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Tela de draft. Por enquanto vazia: o conteúdo chega na Etapa 08. */
public class DraftView extends VBox {

    public DraftView() {
        super(12);
        Label title = new Label("Draft");
        title.getStyleClass().add("screen-title");

        Label placeholder = new Label("Em construção: análise de draft (Etapa 08).");
        placeholder.getStyleClass().add("text-muted");

        getChildren().addAll(title, placeholder);
    }
}
