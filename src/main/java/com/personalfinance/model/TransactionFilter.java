package com.personalfinance.model;

import java.time.LocalDate;

/** Critérios de busca de movimentações. Campos {@code null} não filtram. */
public record TransactionFilter(LocalDate startDate,
                                LocalDate endDate,
                                TransactionType type,
                                Category category,
                                String searchText) {

    public static TransactionFilter empty() {
        return new TransactionFilter(null, null, null, null, null);
    }

    public static TransactionFilter byType(TransactionType type) {
        return new TransactionFilter(null, null, type, null, null);
    }
}
