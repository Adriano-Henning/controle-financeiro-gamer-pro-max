package com.personalfinance.controller;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.model.Category;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionFilter;
import com.personalfinance.model.TransactionType;
import com.personalfinance.util.CurrencyUtil;
import com.personalfinance.util.DateUtil;
import com.personalfinance.util.UiUtil;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Tela de Histórico (history.fxml): todas as movimentações, de ambos os tipos, com filtros
 * combináveis de texto, período, tipo e categoria. O rodapé totaliza o resultado filtrado.
 */
public class HistoryController implements PageController {

    @FXML
    private TextField searchField;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private ComboBox<TransactionType> typeFilter;
    @FXML
    private ComboBox<Category> categoryFilter;
    @FXML
    private Label filterWarningLabel;
    @FXML
    private TableView<Transaction> table;
    @FXML
    private Label countLabel;
    @FXML
    private Label incomeTotalLabel;
    @FXML
    private Label expenseTotalLabel;
    @FXML
    private Label balanceTotalLabel;

    private AppContext context;
    /**
     * Ligado enquanto os filtros são alterados por código (ex.: "Limpar filtros"). Cada filtro
     * tem um listener que recarrega a tabela; sem essa trava, limpar cinco filtros faria cinco
     * consultas seguidas em vez de uma.
     */
    private boolean updatingFilters;

    @Override
    public void init(AppContext context) {
        this.context = context;

        filterWarningLabel.managedProperty().bind(filterWarningLabel.visibleProperty());
        filterWarningLabel.setVisible(false);

        configureDatePicker(startDatePicker);
        configureDatePicker(endDatePicker);

        UiUtil.useOptionalValue(typeFilter, "Todos os tipos", TransactionType::getPluralLabel);
        typeFilter.getItems().add(null);
        typeFilter.getItems().addAll(TransactionType.values());

        UiUtil.useOptionalValue(categoryFilter, "Todas as categorias", this::categoryText);
        reloadCategoryOptions();

        table.getColumns().setAll(List.of(
                TransactionColumns.date(),
                TransactionColumns.description(),
                TransactionColumns.type(),
                TransactionColumns.category(),
                TransactionColumns.amount(true),
                TransactionColumns.actions(this::edit, this::delete)
        ));
        TransactionColumns.configureTable(table, this::edit, this::delete);

        searchField.textProperty().addListener((obs, old, text) -> loadTransactions());
        startDatePicker.valueProperty().addListener((obs, old, date) -> loadTransactions());
        endDatePicker.valueProperty().addListener((obs, old, date) -> loadTransactions());
        categoryFilter.valueProperty().addListener((obs, old, category) -> loadTransactions());
        // Ao trocar o tipo, a lista de categorias passa a mostrar apenas as daquele tipo.
        typeFilter.valueProperty().addListener((obs, old, type) -> {
            reloadCategoryOptions();
            loadTransactions();
        });

        loadTransactions();
    }

    /**
     * Botão "Limpar filtros". O texto do editor dos DatePicker também é limpo, pois o usuário
     * pode ter digitado uma data inválida, que não chega a virar valor do componente.
     */
    @FXML
    private void handleClearFilters() {
        updatingFilters = true;
        searchField.clear();
        startDatePicker.setValue(null);
        startDatePicker.getEditor().clear();
        endDatePicker.setValue(null);
        endDatePicker.getEditor().clear();
        typeFilter.setValue(null);
        reloadCategoryOptions();
        updatingFilters = false;
        loadTransactions();
    }

    /**
     * Consulta o banco com os filtros atuais. Se o período estiver invertido (início depois
     * do fim), não consulta: mostra um aviso e esvazia a tabela, deixando claro o motivo
     * de não haver resultados.
     */
    private void loadTransactions() {
        if (updatingFilters) {
            return;
        }
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if (start != null && end != null && start.isAfter(end)) {
            filterWarningLabel.setText("A data inicial (" + DateUtil.format(start)
                    + ") é posterior à data final (" + DateUtil.format(end) + "). Ajuste o período.");
            filterWarningLabel.setVisible(true);
            table.getItems().clear();
            updateFooter(List.of());
            return;
        }
        filterWarningLabel.setVisible(false);

        try {
            TransactionFilter filter = new TransactionFilter(start, end, typeFilter.getValue(),
                    categoryFilter.getValue(), searchField.getText());
            List<Transaction> transactions = context.transactions().findByFilter(filter);
            table.getItems().setAll(transactions);
            updateFooter(transactions);
        } catch (DatabaseException e) {
            context.modals().showException("Erro ao carregar o histórico", e);
        }
    }

    /** Rodapé com quantidade, total de receitas, total de despesas e saldo do que está na tabela. */
    private void updateFooter(List<Transaction> transactions) {
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal expense = BigDecimal.ZERO;
        for (Transaction transaction : transactions) {
            if (transaction.isIncome()) {
                income = income.add(transaction.getAmount());
            } else {
                expense = expense.add(transaction.getAmount());
            }
        }
        BigDecimal balance = income.subtract(expense);

        countLabel.setText(transactions.size() == 1 ? "1 movimentação" : transactions.size() + " movimentações");
        incomeTotalLabel.setText(CurrencyUtil.format(income));
        expenseTotalLabel.setText(CurrencyUtil.format(expense));
        balanceTotalLabel.setText(CurrencyUtil.format(balance));
        UiUtil.colorBySign(balanceTotalLabel, balance);
    }

    /**
     * Refaz as opções de categoria conforme o tipo escolhido, mantendo a categoria selecionada
     * se ela continuar válida. A trava evita recarregar a tabela no meio da troca das opções;
     * o estado anterior é restaurado no {@code finally} porque este método também é chamado
     * de dentro de {@link #handleClearFilters()}, que já está com a trava ligada.
     */
    private void reloadCategoryOptions() {
        boolean previousState = updatingFilters;
        updatingFilters = true;
        try {
            Category selected = categoryFilter.getValue();
            TransactionType type = typeFilter.getValue();
            List<Category> categories = type == null
                    ? context.categories().findAll()
                    : context.categories().findByType(type);

            categoryFilter.getItems().clear();
            categoryFilter.getItems().add(null);
            categoryFilter.getItems().addAll(categories);
            categoryFilter.setValue(categories.contains(selected) ? selected : null);
        } catch (DatabaseException e) {
            context.modals().showException("Erro ao carregar as categorias", e);
        } finally {
            updatingFilters = previousState;
        }
    }

    /**
     * Com "Todos os tipos", o nome da categoria vem acompanhado do tipo, pois existe
     * "Outros" tanto em receitas quanto em despesas.
     */
    private String categoryText(Category category) {
        if (typeFilter.getValue() != null) {
            return category.getName();
        }
        return category.getName() + " (" + category.getType().getLabel() + ")";
    }

    private void configureDatePicker(DatePicker picker) {
        picker.setConverter(DateUtil.datePickerConverter());
        picker.setPromptText("dd/mm/aaaa");
    }

    /** No histórico os tipos se misturam, então o formulário abre com o tipo da própria movimentação. */
    private void edit(Transaction transaction) {
        TransactionFormController.open(context, transaction.getType(), transaction, this::loadTransactions);
    }

    private void delete(Transaction transaction) {
        TransactionActions.confirmDelete(context, transaction, this::loadTransactions);
    }
}
