package com.personalfinance.controller;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.model.CategoryTotal;
import com.personalfinance.model.FinancialSummary;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionType;
import com.personalfinance.util.ChartUtil;
import com.personalfinance.util.CurrencyUtil;
import com.personalfinance.util.DateUtil;
import com.personalfinance.util.Icons;
import com.personalfinance.util.UiUtil;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;

/**
 * Tela inicial (dashboard.fxml): visão geral das finanças.
 *
 * <p>Organização da tela: faixa com quatro indicadores (saldo total, receitas, despesas e
 * resultado do mês), gráfico dos últimos meses, painel "Este mês" com o comprometimento
 * da renda e a maior categoria de gasto, e a lista das últimas movimentações.</p>
 */
public class DashboardController implements PageController {

    /** Quantidade de movimentações na lista "Últimas movimentações". */
    private static final int RECENT_LIMIT = 6;
    /** Quantidade de meses no gráfico de receitas e despesas (terminando no mês atual). */
    private static final int CHART_MONTHS = 6;

    @FXML
    private Label monthSubtitleLabel;
    @FXML
    private Button newIncomeButton;
    @FXML
    private Button newExpenseButton;
    @FXML
    private Label balanceLabel;
    @FXML
    private Label balanceHintLabel;
    @FXML
    private Label incomeLabel;
    @FXML
    private Label incomeHintLabel;
    @FXML
    private Label expenseLabel;
    @FXML
    private Label expenseHintLabel;
    @FXML
    private Label monthBalanceLabel;
    @FXML
    private Label monthBalanceHintLabel;
    @FXML
    private BarChart<String, Number> monthlyChart;
    @FXML
    private NumberAxis monthlyChartYAxis;
    @FXML
    private Label overviewMonthLabel;
    @FXML
    private ProgressBar spendingProgress;
    @FXML
    private Label spendingPercentLabel;
    @FXML
    private Label spendingHintLabel;
    @FXML
    private Label topCategoryLabel;
    @FXML
    private Label topCategoryValueLabel;
    @FXML
    private Button viewHistoryButton;
    @FXML
    private VBox recentList;

    private AppContext context;

    @Override
    public void init(AppContext context) {
        this.context = context;

        newIncomeButton.setGraphic(plusIcon("icon-income"));
        newExpenseButton.setGraphic(plusIcon("icon-expense"));
        newIncomeButton.setOnAction(event ->
                TransactionFormController.open(context, TransactionType.INCOME, null, this::refresh));
        newExpenseButton.setOnAction(event ->
                TransactionFormController.open(context, TransactionType.EXPENSE, null, this::refresh));
        viewHistoryButton.setOnAction(event -> context.navigator().goTo(Page.HISTORY));

        ChartUtil.useCompactCurrencyLabels(monthlyChartYAxis);

        refresh();
    }

    /** Recarrega todos os blocos da tela. Chamado na abertura e depois de cada cadastro feito por aqui. */
    private void refresh() {
        try {
            YearMonth currentMonth = YearMonth.now();
            FinancialSummary overall = context.reports().getOverallSummary();
            FinancialSummary month = context.reports().getMonthSummary(currentMonth);

            monthSubtitleLabel.setText(DateUtil.fullMonth(currentMonth));
            fillMetrics(overall, month);
            fillMonthOverview(currentMonth, month);
            ChartUtil.showIncomeVersusExpense(monthlyChart,
                    context.reports().getLastMonthsTotals(currentMonth, CHART_MONTHS));
            fillRecentTransactions(context.transactions().findRecent(RECENT_LIMIT));
        } catch (DatabaseException e) {
            context.modals().showException("Erro ao carregar o dashboard", e);
        }
    }

    /**
     * Faixa de indicadores. Os três primeiros mostram o histórico completo, com o valor do mês
     * como texto de apoio; o último mostra o resultado do mês. O saldo total só ganha cor
     * quando fica negativo, como alerta.
     */
    private void fillMetrics(FinancialSummary overall, FinancialSummary month) {
        balanceLabel.setText(CurrencyUtil.format(overall.balance()));
        balanceLabel.getStyleClass().remove("text-expense");
        if (overall.balance().signum() < 0) {
            balanceLabel.getStyleClass().add("text-expense");
        }
        balanceHintLabel.setText(overall.balance().signum() < 0
                ? "Suas despesas superam suas receitas"
                : "Receitas menos despesas");

        incomeLabel.setText(CurrencyUtil.format(overall.totalIncome()));
        incomeHintLabel.setText(CurrencyUtil.format(month.totalIncome()) + " neste mês");

        expenseLabel.setText(CurrencyUtil.format(overall.totalExpense()));
        expenseHintLabel.setText(CurrencyUtil.format(month.totalExpense()) + " neste mês");

        monthBalanceLabel.setText(CurrencyUtil.formatSigned(month.balance()));
        UiUtil.colorBySign(monthBalanceLabel, month.balance());
        monthBalanceHintLabel.setText(savingsText(month));
    }

