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

/**
 * Ponto único de acesso ao arquivo SQLite.
 *
 * <p>Responsável por abrir conexões já configuradas e por preparar o banco na primeira
 * execução: cria a pasta, as tabelas (a partir de {@code /sql/schema.sql}) e as categorias
 * padrão. A inicialização é idempotente, então pode rodar a cada abertura do aplicativo
 * sem duplicar dados.</p>
 */
public class DatabaseManager {

    /** Caminho usado pelo aplicativo, relativo à pasta de onde ele é executado. */
    public static final Path DEFAULT_DATABASE_PATH = Path.of("database", "personal-finance.db");

    private static final String SCHEMA_RESOURCE = "/sql/schema.sql";

    /** Categorias criadas automaticamente. "Outros" fica por último em cada tipo. */
    private static final Map<TransactionType, List<String>> DEFAULT_CATEGORIES = Map.of(
            TransactionType.INCOME, List.of("Salário", "Freelance", "Investimentos", "Vendas", "Outros"),
            TransactionType.EXPENSE, List.of("Alimentação", "Transporte", "Moradia", "Educação",
                    "Saúde", "Lazer", "Compras", "Outros")
    );

    private final Path databasePath;
    private final String url;

    /**
     * @param databasePath arquivo do banco; é convertido para caminho absoluto para que as
     *                     mensagens de erro mostrem exatamente onde o aplicativo procurou o arquivo
     */
    public DatabaseManager(Path databasePath) {
        this.databasePath = databasePath.toAbsolutePath();
        this.url = "jdbc:sqlite:" + this.databasePath;
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    /**
     * Abre uma nova conexão. Quem chama é responsável por fechá-la (try-with-resources).
     *
     * <p>No SQLite a verificação de chaves estrangeiras vem desligada e vale por conexão,
     * por isso o {@code PRAGMA foreign_keys} é executado sempre que uma conexão é aberta.
     * Sem ele, a regra {@code ON DELETE RESTRICT} das categorias seria ignorada.</p>
     */
    public Connection getConnection() {
        try {
            Connection connection = DriverManager.getConnection(url);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
            return connection;
        } catch (SQLException e) {
            throw new DatabaseException("Não foi possível conectar ao banco de dados em " + databasePath, e);
        }
    }

    /** Prepara o banco para uso. Seguro para chamar em todas as inicializações. */
    public void initialize() {
        createDatabaseFolder();
        createTables();
        insertDefaultCategories();
    }

    /** O driver do SQLite cria o arquivo, mas não a pasta; ela precisa existir antes. */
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

    /**
     * Executa o script de schema. O JDBC executa um comando por vez, então o arquivo é
     * dividido pelos ";". O script usa {@code IF NOT EXISTS}, o que o torna repetível.
     */
    private void createTables() {
        String schema = readSchema();
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : schema.split(";")) {
                if (!sql.isBlank()) {
                    statement.execute(sql);
                }
            }
        } catch (SQLException e) {
            throw new DatabaseException("Erro ao criar as tabelas do banco de dados.", e);
        }
    }

    /** Lê o schema empacotado junto com a aplicação (pasta resources). */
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

    /**
     * Cadastra as categorias padrão em lote. O {@code INSERT OR IGNORE}, combinado com a
     * restrição {@code UNIQUE(name, type)} da tabela, faz com que categorias já existentes
     * sejam simplesmente ignoradas nas execuções seguintes.
     */
    private void insertDefaultCategories() {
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
