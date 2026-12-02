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

/** Histórico completo com filtros de texto, período, tipo e categoria. */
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
    /** Evita recarregar a tabela a cada filtro alterado por código. */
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
        typeFilter.valueProperty().addListener((obs, old, type) -> {
            reloadCategoryOptions();
            loadTransactions();
        });

        loadTransactions();
    }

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

    private void loadTransactions() {
        if (updatingFilters) {
            return;
        }
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        // Período invertido: avisa e não consulta.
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

    /** Lista só as categorias do tipo escolhido, mantendo a seleção se ainda for válida. */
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

    /** Sem tipo filtrado, mostra o tipo junto ao nome ("Outros" existe nos dois). */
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

    private void edit(Transaction transaction) {
        TransactionFormController.open(context, transaction.getType(), transaction, this::loadTransactions);
    }

    private void delete(Transaction transaction) {
        TransactionActions.confirmDelete(context, transaction, this::loadTransactions);
    }
}
