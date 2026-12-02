package com.personalfinance.repository;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.database.DatabaseManager;
import com.personalfinance.model.Category;
import com.personalfinance.model.CategoryTotal;
import com.personalfinance.model.FinancialSummary;
import com.personalfinance.model.MonthlyTotal;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionFilter;
import com.personalfinance.model.TransactionType;
import com.personalfinance.util.CurrencyUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Acesso à tabela {@code transactions}: CRUD, buscas com filtro e consultas agregadas
 * usadas pelo dashboard e pelos relatórios.
 *
 * <p>Convenções do banco:</p>
 * <ul>
 *     <li>valores são gravados em centavos ({@code amount_cents}, INTEGER) para evitar
 *     erros de arredondamento de ponto flutuante; a conversão é feita por {@link CurrencyUtil};</li>
 *     <li>datas são gravadas como texto ISO ({@code yyyy-MM-dd}), formato que mantém a ordem
 *     cronológica na comparação de texto, o que permite usar {@code BETWEEN}, {@code >=} e {@code substr};</li>
 *     <li>todas as consultas usam {@link PreparedStatement}, nunca concatenando valores do usuário no SQL.</li>
 * </ul>
 */
public class TransactionRepository {

    /**
     * SELECT base com os dados da categoria. O {@code WHERE 1 = 1} é um ponto de partida
     * neutro: os filtros opcionais podem ser acrescentados sempre com {@code " AND ..."}.
     */
    private static final String SELECT_WITH_CATEGORY = """
            SELECT t.id, t.description, t.amount_cents, t.date,
                   c.id AS category_id, c.name AS category_name, c.type AS category_type
            FROM transactions t
            JOIN categories c ON c.id = t.category_id
            WHERE 1 = 1
            """;

    /** Mais recentes primeiro; o id desempata movimentações do mesmo dia (a última cadastrada vem antes). */
    private static final String NEWEST_FIRST = " ORDER BY t.date DESC, t.id DESC";

    private final DatabaseManager databaseManager;

