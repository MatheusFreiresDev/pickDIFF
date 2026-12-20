package io.github.matheusfreiresdev.pickdiff.ui;

import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

/**
 * Medidor em pontos: ●●○ (docs/design/componentes.md, seção 3.9).
 *
 * <p>Usa Region redondas em vez dos caracteres ● e ○: assim o tamanho e o
 * alinhamento não dependem da fonte. Vai servir também para CC e iniciação
 * na análise de composição (Etapa 08).
 */
public class DotMeter extends HBox {

    public DotMeter(int filled, int total) {
        super(3);
        getStyleClass().add("dot-meter");
        for (int i = 0; i < total; i++) {
            Region dot = new Region();
            dot.getStyleClass().add(i < filled ? "dot-filled" : "dot");
            getChildren().add(dot);
        }
    }
}
