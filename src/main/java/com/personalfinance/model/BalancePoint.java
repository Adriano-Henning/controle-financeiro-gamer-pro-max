package com.personalfinance.model;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Ponto do gráfico de evolução do saldo.
 *
 * @param month   mês de referência
 * @param balance saldo acumulado ao fim do mês, considerando todas as movimentações até ele
 */
public record BalancePoint(YearMonth month, BigDecimal balance) {
}
