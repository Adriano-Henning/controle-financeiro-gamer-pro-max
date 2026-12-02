package com.personalfinance.controller;

/** Navegação entre telas. */
public interface Navigator {

    void goTo(Page page);

    /** Deve ser chamado após incluir, editar ou excluir, para atualizar o saldo do menu. */
    void notifyDataChanged();
}
