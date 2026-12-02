package com.personalfinance.database;

import com.personalfinance.model.TransactionType;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Map;

/** Abre conexões com o SQLite e prepara o banco na inicialização. */
public class DatabaseManager {

    public static final Path DEFAULT_DATABASE_PATH = Path.of("database", "personal-finance.db");

    private static final String SCHEMA_RESOURCE = "/sql/schema.sql";

    private static final Map<TransactionType, List<String>> DEFAULT_CATEGORIES = Map.of(
            TransactionType.INCOME, List.of("Salário", "Freelance", "Investimentos", "Vendas", "Outros"),
            TransactionType.EXPENSE, List.of("Alimentação", "Transporte", "Moradia", "Educação",
                    "Saúde", "Lazer", "Compras", "Outros")
    );

    private final Path databasePath;
    private final String url;

    public DatabaseManager(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath();
        this.url = "jdbc:sqlite:" + this.databasePath;
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    public Connection getConnection() {
        try {
            Connection connection = DriverManager.getConnection(url);
            // No SQLite as chaves estrangeiras vêm desligadas e valem por conexão.
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
            return connection;
        } catch (SQLException e) {
            throw new DatabaseException("Não foi possível conectar ao banco de dados em " + databasePath, e);
        }
    }

    /** Cria pasta, tabelas e categorias padrão. Pode ser executado várias vezes. */
    public void initialize() {
        createDatabaseFolder();
        createTables();
        insertDefaultCategories();
    }

    private void createDatabaseFolder() {
        Path folder = databasePath.getParent();
        if (folder == null) {
            return;
        }
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new DatabaseException("Não foi possível criar a pasta do banco de dados: " + folder, e);
        }
    }

    private void createTables() {
        String schema = readSchema();
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            // O JDBC executa um comando por vez.
            for (String sql : schema.split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao criar as tabelas do banco de dados.", e);
        }
    }

    private String readSchema() {
        try (InputStream input = DatabaseManager.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("Arquivo de schema não encontrado: " + SCHEMA_RESOURCE);
            }
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DatabaseException("Erro ao ler o arquivo de schema.", e);
        }
    }

    private void insertDefaultCategories() {
        // OR IGNORE + UNIQUE(name, type) evita duplicar categorias já existentes.
        String sql = "INSERT OR IGNORE INTO categories (name, type) VALUES (?, ?)";
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            for (TransactionType type : TransactionType.values()) {
                for (String name : DEFAULT_CATEGORIES.get(type)) {
                    statement.setString(1, name);
                    statement.setString(2, type.name());
                    statement.addBatch();
                }
            }
            statement.executeBatch();
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao cadastrar as categorias padrão.", e);
        }
    }
}
