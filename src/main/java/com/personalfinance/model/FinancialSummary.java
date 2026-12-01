package com.personalfinance.model;

import java.math.BigDecimal;

public record FinancialSummary(BigDecimal totalIncome, BigDecimal totalExpense) {

    public BigDecimal balance() {
        return totalIncome.subtract(totalExpense);
    }
}
