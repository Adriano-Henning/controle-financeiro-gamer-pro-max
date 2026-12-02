package com.personalfinance.controller;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.model.BalancePoint;
import com.personalfinance.model.CategoryTotal;
import com.personalfinance.model.MonthlyTotal;
import com.personalfinance.util.ChartUtil;
import com.personalfinance.util.CurrencyUtil;
import com.personalfinance.util.DateUtil;
import com.personalfinance.util.UiUtil;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;

/**
 * Tela de Relatórios (reports.fxml): análise de um ano escolhido.
 *
 * <p>Mostra indicadores do ano, gráfico de receitas e despesas por mês, despesas por categoria
 * (pizza com legenda própria), evolução do saldo acumulado e a tabela de resumo mensal.
 * Trocar o ano no seletor recarrega todos os blocos.</p>
 */
public class ReportsController implements PageController {

    /**
     * Alturas fixas da tabela mensal. Com elas a tabela é dimensionada para exibir exatamente
     * as 12 linhas sem barra de rolagem interna (a página inteira já rola). O cabeçalho precisa
     * ter pelo menos a altura real renderizada pelo CSS, ou surge uma barra de rolagem.
     */
    private static final double TABLE_ROW_HEIGHT = 44;
    private static final double TABLE_HEADER_HEIGHT = 44;

    @FXML
    private ComboBox<Integer> yearCombo;
    @FXML
    private Label yearIncomeLabel;
    @FXML
    private Label yearExpenseLabel;
    @FXML
    private Label yearBalanceLabel;
    @FXML
    private Label averageExpenseLabel;
    @FXML
    private Label averageHintLabel;
    @FXML
    private BarChart<String, Number> monthlyChart;
    @FXML
    private NumberAxis monthlyChartYAxis;
    @FXML
    private PieChart categoryChart;
    @FXML
    private Label categoryEmptyLabel;
    @FXML
    private VBox categoryLegend;
    @FXML
    private AreaChart<String, Number> balanceChart;
    @FXML
    private NumberAxis balanceChartYAxis;
    @FXML
    private Label balanceSubtitleLabel;
    @FXML
    private TableView<MonthlyTotal> monthlyTable;

    private AppContext context;

    @Override
    public void init(AppContext context) {
        this.context = context;

        ChartUtil.useCompactCurrencyLabels(monthlyChartYAxis);
        ChartUtil.useCompactCurrencyLabels(balanceChartYAxis);
        // O gráfico de pizza e a mensagem de "sem despesas" se alternam no mesmo espaço.
        categoryEmptyLabel.managedProperty().bind(categoryEmptyLabel.visibleProperty());
        categoryChart.managedProperty().bind(categoryChart.visibleProperty());
        configureMonthlyTable();

        int currentYear = YearMonth.now().getYear();
        try {
            yearCombo.getItems().setAll(context.reports().getAvailableYears(currentYear));
        } catch (DatabaseException e) {
            context.modals().showException("Erro ao carregar os anos disponíveis", e);
            yearCombo.getItems().setAll(currentYear);
        }
        // O valor inicial é definido antes de registrar o listener para não carregar os dados duas vezes.
        yearCombo.setValue(currentYear);
        yearCombo.valueProperty().addListener((obs, old, year) -> {
            if (year != null) {
                loadReports(year);
            }
        });

        loadReports(currentYear);
    }

    /** Carrega todos os blocos do ano. Os totais mensais são consultados uma vez e reaproveitados. */
    private void loadReports(int year) {
        try {
            List<MonthlyTotal> monthlyTotals = context.reports().getMonthlyTotals(year);
            fillSummary(year, monthlyTotals);
            ChartUtil.showIncomeVersusExpense(monthlyChart, monthlyTotals);
            fillCategoryChart(year, context.reports().getExpensesByCategory(year));
            fillBalanceChart(year, context.reports().getBalanceEvolution(year));
            monthlyTable.getItems().setAll(monthlyTotals);
        } catch (DatabaseException e) {
            context.modals().showException("Erro ao gerar os relatórios", e);
        }
    }

