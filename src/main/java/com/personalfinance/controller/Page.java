package com.personalfinance.controller;

import com.personalfinance.model.TransactionType;

/** Telas do aplicativo. Receitas e Despesas compartilham o mesmo FXML. */
public enum Page {
    DASHBOARD("/fxml/dashboard.fxml", null),
    INCOMES("/fxml/transactions.fxml", TransactionType.INCOME),
    EXPENSES("/fxml/transactions.fxml", TransactionType.EXPENSE),
    HISTORY("/fxml/history.fxml", null),
    REPORTS("/fxml/reports.fxml", null);

    private final String fxmlPath;
    private final TransactionType transactionType;

    Page(String fxmlPath, TransactionType transactionType) {
        this.fxmlPath = fxmlPath;
        this.transactionType = transactionType;
    }

    public String getFxmlPath() {
        return fxmlPath;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }
}
