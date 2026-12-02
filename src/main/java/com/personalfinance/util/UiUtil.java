package com.personalfinance.util;

import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;

import java.math.BigDecimal;
import java.util.function.Function;

/** Pequenos ajustes de componentes JavaFX reutilizados por várias telas. */
public final class UiUtil {

    private UiUtil() {
    }

    /**
     * Faz um ComboBox de filtro exibir {@code emptyLabel} (ex.: "Todas as categorias") quando o
     * valor é {@code null}, que é o item que representa "sem filtro".
     *
     * <p>É preciso configurar as duas células: a da lista aberta ({@code cellFactory}) e a que
     * mostra o valor selecionado no botão ({@code buttonCell}). Sem a segunda, o ComboBox
     * ficaria em branco ao selecionar o item vazio.</p>
     *
     * @param toText como exibir os demais itens
     */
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

    /**
     * Pinta o texto de verde (positivo) ou vermelho (negativo); zero fica na cor neutra.
     * Remove antes as classes anteriores, já que o mesmo nó é reaproveitado a cada atualização.
     */
    public static void colorBySign(Node node, BigDecimal value) {
        node.getStyleClass().removeAll("text-income", "text-expense");
        if (value.signum() > 0) {
            node.getStyleClass().add("text-income");
        } else if (value.signum() < 0) {
            node.getStyleClass().add("text-expense");
        }
    }
}
