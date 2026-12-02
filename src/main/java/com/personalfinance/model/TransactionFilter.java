package com.personalfinance.model;

import java.time.LocalDate;

/**
 * Critérios de busca de movimentações. Todos os campos são opcionais:
 * um campo {@code null} (ou texto em branco) significa "não filtrar por isso".
 *
 * @param startDate  data inicial do período (inclusiva)
 * @param endDate    data final do período (inclusiva)
 * @param type       somente receitas ou somente despesas
 * @param category   uma categoria específica
 * @param searchText trecho procurado na descrição ou no nome da categoria
 */
public record TransactionFilter(LocalDate startDate,
                                LocalDate endDate,
                                TransactionType type,
                                Category category,
                                String searchText) {

    /** Filtro sem nenhum critério: retorna todas as movimentações. */
    public static TransactionFilter empty() {
        return new TransactionFilter(null, null, null, null, null);
    }

    /** Filtro que retorna apenas as movimentações do tipo informado. */
    public static TransactionFilter byType(TransactionType type) {
        return new TransactionFilter(null, null, type, null, null);
    }
}
