package com.personalfinance.controller;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.model.Category;
import com.personalfinance.model.FinancialSummary;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionFilter;
import com.personalfinance.model.TransactionType;
import com.personalfinance.util.CurrencyUtil;
import com.personalfinance.util.DateUtil;
import com.personalfinance.util.Icons;
import com.personalfinance.util.UiUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * Tela de Receitas ou de Despesas (transactions.fxml). A mesma classe atende às duas;
 * o tipo é definido por {@link #setType} antes da inicialização.
 *
 * <p>Mostra os totais do mês e de todo o período no cabeçalho, uma busca com filtro de
 * categoria, a tabela e, no rodapé, a quantidade e a soma do que está sendo exibido.</p>
 */
public class TransactionsController implements PageController {

    @FXML
    private Label titleLabel;
    @FXML
    private Button newButton;
    @FXML
    private Label monthTitleLabel;
    @FXML
    private Label monthTotalLabel;
    @FXML
    private Label overallTotalLabel;
    @FXML
    private Label countLabel;
    @FXML
    private Label shownTotalLabel;
    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<Category> categoryFilter;
    @FXML
    private TableView<Transaction> table;
    @FXML
    private Label emptyLabel;

    private AppContext context;
    private TransactionType type;

    public void setType(TransactionType type) {
        this.type = type;
    }

    @Override
    public void init(AppContext context) {
        this.context = context;
        boolean income = type == TransactionType.INCOME;

        titleLabel.setText(type.getPluralLabel());
        newButton.setText(income ? "Nova receita" : "Nova despesa");
        newButton.setGraphic(Icons.create(Icons.PLUS, 14));
        newButton.setOnAction(event -> openForm(null));
        monthTitleLabel.setText(DateUtil.fullMonth(YearMonth.now()));

        searchField.setPromptText(income
                ? "Buscar receitas por descrição ou categoria"
                : "Buscar despesas por descrição ou categoria");
        UiUtil.useOptionalValue(categoryFilter, "Todas as categorias", Category::getName);
        // O primeiro item (null) representa "sem filtro de categoria".
        categoryFilter.getItems().add(null);
        categoryFilter.getItems().addAll(context.categories().findByType(type));

        configureTable(income);

        // Filtragem instantânea: a lista é recarregada a cada letra digitada ou categoria escolhida.
        searchField.textProperty().addListener((obs, old, text) -> loadTransactions());
        categoryFilter.valueProperty().addListener((obs, old, category) -> loadTransactions());

        refresh();
    }

    /** Colunas da tabela. Não há coluna de tipo nem sinal no valor, pois todos os itens são do mesmo tipo. */
    private void configureTable(boolean income) {
        table.getColumns().setAll(List.of(
                TransactionColumns.date(),
                TransactionColumns.description(),
                TransactionColumns.category(),
                TransactionColumns.amount(false),
                TransactionColumns.actions(this::openForm, this::delete)
        ));
        TransactionColumns.configureTable(table, this::openForm, this::delete);
        emptyLabel.setText(income
                ? "Nenhuma receita encontrada.\nClique em \"Nova receita\" para registrar a primeira."
                : "Nenhuma despesa encontrada.\nClique em \"Nova despesa\" para registrar a primeira.");
    }

    /** Recarrega tudo: totais do cabeçalho e lista. Usado após cadastrar, editar ou excluir. */
    private void refresh() {
        try {
            FinancialSummary month = context.reports().getMonthSummary(YearMonth.now());
            FinancialSummary overall = context.reports().getOverallSummary();
            monthTotalLabel.setText(CurrencyUtil.format(totalFor(month)));
            overallTotalLabel.setText(CurrencyUtil.format(totalFor(overall)));
            loadTransactions();
        } catch (DatabaseException e) {
            context.modals().showException("Erro ao carregar " + type.getPluralLabel().toLowerCase(), e);
        }
    }

    /**
     * Recarrega apenas a lista, aplicando busca e categoria. O rodapé soma somente os itens
     * exibidos, então reflete o filtro atual (diferente dos totais fixos do cabeçalho).
     */
    private void loadTransactions() {
        try {
            TransactionFilter filter = new TransactionFilter(null, null, type, categoryFilter.getValue(),
                    searchField.getText());
            List<Transaction> transactions = context.transactions().findByFilter(filter);
            table.getItems().setAll(transactions);

            BigDecimal shownTotal = transactions.stream()
                    .map(Transaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            countLabel.setText(transactions.size() == 1 ? "1 registro" : transactions.size() + " registros");
            shownTotalLabel.setText(CurrencyUtil.format(shownTotal));
        } catch (DatabaseException e) {
            context.modals().showException("Erro ao buscar " + type.getPluralLabel().toLowerCase(), e);
        }
    }

    /** Do resumo, pega apenas o total do tipo desta tela. */
    private BigDecimal totalFor(FinancialSummary summary) {
        return type == TransactionType.INCOME ? summary.totalIncome() : summary.totalExpense();
    }

    private void openForm(Transaction transaction) {
        TransactionFormController.open(context, type, transaction, this::refresh);
    }

    private void delete(Transaction transaction) {
        TransactionActions.confirmDelete(context, transaction, this::refresh);
    }
}
