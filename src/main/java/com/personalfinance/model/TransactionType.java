package com.personalfinance.model;

/** Tipo de movimentação. O nome da constante é o valor gravado no banco. */
public enum TransactionType {
    INCOME("Receita", "Receitas"),
    EXPENSE("Despesa", "Despesas");

    private final String label;
    private final String pluralLabel;

    TransactionType(String label, String pluralLabel) {
        this.label = label;
        this.pluralLabel = pluralLabel;
    }

    public String getLabel() {
        return label;
    }

    public String getPluralLabel() {
        return pluralLabel;
    }

    @Override
    public String toString() {
        return label;
    }
}
