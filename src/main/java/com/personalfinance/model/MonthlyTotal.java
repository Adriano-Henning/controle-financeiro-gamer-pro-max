package com.personalfinance.model;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Receitas e despesas de um mês. */
public record MonthlyTotal(YearMonth month, BigDecimal income, BigDecimal expense) {

    public BigDecimal balance() {
        return income.subtract(expense);
    }
}
