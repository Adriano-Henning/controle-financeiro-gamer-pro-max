package com.personalfinance.model;

import java.util.Objects;

/** Categoria de movimentação; define se ela é receita ou despesa. */
public class Category {

    private final int id;
    private final String name;
    private final TransactionType type;

    public Category(int id, String name, TransactionType type) {
        this.id = id;
        this.name = name;
        this.type = type;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public TransactionType getType() {
        return type;
    }

    /** Igualdade por id, para reconhecer a mesma categoria vinda de consultas diferentes. */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Category category)) {
            return false;
        }
        return id == category.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name;
    }
}
