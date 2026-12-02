package com.personalfinance.controller;

import com.personalfinance.database.DatabaseException;
import com.personalfinance.model.Category;
import com.personalfinance.model.Transaction;
import com.personalfinance.model.TransactionType;
import com.personalfinance.service.TransactionService;
import com.personalfinance.service.ValidationException;
import com.personalfinance.util.CurrencyUtil;
import com.personalfinance.util.DateUtil;
import com.personalfinance.util.Icons;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Formulário modal de cadastro e edição de receitas e despesas. */
public class TransactionFormController {

    private static final Logger LOGGER = Logger.getLogger(TransactionFormController.class.getName());
    private static final int AMOUNT_MAX_LENGTH = 16;

    @FXML
    private Label titleLabel;
    @FXML
    private Button closeButton;
    @FXML
    private TextField descriptionField;
    @FXML
    private Label descriptionCounter;
    @FXML
    private TextField amountField;
    @FXML
    private ComboBox<Category> categoryCombo;
    @FXML
    private DatePicker datePicker;
    @FXML
    private Label errorLabel;
    @FXML
    private Button saveButton;

    private AppContext context;
    private TransactionType type;
    /** {@code null} quando o formulário é de cadastro. */
    private Transaction editing;
    private Runnable onSaved;

    /** Abre o formulário; {@code transaction} nulo indica um novo cadastro. */
    static void open(AppContext context, TransactionType type, Transaction transaction, Runnable onSaved) {
        try {
            FXMLLoader loader = new FXMLLoader(TransactionFormController.class.getResource("/fxml/transaction-form.fxml"));
            Parent view = loader.load();
            TransactionFormController controller = loader.getController();
            controller.setup(context, type, transaction, onSaved);
            context.modals().show(view);
            Platform.runLater(() -> controller.descriptionField.requestFocus());
        } catch (IOException | DatabaseException e) {
            context.modals().showException("Não foi possível abrir o formulário", e);
        }
    }

    @FXML
    private void initialize() {
        closeButton.setGraphic(Icons.create(Icons.CLOSE, 16));
        errorLabel.setGraphic(Icons.create(Icons.ALERT, 15));
        errorLabel.managedProperty().bind(errorLabel.visibleProperty());
        errorLabel.setVisible(false);

        // Recusa a digitação que ultrapasse o limite ou que não seja numérica no valor.
        descriptionField.setTextFormatter(new TextFormatter<String>(change ->
                change.getControlNewText().length() <= TransactionService.DESCRIPTION_MAX_LENGTH ? change : null));
        descriptionField.textProperty().addListener((obs, old, text) -> updateCounter(text));
        updateCounter("");

        amountField.setTextFormatter(new TextFormatter<String>(change -> {
            String text = change.getControlNewText();
            return text.matches("[0-9.,]*") && text.length() <= AMOUNT_MAX_LENGTH ? change : null;
        }));

        datePicker.setConverter(DateUtil.datePickerConverter());
        datePicker.setPromptText("dd/mm/aaaa");
    }

    private void setup(AppContext context, TransactionType type, Transaction transaction, Runnable onSaved) {
        this.context = context;
        this.type = type;
        this.editing = transaction;
        this.onSaved = onSaved;

        boolean isNew = transaction == null;
        String label = type.getLabel().toLowerCase();
        titleLabel.setText(isNew ? "Nova " + label : "Editar " + label);
        saveButton.setText(isNew ? "Salvar " + label : "Salvar alterações");

        categoryCombo.getItems().setAll(context.categories().findByType(type));

        if (isNew) {
            datePicker.setValue(LocalDate.now());
        } else {
            descriptionField.setText(transaction.getDescription());
            amountField.setText(CurrencyUtil.toInputText(transaction.getAmount()));
            categoryCombo.setValue(transaction.getCategory());
            datePicker.setValue(transaction.getDate());
        }
    }

    @FXML
    private void handleSave() {
        hideError();

        BigDecimal amount;
        try {
            amount = CurrencyUtil.parse(amountField.getText());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            amountField.requestFocus();
            return;
        }

        LocalDate date = readDate();
        Integer id = editing == null ? null : editing.getId();
        Transaction transaction = new Transaction(id, descriptionField.getText(), amount, categoryCombo.getValue(), date);

        try {
            context.transactions().save(transaction);
        } catch (ValidationException e) {
            showError(e.getMessage());
            return;
        } catch (DatabaseException e) {
            LOGGER.log(Level.SEVERE, "Erro ao salvar movimentação", e);
            showError(e.getMessage());
            return;
        }

        String label = type.getLabel();
        context.toasts().success(editing == null
                ? label + " cadastrada com sucesso."
                : label + " atualizada com sucesso.");
        context.modals().close();
        context.navigator().notifyDataChanged();
        onSaved.run();
    }

    @FXML
    private void handleCancel() {
        context.modals().close();
    }

    /** Lê o texto digitado, pois o DatePicker só atualiza o valor ao perder o foco. */
    private LocalDate readDate() {
        String typedText = datePicker.getEditor().getText();
        if (typedText == null || typedText.isBlank()) {
            return null;
        }
        LocalDate typedDate = DateUtil.parse(typedText);
        if (typedDate != null) {
            datePicker.setValue(typedDate);
        }
        return typedDate;
    }

    private void updateCounter(String text) {
        int length = text == null ? 0 : text.length();
        descriptionCounter.setText(length + "/" + TransactionService.DESCRIPTION_MAX_LENGTH);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
    }
}
