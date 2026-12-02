package com.personalfinance.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void createsDatabaseFileTablesAndDefaultCategories() throws SQLException {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("data").resolve("test.db"));
        manager.initialize();

        assertTrue(Files.exists(manager.getDatabasePath()));
        assertEquals(13, countCategories(manager)); // 5 de receita + 8 de despesa
    }

    @Test
    void initializingTwiceDoesNotDuplicateCategories() throws SQLException {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("test.db"));
        manager.initialize();
        manager.initialize();

        assertEquals(13, countCategories(manager));
    }

    @Test
    void foreignKeysAreEnforced() {
        DatabaseManager manager = new DatabaseManager(tempDir.resolve("test.db"));
        manager.initialize();

        assertThrows(SQLException.class, () -> {
            try (Connection connection = manager.getConnection();
                 Statement statement = connection.createStatement()) {
                statement.executeUpdate("INSERT INTO transactions (description, amount_cents, category_id, date) "
                        + "VALUES ('Teste', 100, 9999, '2026-01-01')");
            }
        });
    }

    private int countCategories(DatabaseManager manager) throws SQLException {
        try (Connection connection = manager.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM categories")) {
            return resultSet.getInt(1);
        }
    }
}
