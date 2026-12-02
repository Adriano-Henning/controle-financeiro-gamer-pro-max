package com.personalfinance.model;

import java.math.BigDecimal;
import java.time.YearMonth;

/** Saldo acumulado ao fim de um mês. */
public record BalancePoint(YearMonth month, BigDecimal balance) {
}