    public TransactionRepository(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /**
     * Insere a movimentação e preenche o id gerado pelo banco no próprio objeto.
     *
     * @return a mesma instância recebida, agora com id
     */
    public Transaction insert(Transaction transaction) {
        String sql = "INSERT INTO transactions (description, amount_cents, category_id, date) VALUES (?, ?, ?, ?)";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fillWriteParameters(statement, transaction);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    transaction.setId(keys.getInt(1));
                }
            }
            return transaction;
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao salvar a movimentação.", e);
        }
    }

    /** @return {@code false} se nenhuma linha com esse id existir (ex.: foi excluída em outra tela) */
    public boolean update(Transaction transaction) {
        String sql = "UPDATE transactions SET description = ?, amount_cents = ?, category_id = ?, date = ? WHERE id = ?";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillWriteParameters(statement, transaction);
            statement.setInt(5, transaction.getId());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao atualizar a movimentação.", e);
        }
    }

    /** @return {@code true} se a movimentação existia e foi removida */
    public boolean delete(int id) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement("DELETE FROM transactions WHERE id = ?")) {
            statement.setInt(1, id);
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao excluir a movimentação.", e);
        }
    }

    /** Últimas {@code limit} movimentações, usadas na lista do dashboard. */
    public List<Transaction> findRecent(int limit) {
        return findTransactions(SELECT_WITH_CATEGORY + NEWEST_FIRST + " LIMIT ?", List.of(limit));
    }

    /**
     * Busca dinâmica: cada critério preenchido no filtro acrescenta uma condição ao SQL e
     * o respectivo valor à lista de parâmetros, na mesma ordem dos {@code ?}.
     */
    public List<Transaction> findByFilter(TransactionFilter filter) {
        StringBuilder sql = new StringBuilder(SELECT_WITH_CATEGORY);
        List<Object> parameters = new ArrayList<>();

        appendDateRange(sql, parameters, filter.startDate(), filter.endDate());
        if (filter.type() != null) {
            sql.append(" AND c.type = ?");
            parameters.add(filter.type().name());
        }
        if (filter.category() != null) {
            sql.append(" AND c.id = ?");
            parameters.add(filter.category().getId());
        }
        // Busca por trecho na descrição ou na categoria. O texto digitado é escapado para que
        // "%" e "_" sejam procurados literalmente, e não tratados como curingas do LIKE.
        if (filter.searchText() != null && !filter.searchText().isBlank()) {
            sql.append(" AND (t.description LIKE ? ESCAPE '\\' OR c.name LIKE ? ESCAPE '\\')");
            String pattern = "%" + escapeLikePattern(filter.searchText().trim()) + "%";
            parameters.add(pattern);
            parameters.add(pattern);
        }

        sql.append(NEWEST_FIRST);
        return findTransactions(sql.toString(), parameters);
    }

    /**
     * Soma receitas e despesas em uma única consulta, separando-as com {@code CASE}.
     * O {@code COALESCE} garante zero (e não {@code null}) quando não há movimentações.
     *
     * @param startDate início do período, ou {@code null} para não limitar
     * @param endDate   fim do período, ou {@code null} para não limitar
     */
    public FinancialSummary findSummary(LocalDate startDate, LocalDate endDate) {
        StringBuilder sql = new StringBuilder("""
                SELECT COALESCE(SUM(CASE WHEN c.type = 'INCOME' THEN t.amount_cents END), 0) AS income,
                       COALESCE(SUM(CASE WHEN c.type = 'EXPENSE' THEN t.amount_cents END), 0) AS expense
                FROM transactions t
                JOIN categories c ON c.id = t.category_id
                WHERE 1 = 1
                """);
        List<Object> parameters = new ArrayList<>();
        appendDateRange(sql, parameters, startDate, endDate);

        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            setParameters(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return new FinancialSummary(
                        CurrencyUtil.fromCents(resultSet.getLong("income")),
                        CurrencyUtil.fromCents(resultSet.getLong("expense"))
                );
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao calcular os totais.", e);
        }
    }

    /**
     * Receitas e despesas agrupadas por mês. O mês é extraído dos 7 primeiros caracteres
     * da data ISO ({@code yyyy-MM}). Meses sem movimentação não aparecem no resultado;
     * quem chama é responsável por preenchê-los com zero, se precisar.
     */
    public List<MonthlyTotal> findMonthlyTotals(LocalDate startDate, LocalDate endDate) {
        String sql = """
                SELECT substr(t.date, 1, 7) AS month,
                       SUM(CASE WHEN c.type = 'INCOME' THEN t.amount_cents ELSE 0 END) AS income,
                       SUM(CASE WHEN c.type = 'EXPENSE' THEN t.amount_cents ELSE 0 END) AS expense
                FROM transactions t
                JOIN categories c ON c.id = t.category_id
                WHERE t.date BETWEEN ? AND ?
                GROUP BY month
                ORDER BY month
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, startDate.toString());
            statement.setString(2, endDate.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                List<MonthlyTotal> totals = new ArrayList<>();
                while (resultSet.next()) {
                    totals.add(new MonthlyTotal(
                            YearMonth.parse(resultSet.getString("month")),
                            CurrencyUtil.fromCents(resultSet.getLong("income")),
                            CurrencyUtil.fromCents(resultSet.getLong("expense"))
                    ));
                }
                return totals;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao calcular os totais mensais.", e);
        }
    }

    /** Total por categoria de um tipo no período, da maior para a menor soma. */
    public List<CategoryTotal> findTotalsByCategory(TransactionType type, LocalDate startDate, LocalDate endDate) {
        String sql = """
                SELECT c.name AS category_name, SUM(t.amount_cents) AS total
                FROM transactions t
                JOIN categories c ON c.id = t.category_id
                WHERE c.type = ? AND t.date BETWEEN ? AND ?
                GROUP BY c.id, c.name
                ORDER BY total DESC
                """;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, type.name());
            statement.setString(2, startDate.toString());
            statement.setString(3, endDate.toString());
            try (ResultSet resultSet = statement.executeQuery()) {
                List<CategoryTotal> totals = new ArrayList<>();
                while (resultSet.next()) {
                    totals.add(new CategoryTotal(
                            resultSet.getString("category_name"),
                            CurrencyUtil.fromCents(resultSet.getLong("total"))
                    ));
                }
                return totals;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao calcular os totais por categoria.", e);
        }
    }

    /** Anos que possuem ao menos uma movimentação, do mais recente para o mais antigo. */
    public List<Integer> findYearsWithTransactions() {
        String sql = "SELECT DISTINCT CAST(substr(date, 1, 4) AS INTEGER) AS year FROM transactions ORDER BY year DESC";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<Integer> years = new ArrayList<>();
            while (resultSet.next()) {
                years.add(resultSet.getInt("year"));
            }
            return years;
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao buscar os anos com movimentações.", e);
        }
    }

    /** Executa um SELECT baseado em {@link #SELECT_WITH_CATEGORY} e converte cada linha. */
    private List<Transaction> findTransactions(String sql, List<?> parameters) {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            setParameters(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Transaction> transactions = new ArrayList<>();
                while (resultSet.next()) {
                    transactions.add(mapRow(resultSet));
                }
                return transactions;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao buscar as movimentações.", e);
        }
    }

    /** Acrescenta os limites de data informados (cada um é opcional e inclusivo). */
    private static void appendDateRange(StringBuilder sql, List<Object> parameters,
                                        LocalDate startDate, LocalDate endDate) {
        if (startDate != null) {
            sql.append(" AND t.date >= ?");
            parameters.add(startDate.toString());
        }
        if (endDate != null) {
            sql.append(" AND t.date <= ?");
            parameters.add(endDate.toString());
        }
    }

    /**
     * Escapa os caracteres especiais do LIKE usando "\" (declarado no {@code ESCAPE '\'}).
     * A barra é escapada primeiro para não duplicar os escapes adicionados em seguida.
     */
    private static String escapeLikePattern(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /** Parâmetros 1 a 4, comuns ao INSERT e ao UPDATE (o valor é convertido para centavos). */
    private static void fillWriteParameters(PreparedStatement statement, Transaction transaction) throws SQLException {
        statement.setString(1, transaction.getDescription());
        statement.setLong(2, CurrencyUtil.toCents(transaction.getAmount()));
        statement.setInt(3, transaction.getCategory().getId());
        statement.setString(4, transaction.getDate().toString());
    }

    /** Associa os valores aos {@code ?} do SQL, na ordem da lista (JDBC começa em 1). */
    private static void setParameters(PreparedStatement statement, List<?> parameters) throws SQLException {
        for (int i = 0; i < parameters.size(); i++) {
            statement.setObject(i + 1, parameters.get(i));
        }
    }

    /** Monta a movimentação e sua categoria a partir de uma linha do SELECT com JOIN. */
    private static Transaction mapRow(ResultSet resultSet) throws SQLException {
        Category category = new Category(
                resultSet.getInt("category_id"),
                resultSet.getString("category_name"),
                TransactionType.valueOf(resultSet.getString("category_type"))
        );
        return new Transaction(
                resultSet.getInt("id"),
                resultSet.getString("description"),
                CurrencyUtil.fromCents(resultSet.getLong("amount_cents")),
                category,
                LocalDate.parse(resultSet.getString("date"))
        );
    }
}
