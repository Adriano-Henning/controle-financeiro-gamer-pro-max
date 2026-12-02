package com.personalfinance.util;

import com.personalfinance.model.MonthlyTotal;
import javafx.scene.Node;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Tooltip;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.List;

/** Configurações compartilhadas pelos gráficos do dashboard e dos relatórios. */
public final class ChartUtil {

    /**
     * Paleta das categorias no gráfico de pizza, aplicada na ordem das categorias (da maior
     * para a menor despesa). Não contém verde, que na aplicação representa receita.
     */
    private static final String[] CATEGORY_COLORS = {
            "#D4A64A", "#6C9BD2", "#E06C66", "#A98BCF", "#5FAFAF", "#D9874A", "#C78BA8", "#8A8D92"
    };

    private ChartUtil() {
    }

    /** Cor da categoria na posição informada; as cores se repetem se houver mais categorias que cores. */
    public static String categoryColor(int index) {
        return CATEGORY_COLORS[index % CATEGORY_COLORS.length];
    }

    /**
     * Mostra os valores do eixo em formato curto ("4,0 mil"). O conversor só é usado para
     * exibir, por isso {@code fromString} não precisa ser implementado.
     */
    public static void useCompactCurrencyLabels(NumberAxis axis) {
        axis.setTickLabelFormatter(new StringConverter<>() {
            @Override
            public String toString(Number value) {
                return CurrencyUtil.formatCompact(value.doubleValue());
            }

            @Override
            public Number fromString(String text) {
                return null;
            }
        });
        axis.setMinorTickVisible(false);
    }

    /**
     * Preenche um gráfico de barras com receitas e despesas lado a lado, um grupo por mês,
     * e adiciona a cada barra um tooltip com o mês por extenso e o valor exato.
     */
    public static void showIncomeVersusExpense(BarChart<String, Number> chart, List<MonthlyTotal> totals) {
        XYChart.Series<String, Number> incomeSeries = new XYChart.Series<>();
        incomeSeries.setName("Receitas");
        XYChart.Series<String, Number> expenseSeries = new XYChart.Series<>();
        expenseSeries.setName("Despesas");

        for (MonthlyTotal total : totals) {
            String label = DateUtil.shortMonth(total.month());
            incomeSeries.getData().add(new XYChart.Data<>(label, total.income()));
            expenseSeries.getData().add(new XYChart.Data<>(label, total.expense()));
        }
        chart.getData().setAll(List.of(incomeSeries, expenseSeries));

        // Os nós gráficos das barras só existem depois que as séries são adicionadas ao gráfico,
        // por isso os tooltips são instalados nesta segunda passagem.
        for (int i = 0; i < totals.size(); i++) {
            MonthlyTotal total = totals.get(i);
            String month = DateUtil.fullMonth(total.month());
            installTooltip(incomeSeries.getData().get(i).getNode(),
                    month + "\nReceitas: " + CurrencyUtil.format(total.income()));
            installTooltip(expenseSeries.getData().get(i).getNode(),
                    month + "\nDespesas: " + CurrencyUtil.format(total.expense()));
        }
    }

    /**
     * Instala um tooltip que aparece quase imediatamente (o padrão do JavaFX é 1 segundo).
     * Ignora nós nulos, que podem ocorrer se o gráfico ainda não tiver criado o elemento.
     */
    public static void installTooltip(Node node, String text) {
        if (node == null) {
            return;
        }
        Tooltip tooltip = new Tooltip(text);
        tooltip.setShowDelay(Duration.millis(80));
        Tooltip.install(node, tooltip);
    }
}
