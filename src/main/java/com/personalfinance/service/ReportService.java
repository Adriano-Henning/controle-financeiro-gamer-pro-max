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

/** Totais e séries usados no dashboard e nos relatórios. */
public class ReportService {

    private final TransactionRepository transactionRepository;

    public ReportService(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public FinancialSummary getOverallSummary() {
        return transactionRepository.findSummary(null, null);
    }

    public FinancialSummary getMonthSummary(YearMonth month) {
        return transactionRepository.findSummary(month.atDay(1), month.atEndOfMonth());
    }

    public List<MonthlyTotal> getMonthlyTotals(int year) {
        return getMonthlyTotals(YearMonth.of(year, 1), YearMonth.of(year, 12));
    }

    public List<MonthlyTotal> getLastMonthsTotals(YearMonth lastMonth, int numberOfMonths) {
        return getMonthlyTotals(lastMonth.minusMonths(numberOfMonths - 1L), lastMonth);
    }

    public List<CategoryTotal> getExpensesByCategory(int year) {
        return transactionRepository.findTotalsByCategory(
                TransactionType.EXPENSE, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    public List<CategoryTotal> getExpensesByCategory(YearMonth month) {
        return transactionRepository.findTotalsByCategory(
                TransactionType.EXPENSE, month.atDay(1), month.atEndOfMonth());
    }

    /** Saldo ao fim de cada mês, partindo do saldo acumulado até o ano anterior. */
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

    /** Anos com movimentações, sempre incluindo o atual, do mais recente ao mais antigo. */
    public List<Integer> getAvailableYears(int currentYear) {
        List<Integer> years = new ArrayList<>(transactionRepository.findYearsWithTransactions());
        if (!years.contains(currentYear)) {
            years.add(currentYear);
        }
        years.sort(Comparator.reverseOrder());
        return years;
    }

    /** Totais do intervalo, preenchendo com zero os meses sem movimentação. */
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
