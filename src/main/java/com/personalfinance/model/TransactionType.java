package com.personalfinance.model;

/**
 * Tipo de movimentação. O nome da constante ({@code INCOME}/{@code EXPENSE}) é o valor
 * gravado na coluna {@code categories.type} do banco; os rótulos são os textos exibidos na interface.
 */
public enum TransactionType {
    INCOME("Receita", "Receitas"),
    EXPENSE("Despesa", "Despesas");

    private final String label;
    private final String pluralLabel;

    TransactionType(String label, String pluralLabel) {
        this.label = label;
        this.pluralLabel = pluralLabel;
    }

    /** Rótulo no singular, ex.: "Receita". */
    public String getLabel() {
        return label;
    }

    /** Rótulo no plural, usado em títulos de tela, ex.: "Receitas". */
    public String getPluralLabel() {
        return pluralLabel;
    }

    @Override
    public String toString() {
        return label;
    }
}
