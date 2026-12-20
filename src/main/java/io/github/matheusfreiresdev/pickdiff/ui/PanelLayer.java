package io.github.matheusfreiresdev.pickdiff.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

/**
 * Área da tela com uma camada para painéis por cima (componentes.md, seção 3.12).
 *
 * <p>Três camadas empilhadas: a tela atual, um véu escuro e o painel. Fica
 * tudo dentro da mesma janela, então o painel nunca escapa da janela compacta
 * nem some atrás do "sempre no topo".
 */
public class PanelLayer extends StackPane {

    private final Region veil = new Region();
    private Node content;
    private Node panel;

    public PanelLayer() {
        veil.getStyleClass().add("panel-veil");
        veil.setOnMouseClicked(event -> close()); // clicar fora fecha

        // Esc fecha o painel, de qualquer campo dentro dele
        setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE && isOpen()) {
                close();
                event.consume();
            }
        });
    }

    /** Troca a tela de baixo (navegação). Fecha o painel que estiver aberto. */
    public void setContent(Node newContent) {
        close();
        content = newContent;
        getChildren().setAll(content);
    }

    /** Abre um painel; se já havia outro, ele é substituído. */
    public void open(Region newPanel) {
        panel = newPanel;
        newPanel.getStyleClass().add("panel");
        StackPane.setMargin(newPanel, new Insets(28, 12, 12, 12));
        getChildren().setAll(content, veil, newPanel);
    }

    public void close() {
        if (panel != null) {
            panel = null;
            getChildren().setAll(content);
        }
    }

    public boolean isOpen() {
        return panel != null;
    }

    /** Cabeçalho padrão dos painéis: título à esquerda, ✕ à direita. */
    public static Node header(String title, Runnable onClose) {
        Label label = new Label(title);
        label.getStyleClass().add("panel-title");

        Button close = new Button("✕");
        close.getStyleClass().add("panel-close");
        close.setOnAction(event -> onClose.run());
        close.setAccessibleText("Fechar");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(label, spacer, close);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }
}
