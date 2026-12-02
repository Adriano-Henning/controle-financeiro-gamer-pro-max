package com.personalfinance.controller;

/**
 * Navegação entre telas, exposta às páginas sem que elas conheçam o {@link MainController}.
 */
public interface Navigator {

    /** Abre a página informada e marca o item correspondente no menu lateral. */
    void goTo(Page page);

    /**
     * Deve ser chamado depois de qualquer inclusão, edição ou exclusão, para atualizar
     * as informações que ficam fora da tela atual (o saldo do menu lateral).
     */
    void notifyDataChanged();
}
