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

/** Relatórios do ano selecionado: indicadores, gráficos e resumo mensal. */
public class ReportsController implements PageController {

    /** Alturas usadas para a tabela mensal exibir as 12 linhas sem rolagem. */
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
        yearCombo.setValue(currentYear);
        yearCombo.valueProperty().addListener((obs, old, year) -> {
            if (year != null) {
                loadReports(year);
            }
        });

        loadReports(currentYear);
    }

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

    /** Pizza com legenda própria (valor e percentual), usando as mesmas cores nas fatias. */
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

    /** No ano atual, omite os meses futuros. */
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
        double height = TABLE_HEADER_HEIGHT + TABLE_ROW_HEIGHT * 12 + 2;
        monthlyTable.setMinHeight(height);
        monthlyTable.setPrefHeight(height);
        monthlyTable.setMaxHeight(height);
    }

    /** @param signed exibe sinal e cor (coluna de resultado); zero aparece discreto */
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

    /** Meses usados na média: os já decorridos no ano atual, ou 12. */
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

    private static String formatPercent(BigDecimal percent) {
        return percent.toPlainString().replace('.', ',') + "%";
    }
}
