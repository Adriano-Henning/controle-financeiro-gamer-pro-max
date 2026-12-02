package com.personalfinance.controller;

/** Controller de uma tela do conteúdo principal. */
public interface PageController {

    /** Recebe o contexto e carrega os dados; chamado logo após o FXML ser carregado. */
    void init(AppContext context);
}
