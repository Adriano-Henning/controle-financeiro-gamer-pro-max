package com.personalfinance.util;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/** Notificações temporárias no canto inferior direito. */
public class ToastNotifier {

    private final StackPane layer;

    public ToastNotifier(StackPane layer) {
        this.layer = layer;
    }

    public void success(String message) {
        show(message, Icons.CHECK, "toast-success");
    }

    public void error(String message) {
        show(message, Icons.ALERT, "toast-error");
    }

    private void show(String message, String iconPath, String styleClass) {
        Label toast = new Label(message, Icons.create(iconPath, 18));
        toast.getStyleClass().addAll("toast", styleClass);
        toast.setMaxWidth(420);
        toast.setWrapText(true);
        toast.setOpacity(0);

        // Empilha acima dos toasts que ainda estão visíveis.
        StackPane.setAlignment(toast, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(toast, new Insets(0, 28, 28 + 62 * layer.getChildren().size(), 0));
        layer.getChildren().add(toast);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(180), toast);
        fadeIn.setToValue(1);
        PauseTransition wait = new PauseTransition(Duration.seconds(3));
        FadeTransition fadeOut = new FadeTransition(Duration.millis(300), toast);
        fadeOut.setToValue(0);

        SequentialTransition animation = new SequentialTransition(fadeIn, wait, fadeOut);
        animation.setOnFinished(event -> layer.getChildren().remove(toast));
        animation.play();
    }
}
