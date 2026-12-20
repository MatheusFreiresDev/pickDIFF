package io.github.matheusfreiresdev.pickdiff.pool;

import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** Tela da pool. Por enquanto vazia: o conteúdo chega na Etapa 05. */
public class PoolView extends VBox {

    public PoolView() {
        super(12);
        Label title = new Label("Pool");
        title.getStyleClass().add("screen-title");

        Label placeholder = new Label("Em construção: sua pool de campeões (Etapa 05).");
        placeholder.getStyleClass().add("text-muted");

        getChildren().addAll(title, placeholder);
    }
}
