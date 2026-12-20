package io.github.matheusfreiresdev.pickdiff.ui;

import javafx.scene.control.ToggleGroup;

/** Ajudas para grupos de botões de escolha única. */
public final class Toggles {

    private Toggles() {
        // só métodos estáticos
    }

    /**
     * Num ToggleGroup, clicar no botão já selecionado o desmarca e o grupo fica
     * sem seleção. Para escolhas obrigatórias (navegação, rota principal,
     * domínio...), este ouvinte desfaz isso: o botão continua marcado.
     *
     * <p>Funciona depois que algo for selecionado; antes disso, o grupo pode
     * começar vazio (ex.: rota principal ainda não escolhida).
     */
    public static void keepSelection(ToggleGroup group) {
        group.selectedToggleProperty().addListener((observable, previous, current) -> {
            if (current == null && previous != null) {
                previous.setSelected(true);
            }
        });
    }
}
