package com.personalfinance.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Movimentação financeira (receita ou despesa).
 *
 * <p>O valor ({@code amount}) é sempre positivo; o tipo da movimentação não é guardado
 * aqui, e sim derivado da categoria. Assim não existe risco de uma "receita" ficar
 * associada a uma categoria de despesa.</p>
 */
public class Transaction {

    /** Identificador no banco. Fica {@code null} enquanto a movimentação ainda não foi salva. */
    private Integer id;
    private String description;
    private BigDecimal amount;
    private Category category;
    private LocalDate date;

    public Transaction(Integer id, String description, BigDecimal amount, Category category, LocalDate date) {
        this.id = id;
        this.description = description;
        this.amount = amount;
        this.category = category;
        this.date = date;
    }

    /** Cria uma movimentação nova, ainda sem id (será gerado pelo banco ao inserir). */
    public Transaction(String description, BigDecimal amount, Category category, LocalDate date) {
        this(null, description, amount, category, date);
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    /** Tipo da movimentação, definido pela categoria; {@code null} se ainda não houver categoria. */
    public TransactionType getType() {
        return category == null ? null : category.getType();
    }

    public boolean isIncome() {
        return getType() == TransactionType.INCOME;
    }

    /**
     * Valor com sinal: positivo para receitas e negativo para despesas.
     * Útil para somar movimentações de tipos diferentes e exibir "+"/"-" na interface.
     */
    public BigDecimal getSignedAmount() {
        return isIncome() ? amount : amount.negate();
    }
}
