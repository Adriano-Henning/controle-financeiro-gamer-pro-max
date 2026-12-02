package com.personalfinance.util;

import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;

import java.math.BigDecimal;
import java.util.function.Function;

/** Ajustes de componentes JavaFX usados por várias telas. */
public final class UiUtil {

    private UiUtil() {
    }

    /** Exibe {@code emptyLabel} quando o valor do ComboBox é {@code null} ("sem filtro"). */
    public static <T> void useOptionalValue(ComboBox<T> comboBox, String emptyLabel, Function<T, String> toText) {
        comboBox.setCellFactory(listView -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? null : item == null ? emptyLabel : toText.apply(item));
            }
        });
        comboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(item == null ? emptyLabel : toText.apply(item));
            }
        });
    }

    /** Verde se positivo, vermelho se negativo, neutro se zero. */
    public static void colorBySign(Node node, BigDecimal value) {
        node.getStyleClass().removeAll("text-income", "text-expense");
        if (value.signum() > 0) {
            node.getStyleClass().add("text-income");
        } else if (value.signum() < 0) {
            node.getStyleClass().add("text-expense");
        }
    }
}
