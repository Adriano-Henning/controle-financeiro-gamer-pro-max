package com.personalfinance.service;

import com.personalfinance.model.BalancePoint;
import com.personalfinance.model.CategoryTotal;
import com.personalfinance.model.FinancialSummary;
import com.personalfinance.model.MonthlyTotal;
import com.personalfinance.model.TransactionType;
import com.personalfinance.repository.TransactionRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Cálculos de resumo usados pelo dashboard e pela tela de relatórios.
 *
 * <p>Os totais pesados são calculados no banco (SUM/GROUP BY); este serviço completa os
 * dados para exibição, por exemplo preenchendo meses sem movimentação e acumulando o saldo.</p>
 */
public class ReportService {

    private final TransactionRepository transactionRepository;

    public ReportService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    /** Totais de todo o histórico; o saldo resultante é o "saldo atual" do usuário. */
    public FinancialSummary getOverallSummary() {
        return transactionRepository.findSummary(null, null);
    }

    public FinancialSummary getMonthSummary(YearMonth month) {
        return transactionRepository.findSummary(month.atDay(1), month.atEndOfMonth());
    }

    /** Totais dos 12 meses do ano, sempre na ordem de janeiro a dezembro. */
    public List<MonthlyTotal> getMonthlyTotals(int year) {
        return getMonthlyTotals(YearMonth.of(year, 1), YearMonth.of(year, 12));
    }

    /**
     * Totais dos últimos {@code numberOfMonths} meses, terminando em {@code lastMonth} (incluído).
     * Ex.: lastMonth = dezembro e 6 meses resulta em julho a dezembro.
     */
    public List<MonthlyTotal> getLastMonthsTotals(YearMonth lastMonth, int numberOfMonths) {
        return getMonthlyTotals(lastMonth.minusMonths(numberOfMonths - 1L), lastMonth);
    }

    /** Despesas do ano agrupadas por categoria, da maior para a menor. */
    public List<CategoryTotal> getExpensesByCategory(int year) {
        return transactionRepository.findTotalsByCategory(
                TransactionType.EXPENSE, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    /** Despesas do mês agrupadas por categoria, da maior para a menor. */
    public List<CategoryTotal> getExpensesByCategory(YearMonth month) {
        return transactionRepository.findTotalsByCategory(
                TransactionType.EXPENSE, month.atDay(1), month.atEndOfMonth());
    }

    /**
     * Saldo acumulado ao fim de cada mês do ano.
     *
     * <p>O cálculo parte do saldo de tudo o que aconteceu até 31/12 do ano anterior, e não de
     * zero; assim o gráfico mostra o saldo real da conta em cada mês, e não só o resultado do ano.</p>
     */
    public List<BalancePoint> getBalanceEvolution(int year) {
        LocalDate lastDayOfPreviousYear = LocalDate.of(year - 1, 12, 31);
        BigDecimal runningBalance = transactionRepository.findSummary(null, lastDayOfPreviousYear).balance();

        List<BalancePoint> points = new ArrayList<>();
        for (MonthlyTotal total : getMonthlyTotals(year)) {
            runningBalance = runningBalance.add(total.balance());
            points.add(new BalancePoint(total.month(), runningBalance));
        }
        return points;
    }

    /**
     * Anos que podem ser escolhidos nos relatórios: os que têm movimentações e, mesmo
     * sem dados, o ano atual. Ordenados do mais recente para o mais antigo.
     */
    public List<Integer> getAvailableYears(int currentYear) {
        List<Integer> years = new ArrayList<>(transactionRepository.findYearsWithTransactions());
        if (!years.contains(currentYear)) {
            years.add(currentYear);
        }
        years.sort(Comparator.reverseOrder());
        return years;
    }

    /**
     * Totais de um intervalo de meses, com todos os meses presentes. O banco só retorna
     * meses que têm movimentações; os que faltam entram com zero, para que gráficos e tabelas
     * tenham sempre uma posição por mês.
     */
    private List<MonthlyTotal> getMonthlyTotals(YearMonth firstMonth, YearMonth lastMonth) {
        Map<YearMonth, MonthlyTotal> totalsByMonth = transactionRepository
                .findMonthlyTotals(firstMonth.atDay(1), lastMonth.atEndOfMonth())
                .stream()
                .collect(Collectors.toMap(MonthlyTotal::month, Function.identity()));

        List<MonthlyTotal> result = new ArrayList<>();
        for (YearMonth month = firstMonth; !month.isAfter(lastMonth); month = month.plusMonths(1)) {
            result.add(totalsByMonth.getOrDefault(month, new MonthlyTotal(month, BigDecimal.ZERO, BigDecimal.ZERO)));
        }
        return result;
    }
}
