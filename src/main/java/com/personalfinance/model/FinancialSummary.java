package com.personalfinance.model;

import java.math.BigDecimal;

/** Totais de receitas e despesas de um período. */
public record FinancialSummary(BigDecimal totalIncome, BigDecimal totalExpense) {

    public BigDecimal balance() {
        return totalIncome.subtract(totalExpense);
    }
}
