package io.github.matheusfreiresdev.pickdiff;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

/**
 * Ponto de entrada do PickDiff.
 *
 * <p>O JavaFX controla o ciclo de vida: {@link #launch} inicia o toolkit,
 * cria uma instância desta classe e chama {@link #start} na thread da interface.
 */
public class PickDiffApp extends Application {

    @Override
    public void start(Stage stage) {
        Label label = new Label("PickDiff");
        StackPane root = new StackPane(label);

        stage.setTitle("PickDiff");
        stage.setScene(new Scene(root, 480, 720));
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
