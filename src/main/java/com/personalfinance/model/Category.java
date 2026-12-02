package com.personalfinance.model;

import java.util.Objects;

/**
 * Categoria de uma movimentação (ex.: "Salário", "Moradia").
 *
 * <p>Cada categoria pertence a um único {@link TransactionType}; é ela que define se uma
 * movimentação é receita ou despesa. As categorias são cadastradas pelo banco na
 * inicialização e não são editadas pelo usuário, por isso a classe é imutável.</p>
 */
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

    /**
     * Duas categorias são iguais quando têm o mesmo id. Isso permite que instâncias diferentes,
     * carregadas em consultas distintas, sejam reconhecidas como a mesma opção nos ComboBox.
     */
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

    /** Usado pelos componentes JavaFX para exibir a categoria em listas e ComboBox. */
    @Override
    public String toString() {
        return name;
    }
}
