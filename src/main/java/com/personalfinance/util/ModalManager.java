package com.personalfinance.util;

import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Exibe janelas modais (formulários, confirmações e erros) dentro da própria janela principal.
 *
 * <p>Em vez de abrir novas janelas do sistema, o conteúdo é colocado em uma camada que cobre
 * toda a tela, com fundo escurecido. Isso mantém o tema escuro consistente e bloqueia cliques
 * na tela de trás enquanto o modal está aberto. Só existe um modal por vez.</p>
 */
public class ModalManager {

    private static final Logger LOGGER = Logger.getLogger(ModalManager.class.getName());

    /** Camada sobreposta (definida em main.fxml) que fica invisível quando não há modal. */
    private final StackPane layer;

    /** Registra o atalho ESC para fechar o modal aberto. */
    public ModalManager(StackPane layer) {
        this.layer = layer;
        layer.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ESCAPE && layer.isVisible()) {
                close();
                event.consume();
            }
        });
    }

    /**
     * Mostra o conteúdo centralizado, substituindo qualquer modal anterior.
     * O tamanho máximo é travado no tamanho preferido para que o StackPane não estique
     * o cartão até ocupar a tela inteira.
     */
    public void show(Parent content) {
        if (content instanceof Region region) {
            region.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        }
        StackPane.setAlignment(content, Pos.CENTER);
        layer.getChildren().setAll(content);
        layer.setVisible(true);
        layer.setOpacity(0);

        FadeTransition fade = new FadeTransition(Duration.millis(150), layer);
        fade.setToValue(1);
        fade.play();
        content.requestFocus();
    }

    public void close() {
        layer.setVisible(false);
        layer.getChildren().clear();
    }

    /**
     * Diálogo de confirmação para ações destrutivas. O foco começa em "Cancelar", para que
     * um Enter acidental não confirme a ação; {@code onConfirm} só roda após o clique no botão de confirmação.
     */
    public void confirm(String title, String message, String confirmText, Runnable onConfirm) {
        Button cancelButton = new Button("Cancelar");
        cancelButton.getStyleClass().add("btn-secondary");
        cancelButton.setCancelButton(true);
        cancelButton.setOnAction(event -> close());

        Button confirmButton = new Button(confirmText);
        confirmButton.getStyleClass().add("btn-danger");
        confirmButton.setOnAction(event -> {
            close();
            onConfirm.run();
        });

        show(buildDialog(title, message, null, cancelButton, confirmButton));
        cancelButton.requestFocus();
    }

    public void showError(String title, String message) {
        showError(title, message, null);
    }

    /**
     * Registra o erro no log (com a pilha completa) e mostra ao usuário a mensagem da exceção.
     * Quando existe uma causa (ex.: a SQLException por trás de uma DatabaseException), a
     * mensagem dela é mostrada como detalhe técnico, o que ajuda a diagnosticar o problema.
     */
    public void showException(String title, Throwable error) {
        LOGGER.log(Level.SEVERE, title, error);
        String message = error.getMessage() == null ? "Ocorreu um erro inesperado." : error.getMessage();
        Throwable cause = error.getCause();
        String details = cause != null && cause.getMessage() != null ? "Detalhes: " + cause.getMessage() : null;
        showError(title, message, details);
    }

    private void showError(String title, String message, String details) {
        Button okButton = new Button("Entendi");
        okButton.getStyleClass().add("btn-primary");
        okButton.setDefaultButton(true);
        okButton.setOnAction(event -> close());

        show(buildDialog(title, message, details, okButton));
        okButton.requestFocus();
    }

    /**
     * Monta o cartão padrão dos diálogos: título, mensagem, detalhes opcionais e uma linha
     * de botões alinhada à direita, na ordem em que os botões foram informados.
     */
    private VBox buildDialog(String title, String message, String details, Button... buttons) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("modal-title");
        titleLabel.setWrapText(true);

        Label messageLabel = new Label(message);
        messageLabel.getStyleClass().add("modal-message");
        messageLabel.setWrapText(true);

        VBox texts = new VBox(6, titleLabel, messageLabel);
        if (details != null) {
            Label detailsLabel = new Label(details);
            detailsLabel.getStyleClass().add("modal-details");
            detailsLabel.setWrapText(true);
            texts.getChildren().add(detailsLabel);
        }

        HBox actions = new HBox(8, (Node[]) buttons);
        actions.setAlignment(Pos.CENTER_RIGHT);
        actions.getStyleClass().add("modal-footer");

        VBox dialog = new VBox(18, texts, actions);
        dialog.getStyleClass().add("modal-card");
        dialog.setPrefWidth(400);
        return dialog;
    }
}
