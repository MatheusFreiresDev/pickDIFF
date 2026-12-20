package io.github.matheusfreiresdev.pickdiff.app;

import java.util.Optional;
import java.util.prefs.Preferences;

/**
 * Guarda e recupera o estado da janela entre execuções.
 *
 * <p>Usa {@link Preferences}, a API de configurações que já vem no Java.
 * No Windows, os valores ficam no registro, em
 * {@code HKEY_CURRENT_USER\Software\JavaSoft\Prefs\io\github\matheusfreiresdev\pickdiff\app}.
 */
public class WindowStateStore {

    private static final String X = "window.x";
    private static final String Y = "window.y";
    private static final String WIDTH = "window.width";
    private static final String HEIGHT = "window.height";
    private static final String ALWAYS_ON_TOP = "window.alwaysOnTop";

    private final Preferences prefs = Preferences.userNodeForPackage(WindowStateStore.class);

    /** Posição e tamanho salvos, ou vazio na primeira execução. */
    public Optional<WindowBounds> loadBounds() {
        double x = prefs.getDouble(X, Double.NaN);
        double y = prefs.getDouble(Y, Double.NaN);
        double width = prefs.getDouble(WIDTH, Double.NaN);
        double height = prefs.getDouble(HEIGHT, Double.NaN);

        if (Double.isNaN(x) || Double.isNaN(y) || Double.isNaN(width) || Double.isNaN(height)) {
            return Optional.empty();
        }
        return Optional.of(new WindowBounds(x, y, width, height));
    }

    public void saveBounds(WindowBounds bounds) {
        prefs.putDouble(X, bounds.x());
        prefs.putDouble(Y, bounds.y());
        prefs.putDouble(WIDTH, bounds.width());
        prefs.putDouble(HEIGHT, bounds.height());
    }

    /** "Sempre no topo" vem ligado por padrão (RNF9). */
    public boolean loadAlwaysOnTop() {
        return prefs.getBoolean(ALWAYS_ON_TOP, true);
    }

    public void saveAlwaysOnTop(boolean alwaysOnTop) {
        prefs.putBoolean(ALWAYS_ON_TOP, alwaysOnTop);
    }
}
