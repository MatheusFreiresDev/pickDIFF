/**
 * Módulo do PickDiff.
 *
 * <p>{@code requires}: módulos de que este código depende.
 * {@code exports}: pacotes que outros módulos podem acessar. O JavaFX
 * precisa acessar o pacote da classe {@code Application} para instanciá-la.
 */
module io.github.matheusfreiresdev.pickdiff {
    requires javafx.controls;
    requires java.prefs;

    exports io.github.matheusfreiresdev.pickdiff;
}
