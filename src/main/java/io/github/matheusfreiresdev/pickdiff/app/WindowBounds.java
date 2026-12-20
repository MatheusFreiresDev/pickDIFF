package io.github.matheusfreiresdev.pickdiff.app;

import java.util.List;

/**
 * Retângulo de uma janela ou de um monitor, em pixels da área de trabalho.
 *
 * <p>É Java puro (sem tipos do JavaFX) de propósito: assim a regra
 * {@link #isReachableOn} pode ser testada sem abrir nenhuma janela.
 */
public record WindowBounds(double x, double y, double width, double height) {

    /** Altura considerada como "barra de título": a parte que o usuário arrasta. */
    static final double TITLE_BAR_HEIGHT = 30;

    /** Quanto da barra de título precisa estar dentro de um monitor para dar para arrastar. */
    static final double MIN_VISIBLE_WIDTH = 100;
    static final double MIN_VISIBLE_HEIGHT = 10;

    /**
     * Diz se a janela pode ser alcançada pelo usuário: um pedaço suficiente da
     * barra de título precisa estar dentro de pelo menos um monitor.
     *
     * <p>Exemplos de quando isso é falso: a janela estava num monitor que foi
     * desconectado, ou foi salva minimizada (no Windows, x = y = -32000).
     */
    public boolean isReachableOn(List<WindowBounds> screens) {
        WindowBounds titleBar = new WindowBounds(x, y, width, TITLE_BAR_HEIGHT);
        return screens.stream().anyMatch(screen ->
                titleBar.overlapWidth(screen) >= MIN_VISIBLE_WIDTH
                        && titleBar.overlapHeight(screen) >= MIN_VISIBLE_HEIGHT);
    }

    private double overlapWidth(WindowBounds other) {
        double left = Math.max(x, other.x);
        double right = Math.min(x + width, other.x + other.width);
        return Math.max(0, right - left);
    }

    private double overlapHeight(WindowBounds other) {
        double top = Math.max(y, other.y);
        double bottom = Math.min(y + height, other.y + other.height);
        return Math.max(0, bottom - top);
    }
}