    /**
     * Indicadores do ano. A média mensal de gastos divide pelo número de meses já decorridos
     * (no ano atual), e não sempre por 12, para não subestimar a média enquanto o ano não acaba.
     */
    private void fillSummary(int year, List<MonthlyTotal> totals) {
        BigDecimal income = sum(totals, MonthlyTotal::income);
        BigDecimal expense = sum(totals, MonthlyTotal::expense);
        BigDecimal balance = income.subtract(expense);
        int months = monthsConsidered(year);

        yearIncomeLabel.setText(CurrencyUtil.format(income));
        yearExpenseLabel.setText(CurrencyUtil.format(expense));
        yearBalanceLabel.setText(CurrencyUtil.format(balance));
        UiUtil.colorBySign(yearBalanceLabel, balance);

        BigDecimal average = expense.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        averageExpenseLabel.setText(CurrencyUtil.format(average));
        averageHintLabel.setText(months == 1 ? "Considerando 1 mês" : "Considerando " + months + " meses");
    }

    /**
     * Gráfico de pizza das despesas por categoria e sua legenda.
     *
     * <p>A legenda padrão do PieChart é substituída por uma própria, que mostra também valor e
     * porcentagem. Para que fatia e legenda tenham a mesma cor, a cor de cada fatia é aplicada
     * por estilo inline com a mesma paleta usada nos marcadores da legenda.</p>
     */
    private void fillCategoryChart(int year, List<CategoryTotal> totals) {
        categoryLegend.getChildren().clear();
        boolean empty = totals.isEmpty();
        categoryChart.setVisible(!empty);
        categoryEmptyLabel.setVisible(empty);
        if (empty) {
            categoryChart.getData().clear();
            categoryEmptyLabel.setText("Nenhuma despesa registrada em " + year + ".");
            return;
        }

        BigDecimal grandTotal = totals.stream().map(CategoryTotal::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        categoryChart.getData().clear();
        for (CategoryTotal total : totals) {
            categoryChart.getData().add(new PieChart.Data(total.categoryName(), total.total().doubleValue()));
        }

        // Segunda passagem: os nós das fatias só existem depois que os dados entram no gráfico.
        for (int i = 0; i < totals.size(); i++) {
            CategoryTotal total = totals.get(i);
            String color = ChartUtil.categoryColor(i);
            BigDecimal percent = total.total().multiply(BigDecimal.valueOf(100))
                    .divide(grandTotal, 1, RoundingMode.HALF_UP);

            PieChart.Data slice = categoryChart.getData().get(i);
            slice.getNode().setStyle("-fx-pie-color: " + color + ";");
            ChartUtil.installTooltip(slice.getNode(), total.categoryName() + "\n"
                    + CurrencyUtil.format(total.total()) + " (" + formatPercent(percent) + ")");

            categoryLegend.getChildren().add(buildLegendRow(color, total, percent));
        }
    }

    /** Linha da legenda: marcador de cor, nome, valor e porcentagem do total. */
    private HBox buildLegendRow(String color, CategoryTotal total, BigDecimal percent) {
        Region dot = new Region();
        dot.getStyleClass().add("legend-dot");
        dot.setStyle("-fx-background-color: " + color + ";");

        Label name = new Label(total.categoryName());
        name.getStyleClass().add("legend-name");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label value = new Label(CurrencyUtil.format(total.total()));
        value.getStyleClass().add("legend-value");

        Label percentLabel = new Label(formatPercent(percent));
        percentLabel.getStyleClass().add("legend-percent");

        HBox row = new HBox(10, dot, name, spacer, value, percentLabel);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("legend-row");
        return row;
    }

    /**
     * Gráfico de evolução do saldo. No ano atual, os meses futuros são omitidos: eles
     * repetiriam o último saldo e dariam a falsa impressão de uma linha estável até dezembro.
     */
    private void fillBalanceChart(int year, List<BalancePoint> points) {
        YearMonth currentMonth = YearMonth.now();
        List<BalancePoint> visiblePoints = year == currentMonth.getYear()
                ? points.stream().filter(point -> !point.month().isAfter(currentMonth)).toList()
                : points;

        balanceSubtitleLabel.setText(year == currentMonth.getYear()
                ? "Saldo acumulado ao fim de cada mês, até " + DateUtil.fullMonth(currentMonth).toLowerCase()
                : "Saldo acumulado ao fim de cada mês de " + year);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Saldo");
        for (BalancePoint point : visiblePoints) {
            series.getData().add(new XYChart.Data<>(DateUtil.shortMonth(point.month()), point.balance()));
        }
        balanceChart.getData().setAll(List.of(series));

        for (int i = 0; i < visiblePoints.size(); i++) {
            BalancePoint point = visiblePoints.get(i);
            ChartUtil.installTooltip(series.getData().get(i).getNode(),
                    DateUtil.fullMonth(point.month()) + "\nSaldo: " + CurrencyUtil.format(point.balance()));
        }
    }

    /** Tabela de resumo mensal: colunas fixas, sem ordenação, e altura exata para as 12 linhas. */
    private void configureMonthlyTable() {
        TableColumn<MonthlyTotal, String> monthColumn = new TableColumn<>("Mês");
        monthColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(
                DateUtil.fullMonth(data.getValue().month())));
        monthColumn.setSortable(false);

        monthlyTable.getColumns().setAll(List.of(
                monthColumn,
                moneyColumn("Receitas", MonthlyTotal::income, false),
                moneyColumn("Despesas", MonthlyTotal::expense, false),
                moneyColumn("Resultado", MonthlyTotal::balance, true)
        ));
        monthlyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
        monthlyTable.setFixedCellSize(TABLE_ROW_HEIGHT);
        // Cabeçalho + 12 linhas + 2px das bordas.
        double height = TABLE_HEADER_HEIGHT + TABLE_ROW_HEIGHT * 12 + 2;
        monthlyTable.setMinHeight(height);
        monthlyTable.setPrefHeight(height);
        monthlyTable.setMaxHeight(height);
    }

