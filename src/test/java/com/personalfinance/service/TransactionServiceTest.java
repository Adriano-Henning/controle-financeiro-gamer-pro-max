package com.personalfinance.service;

import com.personalfinance.database.DatabaseManager;
import com.personalfinance.model.Category;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionFilter;
import com.personalfinance.model.TransactionType;
import com.personalfinance.repository.CategoryRepository;
import com.personalfinance.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testes das regras de cadastro, edição, exclusão, validação e busca de movimentações,
 * cada um sobre um banco temporário recém-criado.
 */
class TransactionServiceTest {

    @TempDir
    Path tempDir;

    private TransactionService transactionService;
    private CategoryService categoryService;
    private DatabaseManager databaseManager;

    @BeforeEach
    void setUp() {
        databaseManager = new DatabaseManager(tempDir.resolve("test.db"));
        databaseManager.initialize();
        CategoryRepository categoryRepository = new CategoryRepository(databaseManager);
        transactionService = new TransactionService(new TransactionRepository(databaseManager), categoryRepository);
        categoryService = new CategoryService(categoryRepository);
    }

    @Test
    void savesAndReadsTransaction() {
        Transaction saved = transactionService.save(
                new Transaction("  Mercado  ", new BigDecimal("150.75"), expenseCategory("Alimentação"),
                        LocalDate.of(2026, 3, 10)));

        assertNotNull(saved.getId());
        List<Transaction> all = transactionService.findByFilter(TransactionFilter.empty());
        assertEquals(1, all.size());
        assertEquals("Mercado", all.get(0).getDescription());
        assertEquals(new BigDecimal("150.75"), all.get(0).getAmount());
        assertEquals(TransactionType.EXPENSE, all.get(0).getType());
    }

    @Test
    void dataPersistsAfterReopeningDatabase() {
        transactionService.save(new Transaction("Salário", new BigDecimal("3000"), incomeCategory("Salário"),
                LocalDate.of(2026, 3, 5)));

        DatabaseManager reopened = new DatabaseManager(databaseManager.getDatabasePath());
        reopened.initialize();
        TransactionService newService = new TransactionService(
                new TransactionRepository(reopened), new CategoryRepository(reopened));

        assertEquals(1, newService.findByFilter(TransactionFilter.empty()).size());
    }

    @Test
    void updatesTransaction() {
        Transaction saved = transactionService.save(
                new Transaction("Ônibus", new BigDecimal("4.40"), expenseCategory("Transporte"),
                        LocalDate.of(2026, 3, 1)));

        saved.setDescription("Uber");
        saved.setAmount(new BigDecimal("22.90"));
        transactionService.save(saved);

        Transaction reloaded = transactionService.findByFilter(TransactionFilter.empty()).get(0);
        assertEquals("Uber", reloaded.getDescription());
        assertEquals(new BigDecimal("22.90"), reloaded.getAmount());
    }

    @Test
    void deletesTransaction() {
        Transaction saved = transactionService.save(
                new Transaction("Cinema", new BigDecimal("40"), expenseCategory("Lazer"), LocalDate.of(2026, 3, 1)));

        transactionService.delete(saved);

        // A lista fica vazia, e excluir de novo deve falhar, pois o registro não existe mais.
        assertTrue(transactionService.findByFilter(TransactionFilter.empty()).isEmpty());
        assertThrows(ValidationException.class, () -> transactionService.delete(saved));
    }

    @Test
    void rejectsInvalidData() {
        Category food = expenseCategory("Alimentação");
        LocalDate today = LocalDate.now();

        // Na ordem: descrição em branco, valor negativo, valor zero, fração de centavo,
        // sem categoria, sem data e descrição acima do limite. Nada pode ter sido gravado.
        assertThrows(ValidationException.class,
                () -> transactionService.save(new Transaction("  ", BigDecimal.TEN, food, today)));
        assertThrows(ValidationException.class,
                () -> transactionService.save(new Transaction("Café", new BigDecimal("-5"), food, today)));
        assertThrows(ValidationException.class,
                () -> transactionService.save(new Transaction("Café", BigDecimal.ZERO, food, today)));
        assertThrows(ValidationException.class,
                () -> transactionService.save(new Transaction("Café", new BigDecimal("1.234"), food, today)));
        assertThrows(ValidationException.class,
                () -> transactionService.save(new Transaction("Café", BigDecimal.TEN, null, today)));
        assertThrows(ValidationException.class,
                () -> transactionService.save(new Transaction("Café", BigDecimal.TEN, food, null)));
        assertThrows(ValidationException.class,
                () -> transactionService.save(new Transaction("x".repeat(81), BigDecimal.TEN, food, today)));
        assertTrue(transactionService.findByFilter(TransactionFilter.empty()).isEmpty());
    }

    @Test
    void filtersByTypeCategoryDateAndText() {
        transactionService.save(new Transaction("Salário março", new BigDecimal("3000"), incomeCategory("Salário"),
                LocalDate.of(2026, 3, 5)));
        transactionService.save(new Transaction("Aluguel", new BigDecimal("1200"), expenseCategory("Moradia"),
                LocalDate.of(2026, 3, 10)));
        transactionService.save(new Transaction("Mercado", new BigDecimal("300"), expenseCategory("Alimentação"),
                LocalDate.of(2026, 4, 2)));

        assertEquals(2, transactionService.findByFilter(TransactionFilter.byType(TransactionType.EXPENSE)).size());
        assertEquals(1, transactionService.findByFilter(
                new TransactionFilter(null, null, null, expenseCategory("Moradia"), null)).size());
        assertEquals(2, transactionService.findByFilter(
                new TransactionFilter(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31), null, null, null)).size());
        assertEquals(1, transactionService.findByFilter(
                new TransactionFilter(null, null, null, null, "merc")).size());

        // Sem filtro, a lista vem da data mais recente para a mais antiga.
        List<Transaction> all = transactionService.findByFilter(TransactionFilter.empty());
        assertEquals("Mercado", all.get(0).getDescription());
    }

    /**
     * "%" e "_" são curingas do LIKE. Sem o escape, "%" encontraria tudo e "_" encontraria
     * qualquer texto com pelo menos um caractere. Aqui eles devem ser buscados literalmente.
     */
    @Test
    void searchTreatsWildcardCharactersAsPlainText() {
        transactionService.save(new Transaction("Desconto 10%", new BigDecimal("50"), incomeCategory("Vendas"),
                LocalDate.of(2026, 3, 5)));
        transactionService.save(new Transaction("Mercado", new BigDecimal("300"), expenseCategory("Alimentação"),
                LocalDate.of(2026, 3, 6)));

        assertEquals(1, transactionService.findByFilter(new TransactionFilter(null, null, null, null, "%")).size());
        assertEquals(0, transactionService.findByFilter(new TransactionFilter(null, null, null, null, "_")).size());
    }

    private Category expenseCategory(String name) {
        return findCategory(TransactionType.EXPENSE, name);
    }

    private Category incomeCategory(String name) {
        return findCategory(TransactionType.INCOME, name);
    }

    private Category findCategory(TransactionType type, String name) {
        return categoryService.findByType(type).stream()
                .filter(category -> category.getName().equals(name))
                .findFirst()
                .orElseThrow();
    }
}
