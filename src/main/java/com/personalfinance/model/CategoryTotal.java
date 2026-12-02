package com.personalfinance.model;

import java.math.BigDecimal;

/**
 * Soma das despesas de uma categoria em um período. Alimenta o gráfico de pizza dos relatórios.
 *
 * @param categoryName nome da categoria
 * @param total        valor total gasto na categoria
 */
public record CategoryTotal(String categoryName, BigDecimal total) {
}