    /**
     * Texto abaixo do resultado do mês: quanto da renda foi guardado (resultado ÷ receitas).
     * Sem receitas no mês não há como calcular a porcentagem, então é exibido um aviso.
     */
    private String savingsText(FinancialSummary month) {
        if (month.totalIncome().signum() == 0) {
            return month.totalExpense().signum() == 0 ? "Sem movimentações neste mês" : "Sem receitas neste mês";
        }
        BigDecimal rate = month.balance()
                .multiply(BigDecimal.valueOf(100))
                .divide(month.totalIncome(), 0, RoundingMode.HALF_UP);
        return rate.signum() >= 0
                ? "Você guardou " + rate + "% da renda"
                : "Gastos acima da renda do mês";
    }

    private void fillMonthOverview(YearMonth currentMonth, FinancialSummary month) {
        overviewMonthLabel.setText(DateUtil.fullMonth(currentMonth));
        fillSpendingProgress(month);
        fillTopCategory(currentMonth);
    }

    /**
     * Barra de comprometimento da renda: despesas ÷ receitas do mês.
     *
     * <p>A barra é limitada a 100%, mas a porcentagem exibida pode passar disso. A cor muda
     * para alerta a partir de 80% e para perigo a partir de 100% (gastou mais do que ganhou).
     * Sem receitas, a barra fica cheia e vermelha se houver despesas, ou vazia se não houver nada.</p>
     */
    private void fillSpendingProgress(FinancialSummary month) {
        spendingProgress.getStyleClass().removeAll("progress-warning", "progress-danger");
        boolean hasIncome = month.totalIncome().signum() > 0;
        boolean hasExpense = month.totalExpense().signum() > 0;

        if (!hasIncome) {
            spendingProgress.setProgress(hasExpense ? 1 : 0);
            spendingPercentLabel.setText("—");
            spendingHintLabel.setText(hasExpense ? "nenhuma receita no mês" : "nenhuma movimentação no mês");
            if (hasExpense) {
                spendingProgress.getStyleClass().add("progress-danger");
            }
            return;
        }

        double ratio = month.totalExpense().doubleValue() / month.totalIncome().doubleValue();
        spendingProgress.setProgress(Math.min(ratio, 1));
        spendingPercentLabel.setText(Math.round(ratio * 100) + "%");
        spendingHintLabel.setText("da renda já foi gasto");
        if (ratio >= 1) {
            spendingProgress.getStyleClass().add("progress-danger");
        } else if (ratio >= 0.8) {
            spendingProgress.getStyleClass().add("progress-warning");
        }
    }

    /** Categoria com mais gastos no mês; a lista já vem ordenada do maior para o menor total. */
    private void fillTopCategory(YearMonth currentMonth) {
        List<CategoryTotal> categories = context.reports().getExpensesByCategory(currentMonth);
        if (categories.isEmpty()) {
            topCategoryLabel.setText("Nenhuma despesa no mês");
            topCategoryValueLabel.setText("");
        } else {
            CategoryTotal top = categories.get(0);
            topCategoryLabel.setText(top.categoryName());
            topCategoryValueLabel.setText(CurrencyUtil.format(top.total()));
        }
    }

    private void fillRecentTransactions(List<Transaction> transactions) {
        recentList.getChildren().clear();
        if (transactions.isEmpty()) {
            Label empty = new Label("Nenhuma movimentação registrada ainda.\n"
                    + "Use \"Nova receita\" ou \"Nova despesa\" para começar.");
            empty.getStyleClass().add("empty-state");
            empty.setWrapText(true);
            empty.setMaxWidth(Double.MAX_VALUE);
            recentList.getChildren().add(empty);
            return;
        }
        for (Transaction transaction : transactions) {
            recentList.getChildren().add(buildRecentRow(transaction));
        }
    }

    /**
     * Linha da lista recente: data | descrição | categoria | valor. A descrição ocupa o espaço
     * livre, e a categoria tem largura mínima para as colunas ficarem alinhadas entre as linhas.
     */
    private HBox buildRecentRow(Transaction transaction) {
        Label date = new Label(DateUtil.format(transaction.getDate()));
        date.getStyleClass().add("recent-date");

        Label description = new Label(transaction.getDescription());
        description.getStyleClass().add("recent-title");
        description.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(description, Priority.ALWAYS);

        Label category = new Label(transaction.getCategory().getName());
        category.getStyleClass().add("recent-category");
        category.setMinWidth(130);

        Label amount = new Label(CurrencyUtil.formatSigned(transaction.getSignedAmount()));
        amount.getStyleClass().addAll("recent-amount", transaction.isIncome() ? "text-income" : "text-expense");

        HBox row = new HBox(date, description, category, amount);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("recent-row");
        return row;
    }

    /** Ícone "+" dos botões de cadastro, colorido pela classe CSS (verde para receita, vermelho para despesa). */
    private static StackPane plusIcon(String colorClass) {
        StackPane icon = Icons.create(Icons.PLUS, 14);
        icon.getStyleClass().add(colorClass);
        return icon;
    }
}