    /**
     * Coluna de valor da tabela mensal. Meses zerados ficam em cor discreta, para destacar os
     * meses com movimento.
     *
     * @param signed {@code true} para a coluna de resultado, que mostra sinal e cor; receitas e
     *               despesas ficam neutras, já que o cabeçalho da coluna diz o que são
     */
    private TableColumn<MonthlyTotal, BigDecimal> moneyColumn(String title, Function<MonthlyTotal, BigDecimal> getter,
                                                             boolean signed) {
        TableColumn<MonthlyTotal, BigDecimal> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(getter.apply(data.getValue())));
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal value, boolean empty) {
                super.updateItem(value, empty);
                getStyleClass().removeAll("text-income", "text-expense", "text-subtle");
                if (empty || value == null) {
                    setText(null);
                    return;
                }
                if (value.signum() == 0) {
                    setText(CurrencyUtil.format(value));
                    getStyleClass().add("text-subtle");
                } else if (signed) {
                    setText(CurrencyUtil.formatSigned(value));
                    getStyleClass().add(value.signum() > 0 ? "text-income" : "text-expense");
                } else {
                    setText(CurrencyUtil.format(value));
                }
            }
        });
        column.getStyleClass().add("amount-column");
        column.setSortable(false);
        return column;
    }

    /** Meses considerados na média: os decorridos até agora no ano atual, ou 12 nos demais anos. */
    private int monthsConsidered(int year) {
        YearMonth currentMonth = YearMonth.now();
        if (year == currentMonth.getYear()) {
            return currentMonth.getMonthValue();
        }
        return 12;
    }

    private BigDecimal sum(List<MonthlyTotal> totals, Function<MonthlyTotal, BigDecimal> getter) {
        return totals.stream().map(getter).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Porcentagem no padrão brasileiro, ex.: "47,6%". */
    private static String formatPercent(BigDecimal percent) {
        return percent.toPlainString().replace('.', ',') + "%";
    }
}
