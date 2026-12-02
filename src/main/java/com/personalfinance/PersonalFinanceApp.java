package com.personalfinance;

import com.personalfinance.controller.MainController;
import com.personalfinance.database.DatabaseException;
import com.personalfinance.database.DatabaseManager;
import com.personalfinance.repository.CategoryRepository;
import com.personalfinance.repository.TransactionRepository;
import com.personalfinance.service.CategoryService;
import com.personalfinance.service.ReportService;
import com.personalfinance.service.TransactionService;
import com.personalfinance.util.CurrencyUtil;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Classe da aplicação JavaFX. Faz a montagem de todas as camadas (banco, repositórios e
 * serviços), carrega a janela principal e entrega o controle ao {@link MainController}.
 *
 * <p>As dependências são criadas manualmente aqui, em um único lugar, em vez de usar um
 * framework de injeção: o aplicativo é pequeno e assim o fluxo de inicialização fica explícito.</p>
 */
public class PersonalFinanceApp extends Application {

    public static final String APP_NAME = "Controle Financeiro Gamer Pro Max";

    private static final Logger LOGGER = Logger.getLogger(PersonalFinanceApp.class.getName());

    @Override
    public void start(Stage stage) throws Exception {
        // Garante textos de componentes padrão (ex.: DatePicker) em português, independente do sistema.
        Locale.setDefault(CurrencyUtil.BRAZIL);

        // Sem banco não há o que mostrar: o erro é exibido e o aplicativo é encerrado.
        DatabaseManager databaseManager = new DatabaseManager(DatabaseManager.DEFAULT_DATABASE_PATH);
        try {
            databaseManager.initialize();
        } catch (DatabaseException e) {
            LOGGER.log(Level.SEVERE, "Falha ao iniciar o banco de dados", e);
            showStartupError(e);
            Platform.exit();
            return;
        }

        CategoryRepository categoryRepository = new CategoryRepository(databaseManager);
        TransactionRepository transactionRepository = new TransactionRepository(databaseManager);

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        Parent root = loader.load();
        MainController mainController = loader.getController();

        Scene scene = new Scene(root, 1320, 840);
        scene.getStylesheets().add(stylesheet());

        stage.setTitle(APP_NAME);
        stage.getIcons().add(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/images/icon.png"))));
        // Tamanho mínimo em que todas as telas cabem sem cortar conteúdo.
        stage.setMinWidth(1120);
        stage.setMinHeight(720);
        stage.setScene(scene);

        mainController.setup(
                new TransactionService(transactionRepository, categoryRepository),
                new CategoryService(categoryRepository),
                new ReportService(transactionRepository)
        );
        // Qualquer exceção não tratada na thread da interface vira um diálogo de erro,
        // em vez de falhar em silêncio e deixar a tela em um estado inconsistente.
        Thread.currentThread().setUncaughtExceptionHandler(
                (thread, error) -> mainController.showUnexpectedError(error));

        stage.show();
    }

    /**
     * Erro na inicialização. Usa o {@link Alert} nativo do JavaFX porque, nesse momento,
     * a janela principal e o {@code ModalManager} ainda não existem.
     */
    private void showStartupError(DatabaseException error) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(APP_NAME);
        alert.setHeaderText("Não foi possível iniciar o banco de dados");
        String cause = error.getCause() != null ? "\n\nDetalhes: " + error.getCause().getMessage() : "";
        alert.setContentText(error.getMessage() + cause);
        alert.getDialogPane().getStylesheets().add(stylesheet());
        alert.showAndWait();
    }

    private String stylesheet() {
        return Objects.requireNonNull(getClass().getResource("/css/style.css")).toExternalForm();
    }
}
