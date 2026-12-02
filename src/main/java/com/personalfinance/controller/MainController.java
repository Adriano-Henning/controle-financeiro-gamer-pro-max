package com.personalfinance.controller;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.model.FinancialSummary;
import com.personalfinance.service.CategoryService;
import com.personalfinance.service.ReportService;
import com.personalfinance.service.TransactionService;
import com.personalfinance.util.CurrencyUtil;
import com.personalfinance.util.DateUtil;
import com.personalfinance.util.Icons;
import com.personalfinance.util.ModalManager;
import com.personalfinance.util.ToastNotifier;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Janela principal: menu lateral, troca de telas e camadas de modal e notificações. */
public class MainController implements Navigator {

    private static final Logger LOGGER = Logger.getLogger(MainController.class.getName());

    @FXML
    private StackPane contentArea;
    @FXML
    private StackPane modalLayer;
    @FXML
    private StackPane toastLayer;
    @FXML
    private StackPane brandMark;
    @FXML
    private ToggleButton dashboardButton;
    @FXML
    private ToggleButton incomeButton;
    @FXML
    private ToggleButton expenseButton;
    @FXML
    private ToggleButton historyButton;
    @FXML
    private ToggleButton reportsButton;
    @FXML
    private Label sidebarBalanceLabel;
    @FXML
    private Label sidebarMonthLabel;

    private final ToggleGroup navigationGroup = new ToggleGroup();
    private final Map<Page, ToggleButton> navigationButtons = new EnumMap<>(Page.class);
    private AppContext context;

    @FXML
    private void initialize() {
        ImageView logo = new ImageView(new Image(
                Objects.requireNonNull(getClass().getResourceAsStream("/images/logo.png"))));
        logo.setFitWidth(32);
        logo.setFitHeight(32);
        logo.setSmooth(true);
        brandMark.getChildren().add(logo);

        configureNavigation(Page.DASHBOARD, dashboardButton, Icons.DASHBOARD);
        configureNavigation(Page.INCOMES, incomeButton, Icons.INCOME);
        configureNavigation(Page.EXPENSES, expenseButton, Icons.EXPENSE);
        configureNavigation(Page.HISTORY, historyButton, Icons.HISTORY);
        configureNavigation(Page.REPORTS, reportsButton, Icons.REPORTS);
    }

    public void setup(TransactionService transactionService, CategoryService categoryService,
                      ReportService reportService) {
        context = new AppContext(
                transactionService,
                categoryService,
                reportService,
                new ModalManager(modalLayer),
                new ToastNotifier(toastLayer),
                this
        );
        notifyDataChanged();
        goTo(Page.DASHBOARD);
    }

    /** Recarrega o FXML da página a cada navegação, para exibir dados atualizados. */
    @Override
    public void goTo(Page page) {
        navigationButtons.get(page).setSelected(true);
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(page.getFxmlPath()));
            Parent view = loader.load();
            PageController controller = loader.getController();
            if (controller instanceof TransactionsController transactionsController) {
                transactionsController.setType(page.getTransactionType());
            }
            controller.init(context);
            contentArea.getChildren().setAll(view);
        } catch (IOException | DatabaseException e) {
            context.modals().showException("Não foi possível abrir a tela", e);
        }
    }

    /** Atualiza o saldo total e o resultado do mês no menu lateral. */
    @Override
    public void notifyDataChanged() {
        try {
            FinancialSummary overall = context.reports().getOverallSummary();
            YearMonth currentMonth = YearMonth.now();
            FinancialSummary month = context.reports().getMonthSummary(currentMonth);

            sidebarBalanceLabel.setText(CurrencyUtil.format(overall.balance()));
            sidebarBalanceLabel.getStyleClass().removeAll("text-income", "text-expense");
            if (overall.balance().signum() < 0) {
                sidebarBalanceLabel.getStyleClass().add("text-expense");
            }
            sidebarMonthLabel.setText(CurrencyUtil.formatSigned(month.balance()) + " em "
                    + DateUtil.shortMonth(currentMonth).toLowerCase());
        } catch (DatabaseException e) {
            LOGGER.log(Level.SEVERE, "Erro ao atualizar o saldo do menu lateral", e);
            sidebarBalanceLabel.setText("Indisponível");
            sidebarMonthLabel.setText("Erro ao consultar o banco");
        }
    }

    public void showUnexpectedError(Throwable error) {
        if (context == null) {
            LOGGER.log(Level.SEVERE, "Erro inesperado", error);
            return;
        }
        context.modals().showException("Erro inesperado", error);
    }

    private void configureNavigation(Page page, ToggleButton button, String iconPath) {
        button.setToggleGroup(navigationGroup);
        button.setGraphic(Icons.create(iconPath, 19));
        button.setOnAction(event -> goTo(page));
        navigationButtons.put(page, button);
    }
}
