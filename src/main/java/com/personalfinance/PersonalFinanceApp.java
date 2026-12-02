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

/** Inicializa o banco, monta as camadas da aplicação e abre a janela principal. */
public class PersonalFinanceApp extends Application {

    public static final String APP_NAME = "Controle Financeiro Gamer Pro Max";

    private static final Logger LOGGER = Logger.getLogger(PersonalFinanceApp.class.getName());

    @Override
    public void start(Stage stage) throws Exception {
        Locale.setDefault(CurrencyUtil.BRAZIL);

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
        stage.setMinWidth(1120);
        stage.setMinHeight(720);
        stage.setScene(scene);

        mainController.setup(
                new TransactionService(transactionRepository, categoryRepository),
                new CategoryService(categoryRepository),
                new ReportService(transactionRepository)
        );
        // Erros não tratados na interface viram um diálogo em vez de falhar em silêncio.
        Thread.currentThread().setUncaughtExceptionHandler(
                (thread, error) -> mainController.showUnexpectedError(error));

        stage.show();
    }

    /** Usa o Alert nativo porque a janela principal ainda não existe. */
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
