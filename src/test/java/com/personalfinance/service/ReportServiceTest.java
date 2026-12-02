package com.personalfinance.service;

import com.personalfinance.database.DatabaseManager;
import com.personalfinance.model.BalancePoint;
import com.personalfinance.model.Category;
import com.personalfinance.model.CategoryTotal;
import com.personalfinance.model.FinancialSummary;
import com.personalfinance.model.MonthlyTotal;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionType;
import com.personalfinance.repository.CategoryRepository;
import com.personalfinance.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Testes dos cálculos de relatório sobre um conjunto fixo de lançamentos de teste,
 * gravados em um banco temporário:
 * <ul>
 *     <li>dezembro/2025: +1000,00 e -400,00 (saldo que entra em 2026: 600,00)</li>
 *     <li>janeiro/2026: +3000,00, -500,50 e -1200,00</li>
 *     <li>fevereiro/2026: nenhuma movimentação</li>
 *     <li>março/2026: +800,00 e -250,25</li>
 * </ul>
 */
class ReportServiceTest {

    @TempDir
    Path tempDir;

    private ReportService reportService;
    private TransactionService transactionService;
    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        DatabaseManager databaseManager = new DatabaseManager(tempDir.resolve("test.db"));
        databaseManager.initialize();
        CategoryRepository categoryRepository = new CategoryRepository(databaseManager);
        TransactionRepository transactionRepository = new TransactionRepository(databaseManager);
        reportService = new ReportService(transactionRepository);
        transactionService = new TransactionService(transactionRepository, categoryRepository);
        categoryService = new CategoryService(categoryRepository);

        add(TransactionType.INCOME, "Salário", "1000.00", LocalDate.of(2025, 12, 5));
        add(TransactionType.EXPENSE, "Moradia", "400.00", LocalDate.of(2025, 12, 10));
        add(TransactionType.INCOME, "Salário", "3000.00", LocalDate.of(2026, 1, 5));
        add(TransactionType.EXPENSE, "Alimentação", "500.50", LocalDate.of(2026, 1, 15));
        add(TransactionType.EXPENSE, "Moradia", "1200.00", LocalDate.of(2026, 1, 20));
        add(TransactionType.INCOME, "Freelance", "800.00", LocalDate.of(2026, 3, 8));
        add(TransactionType.EXPENSE, "Alimentação", "250.25", LocalDate.of(2026, 3, 12));
    }

    @Test
    void balanceIsIncomeMinusExpense() {
        FinancialSummary summary = reportService.getOverallSummary();

        assertEquals(new BigDecimal("4800.00"), summary.totalIncome());
        assertEquals(new BigDecimal("2350.75"), summary.totalExpense());
        assertEquals(new BigDecimal("2449.25"), summary.balance());
    }

    @Test
    void monthSummaryOnlyCountsThatMonth() {
        FinancialSummary january = reportService.getMonthSummary(YearMonth.of(2026, 1));

        assertEquals(new BigDecimal("3000.00"), january.totalIncome());
        assertEquals(new BigDecimal("1700.50"), january.totalExpense());
    }

    @Test
    void monthlyTotalsFillMonthsWithoutTransactions() {
        List<MonthlyTotal> totals = reportService.getMonthlyTotals(2026);

        assertEquals(12, totals.size());
        // Fevereiro (índice 1) não tem lançamentos, mas precisa aparecer zerado.
        assertEquals(0, BigDecimal.ZERO.compareTo(totals.get(1).income()));
        assertEquals(new BigDecimal("800.00"), totals.get(2).income());
        assertEquals(new BigDecimal("250.25"), totals.get(2).expense());
    }

    @Test
    void expensesByCategoryAreSortedByTotal() {
        List<CategoryTotal> totals = reportService.getExpensesByCategory(2026);

        assertEquals(2, totals.size());
        assertEquals("Moradia", totals.get(0).categoryName());
        assertEquals(new BigDecimal("750.75"), totals.get(1).total());
    }

    @Test
    void balanceEvolutionStartsFromPreviousYearBalance() {
        List<BalancePoint> evolution = reportService.getBalanceEvolution(2026);

        // Janeiro: 600,00 vindos de 2025 + 3000,00 - 1700,50. Os meses sem movimento repetem o saldo.
        assertEquals(new BigDecimal("1899.50"), evolution.get(0).balance());
        assertEquals(new BigDecimal("1899.50"), evolution.get(1).balance());
        assertEquals(new BigDecimal("2449.25"), evolution.get(2).balance());
        assertEquals(new BigDecimal("2449.25"), evolution.get(11).balance());
    }

    @Test
    void availableYearsIncludeCurrentYear() {
        assertEquals(List.of(2027, 2026, 2025), reportService.getAvailableYears(2027));
    }

    /** Cadastra um lançamento de teste, usando o nome da categoria também como descrição. */
    private void add(TransactionType type, String categoryName, String amount, LocalDate date) {
        Category category = categoryService.findByType(type).stream()
                .filter(c -> c.getName().equals(categoryName))
                .findFirst()
                .orElseThrow();
        transactionService.save(new Transaction(categoryName, new BigDecimal(amount), category, date));
    }
}
