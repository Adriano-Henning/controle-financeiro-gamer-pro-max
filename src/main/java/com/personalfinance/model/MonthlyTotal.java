package com.personalfinance.model;

import java.math.BigDecimal;
import java.time.YearMonth;

public record MonthlyTotal(YearMonth month, BigDecimal income, BigDecimal expense) {

    public BigDecimal balance() {
        return income.subtract(expense);
    }
}
