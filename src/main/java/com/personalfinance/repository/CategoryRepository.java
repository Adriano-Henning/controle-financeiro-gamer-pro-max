package com.personalfinance.repository;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.database.DatabaseManager;
import com.personalfinance.model.Category;
import com.personalfinance.model.TransactionType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Acesso de leitura à tabela {@code categories}. As categorias são criadas pelo
 * {@link DatabaseManager}, então este repositório não tem operações de escrita.
 */
public class CategoryRepository {

    /** Ordena por nome, mas sempre deixa "Outros" no fim da lista, por ser a opção genérica. */
    private static final String ORDER_BY = " ORDER BY CASE WHEN name = 'Outros' THEN 1 ELSE 0 END, name";

    private final DatabaseManager databaseManager;

    public CategoryRepository(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /** Lista as categorias de um tipo, já na ordem de exibição. */
    public List<Category> findByType(TransactionType type) {
        String sql = "SELECT id, name, type FROM categories WHERE type = ?" + ORDER_BY;
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, type.name());
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Category> categories = new ArrayList<>();
                while (resultSet.next()) {
                    categories.add(mapRow(resultSet));
                }
                return categories;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao buscar as categorias.", e);
        }
    }

    public Optional<Category> findById(int id) {
        String sql = "SELECT id, name, type FROM categories WHERE id = ?";
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapRow(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao buscar a categoria.", e);
        }
    }

    /** Converte a linha atual do ResultSet em uma {@link Category}. */
    private Category mapRow(ResultSet resultSet) throws SQLException {
        return new Category(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                TransactionType.valueOf(resultSet.getString("type"))
        );
    }
}
