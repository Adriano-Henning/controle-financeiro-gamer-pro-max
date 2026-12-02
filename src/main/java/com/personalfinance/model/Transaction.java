package com.personalfinance.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Movimentação financeira. O valor é sempre positivo; o tipo vem da categoria. */
public class Transaction {

    /** {@code null} enquanto a movimentação não foi salva. */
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

    public TransactionType getType() {
        return category == null ? null : category.getType();
    }

    public boolean isIncome() {
        return getType() == TransactionType.INCOME;
    }

    /** Valor positivo para receitas e negativo para despesas. */
    public BigDecimal getSignedAmount() {
        return isIncome() ? amount : amount.negate();
    }
}
