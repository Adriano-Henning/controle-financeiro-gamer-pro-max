package com.personalfinance.model;

import java.math.BigDecimal;

/**
 * Totais de receitas e despesas de um período (ou de todo o histórico).
 *
 * @param totalIncome  soma das receitas
 * @param totalExpense soma das despesas
 */
public record FinancialSummary(BigDecimal totalIncome, BigDecimal totalExpense) {

    /** Saldo do período: receitas menos despesas. Pode ser negativo. */
    public BigDecimal balance() {
        return totalIncome.subtract(totalExpense);
    }
}
