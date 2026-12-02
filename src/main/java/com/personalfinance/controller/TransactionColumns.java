package com.personalfinance.controller;

import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionType;
import com.personalfinance.util.CurrencyUtil;
import com.personalfinance.util.DateUtil;
import com.personalfinance.util.Icons;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.function.Consumer;

/**
 * Fábrica das colunas das tabelas de movimentações.
 *
 * <p>As telas de Receitas, Despesas e Histórico montam suas tabelas combinando estas colunas,
 * o que mantém formatação e comportamento idênticos entre elas. Cada coluna define o valor
 * ({@code cellValueFactory}) e, quando necessário, como desenhá-lo ({@code cellFactory}).</p>
 */
final class TransactionColumns {

    private TransactionColumns() {
    }

    /**
     * Data em dd/mm/aaaa. O valor da coluna é o {@link LocalDate} (e não o texto) para que a
     * ordenação ao clicar no cabeçalho seja cronológica, e não alfabética.
     */
    static TableColumn<Transaction, LocalDate> date() {
        TableColumn<Transaction, LocalDate> column = new TableColumn<>("Data");
        column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getDate()));
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate date, boolean empty) {
                super.updateItem(date, empty);
                setText(empty || date == null ? null : DateUtil.format(date));
            }
        });
        column.getStyleClass().add("muted-column");
        fixedWidth(column, 112);
        return column;
    }

    static TableColumn<Transaction, String> description() {
        TableColumn<Transaction, String> column = new TableColumn<>("Descrição");
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getDescription()));
        column.setPrefWidth(320);
        return column;
    }

    static TableColumn<Transaction, String> category() {
        TableColumn<Transaction, String> column = new TableColumn<>("Categoria");
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().getCategory().getName()));
        column.getStyleClass().add("muted-column");
        column.setPrefWidth(170);
        return column;
    }

    /** Tipo como texto precedido de um marcador colorido (verde para receita, vermelho para despesa). */
    static TableColumn<Transaction, TransactionType> type() {
        TableColumn<Transaction, TransactionType> column = new TableColumn<>("Tipo");
        column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue().getType()));
        column.setCellFactory(col -> new TableCell<>() {
            // Os nós são criados uma vez por célula e reaproveitados: a TableView recicla as
            // células ao rolar, chamando updateItem com outro item.
            private final Region marker = new Region();
            private final Label label = new Label(null, marker);

            {
                label.getStyleClass().add("type-label");
                marker.getStyleClass().add("marker");
            }

            @Override
            protected void updateItem(TransactionType type, boolean empty) {
                super.updateItem(type, empty);
                if (empty || type == null) {
                    setGraphic(null);
                    return;
                }
                label.setText(type.getLabel());
                marker.getStyleClass().setAll("marker",
                        type == TransactionType.INCOME ? "marker-income" : "marker-expense");
                setGraphic(label);
            }
        });
        fixedWidth(column, 116);
        return column;
    }

    /**
     * Valor da movimentação.
     *
     * <p>O valor da coluna é a própria {@link Transaction}, pois a célula precisa do valor e do
     * tipo ao mesmo tempo; o comparador ordena pelo valor com sinal (despesas antes de receitas).</p>
     *
     * @param showSign {@code true} em tabelas que misturam receitas e despesas (Histórico): mostra
     *                 "+"/"-" e cor. Nas telas de um tipo só, o valor fica neutro, sem sinal.
     */
    static TableColumn<Transaction, Transaction> amount(boolean showSign) {
        TableColumn<Transaction, Transaction> column = new TableColumn<>("Valor");
        column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        column.setComparator(Comparator.comparing(Transaction::getSignedAmount));
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Transaction transaction, boolean empty) {
                super.updateItem(transaction, empty);
                // A célula é reciclada; limpa a cor usada pelo item anterior antes de aplicar a nova.
                getStyleClass().removeAll("text-income", "text-expense");
                if (empty || transaction == null) {
                    setText(null);
                    return;
                }
                if (showSign) {
                    setText(CurrencyUtil.formatSigned(transaction.getSignedAmount()));
                    getStyleClass().add(transaction.isIncome() ? "text-income" : "text-expense");
                } else {
                    setText(CurrencyUtil.format(transaction.getAmount()));
                }
            }
        });
        column.getStyleClass().add("amount-column");
        column.setPrefWidth(160);
        return column;
    }

    /**
     * Botões de editar e excluir de cada linha. Eles agem sobre o item que a célula exibe no
     * momento do clique ({@code getItem()}), o que continua correto mesmo com a reciclagem de células.
     */
    static TableColumn<Transaction, Transaction> actions(Consumer<Transaction> onEdit, Consumer<Transaction> onDelete) {
        TableColumn<Transaction, Transaction> column = new TableColumn<>("");
        column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        column.setCellFactory(col -> new TableCell<>() {
            private final Button editButton = iconButton(Icons.EDIT, "Editar", false);
            private final Button deleteButton = iconButton(Icons.DELETE, "Excluir", true);
            private final HBox box = new HBox(4, editButton, deleteButton);

            {
                box.setAlignment(Pos.CENTER_RIGHT);
                editButton.setOnAction(event -> onEdit.accept(getItem()));
                deleteButton.setOnAction(event -> onDelete.accept(getItem()));
            }

            @Override
            protected void updateItem(Transaction transaction, boolean empty) {
                super.updateItem(transaction, empty);
                setGraphic(empty || transaction == null ? null : box);
            }
        });
        column.setSortable(false);
        column.getStyleClass().add("actions-column");
        fixedWidth(column, 96);
        return column;
    }

    /**
     * Comportamentos comuns das tabelas: as colunas preenchem a largura disponível e há atalhos
     * de teclado e mouse (duplo clique ou Enter edita; Delete exclui, sempre com confirmação).
     */
    static void configureTable(TableView<Transaction> table, Consumer<Transaction> onEdit,
                               Consumer<Transaction> onDelete) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setRowFactory(tableView -> {
            TableRow<Transaction> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2 && !row.isEmpty()) {
                    onEdit.accept(row.getItem());
                }
            });
            return row;
        });
        table.setOnKeyPressed(event -> {
            Transaction selected = table.getSelectionModel().getSelectedItem();
            if (selected != null && event.getCode() == KeyCode.DELETE) {
                onDelete.accept(selected);
            } else if (selected != null && event.getCode() == KeyCode.ENTER) {
                onEdit.accept(selected);
            }
        });
    }

    /**
     * Botão só com ícone e tooltip. Fica fora da navegação por Tab para que o foco do teclado
     * permaneça na tabela, onde os atalhos Enter e Delete funcionam.
     */
    private static Button iconButton(String iconPath, String tooltip, boolean danger) {
        Button button = new Button();
        button.setGraphic(Icons.create(iconPath, 17));
        button.getStyleClass().add("icon-button");
        if (danger) {
            button.getStyleClass().add("icon-button-danger");
        }
        button.setTooltip(new Tooltip(tooltip));
        button.setFocusTraversable(false);
        return button;
    }

    /** Trava a largura da coluna; o espaço que sobra na tabela é distribuído entre as outras. */
    private static void fixedWidth(TableColumn<?, ?> column, double width) {
        column.setMinWidth(width);
        column.setPrefWidth(width);
        column.setMaxWidth(width);
        column.setResizable(false);
    }
}
