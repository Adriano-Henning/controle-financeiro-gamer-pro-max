package com.personalfinance.model;

import java.math.BigDecimal;
import java.time.YearMonth;

/**
 * Receitas e despesas de um mês. Usado nos gráficos de barras e na tabela de resumo mensal.
 *
 * @param month   mês de referência
 * @param income  total de receitas no mês
 * @param expense total de despesas no mês
 */
public record MonthlyTotal(YearMonth month, BigDecimal income, BigDecimal expense) {

    /** Resultado do mês: receitas menos despesas. */
    public BigDecimal balance() {
        return income.subtract(expense);
    }
}
