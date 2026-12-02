package com.personalfinance.model;

import java.math.BigDecimal;

/** Total gasto em uma categoria no período. */
public record CategoryTotal(String categoryName, BigDecimal total) {
}
