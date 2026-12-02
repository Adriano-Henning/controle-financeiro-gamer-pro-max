package com.personalfinance.controller;

/** Contrato dos controllers das telas carregadas no conteúdo principal. */
public interface PageController {

    /**
     * Chamado logo depois que o FXML é carregado, antes de a tela aparecer. É aqui que a
     * página recebe os serviços e faz a primeira carga de dados (o {@code initialize()} do
     * FXML roda antes e ainda não tem acesso ao contexto).
     */
    void init(AppContext context);
}
